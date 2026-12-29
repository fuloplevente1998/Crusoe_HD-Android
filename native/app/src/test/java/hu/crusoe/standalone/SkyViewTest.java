package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.View;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The signs of the sky over the 2D view, and that nothing of them is left when they are gone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SkyViewTest {
    private GameActivity activity;
    private GameEngine game;

    @Before public void begin()throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).commit();
        activity=BarePhone.launch();
        activity.start(false);
        game=activity.engine;
        game.x=26.5f;game.y=137.5f;game.day=2;
        game.say("");
    }
    private Bitmap picture(String name,int w,int h)throws Exception {
        GameView view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        view.layout(0,0,w,h);
        view.centerCamera();
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(picture));
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"sky");
            dir.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){picture.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        return picture;
    }
    /** How many points of the sky's part differ clearly. */
    private static int apart(Bitmap a,Bitmap b){
        int n=0;
        for(int y=0;y<a.getHeight()*2/3;y+=4)for(int x=0;x<a.getWidth();x+=4){
            int p=a.getPixel(x,y),q=b.getPixel(x,y);
            if(Math.abs(Color.red(p)-Color.red(q))+Math.abs(Color.green(p)-Color.green(q))+Math.abs(Color.blue(p)-Color.blue(q))>30)n++;
        }
        return n;
    }
    private void go(float hour,int weather){game.hour=hour;game.expansion.weatherOverride=weather;game.homestead.sky.look(game);}

    @Test public void aRainbowStandsOverTheIslandAfterTheRain()throws Exception {
        go(11.8f,WeatherSystem.RAIN);
        go(12,WeatherSystem.SUNNY);
        go(12.3f,WeatherSystem.SUNNY);
        assertEquals(1,game.homestead.sky.rainbow(game),0);
        for(int[] size:new int[][]{{720,1280},{1280,720}}){
            Bitmap with=picture("szivarvany-"+size[0],size[0],size[1]);
            float was=game.hour;
            game.hour=16;
            assertEquals(0,game.homestead.sky.rainbow(game),0);
            Bitmap without=picture("szivarvany-utan-"+size[0],size[0],size[1]);
            game.hour=was;
            assertTrue("seen: "+apart(with,without),apart(with,without)>600);
        }
    }
    @Test public void aStarFallsInAClearNight()throws Exception {
        int night=2;while(SkySigns.star(night,0)<0)night++;
        game.day=night;
        float hour=(float)(SkySigns.star(night,0)-night*24.0);
        go(hour+SkySigns.FLIGHT*.45f,WeatherSystem.SUNNY);
        for(int[] size:new int[][]{{720,1280},{1280,720}}){
            float was=game.hour;
            Bitmap with=picture("hullocsillag-"+size[0],size[0],size[1]);
            game.hour=hour+SkySigns.FLIGHT*1.1f;
            Bitmap without=picture("hullocsillag-utan-"+size[0],size[0],size[1]);
            game.hour=was;
            assertTrue("seen: "+apart(with,without),apart(with,without)>20&&apart(with,without)<2500);
        }
    }
}
