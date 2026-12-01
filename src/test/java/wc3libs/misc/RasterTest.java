package wc3libs.misc;

import net.moonlightflower.wc3libs.bin.app.SHD;
import net.moonlightflower.wc3libs.bin.app.W3E;
import net.moonlightflower.wc3libs.bin.app.WPM;
import net.moonlightflower.wc3libs.dataTypes.app.Bounds;
import net.moonlightflower.wc3libs.dataTypes.app.Coords2DF;
import net.moonlightflower.wc3libs.misc.Id;
import net.moonlightflower.wc3libs.misc.PathMap;
import net.moonlightflower.wc3libs.misc.Size;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class RasterTest {
    @Test
    public void clonesPreserveIndependentTerrainPathingAndShadowData() throws Exception {
        Bounds bounds = new Bounds(new Size(2, 1));
        W3E terrain = new W3E(bounds);
        terrain.setTileset('L');
        terrain.setCustomTilesetFlag(1);
        terrain.setGroundTile(0, Id.valueOf("Ldrt"));
        W3E.Tile tile = new W3E.Tile();
        tile.setGroundHeight((short) 9000);
        terrain.set(0, tile);
        W3E copy = terrain.clone();
        assertEquals(copy.getTileset(), 'L');
        assertEquals(copy.getCustomTilesetUsedFlag(), 1);
        assertEquals(copy.getGroundTile(0), Id.valueOf("Ldrt"));
        assertEquals(copy.get(0).getGroundHeight(), (short) 9000);
        copy.get(0).setGroundHeight((short) 100);
        assertEquals(terrain.get(0).getGroundHeight(), (short) 9000);

        PathMap path = new PathMap(bounds);
        path.set(0, 2);
        path.set(1, 4);
        WPM wpm = new WPM(path);
        assertEquals(wpm.clone().getPathMap().get(1), Integer.valueOf(4));

        SHD shadow = new SHD(bounds);
        shadow.getShadowMap().set(0, true);
        assertTrue(shadow.clone().getShadowMap().get(0));
    }

    @Test
    public void positionalResizeKeepsOnlyCellsInTheOverlap() {
        Bounds before = new Bounds(new Size(3, 2));
        SHD shadow = new SHD(before);
        shadow.getShadowMap().set(0, true);
        shadow.getShadowMap().set(5, true);
        shadow.setBounds(new Bounds(new Size(2, 2), new Coords2DF(48F, 0F)), true);
        assertFalse(shadow.getShadowMap().get(0), "the source cell fell outside the new bounds");
        assertTrue(shadow.getShadowMap().get(2), "the rightmost source cell is now on the left");
        assertFalse(shadow.getShadowMap().get(3), "an uncovered cell starts clear");
    }
}
