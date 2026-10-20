package kiru.swing.appearance;

import java.awt.image.BufferedImage;

public final class OreTexturePixels {
    public static BufferedImage flat(OreStyle style) {
        var image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int fill = 0xFF000000 | Integer.parseInt(style.color, 16);
        int border = 0xFF000000 | Integer.parseInt(style.border, 16);
        for (int y = 0; y < 16; y++) { for (int x = 0; x < 16; x++) {
            image.setRGB(x, y, style.mode == OreStyle.Mode.BORDERED && (x == 0 || y == 0 || x == 15 || y == 15) ? border : fill);
        } }
        return image;
    }
    public static BufferedImage tint(BufferedImage source, OreStyle style) {
        int color = Integer.parseInt(style.color, 16);
        var result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) { for (int x = 0; x < source.getWidth(); x++) {
            int pixel = source.getRGB(x, y);
            double light = (((pixel >> 16) & 255) * .2126 + ((pixel >> 8) & 255) * .7152 + (pixel & 255) * .0722) / 255;
            int r = (int) Math.round(((color >> 16) & 255) * light), g = (int) Math.round(((color >> 8) & 255) * light), b = (int) Math.round((color & 255) * light);
            result.setRGB(x, y, (pixel & 0xFF000000) | (r << 16) | (g << 8) | b);
        } }
        return result;
    }
}
