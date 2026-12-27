package hu.crusoe.standalone;

/**
 * How much of a closed tile the thing on it really takes. A palm fills its tile for a tapped way, but on foot he
 * only stops at the trunk itself and walks round it in a curve; the same for a boulder with room beside it and for
 * whatever lies on the ground (BulkTable.java, measured on the 3D models by art/island/bulk.js; one rule for the 2D
 * and the 3D view). What the game keeps apart stays apart: from a trunk to every closed tile beside it runs a band
 * that nobody crosses, unless there is a measured gap (Gaps.java). Nothing of it is saved.
 */
final class Bulk {
    /** What he could pick up by hand, or a pole. In tiles, with his own shoulders. */
    private static final float SMALL=.28f;
    private static final int FLAG=17;
    /** Half the width of a band. */
    private static final float BAND=.3f;
    /** The longest step that cannot jump over any of it. */
    static final float STEP=.12f;
    // The letter of the circle of every closed tile, by area; 0 keeps the whole tile.
    private static final char[][] SHAPES=new char[BulkTable.CIRCLES.length][];
    // What the last question found: the nearest point of the thing in the way and how near he may come to it.
    private static float hitX,hitY,hitR;
    private static boolean round;

    private Bulk(){}

    private static char[] shapes(GameEngine game){
        int area=game.areaId();
        if(SHAPES[area]!=null)return SHAPES[area];
        char[] shapes=new char[Gaps.TILES];
        String circles=BulkTable.CIRCLES[area];
        for(int i=0;i+1<circles.length();i+=2)shapes[circles.charAt(i)]=circles.charAt(i+1);
        return SHAPES[area]=shapes;
    }
    /** Lies there for the taking, so it never keeps two places apart; the flag of his camp is a pole. */
    static boolean light(GameEngine game,int tile){
        int item=game.objectAt(tile);
        if(item<0||game.wall(tile%180,tile/180))return false;
        if(item==FLAG)return true;
        if(item>=game.data.items.length||item==GameEngine.PLACEHOLDER_ITEM||ExpansionCatalog.isStructure(item)||GameEngine.isWorkshop(item))return false;
        int[] facts=game.data.items[item].attributes;
        return facts[2]==0&&(facts[0]==0||item==37);
    }
    private static boolean open(GameEngine game,int x,int y){return game.passable(x,y)||game.area.contains(x,y)&&light(game,y*180+x);}

    /** Whether he can be at a point at all. */
    static boolean stands(GameEngine game,float x,float y){
        return game.passable((int)x,(int)y)||Gaps.lets(game,x,y)||roomy(game,x,y);
    }
    /** Room beside what closes this tile. If not, the hit says what is in the way. */
    private static boolean roomy(GameEngine game,float x,float y){
        hitR=0;
        int tx=(int)x,ty=(int)y,tile=ty*180+tx;
        if(!game.area.contains(tx,ty)||game.waterTile(tx,ty))return false;
        boolean light=light(game,tile);
        int shape=light||!game.wall(tx,ty)?0:shapes(game)[tile];
        if(!light&&shape==0)return false;
        float r=light?SMALL:.25f+(shape>>10)/72f,midX=tx+.5f+(light?0:(shape>>5&31)/31f-.5f),midY=ty+.5f+(light?0:(shape&31)/31f-.5f);
        if(Math.hypot(x-midX,y-midY)<r){hit(midX,midY,r,true);return false;}
        if(light)return true;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            if(dx==0&&dy==0||open(game,tx+dx,ty+dy))continue;
            // Across a corner only where nothing else joins the two.
            if(dx!=0&&dy!=0&&!(open(game,tx+dx,ty)&&open(game,tx,ty+dy)))continue;
            if(Gaps.between(game,tx,ty,dx,dy))continue;
            float wayX=tx+.5f+.5f*dx-midX,wayY=ty+.5f+.5f*dy-midY;
            float along=Math.max(0,Math.min(1,((x-midX)*wayX+(y-midY)*wayY)/(wayX*wayX+wayY*wayY)));
            float nearX=midX+along*wayX,nearY=midY+along*wayY;
            if(Math.hypot(x-nearX,y-nearY)<BAND){hit(nearX,nearY,BAND,false);return false;}
        }
        return true;
    }
    private static void hit(float x,float y,float r,boolean whole){hitX=x;hitY=y;hitR=r;round=whole;}

    /**
     * He walks against something that does not fill its tile: the step along it. Straight at a trunk he still
     * gets round it, on the side he is already on. False when there is nothing to walk along.
     */
    static boolean slide(GameEngine game,float dx,float dy,float[] out){
        if(stands(game,game.x+dx,game.y+dy)||hitR==0)return false;
        float awayX=game.x-hitX,awayY=game.y-hitY,away=(float)Math.hypot(awayX,awayY),step=(float)Math.hypot(dx,dy);
        if(away<1e-3f)return false;
        float sideX=-awayY/away,sideY=awayX/away,along=dx*sideX+dy*sideY;
        if(along<0){sideX=-sideX;sideY=-sideY;along=-along;}
        if(round&&along>.02f*step)along=Math.max(along,.55f*step);
        float toX=awayX+sideX*along,toY=awayY+sideY*along,far=(float)Math.hypot(toX,toY),out1=Math.max(far,hitR+.002f)/far;
        out[0]=hitX+toX*out1-game.x;out[1]=hitY+toY*out1-game.y;
        return Math.hypot(out[0],out[1])>1e-5&&Math.hypot(out[0],out[1])<=1.1*step&&free(game,out[0],out[1]);
    }
    /** One short step, straight there. Across the corner of four tiles only when one of the two beside it lets him. */
    static boolean free(GameEngine game,float dx,float dy){
        float x=game.x,y=game.y;
        if(!game.canStand(x+dx,y+dy))return false;
        return (int)x==(int)(x+dx)||(int)y==(int)(y+dy)||game.canStand(x+dx,y)||game.canStand(x,y+dy);
    }

    /** Whether he can walk straight from one point to another, with a hand's breadth to spare. */
    static boolean clear(GameEngine game,float fromX,float fromY,float toX,float toY){
        float wayX=toX-fromX,wayY=toY-fromY,far=(float)Math.hypot(wayX,wayY);
        int parts=Math.max(1,(int)Math.ceil(far/.08f));
        float sideX=far==0?0:-wayY/far*.07f,sideY=far==0?0:wayX/far*.07f;
        for(int i=1;i<=parts;i++){
            float x=fromX+wayX*i/parts,y=fromY+wayY*i/parts,spare=i==parts?0:1;
            for(int side=-1;side<=1;side++){
                float px=x+side*sideX*spare,py=y+side*sideY*spare;
                if(!stands(game,px,py)||HutWalls.depth(game,px,py)>0)return false;
            }
        }
        return true;
    }
}
