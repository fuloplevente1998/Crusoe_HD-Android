// What lives on the way: finds, animals, rings, footprints, pollen, butterflies, and the sunlit air.
#include "Trial.h"
#include <algorithm>
#include <cmath>
#include <cstring>
#include <filament/Box.h>
#include <filament/Camera.h>
#include <filament/IndexBuffer.h>
#include <filament/LightManager.h>
#include <filament/Material.h>
#include <filament/MaterialInstance.h>
#include <filament/Options.h>
#include <filament/RenderTarget.h>
#include <filament/RenderableManager.h>
#include <filament/Scene.h>
#include <filament/Texture.h>
#include <filament/TextureSampler.h>
#include <filament/TransformManager.h>
#include <filament/VertexBuffer.h>
#include <filament/View.h>
#include <filament/Viewport.h>
#include <utils/EntityManager.h>

using namespace filament;
using namespace filament::math;
using utils::EntityManager;

namespace proba {
namespace {
const Box EVERYWHERE{ { 230, 5, 230 }, { 400, 40, 400 } };
template <class T> backend::BufferDescriptor bytes(std::vector<T>&& data) {
    auto own = new std::vector<T>(std::move(data));
    return { own->data(), own->size() * sizeof(T), [](void*, size_t, void* user) { delete static_cast<std::vector<T>*>(user); }, own };
}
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
    mVertices.push_back(vb);
    mIndices.push_back(ib);
    return { vb, ib, int(corners.size()) };
}

void Trial::life(const std::function<Material*(const char*, const char*)>& material) {
    TextureSampler exact(TextureSampler::MinFilter::NEAREST, TextureSampler::MagFilter::NEAREST);
    // Each model once, and each find or animal once for every model it takes.
    Material *thing = material("thing", nullptr), *cast = material("thingcaster", nullptr), *alive = material("thing", "morphs"), *aliveCast = material("thingcaster", "morphs");
    std::vector<Buffers> shapes;
    std::vector<Box> boxes;
    std::vector<Texture*> deltas;
    std::map<int, MaterialInstance*> still;
    MaterialInstance* stillCast = cast->createInstance();
    mInstances.push_back(stillCast);
    for (auto& m : mIsland.models) {
        shapes.push_back(buffers(m.shape));
        float3 low{ 1e9f }, high{ -1e9f };
        for (int i = 0; i < m.shape.points; i++) {
            float3 p{ m.shape.place[3 * i], m.shape.place[3 * i + 1], m.shape.place[3 * i + 2] };
            low = min(low, p); high = max(high, p);
        }
        boxes.push_back(Box().set(low - (m.morphs ? .6f : .02f), high + (m.morphs ? .6f : .02f)));
        Texture* t = nullptr;
        if (m.morphs) {
            size_t n = size_t(m.shape.points) * m.morphs, rows = (n + 1023) / 1024;
            std::vector<float4> all(rows * 1024);
            memcpy(all.data(), m.deltas, 16 * n);
            t = Texture::Builder().width(1024).height(uint32_t(rows)).levels(1).format(Texture::InternalFormat::RGBA32F).build(mEngine);
            auto own = new std::vector<float4>(std::move(all));
            t->setImage(mEngine, 0, Texture::PixelBufferDescriptor(own->data(), own->size() * 16, Texture::Format::RGBA, Texture::Type::FLOAT,
                [](void*, size_t, void* user) { delete static_cast<std::vector<float4>*>(user); }, own));
            mPictures.push_back(t);
        }
        deltas.push_back(t);
    }
    auto dress = [&](MaterialInstance* p, int model, bool lit) {
        const Model& m = mIsland.models[size_t(model)];
        p->setParameter("deltas", deltas[size_t(model)] ? deltas[size_t(model)] : mTable, exact);
        p->setParameter("points", int32_t(m.shape.points));
        // Steps of the game's depth buffer: near .05, 24 bits.
        if (lit) p->setParameter("above", m.above / 16777216.f / .05f);
    };
    mActors.resize(size_t(mIsland.actors));
    for (int i = 0; i < mIsland.changes; i++) {
        const Change& c = mIsland.change[i];
        int model = int(c.model);
        if (model < 0) continue;
        auto& actor = mActors[size_t(c.actor)];
        if (actor.count(model)) continue;
        const Model& m = mIsland.models[size_t(model)];
        Look look;
        if (m.morphs) {
            look.paint = alive->createInstance();
            look.cast = aliveCast->createInstance();
            mInstances.push_back(look.paint);
            mInstances.push_back(look.cast);
            dress(look.paint, model, true);
            dress(look.cast, model, false);
            mAired.push_back(look.paint);
        } else if (!still.count(m.above)) {
            still[m.above] = thing->createInstance();
            mInstances.push_back(still[m.above]);
            mAired.push_back(still[m.above]);
            dress(still[m.above], model, true);
        }
        look.seen = renderable(shapes[size_t(model)], m.morphs ? look.paint : still[m.above], boxes[size_t(model)], true, 1, 3);
        if (m.casts) {
            if (!m.morphs) dress(stillCast, model, false);
            look.shade = renderable(shapes[size_t(model)], m.morphs ? look.cast : stillCast, boxes[size_t(model)], true, 1, 3);
        }
        actor[model] = look;
    }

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
        mInstances.push_back(p);
        return p;
    };
    Buffers ring = squares(96, 1, 1);
    Material* light = material("ring", nullptr);
    for (int i = 0; i < 2; i++) {
        mRing[i] = light->createInstance();
        mInstances.push_back(mRing[i]);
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
    mScene->addEntity(mMotes);
    mScene->addEntity(mButterflies);

    // The sunlit air, at a quarter of the size of the picture.
    mShaftPaint = painted("shafts");
    mAired.push_back(mShaftPaint);
    mShaftScene = mEngine.createScene();
    mShaftView = mEngine.createView();
    mShaftScene->addEntity(renderable(cards({ { -1, -1, 0 }, { 3, -1, 0 }, { -1, 3, 0 } }, { float4{ 0 }, float4{ 0 }, float4{ 0 } }, { 0, 1, 2 }), mShaftPaint, EVERYWHERE, false, 1, 4));
    mShaftView->setScene(mShaftScene);
    mShaftView->setCamera(mCamera);
    mShaftView->setPostProcessingEnabled(false);
    mShaftView->setShadowingEnabled(false);

    // The engine hands its depth picture to the surfaces only for contact shadows. A small lamp deep
    // below asks for them and the ground takes them; it is culled, so no surface is lit by it.
    mAsker = EntityManager::get().create();
    LightManager::ShadowOptions ask;
    ask.screenSpaceContactShadows = true;
    LightManager::Builder(LightManager::Type::POINT).position({ 0, -4000, 0 }).falloff(.1f).intensity(1).castShadows(true).shadowOptions(ask).build(mEngine, mAsker);
    mEntities.push_back(mAsker);
}

void Trial::airSize() {
    uint32_t wide = std::max(1u, uint32_t(std::ceil(mWide * mBase / 4))), high = std::max(1u, uint32_t(std::ceil(mHigh * mBase / 4)));
    mShaftView->setRenderTarget(nullptr);
    if (mShafts) { mEngine.destroy(mShaftTarget); mEngine.destroy(mShafts); }
    mShafts = Texture::Builder().width(wide).height(high).levels(1).format(Texture::InternalFormat::RGBA16F)
        .usage(Texture::Usage::COLOR_ATTACHMENT | Texture::Usage::SAMPLEABLE).build(mEngine);
    mShaftTarget = RenderTarget::Builder().texture(RenderTarget::AttachmentPoint::COLOR, mShafts).build(mEngine);
    mShaftView->setRenderTarget(mShaftTarget);
    mShaftView->setViewport({ 0, 0, wide, high });
    TextureSampler edge(TextureSampler::MinFilter::LINEAR, TextureSampler::MagFilter::LINEAR);
    // The air is drawn into its own picture and cannot read it meanwhile.
    for (auto* m : mAired) m->setParameter("shafts", m == mShaftPaint ? mTable : mShafts, edge);
}

void Trial::live(double at, float clock, bool rain, float3 eye, float3 hero, const mat4f& pose) {
    auto& moves = mEngine.getTransformManager();
    const Walk& w = mIsland.walk;
    const int picture = int(at * 60);
    auto hide = [&](Shown& s, size_t actor) {
        if (s.model < 0) return;
        Look& l = mActors[actor][s.model];
        mScene->remove(l.seen);
        if (l.shade) mShade->remove(l.shade);
        s.model = -1;
    };
    // The next round of the walk: everything as it was at its start.
    if (picture < mPicture) {
        for (size_t i = 0; i < mShown.size(); i++) hide(mShown[i], i);
        for (int i = 0; i < 36; i++) mPrinted[size_t(4 * i + 3)].x -= float(w.frames / 60.);
        mChange = mPrintAt = 0;
    }
    if (mPicture < 0 || std::abs(clock - at - mAhead) > .01) mAhead = float(clock - at);
    mPicture = picture;
    mShown.resize(mActors.size());
    // Only the last of several changes counts when pictures were left out.
    std::map<size_t, const Change*> now;
    for (; mChange < mIsland.changes && mIsland.change[mChange].picture <= picture; mChange++) now[size_t(mIsland.change[mChange].actor)] = &mIsland.change[mChange];
    for (auto& [actor, c] : now) {
        Shown& s = mShown[actor];
        int model = int(c->model);
        if (s.model != model) hide(s, actor);
        if (model < 0) continue;
        Look& l = mActors[actor][model];
        if (s.model < 0) {
            mScene->addEntity(l.seen);
            if (l.shade) mShade->addEntity(l.shade);
            s.model = model;
        }
        mat4f place = turned(c->rows);
        moves.setTransform(moves.getInstance(l.seen), place);
        if (l.shade) moves.setTransform(moves.getInstance(l.shade), place);
        if (l.paint) {
            l.paint->setParameter("weights", c->weights, 10);
            l.cast->setParameter("weights", c->weights, 10);
        }
    }
    for (; mPrintAt < mIsland.prints && mIsland.print[mPrintAt].picture <= picture; mPrintAt++) {
        const Print& p = mIsland.print[mPrintAt];
        float4* to = &mPrinted[size_t(4 * p.slot)];
        memcpy(to, p.rows, 48);
        to[3].x = mAhead + p.picture / 60;
    }
    const int half = std::min(picture / 2, w.poses - 1);
    memcpy(&mPrinted[144], mIsland.contact + 12 * half, 48);
    mPrint->setParameter("list", mPrinted.data(), mPrinted.size());
    mPrint->setParameter("seconds", clock);
    mPrint->setParameter("eye", eye);

    const Rings& rings = mIsland.rings[std::min(size_t(half), mIsland.rings.size() - 1)];
    auto& renderables = mEngine.getRenderableManager();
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
    for (auto e : { mMotes, mButterflies }) renderables.setLayerMask(renderables.getInstance(e), 1, rain ? 0 : 1);
}

}  // namespace proba
