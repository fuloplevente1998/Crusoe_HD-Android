package hu.crusoe.standalone;

/** Synthetic checks for the QA PerfProbe statistics (no Android needed). */
public final class PerfProbeChecks {
    private static int checks;
    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        // 60 Hz steady series.
        long[] hz60 = new long[180];
        java.util.Arrays.fill(hz60, 16_667);
        PerfProbe.Stats s60 = PerfProbe.analyze(hz60, hz60.length);
        check(s60.over33 == 0 && s60.longStalls == 0, "60 Hz has no stalls");
        check(Math.abs(s60.perSecond() - 60) < 0.1, "60 Hz rate");

        // 30 Hz steady series: every gap over the 33.3 ms line, none long.
        long[] hz30 = new long[180];
        java.util.Arrays.fill(hz30, 33_333);
        PerfProbe.Stats s30 = PerfProbe.analyze(hz30, hz30.length);
        check(Math.abs(s30.perSecond() - 30) < 0.1, "30 Hz rate");
        check(s30.over100 == 0, "30 Hz has no 100 ms gaps");

        // Brief's spike series: 180 gaps, every 30th is 200 ms, rest 1000/60 ms.
        // Expected: 6 long stalls, 4.1 s total, about 43.9 updates/s.
        // p95 alone would hide this; the stall counts must not.
        long[] spikes = new long[180];
        for (int i = 0; i < spikes.length; i++)
            spikes[i] = (i + 1) % 30 == 0 ? 200_000 : 16_667;
        PerfProbe.Stats sp = PerfProbe.analyze(spikes, spikes.length);
        check(sp.longStalls == 6, "6 long stalls, got " + sp.longStalls);
        check(sp.over150 == 6 && sp.over100 == 6, "spike thresholds");
        check(Math.abs(sp.totalUs / 1e6 - 4.1) < 0.01, "4.1 s total, got " + sp.totalUs / 1e6);
        check(Math.abs(sp.perSecond() - 43.9) < 0.1, "43.9/s, got " + sp.perSecond());
        check(sp.worstUs == 200_000, "worst gap kept");

        // Recording lifecycle: inert before start, pause segments excluded
        // from gap stats, restart after pause keeps recording, view switch
        // and save flags survive into the summary, pending call is marked.
        PerfProbe probe = new PerfProbe();
        probe.frame(16_667, 100, 0, 500, 0);
        check(probe.samples() == 0, "inert before start");
        probe.start(1_000_000_000L, 90);
        check(probe.recording() && probe.remainingSeconds(1_000_000_000L) == 90, "countdown");
        check(!probe.expired(1_000_000_000L + 89_000_000_000L), "not expired early");
        check(probe.expired(1_000_000_000L + 90_000_000_000L), "auto stop at deadline");
        for (int i = 0; i < 60; i++) probe.frame(16_667, 100, 0, 500, PerfProbe.FLAG_ISLAND);
        probe.frame(5_000_000, 0, 0, 0, PerfProbe.FLAG_PAUSED); // menu/background
        for (int i = 0; i < 60; i++) probe.frame(16_667, 100, 0, 500, 0);
        probe.frame(120_000, 200, 40_000, 60_000,
                PerfProbe.FLAG_SAVE | PerfProbe.FLAG_VIEW_SWITCH);
        probe.stop(true);
        String summary = probe.summary("teszt készülék");
        check(summary.contains("Automatikus mentések: 1"), "save counted");
        check(summary.contains("MENTÉS"), "spike marked with save");
        check(summary.contains("nézetváltás"), "view switch marked");
        check(summary.contains("függő lezáráskor 1"), "pending island call marked");
        check(summary.contains("JS oldal: nincs adat"), "missing JS samples marked");
        check(!summary.contains("5000000"), "pause gap not a spike");
        check(probe.csv().startsWith("index,gap_us"), "csv header");

        probe.start(1L,90);
        for(int i=0;i<60;i++){
            if(i%2==0)probe.evalRoundTrip(1000,true);
            probe.frame(16_667,0,0,0,PerfProbe.FLAG_ISLAND);
        }
        check(probe.rate().equals("60 FPS · WebGL 30/s"),"distinct rates");
        check(probe.summary("QA").contains("1% low: 60.0"),"slowest 1 percent");
        probe.start(2L,90);
        check(probe.rate().isEmpty() && probe.callbackOk==0,"reset live meter");
        // Bounded storage: overflow counted, never grows past capacity.
        PerfProbe bounded = new PerfProbe();
        bounded.start(0, 90);
        for (int i = 0; i < PerfProbe.CAPACITY + 7; i++) bounded.frame(16_667, 0, 0, 0, 0);
        check(bounded.samples() == PerfProbe.CAPACITY && bounded.overflow() == 7,
                "bounded storage with overflow count");

        System.out.println("PerfProbeChecks OK (" + checks + " checks)");
    }
}
