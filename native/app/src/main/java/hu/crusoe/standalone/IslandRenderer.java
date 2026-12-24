package hu.crusoe.standalone;

import android.annotation.SuppressLint;
import android.content.res.AssetManager;
import android.os.SystemClock;
import android.view.View;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.IOException;
import java.util.function.IntConsumer;

/** A local WebGL surface behind the native HUD. No JS interface or remote pages. */
final class IslandRenderer {
    private static final String ORIGIN = "https://appassets.androidplatform.net/island/";
    private final GameView owner;
    private IslandFrame snapshot = new IslandFrame();
    private WebView page;
    private boolean ready, sending, rendered;
    final IslandCamera camera;
    private long previousFrame;
    private int overheadAlpha=255;
    private float shownYaw;
    // The native overhead view stands in while a page loads, and it faces north.
    float yaw(){return rendered?shownYaw:0;}
    boolean loaded(){return rendered;}

    IslandRenderer(GameView owner) {
        this.owner = owner;
        camera = new IslandCamera(owner.activity.engine.playerFacing());
    }

    @SuppressLint("SetJavaScriptEnabled")
    void open() {
        GameActivity activity = owner.activity;
        WebView web = new WebView(activity);
        page = web;
        web.setFocusable(false);
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new LocalClient(activity.getAssets()));
        activity.panels.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
        web.loadUrl(ORIGIN + "index.html?quality=" + activity.graphics().level());
        owner.postDelayed(timeout, 20000);
    }

    /** Load the page again for another graphics tier, keeping the camera. */
    void reload() {
        close();
        ready = sending = rendered = false;
        overheadAlpha = 255;
        snapshot = new IslandFrame();
        open();
    }

    private final Runnable timeout = () -> {
        if (!rendered && page != null) fail();
    };

    private void fail() {
        if (page == null) return;
        GraphicsSettings graphics = owner.activity.graphics();
        if (!rendered && GraphicsSettings.ULTRA.equals(graphics.level())) {
            // Too much for this phone's GPU or memory: the usual tier may still run.
            graphics.setLevel(GraphicsSettings.MEDIUM);
            owner.activity.engine.say("Az ultra grafika itt nem indult el. Közepesre váltottam.");
            owner.reloadIsland();
            return;
        }
        owner.closeIsland();
        owner.activity.engine.say("A 2,5D nézethez WebGL 2-t támogató Android WebView szükséges.");
        owner.invalidate();
    }

    private final class LocalClient extends WebViewClient {
        private final AssetManager assets;
        LocalClient(AssetManager assets) { this.assets = assets; }

        @Override public boolean shouldOverrideUrlLoading(WebView web, WebResourceRequest request) {
            return true;
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView web, WebResourceRequest request) {
            String url = request.getUrl().toString();
            int query = url.indexOf('?');
            if (query > 0) url = url.substring(0, query);
            String mime = switch (url) {
                case ORIGIN + "index.html" -> "text/html";
                case ORIGIN + "renderer.js" -> "application/javascript";
                case ORIGIN + "Crusoe.glb" -> "model/gltf-binary";
                default -> null;
            };
            if (mime != null) {
                try {
                    return new WebResourceResponse(mime, url.endsWith(".glb") ? null : "UTF-8",
                            assets.open("island/" + url.substring(ORIGIN.length())));
                } catch (IOException ignored) {
                    owner.post(IslandRenderer.this::fail);
                }
            }
            return new WebResourceResponse("text/plain", "UTF-8", null);
        }

        @Override public void onPageFinished(WebView web, String url) {
            if (web == page) checkReady();
        }

        @Override public boolean onRenderProcessGone(WebView web, RenderProcessGoneDetail detail) {
            if (web == page) {
                rendered = false;
                fail();
            }
            return true;
        }
    }

    private void checkReady() {
        if (page == null) return;
        WebView web = page;
        web.evaluateJavascript("window.islandStatus || 0", result -> {
            if (page != web) return;
            if ("1".equals(result)) {
                ready = true;
                owner.removeCallbacks(timeout);
                owner.invalidate();
            } else if ("-1".equals(result)) fail();
            else owner.postDelayed(this::checkReady, 80);
        });
    }

    boolean sending() { return sending; }

    // QA only: fetch JS-side measurement once, after recording stopped.
    void fetchQaMeasure(java.util.function.Consumer<String> done) {
        if (page == null) { done.accept(""); return; }
        page.evaluateJavascript("window.qaMeasure ? window.qaMeasure() : ''",
                result -> done.accept(result == null || "null".equals(result) ? "" : result));
    }

    int draw(GameEngine game, float viewRows) {
        long now = SystemClock.uptimeMillis();
        PerfProbe probe = owner.activity.perfProbe;
        boolean measuring = probe.recording();
        if (measuring) {
            probe.nativeDrawCalls++;
            if (!ready) probe.notReadySkips++;
            else if (sending) probe.sendingSkips++;
        }
        if (ready && !sending && !owner.activity.paused) {
            // GameView already schedules on vsync. Keep at most one WebView call in flight.
            sending = true;
            if (!rendered) owner.postDelayed(timeout, 20000);
            if(rendered)camera.advance(now-previousFrame);
            previousFrame=now;
            float yaw=camera.yaw();
            int alpha=camera.overheadAlpha();
            long updateStart = System.nanoTime();
            String state = snapshot.update(game, now, yaw, camera.tilt(), viewRows,
                    measuring ? probe.nextSeq() : 0);
            if (measuring) {
                probe.islandUpdate((System.nanoTime() - updateStart) / 1000);
                if (snapshot.lastReset) { probe.resets++; probe.terrainChars += snapshot.lastTerrainChars; }
                if (snapshot.lastScanned) probe.objectScans++;
                if (snapshot.lastChanged) probe.objectChanges++;
                if (snapshot.lastObjectChars > 0) {
                    probe.objectSends++; probe.objectChars += snapshot.lastObjectChars;
                }
                if (snapshot.lastGlide) probe.glideFrames++;
                probe.sentUpdates++;
                owner.lastIslandFlags = (snapshot.lastReset ? PerfProbe.FLAG_RESET : 0)
                        | (snapshot.lastObjectChars > 0 ? PerfProbe.FLAG_OBJECTS : 0);
            }
            long evalStart = System.nanoTime();
            WebView web = page;
            web.evaluateJavascript("window.drawIsland(" + state + ")", result -> {
                if (measuring) probe.evalRoundTrip((System.nanoTime() - evalStart) / 1000,
                        "true".equals(result));
                // A reload may have replaced the page since the call.
                if (page != web) return;
                sending = false;
                if (!"true".equals(result)) {
                    owner.post(() -> { if (page == web) fail(); });
                    return;
                }
                if(!rendered)previousFrame=SystemClock.uptimeMillis();
                rendered = true;
                overheadAlpha=alpha;
                shownYaw=yaw;
                if(camera.finished())owner.closeIsland();
                owner.removeCallbacks(timeout);
            });
        }
        return overheadAlpha;
    }

    void pick(float x, float y, IntConsumer select) {
        if (!rendered || page == null) return;
        GameEngine game = owner.activity.engine;
        int areaId = game.areaId();
        page.evaluateJavascript("window.pickIsland(" + x + "," + y + ")", value -> {
            if (page == null || owner.screen != GameView.WORLD || owner.activity.paused ||
                    game != owner.activity.engine || game.areaId() != areaId || game.afloat()) return;
            try {
                int tile = Integer.parseInt(value);
                if (tile >= 0 && tile / 180 < game.mapSize() && tile % 180 < game.mapSize()) select.accept(tile);
            } catch (NumberFormatException ignored) {
                // A tap on the sky has no world target.
            }
        });
    }

    void close() {
        owner.removeCallbacks(timeout);
        WebView web = page;
        page = null;
        if (web != null) {
            owner.activity.panels.removeView(web);
            web.destroy();
        }
    }
}
