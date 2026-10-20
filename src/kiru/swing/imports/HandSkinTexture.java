package kiru.swing.imports;

import java.awt.image.BufferedImage;

 
public final class HandSkinTexture {
    public static BufferedImage prepare(BufferedImage source, boolean slim) {
        if (source.getWidth() != 64 || source.getHeight() != 64) { throw new IllegalArgumentException("Expected a normalized 64x64 player skin"); }
        var target = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        target.setRGB(0, 0, 64, 64, source.getRGB(0, 0, 64, 64, null, 0, 64), 0, 64);
        if (slim) {
            for (int y : new int[]{16, 32}) {
                copy(source, target, 44, y, 3, 4, 44, y, 4, 4);
                copy(source, target, 47, y, 3, 4, 48, y, 4, 4);
                copy(source, target, 44, y + 4, 3, 12, 44, y + 4, 4, 12);
                copy(source, target, 47, y + 4, 4, 12, 48, y + 4, 4, 12);
                copy(source, target, 51, y + 4, 3, 12, 52, y + 4, 4, 12);
            }
        }
        return target;
    }
    private static void copy(BufferedImage from, BufferedImage to, int sx, int sy, int sw, int sh, int dx, int dy, int dw, int dh) {
        for (int y = 0; y < dh; y++) { for (int x = 0; x < dw; x++) { to.setRGB(dx + x, dy + y, from.getRGB(sx + x * sw / dw, sy + y * sh / dh)); } }
    }
}
