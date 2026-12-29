package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.graphics.Bitmap;
import java.io.FileInputStream;
import java.io.InputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The painted maps: one for every area, and the cove's ford at low tide. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=android.app.Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MapArtTest {
    @Test public void everyAreaHasItsPaintingAndTheFordDriesAtLowTide()throws Exception {
        GameEngine game;
        try(InputStream in=new FileInputStream("src/main/assets/world.pack")){game=new GameEngine(new GameData(in));}
        MapArt art=new MapArt(RuntimeEnvironment.getApplication().getAssets());
        for(int area=MapArt.ISLAND;area<=MapArt.FOG;area++)assertEquals(128,art.small(area).getWidth());
        assertEquals(MapArt.ISLAND,MapArt.area(game));
        assertEquals(1024,art.current(game).getWidth());
        game.area=GameEngine.Area.COVE;
        int tides=0,x=0,y=0;
        Bitmap high=null,low=null;
        for(int hour=0;hour<24&&tides<3;hour++){
            game.hour=hour;
            Bitmap shown=art.current(game);
            x=(int)((DriftwoodCove.FORD_WEST+.5f)*shown.getWidth()/DriftwoodCove.SIZE);
            y=(int)((DriftwoodCove.FORD_ROW+.5f)*shown.getHeight()/DriftwoodCove.SIZE);
            if(game.coveLowTide()&&low==null){low=shown;tides|=1;}
            else if(!game.coveLowTide()&&high==null){high=shown;tides|=2;}
        }
        assertNotEquals(high.getPixel(x,y),low.getPixel(x,y));
        assertEquals(high.getPixel(x,4),low.getPixel(x,4));
    }
}
