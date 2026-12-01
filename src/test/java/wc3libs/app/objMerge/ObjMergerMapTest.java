package wc3libs.app.objMerge;

import net.moonlightflower.wc3libs.app.ObjMerger;
import net.moonlightflower.wc3libs.app.objMerge.SlkTable;
import net.moonlightflower.wc3libs.bin.ObjMod;
import net.moonlightflower.wc3libs.bin.Wc3BinOutputStream;
import net.moonlightflower.wc3libs.bin.app.objMod.W3U;
import net.moonlightflower.wc3libs.dataTypes.app.War3Int;
import net.moonlightflower.wc3libs.misc.FieldId;
import net.moonlightflower.wc3libs.misc.MetaFieldId;
import net.moonlightflower.wc3libs.misc.ObjId;
import net.moonlightflower.wc3libs.slk.RawSLK;
import org.inwc3.jmpq.MpqArchive;
import org.inwc3.jmpq.MpqArchiveWriter;
import org.inwc3.jmpq.MpqOpenOptions;
import org.inwc3.jmpq.MpqWriteOptions;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public class ObjMergerMapTest {
    private static final String UNIT_MOD = W3U.GAME_PATH.toString();
    private static final String UNIT_BALANCE = "Units\\UnitBalance.slk";
    private static final MetaFieldId HP = MetaFieldId.valueOf("uhpm");

    @Test
    public void unchangedObjectFilesLeaveAnUnlistedMapByteForByte() throws Exception {
        ObjMod.EncodingFormat format = ObjMod.EncodingFormat.OBJ_0x2;
        ObjId id = ObjId.valueOf("uZ91");
        W3U.Unit first = new W3U.Unit(id, ObjId.valueOf("hfoo"));
        W3U.Unit second = new W3U.Unit(id, ObjId.valueOf("hrif"));
        first.set(HP, War3Int.valueOf(111));
        second.set(HP, War3Int.valueOf(222));
        ByteArrayOutputStream mods = new ByteArrayOutputStream();
        try (var stream = new Wc3BinOutputStream(mods)) {
            stream.writeInt32(format.getVersion());
            stream.writeInt32(0);
            stream.writeInt32(2);
            first.write(stream, format);
            second.write(stream, format);
        }

        Path map = Files.createTempFile("wc3libs-unlisted-", ".w3x");
        String asset = "war3mapImported\\auditAsset.txt";
        byte[] payload = {25, 4, 79};
        try {
            MpqArchiveWriter.create(MpqWriteOptions.defaults().withListfile(false))
                .put(UNIT_MOD, mods.toByteArray()).put(asset, payload).save(map);
            byte[] original = Files.readAllBytes(map);
            try (MpqArchive archive = MpqArchive.open(map, MpqOpenOptions.warcraft3())) {
                Assert.assertTrue(archive.entry("(listfile)").isEmpty());
                Assert.assertEquals(archive.read(asset), payload);
            }

            ObjMerger.Result result = ObjMerger.ofMap(map.toFile()).merge();
            Assert.assertEquals(result.getFiles().keySet(), Set.of(UNIT_MOD));
            Assert.assertEquals(result.getFiles().get(UNIT_MOD), mods.toByteArray());
            Assert.assertTrue(result.getRemovedFiles().isEmpty());

            result.writeToMap(map.toFile());
            Assert.assertEquals(Files.readAllBytes(map), original);
        } finally {
            Files.deleteIfExists(map);
        }
    }

    @Test
    public void editingOneUnitPreservesAnotherUnitsMultilineCell() throws Exception {
        byte[] balance = String.join("\r\n", "ID;PWXL;N;E", "B;X3;Y3;D0", "C;X1;Y1;K\"unitBalanceID\"",
            "C;X2;K\"HP\"", "C;X3;K\"comment(s)\"", "C;X1;Y2;K\"hfoo\"", "C;X2;K100",
            "C;X1;Y3;K\"hrif\"", "C;X2;K200", "C;X3;K\"keep line one;\nand line two\"", "E", "")
            .getBytes(StandardCharsets.UTF_8);
        W3U units = new W3U();
        units.addObj(ObjId.valueOf("hfoo"), null).set(HP, War3Int.valueOf(333));
        ByteArrayOutputStream mods = new ByteArrayOutputStream();
        try (var stream = new Wc3BinOutputStream(mods)) {
            units.write(stream);
        }

        Path map = Files.createTempFile("wc3libs-slk-", ".w3x");
        Path table = Files.createTempFile("wc3libs-unit-balance-", ".slk");
        try {
            Files.write(table, balance);
            Assert.assertEquals(riflemanComment(table), "keep line one;\nand line two");
            MpqArchiveWriter.create(MpqWriteOptions.defaults()).put(UNIT_MOD, mods.toByteArray())
                .put(UNIT_BALANCE, balance).save(map);

            ObjMerger.ofMap(map.toFile()).merge().writeToMap(map.toFile());
            try (MpqArchive archive = MpqArchive.open(map, MpqOpenOptions.warcraft3())) {
                Assert.assertTrue(archive.entry(UNIT_MOD).isEmpty());
                byte[] written = archive.read(UNIT_BALANCE);
                Assert.assertEquals(SlkTable.parse(written).getRow("hfoo").get("HP"), "333");
                Files.write(table, written);
                Assert.assertEquals(riflemanComment(table), "keep line one;\nand line two");
            }
        } finally {
            Files.deleteIfExists(table);
            Files.deleteIfExists(map);
        }
    }

    private static String riflemanComment(Path table) throws Exception {
        return new RawSLK(table.toFile()).getObj(ObjId.valueOf("hrif")).get(FieldId.valueOf("comment(s)")).toString();
    }
}
