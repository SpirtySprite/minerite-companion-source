package kiru.swing.appearance;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

/** Exact four-neighbour colour propagation for large RGBA sprites, without the per-pixel FIFO. */
public final class TransparentPixels {
    private static final int RGB = 0x00ffffff;
    private static final char FAR = Character.MAX_VALUE;

    public static void fill(NativeImage image) {
        int width = image.getWidth(), height = image.getHeight();
        var pixels = image.getPixelBytes().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
        // Beyond the first/last nonempty row every source is equally many rows farther
        // away. The nearest colour is therefore the same as on that boundary row.
        int first=0, end=Math.multiplyExact(width,height);
        while (first<end && (pixels.get(first)>>>24)==0) first++;
        if (first==end) {
            for (int i=0;i<end;i++) pixels.put(i,0);
            return;
        }
        while ((pixels.get(end-1)>>>24)==0) end--;
        int startRow=first/width, endRow=(end-1)/width+1;
        int rows=endRow-startRow;
        if ((long)width+rows>FAR) {
            com.mojang.blaze3d.platform.TextureUtil.solidify(image);
            return;
        }
        propagate(pixels.slice(startRow*width,rows*width),width);
        extend(pixels,width,startRow,0,startRow);
        extend(pixels,width,endRow-1,endRow,height-endRow);
    }

    private static void extend(IntBuffer pixels,int width,int source,int first,int count) {
        if (count==0) return;
        int dst=first*width;
        for (int x=0;x<width;x++) pixels.put(dst+x,pixels.get(source*width+x)&RGB);
        for (int copied=1;copied<count;copied*=2)
            pixels.put(dst+copied*width,pixels,dst,Math.min(copied,count-copied)*width);
    }

    private static void propagate(IntBuffer pixels,int width) {
        // The largest Manhattan distance fits in an unsigned 16-bit value.
        char[] distance = new char[pixels.capacity()];

        // Vertical distance first. On ties retain the smaller y in the same column.
        for (int i = 0; i < distance.length; i++) {
            if ((pixels.get(i) >>> 24) != 0) continue;
            if (i < width) {
                distance[i] = FAR;
                pixels.put(i, 0);
            } else {
                distance[i] = (char)Math.min(FAR,distance[i - width]+1);
                pixels.put(i, pixels.get(i - width) & RGB);
            }
        }
        // Finish the vertical pass before changing any row horizontally.
        for (int i = distance.length - width - 1; i >= 0; i--) {
            int candidate = distance[i + width] + 1;
            if (candidate < distance[i]) {
                distance[i] = (char)candidate;
                pixels.put(i, pixels.get(i + width) & RGB);
            }
        }

        // Minecraft seeds its breadth-first search in x-major order. Prefer the
        // smaller x at equal Manhattan distance, even if its source is on another row.
        for (int row = 0; row < distance.length; row += width) {
            int end = row + width;
            for (int i = row + 1; i < end; i++) {
                int candidate = distance[i - 1] + 1;
                if (candidate <= distance[i]) {
                    distance[i] = (char)candidate;
                    pixels.put(i, pixels.get(i - 1) & RGB);
                }
            }
            for (int i = end - 2; i >= row; i--) {
                int candidate = distance[i + 1] + 1;
                if (candidate < distance[i]) {
                    distance[i] = (char)candidate;
                    pixels.put(i, pixels.get(i + 1) & RGB);
                }
            }
        }
    }

    private TransparentPixels() {}
}
