package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.ComponentCallbacks2;
import android.os.Looper;
import android.view.View;
import android.webkit.WebView;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowWebView;

/** The 3D page loads behind the title screen and stays at hand after going back to 2D. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
public class IslandStandbyTest {
    private static WebView page(GameActivity activity){
        WebView found=null;
        for(int i=0;i<activity.panels.getChildCount();i++)if(activity.panels.getChildAt(i) instanceof WebView web){
            assertNull("two pages",found);
            found=web;
        }
        return found;
    }
    private static void pass(int millis){Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis));}
    private static String answer(WebView web,String value){
        ShadowWebView shadow=Shadows.shadowOf(web);
        String asked=shadow.getLastEvaluatedJavascript();
        shadow.getLastEvaluatedJavascriptCallback().onReceiveValue(value);
        return asked;
    }

    @Test public void aPreparedPageAnswersTheButtonAndIsKeptForTheNextTime(){
        GameActivity activity=BarePhone.launch();
        assertNull(page(activity));
        pass(IslandStandby.LOAD_DELAY_MS+50);
        WebView web=page(activity);
        assertEquals(View.INVISIBLE,web.getVisibility());
        assertFalse(activity.gameView.islandOpen());
        Shadows.shadowOf(web).getWebViewClient().onPageFinished(web,"");
        assertTrue(answer(web,"1").contains("islandStatus"));
        // It builds the island at once, still out of sight.
        assertTrue(answer(web,"true").contains("\"terrain\""));
        assertTrue(activity.gameView.standby.loaded());

        activity.start(false);
        activity.gameView.toggleIsland();
        assertSame(web,page(activity));
        assertEquals(View.VISIBLE,web.getVisibility());
        assertTrue(activity.gameView.island.loaded());
        assertEquals(255,activity.gameView.island.draw(activity.engine,15));
        answer(web,"true");
        activity.gameView.closeIsland();
        assertFalse(activity.gameView.islandOpen());
        assertSame(web,page(activity));
        assertEquals(View.INVISIBLE,web.getVisibility());
        // Another graphics tier needs another page, and a phone short of memory gets it all back.
        activity.gameView.reloadIsland();
        assertNull(page(activity));
        pass(IslandStandby.LOAD_DELAY_MS+50);
        assertNotSame(web,page(activity));
        activity.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND);
        assertNull(page(activity));
    }

    @Test public void aPageStillAtItsModelsIsAskedAgainWithTheWholeState(){
        GameActivity activity=BarePhone.launch();
        pass(IslandStandby.LOAD_DELAY_MS+50);
        WebView web=page(activity);
        Shadows.shadowOf(web).getWebViewClient().onPageFinished(web,"");
        answer(web,"1");
        answer(web,"\"wait\"");
        assertFalse(activity.gameView.standby.loaded());
        pass(150);
        assertTrue(answer(web,"\"wait\"").contains("\"terrain\""));
        // The button does not wait for the background preparation.
        activity.start(false);
        if(!activity.gameView.islandOpen())activity.gameView.toggleIsland();
        assertSame(web,page(activity));
        pass(150);
        activity.gameView.island.draw(activity.engine,15);
        assertTrue(answer(web,"\"wait\"").contains("\"terrain\""));
        assertTrue(activity.gameView.islandOpen());
        assertFalse(activity.gameView.island.loaded());
        pass(150);
        activity.gameView.island.draw(activity.engine,15);
        assertTrue(answer(web,"true").contains("\"objects\""));
        assertTrue(activity.gameView.island.loaded());
    }

    @Test public void theHudRestsWhileThePageDraws(){
        GameActivity activity=BarePhone.launch();
        pass(IslandStandby.LOAD_DELAY_MS+50);
        WebView web=page(activity);
        Shadows.shadowOf(web).getWebViewClient().onPageFinished(web,"");
        answer(web,"1");answer(web,"true");
        activity.start(false);
        GameView view=activity.gameView;
        if(!view.islandOpen())view.toggleIsland();
        for(int i=0;i<80&&view.island.overheadAlpha()>0;i++){
            view.island.draw(activity.engine,15);
            assertFalse(view.island.pacing()&&view.island.overheadAlpha()>0);
            answer(web,"true");
            pass(50);
        }
        assertEquals(0,view.island.overheadAlpha());
        view.island.draw(activity.engine,15);
        assertTrue(view.island.pacing());
        answer(web,"true");
        assertFalse(view.island.pacing());
    }

    @Test public void aPageThatFailsInTheBackgroundStaysQuietAndTheButtonStillTries(){
        GameActivity activity=BarePhone.launch();
        activity.cameraSettings().keepView3d(false);
        activity.start(false);
        String notice=activity.engine.notice;
        pass(IslandStandby.LOAD_DELAY_MS+50);
        WebView web=page(activity);
        Shadows.shadowOf(web).getWebViewClient().onPageFinished(web,"");
        answer(web,"-1");
        assertNull(page(activity));
        assertEquals(notice,activity.engine.notice);
        activity.gameView.toggleIsland();
        assertNotNull(page(activity));
        assertEquals(View.VISIBLE,page(activity).getVisibility());
    }
}
