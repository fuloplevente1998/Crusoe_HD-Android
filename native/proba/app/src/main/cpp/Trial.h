#pragma once
#include "Horizon.h"
#include "Island.h"
#include <filament/TextureSampler.h>
#include <filament/Box.h>
#include <filament/ColorGrading.h>
#include <filament/Engine.h>
#include <filament/ToneMapper.h>
#include <functional>
#include <map>
#include <tuple>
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
    int every = 1;             // the shadows of all that stands are drawn at one picture of so many
    float hertz = 60;
};

class Trial {
public:
    using Loader = std::function<std::vector<uint8_t>(const char* name)>;
    Trial(filament::Engine& engine, const Island& island, const Loader& material);
    ~Trial();
    static inline uint8_t SAMPLES = 2;  // to a pixel, as in the game; set before the first Trial
    // For weak chips, the low tier: cheaper shadows, no relief on ground and leaves, no glow and a plainer enlargement, so
    // that the picture is graded where it is drawn and leaves the chip once. Set before a Trial, it holds as long as that one.
    static inline bool LIGHT = false;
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
    // Another island, or the same with another reach of the plants. Before the first picture.
    void settle(const Land& land);
    // Whether wet ground and water show what stands around them: in rain and near water. For the picture that `moment` is.
    void mirrors(const Moment& moment);
    void mirrors(bool on);
    float scale() const;  // of the screen
    float largest() const { return mBase; }
    int drawn() const { return mDrawn; }       // plants and stones
    int triangles() const { return mCorners; }   // triangles in the picture
    filament::View* view() { return mView; }
    // Test builds: draws without one of these, to find what costs a phone the most (Trial.cpp).
    enum Part { ALL, SHADOWS, CORNERS, SHAFTS, SAMPLES_, UPSCALE, GLOW, GROWTH, WATER, GROUND, LAST, ONCE, FLAT, MIRRORS, HILLS, WHOLE, SHARP, PARTS };
    void without(int part);

private:
    struct Buffers { filament::VertexBuffer* points; filament::IndexBuffer* corners; int count; };
    struct Level { utils::Entity seen, shade, form, solid; filament::MaterialInstance *paint = nullptr, *cast = nullptr, *shape = nullptr, *look = nullptr, *firm = nullptr; Buffers model, whole; int corners = 0; };
    struct Block { float x0, y0, z0, x1, y1, z1; int from, to; };
    struct Grove { Kind kind; std::vector<float> spots; int first; std::vector<Level> levels; std::vector<Block> blocks; std::vector<float> reach, radius, top, wide; float middle[3]; };

    filament::Engine& mEngine;
    const Island& mIsland;
    // His shadow has a small map of its own (mHis…), as fine as the large one.
    filament::Scene *mScene, *mShade, *mHisShade;
    filament::View *mView, *mSun, *mHisSun;
    filament::Camera *mCamera, *mLamp, *mHisLamp;
    utils::Entity mEyes[3];
    filament::Texture *mShadow, *mHisShadow, *mTable, *mPlaces, *mRidges;
    // Which plants are drawn, in four turns: the chip may still read the one of an earlier picture.
    static constexpr int TURNS = 4;
    filament::Texture *mOrder[TURNS], *mCastOrder[TURNS];
    int mOrderTurn = 0, mCastTurn = 0;
    filament::RenderTarget *mShadowTarget, *mHisTarget;
    static constexpr int HIS = 192;             // texels
    // How the sun looked at the large map when it was last drawn, how old that is, and whether it is drawn with this picture.
    filament::math::mat4f mSunPose, mShadowFrom;
    filament::math::float3 mShadedAt, mShadedSun;
    int mShadeAge = 1000;
    bool mShadeDue = true, mShadeWanted = true;
    std::vector<size_t> mBeside;                // actors whose shadow is drawn with his: what he holds, who touches him
    std::vector<filament::Material*> mMaterials;
    // What was made and has to go again: all that stays, and what belongs to the island he is on.
    struct Owned {
        std::vector<filament::MaterialInstance*> instances, aired, mirroring;  // aired: those with the shared light (`lit`)
        std::vector<filament::VertexBuffer*> vertices;
        std::vector<filament::IndexBuffer*> indices;
        std::vector<filament::Texture*> pictures;
        std::vector<utils::Entity> entities, ground;
    } mStay, mHere, *mTo = &mStay;
    void clear(Owned& own);
    template <class F> void aired(F&& f) { for (auto* own : { &mStay, &mHere }) for (auto* m : own->aired) f(m); }
    template <class F> void mirroring(F&& f) { for (auto* own : { &mStay, &mHere }) for (auto* m : own->mirroring) f(m); }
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
    filament::math::mat4f mLast, mClip;
    bool mMirrors = false, mReady = false;
    int mNew = 0;
    // Life.cpp
    struct Look { utils::Entity seen, shade; filament::MaterialInstance *paint = nullptr, *cast = nullptr; };
    struct Shown { int model = -1, beside = 0, still = 0; };  // beside: 1 with him, 2 about to leave
    struct Made { Buffers shape; filament::Box box; filament::Texture* deltas; int points, above, flags; bool alive; };
    std::vector<Made> mMade;                   // the models of finds and animals
    std::map<std::pair<int, int>, filament::MaterialInstance*> mStill;
    std::vector<filament::MaterialInstance*> mVeils;
    filament::MaterialInstance* mStillCast;
    filament::Material *mThing, *mAlive, *mAliveCast, *mBoned, *mBonedCast, *mCut, *mVeil, *mSwimmer;
    std::vector<std::map<int, Look>> mActors;  // by the model they take
    std::vector<Shown> mShown;
    std::vector<filament::math::float4> mPrinted;
    filament::MaterialInstance *mRing[2], *mPrint, *mMote, *mButterfly, *mShaftPaint, *mFlame, *mFlameIn, *mGlow;
    struct Flock { utils::Entity seen; filament::MaterialInstance* paint; std::vector<filament::math::float4> list; } mFlocks[FLOCKS];
    utils::Entity mRings[2], mPrints, mMotes, mButterflies, mHalo, mAsker;
    // As its steps come out, and softened: that one the surfaces read.
    filament::Texture *mShaftSteps = nullptr, *mShafts = nullptr;
    filament::RenderTarget *mShaftTarget = nullptr, *mSoftTarget = nullptr;
    filament::Scene *mShaftScene, *mSoftScene;
    filament::View *mShaftView, *mSoftView;
    filament::MaterialInstance* mSoftPaint;
    int mPicture = -1, mChange = 0, mPrintAt = 0;
    float mAhead = 0, mBase = 1;
    filament::Texture* mRelief = nullptr;  // chips of stone
    filament::Texture* mStones = nullptr;  // gravel, stony earth and cracked slabs of the ground
    filament::TextureSampler mSoft{ filament::TextureSampler::MinFilter::LINEAR_MIPMAP_LINEAR, filament::TextureSampler::MagFilter::LINEAR, filament::TextureSampler::WrapMode::REPEAT };
    Moment mMoment;                            // the one of the recorded walk
    std::vector<float> mPose;
    std::vector<Buffers> mBody;
    std::vector<utils::Entity> mBodySeen, mBodyShade;
    std::vector<uint8_t> mWaters;              // squares of three tiles with water in them
    int mWaterSide = 0;
    bool mWhole = false;                       // the trial shows the plants with whole leaves
    Horizon mHorizon;                          // what is behind the hills
    std::vector<uint8_t> mBare;                // by tile, empty when plants stand everywhere
    const Moment& recorded(double at, double clock, const Settings& settings);
    void learn(const Model& model);
    Look& look(size_t actor, int model);
    filament::MaterialInstance* room(int flags);
    void lit(filament::MaterialInstance* paint);
    void dress(const std::vector<Body>& body);
    bool bare(const float* spot) const;
    void enter(const Moment& moment);
    void shine(filament::MaterialInstance* room);
    void corners();
    // While he is in a room: whether no opening shows a round thing, and whether a plant is left out.
    bool unseen(filament::math::float3 middle, float radius) const;
    bool shut(const float* spot, filament::math::float3 middle, float radius) const;
    void life(const std::function<filament::Material*(const char*, const char*)>& material);
    void flocks();
    void live(const Moment& moment, filament::math::float3 eye, filament::math::float3 hero, const filament::math::mat4f& pose);
    void airSize();
    Buffers cards(const std::vector<filament::math::float3>& place, const std::vector<filament::math::float4>& more, const std::vector<uint16_t>& corners);
    // The room he is in.
    int mInside = 0;
    filament::math::float3 mEye;
    std::vector<filament::math::float3> mPlanes;
    std::vector<uint64_t> mBlocked;            // sorted, see `placed`
    std::vector<filament::MaterialInstance*> mRooms;
    float mRoomLight[ROOM_LIGHT] = {};  // as the last moment inside told it
    filament::Material *mGhost, *mHollow, *mRoomy[2][2][2][2] = {}, *mCave[2][2] = {};
    filament::Texture *mRug, *mRock = nullptr, *mSand = nullptr;
    filament::MaterialInstance *mHeroOut, *mHeroIn;
    std::function<filament::Material*(const char*, const std::vector<const char*>&)> mMake;
    filament::MaterialInstance* mSea;
    utils::Entity mSeaSeen;
    filament::Material *mPlant, *mBroad, *mStony, *mSolid, *mCaster, *mSoil, *mWater;
    filament::Texture *mSheet, *mSprays, *mLeaves, *mGrain;
    filament::Texture* mNone = nullptr;        // black, for the sunlit air where there is none
    float mReach = 25, mCasters = 0, mGrey = 0;  // of the shadows, in world units; how grey the stones are
    int mShadowSize = 0;                          // texels of the shadow map
    bool mShades = true, mMayMirror = true, mTwice = true, mTierGlow = true;
    void applyGlow();
    Owned* mGrown = nullptr;                      // whose the plants are
    filament::Material *mForm[2] = {}, *mLook[2] = {};
    int mWithout = ALL;
    bool mDone = true;
    int mDrawn = 0, mCorners = 0;
    float mPlacesWide = 1536;

    filament::Texture* picture(const char* name, bool plain = false);
    // `part` is only for things: where on its part a point is, for the painted patterns.
    Buffers buffers(const Shape& shape, const uint16_t* bones = nullptr, const uint8_t* weights = nullptr, const float* part = nullptr, bool thing = false);
    utils::Entity renderable(const Buffers& b, filament::MaterialInstance* paint, const filament::Box& box, bool culled, int instances, int priority);
    void ground(const Land& land);
    void groves(const Land& land);
    filament::MaterialInstance* grown(filament::Material* material, const Kind& kind, size_t level, size_t levels);
    void whole(bool on);
    void forms(Level& level, const Kind& k, size_t l);
    // Plants after everything else, in two passes (first where they are, then the look of what is left to be seen of them), or as they are.
    void plants(int part);
    static constexpr uint8_t BEFORE = 1, USUAL = 2;  // channels: one is drawn after the other
    void sea(const Land& land);
    void shadows(int size);
    void choose(filament::math::float3 eye, filament::math::float3 ahead, filament::math::float3 focus, const filament::math::mat4f& clip, float unit, float clock);
    void shade(filament::math::float3 focus, filament::math::float3 sun, filament::math::float3 eye, float unit, float clock);
};

}  // namespace proba
