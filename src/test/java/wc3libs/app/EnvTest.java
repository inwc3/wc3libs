package wc3libs.app;

import net.moonlightflower.wc3libs.app.Env;
import net.moonlightflower.wc3libs.bin.Wc3BinInputStream;
import net.moonlightflower.wc3libs.bin.Wc3BinOutputStream;
import net.moonlightflower.wc3libs.bin.app.MMP;
import net.moonlightflower.wc3libs.bin.app.SHD;
import net.moonlightflower.wc3libs.bin.app.W3E;
import net.moonlightflower.wc3libs.bin.app.WPM;
import net.moonlightflower.wc3libs.dataTypes.app.Bounds;
import net.moonlightflower.wc3libs.dataTypes.app.Coords2DF;
import net.moonlightflower.wc3libs.misc.Size;
import org.testng.annotations.Test;
import wc3libs.misc.Wc3LibTest;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class EnvTest extends Wc3LibTest {
    @Test
    public void keepingTerrainBoundsPreservesTheSerializedPathingAndShadowGrids() throws Exception {
        var pathingFile = getFile("wc3data/WPM/war3map_v3_filled.wpm");
        var shadowFile = getFile("wc3data/SHD/war3map_v3_filled.shd");
        try (var pathingInput = new Wc3BinInputStream(pathingFile); var shadowInput = new Wc3BinInputStream(shadowFile);
             var pathingOutput = new Wc3BinOutputStream(new ByteArrayOutputStream());
             var shadowOutput = new Wc3BinOutputStream(new ByteArrayOutputStream())) {
            W3E terrain = new W3E(getFile("wc3data/W3E/war3map_v3_filled.w3e"));
            Env env = new Env(terrain, new SHD(shadowInput), new WPM(pathingInput), new MMP());
            env.setBounds(terrain.getBounds());

            assertEquals(env.getWPM().getPathMap().getWidth(), (terrain.getWidth() - 1) * 4);
            assertEquals(env.getSHD().getShadowMap().getHeight(), (terrain.getHeight() - 1) * 4);
            env.getWPM().write(pathingOutput);
            env.getSHD().write(shadowOutput);
            assertEquals(pathingOutput.getBytes(), Files.readAllBytes(pathingFile.toPath()));
            assertEquals(shadowOutput.getBytes(), Files.readAllBytes(shadowFile.toPath()));
        }
    }

    @Test
    public void resizingKeepsTerrainPathingAndShadowsAtTheSameWorldPosition() {
        Env env = new Env(new Bounds(new Size(3, 3), new Coords2DF(-128F, -128F)));
        Coords2DF location = new Coords2DF(0F, 0F);
        env.getW3E().getByPos(location).setGroundHeight((short) 9000);
        env.getWPM().getPathMap().setByPos(location, 8);
        env.setShadow(location, true);

        env.setBounds(new Bounds(new Size(4, 3), new Coords2DF(-256F, -128F)));

        assertEquals(env.getW3E().getByPos(location).getGroundHeight(), (short) 9000);
        assertEquals(env.getWPM().getPathMap().getByPos(location), Integer.valueOf(8));
        assertTrue(env.getShadow(location));
        assertEquals(env.getWPM().getPathMap().getWidth(), 12);
    }
}
