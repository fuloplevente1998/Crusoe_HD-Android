package hu.crusoe.standalone;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

import hu.crusoe.standalone.GameEngine.Area;
import hu.crusoe.standalone.GameEngine.SaveCommit;

import static hu.crusoe.standalone.GameEngine.*;

/** Recipes, building plots and packing or placing camp items. */
final class IslandCrafting {
    private final GameEngine game;

    IslandCrafting(GameEngine game){
        this.game=game;
    }

    boolean contextAvailable(int context){
        if(context<0)return true;
        if(context==10&&game.inventory[context]>0)return true;
        for(int yy=Math.max(0,(int)game.y-2);yy<=Math.min(game.area.size-1,(int)game.y+2);yy++)for(int xx=Math.max(0,(int)game.x-2);xx<=Math.min(game.area.size-1,(int)game.x+2);xx++){
            int i=yy*180+xx;if(game.objectAt(i)==context&&game.near(i,2.1f))return true;
        }
        return false;
    }
    int availableTool(int id){
        int amount=game.inventory[id];
        // The compass and the map are still in the kit he packed them into.
        if(inNavigationKit(id))amount+=game.inventory[ExpansionCatalog.NAV_KIT];
        for(int yy=Math.max(0,(int)game.y-2);yy<=Math.min(game.area.size-1,(int)game.y+2);yy++)for(int xx=Math.max(0,(int)game.x-2);xx<=Math.min(game.area.size-1,(int)game.x+2);xx++){
            int i=yy*180+xx;if(game.objectAt(i)==id&&game.near(i,2.1f))amount++;
        }
        return amount;
    }
    static boolean inNavigationKit(int id){return id==ISLAND_MAP_ITEM||id==COMPASS_ITEM;}
    int toolAmount(int id){return id>=0&&id<game.inventory.length?availableTool(id):0;}

    private int[] ingredientAmounts(GameData.Recipe recipe){
        int[] consumed=new int[game.inventory.length];
        for(int[] part:recipe.ingredients)consumed[part[0]]+=part[1];
        return consumed;
    }

    boolean hasRecipeIngredients(GameData.Recipe recipe){
        int[] consumed=ingredientAmounts(recipe);
        for(int id=0;id<game.inventory.length;id++)if(game.inventory[id]<consumed[id])return false;
        return true;
    }

    String missing(GameData.Recipe recipe){
        if(game.isDead())return DEAD_MESSAGE;
        if(game.afloat())return "Szállj partra a készítéshez.";
        ArrayList<String> parts=new ArrayList<>();
        if(!contextAvailable(recipe.context))parts.add("Hely: "+game.data.items[recipe.context].name);
        // Reserve consumables even when an ingredient also serves as a tool.
        int[] consumed=ingredientAmounts(recipe);
        for(int id=0;id<game.inventory.length;id++)if(game.inventory[id]<consumed[id])parts.add((consumed[id]-game.inventory[id])+" × "+game.data.items[id].name+storageHint(id));
        for(int[] p:recipe.tools)if(availableTool(p[0])-consumed[p[0]]<p[1])parts.add("Eszköz: "+game.data.items[p[0]].name+storageHint(p[0]));
        return String.join(", ",parts);
    }
    private String storageHint(int id){
        int stored=game.campAmount(id)+(inNavigationKit(id)?game.campAmount(ExpansionCatalog.NAV_KIT):0);
        return stored>0?" (tábori tárolóban: "+stored+", vedd ki)":"";
    }
    /** It goes on a building plot or the water's edge, not into the satchel. */
    static boolean placed(int id){
        return id==TENT_ITEM||id==10||id==PIRATE_SHIP||id==RAFT_ITEM||id==15||id==CAMPFIRE_ITEM||id==34||id==50||id==60||id==82||id==85||id==87||id==88||id==117
            ||ExpansionCatalog.isStructure(id);
    }
    String craft(int id){
        try {
            return craftAndSave(id,()->{});
        }catch(IOException impossible){
            throw new AssertionError(impossible);
        }
    }

    String craftAndSave(int id,SaveCommit save)throws IOException {return craftAndSave(id,-1,save);}
    /** `site` is the chosen building plot, -1 picks one. */
    String craftAndSave(int id,int site,SaveCommit save)throws IOException {
        GameData.Recipe r=game.data.recipe(id);if(r==null)return "Ehhez nincs recept.";
        String need=missing(r);if(!need.isEmpty())return "Hiányzik: "+need;
        int buildAt=-1;
        if(placed(id)){
            if(id==PIRATE_SHIP||id==RAFT_ITEM||id==ExpansionCatalog.SAIL_RAFT){
                for(int i=0;i<game.objects.length;i++)if(game.objectAt(i)==r.context&&game.near(i,2.1f)){buildAt=i;break;}
            }else{
                buildAt=site<0?nearbyBuildingSite():isBuildingSite(site)?site:-1;
            }
            if(buildAt<0)return "Nincs szabad építési hely a közelben.";
        }
        if(buildAt<0&&game.inventory[id]-ingredientAmounts(r)[id]>=MAX_ITEM_AMOUNT)
            return "Ebből már nem fér több a tarisznyádba: "+game.data.items[id].name;
        byte[] placed=game.currentObjects();
        int previousSelection=game.selected;
        IslandStory.StorySnapshot previousStory=game.story.storySnapshot();
        byte previousObject=buildAt>=0?placed[buildAt]:0;
        for(int[] p:r.ingredients)game.inventory[p[0]]-=p[1];
        if(buildAt>=0)placed[buildAt]=(byte)(id+1);else game.inventory[id]++;
        if(id==PIRATE_SHIP)game.story.storyFlags|=STORY_CLASSIC_DONE;
        if(id==RAFT_ITEM)game.selected=buildAt;
        game.recordQuestEvent(QuestManager.EV_CRAFT,id);
        game.checkSelfSufficient();
        try {
            save.commit();
        }catch(IOException e){
            if(buildAt>=0)placed[buildAt]=previousObject;else game.inventory[id]--;
            for(int[] p:r.ingredients)game.inventory[p[0]]+=p[1];
            game.story.storyRestore(previousStory);
            game.selected=previousSelection;
            throw e;
        }
        // The 3D view has no model of an unlit torch: in his hands it is the branch it is made of.
        game.deed.begin(Deed.MAKE,id==ExpansionCatalog.TORCH?Exposure.BRANCH:id,buildAt,0);
        return "Elkészült: "+game.data.items[id].name;
    }

    /** Free, dry building plots touching the player's own tile, row by row. */
    int[] buildingSites(){
        int col=(int)game.x,row=(int)game.y;
        return java.util.stream.IntStream.range(0,9).filter(i->i!=4).map(i->(row-1+i/3)*180+col-1+i%3).filter(tile->{
            int xx=tile%180,yy=tile/180;
            return Math.abs(xx-col)<2&&game.area.contains(xx,yy)&&buildingSiteSuitable(game.area,xx,yy)&&game.objectAt(tile)<0&&game.passable(xx,yy)&&dryBuildingGround(xx,yy);
        }).toArray();
    }

    private int nearbyBuildingSite(){
        int[] sites=buildingSites();
        return sites.length==0?-1:sites[sites.length-1];
    }

    /** Per-area building plot rules, shared by placement and by the
     * load-time relocation of buildings stranded on wet ground. */
    private boolean buildingSiteSuitable(Area map,int tx,int ty){
        return switch(map){
            case COVE->DriftwoodCove.buildingSite(tx,ty);
            case REEF->QuietReef.buildingSite(tx,ty);
            case FOG->FogIsland.buildingSite(tx,ty);
            case ISLAND->ty*180+tx!=SAILCLOTH_SITE&&!IslandTrail.reservedForTrail(tx,ty)&&!game.homestead.covers(ty*180+tx);
        };
    }

    /** Building ground must be dry land. passable() alone is not enough:
     * it also admits tiles a player may only wade or cross — the island
     * tidal flat (terrain 4, ankle-deep at the waterline), the cove ford
     * at low tide, the reef log channel and footbridge decks, all of
     * which are water tiles. A tent pitched on the tidal flat stood in
     * the sea (tester report, 2026-12). Terrain 4 is never dry: on the
     * island it is the tidal flat, on Fog Island the spring. */
    boolean dryBuildingGround(int tx,int ty){
        return dryBuildingGround(game.area,tx,ty);
    }

    boolean dryBuildingGround(Area map,int tx,int ty){
        return !game.waterTile(map,tx,ty)&&game.mapTile(map,GameData.TERRAIN,tx,ty)!=4;
    }

    private static boolean standsOnBuildingGround(int id){
        return BuildingGround.standsOnBuildingGround(id);
    }

    /** Nearest free, dry, rule-abiding building plot to (sx,sy) in the
     * given area world, expanding ring by ring (Chebyshev distance).
     * The player's own tile is off limits: a building must not land on
     * the spot the player is standing on. -1 when no plot exists. */
    private int findDryBuildingSite(Area map,byte[] world,int sx,int sy,float atHour,int avoidTile){
        for(int r=0;r<map.size;r++){
            for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
                if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;
                int tx=sx+dx,ty=sy+dy;
                if(!map.contains(tx,ty))continue;
                int i=ty*180+tx;
                if(i==avoidTile||world[i]!=0)continue;
                if(dryBuildingGround(map,tx,ty)&&buildingSiteSuitable(map,tx,ty)
                    &&game.passable(map,world,tx,ty,atHour))return i;
            }
        }
        return -1;
    }

    /** Load-time migration: saves written before the dry-ground rule (or
     * before a shoreline change) can hold buildings and camp gear on
     * water or tidal tiles. Move each such item to the nearest free dry
     * building plot of the same area. An item with no free plot nearby
     * stays where it is — the save is never rejected and no item is
     * ever deleted over a map rule. */
    void relocateWetBuildings(Area map,byte[] world,float atHour,int playerTile){
        for(int ty=0;ty<map.size;ty++)for(int tx=0;tx<map.size;tx++){
            int i=ty*180+tx,id=(world[i]&255)-1;
            if(id<0||!standsOnBuildingGround(id)||dryBuildingGround(map,tx,ty))continue;
            int site=findDryBuildingSite(map,world,tx,ty,atHour,playerTile);
            if(site<0)continue;
            world[site]=world[i];world[i]=0;
        }
    }

    static boolean isMovableCampItem(int id){
        return BuildingGround.isMovableCampItem(id);
    }
    boolean canPackCampItem(int tile){
        if(game.isDead()||game.afloat()||tile<0||tile>=game.objects.length||!game.near(tile,1.8f))return false;
        int id=game.objectAt(tile);
        if(game.inReef()&&tile==QuietReef.CAMP_BARREL_TILE&&id==50)return false;
        return isMovableCampItem(id)&&game.inventory[id]<MAX_ITEM_AMOUNT;
    }
    boolean packCampItem(int tile,SaveCommit save)throws IOException {
        if(!canPackCampItem(tile))return false;
        movePlaced(tile,game.objectAt(tile),true,save);
        return true;
    }
    boolean placeCampItem(int id,SaveCommit save)throws IOException {
        return id!=TENT_ITEM&&placeItem(id,nearbyBuildingSite(),save);
    }
    /** Sets a packed tent or camp item down on one of the buildingSites(). */
    boolean placeItem(int id,int tile,SaveCommit save)throws IOException {
        if(game.isDead()||game.afloat()||id!=TENT_ITEM&&!isMovableCampItem(id)||game.inventory[id]<=0||!isBuildingSite(tile))return false;
        movePlaced(tile,id,false,save);
        return true;
    }
    private boolean isBuildingSite(int tile){return Arrays.stream(buildingSites()).anyMatch(site->site==tile);}
    boolean canPackTent(int tile){
        return !game.isDead()&&!game.afloat()&&game.inventory[TENT_ITEM]<MAX_ITEM_AMOUNT
            &&tile>=0&&tile<game.objects.length
            &&game.near(tile,1.8f)&&game.objectAt(tile)==TENT_ITEM;
    }

    boolean packTent(int tile,SaveCommit save)throws IOException {
        if(!canPackTent(tile))return false;
        movePlaced(tile,TENT_ITEM,true,save);
        return true;
    }

    boolean placeTent(SaveCommit save)throws IOException {
        return placeItem(TENT_ITEM,nearbyBuildingSite(),save);
    }

    private void movePlaced(int tile,int id,boolean packing,SaveCommit save)throws IOException {
        byte[] placed=game.currentObjects();
        byte previous=placed[tile];
        int amount=game.inventory[id],previousSelection=game.selected;
        placed[tile]=packing?0:(byte)(id+1);
        game.inventory[id]+=packing?1:-1;
        game.selected=packing?-1:tile;
        try {
            save.commit();
        }catch(IOException e){
            placed[tile]=previous;
            game.inventory[id]=amount;
            game.selected=previousSelection;
            throw e;
        }
        if(packing)game.deed.gather(id,tile,0);else game.deed.begin(Deed.PUT,id,tile,0);
    }
}
