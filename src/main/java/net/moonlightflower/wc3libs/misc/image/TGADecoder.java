package net.moonlightflower.wc3libs.misc.image;

import net.moonlightflower.wc3libs.bin.StdBinInputStream;
import net.moonlightflower.wc3libs.misc.UnsupportedFormatException;

import javax.annotation.Nonnull;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

public class TGADecoder {
    private static int readColor(StdBinInputStream stream, int depth, boolean hasAlpha) throws IOException {
        return switch (depth) {
            case 15, 16 -> {
                int color = stream.readWord();
                int blue = expand5(color & 31);
                int green = expand5((color >> 5) & 31);
                int red = expand5((color >> 10) & 31);
                int alpha = hasAlpha && depth == 16 && (color & 0x8000) == 0 ? 0 : 255;
                yield (alpha << 24) | (red << 16) | (green << 8) | blue;
            }
            case 24, 32 -> {
                int blue = stream.readByte() & 0xFF;
                int green = stream.readByte() & 0xFF;
                int red = stream.readByte() & 0xFF;
                int alpha = depth == 32 ? stream.readByte() & 0xFF : 255;
                yield (alpha << 24) | (red << 16) | (green << 8) | blue;
            }
            default -> throw new IOException("unsupported TGA color depth " + depth);
        };
    }

    private static int expand5(int value) {
        return (value << 3) | (value >> 2);
    }

    private static int readPixel(StdBinInputStream stream, int depth, boolean hasAlpha, int[] palette,
                                 int paletteStart) throws IOException {
        if (palette == null) return readColor(stream, depth, hasAlpha);

        int index = (depth == 8 ? stream.readByte() & 0xFF : stream.readWord()) - paletteStart;
        if (index < 0 || index >= palette.length) throw new IOException("TGA palette index is out of range");
        return palette[index];
    }

    private TGADecoder() {
    }

    @Nonnull
    public static BufferedImage read(@Nonnull InputStream input) throws IOException, UnsupportedFormatException {
        // The stream is buffered by StdBinInputStream. The supplied InputStream belongs to the caller.
        StdBinInputStream stream = new StdBinInputStream(input);
        int idLength = stream.readByte("idLength") & 0xFF;
        int paletteType = stream.readByte("paletteType") & 0xFF;
        int imageType = stream.readByte("imageType") & 0xFF;
        boolean indexed = imageType == 1 || imageType == 9;
        boolean rle = imageType == 9 || imageType == 10;
        if (!indexed && imageType != 2 && imageType != 10) {
            throw new IOException("unsupported TGA image type " + imageType);
        }

        int paletteStart = stream.readWord("paletteStart");
        int paletteLength = stream.readWord("paletteLength");
        int paletteDepth = stream.readByte("paletteDepth") & 0xFF;
        stream.readWord("originX");
        stream.readWord("originY");
        int width = stream.readWord("width");
        int height = stream.readWord("height");
        int depth = stream.readByte("depth") & 0xFF;
        int descriptor = stream.readByte("descriptor") & 0xFF;
        boolean hasAlpha = (descriptor & 0x0F) != 0;
        boolean rightOrigin = (descriptor & 0x10) != 0;
        boolean topOrigin = (descriptor & 0x20) != 0;
        long pixelCount = (long) width * height;
        if (pixelCount == 0 || pixelCount > Integer.MAX_VALUE) throw new IOException("invalid TGA dimensions");

        stream.readBytes(idLength);
        int[] palette = null;
        if (paletteType == 1) {
            palette = new int[paletteLength];
            for (int i = 0; i < paletteLength; i++) {
                palette[i] = readColor(stream, paletteDepth, true);
            }
        }
        if (indexed && (palette == null || paletteLength == 0 || (depth != 8 && depth != 16))) {
            throw new IOException("invalid indexed TGA palette or pixel depth");
        }
        if (!indexed) palette = null;

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int pixel = 0; pixel < pixelCount; ) {
            int header = rle ? stream.readByte() & 0xFF : 0;
            int count = (header & 0x7F) + 1;
            if (count > pixelCount - pixel) throw new IOException("TGA packet exceeds the image dimensions");
            boolean repeated = (header & 0x80) != 0;
            int color = 0;
            for (int i = 0; i < count; i++, pixel++) {
                if (i == 0 || !repeated) color = readPixel(stream, depth, hasAlpha, palette, paletteStart);
                int x = pixel % width;
                int y = pixel / width;
                image.setRGB(rightOrigin ? width - 1 - x : x, topOrigin ? y : height - 1 - y, color);
            }
        }
        return image;
    }
}
