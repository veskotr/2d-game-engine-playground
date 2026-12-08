# Systems Module

`PrefabPackage` reads versioned `.sleprefab` archives, validates their entries and
materializes asset references into a derived disk cache before `PrefabLoader`
expands the ordinary prefab JSON. See [package format](../topics/PrefabPackages.md).
`readScene` and `SceneLoader` likewise support `.slescene`. `SceneAuthoring`
validates flat editable scenes through shared component codecs, while
`Runtime::loadScenePreview` stages a paused full-scene preview.
`ProjectRuntime` validates project prefab subtrees through the scene codecs,
materializes derived prefab files, then expands UUID-based scene declarations
before canonical scene validation. Both project preview and exported project
loading therefore resolve saved linked prefab changes. See the
[scene editor](../topics/SceneEditor.md).

## Responsibility

Runtime orchestration and per-frame systems.

## Owns

- `Runtime`
- `Context`
- `SceneManager`
- `SceneLoader`
- standalone `engine_app` bootstrap path via `Runtime::registerSceneFromFile()`
- transform, script, state-machine, animation, audio, physics, render, and UI orchestration systems
- `ScriptApiImpl`

## Dependencies

- Core
- Events
- Platform
- Renderer
- Resources
- Scene
- Physics
- Scripting
- UI

## Important Paths

- `EngineModules/Systems/include/sle/engine/`
- `EngineModules/Systems/src/`
- `EngineModules/Systems/CMakeLists.txt`
- `docs/topics/Runtime.md`

Chunk activation uses independent runtime subsystem gates; see [Chunks](../topics/Chunks.md).

SceneLoader and ScriptApiImpl share per-component validation/defaults through
`ComponentRegistry`. SceneComponentAdapter only translates legacy JSON syntax;
Runtime retains native mutation hooks. ComponentAssets normalizes canonical asset
paths for both frontends. See [component rules](../topics/LuaComponents.md).

SceneLoader allocates JSON entities before resolving keyed parent and animator
references. Legacy numeric references are 1-based JSON file positions, remapped on
every load. Invalid links fail staging; see [scene authoring](../topics/Scenes.md).

## Rules

- Systems coordinate modules through `Context`, public APIs, and registry views.
- Keep frame order documented. Resolve world transforms after simulation writes
  and before rendering/UI; physics consumes local dirty flags before this pass.
- Keep the JSON scene/bootstrap path documented when runtime startup changes.
- File-registered scenes load into staging before replacing the live scene.
  Return parse/I/O/type errors to the caller; failures preserve active entities,
  hierarchy, scene name, and event state. Existing `void(Runtime&)` C++ builders
  retain their imperative behavior and do not have this rollback guarantee.
- Add tests for behavior that crosses module boundaries.
- Commit-time Lua teardown follows successful staging, with candidate entity IDs
  reserved before destroy callbacks and the live allocation cursor retained.
- Runtime releases UI caches/default shader references before window/context teardown.

## Update This File When

- Runtime ownership, frame order, scene loading, or system integration changes.

PrefabLoader expands namespaced entity subtrees and component overrides through
SceneLoader::loadData, which also loads top-level scene-root components. Dynamic
instantiation validates before appending and rolls back only new entities on error.
ScriptSystem snapshots and sorts named attachments, initializes due work before
updates, and rechecks lifetime/generation before callbacks.

## Embedded editor preview

`Runtime::initEmbedded()` borrows a host-owned current OpenGL 4.3+ context with
GLAD already loaded. `renderEmbeddedFrame(width, height)` takes physical pixels,
resolves transforms, and renders sprites/debug geometry without advancing
simulation, executing UI behaviors, polling window events, or presenting buffers.
Cached/prepared XML UI can still be drawn. The sandbox camera retains configured
logical dimensions; entity preview frames its authored geometry. All graphics calls and Runtime
destruction require the host context to remain current on its owner thread.
Standalone `init()`/`run()` retain GLFW ownership. The optional Windows editor JNI
target and setup are documented in [the editor README](../../tools/editor/README.md).


Embedded hosts can advance once with `advanceEmbeddedFrame(dt, allowDebugInput)` and draw multiple
Scene/Game snapshots with `drawSceneView(width, height, gameView, fit)`; drawing
never updates simulation, audio, chunk gates, event queues or UI interaction.
UI interactions run once in advance with the gameplay camera, independently of
Scene panel dimensions and draw order. `tickEmbeddedFrame()` and
`renderSceneView()` remain single-view compatibility wrappers; the standalone loop
retains its combined rendering/UI submission order. Input is supplied once through
Platform's host event methods. `setEmbeddedPaused()` freezes gameplay and audio;
draws still present cached UI. Stop recreates Runtime without saving transient
simulation state. Windowed regressions are `integration_runtime_embedded_play_path`
and `integration_embedded_multiview_path`. The editor's durable session owns the
runtime independently of visible shared-context presenters. It snapshots camera
position/viewport/rotation/zoom and letterbox metrics into each published frame;
`getCameraRotation()` is a read-only native accessor for that snapshot. See [frame contracts](../topics/Runtime.md#embedded-gameplay-and-playback-control).


## Entity authoring

`EntityAuthoring` exposes writable component defaults/enum choices, validates
single-entity prefab JSON, and normalizes accepted legacy syntax plus omitted
defaults for editing. It reuses ComponentRegistry and SceneComponentAdapter;
WorldTransform/ChunkMap and derived/native fields are not offered as authorable
components. Authoring metadata/validation do not require a Lua VM or GL context.
The Kotlin editor owns document state and atomic file saves; no runtime snapshot
is serialized. See [entity editor](../../tools/editor/README.md).


`EntityPreviewSystem` owns preview camera framing and grid/origin/sprite-bound
render commands. `Runtime::loadEntityPreview` uses validated staged in-memory JSON
rather than a file round trip; `renderEntityPreview` never advances gameplay.
The desktop inspector generates UUID keys for new documents and exposes only the
name; legacy keys remain valid and are preserved on open. Preview edits suppress
scene gameplay lifecycle notifications so paused editing cannot queue an event
backlog. `integration_entity_preview_path` exercises pixels, edits and isolation.


## Project runtime

`ProjectRuntime` owns read-only descriptor/sidecar discovery and resolved launch
snapshots in Systems. `Runtime::startProject` registers scene key/UUID aliases,
sets game dimensions/settings and Lua module roots, then loads the startup UUID.
Both the editor worker/JNI handoff and `engine_app --project` share this resolver.
Deferred scene loads use the resolved documents; dynamic engine asset operations
resolve through the runtime-owned project context. Derived prefab JSON lives in
unique disposable `.sle/runtime` folders. No lower module depends on Systems and
native launch does not assign metadata or rewrite source files. See
[projects](../topics/Projects.md#run-the-whole-project).

`ProjectRuntime::openPackages` mounts ordered `.slepkg` game packages into the
same resolver as several asset roots. `GameConfig` loads `engine.json` /
`config.json`, either with scene lists or with a `packages` list. Package
archives share the STORED ZIP reader (`src/StoredZip.*`) with prefab packages,
and `src/GamePackage.*` unpacks them into a verified content-keyed cache. See
[game packages](../topics/GamePackages.md).

Scene/Project Play passes `allowDebugInput=false` so Game F3 cannot toggle the
editor debug HUD. The default remains true for Sandbox/legacy hosted callers;
standalone input policy is unchanged. Docking and presenter lifetime are editor
responsibilities; see the [workspace guide](../topics/EditorWorkspace.md).

Dynamic prefab instantiation retains existing map placements and forwards runtime
asset resolution to both staging and live loading. Declared tilesets are validated
even for maps without layers, so broken replacements fail before publication.

`TilemapLoader` validates shared map assets and resolves their tileset-qualified
cells into local runtime partitions. Placement views apply current entity
translation consistently to rendering, preview bounds, and terrain collision;
see [tilemap placement](../topics/Scenes.md#tilemap-assets-and-placement).
`TilemapStreamingSystem` selects per-placement chunk residency around the game
camera before physics, with a larger retention radius. Rendering consumes that
residency; paused/new placements initialize from the game camera even if Scene
renders first. Full authoring and streamed Game views retain separate render caches.
Local models and merged collision polygons use content signatures, so direct
resolved-data edits invalidate only affected chunks. Both systems expose cumulative
`geometryBuildCount()` diagnostics; translations and unchanged frames reuse geometry.
Source cells and textures remain resident; this is derived-resource streaming.
