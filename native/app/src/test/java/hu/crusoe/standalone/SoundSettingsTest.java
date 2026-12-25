package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The volumes in the settings, and the game running with its ears open. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class,qualifiers="w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SoundSettingsTest {
    private SharedPreferences prefs(){return RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0);}
    private GameActivity start(String language){
        prefs().edit().putString("language",language).commit();
        return Robolectric.buildActivity(GameActivity.class).setup().get();
    }
    private Bitmap shot(GameActivity a,String name,int width,int height)throws IOException {
        View view=a.panels;
        view.measure(View.MeasureSpec.makeMeasureSpec(width*2,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height*2,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width*2,height*2);
        Bitmap image=Bitmap.createBitmap(width*2,height*2,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        File dir=new File(System.getProperty("crusoe.artifacts","build/verification"));
        dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}
        return image;
    }

    @Test public void threeVolumesAreKept()throws Exception {
        for(String language:new String[]{"hu","en"}){
            GameActivity a=start(language);
            assertEquals("Usual volume",80,a.sound.percent(SoundBoard.MUSIC));
            a.settings(SettingsPanel.GAME);
            a.panels.top().findViewWithTag("volumes").performClick();
            GamePanels.Panel sheet=a.panels.top();
            shot(a,"sound-volumes-"+language,412,915);
            shot(a,"sound-volumes-wide-"+language,915,412);
            int value=20;
            for(String key:new String[]{SoundBoard.MUSIC,SoundBoard.AMBIENCE,SoundBoard.EFFECTS}){
                SeekBar bar=sheet.findViewWithTag("volume:"+key);
                assertEquals(16,bar.getProgress());
                assertTrue("Easy to grab",bar.getHeight()>=a.dp(48));
                bar.setProgress(value/5);
                assertEquals(value,a.sound.percent(key));
                assertEquals(value,prefs().getInt(key,-1));
                value-=10;
            }
            sheet.cancel();
            assertNotNull("Back in the settings",a.panels.top().findViewWithTag("volumes"));
            prefs().edit().clear().commit();
        }
    }

    @Test public void gainsFollowTheSlider(){
        assertEquals(0,SoundBoard.gain(0),0);
        assertEquals(1,SoundBoard.gain(80),.001);
        assertTrue(SoundBoard.gain(40)<.4f&&SoundBoard.gain(100)<1.6f);
    }

    @Test public void soundNeverStopsTheGame()throws Exception {
        for(boolean on:new boolean[]{true,false}){
            prefs().edit().putBoolean("sound",on).commit();
            org.robolectric.android.controller.ActivityController<GameActivity> controller=Robolectric.buildActivity(GameActivity.class).setup();
            GameActivity a=controller.get();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            a.start(false);
            a.engine.quests.record(QuestManager.EV_PICKUP,3);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            assertTrue("Everything that happened was taken up",a.engine.quests.heard.isEmpty());
            a.feedback();
            controller.pause().resume();
            a.settings(SettingsPanel.GAME);
            controller.pause().stop().destroy();
        }
    }
}
