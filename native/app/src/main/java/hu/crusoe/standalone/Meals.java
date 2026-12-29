package hu.crusoe.standalone;

/**
 * What a bite gives him here and now. Beside a campfire with a roasting spit what is roasted fills him a
 * quarter more, with a pot beside it what is boiled quenches his thirst a little too. Only when it is eaten
 * there: nothing of it is saved.
 */
final class Meals {
    static final float SPIT=1.25f;
    static final int BROTH=5;
    private Meals(){}

    /** Made on the fire, now or before. */
    private static boolean ofTheFire(GameEngine game,int item){return Kitchen.isCooked(item)||game.isCampfireFood(item);}
    private static boolean beside(GameEngine game,int tool){return game.contextAvailable(GameEngine.CAMPFIRE_ITEM)&&game.contextAvailable(tool);}
    static boolean onSpit(GameEngine game,int item){
        return ofTheFire(game,item)&&!Kitchen.boiled(item)&&game.data.items[item].attributes[6]>=0&&beside(game,GameEngine.ROASTING_SPIT_ITEM);
    }
    static boolean inPot(GameEngine game,int item){return ofTheFire(game,item)&&Kitchen.boiled(item)&&beside(game,GameEngine.POT_ITEM);}

    static int food(GameEngine game,int item){
        int food=GameEngine.nutritionEffect(game.data.items[item].attributes[3]);
        return food>0&&onSpit(game,item)?Math.round(food*SPIT):food;
    }
    static int water(GameEngine game,int item){
        int water=GameEngine.nutritionEffect(game.data.items[item].attributes[4]);
        return inPot(game,item)?water+BROTH:water;
    }
    /** For the window of the fire: what helps with this one, or empty. */
    static String help(GameEngine game,int item){
        return onSpit(game,item)?"A nyárson sült falat itt a tűznél laktatóbb: +25% élelem."
            :inPot(game,item)?"A fazékban főtt étel leve itt a tűznél +5 vizet ad.":"";
    }
}
