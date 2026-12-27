package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The title screen and the three tabs of the settings, at the density of a phone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class,qualifiers="w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TitleSettingsTest {
    // Width and height in dp: phones, a small phone, tablets, an open fold.
    private static final int[][] SCREENS={{412,915},{915,412},{360,640},{640,360},{800,1280},{1280,800},{690,740},{360,780}};

    private GameActivity create(String language){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language",language).putBoolean("view3d",false).commit();
        return BarePhone.launch();
    }
    @After public void normalPackage(){GameActivity.qaPackageForTest=null;}

    private Bitmap render(GameActivity a,int width,int height){
        View view=a.panels;
        view.measure(View.MeasureSpec.makeMeasureSpec(width*2,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height*2,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width*2,height*2);
        Bitmap image=Bitmap.createBitmap(width*2,height*2,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        return image;
    }
    private void shot(String name,Bitmap image)throws IOException {
        File dir=new File(System.getProperty("crusoe.artifacts","build/verification"));
        dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    private void tap(GameActivity a,int target,int width,int height){
        render(a,width,height);
        RectF at=a.gameView.home.bounds(target);
        assertFalse("button "+target,at.isEmpty());
        float scale=Math.min(width,height)*2/720f;
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            long now=android.os.SystemClock.uptimeMillis();
            MotionEvent event=MotionEvent.obtain(now,now,action,at.centerX()*scale,at.centerY()*scale,0);
            a.gameView.onTouchEvent(event);
            event.recycle();
        }
    }
    private Button button(View view,String text){
        if(view instanceof Button b&&text.equals(b.getText().toString()))return b;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            Button found=button(group.getChildAt(i),text);
            if(found!=null)return found;
        }
        return null;
    }
    private void shownTexts(View view,List<TextView> into){
        if(view.getVisibility()!=View.VISIBLE||view.getWidth()==0)return;
        if(view instanceof TextView text&&text.length()>0)into.add(text);
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)shownTexts(group.getChildAt(i),into);
    }

    private GameActivity saved(String language){
        GameActivity a=create(language);
        a.start(false);
        a.engine.day=27;
        a.engine.hour=15.12f;
        a.engine.health=96;
        a.engine.food=58;
        a.engine.water=64;
        a.engine.energy=50;
        a.returnToTitle();
        return a;
    }

    @Test public void firstStartOffersANewAdventureAndRestoring()throws Exception {
        GameActivity a=create("hu");
        shot("title-first",render(a,412,915));
        shot("title-first-wide",render(a,915,412));
        assertTrue(a.gameView.home.bounds(TitleScreen.RESUME).isEmpty());
        tap(a,TitleScreen.SAVES,412,915);
        GamePanels.Panel settings=a.panels.top();
        assertEquals("Beállítások",settings.title);
        assertTrue(settings.findViewWithTag("settings-tab:2").isSelected());
        assertFalse(button(settings,"Új mentésfájl").isEnabled());
        settings.cancel();
        tap(a,TitleScreen.NEW,412,915);
        assertEquals(GameView.WORLD,a.gameView.screen);
    }

    @Test public void aSavedAdventureIsSummedUpAndContinuedWithTheMainButton()throws Exception {
        GameActivity a=saved("hu");
        byte[] before=a.localBackup().primary();
        SaveSummary summary=a.saveSummary();
        assertEquals("27. nap · 15:07",summary.time());
        assertEquals("Déli part",summary.place());
        assertTrue(summary.saved(),summary.saved().matches("Mentve ma [0-2][0-9]:[0-5][0-9]"));
        shot("title-saved",render(a,412,915));
        shot("title-saved-wide",render(a,915,412));
        shot("title-saved-small",render(a,360,640));
        shot("title-saved-fold",render(a,690,740));
        shot("title-saved-tablet",render(a,800,1280));
        assertArrayEquals("Looking at the title must not touch the save",before,a.localBackup().primary());

        tap(a,TitleScreen.NEW,412,915);
        assertEquals("A saved adventure is never replaced without asking","Új kaland",a.panels.top().title);
        assertEquals(GameView.TITLE,a.gameView.screen);
        a.panels.top().cancel();
        tap(a,TitleScreen.SETTINGS,915,412);
        assertTrue(a.panels.top().findViewWithTag("settings-tab:0").isSelected());
        a.panels.top().cancel();
        tap(a,TitleScreen.RESUME,915,412);
        assertEquals(GameView.WORLD,a.gameView.screen);
        assertEquals(27,a.engine.day);
    }

    @Test public void theSummaryFollowsTheSave(){
        GameActivity a=saved("hu");
        render(a,412,915);
        String first=a.saveKey();
        a.start(true);
        a.engine.day=28;
        a.returnToTitle();
        assertNotEquals(first,a.saveKey());
        assertEquals("28. nap · 15:07",a.saveSummary().time());
    }

    @Test public void theTitleSwitchesTheLanguage()throws Exception {
        GameActivity a=saved("hu");
        tap(a,TitleScreen.ENGLISH,412,915);
        assertTrue(Texts.english);
        assertNull(a.panels.top());
        assertEquals("en",a.getSharedPreferences("game-settings",0).getString("language",""));
        assertEquals("Day 27 · 15:07",a.saveSummary().time());
        assertEquals("Southern shore",a.saveSummary().place());
        shot("title-saved-en",render(a,412,915));
        tap(a,TitleScreen.HUNGARIAN,412,915);
        assertFalse(Texts.english);
    }

    @Test public void titleButtonsFitEveryScreenWithoutOverlap(){
        for(boolean save:new boolean[]{false,true}){
            GameActivity a=save?saved("en"):create("en");
            for(int[] size:SCREENS){
                render(a,size[0],size[1]);
                float unit=720f/Math.min(size[0],size[1]);
                RectF screen=new RectF(0,0,size[0]*unit,size[1]*unit);
                String name=size[0]+"x"+size[1]+(save?" saved":" first");
                List<RectF> shown=new ArrayList<>();
                for(int i=TitleScreen.RESUME;i<=TitleScreen.ENGLISH;i++){
                    RectF at=a.gameView.home.bounds(i);
                    if(at.isEmpty()){assertTrue(name+" "+i,i==TitleScreen.RESUME&&!save);continue;}
                    assertTrue(name+" outside "+i+" "+at,screen.contains(at));
                    assertTrue(name+" too low to touch "+i,at.height()/unit>=36&&at.width()/unit>=44);
                    for(RectF other:shown)assertFalse(name+" overlap "+i,RectF.intersects(at,other));
                    shown.add(at);
                }
            }
        }
    }

    @Test public void settingsHaveThreeTabsAndKeepTheOneInUse()throws Exception {
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh";
        GameActivity a=saved("hu");
        a.settings(SettingsPanel.GAME);
        GamePanels.Panel settings=a.panels.top();
        assertNull("Test tools stay out of the released game",settings.findViewWithTag("settings-tab:3"));
        String[] names={"game","look","saves"};
        for(int tab=0;tab<3;tab++){
            settings.findViewWithTag("settings-tab:"+tab).performClick();
            shot("settings-"+names[tab],render(a,412,915));
            shot("settings-"+names[tab]+"-wide",render(a,915,412));
            for(int other=0;other<3;other++)
                assertEquals(other==tab,settings.findViewWithTag("settings-tab:"+other).isSelected());
            assertEquals(tab==0,button(settings,"Kézi").isShown());
            assertEquals(tab==1,settings.findViewWithTag("graphics:ultra").isShown());
            assertEquals(tab==2,button(settings,"Fájl választása").isShown());
            // Upright on an ordinary phone nothing has to be scrolled.
            if(tab==1){
                settings.findViewWithTag("graphics:custom").performClick();
                shot("settings-look-custom-wide",render(a,915,412));
                shot("settings-look-custom",render(a,412,915));
            }
            render(a,412,915);
            ScrollView scroll=settings.findViewWithTag("panel-scroll");
            assertTrue(names[tab],scroll.getChildAt(0).getHeight()<=scroll.getHeight());
        }
        a.setLanguage(true);
        assertTrue(a.panels.top().findViewWithTag("settings-tab:2").isSelected());
        shot("settings-saves-en",render(a,412,915));
        a.panels.top().findViewWithTag("settings-tab:0").performClick();
        shot("settings-game-en",render(a,360,640));
    }

    @Test public void linkedDriveAndFileShowTheirState()throws Exception {
        GameActivity a=saved("hu");
        DriveBackupJob.link(a,new DriveStore.Profile("one","test@example.org"));
        a.settings(SettingsPanel.SAVES);
        shot("settings-saves-linked",render(a,412,915));
        assertTrue(button(a.panels.top(),"Feltöltés most").isEnabled());
        assertNotNull(button(a.panels.top(),"Visszaállítás"));
    }

    /** The way of the emulator's run (native/proba/tools/emulator.sh) into both rooms. */
    @Test public void theTestPageLeadsIntoTheHutTheTentAndACave()throws Exception {
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.qatest";
        GameActivity a=create("hu");
        a.gameView.screen=GameView.WORLD;
        for(String home:new String[]{"Teszt: Kunyhó","Teszt: Sátor"}){
            a.settings(SettingsPanel.TESTS);
            button(a.panels.top(),home).performClick();
            for(int i=0;i<60;i++)a.engine.homestead.room.tick(1/30f,0,0);
            assertTrue(home,a.engine.homestead.room.inside());
            StringBuilder told=new StringBuilder();
            a.engine.homestead.room.write(told);
            assertEquals(home,home.endsWith("Sátor"),told.indexOf("\"tent\":1")>0);
        }
        // And into a cave, with a light, from wherever he is.
        a.settings(SettingsPanel.TESTS);
        button(a.panels.top(),"Teszt: Barlang").performClick();
        for(int i=0;i<60;i++)a.engine.finds.cave.tick(1/30f,0,0);
        assertTrue(a.engine.finds.cave.inside()&&!a.engine.homestead.room.inside()&&a.engine.finds.hasLight());
    }

    @Test public void testToolsHaveTheirOwnTab()throws Exception {
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.qatest";
        GameActivity a=create("hu");
        a.settings(SettingsPanel.TESTS);
        shot("settings-tests",render(a,412,915));
        assertTrue(button(a.panels.top(),"Teszt: Ködsziget").isShown());
        a.panels.top().findViewWithTag("settings-tab:0").performClick();
        render(a,412,915);
        assertFalse(button(a.panels.top(),"Teszt: Ködsziget").isShown());
    }

    @Test public void theTestAppMeasuresSpeedAndHasNoShortcuts()throws Exception {
        assertFalse(PerfReport.offered("hu.crusoe.standalone.fresh"));
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.test";
        GameActivity a=saved("hu");
        a.start(false);
        a.settings(SettingsPanel.TESTS);
        shot("settings-measure",render(a,412,915));
        assertNull(button(a.panels.top(),"Teszt: Ködsziget"));
        button(a.panels.top(),"Teszt: FPS-mérés indítása").performClick();
        assertTrue(a.gameView.perf.running);
        for(int i=0;i<6000;i++)a.gameView.perf.record(16_000_000L);
        a.perfReport.finish();
        if(a.gameView.islandOpen()){
            android.webkit.WebView page=null;
            for(int i=0;i<a.panels.getChildCount();i++)if(a.panels.getChildAt(i) instanceof android.webkit.WebView web)page=web;
            var shadow=org.robolectric.Shadows.shadowOf(page);
            assertEquals("window.stopPerf()",shadow.getLastEvaluatedJavascript());
            shadow.getLastEvaluatedJavascriptCallback().onReceiveValue("\"3D: 58.0 FPS\\nR\u00e9szek\"");
        }
        assertFalse(a.gameView.perf.running);
        List<TextView> texts=new ArrayList<>();
        render(a,412,915);
        shownTexts(a.panels.top(),texts);
        assertTrue(texts.stream().anyMatch(t->t.getText().toString().contains("62.5 FPS")));
        assertNotNull(button(a.panels.top(),"Eredmény másolása"));
        shot("settings-measured",render(a,412,915));
        // Only its own button closes it, and it can be opened again.
        a.panels.top().performClick();
        a.panels.top().cancel();
        assertEquals("FPS-mérés eredménye",a.panels.top().title);
        button(a.panels.top(),"Bezárás").performClick();
        assertNull(a.panels.top());
        a.settings(SettingsPanel.TESTS);
        button(a.panels.top(),"Teszt: Utolsó mérés eredménye").performClick();
        texts.clear();
        render(a,412,915);
        shownTexts(a.panels.top(),texts);
        assertTrue(texts.stream().anyMatch(t->t.getText().toString().contains("62.5 FPS")));
        assertEquals("a\nb",PerfReport.plain("\"a\\nb\""));
        assertEquals("",PerfReport.plain("null").replace("null",""));
    }

    @Test public void theMeasuredWalkHasAWayOverFreeGroundAndStaysTheSame(){
        GameActivity a=create("hu");
        a.start(false);
        GameEngine game=a.engine;
        float x=game.x,y=game.y,hour=game.hour;
        int[] way=TestWalk.way(game);
        assertNotNull(way);
        assertTrue(way.length>TestWalk.LEAST&&way.length<=TestWalk.WALKED+1);
        assertEquals("the same start wherever he stands",TestWalk.FROM,way[0]);
        for(int i=1;i<way.length;i++){
            assertTrue(game.passable(way[i]%180,way[i]/180));
            assertFalse(game.waterTile(way[i]%180,way[i]/180));
            assertTrue(Math.abs(way[i]%180-way[i-1]%180)<=1&&Math.abs(way[i]/180-way[i-1]/180)<=1);
        }
        assertArrayEquals(way,TestWalk.way(game));
        assertTrue(game.x==x&&game.y==y&&game.hour==hour);
        assertEquals("window.startWalk([[3,1],[4,1]])",TestWalk.script(new int[]{183,184}));
        System.out.println("WALK "+TestWalk.script(way));
    }

    @Test public void everyRoundOfTheWalkIsMeasuredByItself(){
        GameActivity.qaPackageForTest="hu.crusoe.standalone.fresh.test";
        GameActivity a=create("hu");
        a.start(false);
        a.perfReport.leg("");
        a.perfReport.leg("Eső");
        a.perfReport.leg("Eső");
        assertEquals("",a.perfReport.screens);
        a.perfReport.leg("");
        assertTrue(a.perfReport.screens,a.perfReport.screens.contains("Eső · kijelző"));
    }

    @Test public void settingsWordsFitTheirPlaces(){
        for(String language:new String[]{"hu","en"}){
            GameActivity a=saved(language);
            for(int tab=0;tab<3;tab++)for(int[] size:SCREENS){
                if(tab==1)a.graphics().setLevel("custom");
                a.settings(tab);
                render(a,size[0],size[1]);
                List<TextView> texts=new ArrayList<>();
                shownTexts(a.panels.top(),texts);
                assertTrue(texts.size()>10);
                for(TextView text:texts){
                    String name=language+" "+size[0]+"x"+size[1]+" "+text.getText();
                    android.text.Layout layout=text.getLayout();
                    int room=text.getHeight()-text.getCompoundPaddingTop()-text.getCompoundPaddingBottom();
                    assertTrue(name+" "+layout.getHeight()+">"+room,layout.getHeight()<=room+2);
                    // No word is broken in the middle.
                    for(int i=1;i<layout.getLineCount();i++){
                        char last=text.getText().charAt(layout.getLineStart(i)-1);
                        assertTrue(name,Character.isWhitespace(last)||last=='-'||last=='.');
                    }
                }
                a.panels.dismissAll();
            }
        }
    }

    private void insets(GameActivity a,int left,int top,int right,int bottom){
        a.panels.dispatchApplyWindowInsets(new WindowInsets.Builder()
            .setInsets(WindowInsets.Type.systemBars(),Insets.of(left,top,right,bottom)).build());
    }

    /** The painting and the page reach under the cutout, the buttons stay clear of it. */
    @Test public void buttonsKeepClearOfTheCutoutInBothOrientations()throws Exception {
        for(int[] size:new int[][]{{412,915,0,80,0,96},{915,412,96,0,60,48}}){
            GameActivity a=saved("hu");
            insets(a,size[2],size[3],size[4],size[5]);
            String name=size[0]>size[1]?"-wide":"";
            int w=size[0]*2,h=size[1]*2;
            Rect safe=new Rect(size[2],size[3],w-size[4],h-size[5]);
            Bitmap title=render(a,size[0],size[1]);
            shot("title-insets"+name,title);
            for(int[] corner:new int[][]{{2,2},{w-3,2},{2,h-3},{w-3,h-3}})
                assertEquals("painted to the edge",255,Color.alpha(title.getPixel(corner[0],corner[1])));
            // Every button answers inside the safe area, where it is drawn.
            float unit=Math.min(safe.width(),safe.height())/720f;
            RectF settings=a.gameView.home.bounds(TitleScreen.SETTINGS);
            float x=safe.left+settings.centerX()*unit,y=safe.top+settings.centerY()*unit;
            assertTrue(safe.contains((int)x,(int)(safe.top+settings.bottom*unit)));
            for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
                long now=android.os.SystemClock.uptimeMillis();
                a.gameView.onTouchEvent(MotionEvent.obtain(now,now,action,x,y,0));
            }
            assertEquals("Beállítások",a.panels.top().title);
            shot("settings-insets"+name,render(a,size[0],size[1]));
            GamePanels.Panel panel=a.panels.top();
            Rect whole=new Rect(0,0,panel.getWidth(),panel.getHeight());
            a.panels.offsetDescendantRectToMyCoords(panel,whole);
            assertEquals(new Rect(0,0,w,h),whole);
            List<TextView> texts=new ArrayList<>();
            shownTexts(panel,texts);
            for(TextView text:texts){
                Rect at=new Rect(0,0,text.getWidth(),text.getHeight());
                a.panels.offsetDescendantRectToMyCoords(text,at);
                assertTrue(text.getText()+" "+at,at.left>=safe.left&&at.right<=safe.right&&at.top>=safe.top);
            }
        }
    }

    @Test public void savedDayIsNamed(){
        Texts.english=false;
        Calendar at=new GregorianCalendar(2026,Calendar.DECEMBER,24,21,45);
        long now=new GregorianCalendar(2026,Calendar.DECEMBER,24,23,0).getTimeInMillis();
        assertEquals("Mentve ma 21:45",SaveSummary.saved(at.getTimeInMillis(),now));
        at.add(Calendar.DAY_OF_YEAR,-1);
        assertEquals("Mentve tegnap 21:45",SaveSummary.saved(at.getTimeInMillis(),now));
        at.add(Calendar.DAY_OF_YEAR,-5);
        assertTrue(SaveSummary.saved(at.getTimeInMillis(),now).startsWith("Mentve 2026"));
        assertEquals("",SaveSummary.saved(0,now));
    }
}
