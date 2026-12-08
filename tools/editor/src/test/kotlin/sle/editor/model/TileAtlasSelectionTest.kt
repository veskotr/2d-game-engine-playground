package sle.editor.model

import sle.editor.project.assets.SpriteRegion
import kotlin.test.*

class TileAtlasSelectionTest {
    private val grid = TilesetGrid(2, 3, 1, 2, 3)
    private val regions = mapOf(
        "0:a" to SpriteRegion("a", "A", 2, 3, 8, 8),
        "0:b" to SpriteRegion("b", "B", 20, 3, 8, 8),
        "0:c" to SpriteRegion("c", "C", 11, 13, 8, 8),
    )
    @Test fun rectangularStampPreservesGapsAndAtlasYDirection() {
        val stamp = atlasStamp("map", 8, 8, grid, regions, TileBounds(TileCell(0, 0), TileCell(2, 1)))!!
        assertEquals(3L, stamp.width); assertEquals(2L, stamp.height)
        assertEquals(mapOf(TileCell(0, 1) to "0:a", TileCell(2, 1) to "0:b", TileCell(1, 0) to "0:c"), stamp.tiles)
        assertFalse(TileCell(1, 1) in stamp.tiles)
    }
    @Test fun singleClickCanSelectOffGridRegionsAndDisambiguateAliases() {
        val irregular = mapOf(
            "0:a" to SpriteRegion("a", "A", 17, 0, 16, 16),
            "0:b" to SpriteRegion("b", "B", 17, 0, 16, 16),
        )
        assertEquals(listOf("0:a", "0:b"), atlasTilesAt(irregular, sle.editor.viewport.Vec2(18.0, 1.0)))
        assertTrue(atlasTilesAt(irregular, sle.editor.viewport.Vec2(33.0, 1.0)).isEmpty())
        assertFailsWith<IllegalArgumentException> {
            atlasStamp("map", 16, 16, TilesetGrid(0, 0, 0, 0, 3), irregular,
                TileBounds(TileCell(0, 0), TileCell(2, 0)))
        }
    }

    @Test fun emptyOrOversizedSelectionCannotBecomeABrush() {
        assertNull(atlasStamp("map", 8, 8, grid, regions, TileBounds(TileCell(2, 1), TileCell(2, 1))))
        assertFailsWith<IllegalArgumentException> {
            atlasStamp("map", 8, 8, grid, regions, TileBounds(TileCell(0, 0), TileCell(1000, 1000)))
        }
    }
    @Test fun brushKeepsMapQualifiedIdentityAcrossTilesets() {
        val other = regions.mapKeys { (id, _) -> id.replace("0:", "1:") }
        val first = atlasStamp("map", 8, 8, grid, regions, TileBounds(TileCell(0, 0), TileCell(0, 0)))!!
        val second = atlasStamp("map", 8, 8, grid, other, TileBounds(TileCell(0, 0), TileCell(0, 0)))!!
        assertEquals("0:a", first.tiles.values.single())
        assertEquals("1:a", second.tiles.values.single())
    }
}
