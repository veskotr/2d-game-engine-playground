#pragma once
#include <sle/scene/TileLayer.hpp>
#include <bit>
#include <cstdint>
#include <string_view>

namespace sle::detail {
struct TileGeometryHash {
    std::uint64_t value = 14695981039346656037ull;
    void add(std::uint32_t item) { value = (value ^ item) * 1099511628211ull; }
    void add(float item) { add(std::bit_cast<std::uint32_t>(item)); }
    void add(glm::vec2 item) { add(item.x); add(item.y); }
    void add(std::string_view item) {
        add(static_cast<std::uint32_t>(item.size()));
        for (const unsigned char c : item) add(static_cast<std::uint32_t>(c));
    }
};
inline std::uint64_t tileRenderSignature(const entity::TileChunk& chunk, std::uint32_t missingTexture)
{
    TileGeometryHash hash;
    hash.add(static_cast<std::uint32_t>(chunk.cells.size()));
    for (const auto& cell : chunk.cells) {
        hash.add(cell.lowerLeft); hash.add(cell.size);
        for (int i = 0; i < 4; ++i) hash.add(cell.region.uv[i]);
        hash.add(cell.missing ? missingTexture : (cell.region.texture ? cell.region.texture->getID() : 0));
    }
    return hash.value;
}
inline std::uint64_t tileCollisionSignature(const entity::TileLayer& layer, const entity::TileChunk& chunk)
{
    TileGeometryHash hash;
    hash.add(layer.origin); hash.add(layer.cellSize); hash.add(chunk.lowerLeft);
    hash.add(static_cast<std::uint32_t>(chunk.cells.size()));
    for (const auto& cell : chunk.cells) {
        hash.add(static_cast<std::uint32_t>(cell.missing));
        if (cell.missing) continue;
        hash.add(static_cast<std::uint32_t>(cell.coordinate.first));
        hash.add(static_cast<std::uint32_t>(cell.coordinate.second));
        hash.add(cell.lowerLeft); hash.add(cell.tileId);
        const auto definition = layer.collisionByTile.find(cell.tileId);
        hash.add(static_cast<std::uint32_t>(definition != layer.collisionByTile.end()));
        if (definition == layer.collisionByTile.end()) continue;
        hash.add(static_cast<std::uint32_t>(definition->second.fullCell));
        hash.add(static_cast<std::uint32_t>(definition->second.pieces.size()));
        for (const auto& piece : definition->second.pieces) {
            hash.add(static_cast<std::uint32_t>(piece.size()));
            for (const auto point : piece) hash.add(point);
        }
    }
    return hash.value;
}
}
