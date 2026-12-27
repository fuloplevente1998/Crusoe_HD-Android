// Draws pictures of the trial on a computer: host <island.bin> <materials> <out dir> <wide> <high> <at:rain ...>
#include "../app/src/main/cpp/Trial.h"
#include <backend/PixelBufferDescriptor.h>
#include <chrono>
#include <cstdio>
#include <cstdlib>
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
    for (auto& k : island.kinds) printf("%s m%d s%d r%d c%d x%d %d/%d/%d lim %g %g\n", k.name.c_str(), k.material, k.species, k.range, k.casts, k.count,
        k.levels[0].corners / 3, k.levels.size() > 1 ? k.levels[1].corners / 3 : 0, k.levels.size() > 2 ? k.levels[2].corners / 3 : 0, k.limits[0], k.limits[1]);
    uint32_t wide = atoi(a[4]), high = atoi(a[5]);
    Engine* e = Engine::create(backend::Backend::VULKAN);
    SwapChain* chain = e->createSwapChain(wide, high, SwapChain::CONFIG_READABLE);
    Renderer* r = e->createRenderer();
    {
        proba::Trial::SAMPLES = 4;  // SwiftShader knows only one or four, and so does the game on it
        proba::Trial trial(*e, island, [&](const char* name) { return file(std::string(a[2]) + "/" + name + ".filamat"); });
        trial.size(wide, high, getenv("BASE") ? float(atof(getenv("BASE"))) : 1);
        for (int i = 6; i < n; i++) {
            proba::Settings s;
            float at = 0; int rain = 0;
            sscanf(a[i], "%f:%d", &at, &rain);
            s.rain = rain; s.lying = wide > high; s.steady = !getenv("SHARE");  // SHARE=.66: drawn small and enlarged, like on the phone
            if (!s.steady) s.leastScale = s.mostScale = float(atof(getenv("SHARE")));
            std::vector<uint8_t> px(size_t(wide) * high * 4);
            // Twice, so that the wet ground has a picture to mirror. ONCE: one after the other, as on the phone.
            for (int k = getenv("ONCE") ? 1 : 0; k < 2; k++) {
                auto t0 = std::chrono::steady_clock::now();
                const bool late = getenv("LATE");  // the mistake of proba3, to see it
                if (!late) { trial.mirrors(rain); trial.set(at, 20 + at, s); }
                double ms = std::chrono::duration<double, std::milli>(std::chrono::steady_clock::now() - t0).count();
                if (!r->beginFrame(chain)) { puts("skipped"); e->flushAndWait(); k--; continue; }
                if (late) { trial.mirrors(rain); trial.set(at, 20 + at, s); }
                trial.draw(*r);
                if (k == 1) {
                    r->readPixels(0, 0, wide, high, backend::PixelBufferDescriptor(px.data(), px.size(), backend::PixelDataFormat::RGBA, backend::PixelDataType::UBYTE));
                    printf("%s: %d plants, %dk triangles, chosen in %.2f ms\n", a[i], trial.drawn(), trial.corners() / 1000, ms);
                }
                r->endFrame();
                e->flushAndWait();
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
