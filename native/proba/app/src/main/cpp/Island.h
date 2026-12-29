#pragma once
#include <cstdint>
#include <string>
#include <vector>

// What tools/export.cjs has written: the island of the game, one round of its walk
// and the light of both kinds of weather. Everything points into the mapped file.
namespace proba {

struct Shape {
    int points = 0, corners = 0;
    const float* place = nullptr;      // 3
    const int8_t* normal = nullptr;    // 4
    const uint8_t* color = nullptr;    // 4, the square root of the paint
    const float* card = nullptr;       // 3
    const uint8_t* foliage = nullptr;  // 4
    const uint32_t* index = nullptr;
};
struct Ground {
    int side = 0;
    float west = 0, north = 0, step = 0;
    const float* height = nullptr;
    const uint8_t* color = nullptr;
    const int8_t* normal = nullptr;
    const uint8_t* stamps = nullptr;
};
struct Picture { std::string name; int wide = 0, high = 0, parts = 0; const uint8_t* data = nullptr; };
struct Kind {
    std::string name;
    int material = 0, species = 0, range = 0, casts = 0;  // material: 0 plant, 1 broadleaf, 2 stone, 3 thing
    float limits[2] = {};
    std::vector<Shape> levels;
    int count = 0;
    const float* spots = nullptr;  // 12 each: three axes and the place
};
// What stands still: the ground, the water, the plants and stones (art/island/native-land.js).
struct Land {
    Ground ground;
    const uint8_t* surf = nullptr;   // how far the waterline is, how deep the bed, where the swamp is: four bytes for every point of the ground
    // sandbar 3, turquoise 3, deep 3, width, level, how grey the stones are, rock of the cliffs 3, sand of the shore 3
    const float* tint = nullptr;
    std::vector<Kind> kinds;
    // The graphics tier (quality.js): texels of the shadow map, how far it reaches, tiles with things that cast one,
    // corner shade and sunlit air, wet ground and water that mirror the picture.
    int shadow = 2048, casters = 11, shades = 1, mirrors = 1;
    float reach = 25;
    int every = 2;                   // the shadows of all that stands are drawn anew at one picture of so many, at the least
    bool glow = true;                // bloom: the tiers from high up
    float ratio = 2, pixels = 2.6e6f;  // the largest picture: to a CSS pixel, and in all
    bool own = false;                // points into data that does not stay
};
struct Sky {
    int wide = 0, high = 0;
    const uint8_t* chart = nullptr;
    // sun direction 3, sun colour 3, strength, sky 3, earth 3, strength, haze 3, density, daylight 3, veil
    const float* light = nullptr;
};
struct Ridges { int count = 0; const float* rise = nullptr; };  // the far and the near one, by bearing
constexpr int BONES = 20, FLOCKS = 3;
struct Body { Shape shape; const uint16_t* bones = nullptr; const uint8_t* weights = nullptr; const float* part = nullptr; };
struct Walk {
    std::vector<Body> parts;
    int bones = 0, frames = 0, poses = 0;
    const float* pose = nullptr;     // bones * 12 + 3 for every other picture
    const float* view[2] = {};       // upright, lying: place 3, turn 4, lens and how far it is shifted up
};

// Finds and animals: what of them changes at which picture of the walk.
// `above` -1: it shines by itself (flame.mat).
// -2 and below: a veil (veil.mat). `casts` is a set of bits: 1 throws a shadow, 2 has bones, 4 opens up as a hut,
// 8 as a raft, 16 takes the light of a fire, 32 breathes, 64 has a pattern: where on its part each point is.
struct Model { Shape shape; int morphs = 0, above = 0, casts = 0; const float* deltas = nullptr; const uint16_t* bones = nullptr; const uint8_t* weights = nullptr; const float* part = nullptr; };
// 128 belongs to the room he is in, 256 is that room itself: 512 the tent, 1024 cloth that lets the sun through, 2048 what no sun gets to,
// 4096 seen from one side; 8192 is only there for the sun. 16384: no shadow falls on it, 32768: drawn as if it were closer, by its first weight.
struct Pose { int actor = 0, bones = 0; const float* rows = nullptr; };  // 12 to a bone
struct Change { float picture, actor, model, rows[12], weights[10]; };
struct Rings { int count = 0; const float* list = nullptr; };        // 16: three rows, phase, danger, strength, through plants
struct Print { float picture, slot, rows[12]; };

struct Island {
    Land land;
    std::vector<Picture> pictures;
    std::vector<Model> models;
    int actors = 0, changes = 0, prints = 0;
    const Change* change = nullptr;
    std::vector<Rings> rings;            // for every other picture
    const Print* print = nullptr;
    const float* contact = nullptr;      // three rows for every other picture
    Sky skies[2];
    Ridges ridges;
    Walk walk;
    bool read(const void* data, size_t size);
    const Picture* picture(const char* name) const;
};

// He is in his hut, his tent or a cave (art/island/native-room.js).
constexpr int ROOM_LIGHT = 19;
struct Room {
    int inside = 0;                      // 1, or 2 with the camera on its way up to the map
    const float* light = nullptr;        // sky 3, lamp and where 3, hand and where 3, light on him 3, how much of him is seen, shade at his feet 3, nothing of a cave nearer than
    int openings = 0, blocked = -1;      // -1: as before
    const float* planes = nullptr;       // four through the eye for each: what is outside of one of them is not seen through it
    const float* plants = nullptr;       // x and z of those that stand in its way
};

// What there is to see in one picture, from the recorded walk or from the running game (art/island/native.js).
struct Moment {
    bool afresh = false;                 // everything shown before is gone
    bool settled = false;                // `land` is new
    Land land;
    double clock = 0;                    // of wind, water and footprints
    float view[9] = {};                  // place 3, turn 4, lens and how far it is shifted up
    float wet = 0;                       // how much it rains
    float aside = 0;                     // how far the lens is shifted to the right
    const float* light = nullptr;        // as in Sky
    float fire[4] = {};                  // where the nearest one burns (x, z), how bright; how far plants step aside
    float sight[4] = {};                 // what he plays at, and how far the trees before it open up
    float glow[5] = {};                  // of the lamp in his hand: place 3, size, strength
    Room room;
    bool seen = true;                    // he himself
    bool dressed = false;                // `body` is new
    std::vector<Body> body;
    int bones = 0;
    const float* pose = nullptr;         // bones * 12 + 3
    std::vector<Model> models;           // new ones, numbered on
    int actors = 0;
    std::vector<const Change*> changes;
    Rings rings;
    std::vector<Print> prints;           // with the clock in place of the picture
    const float* contact = nullptr;
    bool cleared = false;                // `tiles` is new: nothing grows there
    int bare = 0;
    const int32_t* tiles = nullptr;
    std::vector<Pose> poses;             // of the others with bones
    struct Flock { int count = 0; const float* list = nullptr; } flocks[FLOCKS];  // twelve to a stick, a sign, a patch of foam
    // Points into the data, which has to stay as long as the moment. `island` lies ready for the lands that take from it.
    bool read(const void* data, size_t size, const Island& island);
};

}  // namespace proba
