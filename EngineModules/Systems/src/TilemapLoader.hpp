#pragma once
#include "TileLayerLoader.hpp"
namespace sle::detail {
nlohmann::json canonicalTilemap(const nlohmann::json& source);
entity::TilemapPlacement loadTilemap(const std::string& asset,
    const SceneLoader::AssetLookup& resolve, const SceneLoader::TextureFilterLookup& filter,
    bool allowMissing, bool uploadTextures);
}
