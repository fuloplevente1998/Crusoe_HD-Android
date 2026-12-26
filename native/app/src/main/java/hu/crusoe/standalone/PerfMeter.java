package hu.crusoe.standalone;

import java.util.Arrays;
import java.util.Locale;

/**
 * QA-only frame-time meter (.qatest package, see GameActivity.qaBuild).
 * Pure Java so the engine checks can audit the statistics without Android.
 * It only records; it never changes gameplay, saves or rendering, and the
 * release package never starts it. No FPS figure is claimed anywhere from
 * this class alone: numbers exist only after a real device measurement.
 */
final class PerfMeter {
    private long[] frames = new long[4096];
    private int count;
    private long totalNs;
    private long worstNs;
    boolean running;
    String mode = "";

    void start(String mode) {
        this.mode = mode;
        count = 0;
        totalNs = 0;
        worstNs = 0;
        running = true;
    }

    void stop() { running = false; }

    void record(long frameNs) {
        if (!running || frameNs <= 0) return;
        // Ignore pauses (panel open, app switch): a gap over half a second
        // is not a rendered frame and would poison the average.
        if (frameNs > 500_000_000L) return;
        if (count == frames.length) frames = Arrays.copyOf(frames, frames.length * 2);
        frames[count++] = frameNs;
        totalNs += frameNs;
        if (frameNs > worstNs) worstNs = frameNs;
    }

    int frames() { return count; }
    double seconds() { return totalNs / 1e9; }
    double avgFps() { return count == 0 ? 0 : count / seconds(); }
    double avgFrameMs() { return count == 0 ? 0 : totalNs / 1e6 / count; }
    double worstFrameMs() { return worstNs / 1e6; }

    /** Frame time that 95% of frames beat, in milliseconds. */
    double p95FrameMs() {
        if (count == 0) return 0;
        long[] sorted = Arrays.copyOf(frames, count);
        Arrays.sort(sorted);
        int index = Math.min(count - 1, (int) Math.ceil(count * 0.95) - 1);
        return sorted[Math.max(0, index)] / 1e6;
    }

    /** Percentage of the frames from `low` up to `high` milliseconds. */
    double share(double low, double high) {
        int in = 0;
        for (int i = 0; i < count; i++) if (frames[i] >= low * 1e6 && frames[i] < high * 1e6) in++;
        return count == 0 ? 0 : 100.0 * in / count;
    }

    /** FPS of the slowest 1% of frames: the visible stutter floor. */
    double lowFps() {
        if (count == 0) return 0;
        long[] sorted = Arrays.copyOf(frames, count);
        Arrays.sort(sorted);
        int slow = Math.max(1, count / 100);
        long sum = 0;
        for (int i = 0; i < slow; i++) sum += sorted[count - 1 - i];
        return slow / (sum / 1e9);
    }

    String summary() {
        return String.format(Locale.ROOT,
            "Crusoe FPS-mérés (%s): %.1f mp, %d képkocka, átlag %.1f FPS (%.2f ms), "
                + "p95 %.2f ms, legrosszabb %.2f ms, 1%% low %.1f FPS",
            mode, seconds(), count, avgFps(), avgFrameMs(), p95FrameMs(),
            worstFrameMs(), lowFps());
    }
}
