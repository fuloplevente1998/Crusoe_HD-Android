package hu.crusoe.standalone;

/** The groups the satchel can show, and what he should eat when he just wants to eat. */
final class BagGroups {
    private BagGroups(){}
    static final int ALL=0, FOOD=1, TOOL=2, MATERIAL=3, CLOTHES=4;
    static final String[] GROUPS={"Mind","Étel","Eszköz","Alapanyag","Ruha"};
    /** Things he works or makes his way with that no recipe asks for as a tool. */
    private static final int[] TOOLS={5,14,22,23,76,77,78,79,80,81,83,86,87,88,89,96,97,134,135,136,ExpansionCatalog.TORCH,ExpansionCatalog.STAR_CHART};

    static int group(GameEngine game,int item){
        if(game.isClothing(item))return CLOTHES;
        if(game.data.items[item].attributes[1]>=0)return FOOD;
        if(item==GameEngine.TENT_ITEM||GameEngine.isMovableCampItem(item))return TOOL;
        for(int tool:TOOLS)if(tool==item)return TOOL;
        for(GameData.Recipe recipe:game.data.recipes)if(recipe.usesTool(item))return TOOL;
        return MATERIAL;
    }

    /** The carried thing that fills the most of what he is short of and harms him in nothing, or -1. */
    static int bestMeal(GameEngine game){
        int best=-1;
        float most=0;
        for(int item=0;item<game.inventory.length;item++){
            if(game.inventory[item]<=0)continue;
            int[] effects=game.data.items[item].attributes;
            if(effects[1]<0||effects[6]<0||!game.consumptionRequirement(item).isEmpty())continue;
            float gain=gain(game.food,Meals.food(game,item))
                +gain(game.water,Meals.water(game,item))+gain(game.health,effects[6]);
            if(gain>most){most=gain;best=item;}
        }
        return best;
    }
    private static float gain(float now,float effect){return effect<0?effect:Math.min(effect,Math.max(0,100-now));}
}
