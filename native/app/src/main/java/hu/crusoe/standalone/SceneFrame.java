package hu.crusoe.standalone;

/** What a minigame or a fight adds to the frame of the 3D view (field.js, fight.js). Places are in tiles, as in IslandFrame. */
final class SceneFrame {
    private SceneFrame(){}

    /** `field` is the minigame on the screen or null, `look` the way the camera stands behind him in it. */
    static void write(StringBuilder json,GameEngine game,HarvestGame field,float look){
        if(field!=null)field(json,game,field,look);
        else fight(json,game,game.combat);
    }

    private static void aim(StringBuilder json,float dx,float dy){
        if(dx!=0||dy!=0)json.append(",\"aim\":").append(round(Math.atan2(dx,dy)));
    }
    private static float round(double value){return Math.round(value*1000)/1000f;}
    private static StringBuilder list(StringBuilder json,double... values){
        json.append('[');
        for(int i=0;i<values.length;i++){if(i>0)json.append(',');json.append(round(values[i]));}
        return json.append(']');
    }

    private static void field(StringBuilder json,GameEngine game,HarvestGame field,float look){
        Pool pool=field.pool;
        float x=pool!=null?pool.x():field.targetTile%180+.5f,y=pool!=null?pool.y():field.targetTile/180+.5f;
        if(field.tool==HarvestGame.COCONUT){
            double[] crown=Palm.heart(field.targetTile);
            x=(float)crown[0];y=(float)crown[1];
        }
        aim(json,x-game.x,y-game.y);
        json.append(",\"field\":{\"tool\":").append(field.tool).append(",\"look\":").append(round(look)).append(",\"side\":").append(field.side).append(",\"seconds\":").append(round(field.elapsed));
        if(field.tool==HarvestGame.COCONUT)coconuts(json,field);
        else if(field.tool==HarvestGame.ROD)rod(json,field,pool);
        else net(json,field,pool);
        json.append('}');
    }
    private static void coconuts(StringBuilder json,HarvestGame field){
        boolean aiming=field.aiming()&&!field.flying;
        json.append(",\"palm\":").append(field.targetTile);
        json.append(",\"nuts\":[");
        for(int i=0;i<field.nutHits.length;i++){
            if(i>0)json.append(',');
            float shake=field.nutHits[i]==1?(float)Math.sin(field.nutAge[i]*26)*Math.max(.12f,1-field.nutAge[i]*1.4f):0;
            list(json,field.hangsAt(i),field.nutV[i],field.nutHits[i],field.nutFall[i],field.nutRemaining(i),aiming&&field.wouldHit(i)?1:0,shake);
        }
        json.append(']');
        if(aiming)list(json.append(",\"pull\":"),field.aimU(),field.aimV(),field.dragX,field.dragY);
        if(field.flying)list(json.append(",\"stone\":"),field.stoneU,field.stoneV,field.flight);
    }
    private static void rod(StringBuilder json,HarvestGame field,Pool pool){
        json.append(",\"phase\":").append(field.phase).append(",\"done\":").append(field.finished);
        list(json.append(",\"bob\":"),pool.worldX(field.bobU)-.5,pool.worldY(field.bobV)-.5,field.castFlight(),field.dip());
        list(json.append(",\"fish\":"),pool.worldX(field.fishU)-.5,pool.worldY(field.fishV)-.5,field.fishTurn);
        list(json.append(",\"line\":"),Math.min(1,field.reeled),field.tension);
        json.append(",\"catch\":").append(field.reward);
        if(field.jump>=0)json.append(",\"jump\":").append(round(field.jump));
        if(field.phase==HarvestGame.LAND)json.append(",\"lift\":").append(round(field.lifted()));
        if(field.puffed()>0)json.append(",\"puff\":").append(round(field.puffed()));
    }
    private static void net(StringBuilder json,HarvestGame field,Pool pool){
        json.append(",\"shoal\":[");
        boolean first=true;
        for(int i=0;i<HarvestGame.SHOAL;i++){
            if(field.caught[i])continue;
            if(!first)json.append(',');
            first=false;
            list(json,pool.worldX(field.shoalU[i])-.5,pool.worldY(field.shoalV[i])-.5,field.shoalTurn[i]);
        }
        json.append(']');
        if(field.dropping)list(json.append(",\"cast\":"),pool.worldX(field.castU)-.5,pool.worldY(field.castV)-.5,field.castR*pool.r(),field.flight,field.hauled(),field.caughtNow);
        else if(field.held)list(json.append(",\"net\":"),pool.worldX(field.netU())-.5,pool.worldY(field.netV())-.5,field.netR()*pool.r());
    }

    /** Animals farther off than this are not marked. */
    private static final int NEAR=7;
    private static void fight(StringBuilder json,GameEngine game,Combat fight){
        StringBuilder beasts=new StringBuilder();
        int px=(int)game.x,py=(int)game.y;
        for(int ty=Math.max(0,py-NEAR);ty<=py+NEAR;ty++)for(int tx=Math.max(0,px-NEAR);tx<=px+NEAR;tx++){
            int tile=ty*180+tx;
            if(!game.huntable(tile))continue;
            float windup=game.windup(tile),flash=fight.flash(tile),left=fight.vigour(tile);
            if(windup==0&&flash==0&&left==1)continue;
            if(beasts.length()>0)beasts.append(',');
            list(beasts,game.visibleX(tile)-.5,game.visibleY(tile)-.5,GameView.sizeFor(game.objectAt(tile))/48,windup,flash,left);
        }
        if(fight.drawing)aim(json,game.visibleX(fight.target)-game.x,game.visibleY(fight.target)-game.y);
        else if(fight.swing<.4f)aim(json,fight.swingX,fight.swingY);
        StringBuilder lost=new StringBuilder();
        for(Combat.Lost arrow:fight.lost){
            if(Math.hypot(arrow.x()-game.x,arrow.y()-game.y)>16)continue;
            if(lost.length()>0)lost.append(',');
            list(lost,arrow.x()-.5,arrow.y()-.5,arrow.fromX()-.5,arrow.fromY()-.5);
        }
        if(beasts.length()==0&&lost.length()==0&&!fight.drawing&&fight.flight<0&&fight.stuck<=0&&fight.swing>=.4f)return;
        json.append(",\"fight\":{\"beasts\":[").append(beasts).append(']');
        if(lost.length()>0)json.append(",\"lost\":[").append(lost).append(']');
        if(fight.drawing)list(json.append(",\"draw\":"),game.visibleX(fight.target)-.5,game.visibleY(fight.target)-.5,
            GameView.sizeFor(game.objectAt(fight.target))/48,fight.ring(),fight.strain(),fight.unaware(fight.target)?1:0);
        if(fight.flight>=0||fight.stuck>0)list(json.append(",\"arrow\":"),fight.fromX-.5,fight.fromY-.5,fight.toX-.5,fight.toY-.5,
            fight.flight>=0?fight.flight:1,fight.flight>=0?1:Math.min(1,fight.stuck*2));
        if(fight.swing<.4f){
            json.append(",\"swing\":").append(round(fight.swing/.4)).append(",\"weapon\":").append(fight.weapon());
        }
        json.append('}');
    }
}
