package wc3libs.bin.app;

import net.moonlightflower.wc3libs.bin.Wc3BinInputStream;
import net.moonlightflower.wc3libs.bin.Wc3BinOutputStream;
import net.moonlightflower.wc3libs.bin.app.W3V;
import net.moonlightflower.wc3libs.bin.app.W3VUncompressed;
import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.testng.Assert.assertEquals;

public class W3VTest {
    @Test
    public void detectsBothCacheVersionsAtTheCurrentPosition() throws Exception {
        for (var format : new W3VUncompressed.EncodingFormat[]{W3VUncompressed.EncodingFormat.W3V_0x0,
            W3VUncompressed.EncodingFormat.W3V_0xFF}) {
            byte[] plain = cacheBytes(new W3VUncompressed(), format);
            byte[] packed = cacheBytes(new W3V(), format);

            try (var stream = prefixed(plain)) {
                assertEquals(new W3VUncompressed(stream).getFormat(), format);
            }
            try (var stream = prefixed(packed)) {
                assertEquals(new W3V(stream).getFormat(), format);
            }
        }
    }

    private static byte[] cacheBytes(W3VUncompressed cache, W3VUncompressed.EncodingFormat format) throws Exception {
        try (var stream = new Wc3BinOutputStream(new ByteArrayOutputStream())) {
            cache.write(stream, format);
            return stream.getBytes();
        }
    }

    private static Wc3BinInputStream prefixed(byte[] bytes) throws Exception {
        byte[] prefixed = new byte[bytes.length + 1];
        prefixed[0] = 42;
        System.arraycopy(bytes, 0, prefixed, 1, bytes.length);
        var stream = new Wc3BinInputStream(new ByteArrayInputStream(prefixed));
        stream.skip(1);
        return stream;
    }
}
