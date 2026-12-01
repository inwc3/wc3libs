package wc3libs.bin.app;

import net.moonlightflower.wc3libs.bin.app.W3F;
import net.moonlightflower.wc3libs.dataTypes.app.LoadingScreenBackground;
import org.testng.annotations.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;

public class W3FTest {
    @Test
    public void newCampaignWritesWithUsableDefaults() throws Exception {
        var path = Files.createTempFile("wc3libs-w3f", ".w3f");
        try {
            new W3F().write(path.toFile());
            W3F campaign = new W3F(path.toFile());
            assertSame(campaign.getUIRace(), W3F.UIRace.HUMAN);
            assertNull(campaign.getCampaignBackground());
            assertNull(campaign.getMinimapPath());
        } finally {
            Files.delete(path);
        }
    }

    @Test
    public void presetBackgroundZeroSurvivesAReadWriteCycle() throws Exception {
        var path = Files.createTempFile("wc3libs-w3f", ".w3f");
        try {
            W3F initial = new W3F();
            initial.setUIRace(W3F.UIRace.ORC);
            initial.setCampaignBackground(LoadingScreenBackground.PresetBackground.TUTORIAL);
            initial.write(path.toFile());
            byte[] written = Files.readAllBytes(path);
            W3F reloaded = new W3F(path.toFile());
            assertSame(reloaded.getCampaignBackground(), LoadingScreenBackground.PresetBackground.TUTORIAL);
            reloaded.write(path.toFile());
            assertEquals(Files.readAllBytes(path), written);
        } finally {
            Files.delete(path);
        }
    }

    @Test
    public void preservesAnUnrecognizedRaceIndex() throws Exception {
        var path = Files.createTempFile("wc3libs-w3f", ".w3f");
        try {
            new W3F().write(path.toFile());
            byte[] written = Files.readAllBytes(path);
            // The default campaign ends with the UI race and two empty map tables.
            ByteBuffer.wrap(written).order(ByteOrder.LITTLE_ENDIAN).putInt(written.length - 12, 42);
            Files.write(path, written);
            W3F campaign = new W3F(path.toFile());
            assertNull(campaign.getUIRace());
            campaign.write(path.toFile());
            assertEquals(Files.readAllBytes(path), written);
        } finally {
            Files.delete(path);
        }
    }
}
