#include <sle/engine/TilemapStreamingSystem.hpp>
#include <sle/scene/Scene.hpp>
#include <sle/scene/TransformMath.hpp>
#include <sle/scene/components/TilemapComponent.hpp>
#include "CameraViewBounds.hpp"
#include <cmath>

namespace sle {
glm::vec2 tilemapFocus(const core::Camera2D& camera)
{
    const auto bounds = viewBounds(camera);
    const auto center = bounds.minimum * 0.5f + bounds.maximum * 0.5f;
    return std::isfinite(center.x) && std::isfinite(center.y) ? center : camera.getPosition();
}
void TilemapStreamingSystem::update(entity::Scene& scene, glm::vec2 focus, bool initializeOnly)
{
    auto& registry = scene.getRegistry();
    for (auto& placement : scene.getTilemapPlacements()) {
        if (initializeOnly && placement.streamingInitialized) continue;
        const entity::Entity owner(placement.entityId);
        const auto* component = registry.hasEntity(owner) ? registry.getComponent<components::TilemapComponent>(owner) : nullptr;
        if (!component || component->asset != placement.asset) continue;
        if (!placement.streaming.aroundFocus) {
            placement.residentChunks.clear(); placement.streamingInitialized = true; continue;
        }
        const auto world = entity::transformMath::currentWorld(scene, owner);
        const glm::dvec2 size(placement.streamChunkSize);
        if (!entity::transformMath::finite(world) || !std::isfinite(focus.x) || !std::isfinite(focus.y) ||
            !std::isfinite(size.x) || !std::isfinite(size.y) || size.x <= 0 || size.y <= 0) {
            placement.residentChunks.clear(); placement.streamingInitialized = true; continue;
        }
        // Keep the focus wide: far-away/negative world coordinates must never overflow a grid cast.
        const auto local = (glm::dvec2(focus) - glm::dvec2(world.position)) / size;
        const glm::dvec2 center(std::floor(local.x), std::floor(local.y));
        std::set<entity::TileCoordinate> next;
        for (const auto& layer : placement.layers) for (const auto& [coordinate, chunk] : layer.chunks) {
            const double distance = std::max(std::abs(coordinate.first - center.x), std::abs(coordinate.second - center.y));
            if (distance <= placement.streaming.loadRadius ||
                (placement.residentChunks.contains(coordinate) && distance <= placement.streaming.unloadRadius))
                next.insert(coordinate);
        }
        placement.residentChunks = std::move(next);
        placement.streamingInitialized = true;
    }
}
}
