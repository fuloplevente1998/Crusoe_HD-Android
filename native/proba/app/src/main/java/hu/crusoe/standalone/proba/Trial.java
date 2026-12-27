package hu.crusoe.standalone.proba;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.view.Choreographer;
import android.view.Display;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;

/** The walk of the game's graphics test, drawn by a native engine. Has no game and no saves. */
public final class Trial extends Activity implements SurfaceHolder.Callback, Choreographer.FrameCallback {
    static { System.loadLibrary("proba"); }
    static native String start(AssetManager assets, boolean vulkan);
    static native void surface(Surface surface, int wide, int high, float hertz, float density);
    static native void choose(boolean rain, int rate);
    static native void measure(boolean begin);
    static native boolean frame(long nanos);
    static native String status();
    static native String report();
    static native void stop();

    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread thread;
    private Handler draw;
    private SharedPreferences kept;
    private FrameLayout root;
    private TextView line, weather, speed, engine, begin;
    private View panel;
    private boolean rain, vulkan, measuring, stopped;
    private volatile boolean running, ready;
    private int rate = 60, pictures;
    private String heatBefore = "";

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        kept = getSharedPreferences("proba", MODE_PRIVATE);
        rain = kept.getBoolean("rain", false);
        rate = kept.getInt("rate", 60);
        // Vulkan that did not get as far as its first pictures is not tried again by itself.
        // A new build gives it another chance.
        if (kept.getInt("build", 0) != 5) kept.edit().putInt("build", 5).putBoolean("vulkan", true).putBoolean("starting", false).remove("why").commit();
        if (kept.getBoolean("starting", false)) kept.edit().putBoolean("vulkan", false).putString("why", ending()).commit();
        vulkan = kept.getBoolean("vulkan", true);
        kept.edit().putBoolean("starting", vulkan).commit();

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams look = getWindow().getAttributes();
        look.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        look.preferredDisplayModeId = fastest().getModeId();
        getWindow().setAttributes(look);

        root = new FrameLayout(this);
        SurfaceView picture = new SurfaceView(this);
        picture.getHolder().addCallback(this);
        root.addView(picture);
        line = words("A sziget betöltése…", 13);
        line.setBackground(plate(0x99201409));
        line.setPadding(dp(12), dp(6), dp(12), dp(6));
        FrameLayout.LayoutParams top = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        top.topMargin = dp(34);
        root.addView(line, top);
        LinearLayout row = new LinearLayout(this);
        weather = button(row, () -> { rain = !rain; keep(); });
        speed = button(row, () -> { rate = rate == 60 ? 120 : 60; keep(); });
        engine = button(row, () -> { kept.edit().putBoolean("vulkan", !vulkan).putBoolean("starting", false).putString("why", "kézzel választva").commit(); again(); });
        begin = button(row, this::startOrStop);
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        low.bottomMargin = dp(26);
        root.addView(row, low);
        setContentView(root);
        names();

        thread = new HandlerThread("draw", Process.THREAD_PRIORITY_DISPLAY);
        thread.start();
        draw = new Handler(thread.getLooper());
        final boolean wanted = vulkan;
        draw.post(() -> {
            String wrong = start(getAssets(), wanted);
            if (wrong != null) {
                main.post(() -> {
                    line.setText(wrong);
                    if (wanted) { kept.edit().putBoolean("vulkan", false).putBoolean("starting", false).putString("why", wrong).commit(); again(); }
                });
                return;
            }
            choose(rain, rate);
            ready = true;
            main.post(() -> { line.setText(""); tell(); });
        });
    }

    // How the last run ended: what the phone kept of it, and of a crash the readable words of its trace.
    private String ending() {
        if (Build.VERSION.SDK_INT < 30) return "a Vulkan nem jutott el az első képekig";
        try {
            for (ApplicationExitInfo e : ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getHistoricalProcessExitReasons(null, 0, 1)) {
                StringBuilder all = new StringBuilder("a Vulkan nem jutott el az első képekig, ok " + e.getReason() + ", jel " + e.getStatus() + ", " + e.getDescription());
                InputStream in = e.getTraceInputStream();
                if (in == null) return all.toString();
                StringBuilder word = new StringBuilder();
                int lines = 0;
                for (int c, n = 0; (c = in.read()) >= 0 && n < 400000 && lines < 24; n++) {
                    if (c >= 32 && c < 127) { word.append((char) c); continue; }
                    String w = word.toString();
                    word.setLength(0);
                    if (w.length() > 7 && w.length() < 300 && w.matches("(?i).*(abort|sig[a-z]{3,}|filament|proba|vulkan|vk[A-Z]|precond|reason|assert|panic|xclipse|sgpu).*")) { all.append("\n  ").append(w); lines++; }
                }
                in.close();
                return all.toString();
            }
        } catch (Exception e) { return "a Vulkan nem jutott el az első képekig, " + e; }
        return "a Vulkan nem jutott el az első képekig";
    }

    private Display.Mode fastest() {
        Display display = getWindowManager().getDefaultDisplay();
        Display.Mode best = display.getMode();
        for (Display.Mode m : display.getSupportedModes())
            if (m.getPhysicalWidth() == best.getPhysicalWidth() && m.getPhysicalHeight() == best.getPhysicalHeight() && m.getRefreshRate() > best.getRefreshRate()) best = m;
        return best;
    }
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private GradientDrawable plate(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), 0xffb98a4a);
        return g;
    }
    private TextView words(String text, float size) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(0xfffff0d2);
        v.setTypeface(null, android.graphics.Typeface.BOLD);
        return v;
    }
    private TextView button(LinearLayout row, Runnable what) {
        TextView v = words("", 14);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));
        v.setMinWidth(dp(76));
        v.setPadding(dp(10), 0, dp(10), 0);
        v.setBackground(plate(0xdd4a2f16));
        v.setOnClickListener(x -> { if (ready) what.run(); });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(dp(4), 0, dp(4), 0);
        row.addView(v, p);
        return v;
    }
    private void names() {
        weather.setText(rain ? "Eső" : "Napos");
        speed.setText(rate + " FPS");
        engine.setText(vulkan ? "Vulkan" : "OpenGL");
        begin.setText(measuring ? "Megállít" : "Mérés");
        for (TextView v : new TextView[] { weather, speed, engine }) v.setAlpha(measuring ? .4f : 1);
    }
    private void keep() {
        if (measuring) return;
        kept.edit().putBoolean("rain", rain).putInt("rate", rate).apply();
        names();
        final boolean wet = rain;
        final int pace = rate;
        draw.post(() -> choose(wet, pace));
    }
    private void again() {
        if (measuring) return;
        recreate();
    }
    private String heat() {
        PowerManager power = (PowerManager) getSystemService(Context.POWER_SERVICE);
        String s = power.getCurrentThermalStatus() + "/6";
        if (Build.VERSION.SDK_INT >= 30) {
            float room = power.getThermalHeadroom(0);
            if (!Float.isNaN(room)) s += String.format(Locale.ROOT, " (%.2f)", room);
        }
        return s + (power.isPowerSaveMode() ? ", energiatakarékos" : "");
    }
    private void startOrStop() {
        measuring = !measuring;
        final boolean on = measuring;
        if (on) { heatBefore = heat(); close(); }
        draw.post(() -> measure(on));
        names();
    }
    // Twice a second: the line on the screen and a finished measurement.
    private void tell() {
        if (stopped) return;
        draw.post(() -> {
            String now = status(), done = report();
            main.post(() -> {
                if (stopped) return;
                if (now != null) line.setText(now);
                if (done != null) show(done);
            });
        });
        main.postDelayed(this::tell, 500);
    }
    private void close() {
        if (panel != null) root.removeView(panel);
        panel = null;
    }
    private void show(String done) {
        measuring = false;
        names();
        close();
        final String all = "Crusoe motorpróba (Filament) · " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + "\n" + done
            + "Hőállapot előtte " + heatBefore + ", utána " + heat() + "\n" + (vulkan ? "" : "Miért OpenGL: " + kept.getString("why", "?") + "\n");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(plate(0xf0301d0c));
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        ScrollView scroll = new ScrollView(this);
        TextView text = words(all, 13);
        text.setTextIsSelectable(true);
        scroll.addView(text);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(10), 0, 0);
        TextView[] copy = new TextView[1];
        copy[0] = button(row, () -> {
            ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Mérés", all));
            copy[0].setText("Másolva");
        });
        copy[0].setText("Másolás");
        button(row, this::close).setText("Bezárás");
        box.addView(row, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -1);
        p.setMargins(dp(18), dp(80), dp(18), dp(90));
        root.addView(panel = box, p);
    }

    @Override public void doFrame(long nanos) {
        if (!running) return;
        Choreographer.getInstance().postFrameCallback(this);
        if (!ready) return;
        if (frame(nanos) && ++pictures == 90) kept.edit().putBoolean("starting", false).apply();
    }
    @Override public void surfaceCreated(SurfaceHolder holder) { }
    @Override public void surfaceChanged(SurfaceHolder holder, int format, int wide, int high) {
        final float hertz = fastest().getRefreshRate();
        final Surface surface = holder.getSurface();
        if (Build.VERSION.SDK_INT >= 30) surface.setFrameRate(hertz, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
        draw.post(() -> {
            if (!surface.isValid()) return;
            surface(surface, wide, high, hertz, getResources().getDisplayMetrics().density);
            if (!running) { running = true; Choreographer.getInstance().postFrameCallback(this); }
        });
    }
    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        CountDownLatch gone = new CountDownLatch(1);
        draw.post(() -> { running = false; surface(null, 0, 0, 60, 1); gone.countDown(); });
        // The window goes away when this returns.
        try { gone.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
    @Override protected void onDestroy() {
        stopped = true;
        ready = false;
        CountDownLatch gone = new CountDownLatch(1);
        draw.post(() -> { stop(); gone.countDown(); });
        try { gone.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        thread.quitSafely();
        super.onDestroy();
    }
    @Override protected void onPause() {
        // Left on purpose: not a failed start.
        kept.edit().putBoolean("starting", false).apply();
        super.onPause();
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (!focus) return;
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        root.setBackgroundColor(Color.BLACK);
    }
}
