package hu.crusoe.standalone;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.io.IOException;
import java.io.InputStream;

/**
 * The painted map of each area (assets/art/map, built by scripts/build_map_art.py), for the big and
 * the little map. The ground of the 2D world keeps its own tile colours (MapImages). Only the area
 * he is in is held in full; the atlas has small copies.
 */
final class MapArt {
    static final int ISLAND=0,COVE=1,REEF=2,FOG=3;
    private static final String[] NAMES={"island","cove","reef","fog"};
    private final AssetManager assets;
    private final Bitmap[] small=new Bitmap[NAMES.length];
    private Bitmap shown;
    private int shownArea=-1;
    private boolean shownLow;

    MapArt(AssetManager assets){this.assets=assets;}

    static int area(GameEngine game){return game.inFog()?FOG:game.inReef()?REEF:game.inCove()?COVE:ISLAND;}

    /** The picture of where he is; at low tide the cove's ford shows as wet sand. */
    Bitmap current(GameEngine game){
        int area=area(game);
        boolean low=area==COVE&&game.coveLowTide();
        if(area!=shownArea||low!=shownLow){
            shown=load(area,1);
            if(low)shown=ford(shown);
            shownArea=area;shownLow=low;
        }
        return shown;
    }

    Bitmap small(int area){
        if(small[area]==null)small[area]=load(area,8);
        return small[area];
    }

    private Bitmap load(int area,int every){
        try(InputStream in=assets.open("art/map/"+NAMES[area]+".webp")){
            BitmapFactory.Options options=new BitmapFactory.Options();
            options.inScaled=false;options.inSampleSize=every;
            Bitmap picture=BitmapFactory.decodeStream(in,null,options);
            if(picture==null)throw new IOException("Invalid image");
            return picture;
        }catch(IOException e){throw new IllegalStateException("Cannot load map: "+NAMES[area],e);}
    }

    private static Bitmap ford(Bitmap high){
        Bitmap low=high.copy(Bitmap.Config.ARGB_8888,true);
        float tile=low.getWidth()/(float)DriftwoodCove.SIZE;
        Paint sand=new Paint(Paint.ANTI_ALIAS_FLAG);
        sand.setColor(0xe6d6bd83);
        sand.setMaskFilter(new BlurMaskFilter(tile*.22f,BlurMaskFilter.Blur.NORMAL));
        float y=DriftwoodCove.FORD_ROW*tile;
        new Canvas(low).drawRoundRect(DriftwoodCove.FORD_WEST*tile,y+tile*.1f,(DriftwoodCove.FORD_EAST+1)*tile,y+tile*.9f,tile*.4f,tile*.4f,sand);
        return low;
    }
}
