package hu.crusoe.standalone;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;

/** GPU-backed native Android scene renderer. World coordinates are tile units. */
public final class GameView extends View {
    private final IslandMap islandMap=new IslandMap(this);
    private final WorldActionMenu worldActionMenu=new WorldActionMenu(this);
    public static final int TITLE=0,WORLD=1,MAP=2,HARVEST=3,DEAD=4;
    static final int INTERACT=-1;
    static final int RAFT=-2;
    static final int SEA_PASSAGE=-3;
    static final int PACK_TENT=-4;
    static final int BAMBOO_TOOL_MAP=-5;
    static final int CAMP_STORAGE=-6;
    static final int COOK=-7;
    static final int STORY=-8;
    static final int ISLANDS=-15, CROSSING=-16;
    static final int PLACE=-9, CANCEL_PLACE=-10, TORCH=-11, STRIKE=-12, ROOM=-13, SWITCH=-14, REST=-17, FILL=-18, TALE=-19;
    record WorldAction(int tool,int target,String label) {}
    static final float ACTION_HEIGHT=64, ACTION_GAP=10;
    private static final float TILE=48;
    static final int INK=0xff102e2e,GOLD=0xffedc37e,WHITE=0xfff6efd9;
    static final int DECK=0xffa57548, DECK_EDGE=0xff634830;
    static final int BUOY=0xfff0a565;
    public final GameActivity activity;
    public final ItemArt itemArt;
    final NovaView nova;
    /** Set while the player picks a tile for a building or camp gear. */
    Placement placement;
    public int screen=TITLE;
    public long lastFrame;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect source=new Rect();
    final RectF dest=new RectF();
    /** The margins of the cutout around the scene. */
    final RectF edge=new RectF();
    final Bitmap objects;
    /** The ground and the plants of the map, for the rooms as well. */
    final RoomWorld world;
    final TitleScreen home;
    final MapImages maps;
    final MapArt painted;
    final PlayerArt playerArt;
    final NightVeil night=new NightVeil();
    final GuideCard guide=new GuideCard();
    private final HudExtras extras=new HudExtras();
    final Flights flights=new Flights();
    final PhotoMode photo;
    private final Reactions reactions=new Reactions();
    private final FridayTalk talk=new FridayTalk();
    private final SkyArt sky=new SkyArt();
    final DiscoveryArt finds=new DiscoveryArt();
    final HomesteadArt homestead=new HomesteadArt();
    final FridayArt friday=new FridayArt();
    final SeaArt seaArt=new SeaArt();
    final RoomView room=new RoomView(this);
    final FieldView field;
    final FightView fight;
    private final Paint[] terrainPaints;
    private final FootbridgeArt bridges=new FootbridgeArt(TILE);
    final TrailArt trail=new TrailArt();
    private float logicalWidth=720,logicalHeight=1280,scale=1,contentLeft;
    float joyX,joyY;
    final RunButton runner=new RunButton();
    /** PC keyboard state (Play Games on PC); the touch stick wins while a finger is on it. */
    final PcKeys pcKeys=new PcKeys();
    private boolean keySteering;
    private float cameraX,cameraY;
    /** Where the finger of the floating stick landed: the middle of the stick. */
    float joyOriginX,joyOriginY;
    IslandRenderer island;
    private boolean looking,pressedHud;
    private float dragYaw;
    // Joystick directions stay anchored to the camera angle at touch-down
    // while the automatic follow turns the view, so holding the stick still
    // keeps one world direction instead of spiralling with the camera.
    private final Course course=new Course();
    private float travelX,travelY;

    boolean islandOpen(){return island!=null;}
    /** The app goes to the background. */
    void rest(){if(island!=null)island.rest();standby.rest();}
    final IslandStandby standby=new IslandStandby(this);
    /** Rows of tiles in a usual picture, for the 3D view prepared ahead. */
    static final float VIEW_ROWS=15;

    // QA-only FPS meter (.qatest package): records real frame times in the
    // world view and shows a small overlay. Never started in release.
    final PerfMeter perf=new PerfMeter();
    private long perfLastFrame;
    private int perfAsked;
    /** In 3D the pictures count, not how often the HUD over them is drawn. */
    private void measure(){
        if(!perf.running||activity.paused){perfLastFrame=0;return;}
        int asked=island==null?perfAsked+1:island.asked();
        if(asked==perfAsked)return;
        long now=System.nanoTime();
        if(perfLastFrame!=0)perf.record(now-perfLastFrame);
        perfAsked=asked;perfLastFrame=now;
    }

    void closeIsland(){
        if(island==null)return;
        IslandRenderer used=island;
        island=null;
        asking=null;
        curtain.drop();
        if(!standby.park(used))used.close();
        resetInput();
        centerCamera();
        invalidate();
    }

    void updateCameraSensitivity(int percent){
        if(island!=null)island.camera.setSensitivity(percent);
    }

    /** Új grafikai fokozat: a megnyitott 3D nézet ugyanabból a kameraállásból tölt újra. */
    void reloadIsland(){
        if(island==null){
            standby.drop();
            standby.prepare();
            return;
        }
        resetInput();
        if(!island.shows()){
            asking=null;
            if(island.hasShown()&&!curtain.painted())curtain.raise(null);
            rebuild();
            return;
        }
        // A wish of a moment ago is under way: the page asks for his settings when it opens.
        if(asking==island)return;
        if(curtain.up()||island.overheadAlpha()>0){rebuild();return;}
        // The picture on the screen stays over the new page until that has one of its own.
        IslandRenderer old=asking=island;
        Consumer<Bitmap> go=picture->{
            if(asking!=old)return;
            asking=null;
            if(island!=old)return;
            curtain.raise(picture);
            rebuild();
        };
        old.picture(go);
        postDelayed(()->go.accept(null),PICTURE_MS);
    }
    private static final long PICTURE_MS=500;
    private IslandRenderer asking;
    final IslandCurtain curtain=new IslandCurtain(this);
    private void rebuild(){
        // From the 2D view on his way into the 3D one he sees the map as before.
        try{
            island.reload();
        }catch(RuntimeException unavailable){
            closeIsland();
        }
        invalidate();
    }
    /** The 3D view asks for pictures: in the game, and behind a panel until there is something to see. */
    boolean drawing(){return !activity.paused||curtain.up()&&activity.foreground();}

    /** The button of the 2D and the 3D view. */
    void toggleIsland(){
        curtain.drop();
        if(island==null)openIsland();
        else if(!island.loaded())closeIsland();
        else {island.camera.reverse();resetInput();}
        activity.cameraSettings().keepView3d(island!=null&&!island.camera.returning());
    }
    /** The adventure goes on in the view it was left in, without the way down behind him. */
    void restoreView(){
        if(island!=null||screen!=WORLD||!activity.cameraSettings().view3d())return;
        openIsland();
        if(island!=null){island.camera.settle();curtain.raise(null);}
        else activity.cameraSettings().keepView3d(false);
    }
    private void openIsland(){
        resetInput();
        island=standby.take();
        updateCameraSensitivity(activity.cameraSensitivity());
        applyControls();
        try{
            if(!island.opened())island.open();
        }catch(RuntimeException unavailable){
            closeIsland();
            activity.engine.say("A 3D nézet megnyitásához frissítsd az Android WebView-t.");
        }
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        resetInput();
        lastFrame=0;
    }

    float touchX(float pixel){return (pixel-getPaddingLeft())/scale-contentLeft;}
    float touchY(float pixel){return (pixel-getPaddingTop())/scale;}
    float wide(){return logicalWidth;}
    float high(){return logicalHeight;}
    IslandRenderer island(){return island;}
    /** A short line on a dark plate, across the middle. */
    void plate(Canvas c,String words,float y){
        p.setTypeface(body);p.setTextSize(22);
        float half=p.measureText(Texts.t(words))/2+18;
        hud.slip(c,logicalWidth/2-half,y-30,logicalWidth/2+half,y+12,18,240);
        centered(c,words,logicalWidth/2,y,22,Paper.INK);
    }

    /** The two-handed controls look over his shoulder, the classic ones from high up. */
    void applyControls(){
        resetInput();
        if(island==null)return;
        island.camera.setLift(activity.twoHanded()?activity.cameraSettings().lift():1);
        island.camera.setZoom(activity.cameraSettings().zoom());
    }
    float zoom(){return island==null?1:island.camera.zoom();}
    void setZoom(float zoom){if(island!=null)island.camera.setZoom(zoom);}
    boolean onAction(float x,float y){return (activity.twoHanded()?thumbs.at(x,y):worldActionMenu.worldActionAt(x,y))!=null;}
    boolean onStickRing(float x,float y){return activity.twoHanded()?thumbs.onRing(x,y):joyPointer>=0;}
    boolean nearStick(float x,float y){return activity.twoHanded()&&thumbs.onStick(x,y);}
    /** The pinch takes this finger away from the walk, the look or the tap it began. */
    void releaseFinger(int pointer){
        if(pointer==joyPointer){joyPointer=-1;joyX=joyY=0;runner.stop();}
        if(pointer==floatPointer)floatPointer=-1;
        if(pointer==tapPointer){tapPointer=-1;pressedAction=null;looking=false;}
        thumbs.release(pointer);
    }
    boolean canLook(){return island!=null&&island.camera.settled();}
    void look(float dx,float dy){if(island!=null)island.camera.look(dx,dy);}
    void rememberCamera(){
        if(island==null)return;
        if(activity.twoHanded())activity.cameraSettings().keepLift(island.camera.lift());
        activity.cameraSettings().keepZoom(island.camera.zoom());
    }
    ThumbControls thumbs;
    private final PinchZoom pinch=new PinchZoom(this);
    final IslandHud hud;

    void drawPanelIcon(Canvas canvas,int tab,float size){
        if(tab==2){drawMenuCompass(canvas,size);return;}
        canvas.save();
        canvas.translate(size/2,size/2);
        hud.panelIcon(canvas,tab==3?2:tab,size*.46f);
        canvas.restore();
    }

    void drawMenuCompass(Canvas canvas,float size){
        canvas.save();
        canvas.translate(size/2,size/2);
        canvas.scale(size/52,size/52);
        hud.compass(canvas,0,0);
        canvas.restore();
    }
    private final RectF statusBounds=new RectF(),noticeBounds=new RectF();
    private GameEngine noticeOwner;
    private int shownNoticeRevision;
    private float noticeSeconds;
    float sceneryTime;
    boolean landscape(){return logicalWidth>logicalHeight;}
    /** Lying down the buttons of the view and the pause stand left of the map. */
    private float controlsLeft(){return landscape()?logicalWidth-882:0;}
    private float stickY(){return logicalHeight-(landscape()?116:161);}
    // The world fills the whole screen, also behind the camera hole.
    private float worldLeft(){return -getPaddingLeft()/scale-contentLeft;}
    private float worldTop(){return -getPaddingTop()/scale;}
    private float worldX(){return worldLeft()+getWidth()/scale/2-cameraX;}
    private float worldY(){return worldTop()+getHeight()/scale*.49f-cameraY;}
    private boolean onControls(float x,float y){
        return y>=0&&y<100&&x>=controlsLeft()+525&&x<controlsLeft()+720;
    }
    boolean onHud(float x,float y){
        return hud.tab(x,y)>=0||hud.mapHit(x,y)||onControls(x,y)||statusBounds.contains(x,y)||noticeBounds.contains(x,y)||guide.bounds.contains(x,y)||extras.hit(x,y);
    }
    int joyPointer=-1;
    /** The floating stick: a finger that landed on the free left half of the world and may become the stick. */
    private int floatPointer=-1;
    private float floatX,floatY,floatLastX,floatLastY;
    private long floatAt;
    private static final float FLOAT_MOVE=24;
    private static final long FLOAT_HOLD_NANOS=150_000_000;
    private int tapPointer=-1,resultPointer=-1;
    private float tapStartX,tapStartY,resultStartX,resultStartY;
    private WorldAction pressedAction;
    final ArrayList<WorldAction> worldActions=new ArrayList<>(5);
    private float saveSeconds;
    final Typeface body=GamePanels.BODY;

    public GameView(GameActivity activity){
        super(activity);this.activity=activity;setFocusable(true);setKeepScreenOn(true);
        Painted.open(activity);
        Bitmap terrain=load("terrain.png");objects=ItemArt.loadB64(activity,"objects");home=new TitleScreen(activity,load("title.png"));
        playerArt=new PlayerArt(load("robinson.png"),load("robinson-clothing.png"),load("satchel.png"));playerArt.deeds(load("robinson-deeds.png"),load("robinson-deeds-clothing.png"));
        itemArt=new ItemArt(activity,objects);nova=new NovaView(itemArt);
        photo=new PhotoMode(this,activity);
        HudArt.open(getContext());
        hud=new IslandHud(load("menu.webp"),load("actions.webp"),load("doors.webp"),load("deeds.webp"),itemArt);
        thumbs=new ThumbControls(this,hud);
        field=new FieldView(this,hud);fight=new FightView(this,hud);
        maps=new MapImages(activity.data);painted=new MapArt(getContext().getAssets());
        world=new RoomWorld(terrain,objects,itemArt);terrainPaints=world.ground;
        terrain.recycle(); // Cropped shader textures own their pixels; release the unused atlas.
        if(android.os.Build.VERSION.SDK_INT<28)setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        setOnApplyWindowInsetsListener((v,insets)->{Rect safe=FullScreen.safe(insets);setPadding(safe.left,safe.top,safe.right,safe.bottom);return insets;});
    }
    private Bitmap load(String name){try(InputStream in=getContext().getAssets().open("art/"+name)){BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;return BitmapFactory.decodeStream(in,null,o);}catch(IOException e){throw new IllegalStateException(e);}}
    public void centerCamera(){cameraX=activity.engine.x*TILE;cameraY=activity.engine.y*TILE;lastFrame=0;}
    public void resetInput(){joyPointer=tapPointer=floatPointer=-1;joyX=joyY=0;pressedAction=null;looking=false;runner.stop();pinch.reset();field.letGo();fight.letGo();pcKeys.reset();keySteering=false;if(thumbs!=null)thumbs.reset();}
    void text(Canvas c,String s,float x,float y,float size,int color){s=Texts.t(s);p.setShader(null);p.setColor(color);p.setTypeface(body);p.setTextSize(size);c.drawText(s,x,y,p);}
    void centered(Canvas c,String s,float x,float y,float size,int color){s=Texts.t(s);p.setTypeface(body);p.setTextSize(size);text(c,s,x-p.measureText(s)/2,y,size,color);}
    void box(Canvas c,float l,float t,float r,float b,float radius,int color){p.setShader(null);p.setColor(color);dest.set(l,t,r,b);c.drawRoundRect(dest,radius,radius,p);}
    private void sprite(Canvas c,Bitmap atlas,int cell,float x,float y,float width,float height){
        sprite(c,atlas,cell,x,y,width,height,255);
    }
    private void sprite(Canvas c,Bitmap atlas,int cell,float x,float y,float width,float height,int alpha){
        source.set((cell%4)*atlas.getWidth()/4,(cell/4)*atlas.getHeight()/4,((cell%4)+1)*atlas.getWidth()/4,((cell/4)+1)*atlas.getHeight()/4);
        dest.set(x-width/2,y-height,width/2+x,y);p.setColor(Color.WHITE);p.setAlpha(alpha);p.setShader(null);c.drawBitmap(atlas,source,dest,p);p.setAlpha(255);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        int width=getWidth()-getPaddingLeft()-getPaddingRight(),height=getHeight()-getPaddingTop()-getPaddingBottom();if(width<=0||height<=0)return;
        if(screen!=TITLE&&screen!=DEAD)activity.checkGameOver();
        Paper.follow(activity);
        // Reserve room only in the map projection. The island continues behind the floating tabs.
        if(screen==MAP)height=Math.max(1,height-activity.panels.mapInset());
        boolean wideMap=screen==MAP&&width>height;
        boolean wideScene=screen==WORLD||screen==TITLE||screen==HARVEST||wideMap;
        scale=Math.min(width/(wideMap?1080f:720f),height/(wideScene?720f:900f));
        logicalHeight=height/scale;
        logicalWidth=wideScene?width/scale:720;
        if(screen==WORLD||screen==HARVEST){hud.layout(logicalWidth,logicalHeight,activity.twoHanded());thumbs.layout(logicalWidth,logicalHeight);}
        contentLeft=(width/scale-logicalWidth)/2;
        if(contentLeft>0&&(island==null||island.overheadAlpha()==255))canvas.drawColor(INK);
        canvas.save();
        canvas.translate(getPaddingLeft()+contentLeft*scale,getPaddingTop());
        canvas.scale(scale,scale);
        // The scene and its night tint extend behind the display cutout.
        // Only interactive controls are confined to the safe rectangle.
        edge.set(getPaddingLeft()/scale+contentLeft,getPaddingTop()/scale,getPaddingRight()/scale+contentLeft,getPaddingBottom()/scale);
        if(screen!=MAP&&screen!=TITLE&&screen!=WORLD&&screen!=HARVEST)canvas.clipRect(0,0,logicalWidth,logicalHeight);
        if(screen==TITLE)home.draw(canvas,logicalWidth,logicalHeight,edge);else if(screen==DEAD)drawDeath(canvas);else if(screen==MAP)islandMap.drawMap(canvas);else if(screen==HARVEST)field.frame(canvas);else {
            if(!stepped){hudAt=System.nanoTime();hudSeconds+=step();}
            float dt=Math.min(.1f,hudSeconds);hudSeconds=0;
            float mix=1-(float)Math.exp(-dt*9);cameraX+=(activity.engine.x*TILE-cameraX)*mix;cameraY+=(activity.engine.y*TILE-cameraY)*mix;
            if(activity.checkGameOver()){invalidate();}
            else{
                if(activity.engine.combat.downed>=0)activity.settleHunt();
                drawScene(canvas,dt);
                canvas.clipRect(0,0,logicalWidth,logicalHeight);
                if(screen!=WORLD)photo.on=false;
                if(photo.on)photo.draw(canvas);
                else if(!curtain.painting()){
                    drawHUD(canvas,activity.paused||curtain.up()?0:dt);
                    hud.flights(canvas,flights,sceneryTime,logicalWidth*.5f,logicalHeight*(island!=null?.62f:.46f));
                }
                String words=Texts.t(curtain.words());
                if(!words.isEmpty()){
                    p.setTypeface(body);p.setTextSize(20);
                    float half=p.measureText(words)/2+18,low=logicalHeight*.62f;
                    hud.slip(canvas,logicalWidth/2f-half,low-28,logicalWidth/2f+half,low+12,18,240);
                    centered(canvas,words,logicalWidth/2f,low,20,Paper.INK);
                }
                float kept=activity.daySave.shown();
                if(kept>0&&!photo.on){
                    String word=Texts.t("Mentve");
                    p.setTypeface(body);p.setTextSize(19);
                    float half=p.measureText(word)/2,low=logicalHeight-34;
                    box(canvas,logicalWidth/2f-half-16,low-24,logicalWidth/2f+half+16,low+10,16,(int)(kept*0xb4)<<24|0x102e2e);
                    text(canvas,word,logicalWidth/2f-half,low,19,(int)(kept*255)<<24|GOLD&0xffffff);
                }
                if(!stepped)measure();
                if(perf.running&&!activity.paused){
                    if(perf.seconds()>=PerfReport.SECONDS)post(activity.perfReport::finish);
                    box(canvas,12,150,330,196,10,0xcc102e2e);
                    text(canvas,String.format(java.util.Locale.ROOT,"FPS %.1f · p95 %.1f ms · %.0f mp",
                        perf.avgFps(),perf.p95FrameMs(),perf.seconds()),24,180,20,GOLD);
                }
            }
        }
        canvas.restore();
        String cover=screen==WORLD?activity.perfReport.cover():"";
        if(!cover.isEmpty()){
            canvas.drawColor(0xf4102e2e);
            centered(canvas,cover,getWidth()/2f,getHeight()/2f,30*scale,GOLD);
        }
        stepped=false;
        if((screen==WORLD||screen==HARVEST&&field.moving())&&drawing())again();
    }
    private final Runnable redraw=this::invalidate;
    /** One step of the game, and the seconds it took. */
    private float step(){
        long now=System.nanoTime();float dt=lastFrame==0?0:Math.min(.1f,(now-lastFrame)/1e9f);lastFrame=now;
        if(!activity.paused&&!activity.perfReport.walking()&&!curtain.up()&&!photo.on){
            float angle=island==null?0:island.yaw();
            boolean autoCamera=island!=null&&activity.autoCamera();
            if(island!=null)island.camera.setAutoFollow(autoCamera);
            if(floatPointer>=0&&joyPointer<0&&System.nanoTime()-floatAt>=FLOAT_HOLD_NANOS)startFloatingStick();
            boolean held=joyPointer>=0;
            float stickX=joyX,stickY=joyY;
            // PC keys steer through the same stick values while no finger holds the stick;
            // Shift pushes the stick past the run ring, exactly like a thumb pushed far out.
            if(joyPointer<0&&pcKeys.active()){
                held=true;keySteering=true;
                stickX=joyX=pcKeys.x();stickY=joyY=pcKeys.y();
                float push=pcKeys.run()?RunButton.FAR+8:76;
                runner.over(stickX*push,stickY*push);
            }else if(keySteering){
                keySteering=false;joyX=joyY=0;runner.stop();
            }
            float inputAngle=course.view(held,stickX,stickY,angle);
            float sin=(float)Math.sin(inputAngle),cos=(float)Math.cos(inputAngle);
            // Only this simulation step counts as travel. Loading, landing and
            // changing maps between frames must not steer the camera.
            boolean inside=room.inside(),still=inside||room.busy();
            float startX=room.atX(),startY=room.atY();
            // Only where a full push would run is there anything to hold back.
            GameEngine walker=activity.engine;
            boolean sprints=!inside&&!walker.afloat()&&!walker.indoors()&&walker.energy>0;
            float share=sprints?runner.share((float)Math.hypot(stickX,stickY)):1;
            float wayX=(stickX*cos+stickY*sin)*share,wayY=(stickY*cos-stickX*sin)*share;
            // The engine holds on to a run a little under the full push: pulling back off the button ends it here.
            if(held&&!runner.running())walker.sprint=false;
            if(activity.engine.visit)activity.visit.keep();
            float[] tour=activity.spotTour.steer();
            if(tour!=null){wayX=tour[0];wayY=tour[1];}
            activity.engine.update(dt,still?0:wayX,still?0:wayY);
            GameEngine e=activity.engine;
            if(runner.frame(dt,held&&tour==null&&!still&&e.walking&&e.energy>0&&!e.afloat()&&!e.indoors()))activity.feedback();
            if(activity.engine.sit.tick(dt))activity.rested();
            reactions.tick(activity.engine,dt);
            talk.tick(activity.engine,dt);
            boolean stays=room.tick(dt,wayX,wayY)==inside;
            travelX=stays?room.atX()-startX:0;
            travelY=stays?room.atY()-startY:0;
            if(island!=null&&activity.engine.combat.drawing)fight.look(island.camera,dt);
            else if(island!=null&&activity.twoHanded())island.camera.chase(travelX,travelY,dt,held);
            else if(island!=null)island.camera.follow(travelX,travelY,dt);
            sceneryTime+=dt;
            if(activity.quickSaves())saveSeconds+=dt;
            if(saveSeconds>20){activity.save();saveSeconds=0;}
            activity.daySave.tick(dt);
        }
        return dt;
    }

    // With the native picture on a surface of its own the game goes on without a drawing of the window.
    // The HUD covers the whole screen, and the chip and the main thread had to put it together up to
    // twice for every picture: now it lies still over them until something on it moves.
    private static final long HUD_NANOS=21_000_000,HUD_REST_NANOS=100_000_000,TOUCH_NANOS=400_000_000;
    private final Runnable going=this::goOn;
    private boolean stepped;
    private float hudSeconds;
    private long hudAt,fingerAt,movedAt;
    private int hudMark;
    private boolean hudStale;
    /** After so long without a finger, a step or a turn he only looks around. */
    private static final long CALM_NANOS=4_000_000_000L;
    private boolean apart(){return screen==WORLD&&!activity.paused&&!curtain.up()&&!photo.on&&island!=null&&island.alone()&&getWidth()>0;}
    /** The time has come for the next picture. */
    void nextPicture(){
        if(!apart()){postInvalidateOnAnimation();return;}
        removeCallbacks(going);
        postOnAnimation(going);
    }
    private void goOn(){
        if(!apart()||activity.checkGameOver()){invalidate();return;}
        long now=System.nanoTime();
        // Back from a panel, a pause or another view.
        if(lastFrame==0||screen!=WORLD)movedAt=now;
        hudSeconds+=step();
        if(hudMoves(now)){movedAt=now;hudStale=true;}
        if(island!=null)island.calm(now-movedAt>CALM_NANOS&&!perf.running&&!activity.perfReport.holds()&&!activity.spotTour.on());
        if(island!=null)island.draw(activity.engine,getHeight()/scale/TILE);
        measure();
        // What changes slowly, the clock or a meter, comes with the next of ten a second.
        if(now-hudAt>=(activity.perfReport.unpaced()?5:1)*HUD_REST_NANOS||now-hudAt>=HUD_NANOS&&hudStale){hudAt=now;hudStale=false;stepped=true;invalidate();}
        again();
    }
    private boolean hudMoves(long now){
        GameEngine e=activity.engine;
        int mark=Math.round((island==null?0:island.yaw())*100);
        mark=mark*31+Math.round(e.x*20);
        mark=mark*31+Math.round(e.y*20);
        mark=mark*31+e.noticeRevision;
        boolean moved=mark!=hudMark;
        hudMark=mark;
        return moved||joyPointer>=0||now-fingerAt<TOUCH_NANOS||activity.daySave.shown()>0||e.combat.drawing
            ||room.busy()||e.deed.kind!=Deed.NONE||e.combat.threat(3.2f)>=0||flights.busy(sceneryTime);
    }
    private void again(){
        removeCallbacks(redraw);
        // Redrawing the HUD faster than the island under it only keeps the graphics chip busy.
        if(island!=null&&island.pacing())postDelayed(redraw,120);
        else nextPicture();
    }
    /** The island in either view, with the night over it. */
    void drawScene(Canvas canvas,float dt){
        // Keep the playable native view until the first local WebGL frame.
        if(island==null)standby.tick(activity.engine,System.nanoTime()/1000000);
        else if(!stepped)island.draw(activity.engine,getHeight()/scale/TILE);
        boolean flat=!curtain.up()&&(island==null||island.overheadAlpha()==255);
        float sceneW=getWidth()/scale,sceneH=getHeight()/scale,closer=field.closer(island==null,dt);
        if(room.inside()&&flat){
            canvas.save();
            canvas.translate(worldLeft(),worldTop());
            room.draw(canvas,sceneW,sceneH,sceneryTime);
            canvas.restore();
            room.shade(canvas);
            return;
        }
        canvas.save();
        canvas.scale(closer,closer,worldLeft()+sceneW/2,worldTop()+sceneH*.49f);
        if(!room.inside()||curtain.up())drawBackdrop(canvas);
        if(!room.inside()&&!curtain.painted())night.draw(canvas,activity.engine,flat?worldX()+activity.engine.x*TILE:worldLeft()+sceneW/2,
            flat?worldY()+activity.engine.y*TILE-30:worldTop()+sceneH*.58f,flat?TILE*8.5f:(float)Math.hypot(sceneW,sceneH)*.5f,dt);
        if(flat&&!room.inside())sky.draw(canvas,activity.engine,worldLeft(),worldTop(),sceneW,sceneH);
        canvas.restore();
        room.shade(canvas);
    }
    /** Glides to a point of the map, for the minigames between him and his target. */
    void lookAt(float x,float y,float dt){
        float mix=1-(float)Math.exp(-dt*6);
        cameraX+=(x*TILE-cameraX)*mix;cameraY+=(y*TILE-cameraY)*mix;
    }
    float statusBottom(){return statusBounds.bottom;}
    /** Below whatever stands under the status panel. */
    float fightPlateTop(){
        if(landscape())return 18;
        return Math.max(statusBounds.bottom,Math.max(noticeBounds.bottom,guide.bounds.bottom))+14;
    }
    float width(){return logicalWidth;}
    float height(){return logicalHeight;}
    /** The 2D world, as far as it still covers the 3D view behind this one. */
    void drawBackdrop(Canvas c){
        int alpha=island==null?255:island.overheadAlpha();
        if(curtain.up()){
            if(alpha==0)curtain.drop();
            else curtain.draw(c,worldLeft(),worldTop(),getWidth()/scale,getHeight()/scale,alpha);
            return;
        }
        if(alpha==255)drawWorld(c);
        else if(alpha>0){
            int layer=c.saveLayerAlpha(null,alpha);
            drawWorld(c);
            c.restoreToCount(layer);
        }
    }
    void drawDeath(Canvas c){
        drawBackdrop(c);box(c,0,0,720,logicalHeight,0,0xe8102425);
        float top=logicalHeight*.28f;
        centered(c,"A KALAND VÉGET ÉRT",360,top,32,GOLD);
        wrapped(c,activity.quickSaves()?"Robinson életereje elfogyott. Visszatérhetsz az utolsó élő mentéshez, vagy új kalandot kezdhetsz."
            :"A tábor és a tároló megmarad. A tarisznya tartalma elvész, ha visszatérsz a táborba.",64,top+62,592,24,WHITE,4);
        String deathNotice=activity.engine.animalDeathNotice();
        if(deathNotice.isEmpty())centered(c,activity.engine.day+". nap · Nincs több életerőd.",360,top+190,19,0xffa6beb3);
        else wrapped(c,deathNotice,64,top+190,592,19,0xffa6beb3,2);
        float first=logicalHeight*.58f;
        boolean newRecovery=!activity.quickSaves()||activity.ads.enabled();
        boolean canRecover=newRecovery||activity.hasCheckpoint();
        box(c,40,first,680,first+76,17,canRecover?GOLD:0xff36524b);
        centered(c,newRecovery?"VISSZA A TÁBORBA":"UTOLSÓ ÉLŐ MENTÉS",360,first+48,23,canRecover?INK:0xff83978e);
        box(c,40,first+94,680,first+170,17,0xff33544b);centered(c,"ÚJ KALAND",360,first+142,23,WHITE);
        box(c,40,first+188,680,first+264,17,0xff193b38);centered(c,"FŐMENÜ",360,first+236,23,WHITE);
    }
    private void drawWorld(Canvas c){
        GameEngine e=activity.engine;
        float ox=worldX(),oy=worldY();
        float x0=worldLeft()-ox,y0=worldTop()-oy;
        float x1=x0+getWidth()/scale;
        float y1=y0+getHeight()/scale;
        int mapSize=e.mapSize();
        // The main island has deep sea on its entire rim. Keep both the base
        // colour and the repeating water texture in the same world coordinates.
        int ocean=e.inIsland()?6:5;
        c.drawColor(MapImages.PALETTE[ocean]);
        int left=Math.max(0,(int)Math.floor(x0/TILE)),right=Math.min(mapSize-1,(int)Math.ceil(x1/TILE));
        int top=Math.max(0,(int)Math.floor(y0/TILE)-3),bottom=Math.min(mapSize-1,(int)Math.ceil(y1/TILE)+3);
        p.setColor(Color.WHITE);p.setShader(null);
        // Bilinear color-map boundaries plus faded, world-aligned detail textures:
        // no giant full-resolution island bitmap and no hard checkerboard seams.
        c.save();c.translate(ox,oy);
        dest.set(0,0,mapSize*TILE,mapSize*TILE);
        if(x0<0||y0<0||x1>dest.right||y1>dest.bottom){
            c.save();
            c.clipOutRect(dest);
            c.drawRect(x0,y0,x1,y1,terrainPaints[ocean]);
            c.restore();
        }
        c.drawBitmap(maps.current(e),null,dest,p);
        boolean lowTide=e.coveLowTide();
        for(int yy=top;yy<=bottom;yy++)for(int xx=left;xx<=right;xx++){
            int cell=(e.inCove()?DriftwoodCove.terrainArt(xx,yy,lowTide):e.mapTile(GameData.TERRAIN,xx,yy))&15; // reef tiles come from QuietReef data
            c.drawRect(xx*TILE,yy*TILE,(xx+1)*TILE,(yy+1)*TILE,terrainPaints[cell]);
        }
        if(e.inIsland())bridges.draw(c);
        c.restore();
        if(placement!=null)placement.drawSites(c,p,ox,oy,TILE,sceneryTime);
        trail.world(c,e,ox,oy,TILE,sceneryTime);
        // A single Y-ordered pass draws only visible tiles and the player.
        boolean playerDrawn=false;
        int foe=screen==HARVEST||e.isDead()?-1:fight.focus();
        float foeX=foe<0?0:ox+e.visibleX(foe)*TILE,foeY=foe<0?0:oy+(e.visibleY(foe)+.5f)*TILE;
        for(int yy=top;yy<=bottom;yy++){
            if(!playerDrawn&&yy+1>e.y){drawPlayer(c,ox,oy);playerDrawn=true;}
            for(int xx=Math.max(0,left-3);xx<=Math.min(mapSize-1,right+3);xx++){
                int i=yy*180+xx;float px=ox+(xx+.5f)*TILE,py=oy+(yy+1)*TILE;
                int decoration=e.mapTile(GameData.DECOR,xx,yy);
                if(decoration>0){boolean palm=RoomWorld.palm(decoration);
                    int cell=RoomWorld.cell(decoration);
                    float size=RoomWorld.size(decoration);
                    float height=size*(palm?1.2f:1),heroX=ox+e.x*TILE,heroY=oy+e.y*TILE+4;
                    boolean coversPlayer=size>=100&&py>heroY&&py-height<heroY-24&&Math.abs(px-heroX)<size*.44f;
                    // Nor may it hide the animal of a fight.
                    coversPlayer|=foe>=0&&size>=100&&py>foeY&&py-height<foeY-12&&Math.abs(px-foeX)<size*.44f;
                    sprite(c,objects,cell,px,py,size,height,coversPlayer&&!field.aimedPalm(i)?90:255);
                }
                int rock=e.mapTile(GameData.ROCKS,xx,yy);
                int id=e.objectAt(i);
                if(rock>0&&rock<50&&e.boulder(xx,yy)&&(!e.inIsland()||!IslandTrail.hasFootbridge(xx,yy))
                    &&decoration==0&&id<0)sprite(c,objects,1,px,py,65,60);
                finds.onTile(c,e.finds,i,px,py);
                if(e.inIsland())homestead(c,e.homestead,i,px,py);
                nova.onTile(c,e,i,px,py,TILE,sceneryTime);
                if(id>=0){
                    int origin=e.wildlifeStepOrigin(i);
                    if(origin!=i){
                        px=ox+e.visibleX(i)*TILE;
                        py=oy+(e.visibleY(i)+.5f)*TILE;
                    }
                    float size=sizeFor(id)*(1+.09f*e.wary.alert(i)); // It stretches its neck.
                    if(e.selected==i){
                        float radius=Math.min(25,size*.48f);
                        float markerY=id==84?ItemArt.brokenRaftWaterline(py,size):py;
                        p.setColor(0x88fff0b7);c.drawOval(px-radius,markerY-radius*.68f,px+radius,markerY+4,p);
                    }
                    if(origin!=i&&id!=GameEngine.SHARK_ITEM){
                        float t=1-e.stepLeft(i);
                        float stride=(float)Math.sin(t*Math.PI*4);
                        boolean slithering=id==48||id==49;
                        c.save();
                        c.translate(slithering?stride*3:0,slithering?0:-Math.abs(stride)*size*.055f);
                        c.rotate(stride*(slithering?5:3),px,py);
                        itemArt.draw(c,id,px,py,size,size);
                        c.restore();
                    }else if(id==GameEngine.CAMPFIRE_ITEM){
                        drawCampfire(c,px,py,size);
                        if(deeds!=null)deeds.overFire(c,e,i,px,py);
                    }else itemArt.draw(c,id,px,py,size,size);
                    if(e.inIsland()&&i==e.homestead.hut.tile()&&(e.homestead.hut.things()>0||e.homestead.hut.closed()))seaArt.place(c,13,e.homestead.hut.things(),e.homestead.hut.look(),px,py,sceneryTime);
                    if(id==17||id==18||id==84||id==76||e.inCove()&&id==12){String name=Texts.t(activity.data.items[id].name);p.setTypeface(body);p.setTextSize(17);float half=p.measureText(name)/2+14;
                        float labelBottom=py-(id==84?size*.73f:size);
                        hud.slip(c,px-half,labelBottom-31,px+half,labelBottom-1,10,235);centered(c,name,px,labelBottom-10,17,Paper.INK);}
                }
                if(!e.inReef()&&!e.inFog()&&i==e.passageTile())drawBuoy(c,px,py);
            }
            if(placement!=null&&placement.tile()/180==yy)placement.drawPreview(c,itemArt,ox,oy,TILE,sizeFor(placement.item),sceneryTime);
        }
        if(!playerDrawn)drawPlayer(c,ox,oy);
        if(screen==HARVEST)field.world(c,ox,oy);else fight.world(c,ox,oy);
        if(!e.route.isEmpty()){
            int target=e.route.peekLast();float px=ox+(target%180+.5f)*TILE,py=oy+(target/180+.5f)*TILE;
            p.setColor(0x88fff0b7);c.drawOval(px-16,py-8,px+16,py+4,p);
            itemArt.draw(c,17,px,py+4,52,52);
        }
    }
    private final Shader firelight=new RadialGradient(0,0,1,0xafffa143,0x00ff8420,Shader.TileMode.CLAMP);
    private final Shader smoke=new RadialGradient(0,0,1,new int[]{0xffd6d0ca,0xbecbc5c0,0x00b8b2ae},new float[]{0,.5f,1},Shader.TileMode.CLAMP);
    private final Shader warmSmoke=new RadialGradient(0,0,1,new int[]{0xffe0b896,0xbecdb09a,0x00b8a294},new float[]{0,.5f,1},Shader.TileMode.CLAMP);
    private void drawCampfire(Canvas c,float x,float y,float size){
        float pulse=(float)Math.sin(sceneryTime*8)+.5f*(float)Math.sin(sceneryTime*13);
        c.save();c.translate(x,y-size*.22f);c.scale(size*(.88f+.04f*pulse),size*.52f);
        p.setColor(Color.WHITE);p.setShader(firelight);c.drawCircle(0,0,1,p);p.setShader(null);c.restore();
        itemArt.draw(c,GameEngine.CAMPFIRE_ITEM,x,y,size,size*(1+.024f*pulse));
        for(int i=0;i<6;i++){
            float t=(sceneryTime*(.63f+.05f*i)+.37f*i)%1;
            p.setColor(0xffffcd68);p.setAlpha((int)(220*(1-t)));
            c.drawCircle(x+size*(.14f*(float)Math.sin(i*7+t*4)+.12f*t),y-size*(.38f+.74f*t),2.6f-t,p);
        }
        // Its smoke: soft lumps that rise, drift off and grow thin. The low ones still have the glow of the fire on them.
        for(int i=0;i<7;i++){
            float t=(sceneryTime*.17f+i/7f)%1,thin=Math.min(1,t/.12f)*(1-t)*(1-t*.4f);
            float sx=x+size*(.50f*t*(float)Math.sqrt(t)+.05f*(float)Math.sin(5*t+i*2.4f)),sy=y-size*(.62f+1.55f*t),r=size*(.14f+.32f*t);
            for(int k=0;k<2;k++){
                c.save();c.translate(sx+(k==0?-.22f:.34f)*r*(i%2==0?1:-1),sy-(k==0?0:.30f)*r);c.rotate(i*70);c.scale(r*(k==0?1.15f:.8f),r*(k==0?.95f:.8f));
                p.setColor(Color.WHITE);p.setAlpha((int)((k==0?165:135)*thin));p.setShader(t<.2f&&k==0?warmSmoke:smoke);c.drawCircle(0,0,1,p);c.restore();
            }
        }
        p.setShader(null);
        p.setAlpha(255);
    }

    private void drawBuoy(Canvas canvas,float x,float y){
        p.setColor(0x55374248);canvas.drawOval(x-18,y-12,x+18,y+1,p);
        p.setColor(BUOY);canvas.drawOval(x-12,y-17,x+12,y-6,p);
        p.setColor(DECK_EDGE);p.setStrokeWidth(4);canvas.drawLine(x,y-12,x,y-42,p);
        p.setColor(BUOY);canvas.drawRect(x,y-42,x+15,y-33,p);
    }
    /** The perch, Friday's things, the pen (from the middle of its south side) and the beds. */
    private void homestead(Canvas c,Homestead home,int tile,float x,float y){
        if(tile==Homestead.PERCH_TILE&&!home.tame())homestead.place(c,1,home.trust(),0,x,y,sceneryTime);
        if(home.pen()>=0&&tile==home.pen()+181)homestead.place(c,2,home.goats(),home.milked()?1:0,x,y,sceneryTime);
        Friday story=home.friday;
        if(story.step()>Friday.NONE){
            boolean dark=activity.engine.exposure.dark();
            if(tile==story.shore()&&story.step()<=Friday.TRAIL)friday.place(c,4,Friday.towards(tile,story.camp()),0,x,y,sceneryTime);
            if(tile==story.shore()&&story.step()==Friday.BONFIRE)friday.place(c,7,dark?1:0,0,x,y,sceneryTime);
            if(tile==story.camp())friday.place(c,5,story.campStage(),0,x,y,sceneryTime);
            if(tile==story.tile())friday.place(c,6,story.friend()?1:0,story.hasNews()?1:0,x,y,sceneryTime);
        }
        SeaLife sea=home.sea;
        if(tile==sea.turtle())seaArt.place(c,8,sea.toWater(tile)+4&7,0,x,y,sceneryTime);
        if(tile==sea.nest())seaArt.place(c,9,sea.hatching()?1:0,sea.toWater(tile),x,y,sceneryTime);
        if(tile==sea.bottle())seaArt.place(c,10,0,0,x,y,sceneryTime);
        if(tile==home.washed.tile()){
            if(washedView==null)washedView=new WashedView(itemArt);
            washedView.draw(c,home.washed.kind(),x,y);
        }
        if(home.canoe.lies()&&tile==home.canoe.oar())seaArt.place(c,11,0,0,x,y,sceneryTime);
        if(home.canoe.stands()&&tile==home.canoe.hull())seaArt.place(c,12,home.canoe.step()>=Canoe.MENDED?1:0,sea.toWater(tile),x,y,sceneryTime);
        int bed=tile-home.garden();
        if(home.garden()>=0&&bed>=0&&bed<Homestead.BEDS)homestead.place(c,3,home.crop(bed),home.stage(bed)+(home.wet(bed)?4:0),x,y,sceneryTime);
    }
    private int around;
    private WashedView washedView;
    private DeedView deeds;
    void drawPlayer(Canvas c,float ox,float oy){
        GameEngine e=activity.engine;
        float px=ox+e.x*TILE,py=oy+e.y*TILE;
        if(e.afloat()){
            float size=sizeFor(GameEngine.RAFT_ITEM);
            itemArt.draw(c,e.raftArt(),px,py+4+size*.2f,size,size);
            SeaLife sea=e.homestead.sea;
            if(sea.company()!=0)around=sea.company();
            if(sea.shown>0)seaArt.company(c,around,sea.shown,px,py,sceneryTime);
            if(e.homestead.canoe.rides())seaArt.mate(c,px,py+4,sceneryTime);
        }
        night.pool(c,e,px,py,TILE,sceneryTime);
        boolean away=e.playerFacing()>=5&&e.playerFacing()<=7;
        if(away)night.held(c,e,itemArt,px,py,sceneryTime);
        if(deeds==null)deeds=new DeedView(this,itemArt);
        if(!deeds.begin(c,e,ox,oy,px,py+4))playerArt.walk(c,e,px,py+4);
        if(!away)night.held(c,e,itemArt,px,py,sceneryTime);
        deeds.end(c,e,ox,oy,px,py+4);
        if(e.homestead.tame()&&!e.isDead())homestead.parrot(c,px,py+4,sceneryTime,e.homestead.alarmed(),(float)e.homestead.alarm());
    }
    static float sizeFor(int id){
        if(id==76)return 94;
        if(id==0||id>=24&&id<=28)return 38; // Fruit and small crops.
        if(id>=30&&id<=33)return 30; // Mushrooms.
        if(id>=64&&id<=75||id==90)return 39; // Shells, eggs and other small finds.
        if(id==1)return 43;
        if(id==15||id==85)return 110; // Beds: about hero-length, not default item size.
        if(id==29||id>=77&&id<=80||id==82||id==86||id==89||id==96||id==97||id==34||id==117||id==88)return 82; // Camp structures incl. spit, looms, pottery wheel.
        if(id==18||id==19)return 285;if(id==9||id==10)return 195;if(id==17)return 122;if(id==38)return 145;
        if(id==GameEngine.RAFT_ITEM||id==ExpansionCatalog.SAIL_RAFT)return 123;
        if(id==ExpansionCatalog.SHELTER)return 195;
        if(id==ExpansionCatalog.RAIN_COLLECTOR||id==ExpansionCatalog.DRYING_RACK||id==ExpansionCatalog.BIG_CHEST||id==ExpansionCatalog.HAMMOCK||id==ExpansionCatalog.FISH_TRAP||id==ExpansionCatalog.SALT_PAN)return 110;
        if(id==ExpansionCatalog.TREASURE)return 86;
        if(id>=ExpansionCatalog.FIRST_ID)return 52;
        if(id==84||id==93)return 150;if(id==6)return 115;if(id==16)return 120;
        // Related things also differ in size: loose stones and the blocking
        // rock, log and giant log, the birds and the two snakes.
        if(id==3)return 40;if(id==21)return 96;if(id==11)return 78;
        if(id==12)return 56;if(id==54)return 94;
        if(id==48)return 56;if(id==49)return 78;
        if(id==51)return 60;if(id==52)return 54;if(id==53)return 78;if(id==62)return 58;if(id==63)return 66;
        // Levi: at 86 the grey fish read as a shark next to the hero
        // (drawn 106 tall). Ordinary fish stay clearly smaller than the
        // hero and shorter-bodied (native/scripts/reshape_fish_atlas.py);
        // the shark stays the big one without dwarfing him.
        if(id==55)return 94; // Shark: big, but not giant beside the hero.
        if(id==2||id==40)return 68; // Grey and brown fish.
        if(id==56||id==57||id==59)return 64; // Blue, yellow, gold fish.
        if(id>=40&&id<=63)return 64;return 58;
    }
    void drawHUD(Canvas c,float dt){
        GameEngine e=activity.engine;

        String zone=SaveSummary.area(e);
        String time=e.day+". nap  ·  "+String.format(Locale.ROOT,"%02d:%02d",(int)e.hour,(int)((e.hour%1)*60));
        boolean wide=landscape();
        String warning=e.survivalWarning();
        // Keep the sightline and touch targets down the centre of the screen clear.
        float width=wide?Math.min(440,logicalWidth*.44f):320;
        float inner=width-32;
        p.setTypeface(body);p.setTextSize(20);
        float clockX=width-p.measureText(Texts.t(time));
        p.setTextSize(17);
        float zoneWidth=p.measureText(Texts.t(zone));
        boolean split=!wide&&zoneWidth*.86f>clockX-42;
        float barY=84+24+(split?24:0);
        float bottom=barY+22;
        if(!warning.isEmpty())bottom+=24*lineCount(warning,inner,18);
        hud.statusPanel(c,width,bottom);
        text(c,zone,32,45,split?17:Math.min(17,17*(clockX-42)/zoneWidth),Paper.INK);
        text(c,time,split?32:clockX,split?69:45,20,Paper.INK);
        String sky=Texts.t(e.inCove()?DriftwoodCove.tideStatus(e.hour)+" · "+e.exposure.status():e.exposure.status());
        p.setTextSize(17);
        text(c,sky,32,barY-39,Math.min(17,17*inner/p.measureText(sky)),e.exposure.cold()?Paper.BAD:e.inCove()&&e.coveLowTide()?Paper.AMBER:Paper.WATER);
        c.save();c.translate(controlsLeft(),0);
        if(screen==WORLD)hud.cameraControls(c);
        boolean overhead=island==null||island.camera.returning();
        boolean loading=island!=null&&!island.shows()&&!curtain.up();
        if(screen==WORLD)centered(c,overhead?"3D":"2D",572,loading?63:67,25,Paper.INK);
        if(screen==WORLD&&loading)hud.loading(c,sceneryTime);
        c.restore();
        String[] labels={"ÉLET","ÉLELEM","VÍZ","ERŐ"};float[] values={e.health,e.food,e.water,e.energy};int[] colors={0xffdd8c75,0xffd9b76b,0xff70c6d1,0xff9ab988};
        for(int i=0;i<4;i++){
            float stride=(inner+12)/4;
            float x=32+i*stride,w=stride-12;
            text(c,labels[i],x,barY-10,wide?16:15,Paper.INK);
            hud.meter(c,x,barY,w,values[i],colors[i]);
        }
        if(!warning.isEmpty())wrapped(c,warning,32,barY+33,inner,18,Paper.BAD,3);
        statusBounds.set(0,0,16+width,bottom);
        extras.clear();
        if(screen==HARVEST)return;
        extras.look(activity,sceneryTime);
        bottom+=extras.slip(c,16,bottom+8,width);
        if(noticeOwner!=e||shownNoticeRevision!=e.noticeRevision){
            noticeOwner=e;
            shownNoticeRevision=e.noticeRevision;
            noticeSeconds=e.notice==null?0:Math.min(12,5+e.notice.length()/20f);
        }
        noticeSeconds=Math.max(0,noticeSeconds-dt);
        noticeBounds.setEmpty();
        float room=controlsLeft()+513-width-28;
        boolean beside=wide&&room>=300;
        guide.draw(c,e,e.firstDay.shown(),activity.twoHanded(),beside?28+width:16,beside?14:bottom+8,
            beside?Math.min(430,room):width,island==null?0:island.yaw(),dt);
        if(e.firstDay.finished){e.firstDay.finished=false;activity.firstDayDone();}
        if(!beside&&!guide.bounds.isEmpty())bottom=guide.bounds.bottom;
        if(noticeSeconds>0&&e.notice!=null&&!e.notice.isEmpty()){
            float size=19,top=bottom+8,left=16;
            int lines=Math.min(wide?6:9,lineCount(e.notice,inner,size));
            noticeBounds.set(left,top,left+width,top+12+lines*(size+6));
            hud.slip(c,left,top,left+width,noticeBounds.bottom,13,238);
            wrapped(c,e.notice,left+16,top+23,inner,size,Paper.INK,lines);
        }
        hud.minimap(c,e,painted.current(e));
        flights.look(e,sceneryTime,e.deed.touch());
        hud.menu(c,flights.bump(sceneryTime));
        if(screen==WORLD&&placement==null)extras.eat(c,itemArt,hud.eatX(),hud.eatY());
        updateWorldActions();
        hud.cave=this.room.cavern();
        fight.hud(c);
        boolean moving=joyPointer>=0 && (joyX!=0 || joyY!=0) && e.walking;
        if(activity.twoHanded()){
            thumbs.draw(c,moving?travelX:0,moving?travelY:0,island==null?0:island.yaw());
            return;
        }
        for(int i=0;i<Math.min(2,worldActions.size());i++){
            WorldAction action=worldActions.get(i);
            if(i>0&&action.tool()!=HarvestGame.BOW)continue;
            String name=targetName(action);
            if(name==null)continue;
            float cx=worldActionMenu.actionLeft(i)+worldActionMenu.actionWidth()/2,base=worldActionMenu.actionTop(worldActions.size()-1)-6;
            p.setTypeface(body);p.setTextSize(20);
            float half=Math.min(worldActionMenu.actionWidth()/2,Math.max(44,p.measureText(name)/2+18));
            hud.slip(c,cx-half,base-32,cx+half,base,16,240);
            centered(c,name,cx,base-9,Math.min(20,(half*2-12)*20/p.measureText(name)),Paper.INK);
        }
        // Joystick uses its own pointer; a second finger can press the action button.
        // The stick floats: it shows where the finger landed and is gone when the finger lifts (keys show it at home).
        if(joyPointer>=0||keySteering){
            float homeX=joyPointer>=0?joyOriginX:logicalWidth*.25f,homeY=joyPointer>=0?joyOriginY:stickY();
            hud.joystick(c,homeX,homeY,joyX,joyY,moving?travelX:0,moving?travelY:0,island==null?0:island.yaw(),e.running());
            hud.runButton(c,runner,homeX,homeY,logicalHeight,sceneryTime);
        }
        for(int i=0;i<worldActions.size();i++){
            WorldAction action=worldActions.get(i);
            float left=worldActionMenu.actionLeft(i),top=worldActionMenu.actionTop(i);
            float widthAction=worldActionMenu.actionWidth();
            hud.action(c,left,top,widthAction,ACTION_HEIGHT,action.label());
            p.setTypeface(body);p.setTextSize(22);
            // Reserve the entire icon circle and an inset at the rounded right edge.
            float labelLeft=left+ACTION_HEIGHT, labelRight=left+widthAction-12;
            float font=Math.min(22,22*(labelRight-labelLeft)/p.measureText(Texts.t(action.label())));
            centered(c,action.label(),(labelLeft+labelRight)/2,top+32+font*.33f,font,Paper.INK);
        }
    }

    String targetName(WorldAction action){
        return worldActionMenu.targetName(action);
    }
    void updateWorldActions(){
        worldActionMenu.updateWorldActions();
    }
    void releaseAction(WorldAction action){
        worldActionMenu.releaseAction(action);
    }
    private int lineCount(String text,float width,float size){
        return wrapped(null,text,0,0,width,size,WHITE,Integer.MAX_VALUE);
    }
    int wrapped(Canvas c,String text,float x,float y,float width,float size,int color,int maxLines){text=Texts.t(text);
        p.setTypeface(body);p.setTextSize(size);String line="";int lines=0;
        for(String word:text.split(" ")){
            String candidate=line.isEmpty()?word:line+" "+word;
            if(p.measureText(candidate)>width&&!line.isEmpty()){
                if(c!=null)text(c,line,x,y,size,color);
                y+=size+6;lines++;line=word;
                if(lines>=maxLines)return lines;
            }else line=candidate;
        }
        if(c!=null)text(c,line,x,y,size,color);
        return lines+1;
    }
    void openMap(int focus){
        islandMap.openMap(focus);
    }
    void closeMap(){
        islandMap.closeMap();
    }
    /** A finished minigame is settled when the game goes to the background. */
    boolean saveFinishedHarvestOnPause(){return field.settleOnPause();}
    public void closeHarvest(){field.close();}

    /** The mouse wheel on PC zooms where the fingers pinch: the world camera, or the open map. */
    @Override public boolean onGenericMotionEvent(android.view.MotionEvent event){
        if(event.getAction()==android.view.MotionEvent.ACTION_SCROLL){
            float wheel=event.getAxisValue(android.view.MotionEvent.AXIS_VSCROLL);
            if(wheel!=0){
                float factor=(float)Math.pow(1.18,wheel);
                if(screen==MAP){islandMap.wheelZoom(touchX(event.getX()),touchY(event.getY()),factor);return true;}
                if(screen==WORLD){setZoom(zoom()*factor);return true;}
            }
        }
        return super.onGenericMotionEvent(event);
    }

    /** Enter or Space on PC: the same tap as the big action button, hold-based tools included. */
    boolean keyMainAction(){
        if(screen!=WORLD||placement!=null||activity.panels.top()!=null)return false;
        updateWorldActions();
        int main=ThumbControls.main(activity.engine,worldActions);
        if(main<0)return false;
        WorldAction action=worldActions.get(main);
        fight.press(action);
        if(!fight.release())activity.performWorldAction(action);
        return true;
    }

    @Override public boolean onTouchEvent(android.view.MotionEvent event){
        boolean taken=touch(event);
        // A lift that a curtain, a panel or another screen swallowed still ends the walk.
        int action=event.getActionMasked();
        if((action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP)&&event.getPointerId(event.getActionIndex())==joyPointer)releaseFinger(joyPointer);
        return taken;
    }
    private boolean touch(android.view.MotionEvent event){
        int action=event.getActionMasked(),index=event.getActionIndex(),pointer=event.getPointerId(index);
        float x=touchX(event.getX(index)),y=(event.getY(index)-getPaddingTop())/scale;
        if(action==MotionEvent.ACTION_CANCEL){resetInput();return true;}
        fingerAt=movedAt=System.nanoTime();
        if(island!=null)island.calm(false);
        if(activity.perfReport.walking()||!activity.perfReport.cover().isEmpty())return true;
        if(screen==DEAD){
            if(action==MotionEvent.ACTION_UP&&x>=40&&x<=680){float first=logicalHeight*.58f;
                if(y>=first&&y<=first+76){
                    if(!activity.quickSaves()||activity.ads.enabled())activity.chooseDeathRecovery();
                    else if(activity.hasCheckpoint())activity.restoreCheckpoint();
                }
                else if(y>=first+94&&y<=first+170)activity.confirmNewGame();
                else if(y>=first+188&&y<=first+264)activity.returnToTitle();
            }return true;
        }
        if(screen==HARVEST)return field.touch(event,action,index,pointer,x,y);
        if(screen!=WORLD){
            if(action==MotionEvent.ACTION_UP)performClick();
            if(screen==MAP)islandMap.touch(event);
            else if(action==MotionEvent.ACTION_UP){home.tap(x,y);invalidate();}
            return true;
        }
        if(curtain.painting()){
            if(action==MotionEvent.ACTION_UP&&!activity.paused)curtain.tap();
            return true;
        }
        if(activity.paused||pinch.touch(event,action,index,pointer))return true;
        if(photo.on)return photo.touch(event,action,index,pointer);
        if(activity.twoHanded())return thumbs.touch(event,action,index,pointer,x,y);
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            WorldAction landedOn=worldActionMenu.worldActionAt(x,y);
            boolean landedHud=onHud(x,y);
            // The free left half of the world: a finger held or moved there becomes the stick, where it landed.
            boolean floats=joyPointer<0&&floatPointer<0&&x<logicalWidth*.5f&&landedOn==null&&!landedHud;
            if(floats){floatPointer=pointer;floatX=floatLastX=x;floatY=floatLastY=y;floatAt=System.nanoTime();}
            if(tapPointer<0){
                tapPointer=pointer;tapStartX=x;tapStartY=y;pressedAction=landedOn;
                fight.press(pressedAction);
                pressedHud=landedHud;
                looking=island!=null&&island.camera.settled()&&pressedAction==null&&!pressedHud&&!floats;
                if(looking)dragYaw=island.yaw();
            }
        }else if(action==MotionEvent.ACTION_MOVE){
            int j=event.findPointerIndex(joyPointer);if(j>=0)updateJoystick(touchX(event.getX(j)),(event.getY(j)-getPaddingTop())/scale);
            int f=joyPointer<0?event.findPointerIndex(floatPointer):-1;
            if(f>=0){
                floatLastX=touchX(event.getX(f));floatLastY=(event.getY(f)-getPaddingTop())/scale;
                if(Math.hypot(floatLastX-floatX,floatLastY-floatY)>FLOAT_MOVE)startFloatingStick();
            }
            int t=event.findPointerIndex(tapPointer);
            if(t>=0&&looking&&island!=null){
                float dx=touchX(event.getX(t))-tapStartX;
                if(Math.abs(dx)>=40)island.camera.drag(dragYaw,dx);
            }
        }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
            if(pointer==joyPointer){
                runner.stop();
                joyPointer=-1;joyX=joyY=0;
            }
            if(pointer==floatPointer)floatPointer=-1;
            if(pointer==tapPointer){
                tapPointer=-1;
                WorldAction pressed=pressedAction;
                pressedAction=null;
                if(fight.release())pressed=null;
                else if(Math.hypot(x-tapStartX,y-tapStartY)<40){
                    performClick();
                    WorldAction current=worldActionMenu.worldActionAt(x,y);
                    if(pressed!=null&&pressed.equals(current))activity.performWorldAction(pressed);
                    else if(pressed==null&&current==null&&pressedHud==onHud(x,y))tap(x,y);
                }
            }
        }
        touched();return true;
    }
    /** While the 3D view sets the pace its next picture shows the touch as well. A finger on the
     *  stick reports up to 120 times a second, and each report would put the whole screen together again. */
    void touched(){
        boolean drawnAnyway=(screen==WORLD||screen==HARVEST&&field.moving())&&!activity.paused&&island!=null&&island.drives();
        if(!drawnAnyway)invalidate();
    }
    /** The finger that landed on the free world becomes the stick: its middle is where it landed, and it is no tap or look. */
    private void startFloatingStick(){
        if(floatPointer<0||joyPointer>=0)return;
        joyPointer=floatPointer;joyOriginX=floatX;joyOriginY=floatY;
        if(tapPointer==floatPointer){tapPointer=-1;pressedAction=null;looking=false;}
        floatPointer=-1;
        runner.stop();
        updateJoystick(floatLastX,floatLastY);
    }
    private void updateJoystick(float x,float y){float dx=x-joyOriginX,dy=y-joyOriginY,len=(float)Math.hypot(dx,dy);
        runner.over(dx,dy);
        float divisor=Math.max(58,len);joyX=dx/divisor;joyY=dy/divisor;}
    void tap(float x,float y){
        GameEngine e=activity.engine;
        runner.stop();
        if(hud.mapHit(x,y)){placement=null;openMap(-1);return;}
        if(extras.eat.contains(x,y)){activity.inventoryPanels.eatSomething();extras.forget();return;}
        if(extras.slip.contains(x,y)){placement=null;e.stop();activity.crafting();return;}
        int tab=hud.tab(x,y);
        if(tab>=0){
            placement=null;
            e.stop();
            if(tab==0)activity.inventory();
            else if(tab==1)activity.crafting();
            else activity.journal();
            return;
        }
        float local=x-controlsLeft();
        if(onControls(x,y)){
            if(local>620&&local<720)activity.pauseMenu();
            else if(local>=525&&local<=620)toggleIsland();
            return;
        }
        if(guide.bounds.contains(x,y)){
            FirstDay.Step step=e.firstDay.shown();
            if(guide.onClose(x,y))activity.leaveFirstDay();
            else if(step!=null&&step.target()>=0)openMap(step.target());
            return;
        }
        if(statusBounds.contains(x,y)||noticeBounds.contains(x,y)){
            noticeSeconds=noticeSeconds>0?0:12;
            return;
        }
        if(e.afloat()||room.inside())return;
        if(island!=null&&island.shows()){
            island.pick((getPaddingLeft()+x*scale)/getWidth(),(getPaddingTop()+y*scale)/getHeight(),this::navigateTo);
            return;
        }
        float ox=worldX(),oy=worldY();int tx=(int)Math.floor((x-ox)/TILE),ty=(int)Math.floor((y-oy)/TILE);
        if(tx<0||tx>=e.mapSize()||ty<0||ty>=e.mapSize())return;
        // The centre of a moving sprite can cross a tile boundary before its feet.
        int target=ty*180+tx;
        double closest=Double.POSITIVE_INFINITY;
        for(int tile:e.wildlifeGlides().keySet()){
            int item=e.objectAt(tile);
            if(item<0)continue;
            float size=sizeFor(item);
            float cx=ox+e.visibleX(tile)*TILE;
            float cy=oy+(e.visibleY(tile)+.5f)*TILE-size/2;
            double distance=Math.hypot(x-cx,y-cy);
            if(distance<Math.min(size*.45f,TILE*.55f)&&distance<closest){
                target=tile;
                closest=distance;
            }
        }
        navigateTo(target);
    }
    private void navigateTo(int target){
        if(placement!=null){placement.tap(target);return;}
        GameEngine e=activity.engine;
        int tile=e.wildlifeTapTarget(target);
        e.selected=e.objectAt(tile)>=0||e.coconutPalm(tile)?tile:-1;
        e.navigate(tile%180,tile/180);
    }
    @Override public boolean performClick(){super.performClick();activity.feedback();return true;}
}
