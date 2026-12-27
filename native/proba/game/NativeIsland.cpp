#include "../app/src/main/cpp/Blend.h"
#include "../app/src/main/cpp/Pace.h"
#include "../app/src/main/cpp/Parts.h"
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
    // Some materials are only loaded when they are needed: a room, a trial. The Java object behind the pointer is held as long.
    AAssetManager* assets = nullptr;
    jobject manager = nullptr;
    AAsset* data = nullptr;
    proba::Island island;
    // The last answer of the page, and whether its second picture is still to come.
    std::vector<uint8_t> answer;
    proba::Moment moment;
    proba::Blend blend;
    bool waits = false;
    std::unique_ptr<proba::Trial> trial;
    proba::Settings settings;
    proba::Pace pace;
    Engine* engine = nullptr;
    Renderer* renderer = nullptr;
    SwapChain* chain = nullptr;
    ANativeWindow* window = nullptr;
    int64_t last = 0;
    // When the first picture went to this surface, and how many the chip is known to be done with.
    int64_t begun = 0;
    uint32_t finished = 0;
    int done = 0;
    uint32_t seen = 0;
    float beat = 0, hertz = 0;
    bool calm = false;
    // The measurement: when the pictures reached the screen, and what the chip needed.
    bool measuring = false;
    std::vector<double> shown, chip;
    double sizes = 0;
    int drawn = 0, skipped = 0;
    // The surface, and the largest picture on it that the graphics tier asks for.
    double wide = 1, high = 1, density = 1, ratio = 2, pixels = 2.6e6;
    // The trial in the test menu, and what the last picture went without. The engine numbers its pictures like this.
    proba::Parts parts;
    int without = 0;
    uint32_t count = 0;
    void size() {
        const double css = wide * high / (density * density);
        trial->size(uint32_t(wide), uint32_t(high), float(std::min({ density, ratio, std::sqrt(pixels / css) }) / density));
    }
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
        if (f.frameId > l.finished && f.gpuFrameDuration >= 0) {
            l.finished = f.frameId;
            l.count = std::max(l.count, f.frameId);
            l.done++;
            l.parts.took(f.frameId, f.gpuFrameDuration / 1e6);
        }
        if (f.frameId <= l.seen || f.gpuFrameDuration < 0 || f.displayPresent == Renderer::FrameInfo::PENDING) continue;
        l.seen = f.frameId;
        if (!l.calm) l.pace.chip(f.gpuFrameDuration / 1e6, l.beat);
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
void end(JNIEnv* env, Link* l) {
    if (l->engine) {
        release(*l);
        l->trial.reset();
        if (l->renderer) l->engine->destroy(l->renderer);
        Engine::destroy(&l->engine);
    }
    if (l->data) AAsset_close(l->data);
    env->DeleteGlobalRef(l->manager);
    delete l;
}
Link& of(jlong link) { return *reinterpret_cast<Link*>(link); }
}  // namespace

#define CALL(type, name) extern "C" JNIEXPORT type JNICALL Java_hu_crusoe_standalone_NativeIsland_##name

// 0 when this phone cannot.
CALL(jlong, start)(JNIEnv* env, jclass, jobject manager, jboolean vulkan) {
    auto* l = new Link;
    l->manager = env->NewGlobalRef(manager);
    l->assets = AAssetManager_fromJava(env, l->manager);
    l->data = AAssetManager_open(l->assets, "native/island.bin", AASSET_MODE_BUFFER);
    const void* bytes = l->data ? AAsset_getBuffer(l->data) : nullptr;
    if (bytes && l->island.read(static_cast<const uint8_t*>(bytes), size_t(AAsset_getLength64(l->data))))
        l->engine = Engine::Builder().backend(vulkan ? backend::Backend::VULKAN : backend::Backend::OPENGL).build();
    if (!l->engine) { end(env, l); return 0; }
    // The game numbers its finds and animals itself.
    l->island.models.clear();
    l->island.changes = l->island.actors = 0;
    l->renderer = l->engine->createRenderer();
    l->trial = std::make_unique<proba::Trial>(*l->engine, l->island, [l](const char* name) {
        AAsset* a = AAssetManager_open(l->assets, (std::string("native/materials/") + name + ".filamat").c_str(), AASSET_MODE_BUFFER);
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
    l.wide = wide; l.high = high; l.density = density;
    l.size();
    l.last = l.begun = 0;
    l.done = 0;
}
// Shows a moment and draws it, if it is to be seen.
static jint picture(Link& l, const proba::Moment& moment, bool draw, jlong now, jlong due, float beat, float hertz, bool calm) {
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
    l.settings.rain = moment.wet > .01f;
    l.settings.rate = int(std::round(1000 / beat));
    l.settings.hertz = hertz;
    // The shadows of the plants are some fifty milliseconds old at the most.
    l.settings.every = l.settings.rate > 50 ? 3 : 2;
    // With fewer pictures for a while the chip has time: the size stays as it was, or it would jump when he sets off again.
    l.calm = calm;
    // Never more than the screen has. The trial holds it still.
    l.settings.leastScale = l.settings.mostScale = std::min(l.parts.small() ? .6f / l.trial->largest() : l.parts.running() ? 1 : l.pace.size(), 1 / l.trial->largest());
    if (l.without != l.parts.part()) l.trial->without(l.without = l.parts.part());
    l.trial->mirrors(moment);
    l.trial->show(moment, l.settings);
    if (!draw || !l.chain) { l.engine->flush(); return 0; }
    l.renderer->setPresentationTime(due);
    if (!l.renderer->beginFrame(l.chain, uint64_t(now))) {
        if (l.measuring) l.skipped++;
        return 0;
    }
    l.trial->draw(*l.renderer);
    l.renderer->endFrame();
    l.parts.drawn(++l.count, now);
    history(l);
    if (l.measuring) { l.drawn++; l.sizes += l.settings.mostScale * l.trial->largest(); }
    // After a pause the time between two pictures says nothing.
    if (!l.parts.running() && !calm && l.last && now - l.last < 250000000) l.pace.step((now - l.last) / 1e6, beat);
    l.last = now;
    // A chip that does not tell when it is done gets four seconds.
    if (!l.begun) l.begun = now;
    return (l.done >= 2 || now - l.begun > 4000000000 ? 2 : 1) | int(std::min(l.pace.load, 1000.) * 10) << 8;
}
// One answer of the page (art/island/native.js): each has to come, for it only tells what has changed.
// `draw`: this one is to be seen, `due` nanoseconds of the clock from now on the screen. 0 when it was not drawn, 2 when
// earlier ones have surely come out of the chip as well: the first ones of a surface may take it seconds.
// Above the lowest eight bits: what the chip needs at the least (Pace::load), in tenths of a millisecond, for Stamina.java.
// `half`: the page answers for every other picture. The one between is drawn now, and this one when `second` asks for it.
CALL(jint, packet)(JNIEnv* env, jclass, jlong link, jbyteArray bytes, jboolean draw, jlong now, jlong due, jfloat beat, jfloat hertz, jboolean calm, jboolean half) {
    Link& l = of(link);
    // What was never asked for still has to be where it belongs.
    if (l.waits) { l.waits = false; l.trial->show(proba::Blend::rest(l.moment), l.settings); }
    auto* data = static_cast<uint8_t*>(env->GetPrimitiveArrayCritical(bytes, nullptr));
    l.answer.assign(data, data + env->GetArrayLength(bytes));
    env->ReleasePrimitiveArrayCritical(bytes, data, JNI_ABORT);
    if (!l.moment.read(l.answer.data(), l.answer.size(), l.island)) return 0;
    if (l.moment.settled && (l.ratio != l.moment.land.ratio || l.pixels != l.moment.land.pixels)) {
        l.ratio = l.moment.land.ratio; l.pixels = l.moment.land.pixels;
        if (l.chain) l.size();
    }
    if (half) {
        l.waits = true;
        return picture(l, l.blend.half(l.moment), draw, now, due, beat, hertz, calm);
    }
    l.blend.keep(l.moment);
    return picture(l, l.moment, draw, now, due, beat, hertz, calm);
}
// The second picture of a `half` answer.
CALL(jint, second)(JNIEnv*, jclass, jlong link, jlong now, jlong due, jfloat beat, jfloat hertz, jboolean calm) {
    Link& l = of(link);
    if (!l.waits) return 0;
    l.waits = false;
    return picture(l, proba::Blend::rest(l.moment), true, now, due, beat, hertz, calm);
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
            "Natív grafikus chip %.1f ms, 95%%: %.1f ms, felbontás soronként a kijelző %.0f%%-a, méretváltás %d, kihagyott %d, növény %d, háromszög %d ezer",
            l.engine->getBackend() == backend::Backend::VULKAN ? "Vulkan" : "OpenGL", all > 0 ? 1000 * gaps.size() / all : 0, part(gaps, .95), part(gaps, 1), slow,
            gaps.empty() ? 0 : 100. * late / gaps.size(), part(l.chip, .5), part(l.chip, .95), 100 * l.sizes / l.drawn, l.pace.changed, l.skipped, l.trial->drawn(), l.trial->triangles() / 1000);
    }
    l.measuring = begin;
    l.shown.clear();
    l.chip.clear();
    l.sizes = 0;
    l.drawn = l.skipped = l.pace.changed = 0;
    return env->NewStringUTF(line);
}
// The trial. 0: how it went, or … and how much of it is over while it runs. 1 begins it, 2 gives it up.
CALL(jstring, parts)(JNIEnv* env, jclass, jlong link, jint what) {
    Link& l = of(link);
    if (what) what == 1 ? l.parts.begin() : l.parts.stop();
    std::string told = what ? "" : l.parts.running() ? "…" + std::to_string(int(100 * l.parts.share())) : l.parts.report(l.wide * l.trial->largest(), l.high * l.trial->largest());
    return env->NewStringUTF(told.c_str());
}
CALL(void, stop)(JNIEnv* env, jclass, jlong link) { end(env, &of(link)); }
