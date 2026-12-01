package wc3libs.txt;

import net.moonlightflower.wc3libs.txt.UTF8;
import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

public class UTF8Test {
    @Test
    public void splitsMixedLineEndingsAndPreservesThemOnRequest() throws Exception {
        byte[] source = "\uFEFFfirst\rsecond\r\nthird\n\r\n".getBytes(StandardCharsets.UTF_8);
        UTF8 preserved = new UTF8(new ByteArrayInputStream(source), false, true);
        assertEquals(preserved.readLine(), "first\r");
        assertEquals(preserved.readLine(), "second\r\n");
        assertEquals(preserved.readLine(), "third\n");
        assertEquals(preserved.readLine(), "\r\n");
        assertNull(preserved.readLine());

        UTF8 stripped = new UTF8(new ByteArrayInputStream(source), false, false);
        assertEquals(stripped.readLine(), "first");
        assertEquals(stripped.readLine(), "second");
        assertEquals(stripped.readLine(), "third");
        assertEquals(stripped.readLine(), "");
        assertNull(stripped.readLine());
    }
}
