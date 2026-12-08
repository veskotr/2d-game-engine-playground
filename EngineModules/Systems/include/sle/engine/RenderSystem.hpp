#pragma once
#include <sle/engine/Context.hpp>
#include <cstdint>
#include <sle/renderer/RendererCommand.hpp>
#include <sle/scene/TileLayer.hpp>
#include <map>
#include <string>
#include <vector>

namespace sle {

// Submits visible tile chunks, ECS sprites and debug geometry to the renderer.
class RenderSystem
{
public:
    void setDefaultShaderID(uint32_t shaderID) { defaultShaderID = shaderID; }
    void setDefaultTextureID(uint32_t textureID) { defaultTextureID = textureID; }
    void setMissingTileTextureID(uint32_t textureID) { missingTileTextureID = textureID; }
    void setPhysicsDebugEnabled(bool enabled) { physicsDebugEnabled = enabled; }
    bool isPhysicsDebugEnabled() const { return physicsDebugEnabled; }
    void update(Context& ctx, bool applyStreaming = true);
    std::uint64_t geometryBuildCount() const { return geometryBuilds_; }

private:
    struct CachedTileQuad {
        renderer::QuadCommand command;
        glm::vec2 lowerLeft;
        glm::vec2 size;
    };
    struct CachedChunk {
        std::uint64_t signature{};
        std::vector<CachedTileQuad> quads;
    };
    using TileKey = std::pair<std::string, entity::TileCoordinate>;
    std::map<TileKey, CachedChunk> tileChunks_[2]; // Authoring and streamed Game views.
    std::uint64_t geometryBuilds_ = 0;
    uint32_t defaultShaderID = 0;
    uint32_t defaultTextureID = 0;
    uint32_t missingTileTextureID = 0;
    bool physicsDebugEnabled = false;
};

} // namespace sle
