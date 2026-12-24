package hu.crusoe.standalone;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.io.*;
import java.util.*;

/** GPU-backed native Android scene renderer. World coordinates are tile units. */
public final class GameView extends View {
    public static final int TITLE=0,WORLD=1,MAP=2,HARVEST=3,DEAD=4;
    static final int INTERACT=-1;
    static final int RAFT=-2;
    static final int SEA_PASSAGE=-3;
    static final int PACK_TENT=-4;
    static final int BAMBOO_TOOL_MAP=-5;
    static final int CAMP_STORAGE=-6;
    static final int COOK=-7;
    static final int STORY=-8;
    record WorldAction(int tool,int target,String label) {}
    private static final float ACTION_HEIGHT=64, ACTION_GAP=10;
    private static final float TILE=48;
    private static final int MAP_LABEL_SIZE=16;
    private static final int INK=0xff102e2e,GOLD=0xffedc37e,WHITE=0xfff6efd9;
    private static final int DECK=0xffa57548, DECK_EDGE=0xff634830;
    private static final int BUOY=0xfff0a565;
    public final GameActivity activity;
    public final ItemArt itemArt;
    public int screen=TITLE;
    public long lastFrame;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect source=new Rect();
    private final RectF dest=new RectF();
    private final Bitmap terrain,objects,title;
    private final MapImages maps;
    private final PlayerArt playerArt;
    private HarvestScenery harvestScenery;
    private HarvestGame shownHarvest;
    private String harvestResult;
    private boolean harvestSaveFailed;
    private final HarvestLayout harvestLayout=new HarvestLayout();
    private int hookPointer=-1;
    private float hookStartX,hookStartY;
    private boolean hookDragged;
    private final Paint[] terrainPaints=new Paint[16];
    private final FootbridgeArt bridges=new FootbridgeArt(TILE);
    private float logicalWidth=720,logicalHeight=1280,scale=1,contentLeft;
    private float cameraX,cameraY,joyX,joyY,joyOriginX,joyOriginY;
    private IslandRenderer island;
    private boolean looking,pressedHud;
    private float dragYaw;
    // Joystick directions stay anchored to the camera angle at touch-down
    // while the automatic follow turns the view, so holding the stick still
    // keeps one world direction instead of spiralling with the camera.
    private float joyYaw,travelX,travelY;

    boolean islandOpen(){return island!=null;}
    boolean islandSending(){return island!=null&&island.sending();}
    void fetchQaMeasure(java.util.function.Consumer<String> done){
        if(island==null)done.accept("");else island.fetchQaMeasure(done);
    }

    // QA-only FPS meter (.qatest package): records real frame times in the
    // world view and shows a small overlay. Never started in release.
    final PerfMeter perf=new PerfMeter();
    private long perfLastFrame;

    void closeIsland(){
        if(island==null)return;
        island.close();
        island=null;
        resetInput();
        centerCamera();
        invalidate();
    }

    void updateCameraSensitivity(int percent){
        if(island!=null)island.camera.setSensitivity(percent);
    }

    /** Új grafikai fokozat: a megnyitott 2,5D nézet ugyanabból a kameraállásból tölt újra. */
    void reloadIsland(){
        if(island==null)return;
        resetInput();
        try{
            island.reload();
        }catch(RuntimeException unavailable){
            closeIsland();
        }
        invalidate();
    }

    private void toggleIsland(){
        if(island!=null){
            if(!island.loaded())closeIsland();
            else {island.camera.reverse();resetInput();}
            return;
        }
        resetInput();
        island=new IslandRenderer(this);
        updateCameraSensitivity(activity.cameraSensitivity());
        try{
            island.open();
        }catch(RuntimeException unavailable){
            closeIsland();
            activity.engine.say("A 2,5D nézet megnyitásához frissítsd az Android WebView-t.");
        }
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        resetInput();
        lastFrame=0;
    }

    private float touchX(float pixel){return (pixel-getPaddingLeft())/scale-contentLeft;}
    private final IslandHud hud;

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
    private float noticeSeconds,sceneryTime;
    private boolean landscape(){return logicalWidth>logicalHeight;}
    private float controlsLeft(){return landscape()?logicalWidth-706:0;}
    private float stickY(){return logicalHeight-(landscape()?116:161);}
    private float worldLeft(){return landscape()?-getPaddingLeft()/scale:0;}
    private float worldTop(){return landscape()?-getPaddingTop()/scale:0;}
    private float worldX(){return worldLeft()+(landscape()?getWidth()/scale:logicalWidth)/2-cameraX;}
    private float worldY(){return worldTop()+(landscape()?getHeight()/scale:logicalHeight)*.49f-cameraY;}
    private boolean onControls(float x,float y){
        return y>=0&&y<100&&x>=controlsLeft()+525;
    }
    boolean onHud(float x,float y){
        return hud.tab(x,y)>=0||hud.mapHit(x,y)||onControls(x,y)||statusBounds.contains(x,y)||noticeBounds.contains(x,y);
    }
    private float menuLeft(){return Math.max(0,logicalWidth-720);}
    private float menuTop(){return logicalWidth>=1100 ? logicalHeight*.5f-45 : logicalHeight-243;}
    private int joyPointer=-1,tapPointer=-1,resultPointer=-1;
    private float tapStartX,tapStartY,resultStartX,resultStartY;
    private WorldAction pressedAction;
    private final ArrayList<WorldAction> worldActions=new ArrayList<>(5);
    private float saveSeconds;
    // QA PerfProbe facts for the current frame (set by IslandRenderer).
    int lastIslandFlags;
    private boolean probeIslandWasOpen;
    private long probeLastDrawNanos;
    void resetProbeFrame(){
        probeLastDrawNanos=0;
        lastIslandFlags=0;
        probeIslandWasOpen=island!=null;
    }
    private final Typeface serif=GamePanels.HEADING;
    private final Typeface body=GamePanels.BODY;

    public GameView(GameActivity activity){
        super(activity);this.activity=activity;setFocusable(true);setKeepScreenOn(true);
        terrain=load("terrain.png");objects=loadB64("objects");title=load("title.png");
        playerArt=new PlayerArt(load("robinson.png"),load("robinson-clothing.png"));
        itemArt=new ItemArt(activity,objects);
        hud=new IslandHud(load("menu.webp"),load("actions.webp"),itemArt);
        maps=new MapImages(activity.data);
        Bitmap mask=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888);
        Paint maskPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        maskPaint.setShader(new RadialGradient(24,24,34,new int[]{0xbaffffff,0x00ffffff},new float[]{.2f,1},Shader.TileMode.CLAMP));
        new Canvas(mask).drawRect(0,0,48,48,maskPaint);
        for(int i=0;i<16;i++){
            int l=(i%4)*terrain.getWidth()/4,t=(i/4)*terrain.getHeight()/4;
            int r=((i%4)+1)*terrain.getWidth()/4,b=((i/4)+1)*terrain.getHeight()/4;
            Bitmap tile=Bitmap.createBitmap(terrain,l,t,r-l,b-t);
            BitmapShader detail=new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            Matrix matrix=new Matrix();matrix.setScale(.6f,.6f);detail.setLocalMatrix(matrix);
            BitmapShader fade=new BitmapShader(mask,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);tp.setAlpha(125);
            tp.setShader(new ComposeShader(detail,fade,PorterDuff.Mode.DST_IN));terrainPaints[i]=tp;
        }
        terrain.recycle(); // Cropped shader textures own their pixels; release the unused atlas.
        if(android.os.Build.VERSION.SDK_INT<28)setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        setOnApplyWindowInsetsListener((v,insets)->{setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
    }
    private Bitmap load(String name){try(InputStream in=getContext().getAssets().open("art/"+name)){BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;return BitmapFactory.decodeStream(in,null,o);}catch(IOException e){throw new IllegalStateException(e);}}
    private Bitmap loadB64(String name){try(InputStream in=getContext().getAssets().open("art/"+name+".png.b64")){byte[] png=android.util.Base64.decode(in.readAllBytes(),android.util.Base64.DEFAULT);BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;Bitmap b=BitmapFactory.decodeByteArray(png,0,png.length,o);if(b==null)throw new IOException("Invalid image");return b;}catch(IOException e){throw new IllegalStateException(e);}}
    public void centerCamera(){cameraX=activity.engine.x*TILE;cameraY=activity.engine.y*TILE;lastFrame=0;}
    public void resetInput(){joyPointer=tapPointer=hookPointer=resultPointer=-1;joyX=joyY=0;pressedAction=null;looking=false;}
    private void text(Canvas c,String s,float x,float y,float size,int color){s=Texts.t(s);p.setShader(null);p.setColor(color);p.setTypeface(body);p.setTextSize(size);c.drawText(s,x,y,p);}
    private void centered(Canvas c,String s,float x,float y,float size,int color){s=Texts.t(s);p.setTypeface(body);p.setTextSize(size);text(c,s,x-p.measureText(s)/2,y,size,color);}
    private void box(Canvas c,float l,float t,float r,float b,float radius,int color){p.setShader(null);p.setColor(color);dest.set(l,t,r,b);c.drawRoundRect(dest,radius,radius,p);}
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
        boolean wideHarvest=screen==HARVEST&&width>height;
        // Reserve room only in the map projection. The island continues behind the floating tabs.
        if(screen==MAP)height=Math.max(1,height-activity.panels.mapInset());
        boolean wideMap=screen==MAP&&width>height;
        boolean wideScene=screen==WORLD||screen==TITLE||wideHarvest||wideMap;
        scale=Math.min(width/(wideHarvest?1220f:wideMap?1080f:720f),height/(wideScene?720f:900f));
        logicalHeight=height/scale;
        logicalWidth=wideScene?width/scale:720;
        if(screen==WORLD)hud.layout(logicalWidth,logicalHeight);
        contentLeft=(width/scale-logicalWidth)/2;
        if(contentLeft>0||wideHarvest)canvas.drawColor(INK);
        canvas.save();
        canvas.translate(getPaddingLeft()+contentLeft*scale,getPaddingTop());
        canvas.scale(scale,scale);
        // The scene and its night tint extend behind the display cutout.
        // Only interactive controls are confined to the safe rectangle.
        if(!wideHarvest&&screen!=MAP&&(screen!=WORLD||!landscape()))canvas.clipRect(0,0,logicalWidth,logicalHeight);
        if(screen==TITLE)drawTitle(canvas);else if(screen==DEAD)drawDeath(canvas);else if(screen==MAP)drawMap(canvas);else if(screen==HARVEST)drawHarvest(canvas);else {
            long now=System.nanoTime();float dt=lastFrame==0?0:Math.min(.1f,(now-lastFrame)/1e9f);
            // QA measurement: raw gap from a monotonic clock, before the
            // 100 ms dt clamp used for gameplay. Inert unless recording.
            PerfProbe probe=activity.perfProbe;
            boolean measuring=probe.recording();
            if(!measuring)probeLastDrawNanos=0;
            long probeGapUs=measuring&&probeLastDrawNanos!=0?(now-probeLastDrawNanos)/1000:0;
            long probeUpdateUs=0,probeSaveUs=0;int probeFlags=0;
            if(measuring){
                if(activity.paused)probeFlags|=PerfProbe.FLAG_PAUSED;
                if(island!=null)probeFlags|=PerfProbe.FLAG_ISLAND;
                if((island!=null)!=probeIslandWasOpen)probeFlags|=PerfProbe.FLAG_VIEW_SWITCH;
                probeIslandWasOpen=island!=null;
            }
            lastFrame=now;
            if(!activity.paused){
                float angle=island==null?0:island.yaw();
                boolean autoCamera=island!=null&&activity.autoCamera();
                if(island!=null)island.camera.setAutoFollow(autoCamera);
                float inputAngle=autoCamera&&joyPointer>=0?joyYaw:angle;
                float sin=(float)Math.sin(inputAngle),cos=(float)Math.cos(inputAngle);
                // Only this simulation step counts as travel. Loading, landing and
                // changing maps between frames must not steer the camera.
                float startX=activity.engine.x,startY=activity.engine.y;
                long probeUpdateStart=measuring?System.nanoTime():0;
                activity.engine.update(dt,joyX*cos+joyY*sin,joyY*cos-joyX*sin);
                travelX=activity.engine.x-startX;
                travelY=activity.engine.y-startY;
                if(island!=null)island.camera.follow(travelX,travelY,dt);
                if(measuring)probeUpdateUs=(System.nanoTime()-probeUpdateStart)/1000;
                sceneryTime+=dt;
                if(activity.quickSaves())saveSeconds+=dt;
                if(saveSeconds>20){
                    long probeSaveStart=measuring?System.nanoTime():0;
                    activity.save();saveSeconds=0;
                    if(measuring){probeSaveUs=(System.nanoTime()-probeSaveStart)/1000;probeFlags|=PerfProbe.FLAG_SAVE;}
                }
            }
            float mix=1-(float)Math.exp(-dt*9);cameraX+=(activity.engine.x*TILE-cameraX)*mix;cameraY+=(activity.engine.y*TILE-cameraY)*mix;
            if(activity.checkGameOver()){invalidate();}
            else{
                // Keep the playable native view until the first local WebGL frame.
                float rows=(landscape()?getHeight()/scale:logicalHeight)/TILE;
                int alpha=island==null?255:island.draw(activity.engine,rows);
                if(alpha==255)drawWorld(canvas);
                else if(alpha>0){
                    int layer=canvas.saveLayerAlpha(null,alpha);
                    drawWorld(canvas);
                    canvas.restoreToCount(layer);
                }
                if(activity.engine.hour<6||activity.engine.hour>19)canvas.drawColor(0x5513234a);
                canvas.clipRect(0,0,logicalWidth,logicalHeight);
                drawHUD(canvas,activity.paused?0:dt);
                if(perf.running&&!activity.paused){
                    if(perfLastFrame!=0)perf.record(now-perfLastFrame);
                    perfLastFrame=now;
                    box(canvas,12,150,330,196,10,0xcc102e2e);
                    text(canvas,String.format(java.util.Locale.ROOT,"FPS %.1f · p95 %.1f ms · %.0f mp",
                        perf.avgFps(),perf.p95FrameMs(),perf.seconds()),24,180,20,GOLD);
                }else perfLastFrame=0;
            }
            if(measuring){
                long probeEnd=System.nanoTime();
                probe.frame(probeGapUs,probeUpdateUs,probeSaveUs,(probeEnd-now)/1000,
                        probeFlags|lastIslandFlags);
                lastIslandFlags=0;
                probeLastDrawNanos=activity.paused?0:now;
                // QA countdown overlay; only while recording in .qatest.
                float cx=logicalWidth*.5f;
                box(canvas,cx-174,106,cx+174,145,10,0xdf102e2e);
                text(canvas,probe.remainingSeconds(probeEnd)+(Texts.english?" s  ":" mp  ")+probe.rate(),
                    cx-161,133,19,GOLD);
                if(probe.expired(probeEnd))activity.finishPerfProbe();
            }
        }
        canvas.restore();
        boolean harvestMoving=screen==HARVEST&&shownHarvest!=null&&!shownHarvest.finished;
        if((screen==WORLD||harvestMoving)&&!activity.paused)postInvalidateOnAnimation();
    }
    private void drawDeath(Canvas c){
        drawWorld(c);box(c,0,0,720,logicalHeight,0,0xe8102425);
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
    private void drawTitle(Canvas c){
        float h=logicalHeight,w=logicalWidth,first=menuTop();
        boolean wide=w>=1100;
        float zoom=Math.max(w/title.getWidth(),h/title.getHeight());
        float iw=title.getWidth()*zoom,ih=title.getHeight()*zoom;
        float left=(w-iw)*.72f,top=(h-ih)*(wide?.22f:.28f);
        p.setShader(null);p.setColor(Color.WHITE);
        dest.set(left,top,left+iw,top+ih);c.drawBitmap(title,null,dest,p);
        p.setShader(new LinearGradient(0,h*.14f,0,h,new int[]{0x00102e2e,0x65102e2e,0xf5092829,0xff081f21},
            new float[]{0,.32f,.79f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);
        p.setShader(new LinearGradient(0,0,w,0,wide?0xeb082526:0x77082526,0x00082526,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);p.setShader(null);
        float size=wide?Math.min(1.15f,(w-732)/480):Math.min(1,(first-147)/400);
        float y=wide?h*.5f-122*size:Math.min(h*.49f,first-388*size-80);
        c.save();c.translate(46,y);c.scale(size,size);
        hud.compass(c,21,0);
        p.setLetterSpacing(.10f);
        text(c,"AZ ISMERETLEN SZIGET",61,7,19,GOLD);
        p.setLetterSpacing(0);
        p.setShadowLayer(7,0,4,0xc5001414);
        p.setTypeface(serif);p.setTextSize(68);p.setColor(WHITE);
        c.drawText("ROBINSON",-3,88,p);
        p.setTextSize(86);c.drawText("CRUSOE",-3,168,p);
        p.clearShadowLayer();
        p.setLetterSpacing(.14f);
        text(c,"HAJÓTÖRÖTT",0,214,21,GOLD);
        float line=p.measureText(Texts.t("HAJÓTÖRÖTT"))+17;
        p.setLetterSpacing(0);c.drawLine(line,206,390,206,p);
        text(c,"Egy sziget. Egy esély a túlélésre.",0,263,23,WHITE);
        c.restore();
        c.save();c.translate(menuLeft(),0);
        box(c,214,first-72,506,first-12,30,0xf018403d);
        p.setColor(GOLD);p.setStrokeWidth(2);
        for(int i=0;i<3;i++){
            float y0=first-53+i*11;
            c.drawLine(248,y0,278,y0,p);
            c.drawCircle(i==1?268:257,y0,4,p);
        }
        p.setStrokeWidth(0);
        centered(c,"BEÁLLÍTÁSOK",381,first-35,20,WHITE);
        titleAction(c,first,78,"ÚJ KALAND",true,true);
        titleAction(c,first+94,72,"FOLYTATÁS",false,activity.hasSave());
        centered(c,"Verzió "+activity.versionLabel,360,h-27,18,0xffa6beb3);
        c.restore();
    }

    private void titleAction(Canvas c,float y,float height,String name,boolean primary,boolean enabled){
        float mid=y+height/2;
        box(c,40,y+5,680,y+height+5,20,0x66031516);
        box(c,40,y,680,y+height,20,primary?0xffffe3a8:enabled?GOLD:0xff365553);
        dest.inset(2,2);
        int start=primary?0xffffda92:enabled?0xff28554e:0xff213f3d;
        int end=primary?0xffe6aa56:enabled?0xff163d39:0xff193432;
        p.setShader(new LinearGradient(0,y,0,y+height,start,end,Shader.TileMode.CLAMP));
        c.drawRoundRect(dest,18,18,p);p.setShader(null);
        p.setColor(primary?INK:enabled?WHITE:0xff9cb2ab);
        p.setTextSize(24);p.setTypeface(serif);
        String label=Texts.t(name);
        c.drawText(label,360-p.measureText(label)/2,mid+9,p);
        if(enabled){
            p.setStrokeWidth(3);
            c.drawLine(628,mid-10,639,mid,p);c.drawLine(639,mid,628,mid+10,p);
            p.setStrokeWidth(0);
        }
    }
    private void drawWorld(Canvas c){
        GameEngine e=activity.engine;
        float ox=worldX(),oy=worldY();
        float x0=worldLeft()-ox,y0=worldTop()-oy;
        float x1=x0+(landscape()?getWidth()/scale:logicalWidth);
        float y1=y0+(landscape()||screen==MAP?getHeight()/scale:logicalHeight);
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
        // A single Y-ordered pass draws only visible tiles and the player.
        boolean playerDrawn=false;
        for(int yy=top;yy<=bottom;yy++){
            if(!playerDrawn&&yy+1>e.y){drawPlayer(c,ox,oy);playerDrawn=true;}
            for(int xx=Math.max(0,left-3);xx<=Math.min(mapSize-1,right+3);xx++){
                int i=yy*180+xx;float px=ox+(xx+.5f)*TILE,py=oy+(yy+1)*TILE;
                int decoration=e.mapTile(GameData.DECOR,xx,yy);
                if(decoration>0){boolean palm=decoration==5||decoration==13||decoration==18||decoration==21||decoration==22||decoration==49;
                    int cell=decoration==68||decoration==69?9:
                        decoration==50||decoration==51||decoration==52?12:
                        decoration==55||decoration==58||decoration==65?1:
                        decoration==56||decoration==57||decoration==62||decoration==63?2:
                        palm?0:decoration==35?8:4;
                    float size=palm?148:decoration==35?110:decoration==68||decoration==69?108:76;
                    float height=size*(palm?1.2f:1),heroX=ox+e.x*TILE,heroY=oy+e.y*TILE+4;
                    boolean coversPlayer=size>=100&&py>heroY&&py-height<heroY-24&&Math.abs(px-heroX)<size*.44f;
                    sprite(c,objects,cell,px,py,size,height,coversPlayer?90:255);
                }
                int rock=e.mapTile(GameData.ROCKS,xx,yy);
                int id=e.objectAt(i);
                if(rock>0&&rock<50&&!e.passable(xx,yy)&&(!e.inIsland()||!IslandTrail.hasFootbridge(xx,yy))
                    &&decoration==0&&id<0)sprite(c,objects,1,px,py,65,60);
                if(id>=0){
                    int origin=e.wildlifeStepOrigin(i);
                    if(origin!=i){
                        px=ox+e.visibleX(i)*TILE;
                        py=oy+(e.visibleY(i)+.5f)*TILE;
                    }
                    float size=sizeFor(id);
                    if(e.selected==i){
                        float radius=Math.min(25,size*.48f);
                        float markerY=id==84?ItemArt.brokenRaftWaterline(py,size):py;
                        p.setColor(0x88fff0b7);c.drawOval(px-radius,markerY-radius*.68f,px+radius,markerY+4,p);
                    }
                    if(origin!=i&&id!=GameEngine.SHARK_ITEM){
                        float t=1-e.wildlifeStepRemaining();
                        float stride=(float)Math.sin(t*Math.PI*4);
                        boolean slithering=id==48||id==49;
                        c.save();
                        c.translate(slithering?stride*3:0,slithering?0:-Math.abs(stride)*size*.055f);
                        c.rotate(stride*(slithering?5:3),px,py);
                        itemArt.draw(c,id,px,py,size,size);
                        c.restore();
                    }else if(id==GameEngine.CAMPFIRE_ITEM){
                        drawCampfire(c,px,py,size);
                    }else itemArt.draw(c,id,px,py,size,size);
                    if(id==17||id==18||id==84||id==76||e.inCove()&&id==12){String name=activity.data.items[id].name;float half=id==76?38:110;
                        float labelBottom=py-(id==84?size*.73f:size);
                        box(c,px-half,labelBottom-31,px+half,labelBottom-1,10,0xdd102e2e);centered(c,name,px,labelBottom-10,17,GOLD);}
                }
                if(!e.inReef()&&!e.inFog()&&i==e.passageTile())drawBuoy(c,px,py);
            }
        }
        if(!playerDrawn)drawPlayer(c,ox,oy);
        if(!e.route.isEmpty()){
            int target=e.route.peekLast();float px=ox+(target%180+.5f)*TILE,py=oy+(target/180+.5f)*TILE;
            p.setColor(0x88fff0b7);c.drawOval(px-16,py-8,px+16,py+4,p);
            itemArt.draw(c,17,px,py+4,52,52);
        }
    }
    private final Shader firelight=new RadialGradient(0,0,1,0xafffa143,0x00ff8420,Shader.TileMode.CLAMP);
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
        p.setAlpha(255);
    }

    private void drawBuoy(Canvas canvas,float x,float y){
        p.setColor(0x55374248);canvas.drawOval(x-18,y-12,x+18,y+1,p);
        p.setColor(BUOY);canvas.drawOval(x-12,y-17,x+12,y-6,p);
        p.setColor(DECK_EDGE);p.setStrokeWidth(4);canvas.drawLine(x,y-12,x,y-42,p);
        p.setColor(BUOY);canvas.drawRect(x,y-42,x+15,y-33,p);
    }
    private void drawPlayer(Canvas c,float ox,float oy){
        GameEngine e=activity.engine;
        float px=ox+e.x*TILE,py=oy+e.y*TILE;
        if(e.afloat()){
            float size=sizeFor(GameEngine.RAFT_ITEM);
            itemArt.draw(c,e.raftArt(),px,py+4+size*.2f,size,size);
        }
        playerArt.walk(c,e,px,py+4);
    }
    private int faunaFor(int id){return switch(id){
        case 40->0;case 56->1;case 57->2;case 58->3;case 2->4;case 59->5;case 4->6;case 41->7;
        case 42->8;case 43->9;case 44->10;case 46->11;case 47->12;case 48,49->13;
        case 51,52,53,62,63->14;case 61->15;default->-1;
    };}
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
        if(id==ExpansionCatalog.RAIN_COLLECTOR||id==ExpansionCatalog.DRYING_RACK||id==ExpansionCatalog.BIG_CHEST||id==ExpansionCatalog.HAMMOCK||id==ExpansionCatalog.FISH_TRAP)return 110;
        if(id==ExpansionCatalog.TREASURE)return 86;
        if(id>=ExpansionCatalog.FIRST_ID)return 52;
        if(id==84||id==93)return 150;if(id==6)return 115;if(id==16)return 120;
        // Items sharing one atlas cell stay tellable apart by size as well
        // as by tint: a collectible stone is not the blocking rock, a log is
        // not the giant log, a sailcloth is not the finished large sail, and
        // the five birds and two snakes differ in body size.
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

        String zone=e.inFog()?"KÖDSZIGET"
            :e.inReef()?"CSENDES-ZÁTONY"
            :e.inCove()?(e.afloat()?"USZADÉK-ÖBÖL · TUTAJON":"USZADÉK-ÖBÖL")
            :e.afloat()?"TUTAJON":e.y>120?"DÉLI PART":e.x>115?"KELETI RENGETEG":"A SZIGET BELSEJE";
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
        text(c,zone,32,45,split?17:Math.min(17,17*(clockX-42)/zoneWidth),GOLD);
        text(c,time,split?32:clockX,split?69:45,20,WHITE);
        text(c,e.inCove()?DriftwoodCove.tideStatus(e.hour)+" · "+e.weatherName():e.weatherName(),32,barY-39,17,e.inCove()&&e.coveLowTide()?GOLD:0xff9ddbdd);
        c.save();c.translate(controlsLeft(),0);
        hud.cameraControls(c);
        boolean overhead=island==null||island.camera.returning();
        centered(c,overhead?"2,5D":"2D",572,67,overhead?22:25,INK);
        c.restore();
        String[] labels={"ÉLET","ÉLELEM","VÍZ","ERŐ"};float[] values={e.health,e.food,e.water,e.energy};int[] colors={0xffdd8c75,0xffd9b76b,0xff70c6d1,0xff9ab988};
        for(int i=0;i<4;i++){
            float stride=(inner+12)/4;
            float x=32+i*stride,w=stride-12;
            text(c,labels[i],x,barY-10,wide?16:15,0xfff5e9cf);
            hud.meter(c,x,barY,w,values[i],colors[i]);
        }
        if(!warning.isEmpty())wrapped(c,warning,32,barY+33,inner,18,GOLD,3);
        if(noticeOwner!=e||shownNoticeRevision!=e.noticeRevision){
            noticeOwner=e;
            shownNoticeRevision=e.noticeRevision;
            noticeSeconds=e.notice==null?0:Math.min(12,5+e.notice.length()/20f);
        }
        noticeSeconds=Math.max(0,noticeSeconds-dt);
        statusBounds.set(0,0,16+width,bottom);
        noticeBounds.setEmpty();
        if(noticeSeconds>0&&e.notice!=null&&!e.notice.isEmpty()){
            float size=19,top=bottom+8,left=16;
            int lines=Math.min(wide?6:9,lineCount(e.notice,inner,size));
            // Long notices flow beside the map, never over it or the camera buttons.
            if(wide&&top+12+lines*25>196)left=196;
            noticeBounds.set(left,top,left+width,top+12+lines*(size+6));
            box(c,left,top,left+width,noticeBounds.bottom,13,0xc9102e2e);
            wrapped(c,e.notice,left+16,top+23,inner,size,WHITE,lines);
        }
        hud.minimap(c,e,maps.current(e));
        hud.menu(c);
        updateWorldActions();
        for(int i=0;i<Math.min(2,worldActions.size());i++){
            WorldAction action=worldActions.get(i);
            if(i>0&&action.tool()!=HarvestGame.BOW)continue;
            int tile=action.target();
            if(tile<0)continue;
            String name=action.tool()==HarvestGame.COCONUT?"Kókuszpálma":activity.data.items[e.objectAt(tile)].name;
            if(action.tool()==HarvestGame.BOW){
                String missing=e.harvestRequirement(action.tool(),tile);
                if(!missing.isEmpty())name=missing;
            }
            float cx=actionLeft(i)+actionWidth()/2,base=actionTop(worldActions.size()-1)-6;
            p.setTypeface(body);p.setTextSize(20);
            float half=Math.min(actionWidth()/2,Math.max(44,p.measureText(name)/2+18));
            box(c,cx-half,base-32,cx+half,base,16,0xe7102e2e);
            centered(c,name,cx,base-9,Math.min(20,(half*2-12)*20/p.measureText(name)),WHITE);
        }
        // Joystick uses its own pointer; a second finger can press the action button.
        boolean moving=joyPointer>=0 && e.walking && (joyX!=0 || joyY!=0);
        hud.joystick(c,112,stickY(),joyX,joyY,moving?travelX:0,moving?travelY:0,island==null?0:island.yaw());
        for(int i=0;i<worldActions.size();i++){
            WorldAction action=worldActions.get(i);
            float left=actionLeft(i),top=actionTop(i);
            float widthAction=actionWidth();
            hud.action(c,left,top,widthAction,ACTION_HEIGHT,action.label());
            p.setTypeface(body);p.setTextSize(22);
            // Reserve the entire icon circle and an inset at the rounded right edge.
            float labelLeft=left+ACTION_HEIGHT, labelRight=left+widthAction-12;
            float font=Math.min(22,22*(labelRight-labelLeft)/p.measureText(action.label()));
            centered(c,action.label(),(labelLeft+labelRight)/2,top+32+font*.33f,font,INK);
        }
    }

    private boolean available(WorldAction a){
        GameEngine game=activity.engine;
        return switch(a.tool()){
            case INTERACT -> {
                int id=game.objectAt(a.target());
                int required=activity.data.items[id].attributes[0];
                boolean gather=a.label().equals("Felvétel")||a.label().equals("Favágás");
                yield game.near(a.target(),1.8f)&&(!gather||required<=0||game.inventory[required]>0);
            }
            // A tap on an unequipped hunt explains the requirement via startHarvest.
            case HarvestGame.BOW -> game.withinReach(a.target());
            case BAMBOO_TOOL_MAP -> game.near(a.target(),1.8f)&&game.findObject(GameEngine.MACHETE_ITEM)>=0;
            case RAFT -> game.raftRequirement(a.target()).isEmpty();
            case SEA_PASSAGE,PACK_TENT,CAMP_STORAGE,COOK -> true; // Already gated by the engine.
            default -> game.harvestRequirement(a.tool(),a.target()).isEmpty();
        };
    }

    private void updateWorldActions(){
        GameEngine engine=activity.engine;
        worldActions.clear();
        collectWorldActions(engine);
        worldActions.removeIf(action->!available(action));
    }

    private void collectWorldActions(GameEngine engine){
        if(engine.afloat()){
            if(engine.atSeaPassage())worldActions.add(new WorldAction(SEA_PASSAGE,-1,"Átkelés"));
            if(engine.landingTile()>=0)worldActions.add(new WorldAction(RAFT,-1,"Kikötés"));
            return;
        }
        int target=engine.interactionTarget();
        int palm=engine.nearestPalm();
        boolean selectedPalm=palm>=0&&palm==engine.selected;
        if(selectedPalm)worldActions.add(new WorldAction(HarvestGame.COCONUT,engine.selected,"Kókusz"));
        if(target>=0&&(!selectedPalm||engine.selected==target)){
            int item=engine.objectAt(target);
            int tool=activity.data.items[item].attributes[2];
            if(item==GameEngine.RAFT_ITEM||item==ExpansionCatalog.SAIL_RAFT)worldActions.add(new WorldAction(RAFT,target,"Felszállás"));
            else if(item==ExpansionCatalog.BIG_CHEST){
                if(engine.canOpenCampStorage(target))worldActions.add(new WorldAction(CAMP_STORAGE,target,"Tároló"));
            }
            else if(tool==HarvestGame.BOW)worldActions.add(new WorldAction(tool,target,"Vadászat"));
            else if(item==GameEngine.BAMBOO_ITEM){
                boolean canCut=engine.inventory[GameEngine.MACHETE_ITEM]>0;
                worldActions.add(new WorldAction(canCut?INTERACT:BAMBOO_TOOL_MAP,target,
                    canCut?"Levágás":"Bozótvágó"));
            }
            else{
                String label=engine.canRestAt(target)?"Pihenés"
                    :item==ExpansionCatalog.RAIN_COLLECTOR||item==ExpansionCatalog.FISH_TRAP||item==ExpansionCatalog.TREASURE?"Használat"
                    :item==18||item==84?"Építés":GameEngine.isWorkshop(item)?"Készítés"
                    :item==11?"Favágás":item==GameEngine.PIRATE_SHIP?"Eredmény":tool>0?"Használat":"Felvétel";
                worldActions.add(new WorldAction(INTERACT,target,label));
                if(label.equals("Felvétel")||label.equals("Favágás")){
                    int animal=engine.nearestAnimal();
                    if(animal>=0)worldActions.add(new WorldAction(HarvestGame.BOW,animal,"Vadászat"));
                }
            }
        }
        if(engine.nearWater(5))worldActions.add(new WorldAction(HarvestGame.ROD,-1,engine.fishingSpotQuality()==2?"Horgászat ★":"Horgászat"));
        if(engine.nearWater(4))worldActions.add(new WorldAction(HarvestGame.NET,-1,"Hálózás"));
        if(!selectedPalm&&palm>=0)worldActions.add(new WorldAction(HarvestGame.COCONUT,palm,"Kókusz"));
        if(!selectedPalm&&engine.canPackTent(target))worldActions.add(new WorldAction(PACK_TENT,target,"Sátor bontása"));
        if(!selectedPalm&&engine.canPackCampItem(target))worldActions.add(new WorldAction(PACK_TENT,target,"Felvétel"));
        if((!selectedPalm||engine.selected==target)&&engine.canOpenCampStorage(target)
                &&engine.objectAt(target)!=ExpansionCatalog.BIG_CHEST){
            worldActions.add(new WorldAction(CAMP_STORAGE,target,"Tároló"));
        }
        if(!selectedPalm&&engine.canCookAt(target)){
            worldActions.add(new WorldAction(COOK,target,"Főzés"));
        }
        if(engine.storyAction()>0)
            worldActions.add(new WorldAction(STORY,-1,engine.storyActionLabel()));
    }

    private float actionWidth(){return worldActions.size()>1?170:192;}
    private float actionLeft(int index){
        return logicalWidth-127-actionWidth()-(index%2)*(actionWidth()+ACTION_GAP);
    }
    private float actionTop(int index){
        return logicalHeight-(landscape()?98:200)-(index/2)*(ACTION_HEIGHT+ACTION_GAP);
    }

    private WorldAction worldActionAt(float x,float y){
        updateWorldActions();
        for(int i=0;i<worldActions.size();i++){
            float left=actionLeft(i),top=actionTop(i);
            if(x>=left&&x<=left+actionWidth()&&y>=top&&y<=top+ACTION_HEIGHT)return worldActions.get(i);
        }
        return null;
    }
    private int lineCount(String text,float width,float size){
        return wrapped(null,text,0,0,width,size,WHITE,Integer.MAX_VALUE);
    }
    private int wrapped(Canvas c,String text,float x,float y,float width,float size,int color,int maxLines){text=Texts.t(text);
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
    private int mapFocus=-1;
    private String mapNotice;

    void openMap(int focus){
        mapFocus=focus;mapNotice=null;screen=MAP;activity.panels.mapNavigation(true);resetInput();invalidate();
    }

    void closeMap(){
        mapFocus=-1;mapNotice=null;screen=WORLD;activity.panels.mapNavigation(false);lastFrame=0;invalidate();
    }

    private static final float MAP_SIDE=672;
    private final Path mapClip=new Path();
    private final ReliefMap reliefMap=new ReliefMap();
    private final PanelRope mapRope=new PanelRope(1.7f);
    private final RectF mapBack=new RectF();
    private float mapLeft(){return (logicalWidth-MAP_SIDE-(landscape()?360:0))/2;}
    private float mapTop(){return (logicalHeight-MAP_SIDE)/2;}
    private static float mapPosition(int tile,float origin,float side,int size){return origin+(tile+.5f)*side/size;}
    private static float mapLabelLeft(float markerX,float labelWidth,float mapRight){
        return markerX+10+labelWidth>mapRight?markerX-10-labelWidth:markerX+10;
    }
    // The atlas is a legend. Only the current area accepts route targets.
    private void atlasEntry(Canvas c,Bitmap terrain,String name,boolean active,float x,float y,float width){
        box(c,x,y,x+width,y+73,12,active?GOLD:0xff43665c);
        box(c,x+3,y+3,x+width-3,y+70,10,active?0xff354b36:INK);
        dest.set(x+10,y+11,x+61,y+62);
        p.setColor(WHITE);
        c.drawBitmap(terrain,null,dest,p);
        p.setTextSize(21);
        p.setTypeface(body);
        float size=21*Math.min(1,(width-85)/p.measureText(Texts.t(name)));
        text(c,name,x+72,y+43,size,active?GOLD:WHITE);
    }

    private void drawMap(Canvas c){
        drawWorld(c);
        c.drawColor(0xa5102425);
        float side=MAP_SIDE,left=mapLeft(),top=mapTop(),right=left+side,bottom=top+side;
        boolean wide=landscape(),relief=islandOpen();
        GameEngine e=activity.engine;
        int size=e.mapSize();
        float cardTop=top-(wide?14:100),cardRight=right+(wide?374:14),cardBottom=bottom+(wide?14:102);
        box(c,left-14,cardTop,cardRight,cardBottom,32,0xffa38e62);
        box(c,left-12,cardTop+2,cardRight-2,cardBottom-2,30,INK);
        mapRope.draw(c,left-11,cardTop+3,cardRight-3,cardBottom-3,29);
        float titleX=wide?right+34:left+14,titleY=wide?top+90:top-59;
        if(relief)hud.compass(c,titleX+22,titleY-10);
        text(c,e.inFog()?"KÖDSZIGET":e.inReef()?"CSENDES-ZÁTONY":e.inCove()?"USZADÉK-ÖBÖL":"A SZIGET",
                titleX+(relief?58:0),titleY,wide&&relief?25:29,GOLD);
        text(c,e.inCove()?DriftwoodCove.tideStatus(e.hour)+" · "+e.weatherName():e.weatherName(),titleX,titleY+34,19,e.inCove()&&e.coveLowTide()?GOLD:0xff9ddbdd);
        if(wide)mapBack.set(titleX,bottom-110,cardRight-34,bottom-30);
        else mapBack.set(right-165,top-86,right,top-14);
        box(c,mapBack.left,mapBack.top,mapBack.right,mapBack.bottom,22,0xff234943);
        centered(c,"VISSZA",mapBack.centerX(),mapBack.centerY()+8,22,WHITE);
        box(c,left-2,top-2,right+2,bottom+2,20,0xffb49b69);
        dest.set(left,top,right,bottom);
        mapClip.rewind();
        mapClip.addRoundRect(dest,18,18,Path.Direction.CW);
        c.save();
        c.clipPath(mapClip);
        p.setColor(Color.WHITE);
        p.setFilterBitmap(e.inIsland()||relief);
        Bitmap classic=maps.current(e);
        c.drawBitmap(relief?reliefMap.terrain(e,classic,objects):classic,null,dest,p);
        p.setFilterBitmap(true);
        c.restore();
        if(e.inIsland()){
            p.setStrokeCap(Paint.Cap.ROUND);
            for(IslandTrail.Footbridge bridge:IslandTrail.FOOTBRIDGES){
                float py=mapPosition(bridge.row(),top,side,size);
                float bx0=mapPosition(bridge.westBank(),left,side,size),bx1=mapPosition(bridge.eastBank(),left,side,size);
                p.setColor(0xaa18404a);p.setStrokeWidth(6);c.drawLine(bx0,py+1,bx1,py+1,p);   // shadow on the water
                p.setColor(DECK_EDGE);p.setStrokeWidth(5);c.drawLine(bx0,py,bx1,py,p);
                p.setColor(DECK);p.setStrokeWidth(3);c.drawLine(bx0,py,bx1,py,p);
                p.setColor(0xffd9b27a);p.setStrokeWidth(1);c.drawLine(bx0,py-.8f,bx1,py-.8f,p);
            }
            p.setStrokeCap(Paint.Cap.BUTT);
        }else if(e.inCove()){
            float fordX=mapPosition(DriftwoodCove.FORD_EAST,left,side,size);
            float fordY=mapPosition(DriftwoodCove.FORD_ROW,top,side,size);
            text(c,"Keleti gázló",fordX+13,fordY+13,MAP_LABEL_SIZE,WHITE);
        }
        for(int id:maps.landmarks(e)){
            int i=e.findObject(id);if(i<0||i==mapFocus)continue;
            float px=mapPosition(i%180,left,side,size),py=mapPosition(i/180,top,side,size);
            if(relief){p.setColor(0x99152d23);c.drawCircle(px,py+1,9,p);}
            itemArt.draw(c,17,px,py+8,30,30);
            p.setTextSize(MAP_LABEL_SIZE);p.setTypeface(body);
            String name=activity.data.items[id].name;
            float labelX=mapLabelLeft(px,p.measureText(name),left+side);
            if(relief){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);
                text(c,name,labelX,py-9,MAP_LABEL_SIZE,0xbe122b24);
                p.setStyle(Paint.Style.FILL);
            }
            p.setShadowLayer(3,0,1,INK);
            text(c,name,labelX,py-9,MAP_LABEL_SIZE,WHITE);
            p.clearShadowLayer();
        }
        if(!e.inReef()&&!e.inFog()){
            int passage=e.passageTile();
            float buoyX=mapPosition(passage%180,left,side,size),buoyY=mapPosition(passage/180,top,side,size);
            p.setColor(INK);c.drawCircle(buoyX,buoyY,8,p);
            p.setColor(BUOY);c.drawCircle(buoyX,buoyY,5,p);
            text(c,e.inCove()?"Átjáró a szigetre":"Átjáró az öbölbe",buoyX+11,buoyY+19,MAP_LABEL_SIZE,WHITE);
        }
        float px=left+e.x/size*side,py=top+e.y/size*side;
        if(relief)hud.mapArrow(c,px,py,90+45*e.playerFacing());
        else{
            p.setColor(WHITE);c.drawCircle(px,py,7,p);
            p.setColor(0xffcf785b);c.drawCircle(px,py,4,p);
        }
        if(mapFocus>=0&&e.objectAt(mapFocus)>=0){
            float markerX=mapPosition(mapFocus%180,left,side,size),markerY=mapPosition(mapFocus/180,top,side,size);
            String name=activity.data.items[e.objectAt(mapFocus)].name;
            p.setTypeface(body);p.setTextSize(MAP_LABEL_SIZE);
            float width=p.measureText(name),labelX=mapLabelLeft(markerX,width,left+side);
            box(c,labelX-4,markerY-31,labelX+width+4,markerY-4,5,INK);
            p.setColor(0x88fff0b7);c.drawOval(markerX-14,markerY-6,markerX+14,markerY+5,p);
            itemArt.draw(c,17,markerX,markerY+8,38,38);
            text(c,name,labelX,markerY-9,MAP_LABEL_SIZE,GOLD);
        }
        if(wide ? left>=350 : cardBottom+182<logicalHeight){
            float x=wide?left-342:left, y=wide?top+178:cardBottom+12;
            float w=wide?310:330, step=wide?0:w+12;
            atlasEntry(c,maps.island,"A sziget",e.inIsland(),x,y,w);
            atlasEntry(c,maps.reef,"Csendes-zátony",e.inReef(),x+step,y+(wide?80:0),w);
            atlasEntry(c,maps.cove,"Uszadék-öböl",e.inCove(),x,y+(wide?160:80),w);
            atlasEntry(c,maps.fog,"Ködsziget",e.inFog(),x+step,y+(wide?240:80),w);
        }
        if(relief&&mapNotice==null){
            float cx=wide?titleX+152:left+side/2,cy=wide?top+226:bottom+31;
            hud.mapArrow(c,cx-129,cy,0);
            text(c,e.afloat()?"Tutaj":"Robinson",cx-99,cy+7,21,WHITE);
            p.setColor(GOLD);c.drawCircle(cx+37,cy,7,p);
            text(c,"Célpont",cx+56,cy+7,21,WHITE);
            wrapped(c,e.afloat()?"A narancssárga bója az átjáró.":"Koppints a célra az induláshoz.",
                    wide?titleX:cx-150,cy+(wide?64:43),wide?304:440,20,WHITE,3);
            return;
        }
        String hint=e.afloat()?"A fehér pont a tutajod, a narancssárga bója az átjáró."
            :"A fehér pont Robinson. Koppints a célodra vagy egy arany jelölőre az induláshoz.";
        wrapped(c,mapNotice==null?hint:mapNotice,titleX,wide?top+200:bottom+32,
                wide?304:644,wide?24:21,mapNotice==null?WHITE:GOLD,wide?10:3);
    }
    private void navigateFromMap(float x,float y){
        float side=MAP_SIDE,left=mapLeft(),top=mapTop();
        if(y<=top||y>=top+side||x<=left||x>=left+side)return;
        GameEngine engine=activity.engine;
        int size=engine.mapSize();
        int marker=mapMarkerAt(engine,x,y,left,side,size);
        int tx=marker>=0?marker%180:(int)((x-left)/side*size);
        int ty=marker>=0?marker/180:(int)((y-top)/side*size);
        if(marker<0&&mapFocus==ty*180+tx&&engine.objectAt(mapFocus)<0){
            mapFocus=-1;
            mapNotice="A kijelölt tárgy már nincs ezen a helyen.";
            invalidate();
            return;
        }
        if(engine.navigate(tx,ty)){
            if(marker>=0)engine.selected=marker;
            closeMap();
        }else{
            mapFocus=marker;
            mapNotice=engine.notice;
        }
    }

    private int mapMarkerAt(GameEngine engine,float x,float y,float left,float side,int size){
        if(mapFocus>=0&&Double.isFinite(mapMarkerDistance(mapFocus,x,y,left,side,size)))return mapFocus;
        int marker=-1;
        double closest=Double.POSITIVE_INFINITY;
        for(int id:maps.landmarks(engine)){
            int tile=engine.findObject(id);
            if(tile<0)continue;
            double distance=mapMarkerDistance(tile,x,y,left,side,size);
            if(distance<closest){marker=tile;closest=distance;}
        }
        return marker;
    }

    private double mapMarkerDistance(int tile,float x,float y,float left,float side,int size){
        if(activity.engine.objectAt(tile)<0)return Double.POSITIVE_INFINITY;
        float px=mapPosition(tile%180,left,side,size),py=mapPosition(tile/180,mapTop(),side,size);
        p.setTextSize(MAP_LABEL_SIZE);p.setTypeface(body);
        float width=p.measureText(activity.data.items[activity.engine.objectAt(tile)].name);
        float labelX=mapLabelLeft(px,width,left+side);
        double distance=Math.hypot(x-px,y-py);
        boolean label=x>=labelX&&x<=labelX+width&&y>=py-29&&y<=py-5;
        return label||distance<18?distance:Double.POSITIVE_INFINITY;
    }
    private void drawHarvest(Canvas c){
        HarvestGame active=activity.engine.harvest;
        if(active!=null)rememberHarvest(active);
        HarvestGame g=shownHarvest;
        if(g==null){screen=WORLD;lastFrame=0;return;}
        long now=System.nanoTime();float dt=lastFrame==0?0:Math.min(.1f,(now-lastFrame)/1e9f);lastFrame=now;
        if(!activity.paused){g.steer(joyX,joyY,dt);g.update(dt);}
        if(g.finished&&active!=null&&!harvestSaveFailed)settleHarvest(active);
        if(screen==DEAD){drawDeath(c);return;}
        boolean coconut=g.tool==HarvestGame.COCONUT,ballistic=g.isBallistic(),net=g.tool==HarvestGame.NET;
        boolean wide=landscape();
        HarvestLayout layout=harvestLayout;
        layout.update(logicalWidth,logicalHeight,net);
        String heading=coconut?"KÓKUSZDOBÁLÁS":ballistic?"VADÁSZAT":net?"HALÁSZAT HÁLÓVAL":"HORGÁSZAT";
        String help=coconut?"Érintőkar: szög és erő. Két találat / kókusz. Cél: 5 kókusz, legfeljebb 10 dobás.":ballistic?"Érintőkar: szög és erő. A lefelé tartó nyíl talál. Az arany karika várható találatot jelez.":net?"Bökj a Merítés gombra. Fogj 10 halat legfeljebb 5 merítéssel!":"Vezesd a horgot a halhoz. Az arany jelzésnél akaszd meg, majd húzd a felszínre.";
        if(!wide){
            RectF panel=layout.panel;
            c.save();
            c.clipOutRect(panel.left+32,panel.top+2,panel.right-32,panel.bottom-2);
            drawWorld(c);
            c.drawColor(0x99102425);
            c.restore();
            box(c,panel.left,panel.top,panel.right,panel.bottom,32,0xffbc9c66);
            box(c,panel.left+2,panel.top+2,panel.right-2,panel.bottom-2,30,INK);
            text(c,heading,32,layout.back.centerY()+10,28,GOLD);
            wrapped(c,help,30,layout.top-99,655,22,WHITE,3);
        }
        c.save();c.translate(layout.left,layout.top);c.scale(layout.sx,layout.sy);
        if(harvestScenery==null)harvestScenery=new HarvestScenery(load("harvest.webp"));
        harvestScenery.begin(c,g.tool,layout,wide);
        if(ballistic){
            if(coconut){
                for(int i=0;i<3;i++){
                    float x=260+i*180;
                    p.setColor(0x50362813);
                    c.drawOval(x-96,596,x+9,616,p);
                    sprite(c,objects,0,x,610,260,520);
                }
            }else c.translate(40,-18); // Keep the entire hunting scene clear of the rear arm.
            if(!g.flying&&!g.finished){
                boolean marked=false;
                for(int sample=1;sample<140;sample++){
                    float t=sample*.02f;
                    HarvestGame.ShotPoint point=coconut?g.coconutPreview(t):g.bowPreview(t);
                    if(point.x()>700||point.y()>640)break;
                    if(!marked&&point.hit()){
                        marked=true;
                        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6);p.setColor(0xb0102e2e);
                        c.drawCircle(point.x(),point.y(),12,p);
                        p.setStrokeWidth(3);p.setColor(GOLD);
                        c.drawCircle(point.x(),point.y(),12,p);p.setStyle(Paint.Style.FILL);
                        if(!coconut)break;
                    }else if(sample%4==0){
                        boolean solid=coconut||point.descending();
                        p.setColor(solid?0xb0102e2e:0x66102e2e);
                        c.drawCircle(point.x(),point.y(),solid?4.5f:3.5f,p);
                        p.setColor(solid?WHITE:0x99f6efd9);
                        c.drawCircle(point.x(),point.y(),solid?3:2,p);
                    }
                }
            }
            if(coconut){
                for(int i=0;i<g.coconutHits.length;i++){
                    float x=g.coconutX[i]+(g.coconutHits[i]==1?(float)Math.sin(g.elapsed*24)*3:0),y=g.coconutY[i]+g.coconutFall[i];
                    itemArt.draw(c,1,x,y+25,50,50);
                    if(g.coconutHits[i]==1){
                        box(c,x-21,y-52,x+21,y-29,9,0xdb102e2e);
                        p.setColor(GOLD);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);
                        c.drawArc(x-27,y-27,x+27,y+27,-90,360*g.coconutHitRemaining(i),false,p);
                        p.setStyle(Paint.Style.FILL);centered(c,"1/2",x,y-34,17,WHITE);
                    }
                }
            }else{
                p.setColor(0x45352613);
                c.drawOval(g.animalX-58,g.animalY+45,g.animalX+58,g.animalY+61,p);
                itemArt.draw(c,g.targetItem,g.animalX,g.animalY+57,135,120);
                if(g.other()!=null){
                    float ox=HarvestGame.otherX(g.elapsed),oy=HarvestGame.OTHER_Y;
                    p.setColor(0x45352613);
                    c.drawOval(ox-58,oy+45,ox+58,oy+61,p);
                    itemArt.draw(c,g.other().item(),ox,oy+57,135,120);
                }
            }
            float ax=g.flying?g.arrowX:HarvestGame.LAUNCH_X,ay=g.flying?g.arrowY:HarvestGame.LAUNCH_Y;
            if(coconut){
                p.setColor(0x62352613);
                c.drawOval(32,615,84,627,p);
                playerArt.idle(c,activity.engine,54,625);
                p.setColor(0xffb5b4a4);c.drawCircle(ax,ay,8,p);p.setColor(0xffe2d7ba);c.drawCircle(ax-2,ay-2,3,p);
            }else{
                double radians=Math.toRadians(g.angle);
                float handX=HarvestGame.LAUNCH_X+(float)Math.cos(radians)*28;
                float handY=HarvestGame.LAUNCH_Y-(float)Math.sin(radians)*28;
                playerArt.archer(c,activity.engine,handX,handY);
                playerArt.bow(c,g.angle,!g.flying&&!g.finished);
                if(g.flying||!g.finished){
                    float angle=g.flying?(float)Math.toDegrees(Math.atan2(g.arrowVY,g.arrowVX)):-g.angle;
                    playerArt.arrow(c,ax,ay,angle);
                }
            }
        }else{
            int count=net?7:1;
            for(int i=0;i<count;i++)if(!g.caught[i]){
                float fx=g.hooked?g.hookX:g.fishX[i],fy=g.hooked?g.hookY:g.fishY[i];
                itemArt.draw(c,net?(i%2==0?2:59):g.reward,fx,fy+31,100,76);
            }
            p.setColor(WHITE);p.setStrokeWidth(3);
            if(!net){
                playerArt.angler(c,activity.engine,139,52);
                playerArt.rod(c,139,52,g.hookX,g.hookY,g.hooked);
                p.setColor(WHITE);
                if(g.canHookFish()){
                    p.setColor(GOLD);p.setStyle(Paint.Style.STROKE);
                    c.drawCircle(g.hookX,g.hookY,24,p);p.setStyle(Paint.Style.FILL);
                }
                p.setStyle(Paint.Style.STROKE);
                p.setColor(INK);p.setStrokeWidth(6);
                c.drawArc(g.hookX-8,g.hookY-4,g.hookX+8,g.hookY+17,0,210,false,p);
                p.setColor(WHITE);p.setStrokeWidth(3);
                c.drawArc(g.hookX-8,g.hookY-4,g.hookX+8,g.hookY+17,0,210,false,p);p.setStyle(Paint.Style.FILL);
                box(c,586,12,688,56,18,0xdb102e2e);
                centered(c,g.rodSecondsLeft()+" mp",638,43,22,g.rodSecondsLeft()<=10?0xffffaa8a:WHITE);
            }else{
                float ny=g.dropping?g.netY:5;
                for(int pass=0;pass<2;pass++){
                    p.setColor(pass==0?0x99102e2e:WHITE);p.setStrokeWidth(pass==0?5:3);
                    for(int i=0;i<9;i++)c.drawLine(260+i*25,ny-25,260+i*25,ny+25,p);
                    for(int i=0;i<3;i++)c.drawLine(260,ny-25+i*25,460,ny-25+i*25,p);
                }
            }
        }
        harvestScenery.end(c,GOLD);
        c.restore();
        String button=g.finished?finishedHarvestButton():net?(g.dropping?"MERÍTÉS…":"MERÍTÉS")
                :coconut?(g.flying?"A KŐ REPÜL…":"DOBÁS"):ballistic?(g.flying?"A NYÍL REPÜL…":"LÖVÉS"):g.hooked?"HÚZD FEL!":"MEGAKASZTÁS";
        float jx=layout.stickX,jy=layout.stickY;
        if(wide){
            drawWideHarvestHud(c,g,heading,layout);
        }else{
            String status=ballistic?"SZÖG "+(int)g.angle+"°   ERŐ "+(int)g.power+"%   "+g.attempts+"/10 "+(coconut?"dobás":"lövés"):net?g.total+" / 10 hal     "+g.attempts+" / 5 merítés":g.hooked?"Kapás! Húzd fel a felszínre.":g.canHookFish()?"Most akaszd meg!":g.missedHook?"A horog mellément. Próbáld újra.":activity.engine.fishingSpotName().isEmpty()?"Vezesd a horgot a halhoz.":activity.engine.fishingSpotName()+" – vezesd a horgot a halhoz.";
            String hint=coconut?g.total+" / 5 kókusz · egy kókuszhoz két találat kell":net?"Egy burgonya egy teljes halászathoz.":ballistic?g.attempts>0&&!g.flying&&!g.finished?"Mellément. Állíts a szögön vagy az erőn.":"Az érintőkar elengedése megtartja a célzást.":"A felszínhez húzott hal a tarisznyába kerül.";
            fittedLabel(c,status,360,layout.top+640*layout.sy+29,660,21,WHITE);
            fittedLabel(c,hint,net?360:485,layout.action.bottom+39,net?650:418,16,0xffb9cdbb);
        }
        harvestButton(c,layout.back,"VISSZA",false);
        harvestButton(c,layout.action,button,true);
        if(!net&&!g.finished){
            p.setColor(0xff274e47);c.drawCircle(jx,jy,76,p);p.setColor(0xff58776a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(jx,jy,58,p);c.drawLine(jx-60,jy,jx+60,jy,p);c.drawLine(jx,jy-60,jx,jy+60,p);p.setStyle(Paint.Style.FILL);
            p.setColor(0xffe8d4a8);c.drawCircle(jx+joyX*34,jy+joyY*34,27,p);
            if(wide)box(c,jx-95,jy+82,jx+95,jy+121,14,0xe6102e2e);
            centered(c,ballistic?"↔ szög · ↕ erő":"↔ ↕ horog",jx,jy+105,19,0xffb9cdbb);
        }
        if(g.finished)drawHarvestResult(c,g,layout);
    }

    private void harvestButton(Canvas c,RectF hit,String label,boolean primary){label=Texts.t(label);
        boolean pressed=tapPointer>=0&&hit.contains(tapStartX,tapStartY)
                ||resultPointer>=0&&hit.contains(resultStartX,resultStartY);
        float inset=primary?0:8;
        float l=hit.left+inset,r=hit.right-inset,b=hit.bottom-inset;
        float top=hit.top+inset+(pressed?4:0);
        box(c,l-2,top-2,r+2,b+4,22,0x99081e1c);
        box(c,l,top,r,b,20,primary?0xffffe2a5:GOLD);
        box(c,l+2,top+2,r-2,b-2,18,primary?0xffad7036:0xff102e2e);
        box(c,l+2,top+2,r-2,b-(pressed?2:6),18,
                primary?(pressed?0xffdfa65d:GOLD):(pressed?0xff34645b:0xff1a403d));
        p.setTypeface(serif);
        float size=primary?25:21;
        p.setTextSize(size);
        p.setTextSize(size*Math.min(1,(r-l-20)/p.measureText(label)));
        p.setColor(primary?INK:WHITE);
        c.drawText(label,hit.centerX()-p.measureText(label)/2,
                (top+b-p.ascent()-p.descent())/2-(pressed?0:2),p);
        p.setTypeface(body);
    }

    private void drawWideHarvestHud(Canvas c,HarvestGame g,String heading,HarvestLayout layout){
        float side=layout.side,inner=side-54;
        boolean coconut=g.tool==HarvestGame.COCONUT,net=g.tool==HarvestGame.NET;
        String progress,tip;
        if(g.isBallistic()){
            progress=(coconut?g.total+"/5 kókusz · ":"")+g.attempts+"/10 "+(coconut?"dobás":"lövés");
            tip=coconut?"Két találat kell egy kókuszhoz.":"A lefelé tartó nyíl talál. Figyeld az arany kört!";
        }else if(net){
            progress=g.total+"/10 hal · "+g.attempts+"/5 merítés";
            tip="Meríts, amikor a halak a háló alatt úsznak!";
        }else{
            progress=activity.engine.fishingSpotName();
            tip=g.hooked?"Húzd fel a felszínre!":g.canHookFish()?"Most akaszd meg!":
                    g.missedHook?"Mellément. Próbáld újra!":"Húzd a horgot a halhoz!";
        }
        box(c,14,16,side-14,progress.isEmpty()?76:111,22,0xe6102e2e);
        fittedLabel(c,heading,side/2,55,inner,25,GOLD);
        if(!progress.isEmpty())fittedLabel(c,progress,side/2,90,inner,22,WHITE);
        if(g.finished)return;
        if(g.isBallistic()){
            float cy=layout.stickY-118;
            box(c,14,cy-24,side-14,cy+24,18,0xe6102e2e);
            fittedLabel(c,"Szög "+(int)g.angle+"°  ·  Erő "+(int)g.power+"%",side/2,cy+7,inner,21,WHITE);
        }
        RectF action=layout.action;
        float size=side<255?19:22;
        float top=action.top-36-lineCount(tip,inner,size)*(size+6);
        box(c,action.left,top,action.right,action.top-12,20,0xe6102e2e);
        wrapped(c,tip,action.left+13,top+size+9,inner,size,WHITE,5);
    }

    static String harvestHeading(HarvestGame game,boolean saveFailed){
        if(saveFailed)return "MENTÉSRE VÁR";
        if(!game.won)return "PRÓBÁLD ÚJRA";
        return switch(game.tool){
            case HarvestGame.COCONUT -> "SIKERES KÓKUSZSZÜRET";
            case HarvestGame.BOW -> "SIKERES VADÁSZAT";
            default -> "SIKERES FOGÁS";
        };
    }

    private void drawHarvestResult(Canvas c,HarvestGame game,HarvestLayout layout){
        String title=harvestHeading(game,harvestSaveFailed);
        String detail=harvestSaveFailed
            ?"Az eredmény mentése nem sikerült. Ellenőrizd a tárhelyet, majd próbáld újra."
            :harvestResult;
        float cx=logicalWidth/2;
        float available=Math.min(560,680*layout.sx-84);
        p.setTypeface(body);p.setTextSize(28);
        float titleWidth=p.measureText(title);
        p.setTextSize(23);
        float width=Math.min(available,Math.max(titleWidth,p.measureText(detail)));
        int lines=lineCount(detail,width,23);
        float height=82+29*lines;
        float top=layout.top+Math.min(120*layout.sy,(640*layout.sy-height)/2);
        float half=width/2+26;
        box(c,cx-half,top,cx+half,top+height,22,GOLD);
        box(c,cx-half+2,top+2,cx+half-2,top+height-2,20,0xff102e2e);
        fittedLabel(c,title,cx,top+43,width,28,GOLD);
        if(lines==1)centered(c,detail,cx,top+84,23,WHITE);
        else wrapped(c,detail,cx-width/2,top+84,width,23,WHITE,lines);
    }

    private void fittedLabel(Canvas c,String label,float x,float y,float width,float size,int color){label=Texts.t(label);
        p.setTypeface(body);p.setTextSize(size);
        centered(c,label,x,y,size*Math.min(1,width/p.measureText(label)),color);
    }

    private String finishedHarvestButton(){
        return harvestSaveFailed?"MENTÉS ÚJRA":"VISSZA A SZIGETRE";
    }

    private void rememberHarvest(HarvestGame game){
        if(game==shownHarvest)return;
        shownHarvest=game;harvestResult=null;harvestSaveFailed=false;
    }

    private boolean settleHarvest(HarvestGame game){
        rememberHarvest(game);
        resetInput();
        try {
            harvestResult=activity.settleHarvest();
            harvestSaveFailed=false;
        } catch(IOException e) {
            harvestSaveFailed=true;
        }
        invalidate();
        return !harvestSaveFailed;
    }

    boolean saveFinishedHarvestOnPause(){
        if(screen!=HARVEST)return false;
        HarvestGame active=activity.engine.harvest;
        if(active==null)return harvestResult!=null;
        if(!active.finished)return false;
        settleHarvest(active);
        return true;
    }

    public void closeHarvest(){
        HarvestGame active=activity.engine.harvest;
        if(active!=null){
            if(active.finished){
                if(!settleHarvest(active)||screen==DEAD)return;
            }else{
                activity.engine.cancelHarvest();
                activity.save();
            }
        }
        shownHarvest=null;harvestResult=null;harvestSaveFailed=false;
        screen=WORLD;lastFrame=0;resetInput();invalidate();
    }
    private boolean harvestTouch(MotionEvent event,int action,int index,int pointer,float x,float y){
        if(activity.paused)return true;
        HarvestGame g=activity.engine.harvest!=null?activity.engine.harvest:shownHarvest;if(g==null)return true;
        boolean down=action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN;
        boolean up=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP;
        HarvestLayout layout=harvestLayout;
        boolean actionArea=layout.action.contains(x,y),back=layout.back.contains(x,y);
        if(g.finished){
            // Only a press that begins on the result itself may dismiss it.
            // A button held through the finish, or a finger sliding onto the
            // button from elsewhere, must not hide the unseen result.
            joyPointer=hookPointer=-1;joyX=joyY=0;
            if(down&&(actionArea||back)&&resultPointer<0){
                resultPointer=pointer;resultStartX=x;resultStartY=y;
            }else if(up&&pointer==resultPointer){
                resultPointer=-1;
                if((actionArea||back)&&Math.hypot(x-resultStartX,y-resultStartY)<45){
                    if(actionArea&&activity.engine.harvest==g)settleHarvest(g);
                    else closeHarvest();
                }
            }
            return true;
        }
        float gx=layout.fieldX(x),gy=layout.fieldY(y);
        if(down){
            if(g.tool!=HarvestGame.NET&&Math.hypot(x-layout.stickX,y-layout.stickY)<=98&&joyPointer<0){
                joyPointer=pointer;joyOriginX=layout.stickX;joyOriginY=layout.stickY;updateJoystick(x,y);
            }else if((actionArea||back)&&tapPointer<0){tapPointer=pointer;tapStartX=x;tapStartY=y;}
            else if(g.tool==HarvestGame.ROD&&gy>=0&&gy<=640&&gx>=20&&gx<=700&&hookPointer<0){
                hookPointer=pointer;hookStartX=x;hookStartY=y;hookDragged=false;g.moveHook(gx,gy);
            }
        }else if(action==MotionEvent.ACTION_MOVE){
            int j=event.findPointerIndex(joyPointer);if(j>=0)updateJoystick(touchX(event.getX(j)),(event.getY(j)-getPaddingTop())/scale);
            int h=event.findPointerIndex(hookPointer);
            if(h>=0){
                float hx=touchX(event.getX(h)),hy=(event.getY(h)-getPaddingTop())/scale;
                hookDragged|=Math.hypot(hx-hookStartX,hy-hookStartY)>12;
                g.moveHook(layout.fieldX(hx),layout.fieldY(hy));
            }
        }else if(up){
            if(pointer==joyPointer){joyPointer=-1;joyX=joyY=0;}
            else if(pointer==hookPointer){
                hookPointer=-1;
                if(!hookDragged&&!g.hooked&&Math.hypot(x-hookStartX,y-hookStartY)<=12){
                    g.action();activity.feedback();
                }
            }
            else if(pointer==tapPointer){tapPointer=-1;if(Math.hypot(x-tapStartX,y-tapStartY)<45){if(back)closeHarvest();else if(actionArea){g.action();activity.feedback();}}}
        }
        if(g.finished&&activity.engine.harvest==g)settleHarvest(g);
        invalidate();return true;
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent event){
        int action=event.getActionMasked(),index=event.getActionIndex(),pointer=event.getPointerId(index);
        float x=touchX(event.getX(index)),y=(event.getY(index)-getPaddingTop())/scale;
        if(action==MotionEvent.ACTION_CANCEL){resetInput();return true;}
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
        if(screen==HARVEST)return harvestTouch(event,action,index,pointer,x,y);
        if(screen!=WORLD){
            if(action==MotionEvent.ACTION_UP){performClick();
                if(screen==TITLE){float first=menuTop();x-=menuLeft();
                    if(x>=214&&x<=506&&y>=first-72&&y<=first-12)activity.settings();
                    else if(x>=40&&x<=680&&y>=first&&y<=first+78){if(activity.hasSave())activity.confirmNewGame();else activity.start(false);}
                    else if(x>=40&&x<=680&&y>=first+94&&y<=first+166&&activity.hasSave())activity.start(true);
                }else{
                    if(mapBack.contains(x,y))closeMap();
                    else navigateFromMap(x,y);
                }invalidate();
            }return true;
        }
        if(activity.paused)return true;
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            if(x<230&&y>stickY()-109&&y<stickY()+81&&joyPointer<0){joyPointer=pointer;joyOriginX=112;joyOriginY=stickY();joyYaw=island==null?0:island.yaw();updateJoystick(x,y);}
            else if(tapPointer<0){
                tapPointer=pointer;tapStartX=x;tapStartY=y;pressedAction=worldActionAt(x,y);
                pressedHud=onHud(x,y);
                looking=island!=null&&island.camera.settled()&&pressedAction==null&&!pressedHud;
                if(looking)dragYaw=island.yaw();
            }
        }else if(action==MotionEvent.ACTION_MOVE){
            int j=event.findPointerIndex(joyPointer);if(j>=0)updateJoystick(touchX(event.getX(j)),(event.getY(j)-getPaddingTop())/scale);
            int t=event.findPointerIndex(tapPointer);
            if(t>=0&&looking&&island!=null){
                float dx=touchX(event.getX(t))-tapStartX;
                if(Math.abs(dx)>=40){island.camera.drag(dragYaw,dx);joyYaw=island.camera.heading();}
            }
        }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
            if(pointer==joyPointer){joyPointer=-1;joyX=joyY=0;}
            if(pointer==tapPointer){
                tapPointer=-1;
                WorldAction pressed=pressedAction;
                pressedAction=null;
                if(Math.hypot(x-tapStartX,y-tapStartY)<40){
                    performClick();
                    WorldAction current=worldActionAt(x,y);
                    if(pressed!=null&&pressed.equals(current))activity.performWorldAction(pressed);
                    else if(pressed==null&&current==null&&pressedHud==onHud(x,y))tap(x,y);
                }
            }
        }
        invalidate();return true;
    }
    private void updateJoystick(float x,float y){float dx=x-joyOriginX,dy=y-joyOriginY,len=(float)Math.hypot(dx,dy);float divisor=Math.max(58,len);joyX=dx/divisor;joyY=dy/divisor;}
    private void tap(float x,float y){
        GameEngine e=activity.engine;
        if(hud.mapHit(x,y)){openMap(-1);return;}
        int tab=hud.tab(x,y);
        if(tab>=0){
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
        if(statusBounds.contains(x,y)||noticeBounds.contains(x,y)){
            noticeSeconds=noticeSeconds>0?0:12;
            return;
        }
        if(e.afloat())return;
        if(island!=null&&island.loaded()){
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
        GameEngine e=activity.engine;
        int tile=e.wildlifeTapTarget(target);
        e.selected=e.objectAt(tile)>=0||e.coconutPalm(tile)?tile:-1;
        e.navigate(tile%180,tile/180);
    }
    @Override public boolean performClick(){super.performClick();activity.feedback();return true;}
}
