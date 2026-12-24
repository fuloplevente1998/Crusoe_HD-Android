package hu.crusoe.standalone;

import java.util.Arrays;
import java.util.Locale;

/**
 * QA-only frame measurement (see native/docs/PERF_MEASURE_QA.md).
 *
 * Pure Java, no Android imports, so the statistics are unit-testable on the
 * host. The probe is inert until {@link #start} is called, and the only
 * caller is the QA settings entry that exists solely in the .qatest
 * package. Samples go into preallocated bounded arrays; nothing is logged
 * or written to disk while recording.
 *
 * Three different quantities are kept apart on purpose: the native frame
 * gap (GameView.onDraw to onDraw), the native draw cost inside onDraw,
 * and the JS scene update (measured in the WebView, fetched at the end).
 * Java and JS timestamps are never subtracted; samples pair up by the QA
 * sequence number sent with each island state.
 */
final class PerfProbe {
    static final int FLAG_PAUSED = 1;      // menu / pause / background segment
    static final int FLAG_ISLAND = 2;      // 2.5D view was open
    static final int FLAG_SAVE = 4;        // automatic save ran in this frame
    static final int FLAG_VIEW_SWITCH = 8; // 2D <-> 2.5D changed since last frame
    static final int FLAG_RESET = 16;      // island terrain reset sent
    static final int FLAG_OBJECTS = 32;    // full object layer sent

    static final int CAPACITY = 20_000;

    private final long[] gapUs = new long[CAPACITY];
    private final long[] updateUs = new long[CAPACITY];
    private final long[] saveUs = new long[CAPACITY];
    private final long[] drawUs = new long[CAPACITY];
    private final int[] flags = new int[CAPACITY];
    private int count;
    private int overflow;
    private boolean recording;
    private long startedNanos;
    private long deadlineNanos;
    private int seq;

    // Island (2.5D) counters, fed by IslandRenderer while recording.
    long nativeDrawCalls, notReadySkips, sendingSkips, sentUpdates;
    long callbackOk, callbackFail, pendingAtStop;
    long islandUpdateTotalUs, islandUpdateMaxUs, islandUpdateCount;
    long evalRoundTripTotalUs, evalRoundTripMaxUs, evalRoundTripCount;
    long resets, objectScans, objectChanges, objectSends, objectChars, terrainChars, glideFrames;
    long saves, saveTotalUs, saveMaxUs;
    String jsResult = "";

    private long windowUs, windowFrames, windowCallbacks;
    private String rate = "";
    String rate() { return rate; }
    boolean recording() { return recording; }
    int nextSeq() { return ++seq; }
    int samples() { return count; }
    int overflow() { return overflow; }

    void start(long nowNanos, int durationSeconds) {
        count = 0; overflow = 0; seq = 0;
        nativeDrawCalls = notReadySkips = sendingSkips = sentUpdates = 0;
        callbackOk = callbackFail = pendingAtStop = 0;
        islandUpdateTotalUs = islandUpdateMaxUs = islandUpdateCount = 0;
        evalRoundTripTotalUs = evalRoundTripMaxUs = evalRoundTripCount = 0;
        resets = objectScans = objectChanges = objectSends = objectChars = terrainChars = glideFrames = 0;
        saves = saveTotalUs = saveMaxUs = 0;
        windowUs = windowFrames = windowCallbacks = 0;
        rate = "";
        jsResult = "";
        startedNanos = nowNanos;
        deadlineNanos = nowNanos + durationSeconds * 1_000_000_000L;
        recording = true;
    }

    boolean expired(long nowNanos) { return recording && nowNanos >= deadlineNanos; }
    int remainingSeconds(long nowNanos) {
        return recording ? (int) Math.max(0, (deadlineNanos - nowNanos + 999_999_999L) / 1_000_000_000L) : 0;
    }
    void stop(boolean pendingIslandCall) {
        recording = false;
        pendingAtStop = pendingIslandCall ? 1 : 0;
    }

    void frame(long gap, long update, long save, long draw, int frameFlags) {
        if (!recording) return;
        if (count >= CAPACITY) { overflow++; return; }
        gapUs[count] = gap; updateUs[count] = update; saveUs[count] = save;
        drawUs[count] = draw; flags[count] = frameFlags;
        count++;
        // Refresh the label twice per second, never sort on the draw path.
        if (gap > 0 && (frameFlags & FLAG_PAUSED) == 0) {
            windowUs += gap;
            windowFrames++;
            if (windowUs >= 500_000) {
                rate = Math.round(windowFrames * 1e6 / windowUs) + " FPS";
                if ((frameFlags & FLAG_ISLAND) != 0)
                    rate += " · WebGL " + Math.round((callbackOk-windowCallbacks)*1e6/windowUs) + "/s";
                windowCallbacks = callbackOk;
                windowUs = windowFrames = 0;
            }
        }
        if ((frameFlags & FLAG_SAVE) != 0) {
            saves++; saveTotalUs += save; saveMaxUs = Math.max(saveMaxUs, save);
        }
    }

    void islandUpdate(long us) {
        if (!recording) return;
        islandUpdateCount++; islandUpdateTotalUs += us;
        islandUpdateMaxUs = Math.max(islandUpdateMaxUs, us);
    }
    void evalRoundTrip(long us, boolean ok) {
        if (!recording) return;
        if (ok) callbackOk++; else callbackFail++;
        evalRoundTripCount++; evalRoundTripTotalUs += us;
        evalRoundTripMaxUs = Math.max(evalRoundTripMaxUs, us);
    }

    /** Gap statistics over active (non-paused) frames with a real predecessor. */
    static final class Stats {
        int n; long totalUs; long medianUs; long p95Us; long p99Us; long worstUs;
        double lowFps;
        int over33, over100, over150, longStalls;
        double perSecond() { return totalUs == 0 ? 0 : n * 1e6 / totalUs; }
    }

    static Stats analyze(long[] gapsUs, int n) {
        Stats s = new Stats();
        if (n <= 0) return s;
        long[] sorted = Arrays.copyOf(gapsUs, n);
        Arrays.sort(sorted);
        s.n = n;
        for (long g : sorted) {
            s.totalUs += g;
            if (g > 33_333) s.over33++;
            if (g > 100_000) s.over100++;
            if (g > 150_000) s.over150++;
            if (g >= 100_000) s.longStalls++;
        }
        int slow = Math.max(1, n / 100);
        long slowUs = 0;
        for (int i = n - slow; i < n; i++) slowUs += sorted[i];
        if (slowUs > 0) s.lowFps = slow * 1e6 / slowUs;
        s.medianUs = sorted[n / 2];
        s.p95Us = sorted[Math.min(n - 1, (int) Math.ceil(.95 * n) - 1)];
        s.p99Us = sorted[Math.min(n - 1, (int) Math.ceil(.99 * n) - 1)];
        s.worstUs = sorted[n - 1];
        return s;
    }

    private Stats activeStats() {
        long[] gaps = new long[count];
        int n = 0;
        for (int i = 0; i < count; i++)
            if ((flags[i] & FLAG_PAUSED) == 0 && gapUs[i] > 0) gaps[n++] = gapUs[i];
        return analyze(gaps, n);
    }

    private static String ms(long us) { return String.format(Locale.ROOT, "%.2f", us / 1000.0); }

    String summary(String deviceLine) {
        Stats s = activeStats();
        StringBuilder out = new StringBuilder();
        out.append("Crusoe QA mérés összesítő\n").append(deviceLine).append('\n');
        out.append("Minták: ").append(count).append(" képkocka, túlcsordulás: ").append(overflow)
           .append(", aktív közök: ").append(s.n).append('\n');
        out.append("Képkockaköz ms: medián ").append(ms(s.medianUs))
           .append(", p95 ").append(ms(s.p95Us)).append(", p99 ").append(ms(s.p99Us))
           .append(", legrosszabb ").append(ms(s.worstUs)).append('\n');
        out.append("Natív FPS: ").append(String.format(Locale.ROOT, "%.1f", s.perSecond()))
           .append(", 1% low: ").append(String.format(Locale.ROOT, "%.1f",s.lowFps))
           .append("; 33,3 ms felett: ").append(s.over33)
           .append(", 100 ms felett: ").append(s.over100)
           .append(", 150 ms felett: ").append(s.over150).append('\n');
        out.append("Automatikus mentések: ").append(saves)
           .append(", átlag ").append(saves == 0 ? "-" : ms(saveTotalUs / saves))
           .append(" ms, max ").append(ms(saveMaxUs)).append(" ms\n");
        out.append("2,5D: natív hívás ").append(nativeDrawCalls)
           .append(", elküldve ").append(sentUpdates)
           .append(", sending miatt kihagyva ").append(sendingSkips)
           .append(", nem kész ").append(notReadySkips)
           .append(", visszahívás ok/hiba ").append(callbackOk).append('/').append(callbackFail)
           .append(", függő lezáráskor ").append(pendingAtStop).append('\n');
        out.append("IslandFrame.update: átlag ")
           .append(islandUpdateCount == 0 ? "-" : ms(islandUpdateTotalUs / islandUpdateCount))
           .append(" ms, max ").append(ms(islandUpdateMaxUs))
           .append(" ms; evaluateJavascript oda-vissza: átlag ")
           .append(evalRoundTripCount == 0 ? "-" : ms(evalRoundTripTotalUs / evalRoundTripCount))
           .append(" ms, max ").append(ms(evalRoundTripMaxUs)).append(" ms\n");
        out.append("Világátadás: reset ").append(resets).append(" (terep ").append(terrainChars)
           .append(" karakter), tárgyellenőrzés ").append(objectScans)
           .append(", változás ").append(objectChanges)
           .append(", tárgyréteg-küldés ").append(objectSends)
           .append(" (").append(objectChars).append(" karakter), glide ").append(glideFrames).append('\n');
        out.append("Öt legnagyobb tüske (köz/update/mentés/keret-CPU ms, jelzők):\n");
        Integer[] order = new Integer[count];
        for (int i = 0; i < count; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Long.compare(gapUs[b], gapUs[a]));
        for (int k = 0; k < Math.min(5, count); k++) {
            int i = order[k];
            out.append("  #").append(i).append(' ').append(ms(gapUs[i])).append('/')
               .append(ms(updateUs[i])).append('/').append(ms(saveUs[i])).append('/')
               .append(ms(drawUs[i])).append(' ').append(flagNames(flags[i])).append('\n');
        }
        if (!jsResult.isEmpty()) out.append("JS oldal: ").append(jsResult).append('\n');
        else out.append("JS oldal: nincs adat (2,5D nem futott vagy nem válaszolt)\n");
        out.append("Megjegyzés: a natív köz, a natív rajz és a JS-frissítés külön mutató; "
                 + "a GPU befejezése és a kijelzett képkocka ebből nem igazolt (ismeretlen).\n");
        return out.toString();
    }

    static String flagNames(int f) {
        StringBuilder s = new StringBuilder();
        if ((f & FLAG_PAUSED) != 0) s.append("szünet ");
        if ((f & FLAG_ISLAND) != 0) s.append("2,5D ");
        if ((f & FLAG_SAVE) != 0) s.append("MENTÉS ");
        if ((f & FLAG_VIEW_SWITCH) != 0) s.append("nézetváltás ");
        if ((f & FLAG_RESET) != 0) s.append("reset ");
        if ((f & FLAG_OBJECTS) != 0) s.append("tárgyréteg ");
        return s.toString().trim();
    }

    String csv() {
        StringBuilder out = new StringBuilder(count * 48);
        out.append("index,gap_us,update_us,save_us,draw_us,flags\n");
        for (int i = 0; i < count; i++)
            out.append(i).append(',').append(gapUs[i]).append(',').append(updateUs[i]).append(',')
               .append(saveUs[i]).append(',').append(drawUs[i]).append(',').append(flags[i]).append('\n');
        return out.toString();
    }
}
