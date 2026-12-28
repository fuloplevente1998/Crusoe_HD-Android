#pragma once
// What the files of the renderer share.
#include "Trial.h"
#include <algorithm>
#include <cmath>
#include <cstring>
#include <filament/Box.h>
#include <filament/Camera.h>
#include <filament/IndexBuffer.h>
#include <filament/Material.h>
#include <filament/MaterialInstance.h>
#include <filament/Options.h>
#include <filament/RenderTarget.h>
#include <filament/RenderableManager.h>
#include <filament/Renderer.h>
#include <filament/Scene.h>
#include <filament/Texture.h>
#include <filament/TextureSampler.h>
#include <filament/VertexBuffer.h>
#include <filament/View.h>
#include <filament/Viewport.h>
#include <math/norm.h>
#include <math/quat.h>
#include <utils/EntityManager.h>

using utils::EntityManager;
using MinFilter = filament::TextureSampler::MinFilter;
using MagFilter = filament::TextureSampler::MagFilter;
using WrapMode = filament::TextureSampler::WrapMode;


namespace proba {
using namespace filament;
using namespace filament::math;
constexpr float TILE = 2.56f;
constexpr int ORDER_WIDE = 1024, ORDER_HIGH = 64;
const Box EVERYWHERE{ { 230, 5, 230 }, { 400, 40, 400 } };

template <class T> inline Texture::PixelBufferDescriptor pixels(std::vector<T>&& data, Texture::Format format, Texture::Type type) {
    auto own = new std::vector<T>(std::move(data));
    return { own->data(), own->size() * sizeof(T), format, type, [](void*, size_t, void* user) { delete static_cast<std::vector<T>*>(user); }, own };
}
template <class T> inline backend::BufferDescriptor bytes(std::vector<T>&& data) {
    auto own = new std::vector<T>(std::move(data));
    return { own->data(), own->size() * sizeof(T), [](void*, size_t, void* user) { delete static_cast<std::vector<T>*>(user); }, own };
}
}  // namespace proba
