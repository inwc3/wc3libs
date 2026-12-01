package wc3libs.txt;

import net.moonlightflower.wc3libs.dataTypes.app.FlagsInt;
import net.moonlightflower.wc3libs.misc.FieldId;
import net.moonlightflower.wc3libs.txt.TXT;
import net.moonlightflower.wc3libs.txt.TXTSectionId;
import net.moonlightflower.wc3libs.txt.app.ui.MiscDataTXT;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;
import wc3libs.misc.Wc3LibTest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static wc3libs.slk.SLKTest.assertLinesEqual;

public class TxtsTest extends Wc3LibTest {
    private static final Logger log = LoggerFactory.getLogger(FlagsInt.class.getName());

    @Test
    public void testRebuild() throws Exception {
        List<Path> files = getFiles("txts/generic/");

        files.forEach(file -> {
            try {
                TXT txt = new TXT(file.toFile());

                File rebuild = new File("out/txtdat/" + file.getFileName());
                rebuild.delete();

                txt.write(rebuild);

                System.out.println("Testfile: " + file.getFileName());
                assertLinesEqual(new String(Files.readAllBytes(rebuild.toPath())), new String(Files.readAllBytes(file)));
            } catch (IOException e) {
                log.error(e.getMessage(), e);
            }
        });
    }

    @Test
    public void textMiscData() throws Exception {
        File file = getFile("txts/MiscData.txt");

        try {
            MiscDataTXT miscDataTXT = new MiscDataTXT(file);

            File rebuild = new File("out/txtdat/" + file.getName());
            rebuild.delete();

            miscDataTXT.write(rebuild);

            assertLinesEqual(new String(Files.readAllBytes(rebuild.toPath())), new String(Files.readAllBytes(file.toPath())));
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
    }

    @Test
    public void preservesEmptyValuesAndSlashesInsideQuotedFields() throws Exception {
        String input = """
            [Values]//attached section comment
            Empty=
            Url="https://example.test/a,b"
            Items=left,,right,
            Note="text // belongs to the value" // actual comment
            Quote=He wrote "ok"
            Speed=270//attached value comment
            """;
        TXT txt = new TXT(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        ByteArrayOutputStream rewritten = new ByteArrayOutputStream();
        txt.write(rewritten);

        for (TXT version : List.of(txt, new TXT(new ByteArrayInputStream(rewritten.toByteArray())))) {
            TXT.Section section = version.getSection(TXTSectionId.valueOf("Values"));
            assertEquals(section.getField(FieldId.valueOf("Empty")).get().toString(), "");
            assertEquals(section.getField(FieldId.valueOf("Url")).get().toString(), "https://example.test/a,b");
            assertEquals(section.getField(FieldId.valueOf("Items")).getVals().stream().map(Object::toString).toList(),
                List.of("left", "", "right", ""));
            assertEquals(section.getField(FieldId.valueOf("Note")).get().toString(), "text // belongs to the value");
            assertEquals(section.getField(FieldId.valueOf("Quote")).get().toString(), "He wrote \"ok\"");
            assertEquals(section.getField(FieldId.valueOf("Speed")).get().toString(), "270");
        }
    }
}
