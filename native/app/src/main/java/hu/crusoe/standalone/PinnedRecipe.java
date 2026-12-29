package hu.crusoe.standalone;

/** The one recipe he follows on the game screen. A choice of the player on this phone, not a part of the save. */
final class PinnedRecipe {
    private PinnedRecipe(){}
    private static final String KEY="pinnedRecipe";

    static int item(GameActivity activity){return activity.getSharedPreferences("game-settings",0).getInt(KEY,-1);}
    static void toggle(GameActivity activity,int item){
        activity.getSharedPreferences("game-settings",0).edit().putInt(KEY,item(activity)==item?-1:item).apply();
    }

    /** "Fejsze: Kő 1/2 · Ág 0/1", or null when nothing is pinned. */
    static String line(GameActivity activity){
        int item=item(activity);
        GameData.Recipe recipe=item<0?null:activity.data.recipe(item);
        if(recipe==null)return null;
        StringBuilder line=new StringBuilder(Texts.t(activity.data.items[item].name)).append(": ");
        for(int i=0;i<recipe.ingredients.length;i++){
            int[] pair=recipe.ingredients[i];
            if(i>0)line.append(" · ");
            line.append(Texts.t(activity.data.items[pair[0]].name)).append(' ')
                .append(Math.min(pair[1],Math.max(0,activity.engine.inventory[pair[0]]))).append('/').append(pair[1]);
        }
        if(activity.engine.missing(recipe).isEmpty())line.append(" ✓");
        return line.toString();
    }
}
