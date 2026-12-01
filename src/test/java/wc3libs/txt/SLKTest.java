package wc3libs.txt;

import net.moonlightflower.wc3libs.dataTypes.app.War3Int;
import net.moonlightflower.wc3libs.dataTypes.app.War3Real;
import net.moonlightflower.wc3libs.dataTypes.app.War3String;
import net.moonlightflower.wc3libs.misc.FieldId;
import net.moonlightflower.wc3libs.misc.ObjId;
import net.moonlightflower.wc3libs.slk.RawSLK;
import net.moonlightflower.wc3libs.slk.SLK;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;
import wc3libs.misc.Wc3LibTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class SLKTest extends Wc3LibTest {
    private static final Logger log = LoggerFactory.getLogger(SLKTest.class.getName());

    @Test
    public void preservesNumericFormsAndTextDuringRoundTrips() throws IOException {
        Path file = Files.createTempFile("wc3libs-numeric-cells", ".slk");
        try {
            Files.writeString(file, "\uFEFF" + """
                ID;PWXL;N;E
                B;X6;Y2;D0
                C;X1;Y1;K"id"
                C;X2;K"integer"
                C;X3;K"hex"
                C;X4;K"special"
                C;X5;K"rawcode"
                C;X6;K"quoted"
                C;X1;Y2;K"hfoo"
                C;X2;K+12
                C;X3;K-0x1.8p+1
                C;X4;KInfinity
                C;X5;K1abc
                C;X6;K"Textures;\\\\Example"
                E
                """);
            RawSLK table = new RawSLK(file.toFile());
            RawSLK.Obj row = table.getObj(ObjId.valueOf("hfoo"));
            assertEquals(row.get(FieldId.valueOf("integer")), War3Int.valueOf(12));
            assertEquals(row.get(FieldId.valueOf("hex")), War3Real.valueOf(-3F));
            assertEquals(row.get(FieldId.valueOf("special")), War3Real.valueOf(Float.POSITIVE_INFINITY));
            assertEquals(row.get(FieldId.valueOf("rawcode")), War3String.valueOf("1abc"));
            assertEquals(row.get(FieldId.valueOf("quoted")).toString(), "Textures;\\\\Example");

            table.write(file.toFile());
            String written = Files.readString(file);
            assertTrue(written.contains(";K12"));
            assertTrue(written.contains(";K-3.0"));
            assertTrue(written.contains(";KInfinity"));
            assertTrue(written.contains(";K\"1abc\""));
            assertEquals(new RawSLK(file.toFile()).getObjs().size(), 1);
        } finally {
            Files.delete(file);
        }
    }

    @Test()
    public void test() throws IOException {
        List<Path> files = getFiles("slks/");

        files.forEach(path -> {
            if (!path.getFileName().toString().startsWith("AbilityBuffMeta")) return;

            try {
                SLK slk = new RawSLK(path.toFile());
            } catch (IOException e) {
                log.error(path.toString() + ":");

                log.error(e.getMessage(), e);
            }
        });
    }
}
