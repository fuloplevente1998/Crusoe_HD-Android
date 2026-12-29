#include "Common.h"

namespace proba {
namespace {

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

int levelsOf(int size) { int n = 1; while (size > 1) { size /= 2; n++; } return n; }

}  // namespace

Texture* Trial::picture(const char* name, bool plain) {
    const Picture* p = mIsland.picture(name);
    auto format = p->parts == 1 ? Texture::InternalFormat::R8 : p->parts == 2 ? Texture::InternalFormat::RG8 : Texture::InternalFormat::RGBA8;
    auto of = p->parts == 1 ? Texture::Format::R : p->parts == 2 ? Texture::Format::RG : Texture::Format::RGBA;
    Texture* t = Texture::Builder().width(p->wide).height(p->high).levels(plain ? 1 : levelsOf(p->wide)).format(format)
        .usage(Texture::Usage::DEFAULT | Texture::Usage::GEN_MIPMAPPABLE).build(mEngine);
    t->setImage(mEngine, 0, Texture::PixelBufferDescriptor(p->data, size_t(p->wide) * p->high * p->parts, of, Texture::Type::UBYTE));
    if (!plain) t->generateMipmaps(mEngine);
    mTo->pictures.push_back(t);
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
    // Half the size where the numbers fit.
    const bool few = s.points <= 65535;
    auto* ib = IndexBuffer::Builder().indexCount(s.corners).bufferType(few ? IndexBuffer::IndexType::USHORT : IndexBuffer::IndexType::UINT).build(mEngine);
    ib->setBuffer(mEngine, few ? bytes(std::vector<uint16_t>(s.index, s.index + s.corners)) : bytes(std::vector<uint32_t>(s.index, s.index + s.corners)));
    mTo->vertices.push_back(vb);
    mTo->indices.push_back(ib);
    return { vb, ib, s.corners };
}

utils::Entity Trial::renderable(const Buffers& b, MaterialInstance* paint, const Box& box, bool culled, int instances, int priority) {
    utils::Entity e = EntityManager::get().create();
    RenderableManager::Builder(1).boundingBox(box).culling(culled).castShadows(false).receiveShadows(false).priority(uint8_t(priority))
        .geometry(0, RenderableManager::PrimitiveType::TRIANGLES, b.points, b.corners, 0, b.count)
        .material(0, paint).instances(instances).build(mEngine, e);
    mTo->entities.push_back(e);
    return e;
}

void Trial::dress(const std::vector<Body>& body) {
    auto gone = [](auto& list, auto what) { list.erase(std::remove(list.begin(), list.end(), what), list.end()); };
    for (auto* list : { &mBodySeen, &mBodyShade }) {
        for (auto e : *list) {
            (list == &mBodySeen ? mScene : mHisShade)->remove(e);
            mEngine.destroy(e);
            EntityManager::get().destroy(e);
            gone(mStay.entities, e);
        }
        list->clear();
    }
    for (auto& b : mBody) {
        mEngine.destroy(b.points); mEngine.destroy(b.corners);
        gone(mStay.vertices, b.points); gone(mStay.indices, b.corners);
    }
    mBody.clear();
    for (auto& p : body) {
        mBody.push_back(buffers(p.shape, p.bones, p.weights, p.part, true));
        mBodySeen.push_back(renderable(mBody.back(), mHero, EVERYWHERE, false, 1, 2));
        mBodyShade.push_back(renderable(mBody.back(), mHeroCast, EVERYWHERE, false, 1, 2));
        mScene->addEntity(mBodySeen.back());
        mHisShade->addEntity(mBodyShade.back());
    }
}

Trial::Trial(Engine& engine, const Island& island, const Loader& load) : mEngine(engine), mIsland(island) {
    mScene = engine.createScene();
    mShade = engine.createScene();
    mHisShade = engine.createScene();
    mView = engine.createView();
    mSun = engine.createView();
    mHisSun = engine.createView();
    EntityManager::get().create(3, mEyes);
    mCamera = engine.createCamera(mEyes[0]);
    mLamp = engine.createCamera(mEyes[1]);
    mHisLamp = engine.createCamera(mEyes[2]);
    mHisShadow = Texture::Builder().width(HIS).height(HIS).levels(1).format(Texture::InternalFormat::DEPTH16)
        .usage(Texture::Usage::DEPTH_ATTACHMENT | Texture::Usage::SAMPLEABLE).build(engine);
    mHisTarget = RenderTarget::Builder().texture(RenderTarget::AttachmentPoint::DEPTH, mHisShadow).build(engine);
    mCamera->setExposure(1.f);

    mMake = [this, load](const char* name, const std::vector<const char*>& constants) {
        auto data = load(name);
        Material::Builder b;
        b.package(data.data(), data.size());
        for (auto* constant : constants) b.constant(constant, true);
        if (LIGHT) for (const char* knows : { "ground", "stone", "stonesolid", "plant", "plantform", "plantlook", "thing", "cut" }) if (!std::strcmp(name, knows)) b.constant("light", true);
        Material* m = b.build(mEngine);
        mMaterials.push_back(m);
        return m;
    };
    std::function<Material*(const char*, const char*)> make = [&](const char* name, const char* constant) { return mMake(name, constant ? std::vector<const char*>{ constant } : std::vector<const char*>()); };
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

    for (auto* turns : { mOrder, mCastOrder }) for (int i = 0; i < TURNS; i++) turns[i] = Texture::Builder().width(ORDER_WIDE).height(ORDER_HIGH).levels(1).format(Texture::InternalFormat::RGBA32F).build(engine);

    mPlant = material("plant");
    mBroad = material("plant", "broadleaf");
    mStony = material("stone");
    mSolid = material("stonesolid");
    mCaster = material("caster");
    mSoil = material("ground");
    mWater = material("sea");
    mSheet = picture("sheet"); mSprays = picture("sprays"); mLeaves = picture("leaves"); mGrain = picture("soil"); mRelief = picture("relief"); mStones = picture("stones"); mRug = picture("rug");
    mNone = Texture::Builder().width(1).height(1).levels(1).format(Texture::InternalFormat::RGBA8).build(engine);
    mNone->setImage(engine, 0, pixels(std::vector<uint8_t>(4), Texture::Format::RGBA, Texture::Type::UBYTE));
    shadows(2048);

    mHero = mHeroOut = material("thing", "moves")->createInstance();
    mHeroIn = mMake("thing", { "moves", "fades" })->createInstance();
    mHeroCast = material("thingcaster", "moves")->createInstance();
    for (auto* m : { mHeroOut, mHeroIn, mHeroCast }) {
        mTo->instances.push_back(m);
        m->setParameter("deltas", mTable, TextureSampler(MinFilter::NEAREST, MagFilter::NEAREST));  // never read, but must be there
    }
    for (auto* m : { mHeroOut, mHeroIn }) {
        m->setParameter("own", float4{ 1, 0, 0, 0 });
        m->setParameter("relief", mRelief, mSoft);
    }
    mHeroIn->setParameter("near", 1.f);
    life(make);
    mTo->aired.push_back(mHeroOut);
    mTo->aired.push_back(mHeroIn);
    dress(island.walk.parts);

    // Sky: a dome with the painted sky of the game for both kinds of weather.
    {
        mRidges = Texture::Builder().width(island.ridges.count).height(1).levels(1).format(Texture::InternalFormat::RG16F).build(engine);
        mRidges->setImage(engine, 0, Texture::PixelBufferDescriptor(island.ridges.rise, 8 * size_t(island.ridges.count), Texture::Format::RG, Texture::Type::FLOAT));
        mSkyPaint = material("sky")->createInstance();
        mTo->instances.push_back(mSkyPaint);
        mTo->aired.push_back(mSkyPaint);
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
        mTo->vertices.push_back(vb);
        mTo->indices.push_back(ib);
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
        mTo->vertices.push_back(vb);
        mTo->indices.push_back(ib);
        mRainPaint = material("rain")->createInstance();
        mTo->instances.push_back(mRainPaint);
        mRainDrops = renderable({ vb, ib, count }, mRainPaint, EVERYWHERE, false, 1, 7);
        mScene->addEntity(mRainDrops);
    }

    TextureSampler exact(MinFilter::NEAREST, MagFilter::NEAREST), noise(MinFilter::LINEAR, MagFilter::LINEAR, WrapMode::REPEAT);
    for (auto* m : mStay.aired) {
        m->setParameter("limestone", mGrey);
        m->setParameter("shadow", mShadow, exact);
        m->setParameter("shadowHis", mHisShadow, exact);
        m->setParameter("table", mTable, noise);
    }

    mSun->setScene(mShade);
    mSun->setCamera(mLamp);
    mSun->setPostProcessingEnabled(false);
    mSun->setShadowingEnabled(false);
    mHisSun->setScene(mHisShade);
    mHisSun->setCamera(mHisLamp);
    mHisSun->setPostProcessingEnabled(false);
    mHisSun->setShadowingEnabled(false);
    mHisSun->setRenderTarget(mHisTarget);
    mHisSun->setViewport({ 0, 0, HIS, HIS });

    mTone = std::make_unique<Grade>();
    mGrade = ColorGrading::Builder().quality(ColorGrading::QualityLevel::HIGH).toneMapper(mTone.get()).build(engine);
    mView->setScene(mScene);
    mView->setCamera(mCamera);
    mView->setShadowingEnabled(false);
    mView->setColorGrading(mGrade);
    mView->setAntiAliasing(AntiAliasing::NONE);
    mView->setMultiSampleAntiAliasingOptions({ .enabled = true, .sampleCount = SAMPLES });
    BloomOptions glow;
    glow.enabled = !LIGHT;
    glow.strength = .05f;
    glow.levels = 5;
    glow.resolution = 256;
    mView->setBloomOptions(glow);
    VignetteOptions dark;
    // Fitted to the end of post.js, which darkens after the grade and not before it. A smaller
    // middle would end inside the picture, with an edge to be seen.
    dark.enabled = true;
    dark.midPoint = .537f;
    dark.roundness = .5f;
    dark.feather = .05f;
    dark.color = { .09f, .08f, .05f, 1 };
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
        mTo->vertices.push_back(vb);
        mTo->indices.push_back(ib);
        mCopyPaint = material("copy")->createInstance();
        mTo->instances.push_back(mCopyPaint);
        mCopyScene->addEntity(renderable({ vb, ib, 3 }, mCopyPaint, EVERYWHERE, false, 1, 4));
    }
    mCopy->setScene(mCopyScene);
    mCopy->setCamera(mCamera);
    mCopy->setPostProcessingEnabled(false);
    mCopy->setShadowingEnabled(false);
    size(1, 1);
}

void Trial::mirrors(bool on) {
    on = on && mMayMirror;
    if (on == mMirrors) return;
    mReady = false;
    if (on) mScene->addEntity(mAsker); else mScene->remove(mAsker);
    mMirrors = on;
}

void Trial::clear(Owned& own) {
    for (auto e : own.entities) {
        mScene->remove(e);
        mShade->remove(e);
        mHisShade->remove(e);
        mEngine.destroy(e);
        EntityManager::get().destroy(e);
    }
    for (auto* m : own.instances) mEngine.destroy(m);
    for (auto* b : own.vertices) mEngine.destroy(b);
    for (auto* b : own.indices) mEngine.destroy(b);
    for (auto* t : own.pictures) mEngine.destroy(t);
    own = {};
}

void Trial::shadows(int size) {
    if (size == mShadowSize) return;
    if (mShadowSize) { mEngine.destroy(mShadowTarget); mEngine.destroy(mShadow); }
    mShadowSize = size;
    mShadeWanted = true;
    mShadow = Texture::Builder().width(uint32_t(size)).height(uint32_t(size)).levels(1).format(Texture::InternalFormat::DEPTH16)
        .usage(Texture::Usage::DEPTH_ATTACHMENT | Texture::Usage::SAMPLEABLE).build(mEngine);
    mShadowTarget = RenderTarget::Builder().texture(RenderTarget::AttachmentPoint::DEPTH, mShadow).build(mEngine);
    mSun->setRenderTarget(mShadowTarget);
    mSun->setViewport({ 0, 0, uint32_t(size), uint32_t(size) });
    aired([&](MaterialInstance* m) { m->setParameter("shadow", mShadow, TextureSampler(MinFilter::NEAREST, MagFilter::NEAREST)); });
}

Trial::~Trial() {
    clear(mHere);
    clear(mStay);
    for (auto* m : mMaterials) mEngine.destroy(m);
    mEngine.destroy(mShaftTarget);
    mEngine.destroy(mSoftTarget);
    for (auto* t : mFinishedTarget) mEngine.destroy(t);
    for (auto* t : mFinished) mEngine.destroy(t);
    for (auto* v : { mView, mSun, mHisSun, mCopy, mShaftView, mSoftView }) mEngine.destroy(v);
    for (auto* s : { mScene, mShade, mHisShade, mCopyScene, mShaftScene, mSoftScene }) mEngine.destroy(s);
    mEngine.destroy(mGrade);
    mEngine.destroy(mShadowTarget);
    mEngine.destroy(mHisTarget);
    for (auto* t : { mShadow, mHisShadow, mTable, mRidges, mShaftSteps, mShafts, mNone }) mEngine.destroy(t);
    for (int i = 0; i < TURNS; i++) { mEngine.destroy(mOrder[i]); mEngine.destroy(mCastOrder[i]); }
    for (auto e : mEyes) mEngine.destroyCameraComponent(e);
    EntityManager::get().destroy(3, mEyes);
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
    mirroring([&](MaterialInstance* m) { m->setParameter("mirror", mFinished[0], edge); });
    mCopyPaint->setParameter("picture", mFinished[0], edge);
    mReady = false;
    airSize();
}
float Trial::scale() const { return mView->getLastDynamicResolutionScale().x; }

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
    if (m.settled) settle(m.land);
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

    enter(m);
    // A room is drawn close to the eye (near.glsl).
    const double near = mInside ? .05 / 512 : .1, tall = near / lens, broad = tall * mWide / mHigh;
    mCamera->setProjection(Camera::Projection::PERSPECTIVE, (m.aside - 1) * broad, (m.aside + 1) * broad, (lift - 1) * tall, (lift + 1) * tall, near, 460);
    mCamera->setModelMatrix(mat4(pose));
    mat4f clip = mat4f(mCamera->getProjectionMatrix() * inverse(mat4(pose)));

    DynamicResolutionOptions size2;
    size2.enabled = true;
    size2.homogeneousScaling = true;
    size2.minScale = mBase * (s.steady ? s.mostScale : s.leastScale);
    size2.maxScale = mBase * s.mostScale;
    // MEDIUM left the edges in steps of the small picture, and more sharpness makes the grass noisy.
    size2.quality = mWithout == UPSCALE || LIGHT ? QualityLevel::LOW : QualityLevel::HIGH;
    size2.sharpness = mWithout == SHARP ? 0 : .3f;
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
    float texel = 2 * mReach / mShadowSize;
    float x = std::round(dot(hero, across) / texel) * texel, y = std::round(dot(hero, along) / texel) * texel;
    float3 middle = across * x + along * y + sun * dot(hero, sun);
    // A picture that the chip had no time for leaves its turn to the next one.
    if (mDone) { mNew ^= 1; mDone = false; }
    // What stands throws the same shadow for a few pictures, only his own would trail behind him. A large map that was
    // meant for a picture that never came is still due.
    if (mWithout != SHADOWS && (mShadeDue || mShadeWanted || mInside || m.settled || m.cleared || m.afresh || ++mShadeAge >= s.every
        || length(hero - mShadedAt) > .5f || dot(sun, mShadedSun) < .9998f)) {
        mShadeDue = true;
        mShadeWanted = false;
        mShadeAge = 0;
        mShadedAt = hero;
        mShadedSun = sun;
        mSunPose = mat4f{ float4{ across, 0 }, float4{ along, 0 }, float4{ sun, 0 }, float4{ middle + sun * 60.f, 1 } };
        mLamp->setProjection(Camera::Projection::ORTHO, -mReach, mReach, -mReach, mReach, 1, 110);
        mLamp->setModelMatrix(mSunPose);
        mShadowFrom = mat4f(mLamp->getProjectionMatrix() * mLamp->getViewMatrix());
        shade(focus, sun, eye, unit, float(m.clock));
    }
    {
        // A window of whole texels of that map around him.
        const float4 he = mShadowFrom * float4{ hero + float3{ 0, 1.1f, 0 }, 1 };
        const float x0 = std::floor((he.x * .5f + .5f) * mShadowSize) - HIS / 2, y0 = std::floor((he.y * .5f + .5f) * mShadowSize) - HIS / 2;
        mHisLamp->setProjection(Camera::Projection::ORTHO, -mReach + x0 * texel, -mReach + (x0 + HIS) * texel, -mReach + y0 * texel, -mReach + (y0 + HIS) * texel, 1, 110);
        mHisLamp->setModelMatrix(mSunPose);
        const float4 own{ x0, y0, float(mShadowSize), float(HIS) };
        aired([&](MaterialInstance* m) { m->setParameter("shadowFrom", mShadowFrom); m->setParameter("shadowOwn", own); });
        mHeroCast->setParameter("bones", bones.data(), bones.size());
    }
    if (mWithout != GROWTH) choose(eye, ahead, focus, clip, unit, float(m.clock));

    TextureSampler exactly(MinFilter::LINEAR, MagFilter::LINEAR);
    mView->setRenderTarget(mMirrors ? mFinishedTarget[mNew] : nullptr);
    mirroring([&](MaterialInstance* m) {
        m->setParameter("mirrorReady", mMirrors && mReady ? 1.f : 0.f);
        m->setParameter("mirrorNow", clip);
        m->setParameter("mirrorLast", mLast);
        m->setParameter("mirror", mFinished[mNew ^ 1], exactly);
    });
    mCopyPaint->setParameter("picture", mFinished[mNew], exactly);
    mClip = clip;

    const float clock = float(m.clock);
    aired([&](MaterialInstance* m) {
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
    });
    for (auto& g : mGroves) for (auto& level : g.levels) if (level.cast) {
        level.cast->setParameter("seconds", clock);
        level.cast->setParameter("unit", unit);
        level.cast->setParameter("focus", focus);
        level.cast->setParameter("eye", eye);
    }
    const float4 sight{ m.sight[0], m.sight[1], m.sight[2], m.sight[3] };
    for (auto& g : mGroves) if (g.kind.material != 2) for (auto& level : g.levels) for (auto* paint : { level.paint, level.shape, level.look }) if (paint) paint->setParameter("sight", sight);
    mHero->setParameter("bones", bones.data(), bones.size());
    TextureSampler edge(MinFilter::LINEAR, MagFilter::LINEAR);
    edge.setWrapModeS(WrapMode::REPEAT);
    mSkyPaint->setParameter("ridges", mRidges, edge);
    mSkyPaint->setParameter("veil", l[21]);
    mSea->setParameter("veil", l[21]);
    mRainPaint->setParameter("seconds", clock);
    mRainPaint->setParameter("amount", weather.x);
    mRainPaint->setParameter("tone", tone);
    mMote->setParameter("weather", weather);
    mButterfly->setParameter("tone", tone);
    mRainPaint->setParameter("focus", hero);
    mRainPaint->setParameter("eye", eye);
    auto& renderables = mEngine.getRenderableManager();
    renderables.setLayerMask(renderables.getInstance(mRainDrops), 1, m.wet > .01f ? 1 : 0);
    mPrint->setParameter("light", min(float3{ 1 }, (above + sunColor * sun.y) / float3{ 1.003f, .978f, .880f }) * (1 - .6f * m.wet));
    live(m, eye, hero, pose);

    // The rays through the middle and the edges of the picture, one unit deep.
    const float high = float(tall / near), wide = float(broad / near);
    mShaftPaint->setParameter("mid", ahead + pose[1].xyz * (high * lift) + pose[0].xyz * (wide * m.aside));
    mShaftPaint->setParameter("right", pose[0].xyz * wide);
    mShaftPaint->setParameter("up", pose[1].xyz * high);
    // Fog (weather 4) is what lies wholly over the sky.
    mShaftPaint->setParameter("haze", (.13f - .03f * noon + .40f * day * (1 - noon)) * (1 - .8f * weather.y) + (l[21] == 1 ? .5f : 0));
}

void Trial::without(int part) {
    mWithout = part;
    if (mTwice != (part != LAST && part != ONCE)) plants(part);
    if (mWhole != (part == WHOLE)) whole(part == WHOLE);
    corners();
    mView->setMultiSampleAntiAliasingOptions({ .enabled = part != SAMPLES_, .sampleCount = SAMPLES });
    BloomOptions glow = mView->getBloomOptions();
    glow.enabled = part != GLOW && !LIGHT;
    mView->setBloomOptions(glow);
    // `choose` shows them again.
    if (part == GROWTH) for (auto& g : mGroves) for (auto& l : g.levels) for (auto e : { l.seen, l.form, l.solid })
        if (e) mEngine.getRenderableManager().setLayerMask(mEngine.getRenderableManager().getInstance(e), 1, 0);
    mEngine.getRenderableManager().setLayerMask(mEngine.getRenderableManager().getInstance(mSeaSeen), 1, part == WATER ? 0 : 1);
    for (auto* own : { &mStay, &mHere }) for (auto e : own->ground) mEngine.getRenderableManager().setLayerMask(mEngine.getRenderableManager().getInstance(e), 1, part == GROUND ? 0 : 1);
}

void Trial::draw(Renderer& renderer) {
    if (mWithout != SHADOWS) {
        if (mShadeDue) renderer.render(mSun);
        renderer.render(mHisSun);
        mShadeDue = false;
    }
    if (mShades && mWithout != SHAFTS) for (auto* view : { mShaftView, mSoftView }) renderer.render(view);
    // The engine paints into a buffer whose sides are multiples of 16 and leaves the strip beyond the picture as it was. The
    // glow reads that strip too: what an earlier picture or another texture had there would shine in from the edge.
    renderer.setClearOptions({ .clearColor = { 0, 0, 0, 1 }, .clear = true });
    renderer.render(mView);
    renderer.setClearOptions({});
    if (mMirrors) renderer.render(mCopy);
    mLast = mClip;
    mReady = mMirrors;
    mDone = true;
}

}  // namespace proba
