package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.os.Looper;
import android.graphics.*;
import android.view.*;
import java.io.*;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GameActivityTest {
    private static final int MAP_TOP=(1280-672)/2;
    // The game defaults to English; these tests assert Hungarian labels, so
    // pin the saved language to Hungarian before onCreate reads it.
    private GameActivity create(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").commit();
        return Robolectric.buildActivity(GameActivity.class).setup().get();
    }
    @Test public void defaultsToEnglishWithLanguageToggle(){
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        assertTrue(Texts.english);
        activity.settings();
        assertTrue(containsText(activity.panels.top(),"Settings"));
        assertNotNull(button(activity.panels.top(),"Language / Nyelv: English"));
        button(activity.panels.top(),"Language / Nyelv: English").performClick();
        assertFalse(Texts.english);
        assertTrue(containsText(activity.panels.top(),"Beállítások"));
        GameActivity reopened=Robolectric.buildActivity(GameActivity.class).setup().get();
        assertFalse(Texts.english);
        reopened.settings();
        button(reopened.panels.top(),"Nyelv / Language: Magyar").performClick();
        assertTrue(Texts.english);
        assertTrue(containsText(reopened.panels.top(),"Settings"));
        assertEquals("en",reopened.getSharedPreferences("game-settings",0).getString("language",""));
    }
    private Bitmap render(GameActivity a,int width,int height){
        GameView v=a.gameView;
        v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        v.layout(0,0,width,height);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);v.draw(new Canvas(bitmap));return bitmap;
    }
    private static final float LANDMARK_FLAG=30,FOCUS_FLAG=38;
    // Map landmarks and the focused target are the painted camp flag (item 17), centred on
    // the tile with its foot 8 px below it (GameView map drawing). Labels may cover a few
    // pixels and marker positions may round differently, so allow a small shift.
    private void assertMapFlag(String message,GameActivity a,Bitmap shot,float x,float y,float size){
        Bitmap expected=Bitmap.createBitmap(shot.getWidth(),shot.getHeight(),Bitmap.Config.ARGB_8888);
        a.gameView.itemArt.draw(new Canvas(expected),17,x,y+8,size,size);
        int left=Math.max(0,(int)(x-size/2)),right=Math.min(shot.getWidth(),(int)(x+size/2)+1);
        int top=Math.max(0,(int)(y+8-size)),bottom=Math.min(shot.getHeight(),(int)(y+8)+1);
        int solid=0,best=0;
        for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=3;dx++){
            int count=0,hits=0;
            for(int yy=top;yy<bottom;yy++)for(int xx=left;xx<right;xx++){
                int want=expected.getPixel(xx,yy);
                if(Color.alpha(want)<250)continue;
                count++;
                int sx=xx+dx,sy=yy+dy;
                if(sx<0||sy<0||sx>=shot.getWidth()||sy>=shot.getHeight())continue;
                int got=shot.getPixel(sx,sy);
                if(Math.abs(Color.red(got)-Color.red(want))+Math.abs(Color.green(got)-Color.green(want))
                    +Math.abs(Color.blue(got)-Color.blue(want))<=36)hits++;
            }
            solid=count;best=Math.max(best,hits);
        }
        assertTrue(message+": flag sprite has no solid pixels",solid>=20);
        assertTrue(message+": flag matched "+best+"/"+solid,best*10>=solid*7);
    }
    private void screenshot(String name,Bitmap bitmap)throws Exception {
        File dir=new File(System.getProperty("crusoe.artifacts", "build/verification"));dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
    }
    @Test public void itemArtReferenceForIslandModels()throws Exception {
        GameActivity activity=create();
        Bitmap sheet=Bitmap.createBitmap(10*150,12*152,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(sheet);
        canvas.drawColor(0xff20413f);
        Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);
        label.setTextSize(13);
        label.setColor(Color.WHITE);
        for(int id=0;id<120;id++){
            int x=id%10*150, y=id/10*152;
            activity.gameView.itemArt.draw(canvas,id,x+75,y+124,123,123);
            canvas.drawText(id+" "+activity.data.items[id].name,x+3,y+143,label);
        }
        screenshot("island-items",sheet);
        activity.start(false);
        activity.paused=true;
        GameEngine game=activity.engine;
        game.hour=10;
        game.x=14.5f;
        game.y=147.5f;
        game.say("");
        int center=147*180+14;
        game.objects[center+1]=10;   // Tent
        game.objects[center-1]=17;   // Campfire
        game.objects[center-181]=51; // Barrel
        game.objects[center-180]=61; // Rug
        game.selected=center+1;
        captureIslandViews(activity,"camp");
    }

    @Test public void oceanContinuesOutsideEveryIslandCorner()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.paused=true;
        GameEngine game=activity.engine;
        game.hour=12;
        game.say("");
        for(int[] size:new int[][]{{720,1500},{1500,720}}){
            int w=size[0],h=size[1];
            for(int dx:new int[]{-1,1})for(int dy:new int[]{-1,1}){
                game.x=dx<0?.5f:179.5f;
                game.y=dy<0?.5f:179.5f;
                activity.gameView.centerCamera();
                Bitmap frame=render(activity,w,h);
                if(dx<0&&dy<0)screenshot("ocean-edge-"+w,frame);
                // Beyond both map edges, clear of the HUD and player.
                int x=w/2+dx*158,y=(int)(h*.49f)+dy*133;
                int first=frame.getPixel(x,y),varying=0;
                for(int u=-18;u<=18;u++)for(int v=-18;v<=18;v++)
                    if(frame.getPixel(x+u,y+v)!=first)varying++;
                assertTrue("flat sea at "+w+" / "+dx+" / "+dy,varying>100);
                assertTrue(Color.blue(first)>Color.red(first)+50);
                frame.recycle();
            }
        }
    }

    @Test public void southBeachPilotCampAndLaunch()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.paused=true;
        GameEngine game=activity.engine;
        game.x=8.5f;
        game.y=148.5f;
        game.say("");
        int center=148*180+8;
        game.objects[center+1]=GameEngine.TENT_ITEM+1;
        game.objects[center-181]=GameEngine.CAMPFIRE_ITEM+1;
        game.objects[center+180]=6; // Item 5 on the sand.
        game.selected=center+180;
        for(int hour:new int[]{10,21}){
            game.hour=hour;
            captureIslandViews(activity,"pilot-"+hour);
        }
        game.hour=10;
        game.x=12.5f;
        game.y=144.5f;
        int boat=144*180+11;
        game.objects[boat]=GameEngine.RAFT_ITEM+1;
        game.selected=boat;
        captureIslandViews(activity,"pilot-raft");
        game.useRaft(boat,()->{});
        assertTrue(game.afloat());
        float start=game.y;
        for(int i=0;i<6;i++)game.update(.1f,0,-1);
        assertTrue(game.y<start);
        assertTrue(game.landingTile()>=0);
        game.useRaft(-1,()->{});
        assertFalse(game.afloat());
    }

    @Test public void hudComparisonOnTheSameBeach()throws Exception {
        captureBeach("beach",10,false);
    }

    @Test public void islandArtComparisonOnTheSameBeach()throws Exception {
        captureBeach("timber-day",10,true);
        captureBeach("timber-night",21,true);
    }

    private void captureBeach(String scene,int hour,boolean timber)throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        activity.paused=true;
        game.hour=hour;
        if(timber){game.x=8.5f;game.y=148.5f;}
        game.say("");
        int tile=(int)game.y*180+(int)game.x+1;
        game.objects[tile]=9;
        if(timber){
            game.objects[tile-182]=12; // Log and giant log are stored as item + 1.
            game.objects[tile-360]=94;
        }
        game.selected=tile;
        captureIslandViews(activity,scene);
    }

    @Test public void worldArtPathsWreckAndReefCrossing()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.paused=true;
        GameEngine game=activity.engine;
        game.hour=10;
        game.x=36.5f;game.y=26.5f;
        walkTo(game,36,24);
        captureIslandViews(activity,"world-jungle");
        game.x=63.5f;game.y=86.5f;
        walkTo(game,63,84);
        captureIslandViews(activity,"world-bamboo");
        int wreck=game.findObject(18);
        game.x=wreck%180+.5f;game.y=wreck/180+4.5f;
        walkTo(game,wreck%180,wreck/180+3);
        captureIslandViews(activity,"world-wreck");
        game.enterReef();
        captureIslandViews(activity,"world-harbor");
        walkTo(game,10,20);
        captureIslandViews(activity,"world-reef");
        int x=QuietReef.SHORTCUT_X,y=QuietReef.SHORTCUT_Y;
        walkTo(game,x,y-1);
        assertFalse(game.passable(x,y));
        IslandFrame frame=new IslandFrame();
        assertEquals(0,shortcutFlag(frame.update(game,0,0,1,15)));
        game.openReefShortcut(()->{});
        assertTrue(game.passable(x,y));
        assertEquals(2,shortcutFlag(frame.update(game,10,0,1,15)));
        assertFalse(new org.json.JSONObject(frame.update(game,20,0,1,15)).has("terrain"));
        walkTo(game,x,y+1);
        walkTo(game,x,y+3);
        captureIslandViews(activity,"world-log");
    }

    private int shortcutFlag(String frame)throws Exception {
        org.json.JSONObject snapshot=new org.json.JSONObject(frame);
        assertEquals("reef",snapshot.getString("area"));
        byte[] terrain=java.util.Base64.getDecoder().decode(snapshot.getString("terrain"));
        return terrain[(QuietReef.SHORTCUT_Y*QuietReef.SIZE+QuietReef.SHORTCUT_X)*3+2];
    }

    private void walkTo(GameEngine game,int x,int y){
        assertTrue("walk to "+x+","+y,game.navigate(x,y));
        finishWalking(game);
        assertEquals(x+.5f,game.x,0);
        assertEquals(y+.5f,game.y,0);
        game.say("");
    }

    private void captureIslandViews(GameActivity activity,String scene)throws Exception {
        captureIslandViews(activity,scene,0);
    }

    private void captureIslandViews(GameActivity activity,String scene,float yaw)throws Exception {
        GameView view=activity.gameView;
        GameEngine game=activity.engine;
        view.centerCamera();
        for(int[] size:new int[][]{{720,1500},{1500,720}}){
            int w=size[0],h=size[1];
            String name=scene+"-"+(w<h?"portrait":"landscape");
            screenshot(name,render(activity,w,h));
            Bitmap overlay=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            activity.paused=false;
            tap(activity,w-140,60);
            assertTrue(view.islandOpen());
            view.drawHUD(new Canvas(overlay),0);
            view.closeIsland();
            activity.paused=true;
            screenshot(name+"-hud",overlay);
            String frame=new IslandFrame().update(game,1000,yaw,1,h/48f);
            try(FileOutputStream file=new FileOutputStream(new File(System.getProperty("crusoe.artifacts"),name+".json"))){
                file.write(frame.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        }
    }

    @Test public void minimapKeepsSelectedTargetRouteAndCameraAcrossRotation(){
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        GameEngine game=activity.engine;
        render(activity,360,800);
        tap(activity,286,30);
        assertTrue(view.islandOpen());
        game.selected=game.findObject(8);
        int target=game.selected;
        game.route.addLast(target);
        tap(activity,340,95); // outer part of the circle
        assertEquals(GameView.MAP,view.screen);
        render(activity,800,360);
        activity.onBackPressed();
        assertTrue(view.islandOpen());
        assertEquals(target,game.selected);
        assertEquals(target,(int)game.route.peekLast());
        game.say("A mentést betöltöttem.");
        render(activity,800,360);
        assertFalse(view.onHud(615,190));
        assertTrue(view.onHud(103,282));
        tap(activity,52,141);
        assertEquals(GameView.MAP,view.screen);
        view.closeMap();
        view.closeIsland();
    }

    @Test public void goldActionPicksUpBranchAndVanishesOnEmptyBeach(){
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        Arrays.fill(game.objects,(byte)0);
        Arrays.fill(game.inventory,0);
        int tile=(int)game.y*180+(int)game.x+1;
        game.objects[tile]=9;
        game.selected=tile;
        Bitmap before=render(activity,360,800);
        tap(activity,249,716);
        assertEquals(1,game.inventory[8]);
        assertEquals(-1,game.objectAt(tile));
        Bitmap after=render(activity,360,800);
        assertRegionChanged(before,after,212,702,76,25);
        assertEquals(GameView.WORLD,activity.gameView.screen);
    }

    @Test public void campActionsRemainSeparateOnShortPortraitAndWideScreens()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int flag=game.findObject(17);
        game.x=flag%180+.5f;
        game.y=flag/180+1.5f;
        game.selected=flag;
        Arrays.fill(game.inventory,0);
        activity.gameView.centerCamera();
        for(int[] size:new int[][]{{720,960},{1600,720}}){
            int w=size[0],h=size[1];
            screenshot("camp-actions-"+w,render(activity,w,h));
            tap(activity,w-392,h-(w>h?66:168));
            assertTrue(containsText(activity.panels.top(),"Tábori tároló"));
            activity.onBackPressed();
            render(activity,w,h);
            tap(activity,w-212,h-(w>h?66:168));
            assertNotNull(activity.panels.top());
            assertFalse(containsText(activity.panels.top(),"Tábori tároló"));
            activity.onBackPressed();
        }
    }

    @Test public void launcherOpensOwnTitleAndTouchStartsGame()throws Exception {
        GameActivity a=create();
        assertEquals(GameView.TITLE,a.gameView.screen);
        Bitmap title=render(a,720,1280);screenshot("native-title",title);
        assertTrue(title.getPixel(360,1080)!=0);
        long now=android.os.SystemClock.uptimeMillis();
        a.gameView.onTouchEvent(MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,360,1070,0));
        a.gameView.onTouchEvent(MotionEvent.obtain(now,now+20,MotionEvent.ACTION_UP,360,1070,0));
        assertEquals(GameView.WORLD,a.gameView.screen);
        assertEquals(45+ExpansionCatalog.RECIPES.length,a.data.recipes.length);
        screenshot("native-game",render(a,720,1280));
    }
    @Test public void portraitAtTwoPhysicalResolutionsRendersAndMapShowsOriginalIsland()throws Exception {
        GameActivity a=create();a.start(false);
        Bitmap full=render(a,1080,2400);screenshot("native-game-1080x2400",full);
        assertNotEquals(0xff102e2e,full.getPixel(500,2395));
        a.gameView.screen=GameView.MAP;screenshot("native-map",render(a,720,1280));
        assertEquals(32400,a.data.layers[0].length);
    }
    @Test public void hudMetersKeepEmptyHalfAndFullValuesDistinct(){
        IslandHud hud=new IslandHud(null,null,null);
        Bitmap image=Bitmap.createBitmap(120,50,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        int color=0xff70c6d1;
        hud.meter(canvas,10,0,100,0,color);
        hud.meter(canvas,10,15,100,50,color);
        hud.meter(canvas,10,30,100,100,color);
        assertNotEquals(color,image.getPixel(20,5));
        assertEquals(color,image.getPixel(55,20));
        assertNotEquals(color,image.getPixel(65,20));
        assertEquals(color,image.getPixel(105,35));
    }

    @Test public void portraitStatusKeepsCentreClearWithWarningsAndNotices()throws Exception {
        GameActivity activity=create();activity.start(false);
        GameView view=activity.gameView;
        GameEngine game=activity.engine;
        game.energy=3;
        game.say("A mentést betöltöttem.");
        screenshot("native-portrait-lookout",render(activity,720,1280));
        assertTrue(view.onHud(100,50));
        assertTrue(view.onHud(100,125)); // Survival warning
        assertTrue(view.onHud(572,60));
        assertTrue(view.onHud(655,60));
        for(int y=15;y<300;y+=15)assertFalse(view.onHud(360,y));
        tap(activity,110,50);
        render(activity,720,1280);
        assertTrue(view.onHud(100,125));
        assertFalse(view.onHud(100,192));
        assertEquals("A mentést betöltöttem.",game.notice);
        tap(activity,110,50);
        render(activity,720,1280);
        assertTrue(view.onHud(100,192));
        view.setPadding(0,40,0,20);
        render(activity,1080,2400);
        tap(activity,858,130);
        assertTrue(view.islandOpen());
        render(activity,1080,2400);
        assertFalse(view.onHud(360,45));
        tap(activity,858,130);
        assertFalse(view.islandOpen());
        assertSame(game,activity.engine);
    }

    @Test public void portraitNoticesExpireAndIdenticalMessagesReappear(){
        GameActivity activity=create();activity.start(false);
        GameView view=activity.gameView;
        activity.engine.say("+1 Mangó");
        Bitmap bitmap=render(activity,360,640);
        assertTrue(view.onHud(80,168));
        Canvas canvas=new Canvas(bitmap);
        for(int i=0;i<56;i++){
            view.lastFrame=System.nanoTime()-110_000_000;
            view.draw(canvas);
        }
        assertFalse(view.onHud(80,168));
        assertTrue(view.onHud(80,70));
        activity.engine.say("+1 Mangó");
        view.draw(canvas);
        assertTrue(view.onHud(80,168));
    }

    @Test public void noticePillSitsBelowHudAndDoesNotDuplicateHudNotice(){
        GameActivity activity=create();activity.start(false);
        activity.engine.say("+1 Osztriga");
        activity.message("+1 Osztriga");
        assertEquals(View.GONE,activity.panels.noticeView().getVisibility());
        activity.message("A műveletet nem sikerült menteni. Próbáld újra.");
        assertEquals(View.VISIBLE,activity.panels.noticeView().getVisibility());
        assertTrue(GamePanels.noticeTopMarginDp(false)>=112);
        assertTrue(GamePanels.noticeTopMarginDp(true)>=92);
        android.widget.FrameLayout.LayoutParams position=(android.widget.FrameLayout.LayoutParams)activity.panels.noticeView().getLayoutParams();
        assertTrue(position.topMargin>0);
    }

    @Test public void rotateAndSwitchRendererKeepsTheSameGameAndTouchTargets()throws Exception {
        GameActivity activity=create();
        GameView view=activity.gameView;
        render(activity,1280,720);
        tap(activity,920,353);
        assertEquals(GameView.WORLD,view.screen);
        GameEngine game=activity.engine;
        game.inventory[3]=11;
        render(activity,1280,720);
        tap(activity,1146,60);
        assertTrue(view.islandOpen());
        render(activity,720,1280);
        assertTrue(view.islandOpen());
        tap(activity,572,60);
        assertFalse(view.islandOpen());
        assertSame(game,activity.engine);
        assertEquals(11,game.inventory[3]);
        render(activity,1600,720);
        tap(activity,103,282);
        assertEquals(GameView.MAP,view.screen);
        render(activity,1600,720);
        tap(activity,1142,626); // Centre of Vissza in the landscape side panel.
        assertEquals(GameView.WORLD,view.screen);
        screenshot("native-wide",render(activity,1600,720));
    }

    @Test public void landscapeSideMenuAndControlsRespectInsets()throws Exception {
        GameActivity activity=create();activity.start(false);
        GameView view=activity.gameView;
        view.setPadding(45,0,0,0);
        GameEngine game=activity.engine;
        game.energy=3;game.hour=20;
        game.say("A mentést betöltöttem.");
        Bitmap scene=render(activity,1280,545);
        screenshot("native-wide-inset",scene);
        // No bottom bar, and the world continues behind the left cutout.
        assertNotEquals(0xff102e2e,scene.getPixel(630,536));
        assertEquals(255,Color.alpha(scene.getPixel(8,270)));
        for(int i=0;i<3;i++){
            tap(activity,1231,201+i*71);
            assertNotNull(activity.panels.top());
            assertTrue(activity.panels.top().title.startsWith(new String[]{"Tarisznya","Készítés","Napló"}[i]));
            activity.onBackPressed();
            render(activity,1280,545);
        }
        tap(activity,123,213);
        assertEquals(GameView.MAP,view.screen);
        view.closeMap();
        render(activity,1280,545);
        tap(activity,1240,45);
        assertEquals("Pihenő",activity.panels.top().title);
        activity.onBackPressed();
        tap(activity,1179,45);
        assertTrue(view.islandOpen());
        render(activity,1280,545);
        tap(activity,1231,201);
        assertEquals("Tarisznya",activity.panels.top().title);
        activity.onBackPressed();
        tap(activity,1179,45);
        assertFalse(view.islandOpen());
    }

    @Test public void landscapeWorldAndNightTintAreIndependentOfHorizontalInsets(){
        GameActivity activity=create();activity.start(false);
        GameView view=activity.gameView;
        activity.paused=true;
        activity.engine.hour=20;
        Bitmap full=render(activity,1280,720);
        view.setPadding(60,0,0,0);
        Bitmap inset=render(activity,1280,720);
        // Include both the former seam and the player, excluding the HUD.
        assertTrue(Bitmap.createBitmap(full,245,280,779,180)
                .sameAs(Bitmap.createBitmap(inset,245,280,779,180)));
        activity.engine.hour=12;
        Bitmap day=render(activity,1280,720);
        assertRegionChanged(day,inset,0,280,58,80);
    }

    @Test public void islandFrameSendsOneTerrainAndTracksNativePickups()throws Exception {
        GameActivity activity=create();
        GameEngine game=activity.engine;
        IslandFrame frame=new IslandFrame();
        int knife=game.findObject(76);
        game.animation=3.5f;
        org.json.JSONObject start=new org.json.JSONObject(frame.update(game,0,0,0,15));
        assertEquals(3.5/8,start.getDouble("stride"),1e-6);
        assertEquals(game.x-.5,start.getDouble("x"),1e-5);
        assertEquals(game.passageTile(),start.getInt("passage"));
        game.selected=knife;
        assertEquals(180*180*3,java.util.Base64.getDecoder().decode(start.getString("terrain")).length);
        assertEquals(77,java.util.Base64.getDecoder().decode(start.getString("objects"))[knife]);
        game.objects[knife]=0;
        game.hour=18.25f;
        org.json.JSONObject changed=new org.json.JSONObject(frame.update(game,110,.7f,.5f,15));
        assertEquals(18.25,changed.getDouble("hour"),.001);
        assertEquals(.5,changed.getDouble("tilt"),.001);
        assertEquals(15,changed.getDouble("viewRows"),0);
        assertFalse(changed.has("first"));
        assertEquals(game.selected,changed.getInt("selected"));
        assertFalse(changed.has("terrain"));
        assertTrue(changed.getBoolean("objectDelta"));
        assertArrayEquals(new byte[]{(byte)(knife >>> 8), (byte)knife, 0},
                java.util.Base64.getDecoder().decode(changed.getString("objects")));
        assertFalse(new org.json.JSONObject(frame.update(game,220,0,0,15)).has("objects"));
        for (int i=0;i<129;i++) game.objects[i]=game.objects[i]==0 ? (byte)77 : 0;
        org.json.JSONObject bulk=new org.json.JSONObject(frame.update(game,330,0,0,15));
        assertFalse(bulk.has("objectDelta"));
        assertEquals(180*180,java.util.Base64.getDecoder().decode(bulk.getString("objects")).length);
        org.json.JSONObject reset=new org.json.JSONObject(frame.update(new GameEngine(activity.data),340,0,0,15));
        assertTrue(reset.has("terrain"));
        assertFalse(reset.has("objectDelta"));
        assertEquals(77,java.util.Base64.getDecoder().decode(reset.getString("objects"))[knife]);
    }

    @Test public void joystickMarkerTracksScreenTravelDuringCameraRotation(){
        IslandHud hud=new IslandHud(null,null,null);
        Bitmap image=Bitmap.createBitmap(200,200,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        hud.joystick(canvas,100,100,1,0,.04f,0,0);
        assertEquals(0xffffd182,image.getPixel(172,100));
        int thumb=image.getPixel(134,100);
        image.eraseColor(0);
        hud.joystick(canvas,100,100,1,0,.04f,0,-(float)Math.PI/2);
        assertEquals(0xffffd182,image.getPixel(100,28));
        assertNotEquals(0xffffd182,image.getPixel(172,100));
        assertEquals(thumb,image.getPixel(134,100));
        image.eraseColor(0);
        hud.joystick(canvas,100,100,1,0,0,0,0);
        assertNotEquals(0xffffd182,image.getPixel(172,100));
    }

    @Test public void joystickTouchMovesPlayerWithoutDesktopOrJavaMeRuntime()throws Exception {
        GameActivity a=create();a.start(false);render(a,720,1280);
        GameEngine e=a.engine;
        // Find two adjacent free tiles and use a real pointer gesture.
        outer:for(int y=1;y<179;y++)for(int x=1;x<177;x++)if(e.passable(x,y)&&e.passable(x+1,y)){e.x=x+.5f;e.y=y+.5f;break outer;}
        float before=e.x;
        long now=android.os.SystemClock.uptimeMillis();
        a.gameView.onTouchEvent(MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,164,1119,0));
        for(int n=0;n<8;n++){a.gameView.lastFrame=System.nanoTime()-50_000_000;render(a,720,1280);}
        screenshot("joystick-travel",render(a,720,1280));
        a.gameView.onTouchEvent(MotionEvent.obtain(now,now+500,MotionEvent.ACTION_UP,164,1119,0));
        assertTrue(e.x>before+.2);
    }

    @Test public void driveUsesNetworkWithoutBroadFileAccess()throws Exception {
        GameActivity a=create();
        String[] permissions=a.getPackageManager().getPackageInfo(a.getPackageName(),
                android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions;
        assertTrue(Arrays.asList(permissions).contains(android.Manifest.permission.INTERNET));
        assertFalse(Arrays.asList(permissions).contains(android.Manifest.permission.MANAGE_EXTERNAL_STORAGE));
    }
    @Test public void reliefMapUsesClassicCoordinatesAndOnlyAppearsInTiltedView()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.openMap(-1);
        Bitmap classic=render(activity,720,1280);
        view.closeMap();
        render(activity,720,1280);
        tap(activity,572,60);
        assertTrue(view.islandOpen());
        tap(activity,615,190);
        assertEquals(GameView.MAP,view.screen);
        Bitmap relief=render(activity,720,1280);
        screenshot("native-relief",relief);
        assertRegionChanged(classic,relief,90,MAP_TOP+90,480,480);
        assertTrue(relief.sameAs(render(activity,720,1280)));
        int saw=activity.engine.findObject(78);
        float x=24+(saw%180+.5f)*672/180,y=MAP_TOP+(saw/180+.5f)*672/180;
        assertMapFlag("Relief saw",activity,relief,x,y,LANDMARK_FLAG);
        tap(activity,x,y);
        assertEquals(saw,activity.engine.selected);
        assertFalse(activity.engine.route.isEmpty());
        assertTrue(view.islandOpen());
        view.openMap(-1);
        screenshot("native-relief-wide",render(activity,1280,720));
        view.closeIsland();
        Bitmap flat=render(activity,720,1280);
        assertEquals(classic.getPixel(180,MAP_TOP+230),flat.getPixel(180,MAP_TOP+230));
    }

    @Test public void wideMapRoutesFromVisibleMarkerAndClosesFromSidePanel()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.openMap(-1);
        render(activity,720,1280);
        view.setPadding(45,0,0,0);
        Bitmap wide=render(activity,1325,720);
        screenshot("native-map-wide",wide);
        int saw=activity.engine.findObject(78);
        float x=45+124+(saw%180+.5f)*672/180,y=24+(saw/180+.5f)*672/180;
        assertMapFlag("Wide saw",activity,wide,x,y,LANDMARK_FLAG);
        tap(activity,x,y);
        assertEquals(GameView.WORLD,view.screen);
        assertEquals(saw,activity.engine.selected);
        assertFalse(activity.engine.route.isEmpty());
        view.openMap(-1);
        render(activity,1325,720);
        tap(activity,1030,620);
        assertEquals(GameView.WORLD,view.screen);
        assertFalse(activity.engine.route.isEmpty());
    }

    @Test public void mapTapRouteSurvivesReturningToGameAndStartsWalking() {
        GameActivity a=create();a.start(false);GameEngine e=a.engine;
        outer:for(int yy=1;yy<179;yy++)for(int xx=1;xx<177;xx++)if(e.passable(xx,yy)&&e.passable(xx+1,yy)){e.x=xx+.5f;e.y=yy+.5f;break outer;}
        float before=e.x;int tx=(int)e.x+1,ty=(int)e.y;
        a.gameView.screen=GameView.MAP;render(a,720,1280);
        float mx=24+(tx+.5f)/180*672,my=MAP_TOP+(ty+.5f)/180*672;
        long now=android.os.SystemClock.uptimeMillis();
        a.gameView.onTouchEvent(MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,mx,my,0));
        a.gameView.onTouchEvent(MotionEvent.obtain(now,now+20,MotionEvent.ACTION_UP,mx,my,0));
        assertEquals(GameView.WORLD,a.gameView.screen);assertFalse(e.route.isEmpty());
        render(a,720,1280); // First frame has delta=0 after leaving the map.
        assertFalse(e.route.isEmpty());
        for(int n=0;n<8;n++){a.gameView.lastFrame=System.nanoTime()-50_000_000;render(a,720,1280);}
        assertTrue(e.x>before+.2);
    }
    @Test public void nativeSaveLoadsThroughContinueAction()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.inventory[76]=1;a.engine.food=63;a.engine.direction=2;
        int target=a.engine.findObject(8);assertTrue(target>=0);
        a.engine.selected=target;a.engine.route.add(target);assertTrue(a.save());

        GameActivity restarted=create();
        assertTrue(restarted.hasSave());restarted.start(true);
        assertEquals(1,restarted.engine.inventory[76]);assertEquals(63,restarted.engine.food,.001);
        assertEquals(2,restarted.engine.direction);assertEquals(target,restarted.engine.selected);
        assertTrue(restarted.engine.route.isEmpty());
    }
    @Test public void continueOffersRecoveryWithoutOverwritingCorruptSaveUntilConfirmed()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.engine.food=63;
        activity.returnToTitle();
        File primary=activeSave(activity,SaveBackup.PRIMARY);
        byte[] corrupt={1,2,3};
        Files.write(primary.toPath(),corrupt);

        activity.start(true);
        GamePanels.Panel dialog=activity.panels.top();
        pressDialogButton(dialog,"Mégsem");
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(GameView.TITLE,activity.gameView.screen);
        assertArrayEquals(corrupt,Files.readAllBytes(primary.toPath()));

        activity.start(true);
        dialog=activity.panels.top();
        pressDialogButton(dialog,"Visszaállítás");
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(GameView.WORLD,activity.gameView.screen);
        GameEngine reloaded=new GameEngine(activity.data);
        reloaded.load(activeSave(activity,SaveBackup.PRIMARY));
        assertEquals(63,reloaded.food,.001);
    }

    @Test public void checkpointAloneEnablesContinueAndProtectsAgainstRestart()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.returnToTitle();
        File primary=activeSave(activity,SaveBackup.PRIMARY);
        Files.delete(primary.toPath());
        assertTrue(activity.hasSave());
        render(activity,720,1280);

        tap(activity,360,1070);
        assertEquals("Új kaland",latestPanelTitle(activity));
        activity.panels.top().dismiss();
        tap(activity,360,1164);
        assertEquals("Mentés helyreállítása",latestPanelTitle(activity));
        assertFalse(primary.exists());
    }

    private CharSequence latestPanelTitle(GameActivity activity){
        return activity.panels.top().title;
    }

    @Test public void coldStartKeepsCommittedPairWhenNextPublicationWasInterrupted()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.engine.inventory[12]=1;
        activity.engine.food=64;
        assertTrue(activity.save());
        File root=activity.getFilesDir();
        SaveBackup.Snapshot before=activity.localBackup();
        File current=SaveBackup.activeDirectory(root);
        int slot=current.getName().endsWith("0")?1:0;
        File staged=new File(root,"save-slot-"+slot);
        assertTrue(staged.isDirectory()||staged.mkdir());
        activity.engine.inventory[12]=4;
        activity.engine.food=38;
        byte[] unpublished=activity.engine.encodeSave();
        Files.write(new File(staged,SaveBackup.PRIMARY).toPath(),unpublished);
        Files.write(new File(staged,SaveBackup.CHECKPOINT).toPath(),unpublished);
        // Power loss after the replacement pointer was written, before it was published.
        Files.write(new File(root,"active-save-slot.new").toPath(),new byte[]{(byte)slot});

        GameActivity restarted=create();
        assertTrue(before.sameSaves(restarted.localBackup()));
        restarted.start(true);
        assertEquals(1,restarted.engine.inventory[12]);
        assertEquals(64,restarted.engine.food,0);
        restarted.engine.inventory[12]=2;
        assertTrue(restarted.save());
        GameActivity saved=create();
        saved.start(true);
        assertEquals(2,saved.engine.inventory[12]);
    }

    private File activeSave(GameActivity activity,String name)throws IOException {
        return new File(SaveBackup.activeDirectory(activity.getFilesDir()),name);
    }

    // Fixture written against the 0.7.5 layout, independently of the current writer.
    private byte[] writeV1(GameEngine game)throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        out.writeInt(0x43535631);
        out.writeUTF(game.data.sourceHash);
        out.writeFloat(game.x);out.writeFloat(game.y);out.writeFloat(game.hour);
        out.writeInt(game.day);
        out.writeFloat(game.health);out.writeFloat(game.food);
        out.writeFloat(game.water);out.writeFloat(game.energy);
        // CSV1 predates the expansion. Its inventory always has 120 slots.
        for(int i=0;i<120;i++)out.writeInt(game.inventory[i]);
        out.write(game.objects);
        long[] events=game.seen.toLongArray();
        out.writeLong(events.length==0?0:events[0]);
        java.util.zip.CRC32 crc=new java.util.zip.CRC32();
        crc.update(bytes.toByteArray());
        out.writeLong(crc.getValue());
        return bytes.toByteArray();
    }

    private File blockNextCheckpoint(GameActivity activity)throws IOException {
        File root=activity.getFilesDir();
        File active=SaveBackup.activeDirectory(root);
        File next=new File(root,active.getName().equals("save-slot-0")?"save-slot-1":"save-slot-0");
        Files.createDirectories(next.toPath());
        File checkpoint=new File(next,SaveBackup.CHECKPOINT);
        Files.deleteIfExists(checkpoint.toPath());
        Files.createDirectory(checkpoint.toPath());
        return checkpoint;
    }

    @Test public void interruptedPairWriteKeepsTheLegacySaveAndRetriesFromTheSameState()throws Exception {
        GameActivity activity=create();
        File legacy=new File(activity.getFilesDir(),SaveBackup.PRIMARY);
        activity.engine.food=64;
        Files.write(legacy.toPath(),writeV1(activity.engine));
        byte[] previous=Files.readAllBytes(legacy.toPath());
        File blocked=blockNextCheckpoint(activity);

        activity.start(true);
        assertEquals(64,activity.engine.food,0);
        activity.engine.food=32;
        assertFalse(activity.save());
        assertEquals(activity.getFilesDir(),SaveBackup.activeDirectory(activity.getFilesDir()));
        assertArrayEquals(previous,Files.readAllBytes(legacy.toPath()));
        assertArrayEquals(previous,activity.localBackup().primary());
        assertNull(activity.localBackup().checkpoint());
        activity.returnToTitle();
        assertEquals(GameView.WORLD,activity.gameView.screen);

        Files.delete(blocked.toPath());
        assertTrue(activity.save());
        assertArrayEquals(previous,Files.readAllBytes(legacy.toPath()));
        assertArrayEquals(activity.localBackup().primary(),activity.localBackup().checkpoint());
        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(32,restarted.engine.food,0);
    }

    @Test public void failedMinigameStartKeepsBaitUntilTheNewSaveCanBeCommitted()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        shore(activity.engine,5);
        Arrays.fill(activity.engine.objects,(byte)0);
        activity.engine.inventory[14]=1;
        activity.engine.inventory[90]=2;
        assertTrue(activity.save());
        SaveBackup.Snapshot before=activity.localBackup();
        File blocked=blockNextCheckpoint(activity);
        render(activity,720,1280);

        tap(activity,500,1112);
        assertEquals(GameView.WORLD,activity.gameView.screen);
        assertNull(activity.engine.harvest);
        assertEquals(2,activity.engine.inventory[90]);
        assertTrue(before.sameSaves(activity.localBackup()));

        Files.delete(blocked.toPath());
        tap(activity,500,1112);
        assertEquals(GameView.HARVEST,activity.gameView.screen);
        assertEquals(1,activity.engine.inventory[90]);
        GameEngine persisted=new GameEngine(activity.data);
        persisted.load(activity.localBackup().primary());
        assertEquals(1,persisted.inventory[90]);
    }
    @Test public void newBackupSuggestsTimestampedName(){
        GameActivity a=create();
        a.start(false);
        a.returnToTitle();
        a.settings();
        pressDialogButton(a.panels.top(),"Új mentésfájl");
        android.content.Intent intent=Shadows.shadowOf(a).getNextStartedActivityForResult().intent;
        assertEquals(android.content.Intent.ACTION_CREATE_DOCUMENT,intent.getAction());
        String name=intent.getStringExtra(android.content.Intent.EXTRA_TITLE);
        assertTrue(name,name.matches("Crusoe_[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{2}-[0-9]{2}-[0-9]{2}[.]crusoe"));
    }

    @Test public void titleAndPauseSettingsReturnToCurrentGame()throws Exception {
        GameActivity a=create();
        screenshot("home-portrait",render(a,720,1500));
        screenshot("home-landscape",render(a,1500,720));
        tap(a,1140,270);
        assertEquals("Beállítások",a.panels.top().title);
        screenshot("home-settings",renderPanels(a,720,1500));
        View manual=button(a.panels.top(),"Kézi");
        View file=button(a.panels.top(),"Fájl választása");
        int[] cameraPos=new int[2],filePos=new int[2];
        manual.getLocationInWindow(cameraPos);
        file.getLocationInWindow(filePos);
        assertTrue(filePos[1]>cameraPos[1]);
        screenshot("compass-wide",renderPanels(a,1500,720));
        manual.getLocationInWindow(cameraPos);
        file.getLocationInWindow(filePos);
        assertTrue(filePos[0]>=cameraPos[0]+manual.getWidth());
        renderPanels(a,720,1500);
        file.getLocationInWindow(filePos);
        manual.getLocationInWindow(cameraPos);
        assertEquals(cameraPos[0],filePos[0]);
        a.onBackPressed();
        assertNull(a.panels.top());
        a.start(false);
        GameEngine original=a.engine;
        render(a,720,1500);
        tap(a,675,60);
        screenshot("home-pause",renderPanels(a,720,1500));
        button(a.panels.top(),"Beállítások").performClick();
        assertTrue(a.paused);
        button(a.panels.top(),"Nyelv / Language: Magyar").performClick();
        assertTrue(containsText(a.panels.top(),"Settings"));
        a.onBackPressed();
        assertTrue(containsText(a.panels.top(),"Resting"));
        assertTrue(a.paused);
        a.onBackPressed();
        assertFalse(a.paused);
        assertSame(original,a.engine);
    }

    @Test public void cameraModesPersistAcrossMenusAndRestart()throws Exception {
        GameActivity a=create();
        a.settings();
        GamePanels.Panel settings=a.panels.top();
        assertEquals(100,a.cameraSensitivity());
        android.widget.SeekBar sensitivity=settings.findViewWithTag("camera-sensitivity");
        sensitivity.setProgress(sensitivity.getMax());
        assertEquals(200,a.cameraSensitivity());
        assertTrue(button(settings,"Követés").isSelected());
        button(settings,"Kézi").performClick();
        assertTrue(button(settings,"Kézi").isSelected());
        assertFalse(button(settings,"Követés").isSelected());
        settings.dismiss();

        GameActivity resumed=create();
        assertFalse(resumed.autoCamera());
        assertEquals(200,resumed.cameraSensitivity());
        resumed.start(false);
        render(resumed,720,1500);
        tap(resumed,580,60);
        assertTrue(resumed.gameView.islandOpen());
        render(resumed,720,1500);
        tap(resumed,675,60);
        GamePanels.Panel pause=resumed.panels.top();
        screenshot("compass-camera",renderPanels(resumed,720,1500));
        assertTrue(button(pause,"Kézi").isSelected());
        button(pause,"Beállítások").performClick();
        android.widget.SeekBar other=resumed.panels.top().findViewWithTag("camera-sensitivity");
        other.setProgress(0);
        button(resumed.panels.top(),"Követés").performClick();
        resumed.onBackPressed();
        assertSame(pause,resumed.panels.top());
        assertEquals(50,resumed.cameraSensitivity());
        assertEquals(0,((android.widget.SeekBar)pause.findViewWithTag("camera-sensitivity")).getProgress());
        assertTrue(button(pause,"Követés").isSelected());
        assertTrue(resumed.autoCamera());
        assertFalse(button(pause,"Kézi").isSelected());
        button(pause,"Játék folytatása").performClick();
        assertTrue(resumed.gameView.islandOpen());
        assertTrue(create().autoCamera());
    }

    @Test public void graphicsTierPersistsAndReloadsTheOpenIsland()throws Exception {
        GameActivity a=create();
        assertEquals("medium",a.graphics().level());
        a.settings();
        GamePanels.Panel settings=a.panels.top();
        assertTrue(button(settings,"Közepes").isSelected());
        button(settings,"Alacsony").performClick();
        assertEquals("low",a.graphics().level());
        assertTrue(button(settings,"Alacsony").isSelected());
        assertFalse(button(settings,"Közepes").isSelected());
        assertFalse(a.gameView.islandOpen());
        settings.dismiss();

        GameActivity b=create();
        assertEquals("low",b.graphics().level());
        b.start(false);
        render(b,720,1500);
        tap(b,580,60);
        assertTrue(b.gameView.islandOpen());
        android.webkit.WebView first=page(b.panels);
        assertTrue(Shadows.shadowOf(first).getLastLoadedUrl().endsWith("index.html?quality=low"));
        GameEngine game=b.engine;
        b.settings();
        screenshot("graphics-settings",renderPanels(b,720,1500));
        button(b.panels.top(),"Ultra").performClick();
        android.webkit.WebView second=page(b.panels);
        assertNotSame(first,second);
        assertTrue(Shadows.shadowOf(second).getLastLoadedUrl().endsWith("index.html?quality=ultra"));
        // The page is served from the APK whatever the tier in its address.
        android.webkit.WebResourceResponse index=Shadows.shadowOf(second).getWebViewClient()
                .shouldInterceptRequest(second,request(second.getUrl()));
        assertEquals("text/html",index.getMimeType());
        assertTrue(b.gameView.islandOpen());
        assertSame(game,b.engine);
        b.onBackPressed();
        render(b,720,1500);
        // A page that dies before its first frame falls back to the usual tier.
        assertTrue(Shadows.shadowOf(second).getWebViewClient().onRenderProcessGone(second,null));
        assertEquals("medium",b.graphics().level());
        assertTrue(b.gameView.islandOpen());
        assertTrue(Shadows.shadowOf(page(b.panels)).getLastLoadedUrl().endsWith("index.html?quality=medium"));
    }

    @Test public void unknownGraphicsTierMeansMedium(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit()
                .putString("graphicsQuality","extreme").commit();
        GameActivity a=Robolectric.buildActivity(GameActivity.class).setup().get();
        assertEquals("medium",a.graphics().level());
    }

    private static android.webkit.WebView page(android.view.ViewGroup panels){
        for(int i=0;i<panels.getChildCount();i++)
            if(panels.getChildAt(i) instanceof android.webkit.WebView web)return web;
        throw new AssertionError("no island page");
    }

    private static android.webkit.WebResourceRequest request(String url){
        return new android.webkit.WebResourceRequest(){
            @Override public android.net.Uri getUrl(){return android.net.Uri.parse(url);}
            @Override public boolean isForMainFrame(){return true;}
            @Override public boolean isRedirect(){return false;}
            @Override public boolean hasGesture(){return false;}
            @Override public String getMethod(){return "GET";}
            @Override public java.util.Map<String,String> getRequestHeaders(){return java.util.Map.of();}
        };
    }

    @Test public void cameraModesRespectLegacySettingInEnglish(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit()
                .putBoolean("autoCamera",false).commit();
        GameActivity a=Robolectric.buildActivity(GameActivity.class).setup().get();
        a.settings();
        assertEquals("Turn sensitivity",a.panels.top().findViewWithTag("camera-sensitivity").getContentDescription());
        assertTrue(button(a.panels.top(),"Manual").isSelected());
        button(a.panels.top(),"Follow").performClick();
        assertTrue(button(a.panels.top(),"Follow").isSelected());
        assertTrue(a.autoCamera());
    }

    @Test public void titleSettingsRememberSoundAndVibrationAndOpenDocumentPicker(){
        GameActivity a=create();render(a,720,1280);tap(a,360,1000);
        GamePanels.Panel dialog=a.panels.top();
        View content=dialog;
        android.widget.Switch sound=(android.widget.Switch)button(content,"Hang");
        android.widget.Switch vibration=(android.widget.Switch)button(content,"Rezgés");
        assertTrue(sound.isChecked());assertTrue(vibration.isChecked());
        sound.setChecked(false);assertFalse(sound.isChecked());assertTrue(vibration.isChecked());
        vibration.setChecked(false);dialog.dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();
        a.settings();dialog=a.panels.top();
        content=dialog;
        assertFalse(((android.widget.Switch)button(content,"Hang")).isChecked());
        assertFalse(((android.widget.Switch)button(content,"Rezgés")).isChecked());
        button(content,"Fájl választása").performClick();
        android.content.Intent intent=Shadows.shadowOf(a).getNextStartedActivityForResult().intent;
        assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT,intent.getAction());
        assertTrue(intent.hasCategory(android.content.Intent.CATEGORY_OPENABLE));
    }

    @Test public void cloudDriveRequiresConsentAndStopsWhenUnlinked()throws Exception {
        GameActivity a=create();
        android.app.job.JobScheduler jobs=a.getSystemService(android.app.job.JobScheduler.class);
        a.start(false);a.returnToTitle();
        assertNull(jobs.getPendingJob(4071));
        a.settings();
        pressDialogButton(a.panels.top(),"Google Drive · Felhőmentés");
        assertNotNull(button(a.panels.top(),"Bejelentkezés és automatikus mentés"));
        a.panels.top().cancel();
        a.panels.top().dismiss();
        DriveBackupJob.link(a,new DriveStore.Profile("one","test@example.org"));
        a.start(true);a.returnToTitle();
        assertNotNull(jobs.getPendingJob(4071));
        SaveBackup.Snapshot before=a.localBackup();
        a.settings();
        pressDialogButton(a.panels.top(),"Google Drive · Felhőmentés");
        pressDialogButton(a.panels.top(),"Fiók leválasztása");
        pressDialogButton(a.panels.top(),"Leválasztás");
        assertNull(jobs.getPendingJob(4071));
        assertFalse(DriveBackupJob.prefs(a).contains("email"));
        assertTrue(before.sameSaves(a.localBackup()));
    }

    @Test public void cloudDriveRoundTripUsesPrivateFolderAndRejectsBrokenDownload()throws Exception {
        GameActivity a=create();a.start(false);a.returnToTitle();
        SaveBackup.Snapshot save=a.localBackup();
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        save.writeTo(out);
        byte[] raw=out.toByteArray();
        java.util.List<String> methods=new java.util.ArrayList<>();
        DriveStore store=new DriveStore((method,url,type,body)->{
            methods.add(method);
            if(method.equals("POST")){
                assertTrue(url.endsWith("uploadType=multipart"));
                String content=new String(body,java.nio.charset.StandardCharsets.ISO_8859_1);
                assertTrue(content.contains("appDataFolder"));
                assertTrue(content.contains("crusoe-save-local"));
                assertTrue(content.contains(new String(raw,java.nio.charset.StandardCharsets.ISO_8859_1)));
            }else if(method.equals("PATCH")){
                assertTrue(url.endsWith("/id1?uploadType=media"));
                assertArrayEquals(raw,body);
            }else if(url.contains("spaces=appDataFolder")){
                return "{\"files\":[{\"name\":\"crusoe-save-local\",\"id\":\"id1\",\"modifiedTime\":\"2026-01-01T00:00:00Z\"}]}".getBytes();
            }else if(url.endsWith("/id1?alt=media"))return raw;
            return new byte[0];
        });
        store.upload(null,"local",save);
        DriveStore.Copy own=DriveStore.ownCopy(store.copies(),"local");
        assertNotNull(own);
        store.upload(own,"local",save);
        assertTrue(save.sameSaves(store.download(own,a.data)));
        assertEquals(Arrays.asList("POST","GET","PATCH","GET"),methods);
        DriveStore broken=new DriveStore((m,u,t,b)->new byte[]{42});
        assertThrows(IOException.class,()->broken.download(own,a.data));
    }

    @Test public void cloudDriveRefusesOtherAccountsAndInstallations()throws Exception {
        org.json.JSONObject user=new org.json.JSONObject().put("sub","one")
                .put("email_verified",true).put("email","test@example.org");
        assertEquals("one",DriveStore.verify(user,"").sub());
        assertThrows(IOException.class,()->DriveStore.verify(user,"two"));
        user.put("email_verified",false);
        assertThrows(IOException.class,()->DriveStore.verify(user,"one"));
        DriveStore.Copy other=new DriveStore.Copy("abc",DriveStore.PREFIX+"other","2026-01-01T00:00:00Z");
        assertNull(DriveStore.ownCopy(Arrays.asList(other),"here"));
        assertSame(other,DriveStore.ownCopy(Arrays.asList(other),"other"));
        assertThrows(IOException.class,()->new DriveStore("fake").upload(other,"here",null));
    }

    @Test public void saveFileControlsStayInPlaceAndDetachKeepsLocalSave()throws Exception {
        GameActivity a=create();
        a.settings();
        GamePanels.Panel initial=a.panels.top();
        assertTrue(button(initial,"Fájl választása").isEnabled());
        assertFalse(button(initial,"Új mentésfájl").isEnabled());
        assertFalse(button(initial,"Szinkronizálás").isEnabled());
        assertFalse(button(initial,"Fájl leválasztása").isEnabled());
        ((android.widget.Switch)button(initial,"Hang")).setChecked(false);
        initial.dismiss();
        a.start(false);a.returnToTitle();
        SaveBackup.Snapshot before=a.localBackup();
        a.getSharedPreferences("game-settings",0).edit()
            .putString("backupDocument","content://example.test/backup").apply();
        a.settings();
        GamePanels.Panel linked=a.panels.top();
        assertTrue(button(linked,"Új mentésfájl").isEnabled());
        assertTrue(button(linked,"Szinkronizálás").isEnabled());
        renderPanels(a,720,1280);
        int[] pos=new int[2];
        button(linked,"Szinkronizálás").getLocationInWindow(pos);
        pressDialogButton(linked,"Fájl leválasztása");
        GamePanels.Panel detached=a.panels.top();
        renderPanels(a,720,1280);
        int[] after=new int[2];
        button(detached,"Szinkronizálás").getLocationInWindow(after);
        assertArrayEquals(pos,after);
        assertFalse(button(detached,"Szinkronizálás").isEnabled());
        assertFalse(button(detached,"Fájl leválasztása").isEnabled());
        assertFalse(((android.widget.Switch)button(detached,"Hang")).isChecked());
        assertTrue(((android.widget.Switch)button(detached,"Rezgés")).isChecked());
        assertTrue(before.sameSaves(a.localBackup()));
    }

    @Test public void backupRoundTripKeepsLivingCheckpointAndRejectsBrokenSnapshot()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;a.save();
        a.engine.health=0;a.checkGameOver();a.returnToTitle();
        SaveBackup.Snapshot original=a.localBackup();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        original.writeTo(bytes);
        SaveBackup.Snapshot restored=SaveBackup.readFrom(new ByteArrayInputStream(bytes.toByteArray()),a.data);
        assertTrue(original.sameSaves(restored));
        File directory=SaveBackup.restore(a.getFilesDir(),restored,a.data);
        a.useSaveDirectory(directory);
        assertEquals(directory,SaveBackup.activeDirectory(a.getFilesDir()));
        assertTrue(restored.sameSaves(a.localBackup()));

        assertThrows(IOException.class,()->SaveBackup.restore(a.getFilesDir(),
            new SaveBackup.Snapshot(original.savedAt(),original.primary(),original.primary()),a.data));
        assertThrows(IOException.class,()->SaveBackup.readFrom(new ByteArrayInputStream(
            Arrays.copyOf(bytes.toByteArray(),bytes.size()-3)),a.data));
        assertEquals(directory,SaveBackup.activeDirectory(a.getFilesDir()));
        assertTrue(restored.sameSaves(a.localBackup()));
        a.start(true);assertEquals(GameView.DEAD,a.gameView.screen);
        a.restoreCheckpoint();assertEquals(64,a.engine.food,0);assertFalse(a.engine.isDead());
    }

    @Test public void continueSavesPreviouslyBackedUpV1GameWithCurrentDefaults()throws Exception {
        GameActivity activity=create();
        GameEngine archived=new GameEngine(activity.data);
        archived.day=9;
        archived.food=62;
        archived.inventory[8]=7;
        archived.seen.set(3);
        byte[] oldSave=writeV1(archived);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        new SaveBackup.Snapshot(1700000000000L,oldSave,oldSave).writeTo(bytes);
        SaveBackup.Snapshot imported=SaveBackup.readFrom(new ByteArrayInputStream(bytes.toByteArray()),activity.data);
        SaveBackup.restore(activity.getFilesDir(),imported,activity.data);

        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(9,restarted.engine.day);
        assertEquals(62,restarted.engine.food,0);
        assertEquals(7,restarted.engine.inventory[8]);
        assertTrue(restarted.engine.seen.get(3));
        assertEquals(0,restarted.engine.direction);
        assertEquals(-1,restarted.engine.selected);
        SaveBackup.Snapshot migrated=restarted.localBackup();
        assertEquals(0x43535635,new DataInputStream(new ByteArrayInputStream(migrated.primary())).readInt());
        assertArrayEquals(migrated.primary(),migrated.checkpoint());
    }

    @Test public void continuePublishesPendingResultWrittenByV1BeforeMigrating()throws Exception {
        GameActivity activity=create();
        GameEngine previous=new GameEngine(activity.data);
        File root=activity.getFilesDir();
        byte[] oldSave=writeV1(previous);
        Files.write(new File(root,SaveBackup.PRIMARY).toPath(),oldSave);
        Files.write(new File(root,SaveBackup.CHECKPOINT).toPath(),oldSave);
        previous.inventory[42]=1;
        int target=previous.findObject(42);assertTrue(target>=0);
        previous.objects[target]=0;
        byte[] oldResult=writeV1(previous);
        File pending=new File(root,SaveBackup.PENDING_HARVEST);
        try(OutputStream output=new FileOutputStream(pending)){
            new SaveBackup.Snapshot(1700000000000L,oldResult,oldResult).writeTo(output);
        }

        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(1,restarted.engine.inventory[42]);
        assertEquals(-1,restarted.engine.objectAt(target));
        assertFalse(pending.exists());
        assertEquals(0x43535635,new DataInputStream(
            new ByteArrayInputStream(restarted.localBackup().primary())).readInt());
        restarted.start(true);
        assertEquals(1,restarted.engine.inventory[42]);
    }

    @Test public void missingSawOpensHighlightedMapAndStartsRouteOnlyWhenTapped(){
        GameActivity activity=create();
        activity.start(false);
        render(activity,720,1280);
        int saw=activity.engine.findObject(78);
        assertTrue(saw>=0);
        tap(activity,655,1112);
        GamePanels.Panel crafting=activity.panels.top();
        crafting.findViewWithTag("recipe:94").performClick();
        GamePanels.Panel recipe=activity.panels.top();
        recipe.findViewWithTag("tool-map:78").performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(recipe.isShowing());
        assertFalse(crafting.isShowing());
        assertEquals(GameView.MAP,activity.gameView.screen);
        assertTrue(activity.engine.route.isEmpty());
        assertEquals(0,activity.engine.inventory[78]);
        Bitmap highlighted=renderPanels(activity,720,1280);
        float x=24+(saw%180+.5f)*672/180,y=MAP_TOP-activity.panels.mapInset()/2f+(saw/180+.5f)*672/180;
        assertMapFlag("Highlighted saw",activity,highlighted,x,y,FOCUS_FLAG);
        tap(activity,x,y);
        assertEquals(GameView.WORLD,activity.gameView.screen);
        assertEquals(saw,activity.engine.selected);
        assertFalse(activity.engine.route.isEmpty());

        activity.engine.objects[saw]=0;
        activity.engine.inventory[78]=1;
        activity.crafting();
        crafting=activity.panels.top();
        crafting.findViewWithTag("recipe:94").performClick();
        recipe=activity.panels.top();
        assertNull(recipe.findViewWithTag("tool-map:78"));
    }

    @Test public void unreachableIslandLandmarksStayHighlightedAndMapAllowsAnotherDestination(){
        GameActivity activity=create();
        activity.start(false);
        render(activity,720,1280);
        tap(activity,615,190);
        GameEngine game=activity.engine;

        for(int item:new int[]{79,80,96,18}){
            String missing=item==79||item==80?"Puskapor":"tutaj";
            int tile=game.findObject(item);
            assertTrue(tile>=0);
            float x=24+(tile%180+.5f)*672/180,y=MAP_TOP+(tile/180+.5f)*672/180;
            Bitmap overview=render(activity,720,1280);
            assertMapFlag("Landmark "+item,activity,overview,x,y,LANDMARK_FLAG);

            tap(activity,x,y);
            assertEquals(GameView.MAP,activity.gameView.screen);
            assertTrue(game.notice,game.notice.contains(missing));
            assertTrue(game.route.isEmpty());
            Bitmap focused=render(activity,720,1280);
            assertMapFlag("Focused "+item,activity,focused,x,y,FOCUS_FLAG);
        }

        int saw=game.findObject(78);
        tap(activity,24+(saw%180+.5f)*672/180,MAP_TOP+(saw/180+.5f)*672/180);
        assertEquals(GameView.WORLD,activity.gameView.screen);
        assertEquals(saw,game.selected);
        assertFalse(game.route.isEmpty());

        activity.gameView.openMap(-1);
        tap(activity,615,MAP_TOP-50);
        assertEquals(GameView.WORLD,activity.gameView.screen);
    }

    @Test public void journalWaypointFailureKeepsJournalOpenWithReason(){
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int px=(int)game.x,py=(int)game.y;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)
            if(dx!=0||dy!=0)game.objects[(py+dy)*180+px+dx]=22; // Rock ring.
        activity.journal();
        GamePanels.Panel journal=activity.panels.top();
        pressDialogButton(journal,"Út a késhez");
        assertTrue(journal.isShowing());
        assertTrue(game.notice,game.notice.contains("akadály"));
        assertTrue(game.route.isEmpty());
    }

    @Test public void mapFocusSurvivesTheFocusedObjectDisappearing(){
        GameActivity activity=create();
        activity.start(false);
        int saw=activity.engine.findObject(78);
        assertTrue(saw>=0);
        activity.gameView.openMap(saw);
        activity.engine.objects[saw]=0;
        render(activity,720,1280);
        tap(activity,24+(saw%180+.5f)*672/180,MAP_TOP+(saw/180+.5f)*672/180);
        assertEquals(GameView.MAP,activity.gameView.screen);
    }

    @Test public void repairedRaftIconMatchesDeckAndLeavesClearCorners(){
        ItemArt art=create().gameView.itemArt;
        Bitmap world=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888);
        Bitmap icon=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888);
        art.draw(new Canvas(world),GameEngine.RAFT_ITEM,60,120,120,120);
        var drawable=art.icon(GameEngine.RAFT_ITEM);
        drawable.setBounds(0,0,120,120);drawable.draw(new Canvas(icon));
        assertTrue(icon.sameAs(world));
        assertEquals(0,world.getPixel(1,1));
        assertEquals(0,world.getPixel(118,118));
        assertTrue(android.graphics.Color.alpha(world.getPixel(54,48))>240);
        for(int x:new int[]{52,60,68})assertTrue(android.graphics.Color.alpha(world.getPixel(x,96))>220);
    }

    @Test public void repairedRaftCanLaunchSailReloadDockAndBoardAgain()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        GameData.Recipe recipe=activity.data.recipe(GameEngine.RAFT_ITEM);
        int wreck=game.findObject(recipe.context);
        assertTrue(wreck>=0);
        int shore=wreck-180;
        assertEquals(7.5f,game.x,0);
        assertEquals(147.5f,game.y,0);
        render(activity,720,1280);
        tap(activity,615,190);
        assertEquals(GameView.MAP,activity.gameView.screen);
        screenshot("native-wreck-map",render(activity,720,1280));
        tap(activity,24+(wreck%180+.5f)/180*672+45,MAP_TOP+(wreck/180+.5f)/180*672-15);
        assertEquals(GameView.WORLD,activity.gameView.screen);
        assertEquals(wreck,game.selected);
        assertTrue(game.route.contains(84*180+82));
        boolean bridgeShown=false;
        for(int frame=0;frame<3000&&!game.route.isEmpty();frame++){
            game.update(.1f,0,0);
            if(!bridgeShown&&(int)game.x==82&&(int)game.y==84){
                activity.gameView.centerCamera();
                screenshot("native-footbridge",render(activity,720,1280));
                bridgeShown=true;
            }
        }
        assertTrue(bridgeShown);
        assertTrue(game.route.isEmpty());
        assertEquals(shore,(int)game.y*180+(int)game.x);
        activity.gameView.centerCamera();
        screenshot("native-broken-raft",render(activity,720,1280));
        assertFalse(game.missing(recipe).isEmpty());
        for(int[] part:recipe.ingredients)game.inventory[part[0]]+=part[1];
        assertFalse(game.missing(recipe).isEmpty());
        for(int[] tool:recipe.tools)game.inventory[tool[0]]+=tool[1];
        assertTrue(game.missing(recipe).isEmpty());

        render(activity,720,1280);
        tap(activity,500,1112);
        GamePanels.Panel crafting=activity.panels.top();
        crafting.findViewWithTag("recipe:94").performClick();
        GamePanels.Panel details=activity.panels.top();
        button(details,"Elkészítés").performClick();
        activity.panels.top().dismiss();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(GameEngine.RAFT_ITEM,game.objectAt(wreck));
        assertEquals(wreck,game.selected);
        for(int[] part:recipe.ingredients)assertEquals(0,game.inventory[part[0]]);
        for(int[] tool:recipe.tools)assertEquals(tool[1],game.inventory[tool[0]]);

        File blocked=blockNextCheckpoint(activity);
        screenshot("native-moored-raft",render(activity,720,1280));
        tap(activity,500,1112);
        assertFalse(game.afloat());
        assertEquals(GameEngine.RAFT_ITEM,game.objectAt(wreck));
        assertEquals(shore,(int)game.y*180+(int)game.x);
        Files.delete(blocked.toPath());

        tap(activity,500,1112);
        assertTrue(game.afloat());
        assertEquals(-1,game.findObject(GameEngine.RAFT_ITEM));
        assertFalse(game.navigate(shore%180,shore/180));
        for(int i=0;i<8;i++)game.update(.1f,0,-1);
        assertEquals(wreck,(int)game.y*180+(int)game.x); // Steering cannot replace docking.
        // Move along the water with the normal joystick.
        render(activity,720,1280);
        touch(activity,MotionEvent.ACTION_DOWN,43,1119);
        tick(activity,8);
        touch(activity,MotionEvent.ACTION_UP,43,1119);
        int water=(int)game.y*180+(int)game.x;
        assertEquals(wreck-1,water);
        assertTrue(activity.save());
        screenshot("native-raft",render(activity,720,1280));

        GameActivity restarted=create();
        restarted.start(true);
        GameEngine loaded=restarted.engine;
        assertTrue(loaded.afloat());
        assertEquals(water,(int)loaded.y*180+(int)loaded.x);
        render(restarted,720,1280);
        tap(restarted,500,1112);
        assertFalse(loaded.afloat());
        assertEquals(water-180,(int)loaded.y*180+(int)loaded.x);
        assertEquals(water,loaded.findObject(GameEngine.RAFT_ITEM));

        tap(restarted,500,1112);
        assertTrue(loaded.afloat());
        assertEquals(-1,loaded.findObject(GameEngine.RAFT_ITEM));
    }

    @Test public void driftwoodCoveRoundTripPersistsBothAreas()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int wreck=game.findObject(84);
        game.x=wreck%180+.5f;game.y=wreck/180-.5f;
        GameData.Recipe recipe=activity.data.recipe(GameEngine.RAFT_ITEM);
        for(int[] part:recipe.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]=tool[1];
        assertTrue(game.craft(GameEngine.RAFT_ITEM).startsWith("Elkészült"));
        assertFalse(game.atSeaPassage());
        activity.gameView.centerCamera();
        render(activity,720,1280);
        tap(activity,500,1112);
        assertTrue(game.afloat());
        steer(activity,180,1119,21);
        steer(activity,112,1187,13);
        assertTrue(game.atSeaPassage());
        byte[] islandAfterLaunch=game.objects.clone();

        File blocked=blockNextCheckpoint(activity);
        float islandX=game.x,islandY=game.y;
        tap(activity,500,1112);
        assertFalse(game.inCove());
        assertFalse(game.visitedCove());
        assertTrue(game.afloat());
        assertEquals(islandX,game.x,0);assertEquals(islandY,game.y,0);
        assertTrue(game.notice.contains("menteni"));
        Files.delete(blocked.toPath());

        tap(activity,500,1112);
        assertTrue(game.inCove());
        assertTrue(game.visitedCove());
        assertTrue(game.afloat());
        assertEquals("Köss ki az Uszadék-öbölben",JourneyJournal.current(game).title());
        assertEquals(12.5f,game.x,0);assertEquals(19.5f,game.y,0);
        steer(activity,112,1050,29);
        assertTrue(game.landingTile()>=0);
        assertFalse(game.atSeaPassage());
        tap(activity,500,1112);
        assertFalse(game.afloat());
        int moored=game.findObject(GameEngine.RAFT_ITEM);
        assertTrue(moored>=0);
        int sailcloth=game.findObject(12);
        assertTrue(sailcloth>=0);
        assertFalse(game.atSeaPassage());

        render(activity,720,1280);
        tap(activity,615,190);
        assertEquals(GameView.MAP,activity.gameView.screen);
        screenshot("native-driftwood-cove-map",render(activity,720,1280));
        tap(activity,24+(sailcloth%180+.5f)/24*672,MAP_TOP+(sailcloth/180+.5f)/24*672);
        assertEquals(GameView.WORLD,activity.gameView.screen);
        assertEquals(sailcloth,game.selected);
        finishWalking(game);
        assertTrue(game.near(sailcloth,1.8f));
        activity.gameView.centerCamera();
        screenshot("native-driftwood-cove",render(activity,720,1280));
        tap(activity,500,1112);
        assertEquals(1,game.inventory[12]);
        assertEquals(-1,game.findObject(12));

        GameActivity resumed=create();
        resumed.start(true);
        GameEngine cove=resumed.engine;
        assertTrue(cove.inCove());
        assertFalse(cove.afloat());
        assertEquals(1,cove.inventory[12]);
        assertEquals(-1,cove.findObject(12));
        assertEquals(moored,cove.findObject(GameEngine.RAFT_ITEM));
        assertArrayEquals(islandAfterLaunch,cove.objects);
        cove.hour=3.999f;
        cove.update(.1f,0,0);
        assertTrue(cove.hour>=4);
        assertEquals(-1,cove.findObject(12));
        assertEquals(13,cove.objectAt(5*180+14));
        assertEquals(13,cove.objectAt(6*180+13));
        assertTrue(JourneyJournal.current(cove).guidance().contains("2 darab"));

        render(resumed,720,1280);
        tap(resumed,615,190);
        tap(resumed,24+(moored%180+.5f)/24*672,MAP_TOP+(moored/180+.5f)/24*672);
        finishWalking(cove);
        assertEquals(moored,cove.selected);
        assertTrue(cove.raftRequirement(moored).isEmpty());
        tap(resumed,500,1112);
        assertTrue(cove.afloat());
        steer(resumed,112,1187,27);
        assertTrue(cove.atSeaPassage());
        tap(resumed,500,1112);
        assertFalse(cove.inCove());
        assertTrue(cove.visitedCove());
        assertArrayEquals(islandAfterLaunch,cove.objects);
        assertEquals("Kelj át az Uszadék-öbölbe",JourneyJournal.current(cove).title());

        GameActivity backOnIsland=create();
        backOnIsland.start(true);
        GameEngine island=backOnIsland.engine;
        assertFalse(island.inCove());
        assertTrue(island.visitedCove());
        assertTrue(island.afloat());
        assertEquals(1,island.inventory[12]);
        render(backOnIsland,720,1280);
        tap(backOnIsland,500,1112);
        assertTrue(island.inCove());
        assertEquals(-1,island.findObject(12)); // The island save retains the cove's empty salvage site.
        steer(backOnIsland,112,1050,29);
        tap(backOnIsland,500,1112);
        assertFalse(island.afloat());
        for(int remaining=2;remaining>0;remaining--){
            GamePanels.Panel guide=openJourneyJournal(backOnIsland);
            assertTrue(containsText(guide,remaining+" darab"));
            pressDialogButton(guide,"Út a készlethez");
            finishWalking(island);
            assertEquals(13,island.objectAt(island.selected));
            tap(backOnIsland,500,1112);
        }
        assertEquals(2,island.inventory[13]);
        GamePanels.Panel returnGuide=openJourneyJournal(backOnIsland);
        assertTrue(containsText(returnGuide,"Térj vissza a szigetre"));
        pressDialogButton(returnGuide,"Út a tutajhoz");
        finishWalking(island);
        tap(backOnIsland,500,1112);
        assertTrue(island.afloat());
        steer(backOnIsland,112,1187,27);
        assertTrue(island.atSeaPassage());
        tap(backOnIsland,500,1112);
        assertFalse(island.inCove());
        assertEquals("Köss ki a szigeten",JourneyJournal.current(island).title());
        steer(backOnIsland,44,1119,21);
        steer(backOnIsland,112,1050,14);
        int shore=island.landingTile();
        int mooring=(int)island.y*180+(int)island.x;
        assertTrue(shore>=0);
        assertTrue(island.near(wreck,2f));
        tap(backOnIsland,500,1112);
        assertFalse(island.afloat());
        assertEquals(mooring,island.findObject(GameEngine.RAFT_ITEM));
        assertEquals(shore,(int)island.y*180+(int)island.x);
        GameActivity landed=create();
        landed.start(true);
        assertEquals(mooring,landed.engine.findObject(GameEngine.RAFT_ITEM));
        GamePanels.Panel complete=openJourneyJournal(landed);
        assertTrue(containsText(complete,"Visszaértél az Uszadék-öbölből"));
        assertTrue(containsText(complete,"A délkeleti parton puskapor vár."));
        pressDialogButton(complete,"Térkép megnyitása");
        assertEquals(GameView.MAP,landed.gameView.screen);
        Bitmap overview=renderPanels(landed,720,1280);
        for(int item:new int[]{92,22,23}){
            int tile=landed.engine.findObject(item);
            assertTrue(tile>=0);
            float x=24+(tile%180+.5f)*672/180;
            float y=MAP_TOP-landed.panels.mapInset()/2f+(tile/180+.5f)*672/180;
            assertMapFlag("Landmark "+item,landed,overview,x,y,LANDMARK_FLAG);
        }

        landed.onBackPressed();
        landed.engine.inventory[22]=1; // Check the journal after the first navigation tool is found.
        assertTrue(landed.save());
        GameActivity explored=create();
        explored.start(true);
        GamePanels.Panel next=openJourneyJournal(explored);
        assertTrue(containsText(next,"Szerezd meg a puskaport"));
        pressDialogButton(next,"Kalózhajó receptje");
        assertEquals("Kalózhajó",explored.panels.top().title);
        assertNotNull(explored.panels.top().findViewWithTag("tool-map:79"));

        explored.onBackPressed();
        explored.engine.inventory[92]=1;
        assertEquals("Gyűjtsd be a kalózhajó eszközeit",JourneyJournal.current(explored.engine).title());
        for(int item:new int[]{23,79,80})explored.engine.inventory[item]=1;
        assertEquals(10,JourneyJournal.current(explored.engine).recipe().item);
        explored.engine.inventory[10]=1;
        assertEquals(117,JourneyJournal.current(explored.engine).recipe().item);
        explored.engine.inventory[117]=1;
        assertEquals(116,JourneyJournal.current(explored.engine).recipe().item);
        explored.engine.inventory[116]=1;
        assertEquals(118,JourneyJournal.current(explored.engine).recipe().item);
        explored.engine.inventory[118]=1;
        explored.engine.inventory[116]=0;
        assertEquals(116,JourneyJournal.current(explored.engine).recipe().item);
        explored.engine.inventory[116]=1;
        GamePanels.Panel sailGuide=openJourneyJournal(explored);
        assertTrue(containsText(sailGuide,"Készíts nagy vitorlát"));
        pressDialogButton(sailGuide,"Nagy vitorla receptje");
        GamePanels.Panel sail=explored.panels.top();
        assertTrue(containsText(sail,"04:00"));
        View clothMarker=sail.findViewWithTag("ingredient-map:12");
        assertNotNull(clothMarker);
        assertTrue(clothMarker.performClick());
        assertEquals(GameView.MAP,explored.gameView.screen);
        Bitmap beachMap=render(explored,720,1280);
        int cloth=explored.engine.findObject(12);
        float markerX=24+(cloth%180+.5f)*672/180;
        float markerY=MAP_TOP+(cloth/180+.5f)*672/180;
        assertMapFlag("Cloth",explored,beachMap,markerX,markerY,FOCUS_FLAG);
        explored.onBackPressed();

        explored.engine.inventory[54]=1;
        assertEquals("Gyűjts anyagot a hajótesthez",JourneyJournal.current(explored.engine).title());
        for(int[] part:explored.data.recipe(19).ingredients)explored.engine.inventory[part[0]]=part[1];
        assertEquals("Keresd fel a kalózhajóroncsot",JourneyJournal.current(explored.engine).title());
    }

    private GameActivity landInCove()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int wreck=game.findObject(84);
        game.x=wreck%180+.5f;game.y=wreck/180-.5f;
        GameData.Recipe recipe=activity.data.recipe(GameEngine.RAFT_ITEM);
        for(int[] part:recipe.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]=tool[1];
        assertTrue(game.craft(GameEngine.RAFT_ITEM).startsWith("Elkészült"));
        game.useRaft(wreck,()->{});
        for(int i=0;i<10;i++)game.update(.1f,1,0);
        for(int i=0;i<6;i++)game.update(.1f,0,1);
        assertTrue(game.atSeaPassage());
        game.crossSeaPassage(()->{});
        for(int i=0;i<14;i++)game.update(.1f,0,-1);
        assertTrue(game.landingTile()>=0);
        game.useRaft(-1,()->{});
        assertFalse(game.afloat());
        assertTrue(game.coveLowTide());
        return activity;
    }

    @Test public void worldArtFordAtBothTides()throws Exception {
        GameActivity activity=landInCove();
        activity.paused=true;
        GameEngine game=activity.engine;
        int x=DriftwoodCove.FORD_WEST,y=DriftwoodCove.FORD_ROW;
        walkTo(game,x-1,y);
        assertTrue(game.passable(x,y));
        captureIslandViews(activity,"world-low",-(float)Math.PI/2);
        game.hour=11.999f;
        game.update(.1f,0,0);
        assertFalse(game.passable(x,y));
        game.say("");
        captureIslandViews(activity,"world-high",-(float)Math.PI/2);
    }

    @Test public void coveTideReroutesWalkingAndRestoresTheSavedPhase()throws Exception {
        GameActivity activity=landInCove();
        GameEngine game=activity.engine;

        int west=DriftwoodCove.FORD_WEST,east=DriftwoodCove.FORD_EAST,row=DriftwoodCove.FORD_ROW;
        int fordTile=row*180+west;
        int headland=east+1;
        assertTrue(game.passable(west,row));
        assertTrue(game.passable(east,row));
        activity.gameView.centerCamera();
        render(activity,720,1280);
        tap(activity,615,190);
        assertEquals(GameView.MAP,activity.gameView.screen);
        Bitmap low=render(activity,720,1280);
        screenshot("native-cove-low-tide",low);
        tapCoveTile(activity,headland,row);
        assertTrue(game.route.contains(fordTile));
        game.hour=11.999f;
        game.update(.1f,0,0);
        assertFalse(game.coveLowTide());
        assertFalse(game.passable(west,row));
        assertFalse(game.passable(east,row));
        assertFalse(game.route.contains(fordTile));
        assertTrue(game.route.contains(12*180+headland));
        assertTrue(game.notice.contains("felső ösvényen"));
        finishWalking(game);
        assertEquals(headland+.5f,game.x,0);
        assertEquals(row+.5f,game.y,0);

        tap(activity,615,190);
        Bitmap high=render(activity,720,1280);
        screenshot("native-cove-high-tide",high);
        int fordPixelX=24+west*28+10,fordPixelY=MAP_TOP+row*28+10;
        assertNotEquals(low.getPixel(fordPixelX,fordPixelY),high.getPixel(fordPixelX,fordPixelY));
        tapCoveTile(activity,west,row);
        assertEquals(GameView.MAP,activity.gameView.screen);
        assertTrue(game.route.isEmpty());
        assertTrue(game.notice.contains("víz alatt"));
        assertTrue(game.navigate(west-1,row));
        finishWalking(game);
        game.hour=17.999f;
        game.update(.1f,0,0);
        assertTrue(game.coveLowTide());
        assertTrue(game.navigate(east,row));
        finishWalking(game);
        assertTrue(activity.save());

        GameActivity resumed=create();
        resumed.start(true);
        GameEngine loaded=resumed.engine;
        assertTrue(loaded.inCove());
        assertTrue(loaded.coveLowTide());
        assertEquals(east+.5f,loaded.x,0);
        assertEquals(row+.5f,loaded.y,0);
        int day=loaded.day;
        loaded.hour=23.999f;
        loaded.update(.1f,0,0);
        assertFalse(loaded.coveLowTide());
        assertEquals(day+1,loaded.day);
        assertEquals(headland+.5f,loaded.x,0);
        assertEquals(row+.5f,loaded.y,0);
        assertTrue(loaded.notice.contains("száraz partra"));
        assertTrue(loaded.navigate(west-1,row));
    }

    private void tapCoveTile(GameActivity activity,int x,int y){
        float tile=672f/DriftwoodCove.SIZE;
        tap(activity,24+(x+.5f)*tile,MAP_TOP+(y+.5f)*tile);
    }

    @Test public void documentSyncLetsPlayerCancelUploadAndRestoreDifferentSaves()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;a.returnToTitle();
        SaveBackup.Snapshot local=a.localBackup();
        GameEngine other=new GameEngine(a.data);other.food=35;
        File otherFile=new File(a.getCacheDir(),"other.save");other.save(otherFile);
        byte[] otherSave=Files.readAllBytes(otherFile.toPath());
        SaveBackup.Snapshot remote=new SaveBackup.Snapshot(1700000000000L,otherSave,otherSave);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();remote.writeTo(bytes);
        java.util.concurrent.atomic.AtomicReference<byte[]> stored=
            new java.util.concurrent.atomic.AtomicReference<>(bytes.toByteArray());
        android.net.Uri uri=android.net.Uri.parse("content://example.test/Crusoe-mentes.crusoe");
        org.robolectric.shadows.ShadowContentResolver resolver=Shadows.shadowOf(a.getContentResolver());
        resolver.registerInputStreamSupplier(uri,()->new ByteArrayInputStream(stored.get()));
        resolver.registerOutputStreamSupplier(uri,()->new ByteArrayOutputStream(){
            @Override public void close(){stored.set(toByteArray());}
        });
        android.content.Intent result=new android.content.Intent().setData(uri)
            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                |android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        a.onActivityResult(SaveSync.OPEN_BACKUP,android.app.Activity.RESULT_OK,result);
        GamePanels.Panel choice=waitForDialog(a,"Melyik mentést tartod meg?");
        pressDialogButton(choice,"Mégsem");
        assertTrue(local.sameSaves(a.localBackup()));
        assertArrayEquals(bytes.toByteArray(),stored.get());

        GamePanels.Panel settings=waitForDialog(a,"Beállítások");
        button(settings,"Szinkronizálás").performClick();
        choice=waitForDialog(a,"Melyik mentést tartod meg?");
        pressDialogButton(choice,"Helyi feltöltése");
        settings=waitForDialog(a,"Beállítások");
        assertTrue(local.sameSaves(SaveBackup.readFrom(new ByteArrayInputStream(stored.get()),a.data)));

        stored.set(bytes.toByteArray());
        button(settings,"Szinkronizálás").performClick();
        choice=waitForDialog(a,"Melyik mentést tartod meg?");
        pressDialogButton(choice,"Visszaállítás");
        waitForDialog(a,"Beállítások");
        a.start(true);
        assertEquals(35,a.engine.food,0);
    }

    private android.net.Uri connectDocument(GameActivity a,
            java.util.concurrent.atomic.AtomicReference<byte[]> stored){
        android.net.Uri uri=android.net.Uri.parse("content://example.test/backup");
        org.robolectric.shadows.ShadowContentResolver resolver=Shadows.shadowOf(a.getContentResolver());
        resolver.registerInputStreamSupplier(uri,()->new ByteArrayInputStream(stored.get()));
        resolver.registerOutputStreamSupplier(uri,()->new ByteArrayOutputStream(){
            @Override public void close(){stored.set(toByteArray());}
        });
        android.content.Intent result=new android.content.Intent().setData(uri)
            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                |android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        a.onActivityResult(SaveSync.OPEN_BACKUP,android.app.Activity.RESULT_OK,result);
        return uri;
    }

    @Test public void corruptRemoteDocumentOffersOverwriteAndCancelKeepsBoth()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;a.returnToTitle();
        SaveBackup.Snapshot local=a.localBackup();
        byte[] corrupt={1,2,3};
        java.util.concurrent.atomic.AtomicReference<byte[]> stored=
            new java.util.concurrent.atomic.AtomicReference<>(corrupt.clone());
        connectDocument(a,stored);
        GamePanels.Panel choice=waitForDialog(a,"Sérült mentésfájl");
        pressDialogButton(choice,"Mégsem");
        GamePanels.Panel settings=waitForDialog(a,"Beállítások");
        assertArrayEquals(corrupt,stored.get());
        assertTrue(local.sameSaves(a.localBackup()));

        button(settings,"Szinkronizálás").performClick();
        choice=waitForDialog(a,"Sérült mentésfájl");
        pressDialogButton(choice,"Helyi feltöltése");
        waitForDialog(a,"Beállítások");
        assertTrue(local.sameSaves(SaveBackup.readFrom(new ByteArrayInputStream(stored.get()),a.data)));
    }

    @Test public void corruptRemoteAndLocalShowsErrorWithoutModification()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;a.returnToTitle();
        byte[] corrupt={4,5,6};
        File root=a.getFilesDir();
        for(String slot:new String[]{"save-slot-0","save-slot-1"}){
            File dir=new File(root,slot);
            if(!dir.isDirectory())continue;
            Files.write(new File(dir,SaveBackup.PRIMARY).toPath(),corrupt);
            Files.write(new File(dir,SaveBackup.CHECKPOINT).toPath(),corrupt);
        }
        java.util.concurrent.atomic.AtomicReference<byte[]> stored=
            new java.util.concurrent.atomic.AtomicReference<>(corrupt.clone());
        connectDocument(a,stored);
        waitForDialog(a,"Beállítások");
        assertTrue(containsText(a.panels,"nincs érvényes mentés"));
        assertArrayEquals(corrupt,stored.get());
        assertArrayEquals(corrupt,Files.readAllBytes(activeSave(a,SaveBackup.PRIMARY).toPath()));
    }

    @Test public void damagedSavePointerStartsAndContinueUsesValidSlot()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=63;assertTrue(a.save());
        a.returnToTitle();
        Files.write(new File(a.getFilesDir(),"active-save-slot").toPath(),new byte[]{2});
        GameActivity restarted=create();
        assertTrue(restarted.hasSave());
        restarted.start(true);
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(63,restarted.engine.food,0);

        Files.write(new File(a.getFilesDir(),"active-save-slot").toPath(),new byte[0]);
        GameActivity emptyPointer=create();
        assertTrue(emptyPointer.hasSave());
        emptyPointer.start(true);
        assertEquals(63,emptyPointer.engine.food,0);
    }

    @Test public void bothActiveSavesDamagedOffersPreviousPairWithoutOverwritingUntilConfirmed()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;assertTrue(a.save());
        a.engine.food=35;assertTrue(a.save());
        File primary=activeSave(a,SaveBackup.PRIMARY);
        File checkpoint=activeSave(a,SaveBackup.CHECKPOINT);
        byte[] corrupt={7,8,9};
        Files.write(primary.toPath(),corrupt);
        Files.write(checkpoint.toPath(),corrupt);

        GameActivity restarted=create();
        assertTrue(restarted.hasSave());
        restarted.start(true);
        GamePanels.Panel dialog=restarted.panels.top();
        assertEquals("Mentés helyreállítása",dialog.title);
        pressDialogButton(dialog,"Mégsem");
        assertEquals(GameView.TITLE,restarted.gameView.screen);
        assertArrayEquals(corrupt,Files.readAllBytes(primary.toPath()));
        assertArrayEquals(corrupt,Files.readAllBytes(checkpoint.toPath()));

        restarted.start(true);
        pressDialogButton(restarted.panels.top(),"Visszaállítás");
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(64,restarted.engine.food,0);
    }

    @Test public void checkpointOnlyLocalSaveUploadsToEmptyAndDifferentRemote()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;a.returnToTitle();
        Files.write(activeSave(a,SaveBackup.PRIMARY).toPath(),new byte[]{1,2,3});
        SaveBackup.Snapshot candidate=a.localBackup();
        GameEngine salvaged=new GameEngine(a.data);
        salvaged.load(candidate.primary());
        assertEquals(64,salvaged.food,0);
        assertArrayEquals(candidate.primary(),candidate.checkpoint());

        java.util.concurrent.atomic.AtomicReference<byte[]> stored=
            new java.util.concurrent.atomic.AtomicReference<>(new byte[0]);
        connectDocument(a,stored);
        GamePanels.Panel settings=waitForDialog(a,"Beállítások");
        assertTrue(candidate.sameSaves(
            SaveBackup.readFrom(new ByteArrayInputStream(stored.get()),a.data)));

        GameEngine other=new GameEngine(a.data);other.food=35;
        byte[] otherSave=other.encodeSave();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        new SaveBackup.Snapshot(1700000000000L,otherSave,otherSave).writeTo(bytes);
        stored.set(bytes.toByteArray());
        button(settings,"Szinkronizálás").performClick();
        GamePanels.Panel choice=waitForDialog(a,"Melyik mentést tartod meg?");
        pressDialogButton(choice,"Helyi feltöltése");
        waitForDialog(a,"Beállítások");
        assertTrue(candidate.sameSaves(
            SaveBackup.readFrom(new ByteArrayInputStream(stored.get()),a.data)));
    }

    @Test public void saveGameRefusesUnloadableStackAndKeepsPreviousPair()throws Exception {
        GameActivity a=create();a.start(false);
        a.engine.food=64;assertTrue(a.save());
        SaveBackup.Snapshot before=a.localBackup();
        a.engine.inventory[3]=1_000_001;
        assertFalse(a.save());
        assertTrue(before.sameSaves(a.localBackup()));
        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(64,restarted.engine.food,0);
        assertTrue(restarted.engine.inventory[3]<=1_000_000);
    }

    private GamePanels.Panel waitForDialog(GameActivity a,String title)throws InterruptedException {
        for(int attempt=0;attempt<400;attempt++){
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            GamePanels.Panel dialog=a.panels.top();
            if(dialog!=null&&dialog.isShowing()&&(title.equals(dialog.title)
                || containsText(dialog,title)))return dialog;
            Thread.sleep(10);
        }
        throw new AssertionError("Dialog did not open: "+title);
    }
    @Test public void packedTentCanMoveWithoutAnotherSailclothAndSurvivesReload()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int tentItem=GameEngine.TENT_ITEM;
        int startCloth=game.findObject(12);
        assertTrue(startCloth>=0);
        assertTrue(game.navigate(startCloth%180,startCloth/180));
        finishWalking(game);
        game.selected=startCloth;
        assertTrue(game.interact().startsWith("+1"));
        game.inventory[8]=3;
        game.inventory[76]=1;
        assertTrue(game.craft(tentItem).startsWith("Elkészült"));
        int tent=game.findObject(tentItem);
        assertEquals(0,game.inventory[12]);
        assertFalse(game.canPackTent(-1));

        assertThrows(IOException.class,()->game.packTent(tent,()->{throw new IOException();}));
        assertEquals(tentItem,game.objectAt(tent));
        assertEquals(0,game.inventory[tentItem]);
        game.selected=tent;
        render(activity,720,1280);
        tap(activity,328,1112);
        assertEquals(1,game.inventory[tentItem]);
        assertEquals(-1,game.objectAt(tent));
        assertFalse(game.contextAvailable(tentItem));
        assertFalse(game.packTent(tent,()->fail("A second pickup must not save")));
        assertEquals(-1,game.findObject(12)); // Packing does not produce another sailcloth before dawn.

        GameActivity resumed=create();
        resumed.start(true);
        GameEngine loaded=resumed.engine;
        assertEquals(1,loaded.inventory[tentItem]);
        assertEquals("Állítsd fel a sátrad",JourneyJournal.current(loaded).title());
        assertTrue(loaded.navigate(14,150));
        finishWalking(loaded);
        assertThrows(IOException.class,()->loaded.placeTent(()->{throw new IOException();}));
        assertEquals(1,loaded.inventory[tentItem]);
        assertEquals(-1,loaded.findObject(tentItem));
        resumed.inventory();
        resumed.panels.top().findViewWithTag("inventory:"+tentItem).performClick();
        pressDialogButton(resumed.panels.top(),"Felállítás");
        assertNull(resumed.panels.top());
        assertEquals(0,loaded.inventory[tentItem]);
        assertEquals(0,loaded.inventory[12]);
        int moved=loaded.findObject(tentItem);
        assertTrue(moved>=0);
        assertNotEquals(tent,moved);
        assertTrue(loaded.contextAvailable(tentItem));
        GameEngine saved=new GameEngine(resumed.data);
        saved.load(resumed.localBackup().primary());
        assertEquals(moved,saved.findObject(tentItem));
        assertEquals(0,saved.inventory[tentItem]);
    }

    @Test public void berriesMushroomsAndShellsFitInsideAGroundTile() {
        for(int item:new int[]{0,1,24,25,26,27,28,30,31,32,33,64,65,66,67,68,70,71,72,73,74,75,90})
            assertTrue("Oversized ground item "+item,GameView.sizeFor(item)<48);
        assertTrue(GameView.sizeFor(GameEngine.TENT_ITEM)>100);
    }

    @Test public void actualInventoryCraftingAndJournalOpenWithoutImportUi() {
        GameActivity a=create();a.start(false);
        a.inventory();assertTrue(a.paused);
        a.panels.top().dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();assertFalse(a.paused);
        a.crafting();assertTrue(a.paused);
        a.panels.top().dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();
        a.journal();assertTrue(a.paused);
        a.panels.top().dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();assertFalse(a.paused);
    }
    private void touch(GameActivity a,int action,float x,float y){
        long now=android.os.SystemClock.uptimeMillis();MotionEvent event=MotionEvent.obtain(now,now,action,x,y,0);
        a.gameView.onTouchEvent(event);event.recycle();
    }
    private void tap(GameActivity a,float x,float y){touch(a,MotionEvent.ACTION_DOWN,x,y);touch(a,MotionEvent.ACTION_UP,x,y);}
    private void tick(GameActivity a,int count){for(int n=0;n<count;n++){a.gameView.lastFrame=System.nanoTime()-50_000_000;render(a,720,1280);}}
    private void steer(GameActivity a,float x,float y,int frames){
        // Layout can change after a panel closes. Size the view before the pointer goes down.
        render(a,720,1280);
        touch(a,MotionEvent.ACTION_DOWN,x,y);
        tick(a,frames);
        touch(a,MotionEvent.ACTION_UP,x,y);
    }
    private void finishWalking(GameEngine game){
        for(int frame=0;frame<1000&&!game.route.isEmpty();frame++)game.update(.1f,0,0);
        assertTrue(game.route.isEmpty());
    }
    private void multi(GameActivity a,int action,int[] ids,float[] xs,float[] ys){
        MotionEvent.PointerProperties[] properties=new MotionEvent.PointerProperties[ids.length];MotionEvent.PointerCoords[] coords=new MotionEvent.PointerCoords[ids.length];
        for(int i=0;i<ids.length;i++){properties[i]=new MotionEvent.PointerProperties();properties[i].id=ids[i];properties[i].toolType=MotionEvent.TOOL_TYPE_FINGER;coords[i]=new MotionEvent.PointerCoords();coords[i].x=xs[i];coords[i].y=ys[i];coords[i].pressure=1;coords[i].size=1;}
        long now=android.os.SystemClock.uptimeMillis();MotionEvent event=MotionEvent.obtain(now,now,action,ids.length,properties,coords,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);a.gameView.onTouchEvent(event);event.recycle();
    }
    private android.widget.Button button(android.view.View view,String text){
        if(view instanceof android.widget.Button b&&text.equals(b.getText().toString()))return b;
        if(view instanceof android.view.ViewGroup group)for(int i=0;i<group.getChildCount();i++){android.widget.Button found=button(group.getChildAt(i),text);if(found!=null)return found;}
        return null;
    }
    private void shore(GameEngine e,int terrain){
        for(int yy=1;yy<179;yy++)for(int xx=1;xx<179;xx++)if(e.passable(xx,yy)){
            e.x=xx+.5f;e.y=yy+.5f;if(e.nearWater(terrain))return;
        }throw new AssertionError("Missing original shore");
    }
    private Bitmap dialogImage(GamePanels.Panel dialog){
        return renderPanels((GameActivity)dialog.getContext(),720,1280);
    }

    private Bitmap renderPanels(GameActivity activity,int width,int height){
        View view=activity.panels;
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width,height);
        Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        return image;
    }

    @Test public void compactGridsAllowLargerText(){
        RuntimeEnvironment.setFontScale(1.3f);
        try{
            GameActivity activity=create();
            activity.start(false);
            activity.crafting();
            renderPanels(activity,360,800);
            View card=activity.panels.top().findViewWithTag("recipe:5");
            assertEquals(3,((ViewGroup)card.getParent()).getChildCount());
        }finally{
            RuntimeEnvironment.setFontScale(1f);
        }
    }

    @Test public void compactGridsReflowWhileOpen()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        for(int id=1;id<=13;id++)activity.engine.inventory[id]=1;
        for(String kind:new String[]{"inventory","recipe"}){
            if(kind.equals("inventory"))activity.inventory();else activity.crafting();
            View card=activity.panels.top().findViewWithTag(kind+":5");
            for(int[] size:new int[][]{{320,640,3},{360,800,4},{450,900,5},{800,360,6},{360,800,4}}){
                Bitmap image=renderPanels(activity,size[0],size[1]);
                ViewGroup row=(ViewGroup)card.getParent();
                assertEquals(size[2],row.getChildCount());
                assertTrue(card.getWidth()>=48 && card.getHeight()>=48);
                assertTrue(card.getRight()<=row.getWidth());
                if(size[0]==360||size[0]==800)screenshot("grid-"+kind+"-"+size[0],image);
            }
            card.performClick();
            activity.onBackPressed();
            assertSame(card,activity.panels.top().findViewWithTag(kind+":5"));
            activity.onBackPressed();
        }
    }

    @Test public void hudDockSwitchesPanelsAndMapWithoutStacking()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        for(int id:new int[]{0,3,5,6,8,11,14,31,42,67,76,78,120,121})activity.engine.inventory[id]=id%5+1;
        activity.engine.inventory[109]=1;
        activity.engine.toggleClothing(109,()->{});
        for(boolean english:new boolean[]{false,true})for(boolean wide:new boolean[]{false,true}){
            Texts.english=english;
            int width=wide?800:360, height=wide?360:800;
            String prefix=(english?"hud-en-":"hud-hu-")+(wide?"wide-":"portrait-");
            renderPanels(activity,width,height);
            activity.inventory();
            screenshot(prefix+"bag",renderPanels(activity,width,height));
            assertTrue(activity.panels.top().findViewWithTag("panel-tab:0").isSelected());
            activity.panels.top().findViewWithTag("panel-tab:1").performClick();
            screenshot(prefix+"craft",renderPanels(activity,width,height));
            assertEquals("Készítés",activity.panels.top().title);
            activity.panels.top().findViewWithTag("panel-tab:2").performClick();
            assertEquals(GameView.MAP,activity.gameView.screen);
            assertNull(activity.panels.top());
            screenshot(prefix+"map",renderPanels(activity,width,height));
            View dock=activity.panels.findViewWithTag("panel-navigation");
            assertEquals(height,activity.gameView.getBottom());
            assertEquals(((View)dock.getParent()).getTop(),height-activity.panels.mapInset());
            // #145: the map dock sits in the same inset card as the other
            // panels, not flush with the screen edges.
            View mapDock=activity.panels.findViewWithTag("map-navigation-dock");
            assertTrue(mapDock.getLeft()>0);
            assertTrue(mapDock.getRight()<width);
            assertTrue(mapDock.getBottom()<height);
            assertEquals(dock,mapDock.findViewWithTag("panel-navigation"));
            dock.findViewWithTag("panel-tab:3").performClick();
            assertEquals(GameView.WORLD,activity.gameView.screen);
            screenshot(prefix+"journal",renderPanels(activity,width,height));
            assertEquals("Napló",activity.panels.top().title);
            View heading=activity.panels.top().findViewWithTag("quest-heading");
            android.widget.ScrollView scroll=(android.widget.ScrollView)heading.getParent().getParent();
            scroll.scrollTo(0,heading.getTop());
            screenshot(prefix+"quests",renderPanels(activity,width,height));
            assertTrue(scroll.getScrollY()>0);
            activity.onBackPressed();
            assertNull(activity.panels.top());
            assertNull(activity.panels.findViewWithTag("panel-navigation"));
            activity.settings();
            screenshot(prefix+"settings",renderPanels(activity,width,height));
            activity.onBackPressed();
        }
    }

    @Test public void inGamePanelsStayCompactAndBackReturnsToThePreviousView()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.engine.inventory[76]=1;
        int width=540,height=960;
        renderPanels(activity,width,height);
        long time=android.os.SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent event=MotionEvent.obtain(time,time,action,491,height-197,0);
            activity.panels.dispatchTouchEvent(event);
            event.recycle();
        }
        GamePanels.Panel bag=activity.panels.top();
        assertEquals("Tarisznya",bag.title);
        assertTrue(activity.paused);
        assertTrue(bag.findViewWithTag("inventory:76").getBackground() instanceof android.graphics.drawable.RippleDrawable);
        bag.findViewWithTag("inventory:76").performClick();
        assertEquals(View.GONE,bag.getVisibility());
        activity.onBackPressed();
        assertSame(bag,activity.panels.top());
        assertEquals(View.VISIBLE,bag.getVisibility());
        assertTrue(activity.paused);
        activity.onBackPressed();
        assertNull(activity.panels.top());
        assertFalse(activity.paused);

        renderPanels(activity,360,640);
        activity.crafting();
        renderPanels(activity,360,640);
        View phoneRecipe=activity.panels.top().findViewWithTag("recipe:5");
        assertEquals(4,((ViewGroup)phoneRecipe.getParent()).getChildCount());
        activity.onBackPressed();

        renderPanels(activity,540,960);
        activity.crafting();
        GamePanels.Panel crafting=activity.panels.top();
        renderPanels(activity,540,960);
        View wideRecipe=crafting.findViewWithTag("recipe:5");
        assertTrue(wideRecipe.getBackground() instanceof android.graphics.drawable.RippleDrawable);
        assertEquals(6,((ViewGroup)wideRecipe.getParent()).getChildCount());
        for(int[] size:new int[][]{{540,960},{1080,2400}}){
            Bitmap preview=renderPanels(activity,size[0],size[1]);
            assertTrue(crafting.card.getHeight()<=size[1]*.55f);
            assertTrue(crafting.card.getTop()>size[1]*.40f);
            android.widget.ScrollView scroll=crafting.findViewWithTag("panel-scroll");
            if(size[0]==540)assertTrue(scroll.canScrollVertically(1));
            else if(!scroll.canScrollVertically(1))assertTrue(scroll.getChildAt(0).getHeight()<=scroll.getHeight());
            screenshot("crusoe-panel-crafting-"+size[0],preview);
        }
    }
    @Test public void shortRecipeAndFoodFitOnOneScreenAndLongRecipeKeepsItsActionVisible()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        game.inventory[76]=1;
        game.inventory[31]=1;
        int fire=(int)game.y*180+(int)game.x+1;
        game.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);

        for(int[] size:new int[][]{{360,640},{720,960},{1080,2400}}){
            renderPanels(activity,size[0],size[1]);
            activity.crafting();
            assertTrue(activity.panels.top().findViewWithTag("recipe:82").performClick());
            GamePanels.Panel recipe=activity.panels.top();
            Bitmap recipeImage=renderPanels(activity,size[0],size[1]);
            assertVisibleDetailAction(recipe,"Elkészítés",false);
            assertTrue(containsText(recipe,"Készítés helye"));
            if(size[0]==720)screenshot("native-recipe-spit-single-screen",recipeImage);
            activity.panels.dismissAll();

            activity.inventory();
            assertTrue(activity.panels.top().findViewWithTag("inventory:31").performClick());
            GamePanels.Panel food=activity.panels.top();
            renderPanels(activity,size[0],size[1]);
            assertVisibleDetailAction(food,"Fogyasztás",false);
            activity.panels.dismissAll();
        }

        activity.crafting();
        assertTrue(activity.panels.top().findViewWithTag("recipe:19").performClick());
        GamePanels.Panel ship=activity.panels.top();
        renderPanels(activity,360,540);
        assertVisibleDetailAction(ship,"Elkészítés",true);
    }

    private void assertVisibleDetailAction(GamePanels.Panel detail,String text,boolean scrolls){
        android.widget.ScrollView scroll=detail.findViewWithTag("panel-scroll");
        android.widget.Button action=button(detail,text);
        assertNotNull(action);
        assertTrue(action.getHeight()>0);
        Rect bounds=new Rect(0,0,action.getWidth(),action.getHeight());
        detail.card.offsetDescendantRectToMyCoords(action,bounds);
        assertTrue(bounds.top>=scroll.getBottom());
        assertTrue(bounds.bottom<=detail.card.getHeight());
        assertEquals(scrolls,scroll.canScrollVertically(1));
        if(scrolls){
            scroll.fullScroll(View.FOCUS_DOWN);
            Rect after=new Rect(0,0,action.getWidth(),action.getHeight());
            detail.card.offsetDescendantRectToMyCoords(action,after);
            assertEquals(bounds,after);
        }
    }

    @Test public void journalBarMatchesCollectedStones()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        // The expanded daily rotation no longer starts with stones on day one.
        for(game.day=1;game.day<=10 && game.dailyTaskId(0)!=GameEngine.DAILY_STONE;game.day++){}
        assertEquals(GameEngine.DAILY_STONE,game.dailyTaskId(0));
        int tile=(int)game.y*180+(int)game.x+1;
        for(int count=0;count<=3;count++){
            if(count>0){
                game.objects[tile]=4;
                game.selected=tile;
                assertTrue(game.interact().startsWith("+1"));
            }
            activity.journal();
            Bitmap preview=renderPanels(activity,720,1280);
            ViewGroup track=activity.panels.top().findViewWithTag("daily-progress:0");
            assertTrue(track.getWidth()>0);
            int filled=track.getChildCount()==0?0:track.getChildAt(0).getWidth();
            assertEquals(track.getWidth()*count/3f,filled,1f);
            if(count==2)screenshot("compass-journal",preview);
            activity.onBackPressed();
        }
    }

    @Test public void hungarianJournalAndItemDetailsScrollAtTwoPortraitAspects()throws Exception {
        GameActivity activity=create();activity.start(false);
        for(int i=0;i<activity.data.events.length;i++)activity.engine.seen.set(i);
        activity.engine.inventory[76]=1;activity.engine.inventory[109]=1;
        // 720x960 is a short 3:4 portrait, 1080x2400 a tall 9:20 one: the
        // HUD, round controls and panels must stay readable on both.
        for(int[] size:new int[][]{{720,960},{1080,2400}}){
            screenshot("crusoe-hud-"+size[0]+"x"+size[1],render(activity,size[0],size[1]));
            activity.journal();
            GamePanels.Panel journal=activity.panels.top();
            Bitmap preview=renderPanels(activity,size[0],size[1]);
            assertTrue(journal.card.getHeight()<=size[1]*.55f);
            assertTrue(containsText(journal,"Ébredés a szigeten"));
            assertTrue(containsText(journal,"Túl kell élnem!"));
            assertFalse(containsText(journal,"Where am I"));
            assertFalse(containsText(journal,"PRESS OK"));
            android.widget.ScrollView scroll=journal.findViewWithTag("panel-scroll");
            assertNotNull(scroll);
            assertTrue("Long Hungarian journal scrolls at "+size[0]+"x"+size[1],
                scroll.canScrollVertically(1));
            screenshot("crusoe-panel-journal-"+size[0]+"x"+size[1],preview);
            activity.onBackPressed();
        }
        activity.inventory();
        GamePanels.Panel bag=activity.panels.top();
        renderPanels(activity,720,960);
        bag.findViewWithTag("inventory:76").performClick();
        GamePanels.Panel detail=activity.panels.top();
        assertEquals("Kés",detail.title);
        assertTrue(containsText(detail,"régi és rozsdás"));
        assertFalse(containsText(detail,"Good, old and rusty"));
        screenshot("crusoe-panel-knife-720x960",renderPanels(activity,720,960));
    }
    private boolean containsWebView(View view){
        if(view instanceof android.webkit.WebView)return true;
        if(view instanceof android.view.ViewGroup group)for(int i=0;i<group.getChildCount();i++)if(containsWebView(group.getChildAt(i)))return true;
        return false;
    }
    @Test public void originalKnifeIsBesideOriginalCrateAndCanBeFoundFromJournal()throws Exception {
        GameActivity a=create();a.start(false);GameEngine e=a.engine;
        assertEquals(7.5f,e.x,0);assertEquals(147.5f,e.y,0);
        int knife=e.findObject(76);assertEquals(165*180+11,knife);
        assertEquals(68,a.data.layers[GameData.DECOR][knife-1]&255);
        a.journal();GamePanels.Panel dialog=a.panels.top();
        android.widget.Button find=button(dialog,"Út a késhez");assertNotNull(find);find.performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(a.paused);assertFalse(e.route.isEmpty());assertEquals(knife,e.selected);
        int limit=20000;while(!e.route.isEmpty()&&limit-->0)e.update(.05f,0,0);assertTrue(limit>0);assertTrue(e.near(knife,1.8f));
        a.gameView.centerCamera();screenshot("native-knife-crate",render(a,720,1280));
        e.interact();assertEquals(1,e.inventory[76]);assertEquals(-1,e.objectAt(knife));
        assertEquals(68,a.data.layers[GameData.DECOR][knife-1]&255); // Picking up the knife leaves its neighboring crate.
    }
    @Test public void campStorageRetriesFailedWritesAndRestoresAfterRestart()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int rope=13,flag=game.findObject(17);
        game.x=flag%180+.5f;game.y=flag/180+1.5f;
        game.selected=flag;
        game.inventory[rope]=3;
        File blocked=blockNextCheckpoint(activity);
        render(activity,720,1280);

        float storageX=328,storageY=1112;
        tap(activity,storageX,storageY);
        GamePanels.Panel storage=activity.panels.top();
        assertTrue(containsText(storage,"Tábori tároló"));
        assertTrue(storage.findViewWithTag("camp-item:13").performClick());
        GamePanels.Panel detail=activity.panels.top();
        pressDialogButton(detail,"Elrakok egyet");
        assertEquals(3,game.inventory[rope]);
        assertEquals(0,game.campAmount(rope));

        Files.delete(blocked.toPath());
        pressDialogButton(detail,"Elrakok egyet");
        assertEquals(2,game.inventory[rope]);
        assertEquals(1,game.campAmount(rope));
        pressDialogButton(detail,"Mindent elrakok");
        assertEquals(0,game.inventory[rope]);
        assertEquals(3,game.campAmount(rope));

        GameActivity resumed=create();
        resumed.start(true);
        assertEquals(3,resumed.engine.campAmount(rope));
        assertEquals(0,resumed.engine.inventory[rope]);
        render(resumed,720,1280);
        tap(resumed,storageX,storageY);
        storage=resumed.panels.top();
        pressDialogButton(storage,"Elrakva");
        assertTrue(storage.findViewWithTag("camp-item:13").performClick());
        pressDialogButton(resumed.panels.top(),"Mindent kiveszek");
        assertEquals(0,resumed.engine.campAmount(rope));
        assertEquals(3,resumed.engine.inventory[rope]);
    }

    @Test public void campStorageMovesLargestFittingQuantityBothWays()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int rope=13,flag=game.findObject(17);
        game.x=flag%180+.5f;
        game.y=flag/180+1.5f;
        game.selected=flag;
        game.inventory[rope]=302;
        render(activity,720,1280);
        tap(activity,328,1112);
        GamePanels.Panel storage=activity.panels.top();
        assertTrue(storage.findViewWithTag("camp-item:13").performClick());
        GamePanels.Panel detail=activity.panels.top();

        pressDialogButton(detail,"Elrakok × 300");
        assertEquals(2,game.inventory[rope]);
        assertEquals(300,game.campAmount(rope));
        assertFalse(button(detail,"Mindent elrakok").isEnabled());
        detail.dismiss();

        game.inventory[rope]=999_998;
        pressDialogButton(storage,"Elrakva");
        assertTrue(storage.findViewWithTag("camp-item:13").performClick());
        pressDialogButton(activity.panels.top(),"Kiveszek × 2");
        assertEquals(1_000_000,game.inventory[rope]);
        assertEquals(298,game.campAmount(rope));

        GameActivity resumed=create();
        resumed.start(true);
        assertEquals(1_000_000,resumed.engine.inventory[rope]);
        assertEquals(298,resumed.engine.campAmount(rope));
    }

    @Test public void loomOpensItsRecipeAndCraftsFabricThroughTheExistingRules()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        game.objects[147*180+8]=11; // Cabin next to the starting tile.
        GameData.Recipe loom=game.data.recipe(117);
        for(int[] part:loom.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:loom.tools)game.inventory[tool[0]]=tool[1];
        assertTrue(game.craft(117).startsWith("Elkészült"));
        int workshop=game.findObject(117);
        assertTrue(workshop>=0);
        game.selected=workshop;
        render(activity,720,1280);

        tap(activity,500,1112);
        GamePanels.Panel panel=activity.panels.top();
        assertEquals(game.data.items[117].name,panel.title);
        assertNull(panel.findViewWithTag("recipe:5"));
        assertTrue(panel.findViewWithTag("recipe:118").performClick());
        GamePanels.Panel detail=activity.panels.top();
        assertFalse(button(detail,"Elkészítés").isEnabled());
        detail.dismiss();

        GameData.Recipe fabric=game.data.recipe(118);
        for(int[] item:fabric.ingredients)game.inventory[item[0]]=item[1];
        pressDialogButton(panel,"Csak az elkészíthetők");
        panel=activity.panels.top();
        assertTrue(panel.findViewWithTag("recipe:118").performClick());
        pressDialogButton(activity.panels.top(),"Elkészítés");
        assertEquals(game.data.items[117].name,activity.panels.top().title);
        assertEquals(1,game.inventory[118]);
        assertEquals(117,game.objectAt(workshop));
        for(int[] ingredient:fabric.ingredients)assertEquals(0,game.inventory[ingredient[0]]);
        GameEngine saved=new GameEngine(game.data);
        saved.load(activity.localBackup().primary());
        assertEquals(1,saved.inventory[118]);
        assertEquals(117,saved.objectAt(workshop));
    }

    @Test public void reinforcedChestPrimaryActionOpensStorage()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int chest=ExpansionCatalog.BIG_CHEST;
        GameData.Recipe recipe=game.data.recipe(chest);
        for(int[] part:recipe.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]=tool[1];
        assertTrue(game.craft(chest).startsWith("Elkészült"));
        int tile=game.findObject(chest);
        assertTrue(game.near(tile,1.8f));
        game.selected=tile;
        float hour=game.hour;
        render(activity,720,1280);
        tap(activity,500,1112);

        GamePanels.Panel storage=activity.panels.top();
        assertNotNull(storage);
        assertEquals("Tábori tároló",storage.title);
        assertEquals(hour,game.hour,0f);
    }

    @Test public void dryingRackOpensPreservingRecipesAndSavesTheCraft()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int rack=ExpansionCatalog.DRYING_RACK;
        int driedFish=ExpansionCatalog.DRIED_FISH;
        GameData.Recipe fishRecipe=game.data.recipe(driedFish);
        for(int[] part:fishRecipe.ingredients)game.inventory[part[0]]=part[1];
        assertFalse(game.missing(fishRecipe).isEmpty());

        GameData.Recipe rackRecipe=game.data.recipe(rack);
        for(int[] part:rackRecipe.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:rackRecipe.tools)game.inventory[tool[0]]=tool[1];
        assertTrue(game.craft(rack).startsWith("Elkészült"));
        int rackTile=game.findObject(rack);
        assertTrue(game.near(rackTile,1.8f));
        game.selected=rackTile;
        render(activity,720,1280);
        tap(activity,500,1112);

        GamePanels.Panel workshop=activity.panels.top();
        assertNotNull(workshop);
        assertEquals(game.data.items[rack].name,workshop.title);
        assertNotNull(workshop.findViewWithTag("recipe:"+ExpansionCatalog.PRESERVED_FRUIT));
        assertNull(workshop.findViewWithTag("recipe:"+ExpansionCatalog.SMOKED_FISH));
        assertTrue(workshop.findViewWithTag("recipe:"+driedFish).performClick());
        pressDialogButton(activity.panels.top(),"Elkészítés");

        GameEngine saved=new GameEngine(game.data);
        saved.load(activity.localBackup().primary());
        assertEquals(1,saved.inventory[driedFish]);
        assertEquals(rack,saved.objectAt(rackTile));
        for(int[] part:fishRecipe.ingredients)assertEquals(0,saved.inventory[part[0]]);
    }

    @Test public void campfireCookingFiltersFoodAndRetriesWithoutConsumingTwice()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int fire=GameEngine.CAMPFIRE_ITEM, shell=65, mango=0, mushroom=31;
        game.inventory[GameEngine.TENT_ITEM]=1;
        assertTrue(game.placeTent(()->{}));
        GameData.Recipe recipe=game.data.recipe(fire);
        for(int[] part:recipe.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]+=tool[1];
        String built=game.craft(fire);
        assertTrue(built,built.startsWith("Elkészült"));
        int tile=game.findObject(fire);
        assertTrue(game.canCookAt(tile));
        game.selected=tile;
        game.inventory[shell]=1;
        game.inventory[mango]=1;
        game.inventory[mushroom]=1;
        game.food=50;game.water=50;game.health=50;
        assertTrue(activity.save());
        File blocked=blockNextCheckpoint(activity);
        render(activity,720,1280);

        tap(activity,500,1112);
        assertEquals(game.data.items[fire].name,activity.panels.top().title);
        assertNotNull(activity.panels.top().findViewWithTag("recipe:82"));
        activity.panels.top().dismiss();

        tap(activity,328,1112);
        GamePanels.Panel cooking=activity.panels.top();
        assertEquals("Főzés a tűznél",cooking.title);
        assertNull(cooking.findViewWithTag("camp-food:"+mango));
        assertTrue(cooking.findViewWithTag("camp-food:"+mushroom).performClick());
        assertTrue(containsText(activity.panels.top(),"Vigyázat: ez a tárgy életet vesz el!"));
        activity.panels.top().dismiss();
        assertTrue(cooking.findViewWithTag("camp-food:"+shell).performClick());
        GamePanels.Panel detail=activity.panels.top();
        assertTrue(containsText(detail,"Élelem +4 · Víz +5 · Élet +10"));
        pressDialogButton(detail,"Elkészítés és fogyasztás");
        assertTrue(detail.isShowing());
        assertEquals(1,game.inventory[shell]);
        assertEquals(50,game.food,0);
        assertEquals(50,game.water,0);
        assertEquals(50,game.health,0);

        Files.delete(blocked.toPath());
        pressDialogButton(detail,"Elkészítés és fogyasztás");
        assertSame(cooking,activity.panels.top());
        assertNull(cooking.findViewWithTag("camp-food:"+shell));
        assertEquals(fire,game.objectAt(tile));
        GameEngine saved=new GameEngine(game.data);
        saved.load(activity.localBackup().primary());
        assertEquals(0,saved.inventory[shell]);
        assertEquals(1,saved.inventory[mango]);
        assertEquals(54,saved.food,0);
        assertEquals(55,saved.water,0);
        assertEquals(60,saved.health,0);
        assertEquals(fire,saved.objectAt(tile));
    }

    @Test public void journeyJournalShowsCurrentCampAndRaftRequirements()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        game.objects[game.findObject(76)]=0;
        game.inventory[76]=1;
        render(activity,720,1280);
        GamePanels.Panel camp=openJourneyJournal(activity);
        assertTrue(containsText(camp,"Állíts sátrat"));
        assertTrue(containsText(camp,"3 × Ág"));
        assertTrue(containsText(camp,"1 × Vitorlavászon"));
        screenshot("native-journey-journal",dialogImage(camp));
        pressDialogButton(camp,"Út a vitorlavászonhoz");
        finishWalking(game);
        assertEquals(12,game.objectAt(game.selected));
        tap(activity,500,1112);
        assertEquals(1,game.inventory[12]);

        game.inventory[8]=3;
        camp=openJourneyJournal(activity);
        assertTrue(containsText(camp,"A recept feltételei teljesülnek."));
        pressDialogButton(camp,"Sátor receptje");
        GamePanels.Panel recipe=activity.panels.top();
        pressDialogButton(recipe,"Elkészítés");
        activity.panels.top().dismiss();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(game.findObject(9)>=0);

        GamePanels.Panel raft=openJourneyJournal(activity);
        assertTrue(containsText(raft,"Javítsd meg a törött tutajt"));
        assertTrue(containsText(raft,"Eszköz: Fűrész"));
        assertTrue(containsText(raft,"Hely: Törött tutaj"));
        pressDialogButton(raft,"Út a törött tutajhoz");
        finishWalking(game);
        assertEquals(84,game.objectAt(game.selected));
        raft=openJourneyJournal(activity);
        assertFalse(containsText(raft,"Hely: Törött tutaj"));
        assertTrue(containsText(raft,"Eszköz: Kalapács"));
    }

    @Test public void buildingThePirateShipShowsTheEndingOnlyAfterSaving()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int wreck=game.findObject(18);
        game.x=wreck%180+.5f;
        game.y=wreck/180+.5f;
        GameData.Recipe recipe=activity.data.recipe(GameEngine.PIRATE_SHIP);
        for(int[] ingredient:recipe.ingredients)game.inventory[ingredient[0]]+=ingredient[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]+=tool[1];
        int[] supplies=game.inventory.clone();
        File blocked=blockNextCheckpoint(activity);

        activity.crafting();
        View card=activity.panels.top().findViewWithTag("recipe:19");
        assertNotNull(card);
        assertTrue(card.performClick());
        GamePanels.Panel detail=activity.panels.top();
        pressDialogButton(detail,"Elkészítés");
        assertFalse(game.voyageCompleted());
        assertEquals(18,game.objectAt(wreck));
        assertArrayEquals(supplies,game.inventory);
        assertSame(detail,activity.panels.top());

        Files.delete(blocked.toPath());
        pressDialogButton(detail,"Elkészítés");
        assertTrue(game.voyageCompleted());
        assertTrue(containsText(activity.panels.top(),"Véget ért a kaland"));

        GameActivity resumed=create();
        resumed.start(true);
        assertTrue(resumed.engine.voyageCompleted());
        assertEquals(GameEngine.PIRATE_SHIP,resumed.engine.objectAt(wreck));
        assertTrue(containsText(resumed.panels.top(),"Véget ért a kaland"));
        pressDialogButton(resumed.panels.top(),"A szigeten maradok");
        assertFalse(resumed.paused);
    }

    @Test public void journalContinuationAndFinaleChoiceUseExistingPanels()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int wreck=game.findObject(18);
        game.x=wreck%180+.5f;game.y=wreck/180+.5f;
        GameData.Recipe recipe=activity.data.recipe(GameEngine.PIRATE_SHIP);
        for(int[] ingredient:recipe.ingredients)game.inventory[ingredient[0]]+=ingredient[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]+=tool[1];
        assertTrue(game.craft(GameEngine.PIRATE_SHIP).startsWith("Elkészült"));
        assertTrue(activity.save());

        activity.journal();
        GamePanels.Panel journal=activity.panels.top();
        assertTrue(containsText(journal,"Sikeres expedíció"));
        assertTrue(containsText(journal,"Új kaland: A Csendes-zátony"));
        assertTrue(containsText(journal,"Napi feladatok"));
        journal.dismiss();

        activity.performWorldAction(new GameView.WorldAction(GameView.INTERACT,wreck,"Eredmény"));
        GamePanels.Panel summary=activity.panels.top();
        assertTrue(containsText(summary,"Befejezés"));
        pressDialogButton(summary,"Új kaland: A Csendes-zátony");
        assertTrue(activity.inContinuation());
        assertTrue(activity.engine.inReef());
        assertTrue(activity.engine.storyHas(GameEngine.STORY_REEF_STARTED));

        // The classic completed save still loads on the island.
        GameEngine classic=new GameEngine(activity.data);
        classic.load(activity.localBackup().primary());
        assertTrue(classic.inIsland()&&classic.voyageCompleted());

        GameEngine reef=activity.engine;
        reef.inventory[7]=3;reef.inventory[8]=2;reef.inventory[3]=2;
        reef.x=QuietReef.SIGNAL_TILE%180+.5f;reef.y=QuietReef.SIGNAL_TILE/180+.5f;
        activity.performWorldAction(new GameView.WorldAction(GameView.STORY,-1,"Jelzőtűz"));
        assertTrue(reef.storyHas(GameEngine.STORY_ANSWER_SEEN));
        // After the answer the journal offers the optional glowing path,
        // while stating that the harbour decision stays available.
        assertEquals("A világító ösvény",JourneyJournal.current(reef).title());
        assertTrue(JourneyJournal.current(reef).guidance()
            .contains("hazatérés a kikötőben bármikor elérhető"));
        assertTrue(containsText(activity.panels,"A túloldalról fény válaszolt."));
        assertNull(activity.panels.top()); // A notice leaves the path to the harbour open.

        reef.x=QuietReef.HARBOR_TILE%180+.5f;reef.y=QuietReef.HARBOR_TILE/180+.5f;
        // At the harbour the glowing-path observation comes first,
        // then the finale decision is offered at the same spot.
        activity.performWorldAction(new GameView.WorldAction(GameView.STORY,-1,"Megfigyelés"));
        assertEquals(1,reef.glowingPathCount());
        assertNull(activity.panels.top());
        activity.performWorldAction(new GameView.WorldAction(GameView.STORY,-1,"Döntés"));
        GamePanels.Panel decision=activity.panels.top();
        assertTrue(containsText(decision,"Hazatérek"));
        pressDialogButton(decision,"Maradok még a szigeten");
        assertTrue(reef.storyHas(GameEngine.STORY_STAY));

        activity.journal();
        // Staying keeps the unfinished optional path in the journal (1/3);
        // free play is shown once the path is complete.
        assertTrue(containsText(activity.panels.top(),"A világító ösvény"));
        assertTrue(containsText(activity.panels.top(),"Kész: 1/3"));
    }

    @Test public void qaReefEntryOnlyInQaPackageAndKeepsClassicSave()throws Exception {
        assertTrue(GameActivity.isQaPackage("hu.crusoe.standalone.fresh.qatest"));
        assertFalse(GameActivity.isQaPackage("hu.crusoe.standalone.fresh"));
        assertFalse(GameActivity.isQaPackage(null));
        GameActivity activity=create();
        activity.start(false);
        assertTrue(activity.save());
        byte[] classicBefore=activity.localBackup().primary();

        // Non-QA package: no settings entry, direct call is a no-op.
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh";
        try{
            activity.settings();
            assertFalse(containsText(activity.panels.top(),"Teszt: Csendes-zátony"));
            activity.panels.top().dismiss();
            activity.openQaReefTest();
            assertFalse(activity.inContinuation());
            assertTrue(activity.engine.inIsland());

            // QA package: entry shows and opens the reef continuation.
            GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.qatest";
            activity.settings();
            assertTrue(containsText(activity.panels.top(),"Teszt: Csendes-zátony"));
            pressDialogButton(activity.panels.top(),"Teszt: Csendes-zátony");
            assertTrue(activity.inContinuation());
            assertTrue(activity.engine.inReef());
            assertTrue(activity.engine.storyHas(GameEngine.STORY_REEF_STARTED));
            assertEquals(QuietReef.ARRIVAL_X,(int)activity.engine.x);
            assertEquals(QuietReef.ARRIVAL_Y,(int)activity.engine.y);
        }finally{
            GameActivity.qaPackageForTest=null;
        }
        // Classic save is byte-identical and still loads on the island.
        assertTrue(Arrays.equals(classicBefore,activity.localBackup().primary()));
        GameEngine classic=new GameEngine(activity.data);
        classic.load(activity.localBackup().primary());
        assertTrue(classic.inIsland());
    }

    @Test public void perfProbeOnlyInQaPackageAndQaSeqOnlyWhileRecording()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        Texts.english=false;
        assertFalse(activity.perfProbe.recording());
        // Island state carries no qa sequence unless a recording sends one.
        IslandFrame frame=new IslandFrame();
        org.json.JSONObject plain=new org.json.JSONObject(
            frame.update(activity.engine,0,0,0,15));
        assertFalse(plain.has("qa"));
        org.json.JSONObject measured=new org.json.JSONObject(
            frame.update(activity.engine,110,0,0,15,7));
        assertEquals(7,measured.getInt("qa"));
        assertTrue(frame.lastScanned);

        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh";
        try{
            activity.settings();
            assertFalse(containsText(activity.panels.top(),"Teszt: Mérés"));
            activity.panels.top().dismiss();
            GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.qatest";
            activity.settings();
            assertTrue(containsText(activity.panels.top(),"Teszt: Mérés indítása (90 mp)"));
            activity.panels.top().dismiss();
        }finally{
            GameActivity.qaPackageForTest=null;
        }
    }

    @Test public void perfProbeEntryStartsGameDirectlyFromTitle()throws Exception {
        GameActivity activity=create();
        assertEquals(GameView.TITLE,activity.gameView.screen);
        Texts.english=true;
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.qatest";
        try{
            activity.settings();
            pressDialogButton(activity.panels.top(),"Test: Start measurement (90 s)");
            // No prior game start needed: entry enters the world and records.
            assertEquals(GameView.WORLD,activity.gameView.screen);
            assertTrue(activity.perfProbe.recording());
            activity.finishPerfProbe();
            assertFalse(activity.perfProbe.recording());
        }finally{
            GameActivity.qaPackageForTest=null;
        }
    }

    @Test public void damagedContinuationPrimaryRecoversFromLivingCheckpoint()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        assertTrue(activity.save());
        byte[] classicBefore=activity.localBackup().primary();
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.qatest";
        try{
            activity.openQaReefTest();
            assertTrue(activity.inContinuation());
            activity.engine.inventory[7]=5;
            assertTrue(activity.save());
            // Simulate a torn/corrupt continuation primary beside a valid
            // living checkpoint: reopening must salvage the checkpoint,
            // exactly like the classic save pair, not refuse the finale.
            File primary=new File(activity.getFilesDir(),SaveBackup.CONTINUATION);
            Files.write(primary.toPath(),new byte[]{1,2,3});
            GameActivity reopened=create();
            reopened.start(true);
            reopened.openContinuation();
            assertTrue(reopened.inContinuation());
            assertTrue(reopened.engine.inReef());
            assertEquals(5,reopened.engine.inventory[7]);
            assertFalse(reopened.engine.isDead());
        }finally{
            GameActivity.qaPackageForTest=null;
        }
        assertTrue(Arrays.equals(classicBefore,activity.localBackup().primary()));
    }

    private GamePanels.Panel openJourneyJournal(GameActivity activity){
        render(activity,720,1280);
        tap(activity,655,1206);
        GamePanels.Panel dialog=activity.panels.top();
        assertTrue(dialog.isShowing());
        return dialog;
    }
    private void pressDialogButton(GamePanels.Panel dialog,String text){
        android.widget.Button action=button(dialog,text);
        assertNotNull(text,action);
        assertTrue(text,action.performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    @Test public void shellsFoodAndKnifeHaveDifferentActualRenderedIcons()throws Exception {
        GameActivity a=create();int[] ids={1,64,65,66,67,68,70,71,72,73,74,75,76,77,0,24,25,26,27,28,30,31,32,33};
        java.util.ArrayList<Bitmap> icons=new java.util.ArrayList<>();
        Bitmap gallery=Bitmap.createBitmap(720,((ids.length+3)/4)*190,Bitmap.Config.ARGB_8888);Canvas sheet=new Canvas(gallery);sheet.drawColor(0xff102e2e);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xfff2dfb9);p.setTextSize(17);
        for(int n=0;n<ids.length;n++){
            Bitmap icon=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);a.gameView.itemArt.draw(new Canvas(icon),ids[n],64,128,128,128);
            int opaque=0;for(int y=0;y<128;y++)for(int x=0;x<128;x++)if(Color.alpha(icon.getPixel(x,y))>128)opaque++;
            assertTrue("Empty icon for "+ids[n],opaque>250);
            for(Bitmap previous:icons)assertFalse("Two different items share the same rendered icon: "+ids[n],icon.sameAs(previous));icons.add(icon);
            sheet.drawBitmap(icon,n%4*180+26,n/4*190+10,null);
            String name=a.data.items[ids[n]].name;sheet.drawText(name,n%4*180+9,n/4*190+166,p);
        }
        screenshot("native-item-icons",gallery);
    }
    @Test public void nativeBackpackAndCraftingShowIconsAndCraftFromRecipeDetails()throws Exception {
        GameActivity a=create();a.start(false);a.engine.inventory[76]=1;a.engine.inventory[3]=1;a.engine.inventory[8]=1;a.engine.inventory[6]=1;a.engine.inventory[67]=2;
        render(a,720,1280);
        a.inventory();GamePanels.Panel bag=a.panels.top();
        View content=bag;assertFalse(containsWebView(content));assertNotNull(content.findViewWithTag("icon:67"));
        screenshot("native-backpack",dialogImage(bag));bag.dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();
        a.crafting();GamePanels.Panel recipes=a.panels.top();
        content=recipes;assertFalse(containsWebView(content));assertNotNull(content.findViewWithTag("icon:5"));
        Bitmap compact=dialogImage(recipes);assertTrue(recipes.card.getHeight()<720);
        screenshot("native-crafting",compact);content.findViewWithTag("recipe:5").performClick();
        GamePanels.Panel detail=a.panels.top();content=detail;
        assertNotNull(content.findViewWithTag("icon:3"));assertNotNull(content.findViewWithTag("icon:8"));assertNotNull(content.findViewWithTag("icon:6"));
        android.widget.Button create=button(content,"Elkészítés");assertNotNull(create);assertTrue(create.isEnabled());screenshot("native-recipe",dialogImage(detail));create.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();assertEquals(1,a.engine.inventory[5]);assertEquals(1,a.engine.inventory[76]);assertEquals(0,a.engine.inventory[3]);
        a.panels.top().dismiss();Shadows.shadowOf(Looper.getMainLooper()).idle();assertFalse(a.paused);
    }
    @Test public void harvestPortraitPreservesProportionsAndTouchCoordinates(){
        HarvestLayout layout=new HarvestLayout();
        for(int height:new int[]{900,1120,1280,1496,1600}){
            layout.update(720,height,false);
            assertEquals(layout.sx,layout.sy,.001);
            assertEquals(360,layout.fieldX(360),.001);
            assertEquals(320,layout.fieldY((height-70)/2f),.001);
            assertTrue(layout.top>=205);
            assertTrue(layout.top+640*layout.sy<=layout.action.top-65);
        }
    }

    @Test public void harvestSceneryInBothOrientations()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.paused=true;
        activity.gameView.screen=GameView.HARVEST;
        for(int tool:new int[]{HarvestGame.COCONUT,HarvestGame.BOW,HarvestGame.ROD,HarvestGame.NET}){
            HarvestGame game=new HarvestGame(tool,0,4,42);
            activity.engine.harvest=game;
            if(tool==HarvestGame.COCONUT)game.coconutHits[2]=1;
            if(tool==HarvestGame.NET)game.action();
            for(int step=0;step<15;step++)game.update(.1f);
            Bitmap portrait=render(activity,720,1280);
            Bitmap wide=render(activity,1280,720);
            screenshot("harvest-"+tool+"-portrait",portrait);
            Bitmap tall=render(activity,616,1280);
            screenshot("harvest-"+tool+"-tall",tall);
            assertNotEquals(0xff102e2e,tall.getPixel(308,40));
            assertEquals(0xff102e2e,tall.getPixel(308,151));
            screenshot("harvest-"+tool+"-landscape",wide);
            // Both orientations use the same inset gold rim and filled action.
            assertEquals(0xffedc37e,portrait.getPixel(645,38));
            assertEquals(0xffedc37e,wide.getPixel(1187,25));
            assertEquals(0xffedc37e,portrait.getPixel(650,1090));
            assertEquals(0xffedc37e,wide.getPixel(1220,543));
            assertTrue(portrait.sameAs(render(activity,720,1280)));
            // A rounded clip, shared by the scenery and the moving foreground.
            assertEquals(0xff102e2e,portrait.getPixel(22,287));
            assertNotEquals(0xff102e2e,portrait.getPixel(56,320));
            assertNotEquals(wide.getPixel(260,2),wide.getPixel(300,45));
            // No second framed panel at the old field boundary (640 - 340 * 720/640).
            assertNotEquals(0xffedc37e,wide.getPixel(257,360));
            assertNotEquals(portrait.getPixel(85,410),portrait.getPixel(345,410));
            game.update(.1f);
            assertRegionChanged(portrait,render(activity,720,1280),20,285,680,640);
        }
    }

    @Test public void harvestResultsUseTheActivityAndFitShortAndLongMessages()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.paused=true;
        activity.gameView.screen=GameView.HARVEST;
        for(int tool:new int[]{HarvestGame.COCONUT,HarvestGame.BOW,HarvestGame.ROD,HarvestGame.NET}){
            HarvestGame game=new HarvestGame(tool,0,4,42);
            assertEquals("PRÓBÁLD ÚJRA",GameView.harvestHeading(game,false));
            game.won=true;
            assertEquals("MENTÉSRE VÁR",GameView.harvestHeading(game,true));
            String expected=tool==HarvestGame.COCONUT?"SIKERES KÓKUSZSZÜRET":
                tool==HarvestGame.BOW?"SIKERES VADÁSZAT":"SIKERES FOGÁS";
            assertEquals(expected,GameView.harvestHeading(game,false));
        }
        HarvestGame coconut=new HarvestGame(HarvestGame.COCONUT,0,1,42);
        activity.engine.harvest=coconut;
        coconut.attempts=7;
        coconut.total=5;
        for(int i=0;i<5;i++){
            coconut.coconutHits[i]=2;
            coconut.coconutFall[i]=580-coconut.coconutY[i];
        }
        coconut.finished=coconut.won=true;
        Bitmap result=render(activity,360,760);
        screenshot("harvest-coconut-success",result);
        assertNull(activity.engine.harvest);
        assertEquals(0xff102e2e,result.getPixel(180,269));
        assertNotEquals(0xff102e2e,result.getPixel(50,269));
        assertNotEquals(0xff102e2e,result.getPixel(180,331));
        HarvestGame rod=new HarvestGame(HarvestGame.ROD,0,1,42);
        activity.engine.harvest=rod;
        rod.elapsed=45;
        rod.finished=true;
        Bitmap timeout=render(activity,800,600);
        screenshot("harvest-rod-timeout",timeout);
        // The second line of the long message still fits on the card.
        assertEquals(0xff102e2e,timeout.getPixel(400,233));
        assertNotEquals(0xff102e2e,timeout.getPixel(400,260));
        assertNull(activity.engine.harvest);
    }

    @Test public void wideHarvestRodUsesTheVisibleFieldWithInsetsAndRestoresAfterRotation()throws Exception {
        GameActivity a=create();a.start(false);shore(a.engine,5);
        a.engine.inventory[14]=1;a.engine.inventory[90]=2;
        assertEquals("",a.engine.startHarvest(HarvestGame.ROD,-1,42));
        a.gameView.screen=GameView.HARVEST;
        HarvestGame game=a.engine.harvest;
        render(a,720,1280);
        a.gameView.setPadding(45,0,0,0);
        Bitmap scene=render(a,1280,545);
        screenshot("native-wide-fishing",scene);
        assertNotEquals(0xff102e2e,scene.getPixel(20,305)); // scenery continues under the cutout
        assertNotEquals(0xff102e2e,scene.getPixel(70,305));
        assertNotEquals(0xff102e2e,scene.getPixel(1200,305));
        // The 640-unit-high field fills the safe height, with its midpoint at x=662.5.
        float unit=545/640f,mid=662.5f;
        touch(a,MotionEvent.ACTION_DOWN,mid-160*unit,410*unit);
        assertEquals(200,game.hookX,.01);
        assertEquals(410,game.hookY,.01);
        touch(a,MotionEvent.ACTION_MOVE,mid+140*unit,250*unit);
        assertEquals(500,game.hookX,.01);
        assertEquals(250,game.hookY,.01);
        touch(a,MotionEvent.ACTION_UP,mid+140*unit,250*unit);
        tap(a,mid+(game.fishX[0]-360)*unit,game.fishY[0]*unit);
        assertTrue(game.hooked);
        touch(a,MotionEvent.ACTION_DOWN,mid+(game.hookX-360)*unit,game.hookY*unit);
        touch(a,MotionEvent.ACTION_MOVE,mid,37);
        touch(a,MotionEvent.ACTION_UP,mid,37);
        assertTrue(game.won);
        screenshot("native-wide-result",render(a,1280,545));
        assertEquals(1,a.engine.inventory[game.reward]);
        tap(a,1155,435);
        assertEquals(GameView.WORLD,a.gameView.screen);
        assertEquals(1,a.engine.inventory[90]);
    }

    @Test public void wideHarvestCoconutSupportsTwoThumbsAndRotation()throws Exception {
        GameActivity a=create();a.start(false);a.engine.inventory[3]=2;
        assertEquals("",a.engine.startHarvest(HarvestGame.COCONUT,a.engine.nearestPalm(),7));
        a.gameView.screen=GameView.HARVEST;
        HarvestGame game=a.engine.harvest;
        screenshot("native-wide-coconut",render(a,1280,545));
        float angle=game.angle;
        multi(a,MotionEvent.ACTION_DOWN,new int[]{7},new float[]{90},new float[]{411});
        a.gameView.lastFrame=System.nanoTime()-60_000_000;
        render(a,1280,545);
        assertTrue(game.angle<angle);
        for(int action:new int[]{MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_POINTER_UP}){
            multi(a,action|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),new int[]{7,12},
                    new float[]{90,1156},new float[]{411,435});
        }
        assertEquals(1,game.attempts);
        assertTrue(game.flying);
        render(a,720,1280);
        assertSame(game,a.engine.harvest);
        assertEquals(1,a.engine.inventory[3]);
        tap(a,630,58);
        assertEquals(GameView.WORLD,a.gameView.screen);
    }

    @Test public void wideHarvestNetAndHuntHaveSideButtonsOnTabletAndPhone()throws Exception {
        GameActivity a=create();a.start(false);shore(a.engine,4);
        a.engine.inventory[83]=1;a.engine.inventory[26]=1;
        assertEquals("",a.engine.startHarvest(HarvestGame.NET,-1,42));
        a.gameView.screen=GameView.HARVEST;
        screenshot("native-wide-net",render(a,1024,768));
        tap(a,925,645);
        assertTrue(a.engine.harvest.dropping);
        tap(a,944,48);
        assertEquals(GameView.WORLD,a.gameView.screen);
        int target=a.engine.findObject(4);a.engine.x=target%180+.5f;a.engine.y=target/180+1.5f;
        a.engine.inventory[81]=1;a.engine.inventory[45]=1;
        assertEquals("",a.engine.startHarvest(HarvestGame.BOW,target,9));
        a.gameView.screen=GameView.HARVEST;
        screenshot("native-wide-hunt",render(a,1280,720));
        tap(a,640,45);
        assertEquals(GameView.HARVEST,a.gameView.screen);
        tap(a,1150,574);
        assertEquals(1,a.engine.harvest.attempts);
        tap(a,1190,54);
        assertEquals(GameView.WORLD,a.gameView.screen);
    }

    @Test public void coconutActionUsesTwoFingerStickAndFireWithoutReleaseShots()throws Exception {
        GameActivity a=create();a.start(false);a.engine.inventory[3]=2;
        int palm=a.engine.nearestPalm();assertTrue(palm>=0);a.engine.selected=palm;
        render(a,720,1280);
        tap(a,500,1112);
        assertEquals(GameView.HARVEST,a.gameView.screen);assertEquals(1,a.engine.inventory[3]);render(a,720,1280);HarvestGame g=a.engine.harvest;
        assertEquals(HarvestGame.COCONUT,g.tool);float angle=g.angle,power=g.power;
        multi(a,MotionEvent.ACTION_DOWN,new int[]{7},new float[]{87},new float[]{1086});tick(a,5);
        assertTrue(g.angle<angle);assertTrue(g.power>power);assertEquals(0,g.attempts);
        screenshot("native-coconut-joystick",render(a,720,1280));
        multi(a,MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),new int[]{7,12},new float[]{87,500},new float[]{1086,1110});
        multi(a,MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),new int[]{7,12},new float[]{87,500},new float[]{1086,1110});
        assertTrue(g.flying);assertEquals(1,g.attempts);
        multi(a,MotionEvent.ACTION_UP,new int[]{7},new float[]{87},new float[]{1086});assertEquals(1,g.attempts);
        while(g.flying&&!g.finished)g.update(.1f);
        angle=g.angle;power=g.power;tick(a,3);assertEquals(angle,g.angle,0);assertEquals(power,g.power,0);
        touch(a,MotionEvent.ACTION_DOWN,500,1110);touch(a,MotionEvent.ACTION_CANCEL,500,1110);touch(a,MotionEvent.ACTION_UP,500,1110);assertEquals(1,g.attempts);
        touch(a,MotionEvent.ACTION_DOWN,186,1127);a.onPause();a.onResume();tick(a,3);assertEquals(angle,g.angle,0);
        a.onBackPressed();assertEquals(GameView.WORLD,a.gameView.screen);assertEquals(1,a.engine.inventory[3]);
    }
    @Test public void strawShoesCanBeEquippedSwappedAndTakenOffAcrossRestarts()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int straw=109,hide=107;
        game.inventory[straw]=1;
        game.inventory[hide]=1;
        activity.inventory();
        activity.panels.top().findViewWithTag("inventory:"+straw).performClick();
        pressDialogButton(activity.panels.top(),"Felveszem");
        assertTrue(game.isWorn(straw));
        assertEquals(0,game.inventory[straw]);
        assertTrue(containsText(activity.panels.top().findViewWithTag("inventory:"+straw),"Viselve"));

        assertThrows(IOException.class,()->game.toggleClothing(hide,()->{throw new IOException();}));
        assertTrue(game.isWorn(straw));
        assertEquals(1,game.inventory[hide]);
        activity.panels.top().findViewWithTag("inventory:"+hide).performClick();
        pressDialogButton(activity.panels.top(),"Felveszem");
        assertFalse(game.isWorn(straw));
        assertEquals(1,game.inventory[straw]);

        GameActivity resumed=create();
        resumed.start(true);
        assertTrue(resumed.engine.isWorn(hide));
        assertEquals(0,resumed.engine.inventory[hide]);
        resumed.inventory();
        resumed.panels.top().findViewWithTag("inventory:"+hide).performClick();
        pressDialogButton(resumed.panels.top(),"Leveszem");
        assertFalse(resumed.engine.isWorn(hide));
        assertEquals(1,resumed.engine.inventory[hide]);
        assertEquals(1,resumed.engine.inventory[straw]);
    }

    @Test public void bambooShowsMacheteLocationAndCanBeCutWithIt(){
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int bamboo=game.findObject(GameEngine.BAMBOO_ITEM);
        int machete=game.findObject(GameEngine.MACHETE_ITEM);
        game.x=bamboo%180+.5f;
        game.y=bamboo/180+1.5f;
        game.selected=bamboo;
        render(activity,720,1280);
        tap(activity,500,1112);
        assertEquals(GameView.MAP,activity.gameView.screen);
        Bitmap map=render(activity,720,1280);
        float px=24+(machete%180+.5f)*672/180;
        float py=MAP_TOP+(machete/180+.5f)*672/180;
        assertMapFlag("Machete",activity,map,px,py,FOCUS_FLAG);
        assertEquals(0,game.inventory[GameEngine.BAMBOO_ITEM]);

        activity.onBackPressed();
        game.objects[machete]=0;
        game.inventory[GameEngine.MACHETE_ITEM]=1;
        tap(activity,500,1112);
        assertEquals(1,game.inventory[GameEngine.BAMBOO_ITEM]);
        assertEquals(1,game.inventory[GameEngine.MACHETE_ITEM]);
        assertEquals(-1,game.objectAt(bamboo));
    }

    private static final int GOAT_HOME=15*180+43;
    private GameActivity movingGoat(){
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        game.x=42.5f;game.y=15.5f;game.say("");
        game.inventory[81]=1;game.inventory[45]=1;
        for(int i=0;i<40&&game.objectAt(GOAT_HOME)==4;i++)game.update(.1f,0,0);
        assertEquals(GOAT_HOME+180,game.wildlifeTapTarget(GOAT_HOME));
        activity.gameView.centerCamera();
        return activity;
    }

    @Test public void visibleAnimalInReachCanBeChosenAcrossTheRangeBoundary(){
        GameActivity a=movingGoat();
        GameEngine g=a.engine;
        g.x=43.5f;g.y=14.5f;
        a.gameView.centerCamera();
        render(a,720,1280);
        tap(a,500,1112);
        assertNotNull(g.harvest);
        assertEquals(GOAT_HOME+180,g.harvest.targetTile);
        assertEquals(0,g.inventory[45]);
    }

    @Test public void visibleAnimalOutOfReachCannotStartAnEarlyHunt(){
        GameActivity a=movingGoat();
        GameEngine g=a.engine;
        g.x=43.5f;g.y=17.5f;
        g.selected=GOAT_HOME+180;
        assertFalse(g.startHarvest(81,g.selected,7).isEmpty());
        assertEquals(1,g.inventory[45]);
        for(int i=0;i<12;i++)g.update(.1f,0,0);
        assertEquals("",g.startHarvest(81,g.selected,7));
    }

    @Test public void visibleAnimalExplainsMissingEquipmentWithoutSpendingAnything()throws Exception {
        GameActivity a=movingGoat();
        GameEngine g=a.engine;
        g.inventory[81]=0;
        screenshot("animal-missing",render(a,720,1280));
        tap(a,500,1112);
        assertTrue(containsText(a.panels,g.data.items[81].name));
        assertNull(g.harvest);
        assertEquals(1,g.inventory[45]);
        g.inventory[81]=1;g.inventory[45]=0;
        render(a,1280,720);
        tap(a,1060,650);
        assertTrue(containsText(a.panels,g.data.items[45].name));
        assertNull(g.harvest);
        assertEquals(0,g.inventory[45]);
    }

    @Test public void visibleAnimalAndPickupCanSwapWithADistantSelection()throws Exception {
        GameActivity a=movingGoat();
        GameEngine g=a.engine;
        int branch=GOAT_HOME-2;
        g.objects[branch]=9;
        g.selected=g.findObject(76);
        assertFalse(g.near(g.selected,1.8f));
        screenshot("animal-choice",render(a,720,1280));
        assertTrue(g.interactionTarget()==branch||g.interactionTarget()==GOAT_HOME+180);
        tap(a,312,627);
        assertEquals(branch,g.interactionTarget());
        render(a,720,1280);
        tap(a,408,601); // Upper body crosses into the tile above the animal's feet.
        assertEquals(GOAT_HOME+180,g.selected);
        assertEquals(g.selected,g.interactionTarget());
        render(a,720,1280);
        tap(a,500,1112);
        assertNotNull(g.harvest);
        assertEquals(8,g.objectAt(branch));
    }

    @Test public void visibleAnimalDoesNotReplaceAPickupOrGetHiddenByADistantPalm(){
        GameActivity a=movingGoat();
        GameEngine g=a.engine;
        int branch=GOAT_HOME-2;
        g.objects[branch]=9;
        g.selected=branch;
        int before=g.inventory[8];
        render(a,720,1280);
        tap(a,500,1112);
        assertEquals(before+1,g.inventory[8]);
        assertNull(g.harvest);
        assertEquals(1,g.inventory[45]);
        for(int tile=0;tile<g.objects.length;tile++){
            if(g.coconutPalm(tile)&&!g.near(tile,5)){g.selected=tile;break;}
        }
        assertTrue(g.coconutPalm(g.selected));
        render(a,720,1280);
        tap(a,500,1112);
        assertNotNull(g.harvest);
        assertEquals(GOAT_HOME+180,g.harvest.targetTile);
    }

    @Test public void visibleAnimalSecondButtonTargetsAnimalAndNotNearbyPickup(){
        GameActivity a=movingGoat();
        GameEngine g=a.engine;
        int branch=GOAT_HOME-2;
        g.objects[branch]=9;
        g.selected=branch;
        render(a,720,1280);
        tap(a,320,1112);
        assertNotNull(g.harvest);
        assertEquals(GOAT_HOME+180,g.harvest.targetTile);
        assertEquals(8,g.objectAt(branch));
    }

    @Test public void visibleAnimalAllSpeciesFollowTheSpriteOnBothApproaches(){
        GameActivity a=create();
        a.start(false);
        // Give every roaming species the same unobstructed southbound step.
        byte[] seeds=a.data.layers[GameData.OBJECTS];
        byte original=seeds[GOAT_HOME];
        int tested=0;
        try{
            for(int id=0;id<a.data.items.length;id++){
                if(id==55||a.data.items[id].attributes[2]!=HarvestGame.BOW)continue;
                seeds[GOAT_HOME]=(byte)(id+1);
                int dest=GOAT_HOME+180;
                for(boolean manual:new boolean[]{false,true}){
                    GameEngine g=a.engine=new GameEngine(a.data);
                    g.x=40.5f;g.y=16.5f;
                    g.inventory[81]=1;g.inventory[45]=1;
                    int far=g.findObject(76);
                    for(int i=0;i<40&&g.objectAt(GOAT_HOME)==id;i++)g.update(.1f,0,0);
                    assertEquals(id,g.objectAt(dest));
                    for(int phase=0;phase<3;phase++){
                        g.selected=far;
                        if(phase>0)for(int i=0;i<6;i++)g.update(.1f,0,0);
                        a.gameView.centerCamera();
                        render(a,360,640);
                        float remaining=phase==2?0:g.wildlifeStepRemaining();
                        float spriteY=640*.49f+12-24*remaining-GameView.sizeFor(id)/4;
                        tap(a,252,spriteY);
                        assertEquals(a.data.items[id].name+" phase "+phase,dest,g.selected);
                        if(phase<2)g.stop();
                    }
                    assertFalse(g.route.isEmpty());
                    if(manual)g.selected=far;
                    if(manual){
                        for(int i=0;i<8;i++)g.update(.1f,1,0);
                    }else{
                        for(int i=0;i<12&&!g.route.isEmpty();i++)g.update(.1f,0,0);
                    }
                    assertTrue(g.route.isEmpty());
                    assertEquals(dest,g.interactionTarget());
                    assertEquals("",g.harvestRequirement(81,dest));
                }
                tested++;
            }
        }finally{seeds[GOAT_HOME]=original;}
        assertEquals(15,tested);
    }

    @Test public void wildlifeMoveAndDestinationArriveTogetherBetweenObjectScans()throws Exception {
        GameActivity activity=create();activity.start(false);
        GameEngine game=activity.engine;
        int home=15*180+43;
        game.x=42.5f;game.y=15.5f;
        IslandFrame frame=new IslandFrame();
        org.json.JSONObject initial=new org.json.JSONObject(frame.update(game,0,0,1,15));
        byte[] objects=java.util.Base64.getDecoder().decode(initial.getString("objects"));
        assertEquals(5,objects[home]);
        for(int i=0;i<40&&game.objectAt(home)==4;i++)game.update(.1f,0,0);
        int target=game.wildlifeTapTarget(home);
        assertNotEquals(home,target);
        org.json.JSONObject start=new org.json.JSONObject(frame.update(game,33,0,1,15));
        assertTrue(start.getBoolean("objectDelta"));
        byte[] edits=java.util.Base64.getDecoder().decode(start.getString("objects"));
        assertEquals(0,edits.length%3);
        for(int i=0;i<edits.length;i+=3){
            int index=((edits[i]&255)<<8)|(edits[i+1]&255);
            objects[index]=edits[i+2];
        }
        assertEquals(5,objects[target]);assertEquals(0,objects[home]);
        assertTrue(start.getDouble("glideLeft")>.9);
        for(int i=0;i<5;i++)game.update(.1f,0,0);
        org.json.JSONObject mid=new org.json.JSONObject(frame.update(game,66,0,1,15));
        assertTrue(mid.getDouble("glideLeft")>.4&&mid.getDouble("glideLeft")<.7);
        assertFalse(mid.has("objects"));
        assertEquals(home,game.wildlifeStepOrigin(target));
        for(int i=0;i<7;i++)game.update(.1f,0,0);
        assertEquals(target,game.wildlifeStepOrigin(target));
    }

    @Test public void tappingARoamingAnimalStartsTheHuntAtItsNewTile(){
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int home=15*180+43;
        game.x=42.5f;game.y=15.5f;
        game.inventory[81]=1;game.inventory[45]=1;
        for(int frame=0;frame<40&&game.objectAt(home)==4;frame++)game.update(.1f,0,0);
        int moved=game.wildlifeTapTarget(home);
        assertNotEquals(home,moved);
        assertEquals(4,game.objectAt(moved));
        activity.gameView.centerCamera();
        render(activity,720,1280);

        tap(activity,408,627);
        assertEquals(moved,game.selected);
        tap(activity,500,1112);
        assertNotNull(game.harvest);
        assertEquals(moved,game.harvest.targetTile);
        assertEquals(4,game.harvest.targetItem);
    }

    @Test public void predictedDescendingBirdShotEarnsExactlyOneSavedReward()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int bird=51,target=game.findObject(bird);
        game.x=target%180+.5f;
        game.y=target/180+1.5f;
        game.selected=target;
        game.inventory[81]=1;
        game.inventory[45]=1;
        render(activity,720,1280);
        tap(activity,500,1112);
        HarvestGame hunt=game.harvest;
        assertNotNull(hunt);
        render(activity,720,1280);
        float flight=-1;
        search:for(int angle=15;angle<=85;angle+=5)for(int power=40;power<=100;power+=5){
            hunt.aim(angle,power);
            for(float t=.08f;t<2.8f;t+=.04f)if(hunt.bowPreview(t).hit()){
                flight=t;
                break search;
            }
        }
        assertTrue(flight>0);
        assertTrue(hunt.bowPreview(flight).descending());
        tap(activity,500,1110);
        assertTrue(hunt.flying);
        for(int frame=0;frame<100&&hunt.flying&&!hunt.finished;frame++)hunt.update(.05f);
        render(activity,720,1280);
        assertTrue(hunt.won);
        assertEquals(1,game.inventory[bird]);
        assertEquals(-1,game.objectAt(target));
        GameEngine saved=new GameEngine(activity.data);
        saved.load(activity.localBackup().primary());
        assertEquals(1,saved.inventory[bird]);
        assertEquals(0,saved.inventory[45]);
    }

    @Test public void rodJoystickMovesHooksAndReelsWithSeparateButton()throws Exception {
        GameActivity a=create();a.start(false);shore(a.engine,5);a.engine.inventory[14]=1;a.engine.inventory[90]=1;
        assertEquals("",a.engine.startHarvest(14,-1,42));a.gameView.screen=GameView.HARVEST;render(a,720,1280);HarvestGame g=a.engine.harvest;
        float x=g.hookX,y=g.hookY;touch(a,MotionEvent.ACTION_DOWN,169,1168);tick(a,8);touch(a,MotionEvent.ACTION_UP,169,1168);
        assertTrue(g.hookX>x+40);assertTrue(g.hookY>y+40);assertFalse(g.hooked);assertFalse(g.finished);
        g.fishX[0]=g.hookX;g.fishY[0]=g.hookY;g.fishSpeed[0]=0;tap(a,500,1110);assertTrue(g.hooked);
        screenshot("native-fishing-joystick",render(a,720,1280));int reward=g.reward;
        touch(a,MotionEvent.ACTION_DOWN,128,1069);tick(a,20);touch(a,MotionEvent.ACTION_UP,128,1069);
        assertTrue(g.won);assertEquals(1,a.engine.inventory[reward]);assertEquals(0,a.engine.inventory[90]);
        tap(a,500,1110);assertEquals(GameView.WORLD,a.gameView.screen);a.start(true);assertEquals(1,a.engine.inventory[reward]);
    }
    @Test public void oppositeStickReversesTravelAndCamera(){
        GameActivity activity=create();activity.start(false);
        GameEngine game=activity.engine;
        float x=game.x,y=game.y;
        for(int fps:new int[]{60,120,30,24}){
            game.stop();
            IslandCamera camera=new IslandCamera(0);
            while(!camera.settled())camera.advance(100);
            float dt=1f/fps,travel=0;
            // Calm follow: the half-turn behind the reversed travel takes
            // several seconds at 0.52 rad/s, so allow nine seconds total.
            for(int i=0;i<fps*9;i++){
                // Keep each step on open ground while feeding real engine deltas to the camera.
                game.x=x;game.y=y;
                game.update(dt,i<fps?1:-1,0);
                float dx=game.x-x;
                camera.follow(dx,game.y-y,dt);
                if(i>=fps && i<fps*2)travel+=dx;
                if(i==fps*2-1)assertTrue("fps="+fps+" displacement="+travel,travel < -2);
            }
            assertEquals("fps="+fps,Math.PI/2,camera.yaw(),.025);
            game.stop();
            float restartX=game.x;
            game.update(dt,1,0);
            assertTrue("A new gesture must start in its own direction",game.x>restartX);
        }
    }

    @Test public void walkingKeepsItsPoseAcrossJoystickSeamsAndZeroTimeFrames(){
        GameActivity activity=create();activity.start(false);
        GameEngine game=activity.engine;
        game.update(.01f,1,0);
        game.update(.01f,1,.45f);
        assertEquals(0,game.playerFacing());
        float phase=game.animation;
        game.update(0,0,0);
        assertTrue(game.walking);
        assertEquals(phase,game.animation,0);
        // Velocity arcs into the new stick direction, so the pose follows
        // sustained input rather than snapping on the first frame. Reset
        // the position each frame to isolate facing from terrain.
        float startX=game.x,startY=game.y;
        for(int i=0;i<40;i++){game.update(.005f,1,.65f);game.x=startX;game.y=startY;}
        assertEquals(1,game.playerFacing());
        game.update(.01f,1,.4f);
        assertEquals(1,game.playerFacing());
        for(int i=0;i<40;i++){game.update(.005f,1,0);game.x=startX;game.y=startY;}
        game.update(.01f,1,-.45f);
        assertEquals(0,game.playerFacing());
        for(int i=0;i<40;i++){game.update(.005f,1,-.65f);game.x=startX;game.y=startY;}
        assertEquals(7,game.playerFacing());
        game.update(.01f,0,0);
        assertFalse(game.walking);
        game.update(.01f,1,-.4f);
        assertEquals(0,game.playerFacing());
    }

    @Test public void equippedWalkMovesBetweenFrames()throws Exception {
        GameActivity activity=create();activity.start(false);
        GameEngine game=activity.engine;
        for(int id:new int[]{113,100,103,109}){
            game.inventory[id]=1;
            assertTrue(game.toggleClothing(id,()->{}));
        }
        game.walking=true;game.direction=0;
        activity.paused=true;
        activity.gameView.centerCamera();
        Bitmap first=render(activity,720,1280);
        game.animation=.8f;
        Bitmap second=render(activity,720,1280);
        assertRegionChanged(first,second,330,530,60,78);
        assertEquals(2,game.playerFacing());
    }

    @Test public void allEquippedSlotsChangeTheRenderedCharacter()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        activity.paused=true;
        Arrays.fill(game.data.layers[GameData.DECOR],(byte)0);
        Arrays.fill(game.objects,(byte)0);
        Bitmap previous=render(activity,720,1280);
        int[] clothes={113,100,103,109};
        for(int item:clothes){
            game.inventory[item]=1;
            assertTrue(game.toggleClothing(item,()->{}));
            activity.gameView.centerCamera();
            Bitmap next=render(activity,720,1280);
            assertRegionChanged(previous,next,300,510,120,128);
            previous=next;
        }
        screenshot("native-visible-equipment",previous);
        game.direction=1;
        game.walking=true;game.animation=2;
        Bitmap west=render(activity,720,1280);
        assertTrue(game.toggleClothing(109,()->{}));
        assertRegionChanged(west,render(activity,720,1280),315,607,90,24);
    }

    @Test public void minigameToolsRenderInDifferentOrientations()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        activity.gameView.screen=GameView.HARVEST;
        activity.paused=true;
        for(int item:new int[]{113,100,103,109}){
            game.inventory[item]=1;
            assertTrue(game.toggleClothing(item,()->{}));
        }
        game.harvest=new HarvestGame(HarvestGame.BOW,0,51,9);
        game.harvest.aim(20,60);
        Bitmap low=render(activity,720,1280);
        game.harvest.aim(70,60);
        Bitmap high=render(activity,720,1280);
        assertRegionChanged(low,high,22,797,122,96);
        screenshot("native-archer-aim",high);

        game.harvest=new HarvestGame(HarvestGame.ROD,-1,-1,9);
        game.harvest.moveHook(130,160);
        Bitmap shortCast=render(activity,720,1280);
        game.harvest.moveHook(550,290);
        Bitmap longCast=render(activity,720,1280);
        assertRegionChanged(shortCast,longCast,140,289,220,68);
        screenshot("native-angler-rod",longCast);
    }

    private void assertRegionChanged(Bitmap a,Bitmap b,int x,int y,int width,int height){
        assertFalse(Bitmap.createBitmap(a,x,y,width,height).sameAs(Bitmap.createBitmap(b,x,y,width,height)));
    }

    @Test public void draggingTheHookDoesNotSetItOnRelease(){
        GameActivity activity=create();
        activity.start(false);shore(activity.engine,5);
        activity.engine.inventory[14]=1;activity.engine.inventory[90]=1;
        assertEquals("",activity.engine.startHarvest(14,-1,42));
        activity.gameView.screen=GameView.HARVEST;
        render(activity,720,1280);
        HarvestGame game=activity.engine.harvest;
        game.fishX[0]=360;game.fishY[0]=130;game.fishSpeed[0]=0;
        touch(activity,MotionEvent.ACTION_DOWN,300,415f);
        touch(activity,MotionEvent.ACTION_MOVE,360,415f);
        touch(activity,MotionEvent.ACTION_UP,360,415f);
        assertTrue(game.canHookFish());
        assertFalse(game.hooked);
        tap(activity,500,1110);
        assertTrue(game.hooked);
    }

    @Test public void contextualRodButtonCatchesReelsSavesExactlyOneFish()throws Exception {
        GameActivity a=create();a.start(false);shore(a.engine,5);
        Arrays.fill(a.engine.objects,(byte)0);
        a.engine.inventory[14]=1;a.engine.inventory[90]=2;render(a,720,1280);
        tap(a,500,1112);
        assertFalse(a.paused);assertEquals(GameView.HARVEST,a.gameView.screen);assertEquals(1,a.engine.inventory[90]);
        render(a,720,1280);HarvestGame g=a.engine.harvest;int reward=g.reward;
        screenshot("native-fishing",render(a,720,1280));
        tap(a,500,1110);
        assertFalse(g.finished);assertFalse(g.hooked);
        assertEquals(1,a.engine.inventory[90]);
        touch(a,MotionEvent.ACTION_DOWN,g.fishX[0],285+g.fishY[0]);
        touch(a,MotionEvent.ACTION_UP,g.fishX[0],285+g.fishY[0]);assertTrue(g.hooked);
        touch(a,MotionEvent.ACTION_DOWN,g.hookX,285+g.hookY);
        touch(a,MotionEvent.ACTION_MOVE,360,325);touch(a,MotionEvent.ACTION_UP,360,325);
        GameEngine beforeNextFrame=new GameEngine(a.data);
        beforeNextFrame.load(a.localBackup().primary());
        assertEquals(1,beforeNextFrame.inventory[reward]);
        render(a,720,1280);assertTrue(g.won);assertEquals(1,a.engine.inventory[reward]);
        render(a,720,1280);assertEquals(1,a.engine.inventory[reward]);assertNull(a.engine.harvest);
        tap(a,360,1110);assertEquals(GameView.WORLD,a.gameView.screen);
        a.start(true);assertEquals(1,a.engine.inventory[reward]);assertEquals(1,a.engine.inventory[90]);
    }

    @Test public void fishingCancelAndBackgroundDoNotHookOrSpendAgain(){
        GameActivity a=create();a.start(false);shore(a.engine,5);
        a.engine.inventory[14]=1;a.engine.inventory[90]=1;render(a,720,1280);
        tap(a,500,1112);
        assertEquals(GameView.HARVEST,a.gameView.screen);
        assertEquals(0,a.engine.inventory[90]);
        render(a,720,1280);HarvestGame g=a.engine.harvest;
        float fishY=285+g.fishY[0];
        touch(a,MotionEvent.ACTION_DOWN,g.fishX[0],fishY);
        touch(a,MotionEvent.ACTION_CANCEL,g.fishX[0],fishY);
        touch(a,MotionEvent.ACTION_UP,g.fishX[0],fishY);
        assertFalse(g.hooked);
        assertFalse(g.finished);
        float elapsed=g.elapsed;
        a.onPause();a.onResume();tick(a,3);
        assertFalse(g.hooked);
        assertEquals(0,a.engine.inventory[90]);
        assertTrue(g.elapsed>=elapsed);
        a.onBackPressed();
        assertEquals(GameView.WORLD,a.gameView.screen);
        assertNull(a.engine.harvest);
        assertEquals(0,a.engine.inventory[90]);
    }

    @Test public void holdingTheActionButtonThroughTheFinishKeepsTheResultOpen(){
        GameActivity a=create();a.start(false);shore(a.engine,5);
        a.engine.inventory[14]=1;a.engine.inventory[90]=1;
        assertEquals("",a.engine.startHarvest(14,-1,42));
        a.gameView.screen=GameView.HARVEST;
        render(a,720,1280);
        HarvestGame g=a.engine.harvest;int reward=g.reward;
        g.moveHook(g.fishX[0],g.fishY[0]);g.action();
        assertTrue(g.hooked);
        // The press starts before the result exists; releasing it afterwards
        // must not dismiss the result the player has not seen yet.
        touch(a,MotionEvent.ACTION_DOWN,500,1110);
        g.moveHook(360,40);
        assertTrue(g.finished&&g.won);
        render(a,720,1280);
        touch(a,MotionEvent.ACTION_UP,500,1110);
        assertEquals(GameView.HARVEST,a.gameView.screen);
        assertEquals(1,a.engine.inventory[reward]);
        // A press that starts outside the button and slides onto it neither.
        touch(a,MotionEvent.ACTION_DOWN,500,1000);
        touch(a,MotionEvent.ACTION_UP,500,1110);
        assertEquals(GameView.HARVEST,a.gameView.screen);
        // A fresh tap on the result button closes it, reward stays single.
        tap(a,500,1110);
        assertEquals(GameView.WORLD,a.gameView.screen);
        assertEquals(1,a.engine.inventory[reward]);
    }

    @Test public void completedHuntRetriesSaveWithoutDuplicatingTheReward()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int target=game.findObject(42);
        assertTrue(target>=0);
        game.x=target%180+.5f;
        game.y=target/180+1.5f;
        game.selected=target;
        game.inventory[81]=1;
        game.inventory[45]=2;
        assertEquals("",game.startHarvest(81,target,29));
        activity.gameView.screen=GameView.HARVEST;
        assertTrue(activity.save());
        SaveBackup.Snapshot before=activity.localBackup();
        File blocked=blockNextCheckpoint(activity);

        HarvestGame hunt=game.harvest;
        hunt.finished=hunt.won=true;
        render(activity,720,1280);
        assertEquals(GameView.HARVEST,activity.gameView.screen);
        assertSame(hunt,game.harvest);
        assertEquals(42,game.objectAt(target));
        assertEquals(target,game.selected);
        assertEquals(0,game.inventory[42]);
        tap(activity,500,1110);
        assertTrue(before.sameSaves(activity.localBackup()));
        assertEquals(0,game.inventory[42]);

        Files.delete(blocked.toPath());
        tap(activity,500,1110);
        assertNull(game.harvest);
        assertEquals(-1,game.objectAt(target));
        assertEquals(1,game.inventory[42]);
        assertEquals(1,game.inventory[45]);
        activity.onPause();

        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(1,restarted.engine.inventory[42]);
        assertEquals(1,restarted.engine.inventory[45]);
        assertEquals(-1,restarted.engine.objectAt(target));
    }

    @Test public void netResultRetriesSaveWithoutDuplicatingRewardOrPotato()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        shore(game,4);
        game.inventory[83]=1;
        game.inventory[26]=1;
        assertEquals("",game.startHarvest(83,-1,42));
        activity.gameView.screen=GameView.HARVEST;
        assertTrue(activity.save());
        HarvestGame net=game.harvest;
        int reward=net.reward;
        net.finished=net.won=true;
        File blocked=blockNextCheckpoint(activity);
        render(activity,720,1280);
        assertSame(net,game.harvest);
        assertEquals(0,game.inventory[reward]);
        assertEquals(0,game.inventory[26]);
        Files.delete(blocked.toPath());
        tap(activity,500,1110);
        assertNull(game.harvest);
        assertEquals(1,game.inventory[reward]);
        assertEquals(0,game.inventory[26]);
        assertEquals(1,game.inventory[83]);
        activity.onPause();
        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(1,restarted.engine.inventory[reward]);
        assertEquals(0,restarted.engine.inventory[26]);
    }

    @Test public void restartRecoversStagedHuntAndSkipsAnAlreadyPublishedResult()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int target=game.findObject(42);
        assertTrue(target>=0);
        game.x=target%180+.5f;
        game.y=target/180+1.5f;
        game.inventory[81]=1;
        game.inventory[45]=2;
        assertEquals("",game.startHarvest(81,target,29));
        activity.gameView.screen=GameView.HARVEST;
        assertTrue(activity.save());
        SaveBackup.Snapshot before=activity.localBackup();
        File blocked=blockNextCheckpoint(activity);
        game.harvest.finished=game.harvest.won=true;
        render(activity,720,1280);
        assertTrue(before.sameSaves(activity.localBackup()));

        File root=activity.getFilesDir();
        File journal=new File(root,SaveBackup.PENDING_HARVEST);
        byte[] staged=Files.readAllBytes(journal.toPath());
        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(GameView.TITLE,restarted.gameView.screen);
        assertTrue(journal.isFile());
        assertTrue(before.sameSaves(restarted.localBackup()));

        Files.delete(blocked.toPath());
        restarted.start(true);
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(1,restarted.engine.inventory[42]);
        assertEquals(1,restarted.engine.inventory[45]);
        assertEquals(-1,restarted.engine.objectAt(target));
        assertFalse(journal.exists());

        // Model a stop just after publication, before the journal was removed.
        Files.write(journal.toPath(),staged);
        File published=SaveBackup.activeDirectory(root);
        assertEquals(published,SaveBackup.recoverPendingHarvest(root,activity.data));
        assertFalse(journal.exists());
        GameActivity reopened=create();
        reopened.start(true);
        assertEquals(1,reopened.engine.inventory[42]);
        assertEquals(1,reopened.engine.inventory[45]);
        assertEquals(-1,reopened.engine.objectAt(target));
    }

    @Test public void corruptPendingResultIsQuarantinedAndLeavesThePreviousSavePlayable()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        activity.engine.food=64;
        activity.returnToTitle();
        SaveBackup.Snapshot before=activity.localBackup();
        File root=activity.getFilesDir();
        File journal=new File(root,SaveBackup.PENDING_HARVEST);
        byte[] invalid={0x43,0x53,0x42,0x31,1};
        Files.write(journal.toPath(),invalid);

        activity.start(true);
        assertEquals(GameView.TITLE,activity.gameView.screen);
        assertTrue(before.sameSaves(activity.localBackup()));
        assertFalse(journal.exists());
        File[] rejected=root.listFiles((directory,name)->name.startsWith("invalid-harvest-"));
        assertNotNull(rejected);
        assertEquals(1,rejected.length);
        assertArrayEquals(invalid,Files.readAllBytes(rejected[0].toPath()));

        activity.start(true);
        assertEquals(GameView.WORLD,activity.gameView.screen);
        assertEquals(64,activity.engine.food,0);
    }
    @Test public void netAndHuntingRenderAndBackCancelsWithoutRefundOrWorldMovement()throws Exception {
        GameActivity a=create();a.start(false);shore(a.engine,4);
        a.engine.inventory[83]=1;a.engine.inventory[26]=1;
        assertEquals("",a.engine.startHarvest(83,-1,42));a.gameView.screen=GameView.HARVEST;
        screenshot("native-net",render(a,720,1280));float x=a.engine.x,y=a.engine.y;
        tap(a,360,1110);assertTrue(a.engine.harvest.dropping);
        a.paused=true;float time=a.engine.harvest.elapsed;
        a.gameView.lastFrame=System.nanoTime()-90_000_000;render(a,720,1280);
        assertEquals(time,a.engine.harvest.elapsed,0);a.paused=false;
        a.onBackPressed();assertEquals(GameView.WORLD,a.gameView.screen);assertNull(a.engine.harvest);assertEquals(0,a.engine.inventory[26]);
        assertEquals(x,a.engine.x,0);assertEquals(y,a.engine.y,0);
        int target=a.engine.findObject(4);a.engine.x=target%180+.5f;a.engine.y=target/180+1.5f;
        a.engine.inventory[81]=1;a.engine.inventory[45]=1;
        assertEquals("",a.engine.startHarvest(81,target,9));a.gameView.screen=GameView.HARVEST;
        screenshot("native-hunting",render(a,720,1280));
        float beforeAngle=a.engine.harvest.angle;touch(a,MotionEvent.ACTION_DOWN,186,1127);tick(a,6);touch(a,MotionEvent.ACTION_UP,186,1127);assertTrue(a.engine.harvest.angle>beforeAngle);
        tap(a,500,1110);assertTrue(a.engine.harvest.flying);assertEquals(1,a.engine.harvest.attempts);
        a.onBackPressed();assertNull(a.engine.harvest);assertEquals(4,a.engine.objectAt(target));
    }
    private boolean containsText(View view,String text){
        if(view instanceof android.widget.TextView t&&t.getText().toString().contains(text))return true;
        if(view instanceof android.view.ViewGroup group)for(int i=0;i<group.getChildCount();i++)if(containsText(group.getChildAt(i),text))return true;
        return false;
    }
    @Test public void lethalFoodClosesSheetsPersistsDeathAndRestoresLastLivingCheckpoint()throws Exception {
        GameActivity a=create();a.start(false);GameEngine e=a.engine;
        e.health=40;e.food=52;e.water=61;e.inventory[31]=1;e.inventory[76]=1;e.objects[(int)e.y*180+(int)e.x+1]=17;a.save();
        byte[] before=Files.readAllBytes(activeSave(a,SaveBackup.CHECKPOINT).toPath());
        a.inventory();GamePanels.Panel bag=a.panels.top();
        bag.findViewWithTag("inventory:31").performClick();
        GamePanels.Panel detail=a.panels.top();View content=detail;
        assertTrue(containsText(content,"Élet -50"));assertTrue(containsText(content,"Élet 40 → 0"));assertTrue(containsText(content,"életet vesz el"));
        screenshot("native-food-warning",dialogImage(detail));
        button(content,"Fogyasztás").performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(GameView.DEAD,a.gameView.screen);assertFalse(bag.isShowing());assertFalse(detail.isShowing());
        assertTrue(e.isDead());assertEquals(0,e.inventory[31]);assertArrayEquals(before,Files.readAllBytes(activeSave(a,SaveBackup.CHECKPOINT).toPath()));
        screenshot("native-death",render(a,720,1280));screenshot("native-death-1080x2400",render(a,1080,2400));
        a.onPause();assertArrayEquals(before,Files.readAllBytes(activeSave(a,SaveBackup.CHECKPOINT).toPath()));
        GameActivity resumed=create();resumed.start(true);assertEquals(GameView.DEAD,resumed.gameView.screen);
        assertEquals(0,resumed.engine.inventory[31]);render(resumed,720,1280);
        tap(resumed,360,780);assertEquals(GameView.WORLD,resumed.gameView.screen);
        assertEquals(40,resumed.engine.health,0);assertEquals(1,resumed.engine.inventory[31]);assertEquals(1,resumed.engine.inventory[76]);
        resumed.start(true);assertEquals(40,resumed.engine.health,0);assertFalse(resumed.engine.isDead());
    }
    @Test public void foodPreviewShowsOriginalValuesAndDisablesMissingTool()throws Exception {
        GameActivity a=create();a.start(false);Arrays.fill(a.engine.objects,(byte)0);
        a.engine.inventory[1]=1;a.engine.food=40;a.engine.water=50;a.engine.health=70;
        a.inventory();GamePanels.Panel bag=a.panels.top();
        bag.findViewWithTag("inventory:1").performClick();
        GamePanels.Panel detail=a.panels.top();View content=detail;
        assertTrue(containsText(content,"Víz +25"));assertFalse(button(content,"Fogyasztás").isEnabled());
        detail.dismiss();bag.dismiss();a.engine.inventory[3]=1;
        a.inventory();bag=a.panels.top();
        bag.findViewWithTag("inventory:1").performClick();
        detail=a.panels.top();content=detail;
        assertTrue(button(content,"Fogyasztás").isEnabled());button(content,"Fogyasztás").performClick();
        assertEquals(43,a.engine.food,0);assertEquals(75,a.engine.water,0);assertEquals(78,a.engine.health,0);
        assertEquals(1,a.engine.inventory[3]);assertEquals(0,a.engine.inventory[1]);assertFalse(button(content,"Fogyasztás").isEnabled());
    }
    @Test public void rewardedAdRequiresEarnedCallbackAndIgnoresStaleCallbacks(){
        GameActivity activity=create();
        class TestAds extends RestAds {
            Runnable reward,done;
            @Override boolean enabled(){return true;}
            @Override void request(GameActivity activity,java.util.function.BooleanSupplier ready,
                                   Runnable reward,Runnable done){
                assertTrue(ready.getAsBoolean());
                this.reward=reward;this.done=done;
            }
        }
        TestAds ads=new TestAds();
        activity.ads=ads;
        RewardOffers offers=new RewardOffers(activity);
        int[] granted={0};
        offers.request(()->true,()->granted[0]++);
        Runnable staleReward=ads.reward,staleDone=ads.done;
        staleDone.run(); // Dismissed or unavailable without a reward.
        assertEquals(0,granted[0]);
        offers.request(()->true,()->granted[0]++);
        staleReward.run();staleDone.run();
        assertEquals(0,granted[0]);
        ads.reward.run();ads.reward.run();
        ads.done.run();ads.done.run();
        assertEquals(1,granted[0]);
    }

    @Test public void releaseSleepIsTheOnlyNormalSaveAndDeathRecoverySurvivesRestart()throws Exception {
        GameActivity activity=create();
        android.content.pm.ApplicationInfo app=activity.getApplicationInfo();
        int flags=app.flags;
        app.flags&=~android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE;
        try{
            activity.start(false);
            GameEngine game=activity.engine;
            assertFalse(activity.hasSave());
            int tile=(int)game.y*180+(int)game.x+1;
            game.objects[tile]=10;
            game.selected=tile;
            game.inventory[13]=3;
            assertTrue(activity.save());
            activity.onPause();
            assertFalse(activity.hasSave());
            activity.onResume();
            render(activity,720,1280);
            tap(activity,500,1112);
            pressDialogButton(activity.panels.top(),"Hosszú pihenés");
            assertFalse(activity.hasSave());
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(179));
            assertFalse(activity.hasSave());
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            assertEquals(GameView.WORLD,activity.gameView.screen);
            assertSame(game,activity.engine);
            assertNull(activity.panels.top());
            assertFalse(activity.paused);
            assertTrue(activity.hasSave());
            byte[] slept=Files.readAllBytes(activeSave(activity,SaveBackup.PRIMARY).toPath());
            activity.start(true);
            assertEquals(3,activity.engine.inventory[13]);
            activity.engine.health=0;
            assertTrue(activity.checkGameOver());
            activity.returnToTitle();
            activity.start(true);
            assertEquals(GameView.DEAD,activity.gameView.screen);
            activity.recoverAfterDeath(false);
            assertEquals(0,activity.engine.inventory[13]);
            assertArrayEquals(slept,Files.readAllBytes(activeSave(activity,SaveBackup.PRIMARY).toPath()));
            activity.returnToTitle();
            activity.start(true);
            assertEquals(GameView.WORLD,activity.gameView.screen);
            assertEquals(0,activity.engine.inventory[13]);
        }finally{
            app.flags=flags;
        }
    }

    @Test public void releaseCampCanSaveImmediatelyWhenAnAdIsUnavailable()throws Exception {
        GameActivity activity=create();
        android.content.pm.ApplicationInfo app=activity.getApplicationInfo();
        int flags=app.flags;
        app.flags&=~android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE;
        try{
            activity.start(false);
            activity.ads=new RestAds(){
                @Override boolean enabled(){return true;}
                @Override void request(GameActivity game,java.util.function.BooleanSupplier ready,Runnable reward,Runnable done){
                    assertTrue(ready.getAsBoolean());
                    done.run();
                }
            };
            GameEngine game=activity.engine;
            int tile=(int)game.y*180+(int)game.x+1;
            game.objects[tile]=10;
            game.selected=tile;
            game.hour=22;game.health=30;game.energy=20;game.inventory[13]=3;
            render(activity,720,1280);
            tap(activity,500,1112);
            pressDialogButton(activity.panels.top(),"Hosszú pihenés");
            pressDialogButton(activity.panels.top(),"Reklám megtekintése és ébredés");
            assertFalse(activity.hasSave());
            pressDialogButton(activity.panels.top(),"Mentés és kilépés pihenés nélkül");
            assertEquals(GameView.TITLE,activity.gameView.screen);
            assertTrue(activity.hasSave());
            activity.start(true);
            assertEquals(22,activity.engine.hour,0);
            assertEquals(30,activity.engine.health,0);
            assertEquals(20,activity.engine.energy,0);
            assertEquals(3,activity.engine.inventory[13]);
        }finally{
            app.flags=flags;
        }
    }

    @Test public void releaseRewardedWakeFromBedSavesAndKeepsPlaying()throws Exception {
        GameActivity activity=create();
        android.content.pm.ApplicationInfo app=activity.getApplicationInfo();
        int flags=app.flags;
        app.flags&=~android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE;
        try{
            activity.start(false);
            activity.ads=new RestAds(){
                @Override boolean enabled(){return true;}
                @Override void request(GameActivity game,java.util.function.BooleanSupplier ready,Runnable reward,Runnable done){
                    assertTrue(ready.getAsBoolean());
                    game.onPause();
                    reward.run();
                    reward.run();
                    game.onResume();
                    done.run();
                }
            };
            GameEngine game=activity.engine;
            int bed=(int)game.y*180+(int)game.x+1;
            game.objects[bed]=(byte)(GameEngine.SINGLE_BED_ITEM+1);
            game.selected=bed;
            game.hour=22;game.health=30;game.food=60;game.water=60;game.energy=20;
            render(activity,720,1280);
            tap(activity,500,1112);
            pressDialogButton(activity.panels.top(),"Hosszú pihenés");
            assertTrue(containsText(activity.panels.top(),"02:00"));
            assertEquals(GameView.WORLD,activity.gameView.screen);
            pressDialogButton(activity.panels.top(),"Reklám megtekintése és ébredés");
            assertEquals(GameView.WORLD,activity.gameView.screen);
            assertSame(game,activity.engine);
            assertNull(activity.panels.top());
            assertFalse(activity.paused);
            assertEquals(6,game.hour,0);
            assertEquals(52,game.food,0);
            GameEngine saved=new GameEngine(activity.data);
            saved.load(activity.localBackup().primary());
            assertEquals(game.day,saved.day);
            assertEquals(game.food,saved.food,0);
        }finally{
            app.flags=flags;
        }
    }

    @Test public void nightRestPersistsCancelsAndOnlyPaysOnce()throws Exception {
        GameActivity a=create();a.start(false);
        GameEngine e=a.engine;
        int tile=(int)e.y*180+(int)e.x+1;
        e.objects[tile]=10;e.selected=tile;e.hour=22;e.health=20;e.day=4;
        e.food=60;e.water=60;e.energy=10;
        render(a,720,1280);tap(a,500,1112);
        assertTrue(containsText(a.panels.top(),"3 perc"));
        pressDialogButton(a.panels.top(),"Hosszú pihenés");
        assertTrue(containsText(a.panels.top(),"03:00"));
        screenshot("native-night-rest",dialogImage(a.panels.top()));
        a.onPause();a.onDestroy();
        GameActivity b=create();b.start(true);
        assertTrue(containsText(b.panels.top(),"Felébredés"));
        pressDialogButton(b.panels.top(),"Felébredés jutalom nélkül");
        assertEquals(20,b.engine.health,0);
        assertEquals(22,b.engine.hour,0);
        b.ads=new RestAds(){
            int attempts;
            @Override boolean enabled(){return true;}
            @Override boolean freeSkip(){return false;}
            @Override void request(GameActivity activity,java.util.function.BooleanSupplier ready,Runnable reward,Runnable done){
                assertTrue(ready.getAsBoolean());
                if(++attempts==2){
                    activity.onPause();
                    reward.run();reward.run();
                    activity.onResume();
                }
                done.run();
            }
        };
        b.engine.selected=tile;
        render(b,720,1280);tap(b,500,1112);
        pressDialogButton(b.panels.top(),"Hosszú pihenés");
        pressDialogButton(b.panels.top(),"Reklám megtekintése és ébredés");
        assertEquals(22,b.engine.hour,0);
        pressDialogButton(b.panels.top(),"Reklám megtekintése és ébredés");
        assertEquals(6,b.engine.hour,0);assertEquals(5,b.engine.day);
        assertEquals(90,b.engine.health,0);assertEquals(100,b.engine.energy,0);
        assertEquals(52,b.engine.food,0);assertEquals(48,b.engine.water,0);
        GameActivity c=create();c.start(true);
        assertNull(c.panels.top());assertEquals(5,c.engine.day);assertEquals(52,c.engine.food,0);
        c.engine.objects[tile]=11;
        assertEquals(3,c.engine.restMinutes(tile));
        c.engine.objects[tile+180]=16;
        assertEquals(2,c.engine.restMinutes(tile));
    }

    @Test public void nightRestFreeSkipInPlayRelease()throws Exception {
        checkFreeRestSkip("0.9");
    }

    @Test public void nightRestFreeSkipInTestRelease()throws Exception {
        checkFreeRestSkip("0.9-test1");
    }

    private void checkFreeRestSkip(String version)throws Exception {
        GameActivity a=create();a.versionLabel=version;a.start(false);
        GameEngine e=a.engine;
        int tile=(int)e.y*180+(int)e.x+1;
        e.objects[tile]=10;e.selected=tile;e.hour=22;e.health=20;e.day=4;
        e.food=60;e.water=60;e.energy=10;
        render(a,720,1280);tap(a,500,1112);
        pressDialogButton(a.panels.top(),"Hosszú pihenés");
        assertTrue(containsText(a.panels.top(),"03:00"));
        assertFalse(containsText(a.panels.top(),"Reklám megtekintése és ébredés"));
        pressDialogButton(a.panels.top(),"Pihenés átugrása");
        assertEquals(6,e.hour,0);assertEquals(5,e.day);
        assertEquals(90,e.health,0);assertEquals(100,e.energy,0);
        assertEquals(52,e.food,0);assertEquals(48,e.water,0);
        assertNull(a.panels.top());
        // The skip is saved like a finished rest, not replayed on restart.
        GameActivity b=create();b.start(true);
        assertNull(b.panels.top());assertEquals(5,b.engine.day);
    }

    @Test public void restRequiresConfirmationAndWarnsBeforeSuppliesRunOut()throws Exception {
        GameActivity a=create();a.start(false);GameEngine e=a.engine;
        int camp=(int)e.y*180+(int)e.x+1;e.objects[camp]=18;e.selected=camp;
        e.food=7;e.water=11;e.energy=23;e.hour=23;e.day=2;
        render(a,720,1280);tap(a,500,1112);
        GamePanels.Panel confirm=a.panels.top();
        assertTrue(containsText(confirm,"egyél és igyál"));screenshot("native-rest-preview",dialogImage(confirm));
        pressDialogButton(confirm,"Mégsem");Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(23,e.hour,0);assertEquals(7,e.food,0);assertEquals(11,e.water,0);assertEquals(23,e.energy,0);
        tap(a,500,1112);confirm=a.panels.top();
        pressDialogButton(confirm,"Hosszú pihenés");
        assertEquals(23,e.hour,0);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(301,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(7,e.hour,0);assertEquals(3,e.day);assertEquals(100,e.energy,0);assertEquals(0,e.food,0);assertEquals(0,e.water,0);
    }

    @Test public void shortRestWaitsForCompletionAndSavesOnlyAfterSuccess()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int camp=(int)game.y*180+(int)game.x+1;
        game.objects[camp]=18;
        game.selected=camp;
        game.health=78;game.food=40;game.water=30;game.energy=20;game.hour=23;
        assertTrue(activity.save());
        render(activity,720,1280);
        var clock=Shadows.shadowOf(Looper.getMainLooper());

        tap(activity,500,1112);
        assertTrue(containsText(activity.panels.top(),"Élet: 78 → 100"));
        pressDialogButton(activity.panels.top(),"Rövid pihenés");
        clock.idleFor(9,TimeUnit.SECONDS);
        assertEquals(78,game.health,0);
        pressDialogButton(activity.panels.top(),"Mégsem");
        clock.idleFor(2,TimeUnit.SECONDS);
        assertEquals(78,game.health,0);

        File blocked=blockNextCheckpoint(activity);
        tap(activity,500,1112);
        pressDialogButton(activity.panels.top(),"Rövid pihenés");
        clock.idleFor(10,TimeUnit.SECONDS);
        assertNull(activity.panels.top());
        assertEquals(78,game.health,0);

        Files.delete(blocked.toPath());
        tap(activity,500,1112);
        pressDialogButton(activity.panels.top(),"Rövid pihenés");
        clock.idleFor(10,TimeUnit.SECONDS);
        assertNull(activity.panels.top());
        GameEngine saved=new GameEngine(game.data);
        saved.load(activity.localBackup().primary());
        assertEquals(100,game.health,0);
        assertEquals(100,saved.health,0);
        assertEquals(40,saved.food,0);
        assertEquals(30,saved.water,0);
        assertEquals(20,saved.energy,0);
        assertEquals(23,saved.hour,0);
    }

    @Test public void longRestAndBackpackEatingRetryAfterSaveFailure()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int camp=(int)game.y*180+(int)game.x+1;
        game.objects[camp]=18;
        game.selected=camp;
        game.hour=23;game.day=2;game.food=20;game.water=30;game.energy=23;game.health=64;
        game.inventory[0]=1;
        assertTrue(activity.save());
        render(activity,720,1280);

        File blocked=blockNextCheckpoint(activity);
        tap(activity,500,1112);
        assertTrue(containsText(activity.panels.top(),"04:00"));
        pressDialogButton(activity.panels.top(),"Hosszú pihenés");
        assertEquals(23,game.hour,0);assertEquals(2,game.day);
        assertEquals(20,game.food,0);assertEquals(30,game.water,0);
        assertEquals(23,game.energy,0);
        Files.delete(blocked.toPath());
        render(activity,720,1280);tap(activity,500,1112);
        pressDialogButton(activity.panels.top(),"Hosszú pihenés");
        File endBlocked=blockNextCheckpoint(activity);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(301,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(23,game.hour,0);
        Files.delete(endBlocked.toPath());
        pressDialogButton(activity.panels.top(),"Mentés újra");
        assertEquals(7,game.hour,0);assertEquals(3,game.day);
        assertEquals(12,game.food,0);assertEquals(18,game.water,0);
        assertEquals(100,game.energy,0);
        GameEngine saved=new GameEngine(game.data);
        saved.load(activity.localBackup().primary());
        assertEquals(7,saved.hour,0);assertEquals(12,saved.food,0);

        blocked=blockNextCheckpoint(activity);
        activity.inventory();
        GamePanels.Panel bag=activity.panels.top();
        bag.findViewWithTag("inventory:0").performClick();
        GamePanels.Panel detail=activity.panels.top();
        assertTrue(containsText(detail,"Élelem 12 → 15"));
        button(detail,"Fogyasztás").performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(1,game.inventory[0]);
        assertEquals(12,game.food,0);assertEquals(18,game.water,0);
        assertEquals(64,game.health,0);
        Files.delete(blocked.toPath());
        button(detail,"Fogyasztás").performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(0,game.inventory[0]);
        assertEquals(15,game.food,0);assertEquals(33,game.water,0);
        assertEquals(72,game.health,0);
        saved.load(activity.localBackup().primary());
        assertEquals(0,saved.inventory[0]);assertEquals(15,saved.food,0);
    }

    @Test public void shortRestBackgroundAndBackCancelWithoutHealing()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int camp=(int)game.y*180+(int)game.x+1;
        game.objects[camp]=18;
        game.selected=camp;
        game.health=50;
        assertTrue(activity.save());
        render(activity,720,1280);
        var clock=Shadows.shadowOf(Looper.getMainLooper());

        tap(activity,500,1112);
        pressDialogButton(activity.panels.top(),"Rövid pihenés");
        clock.idleFor(5,TimeUnit.SECONDS);
        activity.onPause();
        clock.idleFor(11,TimeUnit.SECONDS);
        assertEquals(50,game.health,0);
        GameEngine saved=new GameEngine(game.data);
        saved.load(activity.localBackup().primary());
        assertEquals(50,saved.health,0);

        activity.onResume();
        render(activity,720,1280);tap(activity,500,1112);
        pressDialogButton(activity.panels.top(),"Rövid pihenés");
        clock.idleFor(5,TimeUnit.SECONDS);
        activity.onBackPressed();
        clock.idleFor(11,TimeUnit.SECONDS);
        assertEquals(50,game.health,0);
    }

    @Test public void starvationDeathWithFailedSaveKeepsLivingCheckpoint()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        game.health=40;game.food=0;game.water=50;
        assertTrue(activity.save());
        byte[] checkpoint=Files.readAllBytes(
            activeSave(activity,SaveBackup.CHECKPOINT).toPath());
        File blocked=blockNextCheckpoint(activity);
        game.health=.001f;
        game.update(.1f,0,0);
        assertTrue(game.isDead());
        activity.checkGameOver();
        assertEquals(GameView.DEAD,activity.gameView.screen);
        assertArrayEquals(checkpoint,Files.readAllBytes(
            activeSave(activity,SaveBackup.CHECKPOINT).toPath()));
        Files.delete(blocked.toPath());

        // The death could not be recorded, so a restart returns to the last
        // successfully saved living state instead of inventing a death save.
        GameActivity restarted=create();
        restarted.start(true);
        assertFalse(restarted.engine.isDead());
        assertEquals(40,restarted.engine.health,0);
        assertEquals(0,restarted.engine.food,0);
    }

    @Test public void corruptCheckpointAndCancelledRestartPreserveCurrentSave()throws Exception {
        GameActivity a=create();a.start(false);a.engine.inventory[76]=1;a.engine.health=0;a.checkGameOver();
        File current=activeSave(a,SaveBackup.PRIMARY),checkpoint=activeSave(a,SaveBackup.CHECKPOINT);
        byte[] before=Files.readAllBytes(current.toPath());Files.write(checkpoint.toPath(),new byte[]{1,2,3});
        a.restoreCheckpoint();assertTrue(a.engine.isDead());assertEquals(GameView.DEAD,a.gameView.screen);
        assertArrayEquals(before,Files.readAllBytes(current.toPath()));
        render(a,720,1280);tap(a,360,880);
        GamePanels.Panel confirm=a.panels.top();
        pressDialogButton(confirm,"Mégsem");Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(a.engine.isDead());assertEquals(1,a.engine.inventory[76]);assertArrayEquals(before,Files.readAllBytes(current.toPath()));
        a.confirmNewGame();confirm=a.panels.top();
        pressDialogButton(confirm,"Új kaland");Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(a.engine.isDead());assertEquals(0,a.engine.inventory[76]);
        a.engine.health=0;a.checkGameOver();a.restoreCheckpoint();
        assertFalse(a.engine.isDead());assertEquals(0,a.engine.inventory[76]);
    }

    @Test public void lethalHuntingFailureShowsDeathWithoutDuplicatingAnimalOrAmmunition()throws Exception {
        GameActivity a=create();a.start(false);GameEngine e=a.engine;
        int target=e.findObject(42);assertTrue(target>=0);e.x=target%180+.5f;e.y=target/180+1.5f;
        e.health=40;e.inventory[81]=1;e.inventory[45]=1;
        assertEquals("",e.startHarvest(81,target,29));a.gameView.screen=GameView.HARVEST;a.save();
        SaveBackup.Snapshot before=a.localBackup();
        File blocked=blockNextCheckpoint(a);
        e.harvest.finished=true;e.harvest.won=false;render(a,720,1280);
        assertEquals(GameView.HARVEST,a.gameView.screen);assertEquals(40,e.health,0);
        assertTrue(e.animalDeathNotice().isEmpty());
        assertNotNull(e.harvest);assertTrue(before.sameSaves(a.localBackup()));
        Files.delete(blocked.toPath());
        a.onPause();
        assertEquals(GameView.DEAD,a.gameView.screen);assertTrue(e.isDead());assertNull(e.harvest);
        assertEquals(42,e.objectAt(target));assertEquals(0,e.inventory[45]);assertEquals(0,e.inventory[42]);
        assertArrayEquals(before.checkpoint(),a.localBackup().checkpoint());
        a.restoreCheckpoint();assertFalse(a.engine.isDead());assertEquals(40,a.engine.health,0);
        assertEquals(0,a.engine.inventory[45]);assertEquals(42,a.engine.objectAt(target));
    }

    @Test public void islandAnimalAttackUsesWornFootwearAndRestoresLastLivingSave()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameEngine game=activity.engine;
        int target=((int)game.y+1)*180+(int)game.x+1;
        game.objects[target]=(byte)(42+1);
        game.inventory[109]=1;game.health=40;
        render(activity,720,1280);
        tap(activity,655,1018);
        activity.panels.top().findViewWithTag("inventory:109").performClick();
        GamePanels.Panel clothing=activity.panels.top();
        assertTrue(containsText(clothing,"Aligátor támadásakor viselve felezi a sebzést."));
        button(clothing,"Felveszem").performClick();
        assertTrue(game.isWorn(109));
        activity.onBackPressed();
        assertFalse(activity.paused);

        byte[] checkpoint=activity.localBackup().checkpoint();
        for(int frame=0;frame<10;frame++)game.update(.1f,0,0);
        assertEquals(15,game.health,0);
        assertTrue(game.notice.contains("Aligátor")&&game.notice.contains("Szalma lábbeli"));
        for(int frame=0;frame<10;frame++)game.update(.1f,0,0);
        render(activity,720,1280);
        assertEquals(GameView.DEAD,activity.gameView.screen);
        assertTrue(game.animalDeathNotice().contains("Aligátor"));
        assertArrayEquals(checkpoint,activity.localBackup().checkpoint());

        GameActivity restarted=create();
        restarted.start(true);
        assertEquals(GameView.DEAD,restarted.gameView.screen);
        render(restarted,720,1280);
        tap(restarted,360,780);
        assertEquals(GameView.WORLD,restarted.gameView.screen);
        assertEquals(40,restarted.engine.health,0);
        assertTrue(restarted.engine.isWorn(109));
        assertEquals(42,restarted.engine.objectAt(target));
        for(int frame=0;frame<9;frame++)restarted.engine.update(.1f,0,0);
        assertEquals(40,restarted.engine.health,0);
    }

}
