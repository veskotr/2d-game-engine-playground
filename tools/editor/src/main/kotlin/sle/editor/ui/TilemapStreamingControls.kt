package sle.editor.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.serialization.json.*
import sle.editor.model.SceneWorkspaceState
import sle.editor.model.TilemapDraft
import sle.editor.ui.controls.*
import sle.editor.ui.theme.*

@Composable
internal fun TilemapStreamingControls(scene: SceneWorkspaceState, map: TilemapDraft, measured: (String) -> Modifier = { Modifier }) {
    val saved = map.document.source.getValue("streaming").jsonObject
    var expanded by remember(map.path) { mutableStateOf(false) }
    var mode by remember(map.path, saved) { mutableStateOf(saved.getValue("mode").jsonPrimitive.content) }
    var chunk by remember(map.path, saved) { mutableStateOf(TextFieldValue(saved.getValue("chunkCells").jsonPrimitive.content)) }
    var load by remember(map.path, saved) { mutableStateOf(TextFieldValue(saved.getValue("loadRadius").jsonPrimitive.content)) }
    var unload by remember(map.path, saved) { mutableStateOf(TextFieldValue(saved.getValue("unloadRadius").jsonPrimitive.content)) }
    val valid = chunk.text.toIntOrNull() in 1..1024 && load.text.toIntOrNull() in 0..1024 &&
        unload.text.toIntOrNull()?.let { it in (load.text.toIntOrNull() ?: 1025)..1024 } == true
    EditorButton(if (expanded) "Hide Streaming" else "Streaming…", { expanded = !expanded }, style = EditorButtonStyle.Ghost, modifier = measured("TilemapStreaming"))
    if (!expanded) return
    Column(verticalArrangement = Arrangement.spacedBy(LocalEditorMetrics.current.gap)) {
        EditorFormRow("Mode") {
            val names = mapOf("Always loaded" to "always", "Around focus" to "aroundFocus")
            EditorSelect("Streaming mode", names.entries.first { it.value == mode }.key, names.keys.toList(),
                { mode = names.getValue(it) }, Modifier.weight(1f), showLabel = false)
        }
        EditorFormRow("Cells per chunk") { EditorTextField(chunk, { chunk = it }, "Cells per chunk", Modifier.weight(1f), numeric = true, invalid = chunk.text.toIntOrNull() !in 1..1024) }
        EditorFormRow("Load radius", help = "Chunks around the game camera center") {
            EditorTextField(load, { load = it }, "Load radius", Modifier.weight(1f), numeric = true, enabled = mode == "aroundFocus", invalid = load.text.toIntOrNull() !in 0..1024)
        }
        EditorFormRow("Unload radius", help = "Retain loaded chunks through this radius; must be at least the load radius") {
            EditorTextField(unload, { unload = it }, "Unload radius", Modifier.weight(1f), numeric = true, enabled = mode == "aroundFocus", invalid = !valid)
        }
        EditorButton("Apply Streaming", {
            if (scene.activeTilemap() !== map) return@EditorButton
            runCatching { scene.setTilemapStreaming(mode, chunk.text.toInt(), load.text.toInt(), unload.text.toInt()) }
                .onFailure { scene.error = it.message }
        }, enabled = valid, modifier = measured("TilemapStreamingApply"))
    }
}
