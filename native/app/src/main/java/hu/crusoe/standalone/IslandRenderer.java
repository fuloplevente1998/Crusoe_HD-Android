package hu.crusoe.standalone;

import android.annotation.SuppressLint;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import android.util.Base64;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** A local WebGL surface behind the native HUD. No JS interface or remote pages. */
final class IslandRenderer {
    private static final String ORIGIN = "https://appassets.androidplatform.net/island/";
    private final GameView owner;
    private IslandFrame snapshot = new IslandFrame();
    private IslandPage page;
    private boolean ready, rendered;
    /** Pictures asked for and not answered yet, and how many good answers must come before there may be two again. */
    private int flying, settling;
    /** So many after the page has told to wait, or the ground has changed. */
    private static final int SETTLING = 30;
    /** Android took the page's memory while the game was in the background. */
    private boolean lost,hasShown;
    IslandCamera camera;
    /** Loaded, but out of sight until the 3D button is pressed (IslandStandby). */
    private boolean asleep;
    private long previousFrame;
    private int overheadAlpha=255;
    /** The native engine of the test builds, and whether its picture is the one to be seen. */
    private NativeIsland engine;
    private boolean handed;
    /** Nothing of the island is on the screen yet: the overhead view stays until then, or it would open on black. */
    private boolean blank=true;
    /** Finished native pictures since they were last taken over, and how many it takes until one of them is surely on the screen. */
    private int taken;
    // Six: on a phone the picture was once black for a moment with three.
    private static final int SEEN = 6, FADE = 32;
    private static final long STALE_MS = 250;
    private float shownYaw;
    private final FramePace pace=new FramePace();
    private int frames,asked;
    // The native overhead view stands in while a page loads, and it faces north.
    float yaw(){return shows()?shownYaw:0;}
    boolean loaded(){return rendered;}
    /** The island of the last answer, and the native pictures drawn since it was another one. */
    private int area=-1,since;
    /** Whether the picture on the screen can be one of the island the game is on. */
    boolean stands(GameEngine game){return overheadAlpha==255||area==game.areaId()&&(!handed||since>=SEEN);}
    /** How far it has come, for the bar of the curtain. */
    float readiness(){return shows()?1:rendered?.92f:ready?.7f:page!=null?.35f:0;}
    /** The picture on the screen, or null when there is none to be had. */
    void picture(Consumer<Bitmap> to){
        if(!shows()){to.accept(null);return;}
        if(handed&&engine!=null){engine.picture(to);return;}
        page.evaluateJavascript("window.islandPicture?window.islandPicture():''",text->{
            Bitmap got=null;
            int from=text==null?-1:text.indexOf("base64,");
            if(from>0)try{
                byte[] file=Base64.decode(text.substring(from+7,text.length()-1),Base64.DEFAULT);
                got=BitmapFactory.decodeByteArray(file,0,file.length);
            }catch(IllegalArgumentException broken){}
            to.accept(got);
        });
    }
    /** Whether the player sees the 3D view: the native engine has its first pictures on the screen a while after it is loaded. */
    boolean shows(){return rendered&&!blank;}
    boolean hasShown(){return hasShown;}
    /** Only the native picture lies under the HUD, on a surface of its own that needs no drawing of the window. */
    boolean alone(){return handed&&!blank&&drives()&&page.getVisibility()!=View.VISIBLE;}
    /** How much of the overhead view lies over the 3D view: all of it until something is to be seen there, then it goes in a few pictures. */
    static int veil(boolean blank,boolean slowly,int wanted,int now){return blank?255:slowly?Math.max(wanted,now-FADE):wanted;}
    /** Pictures asked for, for the measurement. */
    int asked(){return asked;}
    int overheadAlpha(){return overheadAlpha;}
    boolean opened(){return page!=null;}

    void sleep(){
        asleep=true;
        if(page!=null)page.setVisibility(View.INVISIBLE);
        if(engine!=null){engine.tried(NativeIsland.GIVE_UP);engine.view.setVisibility(View.INVISIBLE);}
    }

    /** Start the way down behind him anew, from wherever he stands now. */
    void wake(){
        asleep=false;
        hasShown=false;
        camera=new IslandCamera(owner.activity.engine.playerFacing());
        overheadAlpha=255;
        blank=true;
        taken=0;
        shownYaw=0;
        previousFrame=SystemClock.uptimeMillis();
        if(engine!=null)engine.view.setVisibility(View.VISIBLE);
        if(page!=null&&!handed)page.setVisibility(View.VISIBLE);
    }

    /** An answer of the page: either it has drawn the picture itself, or it says what the native engine shall draw. */
    private boolean drawn(String result,boolean seen,long began){
        if("true".equals(result)){
            handed=blank=false;
            if(!asleep&&page!=null&&page.getVisibility()!=View.VISIBLE)uncover(page);
            return true;
        }
        if(engine==null||result==null||result.length()<100)return false;
        if(!handed){handed=true;taken=0;}
        engine.take(result,seen,began,pace.beat(),owner.activity.getWindowManager().getDefaultDisplay().getRefreshRate(),calm);
        return true;
    }
    /** The page was hidden and still holds a picture of long ago: it stays unseen until its new one is ready. */
    private void uncover(WebView web){
        web.setAlpha(.01f);
        web.setVisibility(View.VISIBLE);
        Runnable show=()->web.setAlpha(1);
        web.postVisualStateCallback(0,new WebView.VisualStateCallback(){
            @Override public void onComplete(long id){web.postOnAnimation(show);}
        });
        web.postDelayed(show,STALE_MS);
    }
    /** A native picture is drawn, or the engine only has room for the next one again. The page over it may go once it is on the screen, not the one from before the page. */
    private void nativeDrawn(boolean picture){
        if(picture)since++;
        if(picture&&handed&&++taken>=SEEN)blank=false;
        if(!blank&&handed&&taken>=SEEN&&!asleep&&page!=null&&page.getVisibility()==View.VISIBLE)page.setVisibility(View.INVISIBLE);
        owner.nextPicture();
    }
    /** It does not run on this phone: the page draws again. */
    private void nativeFailed(){
        if(engine==null)return;
        NativeIsland.choose(owner.activity,false);
        owner.activity.engine.say("Az új 3D-motor ezen a telefonon nem indult el, marad a mostani.");
        if(asleep){owner.standby.drop();owner.standby.prepare();}
        else {
            blank=true;
            overheadAlpha=255;
            owner.reloadIsland();
        }
    }

    /** Behind the title screen the native engine draws its first pictures already: its materials and textures are ready when he goes on. */
    private static final int WARM=12,WARM_MS=50;
    private int warmed;
    private boolean behindTitle(){return asleep&&owner.screen==GameView.TITLE&&engine!=null&&engine.view.getVisibility()==View.VISIBLE;}
    /** The 2D view needs none of it. */
    void hide(){if(asleep&&engine!=null&&engine.view.getVisibility()==View.VISIBLE)engine.view.setVisibility(View.INVISIBLE);}

    /** Build the map and its textures ahead of time. False while the page still loads. */
    boolean warm(GameEngine game){
        if(!ready||flying>0||page==null)return false;
        flying=1;
        snapshot.placement=null;snapshot.field=null;snapshot.open=false;
        snapshot.lift=IslandCamera.DEFAULT_LIFT;
        String state=snapshot.update(game,SystemClock.uptimeMillis(),new IslandCamera(game.playerFacing()).heading(),1,GameView.VIEW_ROWS);
        WebView web=page;
        web.evaluateJavascript("window.drawIsland("+state+")",result->{
            if(page!=web)return;
            if(waits(result)){
                owner.postDelayed(()->{if(page!=web)return;flying--;if(asleep)warm(game);},WAIT_MS);
                return;
            }
            flying--;
            if(!drawn(result,behindTitle(),AnimationUtils.currentAnimationTimeMillis()*1_000_000)){owner.post(()->{if(page==web)fail();});return;}
            rendered=true;
            if(handed&&behindTitle()&&warmed++<WARM)owner.postDelayed(()->{if(page==web&&asleep)warm(game);},WARM_MS);
        });
        return true;
    }

    /** The page builds its models on helper threads (art/island/ahead.js) and is not ready to draw. */
    private static final int WAIT_MS=100;
    /** While the page draws, the HUD over it rests: the next frame starts when this one is done. */
    boolean pacing(){return rendered&&flying>0&&overheadAlpha==0;}

    /** How many pictures may be on their way. The page works one out after the other all the same, but
     *  the next one need not wait until the answer has come back to this thread: with two, a slow way
     *  there and back no longer sets the pace. The first of a new ground goes alone, for its state tells
     *  what the later ones leave out. */
    private int atOnce(GameEngine game, boolean free) {
        boolean two = !free && rendered && settling == 0 && overheadAlpha == 0 && handed && game.areaId() == area
            && owner.activity.perfReport.twoAtOnce();
        return two ? 2 : 1;
    }

    /** Every answer of the page asks for the next picture by itself. */
    boolean drives(){return page!=null&&rendered&&!asleep&&!lost&&overheadAlpha==0;}

    private boolean waits(String result){
        if(!"\"wait\"".equals(result))return false;
        // That state was not used. Send all of it again.
        snapshot=new IslandFrame();
        return true;
    }

    IslandRenderer(GameView owner) {
        this.owner = owner;
        camera = new IslandCamera(owner.activity.engine.playerFacing());
    }

    @SuppressLint("SetJavaScriptEnabled")
    void open() {
        GameActivity activity = owner.activity;
        IslandPage web = new IslandPage(activity);
        page = web;
        web.setFocusable(false);
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new LocalClient(activity.getAssets()));
        if (asleep) web.setVisibility(View.INVISIBLE);
        activity.panels.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
        if (NativeIsland.wanted(activity)) {
            engine = new NativeIsland(activity, this::nativeDrawn, this::nativeFailed);
            if (asleep && owner.screen != GameView.TITLE) engine.view.setVisibility(View.INVISIBLE);
            // Under the page, which lies over it whenever it draws itself.
            activity.panels.addView(engine.view, 0, new FrameLayout.LayoutParams(-1, -1));
        }
        web.loadUrl(ORIGIN + "index.html?quality=" + activity.graphics().address() + (engine != null ? "&native=" + engine.sign() : ""));
        owner.postDelayed(timeout, PATIENCE_MS);
    }

    /** Load the page again for another graphics tier, keeping the camera. */
    void reload() {
        close();
        ready = rendered = handed = lost = false;
        flying = 0;
        area = -1;
        warmed = 0;
        overheadAlpha = 255;
        blank = true;
        snapshot = new IslandFrame();
        open();
    }

    /** The first ultra island takes a slower phone well over twenty seconds. */
    static final int PATIENCE_MS = 45000;
    private final Runnable timeout = new Runnable() {
        @Override public void run() {
            if (rendered || page == null) return;
            // Android holds the page back while the game is in the background: that is no failure.
            if (!owner.activity.foreground()) owner.postDelayed(this, PATIENCE_MS);
            else fail();
        }
    };

    private void fail() {
        if (page == null) return;
        if (asleep) {
            // Nobody has asked for it yet, so nobody needs to hear about it.
            owner.standby.failed();
            return;
        }
        GraphicsSettings graphics = owner.activity.graphics();
        if (!rendered && GraphicsSettings.heavy(graphics.running())) {
            // Too much for this phone's GPU or memory: the usual tier may still run.
            // His choice is not touched.
            owner.activity.easedGraphics = true;
            owner.activity.engine.say("A választott grafika most nem indult el, addig közepesen fut. A beállításod megmarad.");
            owner.reloadIsland();
            return;
        }
        rendered = false;
        owner.closeIsland();
        owner.activity.cameraSettings().keepView3d(false);
        owner.activity.engine.say("A 3D nézethez WebGL 2-t támogató Android WebView szükséges.");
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
                case ORIGIN + "renderer.js", ORIGIN + "helper.js" -> "application/javascript";
                case ORIGIN + "Crusoe.glb" -> "model/gltf-binary";
                case ORIGIN + "cave-rock.jpg", ORIGIN + "cave-sand.jpg", ORIGIN + "ground-stones.jpg" -> "image/jpeg";
                default -> null;
            };
            if (mime != null) {
                try {
                    return new WebResourceResponse(mime, url.endsWith(".glb") || url.endsWith(".jpg") ? null : "UTF-8",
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
                // Reopen a working page reclaimed by Android. A crash still falls back.
                lost = rendered && !asleep && detail != null && !detail.didCrash();
                ready = rendered = false;
                overheadAlpha = 255;
                if (lost) {
                    if (hasShown) owner.curtain.raise(null);
                    owner.invalidate();
                } else fail();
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
                if (asleep) owner.standby.ready(this);
                owner.invalidate();
            } else if ("-1".equals(result)) fail();
            else owner.postDelayed(this::checkReady, 80);
        });
    }

    int draw(GameEngine game, float viewRows) {
        long now = SystemClock.uptimeMillis();
        if (lost && owner.drawing()) {
            // Back in the game: the same view from the same place.
            lost = false;
            owner.reloadIsland();
            return overheadAlpha;
        }
        if (frames++ % 60 == 0) retune();
        // Until it is rendered nothing has to be even, and the graphics trial wants every picture.
        boolean free = !rendered || owner.activity.perfReport.unpaced();
        if (ready && flying < atOnce(game, free) && owner.drawing() && (free || pace.due(System.nanoTime())) && (engine == null || !engine.behind())) {
            flying++;
            this.asked++;
            int here = game.areaId();
            if (!rendered) {
                owner.removeCallbacks(timeout);
                owner.postDelayed(timeout, PATIENCE_MS);
            }
            if(rendered&&!blank)camera.advance(now-previousFrame);
            previousFrame=now;
            float yaw=camera.yaw();
            int alpha=camera.overheadAlpha();
            snapshot.open = owner.screen == GameView.WORLD;
            snapshot.placement = owner.placement;
            snapshot.field = owner.field.onScreen();
            snapshot.look = owner.field.look;
            snapshot.lift = camera.lift();
            snapshot.zoom = camera.zoom();
            snapshot.head = owner.activity.twoHanded();
            String state = snapshot.update(game, now, yaw, camera.tilt(), viewRows);
            IslandPage web = page;
            IslandCamera filmed = camera;
            long asked = System.nanoTime(), began = AnimationUtils.currentAnimationTimeMillis() * 1_000_000;
            pace.sent(asked);
            web.sent(!free && pace.skips() && drives());
            owner.activity.perfReport.asked(asked);
            web.evaluateJavascript("window.drawIsland(" + state + "," + pace.beat() + ")", result -> {
                // A reload may have replaced the page since the call.
                if (page != web) return;
                owner.activity.perfReport.answered(asked);
                long rest = free ? 0 : pace.rest(System.nanoTime());
                Runnable next = () -> { web.open(); owner.nextPicture(); };
                if (rest > 0) owner.postDelayed(next, rest);
                else next.run();
                if (waits(result)) {
                    settling = SETTLING;
                    owner.postDelayed(() -> { if (page == web) { flying--; owner.invalidate(); } }, WAIT_MS);
                    return;
                }
                flying--;
                if (settling > 0) settling--;
                // Even one that comes too late to be seen says what has changed.
                boolean good = drawn(result, true, began);
                if (good && area != here) { area = here; since = 0; }
                if (camera != filmed || asleep) return;
                if (!good) {
                    owner.post(() -> { if (page == web) fail(); });
                    return;
                }
                if(!rendered)previousFrame=SystemClock.uptimeMillis();
                rendered = true;
                // A camera that is there already, as after a save is opened, would leave him before anything else is to be seen.
                overheadAlpha=veil(blank,engine!=null||owner.curtain.up(),alpha,overheadAlpha);
                hasShown|=overheadAlpha<255;
                shownYaw=yaw;
                if(camera.finished())owner.closeIsland();
                owner.removeCallbacks(timeout);
            });
            // Room for one more: come back when its turn is due, answer or not.
            if (flying < atOnce(game, free)) owner.postDelayed(owner::nextPicture, pace.rest(System.nanoTime()));
        }
        return overheadAlpha;
    }

    private void retune() {
        float hertz = owner.activity.getWindowManager().getDefaultDisplay().getRefreshRate();
        pace.screen(hertz, wish(hertz, owner.activity.perfReport.frames()));
    }
    /** Pictures a second while he only stands and looks: leaves and water need no more, and the chip has half the work. */
    static final int CALM = 30;
    private boolean calm;
    /** Nothing has moved but the island itself for a while, or something does again. */
    void calm(boolean now) {
        if (now == calm) return;
        calm = now;
        retune();
        if (now) return;
        pace.hurry();
        owner.nextPicture();
    }
    private final Stamina stamina = new Stamina();
    private static boolean told;
    /** Fewer pictures than asked for while the phone cannot keep up, unless the player turned that off.
     *  The measurements of the test build that hold the beat themselves keep it. */
    private int wish(float hertz, int asked) {
        if (engine == null || owner.activity.perfReport.holds() || !owner.activity.graphics().autoFrames()) return calm ? Math.min(asked, CALM) : asked;
        int wish = stamina.wish(System.nanoTime(), asked, hertz, engine.load, owner.activity.perfReport.warmth(), calm);
        if (stamina.slowed() && !told) {
            told = true;
            owner.activity.engine.say(owner.activity.perfReport.warmth() >= Stamina.CRITICAL
                ? "Melegszik a telefon: a kép egyenletesen, kevesebb FPS-sel megy. Ha lehűl, visszaáll."
                : "Sok itt a rajzolnivaló: a kép egyenletesen, kevesebb FPS-sel megy. Utána visszaáll.");
        }
        return calm ? Math.min(wish, CALM) : wish;
    }
    /** For the report: how often it slowed down by itself. */
    int slowed() { return stamina.lowered(); }

    /** Milliseconds from one picture to the next when nothing is late. */
    float beat() { return pace.beat(); }

    /** The time between two pictures on the screen, for PerfReport. */
    PerfMeter shown() { return page == null ? null : page.shown; }
    /** NativeIsland.received, null where the page draws. */
    PerfMeter received() { return engine == null ? null : engine.received; }

    /** The native engine measures its own pictures; empty while the page draws. */
    String measured(boolean begin) { return engine == null ? "" : engine.measured(begin); }
    String tried(int what) { return engine == null ? "" : engine.tried(what); }
    void rest() { if (engine != null) engine.rest(); }
    boolean handed() { return handed; }

    /** Only the speed measurement of the test apps asks (PerfReport). */
    void ask(String script, android.webkit.ValueCallback<String> answer) {
        if (page != null) page.evaluateJavascript(script, answer);
        else answer.onReceiveValue("\"\"");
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
        if (engine != null) {
            owner.activity.panels.removeView(engine.view);
            engine.close();
            engine = null;
        }
    }
}
