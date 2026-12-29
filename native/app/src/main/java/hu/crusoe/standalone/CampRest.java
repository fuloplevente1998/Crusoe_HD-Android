package hu.crusoe.standalone;

import java.io.IOException;
import java.util.ArrayDeque;

import hu.crusoe.standalone.GameEngine.SaveCommit;

import static hu.crusoe.standalone.GameEngine.*;

/** Rest and recovery at beds, shelters and other camp objects. */
final class CampRest {
    private final GameEngine game;

    CampRest(GameEngine game){
        this.game=game;
    }

    String rest(int index){
        try {
            return longRest(index,()->{});
        }catch(IOException impossible){
            throw new AssertionError(impossible);
        }
    }

    // Native camp upgrades. The original flag still grants an eight-hour rest.
    int restMinutes(int tile){
        return hasDoubleBed(tile)?1:hasBedOrShelter(tile)?2:3;
    }
    /** The large bed stands beside him, or in the hut he sleeps in. */
    private boolean hasDoubleBed(int tile){
        return game.contextAvailable(DOUBLE_BED_ITEM)
            ||game.objectAt(tile)==Exposure.HUT&&game.inIsland()&&game.homestead.hut.has(HutRoom.BED)&&game.expansion.bigBed==1;
    }
    private boolean hasBedOrShelter(int tile){
        return game.contextAvailable(SINGLE_BED_ITEM)||game.contextAvailable(DOUBLE_BED_ITEM)
            ||game.objectAt(tile)==ExpansionCatalog.HAMMOCK
            ||game.objectAt(tile)==ExpansionCatalog.SHELTER
            // The bed made inside the hut, also when he goes to sleep from outside.
            ||game.objectAt(tile)==Exposure.HUT&&game.inIsland()&&game.homestead.hut.has(HutRoom.BED)
            ||game.objectAt(tile)==TENT_ITEM&&game.inIsland()&&game.homestead.tent.has(HutRoom.BED);
    }
    private float restHours(int tile){
        return game.objectAt(tile)==17?LONG_REST_HOURS:(game.hour<6?6-game.hour:30-game.hour);
    }
    private float restedHealth(int tile){
        if(game.objectAt(tile)==10||hasBedOrShelter(tile))return 100;
        return game.objectAt(tile)==TENT_ITEM?clamp(game.health+70):game.health;
    }
    /** The shelter and cabin protect recovery during a storm. */
    float weatherRestFactor(int tile){
        int item=game.objectAt(tile);
        if(game.weather()==WeatherSystem.STORM
            &&item!=ExpansionCatalog.SHELTER&&item!=10)return 0.7f;
        return game.exposure.restFactor(tile);
    }
    private float longRestHealth(int tile){
        return clamp(game.health+(restedHealth(tile)-game.health)*weatherRestFactor(tile));
    }
    String campPreview(int tile){
        String delay="Hosszú pihenés · "+restMinutes(tile)+" perc. ";
        if(game.objectAt(tile)==17)return delay+game.restPreview().replace("Élet: változatlan","Élet: "+statText(game.health)+" → "+statText(longRestHealth(tile)));
        return delay+"Ébredés "+(game.hour<6?"ma":"holnap")+" 06:00-kor. Élet: "+statText(game.health)+" → "+statText(longRestHealth(tile))
            +". Erő: 100. Élelem: "+statText(game.food)+" → "+statText(longRestFood())+", víz: "+statText(game.water)+" → "+statText(longRestWater())
            +"."+(longRestFood()<=0||longRestWater()<=0?" Pihenés előtt egyél és igyál!":"");
    }

    float longRestFood(){return Math.max(0,game.food-LONG_REST_FOOD);}
    float longRestWater(){return Math.max(0,game.water-LONG_REST_WATER);}

    /**
     * Long rest as one saved operation: the time jump, the 04:00 resource
     * refresh they may cross, and the survival changes are either all kept
     * (successful save) or all rolled back, so a failed save cannot be
     * retried into a second time jump.
     */
    String longRest(int tile,SaveCommit save)throws IOException {
        if(!canRestAt(tile))return "Menj vissza a táborhoz a pihenéshez.";
        float previousX=game.x,previousY=game.y,previousHour=game.hour;
        float previousHealth=game.health,previousFood=game.food,previousWater=game.water,previousEnergy=game.energy;
        IslandStory.StorySnapshot previousStory=game.story.storySnapshot();
        int previousDay=game.day,previousSelected=game.selected;
        boolean previousWalking=game.walking,previousSprint=game.sprint;
        String previousNotice=game.notice;
        int previousNoticeRevision=game.noticeRevision;
        ArrayDeque<Integer> previousRoute=new ArrayDeque<>(game.route);
        byte[] previousObjects=game.objects.clone();
        byte[] previousCoveObjects=game.coveObjects.clone();
        byte[] previousReefObjects=game.reefObjects.clone();
        byte[] previousFogObjects=game.fogObjects.clone();
        float recovery=longRestHealth(tile);
        game.expansion.sleepArea=game.area.saveId;game.expansion.sleepTile=tile;
        float previousWet=game.expansion.wet,previousTorch=game.expansion.torch;
        boolean rained=Exposure.raining(game.weather());
        game.advanceTime(restHours(tile));game.energy=100;game.health=recovery;
        game.exposure.slept(tile,rained||Exposure.raining(game.weather()));
        game.food=longRestFood();game.water=longRestWater();
        game.recordQuestEvent(QuestManager.EV_REST,-1);
        try {
            save.commit();
        }catch(IOException e){
            game.x=previousX;game.y=previousY;game.hour=previousHour;game.day=previousDay;
            game.story.storyRestore(previousStory);game.expansion.wet=previousWet;game.expansion.torch=previousTorch;
            game.health=previousHealth;game.food=previousFood;game.water=previousWater;game.energy=previousEnergy;
            game.selected=previousSelected;game.walking=previousWalking;game.sprint=previousSprint;game.notice=previousNotice;
            game.noticeRevision=previousNoticeRevision;
            game.route.clear();game.route.addAll(previousRoute);
            System.arraycopy(previousObjects,0,game.objects,0,game.objects.length);
            System.arraycopy(previousCoveObjects,0,game.coveObjects,0,game.coveObjects.length);
            System.arraycopy(previousReefObjects,0,game.reefObjects,0,game.reefObjects.length);
            System.arraycopy(previousFogObjects,0,game.fogObjects,0,game.fogObjects.length);
            throw e;
        }
        return "Megpihentél a táborban. Az erőd helyreállt.";
    }
    boolean restTarget(){
        return canRestAt(game.interactionTarget());
    }

    String shortRestPreview(){
        return "Rövid pihenés · 15 másodperc ülve. Erő: "+statText(game.energy)+" → "+statText(clamp(game.energy+SitRest.GAIN))
            +", élet: "+statText(game.health)+" → "+statText(clamp(game.health+SitRest.GAIN))+".";
    }

    /** The end of a sit beside a camp: it also counts as a rest there, and it is saved at once. */
    boolean shortRest(int tile,SaveCommit save)throws IOException {
        if(!canRestAt(tile))return false;
        float previousHealth=game.health,previousEnergy=game.energy;
        IslandStory.StorySnapshot before=game.story.storySnapshot();
        game.sit.recover();
        game.recordQuestEvent(QuestManager.EV_REST,-1);
        try {
            save.commit();
        }catch(IOException e){
            game.health=previousHealth;game.energy=previousEnergy;game.story.storyRestore(before);
            throw e;
        }
        return true;
    }

    boolean canReachCampObject(int tile){
        return !game.isDead()&&!game.afloat()&&game.harvest==null&&tile>=0
            &&tile<game.currentObjects().length&&game.near(tile,1.8f);
    }

    boolean canRestAt(int tile){
        return canReachCampObject(tile)&&restingPlace(game.objectAt(tile));
    }
    static boolean restingPlace(int item){
        return item==17||item==TENT_ITEM||item==10||item==SINGLE_BED_ITEM||item==DOUBLE_BED_ITEM
            ||item==ExpansionCatalog.HAMMOCK||item==ExpansionCatalog.SHELTER;
    }
}
