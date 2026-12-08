package sle.editor.model

import sle.editor.project.assets.SpriteRegion
import sle.editor.viewport.Vec2

internal fun atlasTilesAt(regions: Map<String, SpriteRegion>, point: Vec2): List<String> =
    regions.filterValues { point.x >= it.x && point.x < it.x.toDouble() + it.width &&
        point.y >= it.y && point.y < it.y.toDouble() + it.height }.keys.toList()

/** Atlas rows run down; map-local stamp Y runs up. Empty slots remain gaps. */
internal fun atlasStamp(reference: String, tileWidth: Int, tileHeight: Int, grid: TilesetGrid,
    regions: Map<String, SpriteRegion>, bounds: TileBounds): TilePattern? {
    require(tileWidth > 0 && tileHeight > 0 && bounds.minimum.x >= 0 && bounds.minimum.y >= 0 && bounds.editableSize) {
        "Select at most 65,536 atlas cells"
    }
    val strideX = tileWidth.toLong() + grid.spacingX
    val strideY = tileHeight.toLong() + grid.spacingY
    val cells = linkedMapOf<TileCell, String>()
    for ((id, region) in regions) {
        val x = region.x.toLong() - grid.marginX
        val y = region.y.toLong() - grid.marginY
        if (x < 0 || y < 0) continue
        val column = x / strideX; val row = y / strideY
        if (column !in bounds.minimum.x.toLong()..bounds.maximum.x.toLong() ||
            row !in bounds.minimum.y.toLong()..bounds.maximum.y.toLong()) continue
        require(x % strideX == 0L && y % strideY == 0L) { "Some tiles are off-grid; click one tile or reslice before selecting a rectangular stamp" }
        val local = TileCell((column - bounds.minimum.x).toInt(), (bounds.maximum.y - row).toInt())
        require(cells.put(local, id) == null) { "More than one tile occupies an atlas grid cell; reslice the tileset" }
    }
    return if (cells.isEmpty()) null else TilePattern(reference, cells, bounds.width, bounds.height)
}
