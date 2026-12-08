#pragma once
#include <glm/vec2.hpp>
namespace sle {
namespace entity { class Scene; }
namespace core { class Camera2D; }
glm::vec2 tilemapFocus(const core::Camera2D& camera);
class TilemapStreamingSystem {
public:
    // Physics selects residency. Rendering initializes only maps spawned since that selection.
    static void update(entity::Scene& scene, glm::vec2 focus, bool initializeOnly = false);
};
}
