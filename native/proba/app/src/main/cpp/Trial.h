#pragma once
#include "Island.h"
#include <filament/TextureSampler.h>
#include <filament/Box.h>
#include <filament/ColorGrading.h>
#include <filament/Engine.h>
#include <filament/ToneMapper.h>
#include <functional>
#include <map>
#include <math/mat4.h>
#include <memory>
#include <utils/Entity.h>
#include <vector>

// The island drawn by Filament: the same way, camera, plants and light as the walk of the game.
namespace proba {

struct Settings {
    bool rain = false, lying = false;
    float leastScale = 1;      // resolution, a share of the largest picture the game would draw. With both alike it holds still
    float mostScale = 1.f;
    bool steady = false;       // no dynamic resolution (for pictures)
    int rate = 60;             // pictures a second
    float hertz = 60;
};

class Trial {
public:
    using Loader = std::function<std::vector<uint8_t>(const char* name)>;
    Trial(filament::Engine& engine, const Island& island, const Loader& material);
    ~Trial();
    static inline uint8_t SAMPLES = 2;  // to a pixel, as in the game; set before the first Trial
    // `base` is that largest picture, as a share of the screen (viewer.js: two pixels to a CSS pixel, 2.6 million at most).
    void size(uint32_t wide, uint32_t high, float base = 1);
    // `at` is the second of the walk, `clock` the one of wind and water.
    void set(double at, double clock, const Settings& settings) { show(recorded(at, clock, settings), settings); }
    // The same from the running game: the moment has to stay until this returns, not longer.
    void show(const Moment& moment, const Settings& settings);
    // Between beginFrame and endFrame. `set` and `mirrors` belong before beginFrame: the engine hands
    // the numbers of the materials to the chip there, and later ones would only count for the next picture.
    void draw(filament::Renderer& renderer);
    double lasts() const { return mIsland.walk.frames / 60.; }
    void mirrors(bool on);  // whether wet ground and water show what stands around them
    float scale() const;  // of the screen
    float largest() const { return mBase; }
    int drawn() const { return mDrawn; }       // plants and stones
    int corners() const { return mCorners; }   // triangles in the picture
    filament::View* view() { return mView; }

private:
    struct Level { utils::Entity seen, shade; filament::MaterialInstance *paint = nullptr, *cast = nullptr; int corners = 0; };
    struct Block { float x0, y0, z0, x1, y1, z1; int from, to; };
    struct Grove { const Kind* kind; int first; std::vector<Level> levels; std::vector<Block> blocks; std::vector<float> reach, radius; float middle[3]; };
    struct Buffers { filament::VertexBuffer* points; filament::IndexBuffer* corners; int count; };

    filament::Engine& mEngine;
    const Island& mIsland;
    filament::Scene *mScene, *mShade;
    filament::View *mView, *mSun;
    filament::Camera *mCamera, *mLamp;
    utils::Entity mEyes[2];
    filament::Texture *mShadow, *mTable, *mPlaces, *mRidges;
    // Which plants are drawn, in four turns: the chip may still read the one of an earlier picture.
    static constexpr int TURNS = 4;
    filament::Texture *mOrder[TURNS], *mCastOrder[TURNS];
    int mOrderTurn = 0, mCastTurn = 0;
    std::vector<filament::Texture*> mPictures;
    filament::RenderTarget* mShadowTarget;
    std::vector<filament::Material*> mMaterials;
    std::vector<filament::MaterialInstance*> mInstances, mAired;  // aired: those with the shared light (`lit`)
    std::vector<filament::VertexBuffer*> mVertices;
    std::vector<filament::IndexBuffer*> mIndices;
    std::vector<utils::Entity> mEntities;
    std::vector<Grove> mGroves;
    std::unique_ptr<filament::ToneMapper> mTone;
    filament::ColorGrading* mGrade = nullptr;
    filament::MaterialInstance *mSkyPaint, *mRainPaint, *mHero, *mHeroCast;
    utils::Entity mRainDrops;
    uint32_t mWide = 1, mHigh = 1;
    // The last two finished pictures: wet ground mirrors the one before, the screen gets the new one.
    filament::Texture* mFinished[2] = {};
    filament::RenderTarget* mFinishedTarget[2] = {};
    filament::Scene* mCopyScene = nullptr;
    filament::View* mCopy = nullptr;
    filament::MaterialInstance* mCopyPaint = nullptr;
    std::vector<filament::MaterialInstance*> mMirroring;
    filament::math::mat4f mLast, mClip;
    bool mMirrors = false, mReady = false;
    int mNew = 0;
    // Life.cpp
    struct Look { utils::Entity seen, shade; filament::MaterialInstance *paint = nullptr, *cast = nullptr; };
    struct Shown { int model = -1; };
    struct Made { Buffers shape; filament::Box box; filament::Texture* deltas; int points, above, flags; bool alive; };
    std::vector<Made> mMade;                   // the models of finds and animals
    std::map<std::pair<int, int>, filament::MaterialInstance*> mStill;
    std::vector<filament::MaterialInstance*> mVeils;
    filament::MaterialInstance* mStillCast;
    filament::Material *mThing, *mAlive, *mAliveCast, *mBoned, *mBonedCast, *mCut, *mVeil;
    std::vector<std::map<int, Look>> mActors;  // by the model they take
    std::vector<Shown> mShown;
    std::vector<filament::math::float4> mPrinted;
    filament::MaterialInstance *mRing[2], *mPrint, *mMote, *mButterfly, *mShaftPaint, *mFlame, *mGlow;
    utils::Entity mRings[2], mPrints, mMotes, mButterflies, mHalo, mAsker;
    filament::Texture* mShafts = nullptr;
    filament::RenderTarget* mShaftTarget = nullptr;
    filament::Scene* mShaftScene;
    filament::View* mShaftView;
    int mPicture = -1, mChange = 0, mPrintAt = 0;
    float mAhead = 0, mBase = 1;
    filament::Texture* mRelief = nullptr;  // chips of stone
    filament::TextureSampler mSoft{ filament::TextureSampler::MinFilter::LINEAR_MIPMAP_LINEAR, filament::TextureSampler::MagFilter::LINEAR, filament::TextureSampler::WrapMode::REPEAT };
    Moment mMoment;                            // the one of the recorded walk
    std::vector<float> mPose;
    std::vector<Buffers> mBody;
    std::vector<utils::Entity> mBodySeen, mBodyShade;
    std::vector<uint8_t> mBare;                // by tile, empty when plants stand everywhere
    const Moment& recorded(double at, double clock, const Settings& settings);
    void learn(const Model& model);
    Look& look(size_t actor, int model);
    void lit(filament::MaterialInstance* paint);
    void dress(const std::vector<Body>& body);
    bool bare(const float* spot) const;
    void life(const std::function<filament::Material*(const char*, const char*)>& material);
    void live(const Moment& moment, filament::math::float3 eye, filament::math::float3 hero, const filament::math::mat4f& pose);
    void airSize();
    Buffers cards(const std::vector<filament::math::float3>& place, const std::vector<filament::math::float4>& more, const std::vector<uint16_t>& corners);
    bool mDone = true;
    int mDrawn = 0, mCorners = 0;
    float mPlacesWide = 1536;

    filament::Texture* picture(const char* name);
    // `part` is only for things: where on its part a point is, for the painted patterns.
    Buffers buffers(const Shape& shape, const uint16_t* bones = nullptr, const uint8_t* weights = nullptr, const float* part = nullptr, bool thing = false);
    utils::Entity renderable(const Buffers& b, filament::MaterialInstance* paint, const filament::Box& box, bool culled, int instances, int priority);
    void ground(filament::Material* material);
    void groves(filament::Material* const* byKind, filament::Material* cast);
    void choose(filament::math::float3 eye, filament::math::float3 ahead, filament::math::float3 focus, const filament::math::mat4f& clip, float unit);
    void shade(filament::math::float3 focus, filament::math::float3 sun, filament::math::float3 eye, float unit);
};

}  // namespace proba
