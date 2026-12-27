#include "Trial.h"
#include <algorithm>
#include <android/asset_manager_jni.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <cmath>
#include <cstdarg>
#include <cstdio>
#include <filament/Renderer.h>
#include <filament/SwapChain.h>
#include <filament/View.h>
#include <string>

using namespace filament;

// Everything here runs on the one drawing thread of Trial.java.
namespace {
struct Round { bool rain; int rate; };
constexpr Round ROUNDS[] = { { false, 60 }, { true, 60 }, { false, 120 }, { true, 120 } };
constexpr double WARM = 2;  // seconds of a round before it counts

struct App {
    AAsset* data = nullptr;
    proba::Island island;
    Engine* engine = nullptr;
    Renderer* renderer = nullptr;
    SwapChain* chain = nullptr;
    ANativeWindow* window = nullptr;
    std::unique_ptr<proba::Trial> trial;
    proba::Settings settings;
    bool rain = false;
    int rate = 60;
    double at = 0, clock = 20;
    int64_t last = 0, drawn = 0;     // when the screen last called, and when a picture was last drawn
    uint32_t wide = 0, high = 0, frames = 0, lastSeen = 0;
    float hertz = 60;
    // The measurement: a round in each weather at each rate.
    int round = -1;
    double done = 0;
    std::vector<double> begun, shown, gpu;
    double scales = 0, plants = 0, triangles = 0;
    int skipped = 0;
    // The resolution goes in the steps of the game and rarely: one that follows every picture makes them all tremble.
    int level = 1, changed = 0, seen = 0, calm = 0, patience = 4, lasted = 99;
    double chipSum = 0, stepSum = 0;
    int chips = 0;
    std::string report, results;
    // The line on the screen.
    int64_t since = 0;
    int count = 0;
    float fps = 0, chip = 0;
};
App* app = nullptr;
constexpr float SIZES[] = { 1, .88f, .76f, .64f };

std::string text(const char* format, ...) {
    char line[512];
    va_list list;
    va_start(list, format);
    vsnprintf(line, sizeof line, format, list);
    va_end(list);
    return line;
}

void rates() {
    Renderer::DisplayInfo info;
    info.refreshRate = app->hertz;
    app->renderer->setDisplayInfo(info);
    Renderer::FrameRateOptions options;
    options.interval = uint8_t(std::max(1.f, std::round(app->hertz / app->settings.rate)));
    options.headRoomRatio = .12f;
    app->renderer->setFrameRateOptions(options);
}
void apply() {
    app->settings.rain = app->round < 0 ? app->rain : ROUNDS[app->round].rain;
    app->settings.rate = app->round < 0 ? app->rate : ROUNDS[app->round].rate;
    app->settings.hertz = app->hertz;
    app->settings.leastScale = app->settings.mostScale = SIZES[app->level];
    rates();
}
// Every sixty pictures: smaller when the chip is behind, larger when it would have room for that for a while.
void resize(double step) {
    app->stepSum += step * 1000;
    if (++app->seen < 60) return;
    const double due = 1000. / app->settings.rate, average = app->stepSum / app->seen, chip = app->chips ? app->chipSum / app->chips : 0;
    app->seen = app->chips = 0;
    app->stepSum = app->chipSum = 0;
    app->lasted++;
    int& level = app->level;
    const int before = level;
    if ((chip > due * .96 || average > due * 1.14) && level + 1 < int(std::size(SIZES))) {
        // A finer one that did not last is not tried again so soon.
        app->patience = app->lasted < 20 ? std::min(24, app->patience * 2) : 4;
        level++;
    } else if (level && chip > 0) {
        const double more = SIZES[level - 1] / SIZES[level];
        app->calm = chip * more * more < due * .84 ? app->calm + 1 : 0;
        if (app->calm >= app->patience) { level--; app->lasted = 0; }
    }
    if (level == before) return;
    app->calm = 0;
    app->changed++;
    app->settings.leastScale = app->settings.mostScale = SIZES[level];
}
void clean() {
    app->changed = 0;
    app->begun.clear(); app->shown.clear(); app->gpu.clear();
    app->scales = app->plants = app->triangles = app->done = 0;
    app->skipped = 0;
}
double share(std::vector<double> v, double part) {
    if (v.empty()) return 0;
    std::sort(v.begin(), v.end());
    return v[std::min(v.size() - 1, size_t(part * v.size()))];
}
void finish() {
    // When the pictures were really shown, where the phone tells. Else when they were begun.
    bool real = app->shown.size() > app->begun.size() * 3 / 4;
    auto& times = real ? app->shown : app->begun;
    std::vector<double> gaps;
    for (size_t i = 1; i < times.size(); i++) gaps.push_back(times[i] - times[i - 1]);
    double all = 0;
    int slow = 0, uneven = 0;
    const double beat = 1000. / app->settings.rate;
    for (double g : gaps) { all += g; slow += g > 40; uneven += g > beat * 1.6; }
    double n = std::max<size_t>(1, app->begun.size()), part = app->scales / n;
    app->results += text("%s, %d FPS cél: %.1f FPS · képidő 95%%: %.1f ms, leghosszabb %.0f ms · akadás (40 ms felett): %d · késett kép: %d (%.1f%%)\n",
        app->settings.rain ? "Eső" : "Napsütés", app->settings.rate, all > 0 ? 1000 * gaps.size() / all : 0, share(gaps, .95), share(gaps, 1), slow, uneven, gaps.empty() ? 0 : 100. * uneven / gaps.size());
    app->results += text("   lépték %.2f (%.0f×%.0f) · grafikus chip %.1f ms, 95%%: %.1f ms · növény %.0f · háromszög %.0f ezer · kihagyott %d · méretváltás %d · idő: %s\n",
        part / app->trial->largest(), app->wide * part, app->high * part, share(app->gpu, .5), share(app->gpu, .95), app->plants / n, app->triangles / n / 1000, app->skipped, app->changed, real ? "kijelző" : "rajzolás");
}
void note(int64_t now, double step) {
    // What became known of earlier pictures.
    auto history = app->renderer->getFrameInfoHistory(std::min<size_t>(8, app->renderer->getMaxFrameHistorySize()));
    for (size_t i = history.size(); i--;) {
        auto& f = history[i];
        if (f.frameId <= app->lastSeen || f.gpuFrameDuration < 0 || f.displayPresent == Renderer::FrameInfo::PENDING) continue;
        app->lastSeen = f.frameId;
        app->chipSum += f.gpuFrameDuration / 1e6;
        app->chips++;
        app->chip += (f.gpuFrameDuration / 1e6f - app->chip) * .1f;
        if (app->round < 0 || app->done < WARM) continue;
        app->gpu.push_back(f.gpuFrameDuration / 1e6);
        if (f.displayPresent > 0) app->shown.push_back(f.displayPresent / 1e6);
    }
    if (app->round < 0) return;
    app->done += step;
    if (app->done >= WARM) {
        app->begun.push_back(now / 1e6);
        app->scales += app->trial->scale();
        app->plants += app->trial->drawn();
        app->triangles += app->trial->corners();
    }
    if (app->done < WARM + app->trial->lasts()) return;
    finish();
    clean();
    if (++app->round == int(std::size(ROUNDS))) {
        app->round = -1;
        app->report = text("Motorpróba 5 · kijelző %.0f Hz, %u×%u, %s, %s\n", app->hertz, app->wide, app->high, app->wide > app->high ? "fekvő" : "álló",
            app->engine->getBackend() == backend::Backend::VULKAN ? "Vulkan" : "OpenGL") + app->results;
    }
    app->at = -WARM + app->trial->lasts();
    apply();
}
void release() {
    if (app->chain) app->engine->destroy(app->chain);
    app->chain = nullptr;
    app->engine->flushAndWait();
    if (app->window) ANativeWindow_release(app->window);
    app->window = nullptr;
}
}  // namespace

#define CALL(type, name) extern "C" JNIEXPORT type JNICALL Java_hu_crusoe_standalone_proba_Trial_##name

CALL(jstring, start)(JNIEnv* env, jclass, jobject manager, jboolean vulkan) {
    app = new App;
    AAssetManager* assets = AAssetManager_fromJava(env, manager);
    app->data = AAssetManager_open(assets, "island.bin", AASSET_MODE_BUFFER);
    const void* bytes = app->data ? AAsset_getBuffer(app->data) : nullptr;
    if (!bytes || !app->island.read(static_cast<const uint8_t*>(bytes), size_t(AAsset_getLength64(app->data)))) return env->NewStringUTF("A sziget adatai nem olvashatók.");
    app->engine = Engine::Builder().backend(vulkan ? backend::Backend::VULKAN : backend::Backend::OPENGL).build();
    if (!app->engine) return env->NewStringUTF(vulkan ? "A Vulkan nem indult el." : "Az OpenGL nem indult el.");
    app->renderer = app->engine->createRenderer();
    app->trial = std::make_unique<proba::Trial>(*app->engine, app->island, [&](const char* name) {
        AAsset* a = AAssetManager_open(assets, (std::string("materials/") + name + ".filamat").c_str(), AASSET_MODE_BUFFER);
        auto* from = static_cast<const uint8_t*>(AAsset_getBuffer(a));
        std::vector<uint8_t> all(from, from + AAsset_getLength64(a));
        AAsset_close(a);
        return all;
    });
    app->engine->flushAndWait();
    return nullptr;
}
CALL(void, surface)(JNIEnv* env, jclass, jobject surface, jint wide, jint high, jfloat hertz, jfloat density) {
    if (!app || !app->trial) return;
    release();
    if (!surface) return;
    app->window = ANativeWindow_fromSurface(env, surface);
    app->chain = app->engine->createSwapChain(app->window);
    app->wide = uint32_t(wide);
    app->high = uint32_t(high);
    app->hertz = hertz;
    app->settings.lying = wide > high;
    // viewer.js on Ultra: two pixels to a CSS pixel at most, 2.6 million in all.
    const double css = double(wide) * high / (density * density);
    app->trial->size(app->wide, app->high, float(std::min({ double(density), 2., std::sqrt(2.6e6 / css) }) / density));
    app->last = 0;
    if (app->round >= 0) { app->round = -1; app->report = "A mérés megszakadt, mert a kép mérete megváltozott."; }
    clean();
    apply();
}
CALL(void, choose)(JNIEnv*, jclass, jboolean rain, jint rate) {
    if (!app || !app->trial) return;
    app->rain = rain;
    app->rate = rate;
    apply();
}
CALL(void, measure)(JNIEnv*, jclass, jboolean begin) {
    if (!app || !app->trial) return;
    clean();
    app->results.clear();
    app->report.clear();
    app->round = begin ? 0 : -1;
    if (begin) app->at = app->trial->lasts() - WARM;
    apply();
}
// A call of the screen. True when a picture was drawn.
CALL(jboolean, frame)(JNIEnv*, jclass, jlong now) {
    if (!app || !app->chain) return false;
    const double period = 1e9 / app->hertz;
    if (!app->last) { app->last = now; app->drawn = now; }
    // Not every call wants a picture: at 60 of 120 every second one does.
    if (now - app->drawn < 1e9 / app->settings.rate - period * .5) return false;
    double step = std::min((now - app->drawn) / 1e9, .25);
    app->drawn = app->last = now;
    app->at += step;
    app->clock += step;
    if (app->at < 0) app->at = 0;
    if (app->at >= app->trial->lasts()) app->at = std::fmod(app->at, app->trial->lasts());
    app->renderer->setPresentationTime(now + int64_t(period * (app->settings.rate * 1.5 < app->hertz ? 3 : 2)));
    app->trial->mirrors(app->settings.rain);
    app->trial->set(app->at, app->clock, app->settings);
    if (!app->renderer->beginFrame(app->chain, uint64_t(now))) {
        // The chip is behind. The time went by, the next picture shows it.
        if (app->round >= 0 && app->done >= WARM) app->skipped++;
        if (app->round >= 0) app->done += step;
        return false;
    }
    app->trial->draw(*app->renderer);
    app->renderer->endFrame();
    note(now, step);
    resize(step);
    app->frames++;
    app->count++;
    if (now - app->since > 1000000000) {
        app->fps = app->count * 1e9f / float(now - app->since);
        app->since = now;
        app->count = 0;
    }
    return true;
}
CALL(jstring, status)(JNIEnv* env, jclass) {
    if (!app || !app->trial) return nullptr;
    std::string line = text("%.0f FPS · lépték %.2f · chip %.1f ms", app->fps, app->trial->scale() / app->trial->largest(), app->chip);
    if (app->round >= 0) line = text("Mérés %d/%d · %.0f mp · ", app->round + 1, int(std::size(ROUNDS)),
        (std::size(ROUNDS) - app->round) * (app->trial->lasts() + WARM) - app->done) + line;
    return env->NewStringUTF(line.c_str());
}
CALL(jstring, report)(JNIEnv* env, jclass) {
    if (!app || app->report.empty()) return nullptr;
    jstring s = env->NewStringUTF(app->report.c_str());
    app->report.clear();
    return s;
}
CALL(void, stop)(JNIEnv*, jclass) {
    if (!app) return;
    if (app->engine) {
        release();
        app->trial.reset();
        if (app->renderer) app->engine->destroy(app->renderer);
        Engine::destroy(&app->engine);
    }
    if (app->data) AAsset_close(app->data);
    delete app;
    app = nullptr;
}
