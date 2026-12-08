package sle.editor.model

import kotlinx.serialization.json.*
import sle.editor.viewport.Vec2
import java.nio.file.Files
import kotlin.test.*

class TilemapWorkspaceTest {
    private val set = "project-asset://00000003-1111-4111-8111-111111111111"
    private val tile = "00000005-1111-4111-8111-111111111111"
    private fun file() = Files.createTempDirectory("sle-map-workspace-").resolve("World.tilemap.json").also {
        Files.writeString(it, TilemapDocument.empty("World").serialize())
    }

    @Test fun repeatedPlacementsSharePaintAndUndoAcrossSelectionChanges() {
        val path = file(); val scene = SceneWorkspaceState(emptyMap()) { it }
        val first = scene.placeTilemap(path, Vec2(50.0, 70.0))
        val layer = scene.addTileLayer(set)
        assertTrue(scene.paintTiles(layer, mapOf(TileCell(-2, 1) to "0:$tile"), "Paint"))
        val second = scene.placeTilemap(path, Vec2(100.0, 200.0))
        assertEquals("0:$tile", scene.tileLayer(layer)!!.cells[TileCell(-2, 1)])
        assertEquals(Vec2(100.0, 200.0), scene.tileLayer(layer)!!.grid(TilePalette(path.toString(), 16, 16, emptyList())).origin)
        scene.undo() // second placement
        scene.select(first); scene.undo() // paint
        assertTrue(scene.tileLayer(layer)!!.cells.isEmpty())
        scene.redo(); assertEquals("0:$tile", scene.tileLayer(layer)!!.cells[TileCell(-2, 1)])
        scene.saveTilemaps()
        assertFalse(scene.activeTilemap()!!.dirty)
        assertEquals("0:$tile", TileLayerDocument(TilemapDocument.parse(Files.readString(path)).projectedLayers("map").single().jsonObject).cells[TileCell(-2, 1)])
        assertTrue(scene.document().tileLayers.isNullOrEmpty())
        assertEquals(1, scene.entities.size)
        assertNotEquals(first, second)
    }

    @Test fun previewAndScenePersistenceUseDifferentAssetReferences() {
        val path = file(); val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(path)
        val layer = scene.addTileLayer(set); scene.paintTiles(layer, mapOf(TileCell(0, 0) to "0:$tile"), "Paint")
        val saved = Json.parseToJsonElement(scene.serialize()).jsonObject
        val preview = Json.parseToJsonElement(scene.previewSerialize()).jsonObject
        fun asset(root: JsonObject) = root.getValue("entities").jsonArray.single().jsonObject.getValue("components").jsonObject.getValue("Tilemap").jsonObject.getValue("asset").jsonPrimitive.content
        assertEquals(path.toString(), asset(saved)); assertNotEquals(asset(saved), asset(preview))
        assertTrue(TilemapDocument.parse(Files.readString(path)).source.getValue("layers").jsonArray.isEmpty())
    }

    @Test fun deletingLastPlacementStillSavesSharedMapAndUndoRemainsUsable() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        val placing = scene.placeTilemap(path)
        val layer = scene.addTileLayer(set)
        scene.saveTilemaps()
        val baseline = scene.serialize()
        val scenePath = path.resolveSibling("A.scene.json")
        scene.openResolved(baseline, emptyMap(), scenePath)
        scene.select(placing)
        scene.paintTiles(layer, mapOf(TileCell(0, 0) to "0:$tile"), "Paint")
        scene.removeSelected()
        scene.saveTilemaps()
        val reopened = SceneWorkspaceState(emptyMap()) { it }
        reopened.openResolved(baseline, emptyMap(), path.resolveSibling("B.scene.json"))
        assertEquals("0:$tile", reopened.tileLayer(layer)!!.cells[TileCell(0, 0)])
        scene.undo() // restore placement
        scene.undo() // undo paint after save
        assertTrue(scene.activeTilemap()!!.dirty)
        scene.saveTilemaps()
        assertTrue(TileLayerDocument(TilemapDocument.parse(Files.readString(path))
            .projectedLayers("map").single().jsonObject).cells.isEmpty())
    }

    @Test fun switchingScenesRetainsUnreferencedPendingMaps() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(path)
        val layer = scene.addTileLayer(set)
        scene.paintTiles(layer, mapOf(TileCell(0, 0) to "0:$tile"), "Paint")
        scene.removeSelected()
        scene.openResolved(SceneDocument(name = "Other").serialize(), emptyMap(), path.resolveSibling("Other.scene.json"))
        assertTrue(scene.dirty, "A pending shared map must still prompt for save or discard")
        scene.saveTilemaps()
        assertFalse(scene.dirty)
        assertEquals("0:$tile", TileLayerDocument(TilemapDocument.parse(Files.readString(path))
            .projectedLayers("map").single().jsonObject).cells[TileCell(0, 0)])
    }

    @Test fun newSceneDiscardsPendingMapsAndCannotWriteThePreviousProject() {
        val first = file()
        val second = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(first)
        scene.addTileLayer(set)
        scene.newScene() // also the workspace reset used when activating or closing a project
        scene.placeTilemap(second)
        scene.addTileLayer(set)
        scene.saveTilemaps()
        assertTrue(TilemapDocument.parse(Files.readString(first)).source.getValue("layers").jsonArray.isEmpty())
        scene.placeTilemap(first)
        assertTrue(scene.tileLayerDocuments().isEmpty(), "Discarded edits must not return from the draft cache")
    }

    @Test fun failedSaveAfterPlacementDeletionRetainsThePendingDraft() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(path)
        scene.addTileLayer(set)
        val pending = scene.activeTilemap()!!
        scene.removeSelected()
        Files.writeString(path, TilemapDocument.empty("External").serialize())
        assertFailsWith<IllegalArgumentException> { scene.saveTilemaps() }
        assertTrue(pending.dirty)
        assertEquals("External", TilemapDocument.parse(Files.readString(path)).name)
    }

    @Test fun sharedMapEditsSurviveSceneSwitchesAndUndoAfterSave() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(path)
        val layer = scene.addTileLayer(set)
        scene.saveTilemaps()
        val source = scene.serialize()
        val first = path.resolveSibling("A.scene.json")
        val second = path.resolveSibling("B.scene.json")
        scene.openResolved(source, emptyMap(), first)
        scene.paintTiles(layer, mapOf(TileCell(0, 0) to "0:$tile"), "Paint A")
        scene.saveTilemaps()
        scene.openResolved(source, emptyMap(), second)
        assertEquals("0:$tile", scene.tileLayer(layer)!!.cells[TileCell(0, 0)])
        scene.openResolved(source, emptyMap(), first)
        assertTrue(scene.canUndo)
        scene.undo()
        assertTrue(scene.tileLayer(layer)!!.cells.isEmpty())
        assertTrue(scene.dirty)
        scene.redo()
        assertEquals("0:$tile", scene.tileLayer(layer)!!.cells[TileCell(0, 0)])
    }

    @Test fun conversionAcceptsFractionalAlignedOriginsWithoutAcceptingSubcellOffsets() {
        fun fractional(x: Double, id: Int) = JsonObject(legacy(Vec2(x, 0.0), id) + ("pixelsPerUnit" to JsonPrimitive(10)))
        val converted = convertLegacyTilemap("Fractional", JsonArray(listOf(fractional(0.1, 1), fractional(0.3, 2))),
            listOf(TilePalette(set, 1, 1, emptyList())))
        val layers = converted.map.projectedLayers("map").map { TileLayerDocument(it.jsonObject) }
        assertEquals(setOf(TileCell(2, 0)), layers[1].cells.keys)
        assertFailsWith<IllegalArgumentException> {
            convertLegacyTilemap("Misaligned", JsonArray(listOf(fractional(0.1, 1), fractional(0.31, 2))),
                listOf(TilePalette(set, 1, 1, emptyList())))
        }
    }

    @Test fun revisionCapturesMapPaintEvenWhenTheSceneDocumentDoesNotChange() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(path)
        val layer = scene.addTileLayer(set)
        scene.saveTilemaps()
        val before = scene.contentRevision()
        val document = scene.document()
        scene.paintTiles(layer, mapOf(TileCell(0, 0) to "0:$tile"), "Paint")
        assertEquals(document, scene.document())
        assertNotEquals(before, scene.contentRevision(), "Async document/project replacement must detect new map edits")
        val painted = scene.contentRevision()
        scene.saveTilemaps()
        assertEquals(painted, scene.contentRevision(), "Saving must not invalidate an unchanged content snapshot")
    }

    @Test fun mapSelectionBoundsIncludeAtlasRegionOverhang() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        val placing = scene.placeTilemap(path, Vec2(50.0, 70.0))
        val layer = scene.addTileLayer(set)
        scene.paintTiles(layer, mapOf(TileCell(10, 0) to "0:$tile"), "Paint")
        scene.tilemapTileSizes = mapOf((set to tile) to Vec2(32.0, 24.0))
        val bounds = scene.worldDocument(placing).tilemapWorldBounds!!
        assertEquals(Vec2(210.0, 70.0), bounds.min)
        assertEquals(Vec2(242.0, 94.0), bounds.max)
    }

    @Test fun newScenePreservesSavedSceneHistoryWhenThereAreNoMapDrafts() {
        val scene = SceneWorkspaceState(emptyMap()) { it }
        val path = Files.createTempDirectory("sle-history-").resolve("A.scene.json")
        scene.openResolved(SceneDocument(name = "Original").serialize(), emptyMap(), path)
        scene.rename("Saved")
        val source = scene.serialize()
        scene.savedResolved(path, source)
        scene.newScene()
        scene.openResolved(source, emptyMap(), path)
        assertTrue(scene.canUndo, "Map cleanup must not remove ordinary saved scene history")
        scene.undo()
        assertEquals("Original", scene.name)
    }

    @Test fun streamingSettingsUseSharedHistoryAndPersistWithTheMap() {
        val path = file()
        val scene = SceneWorkspaceState(emptyMap()) { it }
        scene.placeTilemap(path)
        scene.setTilemapStreaming("aroundFocus", 8, 1, 3)
        assertEquals("aroundFocus", scene.activeTilemap()!!.document.source.getValue("streaming").jsonObject.getValue("mode").jsonPrimitive.content)
        scene.undo()
        assertEquals("always", scene.activeTilemap()!!.document.source.getValue("streaming").jsonObject.getValue("mode").jsonPrimitive.content)
        scene.redo(); scene.saveTilemaps()
        val saved = TilemapDraft.open(path).document.source.getValue("streaming").jsonObject
        assertEquals(8, saved.getValue("chunkCells").jsonPrimitive.int)
        assertEquals(1, saved.getValue("loadRadius").jsonPrimitive.int)
        assertEquals(3, saved.getValue("unloadRadius").jsonPrimitive.int)
        assertFailsWith<IllegalArgumentException> { scene.setTilemapStreaming("aroundFocus", 8, 4, 2) }
        assertFalse(scene.activeTilemap()!!.dirty)
    }

    private fun legacy(origin: Vec2, id: Int = 1) = buildJsonObject {
        put("id", "%08d-1111-4111-8111-111111111111".format(id)); put("name", "Ground $id")
        put("tileset", set); put("drawOrder", id); put("pixelsPerUnit", 1)
        put("origin", JsonArray(listOf(JsonPrimitive(origin.x), JsonPrimitive(origin.y))))
        put("cells", JsonArray(listOf(buildJsonObject { put("x", 0); put("y", 0); put("tile", tile) })))
    }

    @Test fun conversionRebasesIntegralOffsetsOntoOneMapOrigin() {
        val converted = convertLegacyTilemap("World", JsonArray(listOf(legacy(Vec2(50.0, 70.0)), legacy(Vec2(66.0, 70.0), 2))),
            listOf(TilePalette(set, 16, 16, emptyList())))
        assertEquals(Vec2(50.0, 70.0), converted.translation)
        val layers = converted.map.projectedLayers("map").map { TileLayerDocument(it.jsonObject) }
        assertEquals(setOf(TileCell(0, 0)), layers[0].cells.keys)
        assertEquals(setOf(TileCell(1, 0)), layers[1].cells.keys)
        assertTrue(converted.map.source.getValue("layers").jsonArray.all { "origin" !in it.jsonObject })
    }

    @Test fun conversionRejectsMisalignedOriginsWithoutResampling() {
        assertFailsWith<IllegalArgumentException> {
            convertLegacyTilemap("World", JsonArray(listOf(legacy(Vec2(0.0, 0.0)), legacy(Vec2(1.0, 0.0), 2))),
                listOf(TilePalette(set, 16, 16, emptyList())))
        }
    }
}
