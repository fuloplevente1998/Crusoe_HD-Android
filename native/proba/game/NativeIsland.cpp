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
    // When the first picture went to this surface, and how many the chip is known to be done with.
    int64_t begun = 0;
    uint32_t finished = 0;
    int done = 0;
    uint32_t seen = 0;
    float beat = 0, hertz = 0;
    // The measurement: when the pictures reached the screen, and what the chip needed.
    bool measuring = false;
    std::vector<double> shown, chip;
    double sizes = 0;
    int drawn = 0, skipped = 0;
    // The surface, and the largest picture on it that the graphics tier asks for.
    double wide = 1, high = 1, density = 1, ratio = 2, pixels = 2.6e6;
    // The trial in the test menu: one thing left out after the other. -1: none runs.
    int part = -1;
    int64_t partFrom = 0;
    std::vector<double> partChip;
    std::string parts;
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
        if (f.frameId > l.finished && f.gpuFrameDuration >= 0) { l.finished = f.frameId; l.done++; }
        if (f.frameId <= l.seen || f.gpuFrameDuration < 0 || f.displayPresent == Renderer::FrameInfo::PENDING) continue;
        l.seen = f.frameId;
        l.pace.chip(f.gpuFrameDuration / 1e6, l.beat);
        if (l.part >= 0 && l.last - l.partFrom > 600000000) l.partChip.push_back(f.gpuFrameDuration / 1e6);
        if (!l.measuring) continue;
        l.chip.push_back(f.gpuFrameDuration / 1e6);
        if (f.displayPresent > 0) l.shown.push_back(f.displayPresent / 1e6);
    }
}
// Each part of the trial takes two seconds, the first of them to settle; the first part begins after a pause.
void next(Link& l, int64_t now) {
    static const char* names[] = { "teljes kép", "árnyékok frissítése nélkül", "sarkok árnyéka nélkül", "napsugarak nélkül", "élsimítás nélkül", "élesítés nélkül", "ragyogás nélkül", "növények és sziklák nélkül", "víz nélkül", "talaj nélkül", "növények és talaj nélkül", "kisebb színmélységgel", "teljes kép újra" };
    if (now - l.partFrom < 2200000000 || l.partChip.size() < 30 && now - l.partFrom < 9000000000) return;
    char line[120];
    snprintf(line, sizeof line, "\n  %s: %.1f ms", names[l.part], part(l.partChip, .5));
    l.parts += line;
    l.partChip.clear();
    l.partFrom = now;
    l.part++;
    l.trial->without(l.part < proba::Trial::PARTS ? l.part : 0);
    if (l.part > proba::Trial::PARTS) {
        l.part = -1;
        snprintf(line, sizeof line, "Az új motor próbája, a grafikus chip ideje %.0f×%.0f képponton:", l.wide * l.trial->largest(), l.high * l.trial->largest());
        l.parts = line + l.parts;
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
    l.wide = wide; l.high = high; l.density = density;
    l.size();
    l.last = l.begun = 0;
    l.done = 0;
}
// One answer of the page (art/island/native.js): each has to come, for it only tells what has changed.
// `draw`: this one is to be seen, `due` nanoseconds of the clock from now on the screen. 0 when it was not drawn, 2 when
// earlier ones have surely come out of the chip as well: the first ones of a surface may take it seconds.
CALL(jint, packet)(JNIEnv* env, jclass, jlong link, jbyteArray bytes, jboolean draw, jlong now, jlong due, jfloat beat, jfloat hertz) {
    Link& l = of(link);
    auto* data = static_cast<uint8_t*>(env->GetPrimitiveArrayCritical(bytes, nullptr));
    std::vector<uint8_t> all(data, data + env->GetArrayLength(bytes));
    env->ReleasePrimitiveArrayCritical(bytes, data, JNI_ABORT);
    if (!l.moment.read(all.data(), all.size(), l.island)) return 0;
    if (l.moment.settled && (l.ratio != l.moment.land.ratio || l.pixels != l.moment.land.pixels)) {
        l.ratio = l.moment.land.ratio; l.pixels = l.moment.land.pixels;
        if (l.chain) l.size();
    }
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
    // Never more than the screen has. The trial holds it still.
    l.settings.leastScale = l.settings.mostScale = std::min(l.part >= 0 ? 1 : l.pace.size(), 1 / l.trial->largest());
    l.trial->mirrors(l.moment);
    l.trial->show(l.moment, l.settings);
    if (!draw || !l.chain) { l.engine->flush(); return 0; }
    l.renderer->setPresentationTime(due);
    if (!l.renderer->beginFrame(l.chain, uint64_t(now))) {
        if (l.measuring) l.skipped++;
        return 0;
    }
    l.trial->draw(*l.renderer);
    l.renderer->endFrame();
    if (!l.partFrom) l.partFrom = now;
    history(l);
    if (l.measuring) { l.drawn++; l.sizes += l.settings.mostScale * l.trial->largest(); }
    // After a pause the time between two pictures says nothing.
    if (l.part < 0 && l.last && now - l.last < 250000000) l.pace.step((now - l.last) / 1e6, beat);
    l.last = now;
    if (l.part >= 0) next(l, now);
    // A chip that does not tell when it is done gets four seconds.
    if (!l.begun) l.begun = now;
    return l.done >= 2 || now - l.begun > 4000000000 ? 2 : 1;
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
// The trial: begins it, or tells how it went, empty while it runs.
CALL(jstring, parts)(JNIEnv* env, jclass, jlong link, jboolean begin) {
    Link& l = of(link);
    if (begin) {
        l.parts.clear();
        l.partChip.clear();
        l.part = 0;
        l.partFrom = 0;
        l.trial->without(0);
    }
    return env->NewStringUTF(l.part < 0 ? l.parts.c_str() : "");
}
CALL(void, stop)(JNIEnv*, jclass, jlong link) { end(&of(link)); }
