package wc3libs.misc;

import net.moonlightflower.wc3libs.misc.UnsupportedFormatException;
import net.moonlightflower.wc3libs.misc.image.TGA;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;

public class TGATest extends Wc3LibTest {
    @Test
    public void readsLittleEndianColorAndIndexedPalette() throws Exception {
        byte[] trueColor = {0, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 1, 0, 16, 0x21,
            0, (byte) 0xFC};
        Assert.assertEquals(new TGA(new ByteArrayInputStream(trueColor)).getBufImg().getRGB(0, 0), 0xFFFF0000);

        byte[] indexed = {0, 1, 9, 7, 0, 2, 0, 24, 0, 0, 0, 0, 3, 0, 1, 0, 8, 0x20,
            0, 0, (byte) 255, (byte) 255, 0, 0, (byte) 0x81, 8, 0, 7};
        TGA tga = new TGA(new ByteArrayInputStream(indexed));
        Assert.assertEquals(tga.getBufImg().getRGB(0, 0), 0xFF0000FF);
        Assert.assertEquals(tga.getBufImg().getRGB(1, 0), 0xFF0000FF);
        Assert.assertEquals(tga.getBufImg().getRGB(2, 0), 0xFFFF0000);
    }

    @Test
    public void unsupportedWriteDoesNotTruncateFile() throws Exception {
        var path = Files.createTempFile("wc3libs-tga", ".tga");
        try {
            Files.writeString(path, "original bytes");
            TGA tga = new TGA(getFile("images/test.tga"));
            Assert.assertThrows(UnsupportedOperationException.class, () -> tga.write(path.toFile()));
            Assert.assertEquals(Files.readString(path), "original bytes");
        } finally {
            Files.delete(path);
        }
    }

    @Test
    public void testTga() throws IOException, UnsupportedFormatException {
        File file = getFile("images/test.tga");
        TGA tga = new TGA(file);

        Assert.assertEquals(tga.getHeight(), 64);
        Assert.assertEquals(tga.getWidth(), 64);
    }
}
