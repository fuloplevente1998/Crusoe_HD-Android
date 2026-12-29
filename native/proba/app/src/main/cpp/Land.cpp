// The ground, the water, the plants and the stones of one island (art/island/native-land.js).
#include "Common.h"
#include "Trim.h"

namespace proba {
namespace {
constexpr int BLOCK = 12;
const float2 DRIFT{ .27639f, .82719f };
// What the chip needs to know of a plant once, not at each of its corners (plant.vert.glsl).
float4 listed(const Kind& k, int id, const float* m, float reach, float3 focus, float clock) {
    if (k.material > 1) return { float(id), 1, 0, 0 };
    const float dx = m[9] - focus.x, dz = m[11] - focus.z, x = saturate((std::sqrt(dx * dx + dz * dz) / reach - .84f) / .16f);
    const float phase = clock * 1.72f - (m[9] * .39f + m[11] * .14f);
    return { float(id), 1 - x * x * (3 - 2 * x), std::sin(phase) + .32f * std::sin(phase * 1.63f + .9f), phase };
}
// Pixels to a world unit under which a stone is left out (world.js): it would only sparkle.
constexpr float SPECKLED = 4;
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
Box boxOf(const Shape& s) {
    float3 low{ 1e9f }, high{ -1e9f };
    for (int i = 0; i < s.points; i++) {
        float3 p{ s.place[3 * i], s.place[3 * i + 1], s.place[3 * i + 2] };
        low = min(low, p); high = max(high, p);
    }
    return Box().set(low - .05f, high + .05f);
}
}  // namespace

bool Trial::bare(const float* spot) const {
    int x = int(std::lround(spot[9] / TILE)), z = int(std::lround(spot[11] / TILE));
    return x >= 0 && z >= 0 && x < 180 && z < 180 && mBare[size_t(z * 180 + x)];
}

void Trial::ground(const Land& land) {
    const Ground& g = land.ground;
    MaterialInstance* paint = mSoil->createInstance();
    mTo->instances.push_back(paint);
    lit(paint);
    mTo->mirroring.push_back(paint);
    TextureSampler soft(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR, WrapMode::REPEAT), edge(MinFilter::LINEAR, MagFilter::LINEAR);
    soft.setAnisotropy(4);
    paint->setParameter("leaves", mLeaves, soft);
    paint->setParameter("soil", mGrain, soft);
    paint->setParameter("relief", mRelief, soft);
    paint->setParameter("stones", mStones, soft);
    Texture* surf = Texture::Builder().width(uint32_t(g.side)).height(uint32_t(g.side)).levels(1).format(Texture::InternalFormat::RGBA8).build(mEngine);
    surf->setImage(mEngine, 0, pixels(std::vector<uint8_t>(land.surf, land.surf + 4 * size_t(g.side) * g.side), Texture::Format::RGBA, Texture::Type::UBYTE));
    mTo->pictures.push_back(surf);
    paint->setParameter("surf", surf, edge);
    paint->setParameter("width", land.tint[9]);
    paint->setParameter("crag", float3{ land.tint[12], land.tint[13], land.tint[14] });
    paint->setParameter("seaSand", float3{ land.tint[15], land.tint[16], land.tint[17] });
    size_t n = size_t(g.side) * g.side;
    mWaterSide = (g.side + 8) / 9;
    mWaters.assign(size_t(mWaterSide) * mWaterSide, 0);
    for (size_t i = 0; i < n; i++) if (g.height[i] < 0) mWaters[i / g.side / 9 * mWaterSide + i % g.side / 9] = 1;
    mHorizon.ground(g);
    std::vector<float> place(3 * n), card(3 * n);
    for (size_t i = 0; i < n; i++) {
        place[3 * i] = g.west + g.step * (i % g.side);
        place[3 * i + 1] = g.height[i];
        place[3 * i + 2] = g.north + g.step * (i / g.side);
        for (int e = 0; e < 3; e++) card[3 * i + e] = g.stamps[4 * i + e] / 255.f;
    }
    // Squares of 49 cells, each hidden on its own. One set of points for all.
    constexpr int CELLS = 49, STRIP = 6;
    std::vector<uint32_t> corners;
    struct Part { int from, count; Box box; };
    std::vector<Part> parts;
    for (int z = 0; z + 1 < g.side; z += CELLS) for (int x = 0; x + 1 < g.side; x += CELLS) {
        int from = int(corners.size());
        float low = 1e9f, high = -1e9f;
        // Row by row in narrow strips: the chip still has the points of the row before at hand and shades each but once.
        const int east = std::min(x + CELLS, g.side - 1);
        for (int w = x; w < east; w += STRIP) for (int j = z; j < std::min(z + CELLS, g.side - 1); j++) for (int i = w; i < std::min(w + STRIP, east); i++) {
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
    all.index = corners.data();
    Buffers b = buffers(all);
    for (auto& p : parts) {
        utils::Entity e = EntityManager::get().create();
        RenderableManager::Builder(1).boundingBox(p.box).castShadows(false).receiveShadows(false).screenSpaceContactShadows(true).priority(5)
            .geometry(0, RenderableManager::PrimitiveType::TRIANGLES, b.points, b.corners, p.from, p.count).material(0, paint).build(mEngine, e);
        mTo->entities.push_back(e);
        mTo->ground.push_back(e);
        mScene->addEntity(e);
    }
}

MaterialInstance* Trial::grown(Material* material, const Kind& k, size_t l, size_t levels) {
    TextureSampler soft(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR, WrapMode::REPEAT), sheetOf(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR), exact(MinFilter::NEAREST, MagFilter::NEAREST);
    sheetOf.setAnisotropy(4);
    MaterialInstance* paint = material->createInstance();
    mTo->instances.push_back(paint);
    lit(paint);
    const float below = l ? k.limits[l - 1] : 0, above = l + 1 < levels ? k.limits[l] : k.material == 2 ? SPECKLED : 0;
    paint->setParameter("kind", float4{ k.species, k.range, below, above });
    paint->setParameter("places", mPlaces, exact);
    if (k.material == 2) paint->setParameter("relief", mRelief, soft);
    else {
        paint->setParameter("sheet", mSheet, sheetOf);
        paint->setParameter("leaves", k.material == 1 ? mSprays : mLeaves, soft);
    }
    return paint;
}

// Plants come in two passes: first only where they are, then the look of what is left to be seen of them. A leaf
// behind another one costs its outline that way, not its light.
void Trial::forms(Level& level, const Kind& k, size_t l) {
    const int broad = k.material == 1;
    if (!mForm[broad]) {
        const std::vector<const char*> constants = broad ? std::vector<const char*>{ "broadleaf" } : std::vector<const char*>();
        mForm[broad] = mMake("plantform", constants);
        mLook[broad] = mMake("plantlook", constants);
    }
    level.shape = grown(mForm[broad], k, l, k.levels.size());
    level.look = grown(mLook[broad], k, l, k.levels.size());
    // Its form writes colour as well, black: without that some chips forget how much of a pixel a leaf covers.
    level.look->setDepthWrite(false);
    level.look->setDepthFunc(MaterialInstance::DepthFunc::E);
    // The engine draws what has holes after all that has none, whatever the priority. A channel of their own brings the
    // forms before the ground and the sky, which cost the most and need not be painted behind them.
    level.form = renderable(level.model, level.shape, EVERYWHERE, false, 1, 3);
    mEngine.getRenderableManager().setChannel(mEngine.getRenderableManager().getInstance(level.form), BEFORE);
    mScene->addEntity(level.form);
}
// Leaves with the empty paper around them, as they were before Trim.h.
void Trial::whole(bool on) {
    mWhole = on;
    auto& renderables = mEngine.getRenderableManager();
    for (auto& g : mGroves) for (auto& level : g.levels) if (level.whole.points != level.model.points) for (auto e : { level.seen, level.form }) if (e) {
        const Buffers& b = on ? level.whole : level.model;
        renderables.setGeometryAt(renderables.getInstance(e), 0, RenderableManager::PrimitiveType::TRIANGLES, b.points, b.corners, 0, size_t(b.count));
    }
}
// The graphics trial draws them in one pass as well, to compare. What that needs is only made then.
void Trial::plants(int part) {
    mTwice = part != LAST && part != ONCE;
    Owned* before = mTo;
    mTo = mGrown;
    auto& renderables = mEngine.getRenderableManager();
    for (auto& g : mGroves) if (g.kind.material != 2) for (size_t l = 0; l < g.levels.size(); l++) {
        auto& level = g.levels[l];
        if (!mTwice && !level.paint) level.paint = grown(g.kind.material == 1 ? mBroad : mPlant, g.kind, l, g.levels.size());
        auto seen = renderables.getInstance(level.seen);
        renderables.setMaterialInstanceAt(seen, 0, mTwice ? level.look : level.paint);
        renderables.setChannel(seen, part == ONCE ? BEFORE : USUAL);
        if (!mTwice) renderables.setLayerMask(renderables.getInstance(level.form), 1, 0);
    }
    mTo = before;
}

void Trial::groves(const Land& land) {
    TextureSampler sheetOf(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR), exact(MinFilter::NEAREST, MagFilter::NEAREST);
    sheetOf.setAnisotropy(4);
    mGrown = mTo;
    Trim trim(mIsland.picture("sheet"));
    int all = 0;
    for (auto& k : land.kinds) all += k.count;
    const int wide = 512, high = (all + wide - 1) / wide;
    std::vector<float4> places(size_t(wide) * 3 * high);
    mPlaces = Texture::Builder().width(uint32_t(3 * wide)).height(uint32_t(high)).levels(1).format(Texture::InternalFormat::RGBA32F).build(mEngine);
    mTo->pictures.push_back(mPlaces);
    int first = 0;
    for (auto& k : land.kinds) {
        if (!k.count) continue;
        Grove g;
        g.kind = k;
        // The models are with the chip soon, and the data may go.
        g.kind.levels.clear();
        if (land.own) { g.spots.assign(k.spots, k.spots + 12 * size_t(k.count)); g.kind.spots = g.spots.data(); }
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
        g.top.resize(k.count);
        g.wide.resize(k.count);
        // How far it reaches in any of its models, with the most the wind and its own growth add (plant.vert.glsl).
        float3 least = box.getMin(), most = box.getMax();
        for (auto& s : k.levels) { Box b = boxOf(s); least = min(least, b.getMin()); most = max(most, b.getMax()); }
        if (k.material < 2) {
            uint8_t light = 0;
            for (int i = 0; i < full.points; i++) light = std::max(light, full.foliage[4 * i + 1]);
            const float3 more = k.species == 2 ? float3{ 1.9f, 1.05f, .9f } : k.species ? float3{ .025f * most.y * most.y, 0, 0 } : float3{ 0 };
            const float bent = k.species == 2 ? .19f * std::hypot(std::max(-least.x, most.x), std::max(-least.z, most.z)) : 0;
            most += more + float3{ .4f, .3f * light / 255.f + bent, .4f };
            least -= more + float3{ .4f, 0, .4f };
        }
        // The list comes sorted by squares of neighbours (world.js).
        for (int i = 0; i < k.count; i++) {
            const float* m = k.spots + 12 * i;
            float3 x{ m[0], m[1], m[2] }, y{ m[3], m[4], m[5] }, z{ m[6], m[7], m[8] }, at{ m[9], m[10], m[11] };
            float4* to = &places[size_t(first + i) * 3];
            to[0] = { x, at.x }; to[1] = { y, at.y }; to[2] = { z, at.z };
            float seed = dot(float2{ at.x, at.z }, DRIFT);
            seed -= std::floor(seed);
            g.reach[i] = k.range * TILE * (k.material < 2 ? 1 - (k.species ? .1f : .6f) * seed : 1);
            g.radius[i] = around * std::max({ length(x), length(y), length(z) });
            float3 c = at + x * middle.x + y * middle.y + z * middle.z;
            g.top[i] = -1e9f;
            g.wide[i] = 0;
            for (int e = 0; e < 8; e++) {
                float3 p = at + x * (e & 1 ? most : least).x + y * (e & 2 ? most : least).y + z * (e & 4 ? most : least).z;
                g.top[i] = std::max(g.top[i], p.y);
                g.wide[i] = std::max(g.wide[i], std::hypot(p.x - c.x, p.z - c.z));
            }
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
            // How large it is seen: between the limits of its models (levels.js), and what has only one some ten steps away.
            const float most = l ? k.limits[l - 1] : k.levels.size() > 1 ? 3 * k.limits[0] : 180, least = l + 1 < k.levels.size() ? k.limits[l] : most / 3;
            const Shape& full = k.levels[l];
            const Shape& cut = plant ? trim.cut(full, (l ? 24 : 16) / 2048.f, std::sqrt(most * least)) : full;
            Buffers b = buffers(cut);
            // The graphics trial compares with whole leaves (Trial::whole).
            level.whole = &cut == &full ? b : buffers(full);
            level.corners = b.count / 3;
            level.model = b;
            if (stone) level.paint = grown(mStony, k, l, k.levels.size()); else forms(level, k, l);
            level.seen = renderable(b, stone ? level.paint : level.look, EVERYWHERE, false, 1, l ? 4 : 3);
            mScene->addEntity(level.seen);
            if (stone) {
                level.firm = grown(mSolid, k, l, k.levels.size());
                level.solid = renderable(b, level.firm, EVERYWHERE, false, 1, l ? 4 : 3);
                mScene->addEntity(level.solid);
            }
            // Stones and plants cast the shadow of their second model.
            if (l == std::min<size_t>(1, k.levels.size() - 1) && (k.casts || stone)) {
                level.cast = mCaster->createInstance();
                mTo->instances.push_back(level.cast);
                level.cast->setParameter("kind", float4{ plant ? float(k.species) : -1.f, k.range, 0, 0 });
                level.cast->setParameter("places", mPlaces, exact);
                level.cast->setParameter("sheet", mSheet, sheetOf);
                level.shade = renderable(b, level.cast, EVERYWHERE, false, 1, 4);
                mShade->addEntity(level.shade);
            }
            g.levels.push_back(level);
        }
        mGroves.push_back(std::move(g));
    }
    if (!mTwice) plants(mWithout);
    if (mWhole) whole(true);
    mPlaces->setImage(mEngine, 0, 0, 0, uint32_t(wide * 3), uint32_t(high), pixels(std::move(places), Texture::Format::RGBA, Texture::Type::FLOAT));
}

// A plane with the waves of the game.
void Trial::sea(const Land& land) {
    MaterialInstance* paint = mWater->createInstance();
    mTo->instances.push_back(paint);
    lit(paint);
    mTo->mirroring.push_back(paint);
    TextureSampler edge(MinFilter::LINEAR, MagFilter::LINEAR);
    paint->setParameter("surf", mTo->pictures.front(), edge);
    const float* s = land.tint;
    paint->setParameter("sandbar", float3{ s[0], s[1], s[2] });
    paint->setParameter("turquoise", float3{ s[3], s[4], s[5] });
    paint->setParameter("deep", float3{ s[6], s[7], s[8] });
    paint->setParameter("width", s[9]);
    mSea = paint;
    constexpr int N = 97;
    const float wide = s[9] + 470;
    std::vector<float> place;
    std::vector<int8_t> up;
    std::vector<uint8_t> none(4 * N * N);
    std::vector<float> card(3 * N * N);
    std::vector<uint32_t> corners;
    for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
        for (float v : { s[9] * .5f + wide * (float(i) / (N - 1) - .5f), s[10], s[9] * .5f + wide * (float(j) / (N - 1) - .5f) }) place.push_back(v);
        for (int v : { 0, 127, 0, 0 }) up.push_back(int8_t(v));
        uint32_t a = j * N + i;
        if (i + 1 < N && j + 1 < N) for (uint32_t k : { a, a + N, a + 1, a + 1, a + N, a + N + 1 }) corners.push_back(k);
    }
    Shape plane;
    plane.points = N * N; plane.corners = int(corners.size());
    plane.place = place.data(); plane.normal = up.data(); plane.color = plane.foliage = none.data(); plane.card = card.data(); plane.index = corners.data();
    Buffers b = buffers(plane);
    mScene->addEntity(mSeaSeen = renderable(b, paint, EVERYWHERE, false, 1, 6));
}

// Shade where things meet.
void Trial::corners() {
    AmbientOcclusionOptions shade;
    shade.enabled = mShades && mWithout != CORNERS;
    shade.radius = .75f;
    shade.power = 1;
    shade.intensity = .9f;
    // With less slack a slope shades itself, and that is grain. Walls close by need more care, and have few plants before them.
    shade.bias = mInside ? .04f : .03f;
    shade.quality = mInside ? QualityLevel::MEDIUM : QualityLevel::LOW;
    if (mInside) shade.lowPassFilter = QualityLevel::HIGH;
    mView->setAmbientOcclusionOptions(shade);
}

// Bloom is on where the tier has it, the chip is not weak and the part is not left out.
void Trial::applyGlow() {
    BloomOptions glow = mView->getBloomOptions();
    glow.enabled = mTierGlow && mWithout != GLOW && !LIGHT;
    mView->setBloomOptions(glow);
}

void Trial::settle(const Land& land) {
    clear(mHere);
    mGroves.clear();
    mGrey = land.tint[11];
    mReach = land.reach;
    mCasters = land.casters * TILE;
    mShades = land.shades;
    mMayMirror = land.mirrors;
    mTierGlow = land.glow;
    applyGlow();
    shadows(land.shadow);
    corners();
    mTo = &mHere;
    ground(land);
    sea(land);
    groves(land);
    mTo = &mStay;
    for (auto* m : mStay.aired) {
        m->setParameter("limestone", mGrey);
        if (mShafts) m->setParameter("shafts", m == mShaftPaint ? mTable : mShades ? mShafts : mNone, TextureSampler(MinFilter::LINEAR, MagFilter::LINEAR));
    }
}

void Trial::mirrors(const Moment& m) {
    bool near = m.wet > .01f && mWithout != MIRRORS;
    if (!near && m.pose && mWithout != MIRRORS) {
        const float* at = m.pose + 12 * m.bones;
        // A little farther before they go than when they come: the change costs a moment.
        const int x = int(at[0] / TILE / 3), z = int(at[2] / TILE / 3), far = mMirrors ? 5 : 4;
        for (int b = std::max(0, z - far); !near && b <= std::min(mWaterSide - 1, z + far); b++)
            for (int a = std::max(0, x - far); a <= std::min(mWaterSide - 1, x + far); a++) near |= mWaters[size_t(b * mWaterSide + a)];
    }
    mirrors(near);
}

namespace {
uint64_t placed(const float* xz) { uint64_t key; memcpy(&key, xz, 8); return key; }
}
bool Trial::unseen(float3 middle, float radius) const {
    if (mInside != 1) return false;
    const float3 off = middle - mEye;
    for (size_t i = 0; i < mPlanes.size(); i += 4) {
        size_t k = 0;
        while (k < 4 && dot(mPlanes[i + k], off) >= -radius) k++;
        if (k == 4) return false;
    }
    return true;
}
bool Trial::shut(const float* spot, float3 middle, float radius) const {
    if (!mInside) return false;
    if (unseen(middle, radius)) return true;
    const float at[2] = { spot[9], spot[11] };
    return std::binary_search(mBlocked.begin(), mBlocked.end(), placed(at));
}

// Also right when a part of the room is made: that comes after enter(), and its first picture would be black.
void Trial::shine(MaterialInstance* room) {
    const float* l = mRoomLight;
    room->setParameter("sky", float3{ l[0], l[1], l[2] });
    room->setParameter("lampAt", float4{ l[4], l[5], l[6], l[3] });
    room->setParameter("handAt", float4{ l[8], l[9], l[10], l[7] });
    if (room->getMaterial()->hasParameter("gap")) room->setParameter("gap", l[18]);
}

void Trial::enter(const Moment& m) {
    const Room& r = m.room;
    const bool now = r.inside, changed = now != bool(mInside);
    if (changed) {
        mHero = now ? mHeroIn : mHeroOut;
        auto& renderables = mEngine.getRenderableManager();
        for (auto e : mBodySeen) renderables.setMaterialInstanceAt(renderables.getInstance(e), 0, mHero);
        mGlow->setParameter("near", now ? 1.f : 0.f);
        if (!now) { mBlocked.clear(); mPrint->setParameter("indoors", float4{ 0 }); }
    }
    mInside = r.inside;
    if (changed) corners();
    if (!now) return;
    mEye = { m.view[0], m.view[1], m.view[2] };
    mPlanes.assign(reinterpret_cast<const float3*>(r.planes), reinterpret_cast<const float3*>(r.planes) + 4 * r.openings);
    if (r.blocked >= 0) {
        mBlocked.clear();
        for (int i = 0; i < r.blocked; i++) mBlocked.push_back(placed(r.plants + 2 * i));
        std::sort(mBlocked.begin(), mBlocked.end());
    }
    const float* l = r.light;
    std::copy(l, l + ROOM_LIGHT, mRoomLight);
    for (auto* room : mRooms) shine(room);
    mHeroIn->setParameter("lamplit", float4{ l[11], l[12], l[13], l[14] });
    mPrint->setParameter("indoors", float4{ l[15], l[16], l[17], 1 });
}

void Trial::choose(float3 eye, float3 ahead, float3 focus, const mat4f& clip, float unit, float clock) {
    static thread_local std::vector<Item> list[3], spare, firm;
    std::vector<float4> order;
    order.reserve(16 * ORDER_WIDE);
    auto& renderables = mEngine.getRenderableManager();
    Sides sides(clip);
    if (!mInside) mHorizon.look(eye.x, eye.y, eye.z);
    mDrawn = mCorners = 0;
    Texture* table = mOrder[mOrderTurn = (mOrderTurn + 1) % TURNS];
    const TextureSampler exact(MinFilter::NEAREST, MagFilter::NEAREST);
    for (auto& g : mGroves) {
        for (auto& l : list) l.clear();
        const Kind& k = g.kind;
        const float far = k.range * TILE;
        const float3 middle{ g.middle[0], g.middle[1], g.middle[2] };
        for (auto& b : g.blocks) {
            float dx = std::max({ 0.f, b.x0 - focus.x, focus.x - b.x1 }), dz = std::max({ 0.f, b.z0 - focus.z, focus.z - b.z1 });
            if (dx * dx + dz * dz > far * far) continue;
            float3 low{ b.x0, b.y0, b.z0 }, high{ b.x1, b.y1, b.z1 }, c = (low + high) * .5f;
            if (!sides.holds(c, length(high - c) + .5f) || unseen(c, length(high - c) + 1)) continue;
            for (int i = b.from; i < b.to; i++) {
                const float* m = k.spots + 12 * i;
                if (!mBare.empty() && bare(m)) continue;
                dx = m[9] - focus.x; dz = m[11] - focus.z;
                if (dx * dx + dz * dz >= g.reach[i] * g.reach[i]) continue;
                float3 at{ m[9], m[10], m[11] }, y{ m[3], m[4], m[5] };
                c = at + float3{ m[0], m[1], m[2] } * middle.x + y * middle.y + float3{ m[6], m[7], m[8] } * middle.z;
                if (!sides.holds(c, g.radius[i] + .35f) || shut(m, c, g.radius[i] + .65f)) continue;
                if (!mInside && mWithout != HILLS && mHorizon.hides(c.x, c.z, g.top[i], g.wide[i])) continue;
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
            firm.clear();
            if (level.solid) {
                // Where neither model beside this one has any of its pixels (shownOf in plant.vert.glsl), with a little to spare.
                const float below = l ? k.limits[l - 1] : 0, above = l + 1 < g.levels.size() ? k.limits[l] : SPECKLED;
                const float clear = std::max(2.8f, std::max(.1f, dot(focus - eye, ahead)) - .35f) + .1f;
                size_t kept = 0;
                for (const Item& item : list[l]) {
                    const int one = int(item.id) - g.first;
                    const float* m = k.spots + 12 * one;
                    const float seen = unit * length(float3{ m[3], m[4], m[5] }) / distance(float3{ m[9], m[10], m[11] }, eye);
                    const bool whole = seen >= 1.19f * above && (!l || seen <= .995f * below);
                    if (whole && item.depth - 1.15f * g.radius[one] - .1f >= clear) firm.push_back(item); else list[l][kept++] = item;
                }
                list[l].resize(kept);
                const size_t room = size_t(ORDER_WIDE) * ORDER_HIGH - order.size(), n = std::min(firm.size(), std::min<size_t>(room, 32000));
                auto e = renderables.getInstance(level.solid);
                renderables.setLayerMask(e, 1, n && mWithout != FLAT ? 1 : 0);
                if (n) {
                    nearFirst(firm, spare);
                    level.firm->setParameter("first", int32_t(order.size()));
                    level.firm->setParameter("order", table, exact);
                    for (size_t i = 0; i < n; i++) {
                        const int one = int(firm[i].id) - g.first;
                        order.push_back(listed(k, g.first + one, k.spots + 12 * one, g.reach[one], focus, clock));
                    }
                    renderables.setInstanceCount(e, n);
                    mDrawn += int(n);
                    mCorners += int(n) * level.corners;
                }
            }
            auto e = renderables.getInstance(level.seen);
            size_t room = size_t(ORDER_WIDE) * ORDER_HIGH - order.size(), n = std::min(list[l].size(), std::min<size_t>(room, 32000));
            renderables.setLayerMask(e, 1, n && mWithout != FLAT ? 1 : 0);
            if (mTwice && level.form) renderables.setLayerMask(renderables.getInstance(level.form), 1, n ? 1 : 0);
            if (!n) continue;
            nearFirst(list[l], spare);
            // Only what is drawn with now: the trial may have made the other ones too.
            const bool two = mTwice && level.form;
            for (auto* paint : { two ? nullptr : level.paint, two ? level.shape : nullptr, two ? level.look : nullptr }) if (paint) {
                paint->setParameter("first", int32_t(order.size()));
                paint->setParameter("order", table, exact);
            }
            for (size_t i = 0; i < n; i++) {
                const int one = int(list[l][i].id) - g.first;
                order.push_back(listed(k, g.first + one, k.spots + 12 * one, g.reach[one], focus, clock));
            }
            renderables.setInstanceCount(e, n);
            if (mTwice && level.form) {
                const auto form = renderables.getInstance(level.form);
                renderables.setInstanceCount(form, n);
                // Near groups first, so a leaf of a far one is dropped before its outline is looked up. All of them
                // have holes, so this order among themselves is all the priority says here.
                const float middle = list[l][n / 2].depth;
                renderables.setPriority(form, uint8_t(middle < 8 ? 0 : middle < 15 ? 1 : middle < 26 ? 2 : 3));
            }
            mDrawn += int(n);
            mCorners += int(n) * level.corners;
        }
    }
    if (order.empty()) return;
    uint32_t rows = uint32_t((order.size() + ORDER_WIDE - 1) / ORDER_WIDE);
    order.resize(size_t(rows) * ORDER_WIDE);
    table->setImage(mEngine, 0, 0, 0, ORDER_WIDE, rows, pixels(std::move(order), Texture::Format::RGBA, Texture::Type::FLOAT));
}

void Trial::shade(float3 focus, float3 sun, float3 eye, float unit, float clock) {
    std::vector<float4> order;
    Texture* table = mCastOrder[mCastTurn = (mCastTurn + 1) % TURNS];
    const TextureSampler exact(MinFilter::NEAREST, MagFilter::NEAREST);
    auto& renderables = mEngine.getRenderableManager();
    float3 across = normalize(cross(float3{ 0, 1, 0 }, sun)), along = cross(sun, across);
    for (auto& g : mGroves) for (auto& level : g.levels) {
        if (!level.cast) continue;
        const Kind& k = g.kind;
        size_t from = order.size();
        for (auto& b : g.blocks) {
            float dx = std::max({ 0.f, b.x0 - focus.x, focus.x - b.x1 }), dz = std::max({ 0.f, b.z0 - focus.z, focus.z - b.z1 });
            if (dx * dx + dz * dz > mCasters * mCasters) continue;
            for (int i = b.from; i < b.to; i++) {
                const float* m = k.spots + 12 * i;
                if (!mBare.empty() && bare(m)) continue;
                float3 d = float3{ m[9], m[10], m[11] } - focus;
                if (mInside && shut(m, float3{ m[9], m[10], m[11] } + float3{ m[0], m[1], m[2] } * g.middle[0] + float3{ m[3], m[4], m[5] } * g.middle[1] + float3{ m[6], m[7], m[8] } * g.middle[2], g.radius[i] + 3)) continue;
                float reach = std::min(mCasters + 3, g.reach[i]), room = mReach + g.radius[i] + .6f;
                if (d.x * d.x + d.z * d.z >= reach * reach || std::abs(dot(d, across)) > room || std::abs(dot(d, along)) > room) continue;
                order.push_back(listed(k, g.first + i, m, g.reach[i], focus, clock));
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
    table->setImage(mEngine, 0, 0, 0, ORDER_WIDE, rows, pixels(std::move(order), Texture::Format::RGBA, Texture::Type::FLOAT));
}

}  // namespace proba
