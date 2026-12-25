package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.io.IOException;
import java.util.List;

/** Choosing the tile for a tent, a building or a piece of camp gear. The free
 * plots around Robinson light up and one of them holds a preview. Nothing
 * changes in the game, and nothing is saved, until the player confirms. */
final class Placement {
    private static final int SITE=0xffffc928, CHOSEN=0xffffffff, EDGE=0xff2b1c08;
    final int item;
    private final GameActivity activity;
    private final GameEngine game;
    private final int areaId;
    private final boolean build;
    private int[] sites;
    private int tapped=-1;

    /** `build` crafts the item on the chosen tile, otherwise it comes from the bag. */
    private Placement(GameActivity activity,int item,boolean build){
        this.activity=activity;
        this.item=item;
        this.build=build;
        game=activity.engine;
        areaId=game.areaId();
        sites=game.buildingSites();
    }

    static boolean chooses(int item){return BuildingGround.standsOnBuildingGround(item);}

    /** Starts choosing, or returns null when nothing fits around Robinson. */
    static Placement begin(GameActivity activity,int item,boolean build){
        Placement placement=new Placement(activity,item,build);
        if(!placement.open()||placement.sites.length==0)return null;
        placement.game.stop();
        placement.game.say("Válassz helyet: koppints egy világító mezőre.");
        return placement;
    }

    /** False once he died, left the shore or the area, or the item is gone. */
    boolean open(){
        if(activity.engine!=game||game.isDead()||game.afloat()||game.areaId()!=areaId)return false;
        sites=game.buildingSites();
        return build?game.missing(game.data.recipe(item)).isEmpty():game.inventory[item]>0;
    }

    private boolean free(int tile){
        for(int site:sites)if(site==tile)return true;
        return false;
    }

    /** The tapped tile, or the free one he faces most. -1 when none is free. */
    int tile(){
        if(free(tapped))return tapped;
        double turn=game.playerFacing()*Math.PI/4,best=-9;
        int tile=-1;
        for(int site:sites){
            double dx=site%180-Math.floor(game.x),dy=site/180-Math.floor(game.y);
            double ahead=(dx*Math.cos(turn)+dy*Math.sin(turn))/Math.hypot(dx,dy);
            if(ahead>best+1e-6){best=ahead;tile=site;}
        }
        return tile;
    }

    void tap(int tile){
        sites=game.buildingSites();
        if(free(tile))tapped=tile;
        else game.say("Oda nem kerülhet. Koppints egy világító mezőre.");
    }

    void actions(List<GameView.WorldAction> buttons){
        if(tile()>=0)buttons.add(new GameView.WorldAction(GameView.PLACE,tile(),"Ide teszem"));
        buttons.add(new GameView.WorldAction(GameView.CANCEL_PLACE,-1,"Mégsem"));
    }

    /** True when the item stands on the tile and the choice is over. */
    boolean confirm(int tile){
        String name=game.data.items[item].name;
        try{
            if(build){
                String result=game.craftAndSave(item,tile,()->activity.saveCurrent(game));
                game.say(result);
                return true;
            }
            if(!game.placeItem(item,tile,()->activity.saveCurrent(game))){
                activity.message("A lerakáshoz keress szabad, száraz helyet.");
                return false;
            }
            activity.sound.play(item==GameEngine.TENT_ITEM?"build":"put_down",1,0,1,0);
            game.say(item==GameEngine.TENT_ITEM?"Felállítottad a sátrat.":"Leraktad: "+name+".");
            return true;
        }catch(IOException e){
            activity.message(build?"A készítést nem sikerült menteni. Próbáld újra.":"A lerakást nem sikerült menteni. Próbáld újra.");
            return false;
        }
    }

    /** For the 3D view: the item, the chosen tile, then every free tile. */
    void write(StringBuilder json){
        json.append(",\"place\":[").append(item).append(',').append(tile());
        for(int site:sites)json.append(',').append(site);
        json.append(']');
    }

    /** Overhead view: the tiles on the ground. */
    void drawSites(Canvas c,Paint p,float ox,float oy,float size,float seconds){
        int chosen=tile();
        float pulse=.5f+.5f*(float)Math.sin(seconds*4);
        p.setShader(null);
        for(int site:sites){
            boolean on=site==chosen;
            float left=ox+site%180*size+3,top=oy+site/180*size+3,side=size-6;
            p.setStyle(Paint.Style.FILL);
            p.setColor(on?CHOSEN:SITE);
            p.setAlpha(on?(int)(120+45*pulse):(int)(62+45*pulse));
            c.drawRoundRect(left,top,left+side,top+side,9,9,p);
            // A dark edge keeps the bright line readable on sand as well.
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(on?8:6.5f);
            p.setColor(EDGE);
            p.setAlpha(150);
            c.drawRoundRect(left,top,left+side,top+side,9,9,p);
            p.setStrokeWidth(on?4.5f:3.5f);
            p.setColor(on?CHOSEN:SITE);
            c.drawRoundRect(left,top,left+side,top+side,9,9,p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
    }

    /** Overhead view: the item hovers over the chosen tile. */
    void drawPreview(Canvas c,ItemArt art,float ox,float oy,float size,float itemSize,float seconds){
        int tile=tile();
        if(tile<0)return;
        float x=ox+(tile%180+.5f)*size,y=oy+(tile/180+1)*size-5-3*(float)Math.sin(seconds*4);
        int layer=c.saveLayerAlpha(x-itemSize,y-itemSize*1.5f,x+itemSize,y+itemSize*.4f,205);
        art.draw(c,item,x,y,itemSize,itemSize);
        c.restoreToCount(layer);
    }
}
