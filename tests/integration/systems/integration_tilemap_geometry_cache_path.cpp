#include <sle/engine/RenderSystem.hpp>
#include <sle/engine/TileCollisionSystem.hpp>
#include <sle/scene/Scene.hpp>
#include <sle/scene/components/TilemapComponent.hpp>
#include <sle/scene/components/Transform.hpp>
#include <sle/physics/PhysicsWorld.hpp>
#include <sle/renderer/Renderer.hpp>
#include <sle/events/EventBus.hpp>
#include <chrono>
#include <iostream>
#include <stdexcept>

namespace {
int failures = 0;
void check(bool value, const char* message) { if (!value) { std::cerr << message << '\n'; ++failures; } }
}
int main() try {
    sle::entity::Scene scene;
    auto owner = scene.createEntity();
    scene.getRegistry().addComponent<sle::components::TilemapComponent>(owner, "map", 0);
    scene.getRegistry().addComponent<sle::components::TransformComponent>(owner);
    sle::entity::TileLayer layer;
    layer.id = "ground"; layer.cellSize = {16, 16}; layer.collisionByTile["solid"].fullCell = true;
    for (int x : {0, 32}) {
        sle::entity::TileCell cell;
        cell.coordinate = {x, 0}; cell.tileId = "solid"; cell.lowerLeft = {x * 16, 0}; cell.size = {16, 16};
        auto& chunk = layer.chunks[{x / 32, 0}];
        chunk.cells.push_back(cell); chunk.lowerLeft = cell.lowerLeft; chunk.upperRight = cell.lowerLeft + cell.size;
    }
    scene.getTilemapPlacements().push_back({owner.getID(), "map", {layer}});
    sle::core::Camera2D camera(2000, 2000);
    sle::physics::PhysicsWorld world;
    sle::TileCollisionSystem collision(world);
    collision.update(scene, camera);
    const auto first = collision.geometryBuildCount();
    check(first == 2, "Expected one collision geometry build per chunk");
    collision.update(scene, camera);
    check(collision.geometryBuildCount() == first, "Unchanged collision polygons rebuilt every update");
    scene.getRegistry().getComponent<sle::components::TransformComponent>(owner)->setPosition({32, 16});
    collision.update(scene, camera);
    check(collision.geometryBuildCount() == first, "Translating a map rebuilt local collision geometry");
    auto& data = scene.getTilemapPlacements().front().layers.front();
    data.chunks.at({0, 0}).cells.front().coordinate.first = 1;
    collision.update(scene, camera);
    check(collision.geometryBuildCount() == first + 1, "A cell edit did not rebuild only its chunk");

    // Missing-tile commands allow headless submission; pixel correctness has separate windowed coverage.
    for (auto& [coordinate, chunk] : data.chunks) for (auto& cell : chunk.cells) cell.missing = true;
    sle::RenderSystem render;
    render.setMissingTileTextureID(1);
    sle::events::EventBus global;
    auto draw = [&](bool applyStreaming = true) {
        sle::renderer::Renderer renderer;
        sle::Context context{scene, scene.getRegistry(), scene.getEventBus(), global, renderer, camera, &world, 0};
        render.update(context, applyStreaming);
    };
    draw(); const auto rendered = render.geometryBuildCount();
    check(rendered == 2, "Expected one render geometry build per chunk");
    draw(); check(render.geometryBuildCount() == rendered, "Unchanged local render models rebuilt every frame");
    scene.getRegistry().getComponent<sle::components::TransformComponent>(owner)->setPosition({64, 32});
    draw(); check(render.geometryBuildCount() == rendered, "Translation rebuilt local render models");
    data.chunks.at({0, 0}).cells.front().size = {32, 16};
    draw(); check(render.geometryBuildCount() == rendered + 1, "Render edit did not rebuild only its chunk");
    auto& placement = scene.getTilemapPlacements().front();
    placement.streaming.aroundFocus = true; placement.streamingInitialized = true;
    placement.residentChunks = {{0, 0}};
    draw(); placement.residentChunks = {{0, 0}, {1, 0}};
    draw(); check(render.geometryBuildCount() == rendered + 2, "Stream-in did not rebuild evicted geometry exactly once");
    placement.residentChunks = {{0, 0}};
    draw(); draw(false);
    const auto bothViews = render.geometryBuildCount();
    draw(); draw(false);
    check(render.geometryBuildCount() == bothViews, "Scene/Game draws evicted each other's unchanged geometry");
    // Bounded performance diagnosis: 32,768 cells, warm frames must build zero new models.
    sle::entity::Scene large;
    auto largeOwner = large.createEntity();
    large.getRegistry().addComponent<sle::components::TilemapComponent>(largeOwner, "large", 0);
    sle::entity::TileLayer terrain; terrain.id = "benchmark";
    for (int c = 0; c < 128; ++c) {
        auto& chunk = terrain.chunks[{c, 0}];
        chunk.lowerLeft = {c * 512, 0}; chunk.upperRight = chunk.lowerLeft + glm::vec2(256);
        for (int y = 0; y < 16; ++y) for (int x = 0; x < 16; ++x) {
            sle::entity::TileCell cell;
            cell.lowerLeft = chunk.lowerLeft + glm::vec2(x * 16, y * 16); cell.size = {16, 16}; cell.missing = true;
            chunk.cells.push_back(std::move(cell));
        }
    }
    large.getTilemapPlacements().push_back({largeOwner.getID(), "large", {std::move(terrain)}});
    sle::RenderSystem benchmark; benchmark.setMissingTileTextureID(1);
    sle::core::Camera2D wide(70000, 1000);
    using Clock = std::chrono::steady_clock;
    auto frame = [&] {
        sle::renderer::Renderer renderer;
        sle::Context context{large, large.getRegistry(), large.getEventBus(), global, renderer, wide, nullptr, 0};
        const auto start = Clock::now(); benchmark.update(context);
        return std::chrono::duration<double, std::milli>(Clock::now() - start).count();
    };
    const auto cold = frame();
    const auto builds = benchmark.geometryBuildCount();
    double warm = 0; for (int i = 0; i < 5; ++i) warm += frame();
    check(builds == 128 && benchmark.geometryBuildCount() == builds, "Warm large-map frames rebuilt geometry");
    std::cout << "CHUNK_CACHE_PERF cells=32768 chunks=128 cold_ms=" << cold << " warm_ms=" << warm / 5 << " warm_builds=0\n";
    if (failures) return 1;
    std::cout << "CHUNK_CACHE_PASS collision=" << collision.geometryBuildCount() << " render=" << render.geometryBuildCount() << '\n';
    return 0;
} catch (const std::exception& e) { std::cerr << e.what() << '\n'; return 1; }
