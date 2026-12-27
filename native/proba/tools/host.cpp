// Draws pictures of the trial on a computer: host <island.bin> <materials> <out dir> <wide> <high> <at:rain ...>
#include "../app/src/main/cpp/Blend.h"
#include "../app/src/main/cpp/Trial.h"
#include <backend/PixelBufferDescriptor.h>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filament/Renderer.h>
#include <filament/SwapChain.h>
#include <filament/View.h>
#include <fstream>
#include <iterator>
using namespace filament;
static std::vector<uint8_t> file(const std::string& name) {
    std::ifstream in(name, std::ios::binary);
    return { std::istreambuf_iterator<char>(in), {} };
}
int main(int n, char** a) {
    auto data = file(a[1]);
    proba::Island island;
    if (!island.read(data.data(), data.size())) { puts("bad island"); return 1; }
    for (auto& k : island.land.kinds) printf("%s m%d s%d r%d c%d x%d %d/%d/%d lim %g %g\n", k.name.c_str(), k.material, k.species, k.range, k.casts, k.count,
        k.levels[0].corners / 3, k.levels.size() > 1 ? k.levels[1].corners / 3 : 0, k.levels.size() > 2 ? k.levels[2].corners / 3 : 0, k.limits[0], k.limits[1]);
    uint32_t wide = atoi(a[4]), high = atoi(a[5]);
    Engine* e = Engine::create(backend::Backend::VULKAN);
    SwapChain* chain = e->createSwapChain(wide, high, SwapChain::CONFIG_READABLE);
    Renderer* r = e->createRenderer();
    {
        proba::Trial::SAMPLES = getenv("FEW") ? 1 : 4;  // SwiftShader knows only one or four, and so does the game on it
        // The running game numbers its models itself.
        if (getenv("LIVE")) { island.models.clear(); island.changes = island.actors = 0; }
        proba::Trial trial(*e, island, [&](const char* name) { return file(std::string(a[2]) + "/" + name + ".filamat"); });
        if (!getenv("LIVE")) trial.settle(island.land);
        trial.size(wide, high, getenv("BASE") ? float(atof(getenv("BASE"))) : 1);
        // LIVE=<live.bin>: every packet is taken in, and those after the ten seconds of settling are drawn at the asked times.
        std::vector<uint8_t> live = getenv("LIVE") ? file(getenv("LIVE")) : std::vector<uint8_t>();
        size_t next = 0;
        int packet = -601;
        const int left = getenv("WITHOUT") ? atoi(getenv("WITHOUT")) : 0;  // pictures of a Trial::Part
        proba::Moment moment, second;
        // HALF: the last two answers as one, as if the page had left one out (Blend.h). 1 the picture between them, 2 the one it
        // had left out, 3 the last one after the one between, 4 the last one as it was.
        const int half = getenv("HALF") ? atoi(getenv("HALF")) : 0;
        proba::Blend blend;
        for (int i = 6; i < n; i++) {
            proba::Settings s;
            float at = 0; int rain = 0;
            sscanf(a[i], "%f:%d", &at, &rain);
            s.rain = rain; s.lying = wide > high; s.steady = !getenv("SHARE");  // SHARE=.66: drawn small and enlarged, like on the phone
            if (!s.steady) s.leastScale = s.mostScale = float(atof(getenv("SHARE")));
            // EVERY=3: the large shadow map is up to so many pictures old. All of the last ones are drawn then.
            if (getenv("EVERY")) s.every = atoi(getenv("EVERY"));
            bool good = true;
            for (; !live.empty() && next < live.size() && packet <= std::lround(at * 60) - (half ? 2 : 0); packet++) {
                int size;
                memcpy(&size, &live[next], 4);
                good &= moment.read(&live[next + 4], size_t(size), island);
                next += 4 + size_t(size);
                trial.mirrors(moment);
                trial.show(moment, s);
                if (half) blend.keep(moment);
                if ((packet % (getenv("TIME") ? 240 : 60) == 0 || s.every > 1 && std::lround(at * 60) - packet < 7) && r->beginFrame(chain)) { trial.draw(*r); r->endFrame(); }
                if (packet % 12 == 0) e->flushAndWait();
            }
            if (half) {
                int size;
                for (auto* to : { &moment, &second }) {
                    memcpy(&size, &live[next], 4);
                    good &= to->read(&live[next + 4], size_t(size), island);
                    next += 4 + size_t(size);
                    packet++;
                }
                if (half == 2 || half == 4) {
                    trial.show(moment, s);
                    if (half == 4) { trial.show(second, s); moment = second; }
                } else {
                    auto join = [](auto& a, const auto& b) { a.insert(a.begin(), b.begin(), b.end()); };
                    join(second.models, moment.models); join(second.changes, moment.changes); join(second.prints, moment.prints);
                    const proba::Moment& between = blend.half(second);
                    trial.show(between, s);
                    moment = half == 1 ? between : proba::Blend::rest(second);
                }
            }
            if (!live.empty()) printf("packet %d, %s, clock %.2f, %zu changes, %d rings, %d bones\n", packet - 1, good ? "good" : "BAD", moment.clock, moment.changes.size(), moment.rings.count, moment.bones);
            std::vector<uint8_t> px(size_t(wide) * high * 4);
            trial.without(left);
            // Twice, so that the wet ground has a picture to mirror. ONCE: one after the other, as on the phone.
            for (int k = getenv("ONCE") ? 1 : 0; k < 2; k++) {
                auto t0 = std::chrono::steady_clock::now();
                const bool late = getenv("LATE");  // the mistake of proba3, to see it
                if (!live.empty()) { moment.models.clear(); moment.dressed = moment.afresh = false; trial.show(moment, s); }
                else if (!late) { trial.mirrors(rain); trial.set(at, 20 + at, s); }
                double ms = std::chrono::duration<double, std::milli>(std::chrono::steady_clock::now() - t0).count();
                if (!r->beginFrame(chain)) { puts("skipped"); e->flushAndWait(); k--; continue; }
                if (late && live.empty()) { trial.mirrors(rain); trial.set(at, 20 + at, s); }
                trial.draw(*r);
                if (k == 1) {
                    r->readPixels(0, 0, wide, high, backend::PixelBufferDescriptor(px.data(), px.size(), backend::PixelDataFormat::RGBA, backend::PixelDataType::UBYTE));
                    printf("%s: %d plants, %dk triangles, chosen in %.2f ms\n", a[i], trial.drawn(), trial.triangles() / 1000, ms);
                }
                r->endFrame();
                e->flushAndWait();
            }
            // TIME=0123 (:; after 9): how long a picture takes without one part after the other (Trial::Part). The software chip works
            // for every point it paints, so this tells what is painted for nothing, though not what a phone needs.
            if (getenv("TIME")) {
                moment.models.clear(); moment.dressed = moment.afresh = false;
                for (const char* c = getenv("TIME"); *c; c++) {
                    const int part = *c - '0';
                    double sum = 0;
                    trial.without(part);
                    for (int k = 0; k < 3; k++) {
                        trial.show(moment, s);
                        auto from = std::chrono::steady_clock::now();
                        if (r->beginFrame(chain)) { trial.draw(*r); r->endFrame(); }
                        e->flushAndWait();
                        if (k) sum += std::chrono::duration<double, std::milli>(std::chrono::steady_clock::now() - from).count() / 2;
                    }
                    static const char* names[] = { "all", "shadows", "corners", "shafts", "samples", "upscale", "glow", "growth", "water", "ground", "depth", "last", "twice", "flat" };
                    printf("%s %.0f ", names[part], sum);
                }
                puts("");
                trial.without(0);
            }
            std::string name = std::string(a[3]) + "/p" + std::to_string(i - 6) + ".ppm";
            FILE* f = fopen(name.c_str(), "wb");
            fprintf(f, "P6 %u %u 255\n", wide, high);
            for (uint32_t y = 0; y < high; y++) for (uint32_t x = 0; x < wide; x++) fwrite(&px[4 * (size_t(y) * wide + x)], 1, 3, f);
            fclose(f);
        }
    }
    e->destroy(r); e->destroy(chain); Engine::destroy(&e);
}
