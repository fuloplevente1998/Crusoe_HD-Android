package hu.crusoe.standalone;

import java.io.IOException;
/**
 * Once the reef adventure has begun, the pirate ship takes Crusoe both ways
 * between the reef harbor and the main island. Only the place is saved.
 */
final class IslandCrossing {
    private static final float REACH=1.8f;
    private IslandCrossing(){}

    /** Where Crusoe steps ashore on the main island: dry ground nearest the ship. */
    static int landing(GameEngine e){
        int ship=ship(e),from=ship<0?e.startTile():ship;
        for(int r=0;r<12;r++){
            int best=-1,bestDistance=Integer.MAX_VALUE;
            for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
                if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;
                int x=from%180+dx,y=from/180+dy,distance=dx*dx+dy*dy;
                if(x<0||y<0||x>=180||y>=180||distance>=bestDistance)continue;
                if(e.passable(GameEngine.Area.ISLAND,e.objects,x,y,e.hour)){
                    best=y*180+x;bestDistance=distance;
                }
            }
            if(best>=0)return best;
        }
        return e.startTile();
    }
    private static int ship(GameEngine e){
        for(int i=0;i<e.objects.length;i++)if((e.objects[i]&255)==GameEngine.PIRATE_SHIP+1)return i;
        return -1;
    }
    static boolean here(GameEngine e){
        if(e.visit||e.isDead()||e.afloat()||e.indoors()||!e.story.storyHas(GameEngine.STORY_REEF_STARTED))
            return false;
        if(e.inReef())return e.near(QuietReef.HARBOR_TILE,REACH);
        if(!e.inIsland())return false;
        int ship=ship(e);
        return ship>=0&&e.near(ship,REACH)||e.near(landing(e),REACH);
    }
    static String sail(GameEngine e,GameEngine.SaveCommit save)throws IOException {
        if(!here(e))return TextsIsland.shipHint();
        if(WeatherSystem.sailingBlocked(e.weather()))return TextsIsland.shipStorm();
        boolean home=e.inReef();
        GameEngine.Area previousArea=e.area;
        float previousX=e.x,previousY=e.y;
        int previousDirection=e.direction,previousFacing=e.spriteFacing,previousSelected=e.selected;
        if(home){
            e.area=GameEngine.Area.ISLAND;
            int tile=landing(e);
            e.x=tile%180+.5f;e.y=tile/180+.5f;
        }else{
            e.area=GameEngine.Area.REEF;
            e.x=QuietReef.ARRIVAL_X+.5f;e.y=QuietReef.ARRIVAL_Y+.5f;
        }
        e.direction=3;e.spriteFacing=-1;e.selected=-1;e.stop();
        try{save.commit();}
        catch(IOException failure){
            e.area=previousArea;e.x=previousX;e.y=previousY;
            e.direction=previousDirection;e.spriteFacing=previousFacing;e.selected=previousSelected;
            throw failure;
        }
        String arrival=TextsIsland.shipArrival(home);
        e.say(arrival);
        return arrival;
    }
}
