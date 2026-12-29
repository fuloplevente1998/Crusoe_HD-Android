package hu.crusoe.standalone;

import java.io.IOException;

/**
 * Several of the same thing at once: crafting and eating. Each one goes through the rule of a single
 * one, so nothing is cheaper or allowed that was not; only the save happens once, at the end.
 */
final class Batches {
    /** What is put down on the ground is chosen and placed one at a time. */
    static boolean many(int item){return !IslandCrafting.placed(item);}

    /** How many he could make now, one after the other. */
    static int mostToCraft(GameEngine game,int item){
        GameData.Recipe recipe=game.data.recipe(item);
        if(recipe==null||!game.missing(recipe).isEmpty())return 0;
        if(!many(item))return 1;
        int[] before=game.inventory.clone();
        int count=0;
        while(count<GameEngine.MAX_ITEM_AMOUNT&&game.missing(recipe).isEmpty()){
            for(int[] pair:recipe.ingredients)game.inventory[pair[0]]-=pair[1];
            if(game.inventory[item]>=GameEngine.MAX_ITEM_AMOUNT)break;
            game.inventory[item]++;
            count++;
        }
        System.arraycopy(before,0,game.inventory,0,before.length);
        return count;
    }

    /** Never more than asked, and no more than the things at hand allow. */
    static String craft(GameEngine game,int item,int count,GameEngine.SaveCommit save)throws IOException {
        count=Math.min(count,mostToCraft(game,item));
        if(count<=1)return game.craftAndSave(item,save);
        int[] inventory=game.inventory.clone();
        IslandStory.StorySnapshot story=game.story.storySnapshot();
        int selected=game.selected,heard=game.quests.heard.size();
        String result="";
        for(int i=0;i<count;i++)result=game.craftAndSave(item,()->{});
        try{save.commit();}
        catch(IOException e){
            System.arraycopy(inventory,0,game.inventory,0,inventory.length);
            game.story.storyRestore(story);
            game.selected=selected;
            game.deed.undo();
            throw e;
        }
        // One sound for the lot, not one for each.
        while(game.quests.heard.size()>heard+1)game.quests.heard.pollLast();
        return result.replace("Elkészült: ","Elkészült: "+count+" × ");
    }

    /**
     * How many are worth eating now: until every need it feeds is full. One of what harms him, and at
     * least one of anything he may eat, as before.
     */
    static int mostToEat(GameEngine game,int item){
        if(!game.consumptionRequirement(item).isEmpty())return 0;
        int[] effects=game.data.items[item].attributes;
        if(effects[6]<0)return 1;
        float food=GameEngine.nutritionEffect(effects[3]),water=GameEngine.nutritionEffect(effects[4]),health=effects[6];
        int count=1;
        while(count<game.inventory[item]&&(wanted(game.food,food,count)||wanted(game.water,water,count)
                ||wanted(game.health,health,count)))count++;
        return count;
    }
    private static boolean wanted(float now,float each,int eaten){return each>0&&now+each*eaten<100;}

    static String eat(GameEngine game,int item,int count,GameEngine.SaveCommit save)throws IOException {
        count=Math.min(count,mostToEat(game,item));
        if(count<=1)return game.eatAndSave(item,save);
        float food=game.food,water=game.water,health=game.health;
        int had=game.inventory[item];
        IslandStory.StorySnapshot story=game.story.storySnapshot();
        int heard=game.quests.heard.size();
        for(int i=0;i<count;i++)game.eatAndSave(item,()->{});
        try{save.commit();}
        catch(IOException e){
            game.food=food;game.water=water;game.health=health;game.inventory[item]=had;
            game.story.storyRestore(story);
            game.deed.undo();
            throw e;
        }
        while(game.quests.heard.size()>heard+1)game.quests.heard.pollLast();
        return "Elfogyasztottad: "+count+" × "+game.data.items[item].name;
    }
    private Batches(){}
}
