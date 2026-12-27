#pragma once
#include "Island.h"
#include <filament/Box.h>
#include <filament/ColorGrading.h>
#include <filament/Engine.h>
#include <filament/ToneMapper.h>
#include <functional>
#include <math/mat4.h>
#include <memory>
#include <utils/Entity.h>
#include <vector>

// The island drawn by Filament: the same way, camera, plants and light as the walk of the game.
namespace proba {

struct Settings {
    bool rain = false, lying = false;
    float leastScale = .5f;    // resolution, a share of the screen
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
    void size(uint32_t wide, uint32_t high);
    // `at` is the second of the walk, `clock` the one of wind and water.
    void set(double at, double clock, const Settings& settings);
    void draw(filament::Renderer& renderer);
    double lasts() const { return mIsland.walk.frames / 60.; }
    float scale() const;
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
    filament::Texture *mShadow, *mTable, *mPlaces, *mOrder, *mCastOrder, *mCharts[2], *mRidges;
    std::vector<filament::Texture*> mPictures;
    filament::RenderTarget* mShadowTarget;
    std::vector<filament::Material*> mMaterials;
    std::vector<filament::MaterialInstance*> mInstances, mAired;  // aired: those with the shared light
    std::vector<filament::VertexBuffer*> mVertices;
    std::vector<filament::IndexBuffer*> mIndices;
    std::vector<utils::Entity> mEntities;
    std::vector<Grove> mGroves;
    std::unique_ptr<filament::ToneMapper> mTone;
    filament::ColorGrading* mGrade = nullptr;
    filament::MaterialInstance *mSkyPaint, *mRainPaint, *mHero, *mHeroCast;
    utils::Entity mRainDrops;
    uint32_t mWide = 1, mHigh = 1;
    bool mShadeNow = false, mFirst = true;
    int mTurn = 0, mDrawn = 0, mCorners = 0;
    float mPlacesWide = 1536;

    filament::Texture* picture(const char* name);
    Buffers buffers(const Shape& shape, const uint16_t* bones = nullptr, const uint8_t* weights = nullptr);
    utils::Entity renderable(const Buffers& b, filament::MaterialInstance* paint, const filament::Box& box, bool culled, int instances, int priority);
    void ground(filament::Material* material);
    void groves(filament::Material* const* byKind, filament::Material* cast);
    void choose(filament::math::float3 eye, filament::math::float3 ahead, filament::math::float3 focus, const filament::math::mat4f& clip, float unit);
    void shade(filament::math::float3 focus, filament::math::float3 sun, filament::math::float3 eye, float unit);
};

}  // namespace proba
