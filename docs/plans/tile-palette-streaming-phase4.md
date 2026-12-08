# Phase 4: Tile Palette and chunk streaming

> Execute inline with superpowers:executing-plans, using regression-first changes and one independent final review.

**Goal:** Paint rectangular atlas stamps from multiple tilesets through the dockable palette, configure native-map streaming, and reuse chunk drawing/collision geometry.

**Spec:** T1/T3 and Phase 4 of [the approved polish design](polish-tiles-cameras-launcher.md). The user requested Phase 4 on 2026-12-07.

**Architecture:** Keep the existing Tile Palette panel ID and authoring/history owners. Systems owns per-placement streaming and geometry caches; Renderer continues to consume ordinary commands. Parsed map cells/atlas assets stay resident; streaming evicts derived chunk commands and terrain bodies, not authored cells or whole textures.

## Decisions and constraints

- Retain the native map v1 contract and translation-only placement. `always` remains the default; `aroundFocus` uses square chunk windows around the game camera center in map-local coordinates. Load at `loadRadius`, retain previously resident chunks through `unloadRadius`; floor negative coordinates and use wide arithmetic for differences.
- Authoring previews show all map data and do not let an editor camera alter gameplay collision residency. Game view/rendering consumes the residency chosen before physics. Existing inline/Tiled layers keep their camera-driven behavior.
- Native map placement state contains streaming configuration and resident chunk coordinates. Physics and rendering use the same set. A placement translation changes focus-local coordinates; destroying/replacing a placement drops its cached resources.
- Cache local render models and merged collision polygons per chunk. Content signatures detect edits through existing mutable scene data; unchanged frames do not rebuild geometry. Translation, shader/sorting changes, and camera movement do not rebuild local geometry. Stream-out evicts geometry; stream-in rebuilds once.
- The palette remains the existing dockable/detachable tool. For native maps the brush selector lists only that map's tilesets, with an explicit project-tileset Add action. An atlas grid supports click/rectangle selection and zoom. A rectangular stamp preserves grid gaps and atlas-to-world Y direction. Keep existing legacy authoring controls and keyboard modes.
- Streaming controls edit the shared map draft through scene history, with existing conflict-safe save/reload behavior. No dependencies or activity-level/tag-focus API; phases 5–10 remain separate.
- Continue the existing feature checkout. Validated Phase 3 was committed as `20a9f9e` before new work. On 2026-12-08 the user requested committing and pushing all completed work to the feature branch; no merge or release publication was requested.

## Review focus

1. Repeated/parented/moving placements and negative/extreme chunk coordinates must keep independent render/physics residency.
2. Scene reload, prefab spawn, Lua replacement/removal, and texture recreation must not reuse stale cache ownership.
3. Editor Scene and Game cameras must not cause different collision/render streaming windows or one view to unload another's data.
4. Rectangular atlas selection must preserve sparse cells, keyed tileset identity, margins/spacing and top-to-bottom atlas orientation.
5. Save/reload, undo, project replacement, and panel detachment must preserve map edits and reject stale callbacks.

## Task 1: Streaming state and runtime ownership

Files: Scene `TileLayer.hpp`; Systems `TilemapLoader.*`, `TilemapPlacement.hpp`, new `TilemapStreamingSystem.*`, `SceneLoader.cpp`, `ScriptApiImplComponents.cpp`, `Runtime.cpp`, `RenderSystem.cpp`, `TileCollisionSystem.cpp`, Systems CMake; native streaming integration test and existing map tests.

Interface: `TilemapPlacement` owns streaming settings, a set of resident `TileCoordinate`s and an initialized flag. `TilemapStreamingSystem::update(Scene&, glm::vec2 focus)` computes residents. Resolved loader output carries settings to scene and Lua entry points. Layer views expose residency; consumers never select different native windows independently.

- [x] Add failing native tests for loading parsed aroundFocus configuration, load/unload hysteresis, negative focus, repeated placements and movement; prove matching collision count and always mode.
- [x] Implement state/update and runtime ordering. Preview bypasses streaming; gameplay chooses focus before physics and reuses it during render.
- [x] Build `integration_tilemap_streaming_path` and existing scene/collision targets, then anchored CTest. Expected: all pass without a window.

## Task 2: Derived chunk geometry caches

Files: new Systems chunk signature/render cache helpers; `RenderSystem.hpp/.cpp`, `TileCollisionSystem.hpp/.cpp`; native cache tests and pixel rendering regression.

Interface: local render commands and collision polygon cache entries use placement/layer/chunk keys plus signatures of source geometry. Expose read-only build counts for runtime performance diagnosis; no engine/editor behavior depends on them.

- [x] Add failing tests showing unchanged updates and pure translation retain geometry; editing a chunk, changing collision geometry, or stream-in rebuilds only affected chunks.
- [x] Cache models/polygons, remove stale entries at frame end/scene clear, keep existing view/cell culling and draw order.
- [x] Run native scene/collision/cache tests and Windows pixel rendering. Record a bounded large-map update measurement and build counts; timing is diagnostic, not a flaky correctness threshold.

## Task 3: Palette atlas, stamps and streaming authoring

Files: editor model `TilemapDocument.kt`, `SceneWorkspaceState.kt`; viewport `TileTool.kt`; new atlas selection helper and palette atlas composable; `TilePaintingControls.kt`; focused model/tool tests and fresh-map desktop smoke.

Interface: pure atlas selection produces `TilePattern` with qualified IDs and sparse map-local offsets. `TilePaintingState` accepts validated brush patterns without replacing the clipboard. Map streaming updates are validated immutable document changes recorded in scene history.

- [x] Add failing unit tests for 2D/sparse atlas stamps, Y orientation, bounds/selection limits, two tilesets with identical UUIDs, scene switches, and streaming edit/undo/save/reopen.
- [x] Replace the native-map horizontal thumbnail list with a zoomable atlas rectangle picker and map tileset selector. Keep legacy controls compatible. Add streaming mode/radii/chunk-size controls using existing form components.
- [x] Verify menu/T/select-placement opening, docked/detached hosting and narrow docks; run focused then full editor suite and desktop palette smoke.

## Task 4: Integration, docs and final review

- [x] Exercise camera movement across chunk boundaries, shared maps and movement with runtime native/pixel checks; export/reopen persisted streaming configuration.
- [x] Update affected Scene/Systems/Chunk docs, editor README and HTML tilemap guide (use the guide skill); increment feature versions once.
- [x] Build changed native targets before CTest; run Linux nonwindowed integrations and full editor unit suite. Run Windows fresh-map/palette, legacy painting, docking and export smokes when available.
- [x] Independent whole-change review, one focused fix pass with regressions, and current validation record. Preserve any environmental limitations explicitly.

## Progress

2026-12-07: Read approved Phase 4 design and current runtime/palette paths. Phase 3 checkpoint committed. Starting Task 1.


## Completion and validation — 2026-12-08

Implementation is complete. Native-map authoring now has map-only source choices,
an explicit Add action, a zoomable atlas rectangle picker, a layer list and shared
streaming settings. Empty maps expose streaming controls; Add is disabled when all
valid sets are attached. Single picks use actual rectangles, including off-grid
regions; aliased regions offer a tile choice. Rectangle stamps preserve gaps and
atlas Y orientation and reject incompatible grid layouts. One pointer gesture
handler owns tap/drag selection so scrolling cannot overwrite a rectangle as a tap.

Systems owns independent per-placement game-camera residency and local geometry
caches. `always` preserves off-camera collision. `aroundFocus` uses load/unload
hysteresis, current composed translation and the same fractional cell metric as
placement. Paused maps initialize from the game camera even if Scene draws first.
Authoring and streamed views have separate warm caches and both drop stale source
keys. Cached scale/UV data is reused; translated centers are evaluated after large
local/placement coordinates cancel, preserving the old render semantics.

Independent review finished after its initial usage-limit interruption. All seven
reported findings (one P1, six P2) were addressed in a focused fix pass. Native
regressions were observed failing before the fixes: fractional chunk boundary,
dual-view cache thrash, Scene-first focus and extreme translated pixels. Atlas
compatibility and actual desktop cases cover the other fixes. Full current editor
and native checks passed after the fixes.

Commands/results actually run:

- Installed Linux Gradle 9.5.1 from `tools/editor`, `-g /tmp/sle-cross-gradle test
  --offline --no-daemon --console=plain --project-cache-dir /tmp/sle-phase3-project-cache
  -PsleBuildDir=/tmp/sle-phase3-editor-build`: **561 tests, no failures/errors/skips**.
  Final log: `/tmp/sle-phase4-editor-final.log`.
- `cmake --build /tmp/sle-runtime-session1 --parallel 4` passed. Then
  `ctest --test-dir /tmp/sle-runtime-session1 -L integration -LE windowed --output-on-failure`:
  **66/66 passed**. Logs: `/tmp/sle-phase4-native-full-{build,tests}.log`.
- Windows Debug rebuilt `sle_editor_native` and all five tilemap test targets;
  `ctest --test-dir build/debug -C Debug -R '^integration_tilemap_(scene|collision|render|streaming|geometry_cache)_path$' --output-on-failure`:
  **5/5 passed**, including actual framebuffer pixels for Scene-first focus and
  extreme translated centers. Log: `/tmp/sle-phase4-windows-native-final.log`.
- The cache diagnostic submits **32,768 cells in 128 chunks** and confirms **zero
  additional geometry builds in warm frames**. One Linux run measured 2.69 ms cold
  and 2.26 ms warm submission; timings are diagnostic, with no flaky time threshold.
  Content signatures still inspect resolved cell data; this is not GPU-resident
  whole-map rendering. Read-only `geometryBuildCount()` is available on both systems.
- Windows editor `gradlew.bat --offline --no-daemon --console=plain
  -PsleBuildDir=C:\projects\engine\build\phase3-editor-windows run --args=<smoke>`:
  Dark fresh-map/atlas/two-tileset paint/save/reopen/conversion and legacy painting
  passed. The fixture copies a v2 tileset retaining identical tile UUIDs, then uses
  the map-qualified source selector to paint both on the same layer.
- `--project-distribution-smoke` passed with a native shared map saved as
  `aroundFocus`, `chunkCells=8`, `loadRadius=1`, `unloadRadius=2`; it checks the saved
  package contents and relocated startup without the source atlas. Combined Dark,
  painting and export log: `/tmp/sle-phase4-desktop-final.log`.
- Light `--fresh-tilemap-smoke` passed, including the same atlas/mixed-source flow
  and explicit palette detach/redock while preserving brush and document state.
  Log: `/tmp/sle-phase4-light-final.log`.
- The first existing `--docking-workspace-smoke` run missed its Details tab merge.
  The retry passed the full interactive/detached/multiview/close/restore sequence:
  `/tmp/sle-phase4-docking-retry.log` (45 seconds, exit 0). No docking implementation
  was changed.
- Windows Release `sle_runtime_bundle` rebuilt. Linux Release `engine_app` rebuilt
  and staged with the normal CMake bundler using the existing cached source notices
  (same local setup as Phase 3). Both runtimes report **0.36.0**; editor **0.37.0**.
- `python3 docs/guide/check_links.py`: **574 references, zero broken**.
  `git -c core.whitespace=cr-at-eol diff --check` passes. Existing CRLF files retained.

Desktop diagnosis: initial atlas checks used an incorrect horizontal expectation
for the vertical fixture, then encountered transient canvas measurements and user
window-close events. Guarded visible bounds, guaranteed mouse release and a mouse-idle
validation interval made targeting reliable. The genuine tap/drag overlap was fixed
with one consumed pointer gesture; the complete Dark and Light cases now pass.

The guide screenshot `images/tile-palette-atlas.png` shows the real Windows native
palette in Dark Forest at 400% zoom with one layer and the Streaming form collapsed.
Existing guide URLs/heading IDs remain intact. No installer or hosted release was
published, and no separate human/manual editor session was performed.

Scope/limits: parsed authored cells and atlas textures remain resident; Game-derived
chunk models and collision bodies stream. Full-map authoring caches intentionally
remain separate and warm. Activity levels, tag-based focus, lifecycle callbacks and
later camera changes remain phases 5–7. The earlier minor Lua map replacement texture
sampling inconsistency was not changed. Phase 3 remains checkpointed at `20a9f9e`;
On 2026-12-08 the user requested committing all Phase 4 changes and pushing the current feature branch, including the Phase 3 checkpoint. No merge or release publication is included.
