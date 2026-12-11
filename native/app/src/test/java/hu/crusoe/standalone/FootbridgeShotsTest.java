package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** Renders both footbridges from the deck and from the bank on two portrait aspect ratios (before/after comparison). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FootbridgeShotsTest {
    private static final String[] NAMES={"west","central"};
    private static final int[][] SIZES={{720,1280},{720,1600}};

    private Bitmap render(GameActivity a,int width,int height){
        GameView v=a.gameView;
        v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        v.layout(0,0,width,height);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);v.draw(new Canvas(bitmap));return bitmap;
    }
    private void save(String name,Bitmap bitmap)throws Exception {
        File dir=new File(System.getProperty("crusoe.artifacts","build/verification"));dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
    }
    @Test public void footbridgesRenderOnTwoPortraitRatios()throws Exception {
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        GameEngine game=activity.engine;
        for(int i=0;i<IslandTrail.FOOTBRIDGES.length;i++){
            IslandTrail.Footbridge bridge=IslandTrail.FOOTBRIDGES[i];
            float[] spots={(bridge.westBank()+bridge.eastBank()+1)/2f,bridge.westBank()+.5f};
            String[] spotNames={"deck","bank"};
            for(int s=0;s<spots.length;s++){
                game.x=spots[s];game.y=bridge.row()+.5f;
                activity.gameView.centerCamera();
                for(int[] size:SIZES)save("footbridge-"+NAMES[i]+"-"+spotNames[s]+"-"+size[0]+"x"+size[1],render(activity,size[0],size[1]));
            }
        }
    }
}
