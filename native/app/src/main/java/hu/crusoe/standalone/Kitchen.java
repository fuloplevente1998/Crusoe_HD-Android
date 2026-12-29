package hu.crusoe.standalone;

import java.io.IOException;

/**
 * What is roasted or boiled at the fire goes into the satchel and may be eaten anywhere. Only the
 * foods that need the fire have a cooked pair: same effect, same picture with another colour.
 * The pairs follow the expansion items (ids 144-159); a save that holds one is a CSV11. The blind fish came
 * later, so its pair stands apart, at the end of the catalogue.
 */
final class Kitchen {
    static final int FIRST=ExpansionCatalog.FIRST_ID+ExpansionCatalog.ITEM_COUNT;
    /** cooked.js has the same row. */
    static final int[] RAW={30,31,32,33,41,47,48,49,64,65,67,68,70,72,73,74};
    static final int PAIRS=RAW.length+1;

    private static final int BLIND=ExpansionCatalog.VAKHAL, BLIND_COOKED=ExpansionCatalog.COOKED_VAKHAL;

    static boolean isCooked(int item){return item>=FIRST&&item<FIRST+RAW.length||item==BLIND_COOKED;}
    /** Its place among the pairs. */
    static int pair(int cooked){return cooked==BLIND_COOKED?RAW.length:cooked-FIRST;}
    /** What it was made of; anything else is itself. */
    static int raw(int item){return item==BLIND_COOKED?BLIND:isCooked(item)?RAW[item-FIRST]:item;}
    /** -1: this is not cooked. */
    static int cooked(int item){
        if(item==BLIND)return BLIND_COOKED;
        for(int i=0;i<RAW.length;i++)if(RAW[i]==item)return FIRST+i;
        return -1;
    }
    /** Shells and the crab are boiled, mushrooms and meat are roasted. */
    static boolean boiled(int item){
        int raw=raw(item);
        return raw==41||raw>=64&&raw!=73&&raw!=BLIND;
    }

    static GameData.Item item(int id,GameData.Item[] items){
        GameData.Item from=items[raw(id)],made=new GameData.Item();
        boolean boiled=boiled(id);
        made.name=(boiled?"Főtt ":"Sült ")+small(from.name);
        made.english=(boiled?"Boiled ":"Roasted ")+small(from.english);
        made.description=from.attributes[6]<0?"Sütve is mérgező. Jobb, ha nem eszed meg."
            :boiled?"A tűznél főtt, még gőzölög. Bárhol megeheted.":"A tűzön sült, illatos falat. Bárhol megeheted.";
        for(int a:new int[]{3,4,6})made.attributes[a]=from.attributes[a];
        made.clothingSlot=-1;made.category=from.category;
        return made;
    }
    private static String small(String name){return Character.toLowerCase(name.charAt(0))+name.substring(1);}

    /** How many of it may go on this fire: what he has, as long as the cooked ones find room. */
    static int most(GameEngine game,int item){
        int made=cooked(item);
        return made<0?0:Math.min(game.inventory[item],GameEngine.MAX_ITEM_AMOUNT-game.inventory[made]);
    }

    static String cook(GameEngine game,int tile,int item,int amount,GameEngine.SaveCommit save)throws IOException {
        if(!game.canCookAt(tile))return "Menj vissza a tűzrakóhelyhez.";
        int made=cooked(item);
        if(made<0||amount<=0||game.inventory[item]<=0)return "Ezt az ételt itt nem kell elkészíteni.";
        String name=game.data.items[made].name;
        if(most(game,item)<amount)return "Ebből már nem fér több a tarisznyádba: "+name;
        game.inventory[item]-=amount;game.inventory[made]+=amount;
        try{save.commit();}
        catch(IOException e){game.inventory[item]+=amount;game.inventory[made]-=amount;throw e;}
        // For the ear only: no recipe, so no task counts it.
        game.quests.hear(QuestManager.EV_CRAFT,made);
        game.deed.begin(Deed.COOK,made,tile,0);
        return "+"+amount+" "+name;
    }
    private Kitchen(){}
}
