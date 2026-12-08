package sle.editor.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import sle.editor.model.*
import sle.editor.project.OpenedProject
import sle.editor.project.assets.*
import sle.editor.ui.controls.*
import sle.editor.ui.theme.*
import sle.editor.viewport.Vec2
import sle.editor.ui.dialog.EditorPrompts
import kotlin.math.*

/** A bounded atlas canvas; I/O and selection conversion finish before publishing a brush. */
@Composable
internal fun TileAtlasPicker(project: OpenedProject, source: TilePaletteOption, revision: Any?,
    reference: String, setKey: Int?, selected: TilePattern?, choose: (TilePattern) -> Unit,
    failure: (String) -> Unit, measured: Modifier = Modifier) {
    val colors = LocalEditorColors.current
    val metrics = LocalEditorMetrics.current
    val density = LocalDensity.current.density
    val palette = source.palette ?: return
    val grid = source.grid ?: TilesetGrid(0, 0, 0, 0, 1)
    val regions = remember(source.regions, setKey) {
        source.regions.mapKeys { (id, _) -> if (setKey == null) id else "$setKey:$id" }
    }
    val latestChoose by rememberUpdatedState(choose)
    val latestFailure by rememberUpdatedState(failure)
    val bitmap by produceState<ImageBitmap?>(null, project.file, source.atlas, revision) {
        value = null
        try {
            value = withContext(Dispatchers.IO) {
                val atlas = source.atlas ?: return@withContext null
                readTileAtlasImage(project, atlas).toComposeImageBitmap()
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            latestFailure(e.message ?: "Could not load atlas")
        }
    }
    var requestedZoom by remember(project.file, source.path) { mutableStateOf(4f) }
    var begin by remember(project.file, source.path) { mutableStateOf<Offset?>(null) }
    var end by remember(project.file, source.path) { mutableStateOf<Offset?>(null) }
    val image = bitmap
    EditorFormRow("Atlas zoom") {
        EditorSelect("Atlas zoom", "${(requestedZoom * 100).roundToInt()}%", listOf("25%", "50%", "100%", "200%", "400%"),
            { requestedZoom = it.removeSuffix("%").toFloat() / 100 }, Modifier.weight(1f), showLabel = false)
    }
    EditorLabel("Click a tile or drag a rectangle to make a stamp.", color = colors.textSecondary)
    if (image == null) { EditorLabel("Loading atlas…"); return }
    val zoom = tilesetAtlasZoom(image.width, image.height, density, requestedZoom)
    val scale = zoom * density
    fun cell(point: Offset) = TileCell(
        floor((point.x / scale - grid.marginX) / (palette.width.toDouble() + grid.spacingX)).toInt().coerceAtLeast(0),
        floor((point.y / scale - grid.marginY) / (palette.height.toDouble() + grid.spacingY)).toInt().coerceAtLeast(0))
    fun select(a: Offset, b: Offset) {
        runCatching { atlasStamp(reference, palette.width, palette.height, grid, regions, TileBounds.between(cell(a), cell(b))) }
            .onSuccess { it?.let(latestChoose) }.onFailure { latestFailure(it.message ?: "Invalid atlas selection") }
    }
    fun selectOne(point: Offset) {
        val ids = atlasTilesAt(regions, Vec2((point.x / scale).toDouble(), (point.y / scale).toDouble()))
        val id = when (ids.size) {
            0 -> return
            1 -> ids.single()
            else -> {
                val choices = ids.associateBy { id ->
                    val name = palette.tiles.firstOrNull { it.id == id.substringAfter(':') }?.name ?: "Tile"
                    "$name · $id"
                }
                EditorPrompts.select("Choose Tile", "Several tiles share this atlas region", choices.keys.toList(), confirm = "Select")
                    ?.let(choices::getValue) ?: return
            }
        }
        latestChoose(TilePattern(reference, mapOf(TileCell(0, 0) to id)))
    }
    Box(Modifier.fillMaxWidth().height(180.dp).background(colors.viewportBackground).clipToBounds()
        .horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState())) {
        Canvas(Modifier.size((image.width * zoom).dp, (image.height * zoom).dp).then(measured)
            .pointerInput(project.file, source.path, regions, grid, scale, reference) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.type == PointerType.Mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                    down.consume()
                    begin = down.position; end = down.position
                    var moved = false
                    try {
                        var pressed = true
                        while (pressed) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            end = change.position
                            moved = moved || (change.position - down.position).getDistance() > 1f
                            change.consume()
                            pressed = change.pressed
                            if (!pressed) {
                                if (moved) select(down.position, change.position) else selectOne(change.position)
                            }
                        }
                    } finally { begin = null; end = null }
                }
            }) {
            drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.None)
            val selectedIds = selected?.tiles?.values.orEmpty().toSet()
            for ((id, region) in regions) {
                val origin = Offset(region.x * scale, region.y * scale)
                val extent = Size(region.width * scale, region.height * scale)
                if (id in selectedIds) drawRect(colors.selectedBackground.copy(alpha = .4f), origin, extent)
                drawRect(if (id in selectedIds) colors.selectionOutline else colors.border, origin, extent,
                    style = Stroke(metrics.borderWidth.toPx()))
            }
            begin?.let { a -> end?.let { b ->
                drawRect(colors.selectionOutline, Offset(min(a.x, b.x), min(a.y, b.y)),
                    Size(abs(a.x - b.x), abs(a.y - b.y)), style = Stroke(metrics.focusBorderWidth.toPx()))
            } }
        }
    }
}
