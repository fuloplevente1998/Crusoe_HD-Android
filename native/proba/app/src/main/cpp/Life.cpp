// What lives on the way: finds, animals, rings, footprints, pollen, butterflies, and the sunlit air.
#include "Common.h"
#include <filament/LightManager.h>
#include <filament/TransformManager.h>

namespace proba {
namespace {
float hash(double seed) { double n = std::sin(seed * 91.17) * 43758.5453; return float(n - std::floor(n)); }
mat4f turned(const float* r) {
    return { float4{ r[0], r[4], r[8], 0 }, float4{ r[1], r[5], r[9], 0 }, float4{ r[2], r[6], r[10], 0 }, float4{ r[3], r[7], r[11], 1 } };
}
}  // namespace

Trial::Buffers Trial::cards(const std::vector<float3>& place, const std::vector<float4>& more, const std::vector<uint16_t>& corners) {
    auto* vb = VertexBuffer::Builder().vertexCount(uint32_t(place.size())).bufferCount(2).attribute(VertexAttribute::POSITION, 0, VertexBuffer::AttributeType::FLOAT3)
        .attribute(VertexAttribute::CUSTOM0, 1, VertexBuffer::AttributeType::FLOAT4).build(mEngine);
    auto* ib = IndexBuffer::Builder().indexCount(uint32_t(corners.size())).bufferType(IndexBuffer::IndexType::USHORT).build(mEngine);
    vb->setBufferAt(mEngine, 0, bytes(std::vector<float3>(place)));
    vb->setBufferAt(mEngine, 1, bytes(std::vector<float4>(more)));
    ib->setBuffer(mEngine, bytes(std::vector<uint16_t>(corners)));
    mTo->vertices.push_back(vb);
    mTo->indices.push_back(ib);
    return { vb, ib, int(corners.size()) };
}

// Each model once.
void Trial::learn(const Model& m) {
    Made made{ buffers(m.shape, m.bones, m.weights, m.part, m.above > -2), {}, nullptr, m.shape.points, m.above, m.casts, m.morphs > 0 };
    float3 low{ 1e9f }, high{ -1e9f };
    for (int i = 0; i < m.shape.points; i++) {
        float3 p{ m.shape.place[3 * i], m.shape.place[3 * i + 1], m.shape.place[3 * i + 2] };
        low = min(low, p); high = max(high, p);
    }
    // The puffs of a smoke drift out over the points that stand for them.
    const float more = m.morphs ? .6f : m.above == -16 ? 1.f : .02f;
    made.box = Box().set(low - more, high + more);
    if (m.morphs) {
        size_t n = size_t(m.shape.points) * m.morphs, rows = (n + 1023) / 1024;
        auto own = new std::vector<float4>(rows * 1024);
        memcpy(own->data(), m.deltas, 16 * n);
        made.deltas = Texture::Builder().width(1024).height(uint32_t(rows)).levels(1).format(Texture::InternalFormat::RGBA32F).build(mEngine);
        made.deltas->setImage(mEngine, 0, Texture::PixelBufferDescriptor(own->data(), own->size() * 16, Texture::Format::RGBA, Texture::Type::FLOAT,
            [](void*, size_t, void* user) { delete static_cast<std::vector<float4>*>(user); }, own));
        mTo->pictures.push_back(made.deltas);
    }
    mMade.push_back(made);
}

void Trial::lit(MaterialInstance* paint) {
    mTo->aired.push_back(paint);
    paint->setParameter("limestone", mGrey);
    paint->setParameter("shadow", mShadow, TextureSampler(MinFilter::NEAREST, MagFilter::NEAREST));
    paint->setParameter("shadowHis", mHisShadow, TextureSampler(MinFilter::NEAREST, MagFilter::NEAREST));
    paint->setParameter("table", mTable, TextureSampler(MinFilter::LINEAR, MagFilter::LINEAR, WrapMode::REPEAT));
    if (mShafts) paint->setParameter("shafts", mShades ? mShafts : mNone, TextureSampler(MinFilter::LINEAR, MagFilter::LINEAR));
}

// The hut, the tent or a cave from the inside, made when he first goes in.
MaterialInstance* Trial::room(int flags) {
    const bool cave = flags & 65536, tent = flags & 512, through = flags & 1024, dark = flags & 2048, single = flags & 4096;
    Material*& material = cave ? mCave[tent][single] : mRoomy[tent][through][dark][single];
    std::vector<const char*> constants;
    if (!material && cave) {
        if (tent) constants.push_back("things");
        if (single) constants.push_back("single");
        material = mMake("cave", constants);
        if (!mRock) { mRock = picture("rock"); mSand = picture("sand"); }
    }
    if (!material) {
        if (tent) constants.push_back("tent");
        if (through) constants.push_back("through");
        if (dark) constants.push_back("dark");
        if (single) constants.push_back("single");
        material = mMake("inside", constants);
    }
    MaterialInstance* p = material->createInstance();
    mTo->instances.push_back(p);
    mRooms.push_back(p);
    shine(p);
    if (cave) { p->setParameter("rock", mRock, mSoft); p->setParameter("sand", mSand, mSoft); }
    p->setParameter("picture", tent && !cave ? mGrain : mRug, tent && !cave ? mSoft : TextureSampler(MinFilter::LINEAR_MIPMAP_LINEAR, MagFilter::LINEAR));
    lit(p);
    return p;
}

// Each find or animal once for every model it takes.
Trial::Look& Trial::look(size_t actor, int model) {
    if (mActors.size() <= actor) mActors.resize(actor + 1);
    auto found = mActors[actor].find(model);
    if (found != mActors[actor].end()) return found->second;
    TextureSampler exact(TextureSampler::MinFilter::NEAREST, TextureSampler::MagFilter::NEAREST);
    const Made& m = mMade[size_t(model)];
    auto painted = [&](Material* material, bool seen) {
        MaterialInstance* p = material->createInstance();
        mTo->instances.push_back(p);
        p->setParameter("deltas", m.alive ? m.deltas : mTable, exact);
        p->setParameter("points", int32_t(m.points));
        // Steps of the game's depth buffer: near .05, 24 bits.
        if (seen) {
            p->setParameter("above", m.above / 16777216.f / .05f);
            p->setParameter("own", float4{ m.flags & 32 ? 1 : 0, 0, m.flags & 16 ? 1 : 0, m.flags & 8 ? 2 : m.flags & 16384 ? -1 : 1 });
            p->setParameter("relief", mRelief, mSoft);
            p->setParameter("near", m.flags & 128 ? 1.f : 0.f);
            lit(p);
        }
        return p;
    };
    Look l;
    if (m.above == -12 || m.above == -14 || m.above == -15) {
        // Blended, with light on it: the ghost, an arrow in the ground, what swims in the sea (over the sea, which is a 6).
        l.paint = (m.above == -15 ? mSwimmer : mGhost)->createInstance();
        mTo->instances.push_back(l.paint);
        lit(l.paint);
        if (m.above == -14) l.paint->setCullingMode(MaterialInstance::CullingMode::NONE);
        l.seen = renderable(m.shape, l.paint, m.above == -15 ? EVERYWHERE : m.box, m.above != -15, 1, m.above == -12 ? 6 : 7);
        return mActors[actor][model] = l;
    }
    if (m.above == -7) {
        l.paint = mHollow->createInstance();
        mTo->instances.push_back(l.paint);
        lit(l.paint);
        l.paint->setParameter("near", m.flags & 128 ? 1.f : 0.f);
        l.seen = renderable(m.shape, l.paint, m.box, true, 1, 3);
        return mActors[actor][model] = l;
    }
    if (m.above < -1) {
        // What is blended: its box is that of a flat thing, and those that turn to the camera are larger.
        l.paint = mVeil->createInstance();
        mTo->instances.push_back(l.paint);
        mVeils.push_back(l.paint);
        l.paint->setParameter("kind", int32_t(-1 - m.above));
        l.paint->setParameter("near", m.flags & 128 ? 1.f : 0.f);
        const bool turns = m.above == -3 || m.above == -6;
        l.seen = renderable(m.shape, l.paint, turns ? EVERYWHERE : m.box, !turns, 1, turns || m.above == -13 || m.above == -16 ? 7 : 6);
        // The dusk before the openings lies over all of the island, the light of the lantern over that.
        if (m.above == -11 || (m.flags & 128 && m.above == -3)) mEngine.getRenderableManager().setChannel(mEngine.getRenderableManager().getInstance(l.seen), 3);
        return mActors[actor][model] = l;
    }
    if (m.flags & 2) {
        l.paint = painted(mBoned, true);
        l.cast = painted(mBonedCast, false);
        l.seen = renderable(m.shape, l.paint, EVERYWHERE, false, 1, 3);
        if (m.flags & 1) l.shade = renderable(m.shape, l.cast, EVERYWHERE, false, 1, 3);
        return mActors[actor][model] = l;
    }
    if (m.flags & 8192) {
        l.shade = renderable(m.shape, mStillCast, m.box, true, 1, 3);
        return mActors[actor][model] = l;
    }
    const std::pair<int, int> kind{ m.above, m.flags & ~67 };
    if (m.alive) {
        l.paint = painted(mAlive, true);
        l.cast = painted(mAliveCast, false);
    } else if (!mStill.count(kind)) {
        if (m.above < 0) lit(mStill[kind] = m.flags & 128 ? mFlameIn : mFlame);
        else if (m.flags & 256) mStill[kind] = room(m.flags);
        else mStill[kind] = painted(m.flags & 12 ? mCut : mThing, true);
    }
    l.seen = renderable(m.shape, m.alive ? l.paint : mStill[kind], m.box, true, 1, m.flags & 256 ? 0 : 3);
    if (m.flags & 1) l.shade = renderable(m.shape, m.alive ? l.cast : mStillCast, m.box, true, 1, 3);
    return mActors[actor][model] = l;
}

void Trial::life(const std::function<Material*(const char*, const char*)>& material) {
    TextureSampler exact(TextureSampler::MinFilter::NEAREST, TextureSampler::MagFilter::NEAREST);
    mThing = material("thing", nullptr);
    mAlive = material("thing", "morphs");
    mAliveCast = material("thingcaster", "morphs");
    mBoned = material("thing", "moves");
    mBonedCast = material("thingcaster", "moves");
    mCut = material("cut", "opens");
    mVeil = material("veil", nullptr);
    mGhost = material("ghost", nullptr);
    mHollow = material("hollow", nullptr);
    mSwimmer = material("swimmer", nullptr);
    mStillCast = material("thingcaster", nullptr)->createInstance();
    mTo->instances.push_back(mStillCast);
    mStillCast->setParameter("deltas", mTable, exact);
    for (auto& m : mIsland.models) learn(m);
    for (int i = 0; i < mIsland.changes; i++) if (mIsland.change[i].model >= 0) look(size_t(mIsland.change[i].actor), int(mIsland.change[i].model));

    // Flat squares on the ground, each with the number of its place in a list.
    auto squares = [&](int n, float wide, float deep) {
        std::vector<float3> place;
        std::vector<float4> more;
        std::vector<uint16_t> corners;
        for (int i = 0; i < n; i++) {
            float a = wide / 2, b = deep / 2;
            for (int k = 0; k < 4; k++) {
                float x = k & 1 ? 1.f : -1.f, y = k & 2 ? 1.f : -1.f;
                bool shade = n == 37 && i == 36;
                // The plane lies on its back; the soles are turned about, the shade is a plane that he carries upright.
                place.push_back(shade ? float3{ .67f * x, .42f * y, 0 } : n == 37 ? float3{ -a * x, 0, b * y } : float3{ a * x, 0, -b * y });
                more.push_back({ float(i), x, y, 0 });
            }
            for (int k : { 0, 1, 2, 2, 1, 3 }) corners.push_back(uint16_t(4 * i + k));
        }
        return cards(place, more, corners);
    };
    auto painted = [&](const char* name) {
        MaterialInstance* p = material(name, nullptr)->createInstance();
        mTo->instances.push_back(p);
        return p;
    };
    Buffers ring = squares(96, 1, 1);
    Material* light = material("ring", nullptr);
    for (int i = 0; i < 2; i++) {
        mRing[i] = light->createInstance();
        mTo->instances.push_back(mRing[i]);
        mRing[i]->setParameter("share", i ? .42f : 1.f);
        mRings[i] = renderable(ring, mRing[i], EVERYWHERE, false, 1, i ? 6 : 5);
        mScene->addEntity(mRings[i]);
    }
    mRing[1]->setDepthCulling(false);
    mPrint = painted("print");
    mPrints = renderable(squares(37, .24f, .48f), mPrint, EVERYWHERE, false, 1, 5);
    mScene->addEntity(mPrints);
    mPrinted.assign(148, float4{ 0 });
    for (int i = 0; i < 36; i++) mPrinted[size_t(4 * i + 3)].x = -1e3f;

    // Seeds of air.js: four numbers each.
    auto swarm = [&](int n, int from, const std::vector<float3>& form, const std::vector<int>& index) {
        std::vector<float3> place;
        std::vector<float4> more;
        std::vector<uint16_t> corners;
        for (int i = 0; i < n; i++) {
            for (int k : index) corners.push_back(uint16_t(place.size() + size_t(k)));
            for (auto& p : form) { place.push_back(p); more.push_back({ hash(4 * i + from), hash(4 * i + 1 + from), hash(4 * i + 2 + from), hash(4 * i + 3 + from) }); }
        }
        return cards(place, more, corners);
    };
    mMote = painted("mote");
    mMotes = renderable(swarm(220, 11, { { -.5f, -.5f, 0 }, { .5f, -.5f, 0 }, { -.5f, .5f, 0 }, { .5f, .5f, 0 } }, { 0, 1, 2, 2, 1, 3 }), mMote, EVERYWHERE, false, 1, 6);
    mButterfly = painted("butterfly");
    std::vector<int> wing(18);
    for (int i = 0; i < 18; i++) wing[size_t(i)] = i;
    mButterflies = renderable(swarm(16, 29, { { 0, 0, .05f }, { 1, 0, .62f }, { .82f, 0, -.02f }, { 0, 0, .05f }, { .82f, 0, -.02f }, { .58f, 0, -.62f }, { 0, 0, .05f }, { .58f, 0, -.62f }, { 0, 0, -.22f },
        { 0, 0, .05f }, { -.82f, 0, -.02f }, { -1, 0, .62f }, { 0, 0, .05f }, { -.58f, 0, -.62f }, { -.82f, 0, -.02f }, { 0, 0, .05f }, { 0, 0, -.22f }, { -.58f, 0, -.62f } }, wing), mButterfly, EVERYWHERE, false, 1, 4);
    mFlame = painted("flame");
    mFlame->setParameter("strength", 1.f);
    mFlame->setParameter("near", 0.f);
    mFlameIn = painted("flame");
    mFlameIn->setParameter("strength", 1.f);
    mFlameIn->setParameter("near", 1.f);
    mGlow = painted("glow");
    mHalo = renderable(cards({ { -.5f, -.5f, 0 }, { .5f, -.5f, 0 }, { -.5f, .5f, 0 }, { .5f, .5f, 0 } }, std::vector<float4>(4), { 0, 1, 2, 2, 1, 3 }), mGlow, EVERYWHERE, false, 1, 6);
    mScene->addEntity(mHalo);
    mScene->addEntity(mMotes);
    mScene->addEntity(mButterflies);

    flocks();

    // The sunlit air, at a quarter of the size of the picture.
    mShaftPaint = painted("shafts");
    mTo->aired.push_back(mShaftPaint);
    mSoftPaint = mMake("soft", {})->createInstance();
    mTo->instances.push_back(mSoftPaint);
    auto whole = cards({ { -1, -1, 0 }, { 3, -1, 0 }, { -1, 3, 0 } }, { float4{ 0 }, float4{ 0 }, float4{ 0 } }, { 0, 1, 2 });
    for (auto [scene, view, paint] : { std::tuple{ &mShaftScene, &mShaftView, mShaftPaint }, { &mSoftScene, &mSoftView, mSoftPaint } }) {
        *scene = mEngine.createScene();
        *view = mEngine.createView();
        (*scene)->addEntity(renderable(whole, paint, EVERYWHERE, false, 1, 4));
        (*view)->setScene(*scene);
        (*view)->setCamera(mCamera);
        (*view)->setPostProcessingEnabled(false);
        (*view)->setShadowingEnabled(false);
    }

    // The engine hands its depth picture to the surfaces only for contact shadows. A small lamp deep
    // below asks for them and the ground takes them; it is culled, so no surface is lit by it.
    mAsker = EntityManager::get().create();
    LightManager::ShadowOptions ask;
    ask.screenSpaceContactShadows = true;
    LightManager::Builder(LightManager::Type::POINT).position({ 0, -4000, 0 }).falloff(.1f).intensity(1).castShadows(true).shadowOptions(ask).build(mEngine, mAsker);
    mTo->entities.push_back(mAsker);
}

// Sticks between two points, signs over everything, foam: each of them is one draw, and its places come with every picture.
void Trial::flocks() {
    const char* names[FLOCKS] = { "strand", "sign", "spray" };
    const int most[FLOCKS] = { 170, 72, 44 };
    for (int f = 0; f < FLOCKS; f++) {
        std::vector<float> place;
        std::vector<int8_t> normal;
        std::vector<uint8_t> color;
        std::vector<uint32_t> corners;
        for (int i = 0; i < most[f]; i++) {
            const uint32_t from = uint32_t(place.size() / 3);
            auto point = [&](float x, float y, float z, float nx, float ny, float nz) {
                for (float v : { x, y, z }) place.push_back(v);
                for (float v : { nx, ny, nz, 0.f }) normal.push_back(int8_t(std::lround(127 * v)));
                for (int v : { i, 0, 0, 0 }) color.push_back(uint8_t(v));
            };
            if (f) {
                for (int k = 0; k < 4; k++) point(k & 1 ? 1.f : -1.f, k & 2 ? 1.f : -1.f, 0, 0, 0, 1);
                for (uint32_t k : { 0, 1, 2, 2, 1, 3 }) corners.push_back(from + k);
                continue;
            }
            for (int cap = 0; cap < 2; cap++) for (int side = 0; side < 6; side++) for (int k = 0; k < 2; k++) {
                const float a = side * 1.0471976f, x = std::sin(a), z = std::cos(a);
                if (cap) point(x, float(k), z, 0, k ? 1.f : -1.f, 0); else point(x, float(k), z, x, 0, z);
            }
            for (uint32_t s = 0; s < 6; s++) for (uint32_t k : { 2 * s, 2 * s + 1, (2 * s + 2) % 12, (2 * s + 2) % 12, 2 * s + 1, (2 * s + 3) % 12 }) corners.push_back(from + k);
            for (uint32_t s = 1; s < 5; s++) for (uint32_t k = 0; k < 2; k++) for (uint32_t c : { 0u, 2 * s, 2 * s + 2 }) corners.push_back(from + 12 + c + k);
        }
        std::vector<float> card(place.size());
        std::vector<uint8_t> foliage(color.size());
        Shape shape;
        shape.points = int(place.size() / 3); shape.corners = int(corners.size());
        shape.place = place.data(); shape.normal = normal.data(); shape.color = color.data(); shape.card = card.data(); shape.foliage = foliage.data(); shape.index = corners.data();
        Flock& to = mFlocks[f];
        to.list.assign(size_t(3 * most[f]), float4{ 0 });
        to.paint = mMake(names[f], {})->createInstance();
        mTo->instances.push_back(to.paint);
        if (!f) lit(to.paint);
        to.seen = renderable(buffers(shape), to.paint, EVERYWHERE, false, 1, f ? 7 : 3);
        if (f == 1) mEngine.getRenderableManager().setChannel(mEngine.getRenderableManager().getInstance(to.seen), 3);
        mScene->addEntity(to.seen);
    }
}

void Trial::airSize() {
    uint32_t wide = std::max(1u, uint32_t(std::ceil(mWide * mBase / 4))), high = std::max(1u, uint32_t(std::ceil(mHigh * mBase / 4)));
    for (auto [view, picture, target] : { std::tuple{ mShaftView, &mShaftSteps, &mShaftTarget }, { mSoftView, &mShafts, &mSoftTarget } }) {
        view->setRenderTarget(nullptr);
        if (*picture) { mEngine.destroy(*target); mEngine.destroy(*picture); }
        *picture = Texture::Builder().width(wide).height(high).levels(1).format(Texture::InternalFormat::RGBA16F)
            .usage(Texture::Usage::COLOR_ATTACHMENT | Texture::Usage::SAMPLEABLE).build(mEngine);
        *target = RenderTarget::Builder().texture(RenderTarget::AttachmentPoint::COLOR, *picture).build(mEngine);
        view->setRenderTarget(*target);
        view->setViewport({ 0, 0, wide, high });
    }
    mSoftPaint->setParameter("air", mShaftSteps, TextureSampler(TextureSampler::MinFilter::NEAREST, TextureSampler::MagFilter::NEAREST));
    TextureSampler edge(TextureSampler::MinFilter::LINEAR, TextureSampler::MagFilter::LINEAR);
    // The air is not drawn through itself.
    aired([&](MaterialInstance* m) { m->setParameter("shafts", m == mShaftPaint ? mTable : mShades ? mShafts : mNone, edge); });
}

void Trial::live(const Moment& m, float3 eye, float3 hero, const mat4f& pose) {
    auto& moves = mEngine.getTransformManager();
    const float clock = float(m.clock);
    auto hide = [&](Shown& s, size_t actor) {
        if (s.model < 0) return;
        Look& l = mActors[actor][s.model];
        if (l.seen) mScene->remove(l.seen);
        if (l.shade) { mShade->remove(l.shade); mHisShade->remove(l.shade); }
        s.model = -1;
        s.beside = 0;
    };
    if (m.afresh) {
        for (size_t i = 0; i < mShown.size(); i++) hide(mShown[i], i);
        for (int i = 0; i < 36; i++) mPrinted[size_t(4 * i + 3)].x = -1e3f;
    }
    // Only the last of several changes counts when pictures were left out.
    std::map<size_t, const Change*> now;
    for (auto* c : m.changes) now[size_t(c->actor)] = c;
    for (auto& [actor, c] : now) {
        if (mShown.size() <= actor) mShown.resize(actor + 1);
        Shown& s = mShown[actor];
        int model = int(c->model);
        if (s.model != model) hide(s, actor);
        if (model < 0 || size_t(model) >= mMade.size()) continue;
        Look& l = look(actor, model);
        if (s.model < 0) {
            if (l.seen) mScene->addEntity(l.seen);
            if (l.shade) mShade->addEntity(l.shade);
            s.model = model;
            mShadeWanted = true;
        }
        mat4f place = turned(c->rows);
        // What moves right beside him, a tool in his hand above all, throws its shadow with him.
        s.still = 0;
        const float3 half = mMade[size_t(model)].box.halfExtent;
        if (l.shade && !s.beside && length(place[3].xyz - hero) < 1.6f && std::max({ half.x, half.y, half.z }) * length(place[0].xyz) < 1.2f) {
            mHisShade->addEntity(l.shade);
            mShade->remove(l.shade);
            s.beside = 1;
            mBeside.push_back(actor);
        }
        if (l.seen) moves.setTransform(moves.getInstance(l.seen), place);
        if (l.shade) moves.setTransform(moves.getInstance(l.shade), place);
        if (mMade[size_t(model)].above == -7) continue;
        if (mMade[size_t(model)].above < -1) l.paint->setParameter("numbers", c->weights, 10);
        else if (mMade[size_t(model)].flags & 2) {
            l.paint->setParameter("own", float4{ c->weights[0], c->weights[1], c->weights[2], 0 });
            l.paint->setParameter("fireAt", float3{ c->weights[3], c->weights[4], c->weights[5] });
        } else if (l.paint) {
            l.paint->setParameter("weights", c->weights, 10);
            l.cast->setParameter("weights", c->weights, 10);
        } else if (mMade[size_t(model)].flags & 32768) mStill[{ mMade[size_t(model)].above, mMade[size_t(model)].flags & ~67 }]->setParameter("near", -c->weights[0]);
    }
    // Back into the large map when it rests or is left behind. It stays in the small one until the large one has it.
    for (size_t i = mBeside.size(); i--;) {
        Shown& s = mShown[mBeside[i]];
        if (s.model >= 0 && s.beside) {
            const Look& l = mActors[mBeside[i]][s.model];
            if (s.beside == 2 && mShadeDue) { mHisShade->remove(l.shade); s.beside = 0; }
            else if (s.beside == 1 && (++s.still > 30 || length(mat4f(moves.getTransform(moves.getInstance(l.shade)))[3].xyz - hero) > 1.9f)) {
                mShade->addEntity(l.shade);
                s.beside = 2;
                mShadeWanted = true;
            }
        }
        if (s.model < 0 || !s.beside) { mBeside[i] = mBeside.back(); mBeside.pop_back(); }
    }
    for (auto& p : m.poses) {
        const size_t actor = size_t(p.actor);
        if (actor >= mShown.size() || mShown[actor].model < 0) continue;
        Look& l = mActors[actor][mShown[actor].model];
        if (!l.cast) continue;
        for (auto* to : { l.paint, l.cast }) to->setParameter("bones", reinterpret_cast<const float4*>(p.rows), size_t(3 * p.bones));
    }
    for (auto* veil : mVeils) veil->setParameter("eye", eye);
    for (auto& p : m.prints) {
        if (p.slot < 0 || p.slot >= 36) continue;
        float4* to = &mPrinted[size_t(4 * p.slot)];
        memcpy(to, p.rows, 48);
        to[3].x = p.picture;
    }
    memcpy(&mPrinted[144], m.contact, 48);
    mPrint->setParameter("list", mPrinted.data(), mPrinted.size());
    mPrint->setParameter("seconds", clock);
    mPrint->setParameter("eye", eye);

    const Rings& rings = m.rings;
    auto& renderables = mEngine.getRenderableManager();
    for (int f = 0; f < FLOCKS; f++) {
        Flock& to = mFlocks[f];
        const size_t n = std::min(size_t(3 * m.flocks[f].count), to.list.size());
        renderables.setLayerMask(renderables.getInstance(to.seen), 1, n ? 1 : 0);
        if (!n) continue;
        std::fill(to.list.begin(), to.list.end(), float4{ 0 });
        memcpy(to.list.data(), m.flocks[f].list, 16 * n);
        to.paint->setParameter("list", to.list.data(), to.list.size());
        if (f) to.paint->setParameter("eye", eye);
    }
    for (int i = 0; i < 2; i++) {
        std::vector<float4> list(384);
        int n = 0;
        for (int k = 0; k < rings.count && n < 96; k++) if ((rings.list[16 * k + 15] > 0) == (i == 1)) memcpy(&list[size_t(4 * n++)], rings.list + 16 * k, 64);
        mRing[i]->setParameter("list", list.data(), list.size());
        mRing[i]->setParameter("seconds", clock);
        mRing[i]->setParameter("eye", eye);
        renderables.setLayerMask(renderables.getInstance(mRings[i]), 1, n ? 1 : 0);
    }
    for (auto* m : { mMote, mButterfly }) {
        m->setParameter("seconds", clock);
        m->setParameter("focus", hero);
        m->setParameter("eye", eye);
        m->setParameter("side", pose[0].xyz);
        m->setParameter("up", pose[1].xyz);
    }
    mGlow->setParameter("seat", float3{ m.glow[0], m.glow[1], m.glow[2] });
    mGlow->setParameter("size", m.glow[3]);
    mGlow->setParameter("share", m.glow[4]);
    mGlow->setParameter("side", pose[0].xyz);
    mGlow->setParameter("up", pose[1].xyz);
    renderables.setLayerMask(renderables.getInstance(mHalo), 1, m.glow[4] > 0 ? 1 : 0);
    for (auto e : { mMotes, mButterflies }) renderables.setLayerMask(renderables.getInstance(e), 1, (e == mMotes ? m.wet < .3f : m.wet < .05f && m.light[19] > .45f && m.light[21] < 1) ? 1 : 0);
    for (auto* list : { &mBodySeen, &mBodyShade }) for (auto e : *list) renderables.setLayerMask(renderables.getInstance(e), 1, m.seen ? 1 : 0);
}

}  // namespace proba
