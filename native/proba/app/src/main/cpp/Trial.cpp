#include "Trial.h"
#include <algorithm>
#include <cmath>
#include <cstring>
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

using namespace filament;
using namespace filament::math;
using utils::EntityManager;
using MinFilter = TextureSampler::MinFilter;
using MagFilter = TextureSampler::MagFilter;
using WrapMode = TextureSampler::WrapMode;

namespace proba {
namespace {
constexpr float TILE = 2.56f, SUN_REACH = 25, CASTERS = 11 * TILE;
constexpr int SHADOW = 2048, ORDER_WIDE = 1024, ORDER_HIGH = 64, BLOCK = 12;
const float2 DRIFT{ .27639f, .82719f };

float smooth(float a, float b, float x) { float t = clamp((x - a) / (b - a), 0.f, 1.f); return t * t * (3 - 2 * t); }

// The colour grade of the game (grade.js and the end of post.js), as a table.
struct Grade : ToneMapper {
    static float3 calm(float3 c) {
        float leafy = smooth(.02f, .30f, 1 - c.r / std::max(c.g, .001f)) * smooth(.12f, .55f, 1 - c.b / std::max(c.g, .001f));
        float3 grey{ dot(c, float3{ .2126f, .7152f, .0722f }) };
        return mix(c, mix(grey, c, .80f) * float3{ 1.09f, .965f, .92f }, leafy);
    }
    float3 operator()(float3 wide) const noexcept override {
        // Filament grades in Rec. 2020, the game in the colours of the screen.
        const mat3f in = transpose(mat3f{ 1.6604910f, -.5876411f, -.0728499f, -.1245505f, 1.1328999f, -.0083494f, -.0181508f, -.1005789f, 1.1187297f });
        const mat3f out = transpose(mat3f{ .6274039f, .3292830f, .0433131f, .0690973f, .9195404f, .0113623f, .0163914f, .0880133f, .8955953f });
        const float3 weigh{ .2126f, .7152f, .0722f };
        float3 c = max(in * wide, 0.f) * 1.16f;
        const float knee = .72f;
        for (int i = 0; i < 3; i++) c[i] = std::min(c[i], knee) + (1 - knee) * (1 - std::exp(-std::max(c[i] - knee, 0.f) / (1 - knee)));
        float luma = dot(c, weigh), mid = smooth(0, .35f, luma) * (1 - smooth(.55f, .95f, luma));
        c = max(mix(float3{ luma }, c, 1.11f + .1f * mid), 0.f);
        c = calm(c);
        c *= mix(float3{ .90f, 1, 1.08f }, float3{ 1.05f, 1, .93f }, smooth(.04f, .5f, luma));
        c *= .86f + .14f * smooth(0, .22f, luma);
        c = max(mix(float3{ dot(c, weigh) }, c, 1.13f), 0.f);
        c = mix(c, calm(c), .4f);
        c = mix(c, c * c * (3.f - 2.f * c), .16f);
        return out * saturate(c);
    }
};

template <class T> Texture::PixelBufferDescriptor pixels(std::vector<T>&& data, Texture::Format format, Texture::Type type) {
    auto own = new std::vector<T>(std::move(data));
    return { own->data(), own->size() * sizeof(T), format, type, [](void*, size_t, void* user) { delete static_cast<std::vector<T>*>(user); }, own };
}
template <class T> backend::BufferDescriptor bytes(std::vector<T>&& data) {
    auto own = new std::vector<T>(std::move(data));
    return { own->data(), own->size() * sizeof(T), [](void*, size_t, void* user) { delete static_cast<std::vector<T>*>(user); }, own };
}
int levelsOf(int size) { int n = 1; while (size > 1) { size /= 2; n++; } return n; }

struct Sides {
    float4 side[5];
    explicit Sides(const mat4f& clip) {
        mat4f t = transpose(clip);
        side[0] = t[3] + t[0]; side[1] = t[3] - t[0]; side[2] = t[3] + t[1]; side[3] = t[3] - t[1]; side[4] = t[3] + t[2];
        for (auto& s : side) s /= length(s.xyz);
    }
    bool holds(float3 p, float radius) const {
        for (auto& s : side) if (dot(s.xyz, p) + s.w < -radius) return false;
        return true;
    }
};

// Near ones first, so that they hide the pixels of those behind. Counted, not compared.
struct Item { uint32_t id; float depth; };
void nearFirst(std::vector<Item>& list, std::vector<Item>& spare) {
    constexpr int STEPS = 256;
    int at[STEPS + 1] = {};
    auto slot = [](const Item& i) { return std::min(STEPS - 1, std::max(0, int(i.depth * 1.5f))); };
    for (auto& i : list) at[slot(i) + 1]++;
    for (int i = 0; i < STEPS; i++) at[i + 1] += at[i];
    spare.resize(list.size());
    for (auto& i : list) spare[at[slot(i)]++] = i;
    list.swap(spare);
}
int rangeOf(const Kind& k) {
    if (k.range) return k.range;
    if (k.material == 2) return 114;
    if (k.name == "bridge") return 64;
    if (k.name == "wrack") return 50;
    return k.name == "log" || k.name == "giantLog" || k.name == "southChest" ? 34 : 20;
}
Box boxOf(const Shape& s) {
    float3 low{ 1e9f }, high{ -1e9f };
    for (int i = 0; i < s.points; i++) {
        float3 p{ s.place[3 * i], s.place[3 * i + 1], s.place[3 * i + 2] };
        low = min(low, p); high = max(high, p);
    }
    return Box().set(low - .05f, high + .05f);
}
// Pixels to a world unit under which a stone is left out (world.js): it would only sparkle.
constexpr float SPECKLED = 4;
const Box EVERYWHERE{ { 230, 5, 230 }, { 400, 40, 400 } };
}  // namespace

Texture* Trial::picture(const char* name) {
    const Picture* p = mIsland.picture(name);
    auto format = p->parts == 1 ? Texture::InternalFormat::R8 : p->parts == 2 ? Texture::InternalFormat::RG8 : Texture::InternalFormat::RGBA8;
    auto of = p->parts == 1 ? Texture::Format::R : p->parts == 2 ? Texture::Format::RG : Texture::Format::RGBA;
    bool plain = p->wide == mIsland.ground.side;  // the maps of the island are read once, at full size
    Texture* t = Texture::Builder().width(p->wide).height(p->high).levels(plain ? 1 : levelsOf(p->wide)).format(format)
        .usage(Texture::Usage::DEFAULT | Texture::Usage::GEN_MIPMAPPABLE).build(mEngine);
    t->setImage(mEngine, 0, Texture::PixelBufferDescriptor(p->data, size_t(p->wide) * p->high * p->parts, of, Texture::Type::UBYTE));
    if (!plain) t->generateMipmaps(mEngine);
    mPictures.push_back(t);
    return t;
}

Trial::Buffers Trial::buffers(const Shape& s, const uint16_t* bones, const uint8_t* weights, const float* part, bool thing) {
    struct Point { float3 place; short4 frame; uint8_t color[4]; union { uint16_t card[4]; uint8_t bone[8]; }; uint8_t foliage[4]; };
    static_assert(sizeof(Point) == 36);
    std::vector<Point> points(s.points);
    for (int i = 0; i < s.points; i++) {
        Point& p = points[i];
        p.place = { s.place[3 * i], s.place[3 * i + 1], s.place[3 * i + 2] };
        float3 n{ s.normal[4 * i], s.normal[4 * i + 1], s.normal[4 * i + 2] };
        n = dot(n, n) > 0 ? normalize(n) : float3{ 0, 1, 0 };
        // The turn that takes z to the normal. The sign of w says how the frame is handed.
        quatf q = n.z < -.9999f ? quatf{ 0, 1, 0, 0 } : normalize(quatf{ 1 + n.z, -n.y, n.x, 0 });
        if (q.w < 1 / 32767.f) q.w = 1 / 32767.f;
        p.frame = packSnorm16(float4{ q.x, q.y, q.z, q.w });
        memcpy(p.color, s.color + 4 * i, 4);
        if (bones) {
            memset(p.bone, 0, 8);
            for (int e = 0; e < 4; e++) p.bone[e] = uint8_t(bones[4 * i + e]);
            memcpy(p.foliage, weights + 4 * i, 4);
        } else {
            for (int e = 0; e < 3; e++) p.card[e] = uint16_t(std::lround(saturate(s.card[3 * i + e]) * 65535));
            p.card[3] = 0;
            memcpy(p.foliage, s.foliage + 4 * i, 4);
        }
    }
    using A = VertexBuffer::AttributeType;
    VertexBuffer::Builder builder;
    builder.vertexCount(s.points).bufferCount(thing ? 2 : 1)
        .attribute(VertexAttribute::POSITION, 0, A::FLOAT3, 0, 36)
        .attribute(VertexAttribute::TANGENTS, 0, A::SHORT4, 12, 36).normalized(VertexAttribute::TANGENTS)
        .attribute(VertexAttribute::CUSTOM0, 0, A::UBYTE4, 20, 36).normalized(VertexAttribute::CUSTOM0)
        .attribute(VertexAttribute::CUSTOM1, 0, bones ? A::UBYTE4 : A::USHORT4, 24, 36).normalized(VertexAttribute::CUSTOM1, !bones)
        .attribute(VertexAttribute::CUSTOM2, 0, A::UBYTE4, 32, 36).normalized(VertexAttribute::CUSTOM2);
    if (thing) builder.attribute(VertexAttribute::CUSTOM3, 1, A::FLOAT4, 0, 16);
    auto* vb = builder.build(mEngine);
    vb->setBufferAt(mEngine, 0, bytes(std::move(points)));
    if (thing) {
        std::vector<float> own(4 * size_t(s.points));
        if (part) memcpy(own.data(), part, 16 * size_t(s.points));
        vb->setBufferAt(mEngine, 1, bytes(std::move(own)));
    }
    auto* ib = IndexBuffer::Builder().indexCount(s.corners).bufferType(IndexBuffer::IndexType::UINT).build(mEngine);
    ib->setBuffer(mEngine, bytes(std::vector<uint32_t>(s.index, s.index + s.corners)));
    mVertices.push_back(vb);
    mIndices.push_back(ib);
    return { vb, ib, s.corners };
}

utils::Entity Trial::renderable(const Buffers& b, MaterialInstance* paint, const Box& box, bool culled, int instances, int priority) {
    utils::Entity e = EntityManager::get().create();
    RenderableManager::Builder(1).boundingBox(box).culling(culled).castShadows(false).receiveShadows(false).priority(uint8_t(priority))
        .geometry(0, RenderableManager::PrimitiveType::TRIANGLES, b.points, b.corners, 0, b.count)
        .material(0, paint).instances(instances).build(mEngine, e);
    mEntities.push_back(e);
    return e;
}

void Trial::dress(const std::vector<Body>& body) {
    auto gone = [](auto& list, auto what) { list.erase(std::remove(list.begin(), list.end(), what), list.end()); };
    for (auto* list : { &mBodySeen, &mBodyShade }) {
        for (auto e : *list) {
            (list == &mBodySeen ? mScene : mShade)->remove(e);
            mEngine.destroy(e);
            EntityManager::get().destroy(e);
            gone(mEntities, e);
        }
        list->clear();
    }
    for (auto& b : mBody) {
        mEngine.destroy(b.points); mEngine.destroy(b.corners);
        gone(mVertices, b.points); gone(mIndices, b.corners);
    }
    mBody.clear();
    for (auto& p : body) {
        mBody.push_back(buffers(p.shape, p.bones, p.weights, p.part, true));
        mBodySeen.push_back(renderable(mBody.back(), mHero, EVERYWHERE, false, 1, 2));
        mBodyShade.push_back(renderable(mBody.back(), mHeroCast, EVERYWHERE, false, 1, 2));
        mScene->addEntity(mBodySeen.back());
        mShade->addEntity(mBodyShade.back());
    }
}

bool Trial::bare(const float* spot) const {
    int x = int(std::lround(spot[9] / TILE)), z = int(std::lround(spot[11] / TILE));
    return x >= 0 && z >= 0 && x < 180 && z < 180 && mBare[size_t(z * 180 + x)];
}

void Trial::ground(Material* material) {
    const Ground& g = mIsland.ground;
    MaterialInstance* paint = material->createInstance();
    mInstances.push_back(paint);
    mAired.push_back(paint);
    mMirroring.push_back(paint);
    TextureSampler soft(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR, WrapMode::REPEAT), edge(MinFilter::LINEAR, MagFilter::LINEAR);
    soft.setAnisotropy(4);
    paint->setParameter("leaves", picture("leaves"), soft);
    paint->setParameter("soil", picture("soil"), soft);
    paint->setParameter("surf", picture("surf"), edge);
    paint->setParameter("width", mIsland.sea[9]);
    size_t n = size_t(g.side) * g.side;
    std::vector<float> place(3 * n), card(3 * n);
    for (size_t i = 0; i < n; i++) {
        place[3 * i] = g.west + g.step * (i % g.side);
        place[3 * i + 1] = g.height[i];
        place[3 * i + 2] = g.north + g.step * (i / g.side);
        for (int e = 0; e < 3; e++) card[3 * i + e] = g.stamps[4 * i + e] / 255.f;
    }
    // Squares of 49 cells, each hidden on its own. One set of points for all.
    constexpr int CELLS = 49;
    std::vector<uint32_t> corners;
    struct Part { int from, count; Box box; };
    std::vector<Part> parts;
    for (int z = 0; z + 1 < g.side; z += CELLS) for (int x = 0; x + 1 < g.side; x += CELLS) {
        int from = int(corners.size());
        float low = 1e9f, high = -1e9f;
        for (int j = z; j < std::min(z + CELLS, g.side - 1); j++) for (int i = x; i < std::min(x + CELLS, g.side - 1); i++) {
            uint32_t a = j * g.side + i, b = a + 1, c = a + g.side, d = c + 1;
            for (uint32_t k : { a, c, b, b, c, d }) corners.push_back(k);
            low = std::min({ low, g.height[a], g.height[d] }); high = std::max({ high, g.height[a], g.height[d] });
        }
        // The floor of the open sea is never seen.
        if (high < -1.4f) { corners.resize(from); continue; }
        float3 a{ g.west + g.step * x, low - 1, g.north + g.step * z };
        parts.push_back({ from, int(corners.size()) - from, Box().set(a, float3{ a.x + g.step * CELLS, high + 1, a.z + g.step * CELLS }) });
    }
    Shape all;
    all.points = int(n);
    all.corners = int(corners.size());
    all.place = place.data(); all.normal = g.normal; all.color = g.color; all.card = card.data(); all.foliage = g.stamps;
    auto* kept = new std::vector<uint32_t>(std::move(corners));
    all.index = kept->data();
    Buffers b = buffers(all);
    // The index buffer reads the list later, on its own thread.
    mEngine.flushAndWait();
    delete kept;
    for (auto& p : parts) {
        utils::Entity e = EntityManager::get().create();
        RenderableManager::Builder(1).boundingBox(p.box).castShadows(false).receiveShadows(false).screenSpaceContactShadows(true).priority(5)
            .geometry(0, RenderableManager::PrimitiveType::TRIANGLES, b.points, b.corners, p.from, p.count).material(0, paint).build(mEngine, e);
        mEntities.push_back(e);
        mScene->addEntity(e);
    }
}

void Trial::groves(Material* const* byKind, Material* cast) {
    TextureSampler soft(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR, WrapMode::REPEAT), sheetOf(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR), exact(MinFilter::NEAREST, MagFilter::NEAREST);
    sheetOf.setAnisotropy(4);
    Texture *sheet = picture("sheet"), *leaves = picture("leaves"), *sprays = picture("sprays"), *relief = mRelief = picture("relief");
    int all = 0;
    for (auto& k : mIsland.kinds) all += k.count;
    const int wide = 512, high = (all + wide - 1) / wide;
    std::vector<float4> places(size_t(wide) * 3 * high);
    int first = 0;
    for (auto& k : mIsland.kinds) {
        Grove g;
        g.kind = &k;
        g.first = first;
        const Shape& full = k.levels[0];
        Box box = boxOf(full);
        float3 middle = box.center;
        float around = 0;
        for (int i = 0; i < full.points; i++) around = std::max(around, distance(middle, float3{ full.place[3 * i], full.place[3 * i + 1], full.place[3 * i + 2] }));
        if (k.species == 2) around *= 1.65f;
        memcpy(g.middle, &middle, 12);
        g.reach.resize(k.count);
        g.radius.resize(k.count);
        // The list comes sorted by squares of neighbours (world.js).
        for (int i = 0; i < k.count; i++) {
            const float* m = k.spots + 12 * i;
            float3 x{ m[0], m[1], m[2] }, y{ m[3], m[4], m[5] }, z{ m[6], m[7], m[8] }, at{ m[9], m[10], m[11] };
            float4* to = &places[size_t(first + i) * 3];
            to[0] = { x, at.x }; to[1] = { y, at.y }; to[2] = { z, at.z };
            float seed = dot(float2{ at.x, at.z }, DRIFT);
            seed -= std::floor(seed);
            g.reach[i] = rangeOf(k) * TILE * (k.material < 2 ? 1 - (k.species ? .1f : .6f) * seed : 1);
            g.radius[i] = around * std::max({ length(x), length(y), length(z) });
            float3 c = at + x * middle.x + y * middle.y + z * middle.z;
            auto key = [](const float* m) { return int(m[11] / TILE + .5f) / BLOCK * 1000 + int(m[9] / TILE + .5f) / BLOCK; };
            float r = g.radius[i];
            if (g.blocks.empty() || key(m) != key(k.spots + 12 * g.blocks.back().from)) g.blocks.push_back({ 1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f, i, i });
            Block& b = g.blocks.back();
            b.x0 = std::min(b.x0, c.x - r); b.y0 = std::min(b.y0, c.y - r); b.z0 = std::min(b.z0, c.z - r);
            b.x1 = std::max(b.x1, c.x + r); b.y1 = std::max(b.y1, c.y + r); b.z1 = std::max(b.z1, c.z + r);
            b.to = i + 1;
        }
        first += k.count;
        const bool plant = k.material < 2, stone = k.material == 2;
        for (size_t l = 0; l < k.levels.size(); l++) {
            Level level;
            Buffers b = buffers(k.levels[l]);
            level.corners = b.count / 3;
            level.paint = byKind[k.material]->createInstance();
            mInstances.push_back(level.paint);
            mAired.push_back(level.paint);
            const float below = l ? k.limits[l - 1] : 0, above = l + 1 < k.levels.size() ? k.limits[l] : k.material == 2 ? SPECKLED : 0;
            const float4 kind{ k.species, rangeOf(k), below, above };
            level.paint->setParameter("kind", kind);
            level.paint->setParameter("places", mPlaces, exact);
            if (!stone) {
                level.paint->setParameter("sheet", sheet, sheetOf);
                level.paint->setParameter("leaves", k.material == 1 ? sprays : leaves, soft);
            } else if (stone) level.paint->setParameter("relief", relief, soft);
            level.seen = renderable(b, level.paint, EVERYWHERE, false, 1, l ? 4 : 3);
            mScene->addEntity(level.seen);
            // Stones and plants cast the shadow of their second model.
            if (l == std::min<size_t>(1, k.levels.size() - 1) && (k.casts || stone)) {
                level.cast = cast->createInstance();
                mInstances.push_back(level.cast);
                level.cast->setParameter("kind", float4{ plant ? float(k.species) : -1.f, rangeOf(k), 0, 0 });
                level.cast->setParameter("places", mPlaces, exact);
                level.cast->setParameter("sheet", sheet, sheetOf);
                level.shade = renderable(b, level.cast, EVERYWHERE, false, 1, 4);
                mShade->addEntity(level.shade);
            }
            g.levels.push_back(level);
        }
        mGroves.push_back(std::move(g));
    }
    mPlaces->setImage(mEngine, 0, 0, 0, uint32_t(wide * 3), uint32_t(high), pixels(std::move(places), Texture::Format::RGBA, Texture::Type::FLOAT));
}

Trial::Trial(Engine& engine, const Island& island, const Loader& load) : mEngine(engine), mIsland(island) {
    mScene = engine.createScene();
    mShade = engine.createScene();
    mView = engine.createView();
    mSun = engine.createView();
    EntityManager::get().create(2, mEyes);
    mCamera = engine.createCamera(mEyes[0]);
    mLamp = engine.createCamera(mEyes[1]);
    mCamera->setExposure(1.f);

    std::function<Material*(const char*, const char*)> make = [&](const char* name, const char* constant) {
        auto data = load(name);
        Material::Builder b;
        b.package(data.data(), data.size());
        if (constant) b.constant(constant, true);
        Material* m = b.build(engine);
        mMaterials.push_back(m);
        return m;
    };
    auto material = [&](const char* name, const char* constant = nullptr) { return make(name, constant); };
    // The noise of the game, one value to a texel.
    std::vector<uint8_t> table(256 * 256);
    for (int z = 0; z < 256; z++) for (int x = 0; x < 256; x++) {
        auto part = [](double v) { return v - std::floor(v); };
        double a = part(x * .1031), b = part(z * .1031), c = a, d = a * (b + 33.33) + b * (c + 33.33) + c * (a + 33.33);
        a += d; b += d; c += d;
        table[z * 256 + x] = uint8_t(255 * part((a + b) * c));
    }
    mTable = Texture::Builder().width(256).height(256).levels(1).format(Texture::InternalFormat::R8).build(engine);
    mTable->setImage(engine, 0, pixels(std::move(table), Texture::Format::R, Texture::Type::UBYTE));

    mShadow = Texture::Builder().width(SHADOW).height(SHADOW).levels(1).format(Texture::InternalFormat::DEPTH16)
        .usage(Texture::Usage::DEPTH_ATTACHMENT | Texture::Usage::SAMPLEABLE).build(engine);
    mShadowTarget = RenderTarget::Builder().texture(RenderTarget::AttachmentPoint::DEPTH, mShadow).build(engine);
    int all = 0;
    for (auto& k : island.kinds) all += k.count;
    mPlaces = Texture::Builder().width(1536).height((all + 511) / 512).levels(1).format(Texture::InternalFormat::RGBA32F).build(engine);
    for (auto* turns : { mOrder, mCastOrder }) for (int i = 0; i < TURNS; i++) turns[i] = Texture::Builder().width(ORDER_WIDE).height(ORDER_HIGH).levels(1).format(Texture::InternalFormat::R32F).build(engine);

    Material* byKind[4] = { material("plant"), material("plant", "broadleaf"), material("stone"), nullptr };
    // What else grows in the lists of the game (logs, chests) is painted like a plant without leaves.
    byKind[3] = byKind[0];
    groves(byKind, material("caster"));
    ground(material("ground"));

    mHero = material("thing", "moves")->createInstance();
    mHeroCast = material("thingcaster", "moves")->createInstance();
    for (auto* m : { mHero, mHeroCast }) {
        mInstances.push_back(m);
        m->setParameter("deltas", mTable, TextureSampler(MinFilter::NEAREST, MagFilter::NEAREST));  // never read, but must be there
    }
    mHero->setParameter("own", float4{ 1, 0, 0, 0 });
    mHero->setParameter("relief", mRelief, mSoft);
    life(make);
    mAired.push_back(mHero);
    dress(island.walk.parts);

    // The sea, a plane with the waves of the game.
    {
        MaterialInstance* sea = material("sea")->createInstance();
        mInstances.push_back(sea);
        mAired.push_back(sea);
        mMirroring.push_back(sea);
        TextureSampler edge(MinFilter::LINEAR, MagFilter::LINEAR);
        sea->setParameter("surf", mPictures[size_t(mPictures.size() - 1)], edge);
        sea->setParameter("field", mPictures[size_t(mPictures.size() - 1)], edge);
        const float* s = island.sea;
        sea->setParameter("sandbar", float3{ s[0], s[1], s[2] });
        sea->setParameter("turquoise", float3{ s[3], s[4], s[5] });
        sea->setParameter("deep", float3{ s[6], s[7], s[8] });
        sea->setParameter("width", s[9]);
        constexpr int N = 97;
        std::vector<float> place;
        std::vector<int8_t> up;
        std::vector<uint8_t> none(4 * N * N);
        std::vector<float> card(3 * N * N);
        std::vector<uint32_t> corners;
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            for (float v : { s[9] * .5f + s[9] * 1.7f * (float(i) / (N - 1) - .5f), s[10], s[9] * .5f + s[9] * 1.7f * (float(j) / (N - 1) - .5f) }) place.push_back(v);
            for (int v : { 0, 127, 0, 0 }) up.push_back(int8_t(v));
            uint32_t a = j * N + i;
            if (i + 1 < N && j + 1 < N) for (uint32_t k : { a, a + N, a + 1, a + 1, a + N, a + N + 1 }) corners.push_back(k);
        }
        Shape plane;
        plane.points = N * N; plane.corners = int(corners.size());
        plane.place = place.data(); plane.normal = up.data(); plane.color = plane.foliage = none.data(); plane.card = card.data(); plane.index = corners.data();
        Buffers b = buffers(plane);
        mScene->addEntity(renderable(b, sea, EVERYWHERE, false, 1, 6));
    }
    // Sky: a dome with the painted sky of the game for both kinds of weather.
    {
        mRidges = Texture::Builder().width(island.ridges.count).height(1).levels(1).format(Texture::InternalFormat::RG16F).build(engine);
        mRidges->setImage(engine, 0, Texture::PixelBufferDescriptor(island.ridges.rise, 8 * size_t(island.ridges.count), Texture::Format::RG, Texture::Type::FLOAT));
        mSkyPaint = material("sky")->createInstance();
        mInstances.push_back(mSkyPaint);
        mAired.push_back(mSkyPaint);
        auto* place = new std::vector<float3>;
        auto* corners = new std::vector<uint16_t>;
        constexpr int AROUND = 48, UP = 14;
        for (int j = 0; j <= UP; j++) for (int i = 0; i <= AROUND; i++) {
            float turn = i * 6.2831853f / AROUND, rise = -.5f + 2.0708f * j / UP;
            place->push_back(400.f * float3{ std::cos(turn) * std::cos(rise), std::sin(rise), std::sin(turn) * std::cos(rise) });
            uint16_t a = uint16_t(j * (AROUND + 1) + i), c = uint16_t(a + AROUND + 1);
            if (i < AROUND && j < UP) for (int k : { int(a), int(c), a + 1, a + 1, int(c), c + 1 }) corners->push_back(uint16_t(k));
        }
        auto* vb = VertexBuffer::Builder().vertexCount(uint32_t(place->size())).bufferCount(1).attribute(VertexAttribute::POSITION, 0, VertexBuffer::AttributeType::FLOAT3).build(engine);
        auto* ib = IndexBuffer::Builder().indexCount(uint32_t(corners->size())).bufferType(IndexBuffer::IndexType::USHORT).build(engine);
        int count = int(corners->size());
        vb->setBufferAt(engine, 0, bytes(std::move(*place)));
        ib->setBuffer(engine, bytes(std::move(*corners)));
        delete place;
        delete corners;
        mVertices.push_back(vb);
        mIndices.push_back(ib);
        mScene->addEntity(renderable({ vb, ib, count }, mSkyPaint, EVERYWHERE, false, 1, 7));
    }
    {
        struct Drop { float3 place; float4 seed; };
        std::vector<Drop> drops;
        std::vector<uint16_t> corners;
        auto hash = [](double seed) { double n = std::sin(seed * 91.17) * 43758.5453; return float(n - std::floor(n)); };
        for (int i = 0; i < 1500; i++) {
            float4 seed{ hash(4 * i + 3), hash(4 * i + 4), hash(4 * i + 5), hash(4 * i + 6) };
            uint16_t a = uint16_t(drops.size());
            for (int j = 0; j < 3; j++) for (int s = -1; s < 2; s += 2) drops.push_back({ { .5f * s, .5f * (j - 1), 0 }, seed });
            for (int j = 0; j < 2; j++) for (int k : { 0, 1, 2, 2, 1, 3 }) corners.push_back(uint16_t(a + 2 * j + k));
        }
        auto* vb = VertexBuffer::Builder().vertexCount(uint32_t(drops.size())).bufferCount(1)
            .attribute(VertexAttribute::POSITION, 0, VertexBuffer::AttributeType::FLOAT3, 0, 28).attribute(VertexAttribute::CUSTOM0, 0, VertexBuffer::AttributeType::FLOAT4, 12, 28).build(engine);
        auto* ib = IndexBuffer::Builder().indexCount(uint32_t(corners.size())).bufferType(IndexBuffer::IndexType::USHORT).build(engine);
        int count = int(corners.size());
        vb->setBufferAt(engine, 0, bytes(std::move(drops)));
        ib->setBuffer(engine, bytes(std::move(corners)));
        mVertices.push_back(vb);
        mIndices.push_back(ib);
        mRainPaint = material("rain")->createInstance();
        mInstances.push_back(mRainPaint);
        mRainDrops = renderable({ vb, ib, count }, mRainPaint, EVERYWHERE, false, 1, 7);
        mScene->addEntity(mRainDrops);
    }

    TextureSampler exact(MinFilter::NEAREST, MagFilter::NEAREST), noise(MinFilter::LINEAR, MagFilter::LINEAR, WrapMode::REPEAT);
    for (auto* m : mAired) {
        m->setParameter("shadow", mShadow, exact);
        m->setParameter("table", mTable, noise);
    }

    mSun->setScene(mShade);
    mSun->setCamera(mLamp);
    mSun->setRenderTarget(mShadowTarget);
    mSun->setViewport({ 0, 0, SHADOW, SHADOW });
    mSun->setPostProcessingEnabled(false);
    mSun->setShadowingEnabled(false);

    mTone = std::make_unique<Grade>();
    mGrade = ColorGrading::Builder().quality(ColorGrading::QualityLevel::HIGH).toneMapper(mTone.get()).build(engine);
    mView->setScene(mScene);
    mView->setCamera(mCamera);
    mView->setShadowingEnabled(false);
    mView->setColorGrading(mGrade);
    mView->setAntiAliasing(AntiAliasing::NONE);
    mView->setMultiSampleAntiAliasingOptions({ .enabled = true, .sampleCount = SAMPLES });
    AmbientOcclusionOptions shade;
    shade.enabled = true;
    shade.radius = .75f;
    shade.power = 1;
    shade.intensity = .9f;
    shade.quality = QualityLevel::LOW;
    mView->setAmbientOcclusionOptions(shade);
    BloomOptions glow;
    glow.enabled = true;
    glow.strength = .05f;
    glow.levels = 5;
    glow.resolution = 256;
    mView->setBloomOptions(glow);
    VignetteOptions dark;
    dark.enabled = true;
    dark.midPoint = .524f;
    dark.roundness = .5f;
    dark.feather = .1f;
    dark.color = { .58f, .58f, .58f, 1 };
    mView->setVignetteOptions(dark);
    RenderQuality quality;
    quality.hdrColorBuffer = QualityLevel::MEDIUM;
    mView->setRenderQuality(quality);

    mCopyScene = engine.createScene();
    mCopy = engine.createView();
    {
        auto* vb = VertexBuffer::Builder().vertexCount(3).bufferCount(1).attribute(VertexAttribute::POSITION, 0, VertexBuffer::AttributeType::FLOAT2).build(engine);
        auto* ib = IndexBuffer::Builder().indexCount(3).bufferType(IndexBuffer::IndexType::USHORT).build(engine);
        vb->setBufferAt(engine, 0, bytes(std::vector<float2>{ { -1, -1 }, { 3, -1 }, { -1, 3 } }));
        ib->setBuffer(engine, bytes(std::vector<uint16_t>{ 0, 1, 2 }));
        mVertices.push_back(vb);
        mIndices.push_back(ib);
        mCopyPaint = material("copy")->createInstance();
        mInstances.push_back(mCopyPaint);
        mCopyScene->addEntity(renderable({ vb, ib, 3 }, mCopyPaint, EVERYWHERE, false, 1, 4));
    }
    mCopy->setScene(mCopyScene);
    mCopy->setCamera(mCamera);
    mCopy->setPostProcessingEnabled(false);
    mCopy->setShadowingEnabled(false);
    size(1, 1);
}

void Trial::mirrors(bool on) {
    if (on == mMirrors) return;
    mReady = false;
    if (on) mScene->addEntity(mAsker); else mScene->remove(mAsker);
    mMirrors = on;
}

Trial::~Trial() {
    for (auto e : mEntities) { mEngine.destroy(e); EntityManager::get().destroy(e); }
    for (auto* m : mInstances) mEngine.destroy(m);
    for (auto* m : mMaterials) mEngine.destroy(m);
    for (auto* b : mVertices) mEngine.destroy(b);
    for (auto* b : mIndices) mEngine.destroy(b);
    mEngine.destroy(mShaftTarget);
    for (auto* t : mFinishedTarget) mEngine.destroy(t);
    for (auto* t : mFinished) mEngine.destroy(t);
    for (auto* v : { mView, mSun, mCopy, mShaftView }) mEngine.destroy(v);
    for (auto* s : { mScene, mShade, mCopyScene, mShaftScene }) mEngine.destroy(s);
    mEngine.destroy(mGrade);
    mEngine.destroy(mShadowTarget);
    for (auto* t : { mShadow, mTable, mPlaces, mRidges, mShafts }) mEngine.destroy(t);
    for (int i = 0; i < TURNS; i++) { mEngine.destroy(mOrder[i]); mEngine.destroy(mCastOrder[i]); }
    for (auto* t : mPictures) mEngine.destroy(t);
    for (auto e : mEyes) mEngine.destroyCameraComponent(e);
    EntityManager::get().destroy(2, mEyes);
}

void Trial::size(uint32_t wide, uint32_t high, float base) {
    mBase = base;
    mWide = std::max(1u, wide);
    mHigh = std::max(1u, high);
    mView->setViewport({ 0, 0, mWide, mHigh });
    mCopy->setViewport({ 0, 0, mWide, mHigh });
    mView->setRenderTarget(nullptr);
    for (int i = 0; i < 2; i++) {
        if (mFinished[i]) { mEngine.destroy(mFinishedTarget[i]); mEngine.destroy(mFinished[i]); }
        mFinished[i] = Texture::Builder().width(mWide).height(mHigh).levels(1).format(Texture::InternalFormat::RGBA8)
            .usage(Texture::Usage::COLOR_ATTACHMENT | Texture::Usage::SAMPLEABLE).build(mEngine);
        mFinishedTarget[i] = RenderTarget::Builder().texture(RenderTarget::AttachmentPoint::COLOR, mFinished[i]).build(mEngine);
    }
    TextureSampler edge(MinFilter::LINEAR, MagFilter::LINEAR);
    for (auto* m : mMirroring) m->setParameter("mirror", mFinished[0], edge);
    mCopyPaint->setParameter("picture", mFinished[0], edge);
    mReady = false;
    airSize();
}
float Trial::scale() const { return mView->getLastDynamicResolutionScale().x; }

void Trial::choose(float3 eye, float3 ahead, float3 focus, const mat4f& clip, float unit) {
    static thread_local std::vector<Item> list[3], spare;
    std::vector<float> order;
    order.reserve(16 * ORDER_WIDE);
    auto& renderables = mEngine.getRenderableManager();
    Sides sides(clip);
    mDrawn = mCorners = 0;
    Texture* table = mOrder[mOrderTurn = (mOrderTurn + 1) % TURNS];
    const TextureSampler exact(MinFilter::NEAREST, MagFilter::NEAREST);
    for (auto& g : mGroves) {
        for (auto& l : list) l.clear();
        const Kind& k = *g.kind;
        const float far = rangeOf(k) * TILE;
        const float3 middle{ g.middle[0], g.middle[1], g.middle[2] };
        for (auto& b : g.blocks) {
            float dx = std::max({ 0.f, b.x0 - focus.x, focus.x - b.x1 }), dz = std::max({ 0.f, b.z0 - focus.z, focus.z - b.z1 });
            if (dx * dx + dz * dz > far * far) continue;
            float3 low{ b.x0, b.y0, b.z0 }, high{ b.x1, b.y1, b.z1 }, c = (low + high) * .5f;
            if (!sides.holds(c, length(high - c) + .5f)) continue;
            for (int i = b.from; i < b.to; i++) {
                const float* m = k.spots + 12 * i;
                if (!mBare.empty() && bare(m)) continue;
                dx = m[9] - focus.x; dz = m[11] - focus.z;
                if (dx * dx + dz * dz >= g.reach[i] * g.reach[i]) continue;
                float3 at{ m[9], m[10], m[11] }, y{ m[3], m[4], m[5] };
                c = at + float3{ m[0], m[1], m[2] } * middle.x + y * middle.y + float3{ m[6], m[7], m[8] } * middle.z;
                if (!sides.holds(c, g.radius[i] + .35f)) continue;
                float seen = unit * length(y) / distance(at, eye);
                if (k.material == 2 && seen < SPECKLED) continue;
                Item item{ uint32_t(g.first + i), dot(c - eye, ahead) };
                // Around a limit two models share the pixels (levels.js).
                for (size_t l = 0; l < g.levels.size(); l++) {
                    bool below = !l || seen < k.limits[l - 1] * 1.18f, above = l + 1 == g.levels.size() || seen > k.limits[l];
                    if (below && above) list[l].push_back(item);
                }
            }
        }
        for (size_t l = 0; l < g.levels.size(); l++) {
            auto& level = g.levels[l];
            auto e = renderables.getInstance(level.seen);
            size_t room = size_t(ORDER_WIDE) * ORDER_HIGH - order.size(), n = std::min(list[l].size(), std::min<size_t>(room, 32000));
            renderables.setLayerMask(e, 1, n ? 1 : 0);
            if (!n) continue;
            nearFirst(list[l], spare);
            level.paint->setParameter("first", int32_t(order.size()));
            level.paint->setParameter("order", table, exact);
            for (size_t i = 0; i < n; i++) order.push_back(float(list[l][i].id));
            renderables.setInstanceCount(e, n);
            mDrawn += int(n);
            mCorners += int(n) * level.corners;
        }
    }
    if (order.empty()) return;
    uint32_t rows = uint32_t((order.size() + ORDER_WIDE - 1) / ORDER_WIDE);
    order.resize(size_t(rows) * ORDER_WIDE);
    table->setImage(mEngine, 0, 0, 0, ORDER_WIDE, rows, pixels(std::move(order), Texture::Format::R, Texture::Type::FLOAT));
}

void Trial::shade(float3 focus, float3 sun, float3 eye, float unit) {
    std::vector<float> order;
    Texture* table = mCastOrder[mCastTurn = (mCastTurn + 1) % TURNS];
    const TextureSampler exact(MinFilter::NEAREST, MagFilter::NEAREST);
    auto& renderables = mEngine.getRenderableManager();
    float3 across = normalize(cross(float3{ 0, 1, 0 }, sun)), along = cross(sun, across);
    for (auto& g : mGroves) for (auto& level : g.levels) {
        if (!level.cast) continue;
        const Kind& k = *g.kind;
        size_t from = order.size();
        for (auto& b : g.blocks) {
            float dx = std::max({ 0.f, b.x0 - focus.x, focus.x - b.x1 }), dz = std::max({ 0.f, b.z0 - focus.z, focus.z - b.z1 });
            if (dx * dx + dz * dz > CASTERS * CASTERS) continue;
            for (int i = b.from; i < b.to; i++) {
                const float* m = k.spots + 12 * i;
                if (!mBare.empty() && bare(m)) continue;
                float3 d = float3{ m[9], m[10], m[11] } - focus;
                float reach = std::min(CASTERS + 3, g.reach[i]), room = SUN_REACH + g.radius[i] + .6f;
                if (d.x * d.x + d.z * d.z >= reach * reach || std::abs(dot(d, across)) > room || std::abs(dot(d, along)) > room) continue;
                order.push_back(float(g.first + i));
            }
        }
        size_t n = std::min<size_t>(order.size() - from, 32000);
        auto e = renderables.getInstance(level.shade);
        renderables.setLayerMask(e, 1, n ? 1 : 0);
        if (!n) continue;
        level.cast->setParameter("first", int32_t(from));
        level.cast->setParameter("order", table, exact);
        renderables.setInstanceCount(e, n);
    }
    if (order.empty()) return;
    uint32_t rows = std::min<uint32_t>(ORDER_HIGH, uint32_t((order.size() + ORDER_WIDE - 1) / ORDER_WIDE));
    order.resize(size_t(rows) * ORDER_WIDE);
    table->setImage(mEngine, 0, 0, 0, ORDER_WIDE, rows, pixels(std::move(order), Texture::Format::R, Texture::Type::FLOAT));
}

const Moment& Trial::recorded(double at, double clock, const Settings& s) {
    const Walk& w = mIsland.walk;
    Moment& m = mMoment;
    // Where he and the camera are: between two pictures of the recorded walk.
    double frame = std::fmod(std::max(0., at) * 60, w.frames);
    int a = int(frame) % w.frames, b = std::min(a + 1, w.frames - 1);  // the end does not join the start
    float t = float(frame - std::floor(frame));
    const float *va = w.view[s.lying] + 9 * a, *vb = w.view[s.lying] + 9 * b;
    const float side = dot(float4{ va[3], va[4], va[5], va[6] }, float4{ vb[3], vb[4], vb[5], vb[6] }) < 0 ? -1.f : 1.f;
    for (int i = 0; i < 9; i++) m.view[i] = va[i] + ((i > 2 && i < 7 ? side : 1) * vb[i] - va[i]) * t;
    const int size = 12 * w.bones + 3;
    double beat = std::fmod(frame / 2, w.poses);
    int pa = int(beat) % w.poses, pb = std::min(pa + 1, w.poses - 1);
    float u = float(beat - std::floor(beat));
    const float *ma = w.pose + size_t(size) * pa, *mb = w.pose + size_t(size) * pb;
    mPose.resize(size_t(size));
    for (int i = 0; i < size; i++) mPose[size_t(i)] = ma[i] + (mb[i] - ma[i]) * u;
    m.bones = w.bones;
    m.pose = mPose.data();
    m.clock = clock;
    m.wet = s.rain ? .62f : 0;
    m.light = mIsland.skies[s.rain].light;

    // What has changed since the last one. The next round begins as the first did.
    const int picture = int(at * 60);
    m.afresh = picture < mPicture;
    if (m.afresh) mChange = mPrintAt = 0;
    if (mPicture < 0 || std::abs(clock - at - mAhead) > .01) mAhead = float(clock - at);
    mPicture = picture;
    m.actors = mIsland.actors;
    m.changes.clear();
    for (; mChange < mIsland.changes && mIsland.change[mChange].picture <= picture; mChange++) m.changes.push_back(mIsland.change + mChange);
    m.prints.clear();
    for (; mPrintAt < mIsland.prints && mIsland.print[mPrintAt].picture <= picture; mPrintAt++) {
        m.prints.push_back(mIsland.print[mPrintAt]);
        m.prints.back().picture = mAhead + m.prints.back().picture / 60;
    }
    const int half = std::min(picture / 2, w.poses - 1);
    m.contact = mIsland.contact + 12 * half;
    m.rings = mIsland.rings[std::min(size_t(half), mIsland.rings.size() - 1)];
    return m;
}

void Trial::show(const Moment& m, const Settings& s) {
    for (auto& model : m.models) learn(model);
    if (m.dressed) dress(m.body);
    if (m.cleared) {
        mBare.assign(m.bare ? 180 * 180 : 0, 0);
        for (int i = 0; i < m.bare; i++) if (m.tiles[i] >= 0 && m.tiles[i] < 180 * 180) mBare[size_t(m.tiles[i])] = 1;
    }
    const float3 eye{ m.view[0], m.view[1], m.view[2] };
    mat4f pose(mat3f(normalize(quatf{ m.view[6], m.view[3], m.view[4], m.view[5] })), eye);
    const float lens = m.view[7], lift = m.view[8];
    float3 ahead = -pose[2].xyz;
    std::vector<float4> bones(3 * BONES);
    for (int i = 0; i < m.bones; i++) for (int row = 0; row < 3; row++) for (int e = 0; e < 4; e++) bones[size_t(3 * i + row)][e] = m.pose[12 * i + 3 * e + row];
    const float* own = m.pose + 12 * m.bones;
    const float3 hero{ own[0], own[1], own[2] }, focus = hero + float3{ 0, .9f, 0 };

    const double near = .1, tall = near / lens, broad = tall * mWide / mHigh;
    mCamera->setProjection(Camera::Projection::PERSPECTIVE, -broad, broad, (lift - 1) * tall, (lift + 1) * tall, near, 460);
    mCamera->setModelMatrix(mat4(pose));
    mat4f clip = mat4f(mCamera->getProjectionMatrix() * inverse(mat4(pose)));

    DynamicResolutionOptions size2;
    size2.enabled = true;
    size2.homogeneousScaling = true;
    size2.minScale = mBase * (s.steady ? s.mostScale : s.leastScale);
    size2.maxScale = mBase * s.mostScale;
    // MEDIUM left the edges in steps of the small picture, and more sharpness makes the grass noisy.
    size2.quality = QualityLevel::HIGH;
    size2.sharpness = .3f;
    mView->setDynamicResolutionOptions(size2);
    float share = s.steady || s.leastScale == s.mostScale ? mBase * s.mostScale : scale();
    float unit = float(mCamera->getProjectionMatrix()[1][1]) * mHigh * (share > 0 ? share : 1) / 2;

    const float* l = m.light;
    constexpr float PI = 3.14159265f;
    float3 sun{ l[0], l[1], l[2] }, sunColor = float3{ l[3], l[4], l[5] } * l[6] / PI;
    float3 above = float3{ l[7], l[8], l[9] } * l[13] / PI, below = float3{ l[10], l[11], l[12] } * l[13] / PI;
    float4 fog{ l[14], l[15], l[16], l[17] };
    const float day = l[18], noon = l[19];
    const float4 weather{ m.wet, l[20], day, noon };
    // daylight.js: what the sky, the sea and his rim take of the light.
    const float4 fire{ m.fire[0], m.fire[1], m.fire[2], m.fire[3] };
    const float3 tone = mix(mix(float3{ .28f, .49f, .87f }, float3{ 1.13f, .57f, .41f }, day), float3{ 1 }, noon);

    // The square of the sun moves by whole texels, or every edge of a shadow would crawl.
    float3 across = normalize(cross(float3{ 0, 1, 0 }, sun)), along = cross(sun, across);
    float texel = 2 * SUN_REACH / SHADOW;
    float x = std::round(dot(hero, across) / texel) * texel, y = std::round(dot(hero, along) / texel) * texel;
    float3 middle = across * x + along * y + sun * dot(hero, sun);
    // A picture that the chip had no time for leaves its turn to the next one.
    if (mDone) { mNew ^= 1; mDone = false; }
    // The shadows are drawn for every picture. At every other one his own would trail behind him.
    {
        mLamp->setProjection(Camera::Projection::ORTHO, -SUN_REACH, SUN_REACH, -SUN_REACH, SUN_REACH, 1, 110);
        mLamp->setModelMatrix(mat4f{ float4{ across, 0 }, float4{ along, 0 }, float4{ sun, 0 }, float4{ middle + sun * 60.f, 1 } });
        mat4f from = mat4f(mLamp->getProjectionMatrix() * mLamp->getViewMatrix());
        for (auto* m : mAired) m->setParameter("shadowFrom", from);
        shade(focus, sun, eye, unit);
        mHeroCast->setParameter("bones", bones.data(), bones.size());
    }
    choose(eye, ahead, focus, clip, unit);

    TextureSampler exactly(MinFilter::LINEAR, MagFilter::LINEAR);
    mView->setRenderTarget(mMirrors ? mFinishedTarget[mNew] : nullptr);
    for (auto* m : mMirroring) {
        m->setParameter("mirrorReady", mMirrors && mReady ? 1.f : 0.f);
        m->setParameter("mirrorNow", clip);
        m->setParameter("mirrorLast", mLast);
        m->setParameter("mirror", mFinished[mNew ^ 1], exactly);
    }
    mCopyPaint->setParameter("picture", mFinished[mNew], exactly);
    mClip = clip;

    const float clock = float(m.clock);
    for (auto* m : mAired) {
        m->setParameter("seconds", clock);
        m->setParameter("unit", unit);
        m->setParameter("focus", focus);
        m->setParameter("eye", eye);
        m->setParameter("ahead", ahead);
        m->setParameter("sunDir", sun);
        m->setParameter("sunColor", sunColor);
        m->setParameter("skyColor", above);
        m->setParameter("earthColor", below);
        m->setParameter("weather", weather);
        m->setParameter("tone", tone);
        m->setParameter("fire", fire);
        m->setParameter("fog", fog);
    }
    for (auto& g : mGroves) for (auto& level : g.levels) if (level.cast) {
        level.cast->setParameter("seconds", clock);
        level.cast->setParameter("unit", unit);
        level.cast->setParameter("focus", focus);
        level.cast->setParameter("eye", eye);
    }
    mHero->setParameter("bones", bones.data(), bones.size());
    TextureSampler edge(MinFilter::LINEAR, MagFilter::LINEAR);
    edge.setWrapModeS(WrapMode::REPEAT);
    mSkyPaint->setParameter("ridges", mRidges, edge);
    mSkyPaint->setParameter("veil", l[21]);
    mRainPaint->setParameter("seconds", clock);
    mRainPaint->setParameter("amount", weather.x);
    mRainPaint->setParameter("tone", tone);
    mMote->setParameter("weather", weather);
    mButterfly->setParameter("tone", tone);
    mRainPaint->setParameter("focus", hero);
    mRainPaint->setParameter("eye", eye);
    auto& renderables = mEngine.getRenderableManager();
    renderables.setLayerMask(renderables.getInstance(mRainDrops), 1, m.wet > .01f ? 1 : 0);
    live(m, eye, hero, pose);

    // The rays through the middle and the edges of the picture, one unit deep.
    const float high = float(tall / near), wide = float(broad / near);
    mShaftPaint->setParameter("mid", ahead + pose[1].xyz * (high * lift));
    mShaftPaint->setParameter("right", pose[0].xyz * wide);
    mShaftPaint->setParameter("up", pose[1].xyz * high);
    // Fog (weather 4) is what lies wholly over the sky.
    mShaftPaint->setParameter("haze", (.13f - .03f * noon + .40f * day * (1 - noon)) * (1 - .8f * weather.y) + (l[21] == 1 ? .5f : 0));
}

void Trial::draw(Renderer& renderer) {
    renderer.render(mSun);
    renderer.render(mShaftView);
    renderer.render(mView);
    if (mMirrors) renderer.render(mCopy);
    mLast = mClip;
    mReady = mMirrors;
    mDone = true;
}

}  // namespace proba
