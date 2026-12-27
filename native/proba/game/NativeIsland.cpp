#include "../app/src/main/cpp/Pace.h"
#include "../app/src/main/cpp/Trial.h"
#include <android/asset_manager_jni.h>
#include <android/native_window_jni.h>
#include <cmath>
#include <cstdio>
#include <filament/Renderer.h>
#include <filament/SwapChain.h>
#include <filament/View.h>
#include <iterator>
#include <string>

using namespace filament;

// The native renderer inside the game (NativeIsland.java). Everything here runs on its one drawing thread.
namespace {
struct Link {
    AAsset* data = nullptr;
    proba::Island island;
    proba::Moment moment;
    std::unique_ptr<proba::Trial> trial;
    proba::Settings settings;
    proba::Pace pace;
    Engine* engine = nullptr;
    Renderer* renderer = nullptr;
    SwapChain* chain = nullptr;
    ANativeWindow* window = nullptr;
    int64_t last = 0;
    uint32_t seen = 0;
    float beat = 0, hertz = 0;
    // The measurement: when the pictures reached the screen, and what the chip needed.
    bool measuring = false;
    std::vector<double> shown, chip;
    double sizes = 0;
    int drawn = 0, skipped = 0;
};

double part(std::vector<double>& v, double share) {
    if (v.empty()) return 0;
    std::sort(v.begin(), v.end());
    return v[std::min(v.size() - 1, size_t(share * v.size()))];
}
void history(Link& l) {
    auto known = l.renderer->getFrameInfoHistory(std::min<size_t>(8, l.renderer->getMaxFrameHistorySize()));
    for (size_t i = known.size(); i--;) {
        auto& f = known[i];
        if (f.frameId <= l.seen || f.gpuFrameDuration < 0 || f.displayPresent == Renderer::FrameInfo::PENDING) continue;
        l.seen = f.frameId;
        l.pace.chip(f.gpuFrameDuration / 1e6);
        if (!l.measuring) continue;
        l.chip.push_back(f.gpuFrameDuration / 1e6);
        if (f.displayPresent > 0) l.shown.push_back(f.displayPresent / 1e6);
    }
}
void release(Link& l) {
    if (l.chain) l.engine->destroy(l.chain);
    l.chain = nullptr;
    l.engine->flushAndWait();
    if (l.window) ANativeWindow_release(l.window);
    l.window = nullptr;
}
void end(Link* l) {
    if (l->engine) {
        release(*l);
        l->trial.reset();
        if (l->renderer) l->engine->destroy(l->renderer);
        Engine::destroy(&l->engine);
    }
    if (l->data) AAsset_close(l->data);
    delete l;
}
Link& of(jlong link) { return *reinterpret_cast<Link*>(link); }
}  // namespace

#define CALL(type, name) extern "C" JNIEXPORT type JNICALL Java_hu_crusoe_standalone_NativeIsland_##name

// 0 when this phone cannot.
CALL(jlong, start)(JNIEnv* env, jclass, jobject manager, jboolean vulkan) {
    auto* l = new Link;
    AAssetManager* assets = AAssetManager_fromJava(env, manager);
    l->data = AAssetManager_open(assets, "native/island.bin", AASSET_MODE_BUFFER);
    const void* bytes = l->data ? AAsset_getBuffer(l->data) : nullptr;
    if (bytes && l->island.read(static_cast<const uint8_t*>(bytes), size_t(AAsset_getLength64(l->data))))
        l->engine = Engine::Builder().backend(vulkan ? backend::Backend::VULKAN : backend::Backend::OPENGL).build();
    if (!l->engine) { end(l); return 0; }
    // The game numbers its finds and animals itself.
    l->island.models.clear();
    l->island.changes = l->island.actors = 0;
    l->renderer = l->engine->createRenderer();
    l->trial = std::make_unique<proba::Trial>(*l->engine, l->island, [&](const char* name) {
        AAsset* a = AAssetManager_open(assets, (std::string("native/materials/") + name + ".filamat").c_str(), AASSET_MODE_BUFFER);
        auto* from = static_cast<const uint8_t*>(AAsset_getBuffer(a));
        std::vector<uint8_t> all(from, from + AAsset_getLength64(a));
        AAsset_close(a);
        return all;
    });
    l->engine->flushAndWait();
    return reinterpret_cast<jlong>(l);
}
CALL(void, surface)(JNIEnv* env, jclass, jlong link, jobject surface, jint wide, jint high, jfloat density) {
    Link& l = of(link);
    release(l);
    if (!surface) return;
    l.window = ANativeWindow_fromSurface(env, surface);
    l.chain = l.engine->createSwapChain(l.window);
    l.settings.lying = wide > high;
    // viewer.js on Ultra: two pixels to a CSS pixel at most, 2.6 million in all.
    const double css = double(wide) * high / (density * density);
    l.trial->size(uint32_t(wide), uint32_t(high), float(std::min({ double(density), 2., std::sqrt(2.6e6 / css) }) / density));
    l.last = 0;
}
// One answer of the page (art/island/native.js): each has to come, for it only tells what has changed.
// `draw`: this one is to be seen, `due` nanoseconds of the clock from now on the screen. True when it was drawn.
CALL(jboolean, packet)(JNIEnv* env, jclass, jlong link, jbyteArray bytes, jboolean draw, jlong now, jlong due, jfloat beat, jfloat hertz) {
    Link& l = of(link);
    auto* data = static_cast<uint8_t*>(env->GetPrimitiveArrayCritical(bytes, nullptr));
    std::vector<uint8_t> all(data, data + env->GetArrayLength(bytes));
    env->ReleasePrimitiveArrayCritical(bytes, data, JNI_ABORT);
    if (!l.moment.read(all.data(), all.size(), l.island)) return false;
    if (beat != l.beat || hertz != l.hertz) {
        l.beat = beat;
        l.hertz = hertz;
        Renderer::DisplayInfo info;
        info.refreshRate = hertz;
        l.renderer->setDisplayInfo(info);
        Renderer::FrameRateOptions options;
        options.interval = uint8_t(std::max(1.f, std::round(hertz * beat / 1000)));
        options.headRoomRatio = .12f;
        l.renderer->setFrameRateOptions(options);
    }
    l.settings.rain = l.moment.wet > .01f;
    l.settings.rate = int(std::round(1000 / beat));
    l.settings.hertz = hertz;
    l.settings.leastScale = l.settings.mostScale = l.pace.size();
    l.trial->mirrors(l.moment);
    l.trial->show(l.moment, l.settings);
    if (!draw || !l.chain) { l.engine->flush(); return false; }
    l.renderer->setPresentationTime(due);
    if (!l.renderer->beginFrame(l.chain, uint64_t(now))) {
        if (l.measuring) l.skipped++;
        return false;
    }
    l.trial->draw(*l.renderer);
    l.renderer->endFrame();
    history(l);
    if (l.measuring) { l.drawn++; l.sizes += l.pace.size(); }
    // After a pause the time between two pictures says nothing.
    if (l.last && now - l.last < 250000000) l.pace.step((now - l.last) / 1e6, beat);
    l.last = now;
    return true;
}
// Starts a measurement, or ends it and tells.
CALL(jstring, measure)(JNIEnv* env, jclass, jlong link, jboolean begin) {
    Link& l = of(link);
    char line[600] = "";
    if (!begin && l.drawn) {
        std::vector<double> gaps;
        for (size_t i = 1; i < l.shown.size(); i++) gaps.push_back(l.shown[i] - l.shown[i - 1]);
        double all = 0;
        int slow = 0, late = 0;
        for (double g : gaps) { all += g; slow += g > 40; late += g > l.beat * 1.6; }
        snprintf(line, sizeof line, "\nNatív motor (%s): %.1f FPS a kijelzőn, 95%%: %.1f ms, leghosszabb %.0f ms, akadás (40 ms felett) %d, késett %.1f%%\n"
            "Natív grafikus chip %.1f ms, 95%%: %.1f ms, lépték %.2f, méretváltás %d, kihagyott %d, növény %d, háromszög %d ezer",
            l.engine->getBackend() == backend::Backend::VULKAN ? "Vulkan" : "OpenGL", all > 0 ? 1000 * gaps.size() / all : 0, part(gaps, .95), part(gaps, 1), slow,
            gaps.empty() ? 0 : 100. * late / gaps.size(), part(l.chip, .5), part(l.chip, .95), l.sizes / l.drawn, l.pace.changed, l.skipped, l.trial->drawn(), l.trial->triangles() / 1000);
    }
    l.measuring = begin;
    l.shown.clear();
    l.chip.clear();
    l.sizes = 0;
    l.drawn = l.skipped = l.pace.changed = 0;
    return env->NewStringUTF(line);
}
CALL(void, stop)(JNIEnv*, jclass, jlong link) { end(&of(link)); }
