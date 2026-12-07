package sle.editor.model

import kotlinx.serialization.json.*
import java.nio.file.Files
import kotlin.test.*

class TilemapDraftTest {
    @Test fun externalEditsAndChangedIdentityCannotOverwriteSharedDraft() {
        val folder = Files.createTempDirectory("sle-map-draft-")
        val path = folder.resolve("World.tilemap.json")
        Files.writeString(path, TilemapDocument.empty("World").serialize())
        val draft = TilemapDraft.open(path)
        draft.document = TilemapDocument.empty("Changed")
        assertTrue(draft.dirty)
        Files.writeString(path, "external bytes")
        assertFailsWith<IllegalArgumentException> { draft.save() }
        assertTrue(draft.dirty)
        assertEquals("external bytes", Files.readString(path))
    }

    @Test fun largeAcceptedMapRemainsReadableAfterPreviewAndSave() {
        val path = Files.createTempDirectory("sle-large-map-").resolve("World.tilemap.json")
        Files.writeString(path, TilemapDocument.empty("World").serialize())
        val draft = TilemapDraft.open(path)
        val cells = (0 until 100000).joinToString(",") {
            """{"x":$it,"y":0,"set":0,"tile":"00000005-1111-4111-8111-111111111111"}"""
        }
        val source = """{"format":"sle-tilemap","version":1,"name":"Large",
            "grid":{"cellWidth":16,"cellHeight":16,"pixelsPerUnit":1},
            "streaming":{"mode":"always","chunkCells":32,"loadRadius":2,"unloadRadius":3},
            "tilesets":[{"key":0,"asset":"project-asset://00000003-1111-4111-8111-111111111111"}],
            "layers":[{"id":"11111111-1111-4111-8111-111111111111","name":"Ground","drawOrder":0,
            "visible":true,"locked":false,"collision":true,"cells":[$cells]}]}"""
        draft.document = TilemapDocument.parse(source)
        val preview = draft.previewPath()
        assertTrue(Files.size(preview) <= 16 * 1024 * 1024, "Preview encoding must remain within the map reader's limit")
        draft.save()
        assertFalse(draft.dirty)
        assertEquals(100000, TilemapDraft.open(path).document.source.getValue("layers")
            .jsonArray.single().jsonObject.getValue("cells").jsonArray.size)
    }

    @Test fun explicitReloadRecoversFromExternalChanges() {
        val path = Files.createTempDirectory("sle-map-reload-").resolve("World.tilemap.json")
        Files.writeString(path, TilemapDocument.empty("World").serialize())
        val draft = TilemapDraft.open(path)
        draft.document = TilemapDocument.empty("Draft")
        Files.writeString(path, TilemapDocument.empty("External").serialize())
        draft.reload()
        assertEquals("External", draft.document.name)
        assertFalse(draft.dirty)
        draft.document = TilemapDocument.empty("Edited")
        draft.save()
        assertEquals("Edited", TilemapDocument.parse(Files.readString(path)).name)
    }

    @Test fun previewUsesImmutableCopiesAndSaveRetainsUndoableDocumentValues() {
        val path = Files.createTempDirectory("sle-map-preview-").resolve("World.tilemap.json")
        Files.writeString(path, TilemapDocument.empty("World").serialize())
        val draft = TilemapDraft.open(path)
        val original = draft.document
        val first = draft.previewPath()
        draft.document = TilemapDocument.empty("Changed")
        val second = draft.previewPath()
        assertNotEquals(first, second)
        assertEquals(original, TilemapDocument.parse(Files.readString(first)))
        draft.save(); assertFalse(draft.dirty)
        draft.document = original; assertTrue(draft.dirty)
        draft.save()
        assertEquals(original, TilemapDocument.parse(Files.readString(path)))
    }
}
