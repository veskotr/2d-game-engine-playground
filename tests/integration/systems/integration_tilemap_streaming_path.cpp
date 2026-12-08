#include <sle/engine/ProjectRuntime.hpp>
#include <sle/engine/SceneLoader.hpp>
#include <sle/engine/TileCollisionSystem.hpp>
#include <sle/scene/components/TilemapComponent.hpp>
#include <sle/scene/components/Transform.hpp>
#include <sle/physics/PhysicsWorld.hpp>
#include <sle/renderer/Camera2D.hpp>
#include <box2d/box2d.h>
#include <chrono>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <limits>
#include <stdexcept>

namespace {
using Json = nlohmann::json;
void check(bool value, const char* message) { if (!value) throw std::runtime_error(message); }
}
int main() try {
    const auto project = sle::ProjectRuntime::open(std::filesystem::absolute("tests/data/tilemap/Tiles.sleproject"));
    check(project.ok(), "Could not open tile fixture");
    const auto legacy = project.value().sceneDocument(project.value().startupScene());
    const auto set = legacy["tileLayers"][0]["tileset"];
    const auto tile = legacy["tileLayers"][0]["cells"][0]["tile"];
    const auto path = std::filesystem::temp_directory_path() / ("sle-streaming-" +
        std::to_string(std::chrono::steady_clock::now().time_since_epoch().count()) + ".tilemap.json");
    struct Cleanup { std::filesystem::path path; ~Cleanup() { std::error_code ec; std::filesystem::remove(path, ec); } } cleanup{path};
    Json cells = Json::array();
    for (int x : {-8, 0, 8, 16}) cells.push_back({{"x", x}, {"y", 0}, {"set", 0}, {"tile", tile}});
    Json map = {{"format", "sle-tilemap"}, {"version", 1}, {"name", "Streamed"},
        {"grid", {{"cellWidth", 16}, {"cellHeight", 16}, {"pixelsPerUnit", 1}}},
        {"tilesets", Json::array({{{"key", 0}, {"asset", set}}})},
        {"streaming", {{"mode", "aroundFocus"}, {"chunkCells", 8}, {"loadRadius", 0}, {"unloadRadius", 1}}},
        {"layers", Json::array({{{"id", "11111111-1111-4111-8111-111111111111"}, {"name", "Terrain"},
            {"drawOrder", 0}, {"visible", true}, {"locked", false}, {"collision", true}, {"cells", cells}}})}};
    auto load = [&](sle::entity::Scene& scene, const char* mode) {
        map["streaming"]["mode"] = mode;
        { std::ofstream out(path); out << map; }
        const Json data = {{"entities", Json::array({{{"key", "map"}, {"components", {
            {"Tilemap", {{"asset", path.generic_string()}}}, {"Transform", {{"position", {0, 0}}}}}}}})}};
        const auto result = sle::SceneLoader::loadData(data, scene, "streaming.scene.json", {},
            [&](const std::string& ref) { return project.value().resolveAsset(ref); });
        if (!result.ok()) throw std::runtime_error(result.error());
    };
    sle::entity::Scene scene;
    load(scene, "aroundFocus");
    sle::physics::PhysicsWorld world;
    sle::TileCollisionSystem collision(world);
    sle::core::Camera2D camera(16, 16);
    collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 1, "aroundFocus loaded collision outside its load radius");
    camera.setPosition({128, 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 2, "Unload hysteresis did not retain the previous chunk");
    camera.setPosition({256, 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 2, "Stream-out did not remove the distant chunk");
    camera.setPosition({-128, 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 1, "Negative local focus selected the wrong chunk");
    auto& transform = *scene.getRegistry().getComponent<sle::components::TransformComponent>(scene.findEntityByKey("map"));
    transform.setPosition({1024, 0});
    camera.setPosition({1024, 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 2, "Moving a placement did not use map-local focus/hysteresis");
    auto second = scene.createEntity();
    scene.getRegistry().addComponent<sle::components::TilemapComponent>(second, path.generic_string(), 0);
    scene.getRegistry().addComponent<sle::components::TransformComponent>(second).setPosition({2048, 0});
    auto copy = scene.getTilemapPlacements().front();
    copy.entityId = second.getID(); copy.residentChunks.clear(); copy.streamingInitialized = false;
    scene.getTilemapPlacements().push_back(std::move(copy));
    collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 2, "Another placement loaded chunks around the first placement's focus");
    camera.setPosition({2048, 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 1, "Repeated map placements did not stream independently");
    auto parent = scene.createEntity();
    scene.getRegistry().addComponent<sle::components::TransformComponent>(parent).setPosition({1024, 0});
    check(scene.setParent(second, parent), "Could not parent placement");
    camera.setPosition({3072, 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 1, "Parented map used local rather than composed translation");
    camera.setPosition({std::numeric_limits<float>::max(), 0}); collision.update(scene, camera);
    check(world.getRawWorld()->GetBodyCount() == 0, "Extreme focus retained chunks or overflowed grid coordinates");
    collision.clear();
    sle::entity::Scene always;
    load(always, "always");
    camera.setPosition({100000, 100000}); collision.update(always, camera);
    check(world.getRawWorld()->GetBodyCount() == 4, "Always-loaded terrain was streamed out");
    collision.clear();
    map["grid"] = {{"cellWidth", 12}, {"cellHeight", 12}, {"pixelsPerUnit", 30}};
    map["streaming"]["chunkCells"] = 32; map["streaming"]["unloadRadius"] = 0;
    map["layers"][0]["cells"] = Json::array({{{"x", 32}, {"y", 0}, {"set", 0}, {"tile", tile}}});
    sle::entity::Scene fractional;
    load(fractional, "aroundFocus");
    const auto boundary = fractional.getTilemapPlacements().front().layers.front().cellSize.x * 32;
    camera.setViewport(.1f, .1f); camera.setPosition({boundary - .05f, -.05f});
    collision.update(fractional, camera);
    check(world.getRawWorld()->GetBodyCount() == 1, "Fractional cell/chunk metric rounding selected the previous chunk");
    return 0;
} catch (const std::exception& e) { std::cerr << e.what() << '\n'; return 1; }
