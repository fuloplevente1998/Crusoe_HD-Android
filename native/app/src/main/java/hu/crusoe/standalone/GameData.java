package hu.crusoe.standalone;

import java.io.*;
import java.util.*;

/** Plain game data, independent of Android and of every Java ME API. */
public final class GameData {
    public final int width, height;
    public final String sourceHash;
    public final byte[][] layers = new byte[5][];
    public final Item[] items;
    public final Recipe[] recipes;
    public final Event[] events;
    public static final int TERRAIN=0, BORDERS=1, DECOR=2, OBJECTS=3, ROCKS=4;
    public static final class Item {
        public String name, english, description;
        public final int[] attributes=new int[8];
        public int clothingSlot, category;
    }
    public static final class Recipe {
        public int item, context;
        public int[][] ingredients, tools;

        boolean usesTool(int itemId){
            for(int[] tool:tools)if(tool[0]==itemId)return true;
            return false;
        }
    }
    public static final class Event { public String title, text; public int code; }

    public GameData(InputStream source) throws IOException {
        DataInputStream in=new DataInputStream(new BufferedInputStream(source));
        if(in.readInt()!=0x43525332)throw new IOException("Unsupported world format");
        sourceHash=in.readUTF(); width=in.readInt(); height=in.readInt();
        if(width!=180||height!=180)throw new IOException("Unexpected map size");
        for(int i=0;i<layers.length;i++){layers[i]=new byte[width*height];in.readFully(layers[i]);}
        int count=in.readInt();if(count!=120)throw new IOException("Expected 120 items");
        Item[] packed=new Item[ExpansionCatalog.TOTAL_ITEMS];
        for(int i=0;i<count;i++){
            Item item=new Item();packed[i]=item;
            item.name=in.readUTF();item.english=in.readUTF();item.description=in.readUTF();
            for(int a=0;a<8;a++)item.attributes[a]=in.readInt();
            item.clothingSlot=in.readInt();item.category=in.readInt();
        }
        count=in.readInt();if(count!=45)throw new IOException("Expected 45 recipes");
        Recipe[] packedRecipes=new Recipe[count+ExpansionCatalog.RECIPES.length];
        for(int i=0;i<count;i++){
            Recipe r=new Recipe();packedRecipes[i]=r;r.item=in.readInt();r.context=in.readInt();
            r.ingredients=readPairs(in);r.tools=readPairs(in);
        }
        count=in.readInt();if(count!=13)throw new IOException("Expected 13 tutorial events");
        events=new Event[count];
        for(int i=0;i<count;i++){Event e=new Event();e.title=in.readUTF();e.text=in.readUTF();e.code=in.readInt();events[i]=e;}
        if(in.read()!=-1)throw new IOException("Unexpected trailing world data");
        // The pinned pack carries English descriptions and tutorial texts;
        // the player only ever sees the Hungarian replacement. Item names in
        // the pack are already Hungarian, so they stay the single name used
        // on the map, in the backpack, in recipes and in the journal.
        for(int i=0;i<120;i++)packed[i].description=HungarianTexts.DESCRIPTIONS[i];
        for(int i=0;i<events.length;i++)events[i].text=HungarianTexts.EVENT_TEXTS[i];
        // Expansion catalog (ids 120+): appended in code so the pinned
        // pack and the original ids/recipes stay byte-identical.
        for(int i=0;i<ExpansionCatalog.ITEMS.length;i++)packed[ExpansionCatalog.FIRST_ID+i]=made(ExpansionCatalog.ITEMS[i]);
        packed[ExpansionCatalog.TORCH]=made(ExpansionCatalog.TORCH_ITEM);
        for(int i=0;i<ExpansionCatalog.ITEMS2.length;i++)packed[ExpansionCatalog.EXTRA_FIRST+i]=made(ExpansionCatalog.ITEMS2[i]);
        // The cooked foods last: one of them is made of a second-wave item.
        for(int id=0;id<packed.length;id++)if(Kitchen.isCooked(id))packed[id]=Kitchen.item(id,packed);
        items=packed;
        for(int i=0;i<ExpansionCatalog.RECIPES.length;i++){
            ExpansionCatalog.RecipeDef def=ExpansionCatalog.RECIPES[i];
            Recipe r=new Recipe();r.item=def.item();r.context=def.context();
            r.ingredients=def.ingredients();r.tools=def.tools();
            packedRecipes[45+i]=r;
        }
        recipes=packedRecipes;
    }
    private static int[][] readPairs(DataInputStream in)throws IOException {
        int n=in.readInt();if(n<0||n>16)throw new IOException("Invalid recipe group");
        int[][] result=new int[n][2];
        for(int[] pair:result){pair[0]=in.readInt();pair[1]=in.readInt();if(pair[0]<0||pair[0]>=120||pair[1]<=0)throw new IOException("Invalid recipe item");}
        return result;
    }
    public int tile(int layer,int x,int y){return layers[layer][y*width+x]&255;}
    public Recipe recipe(int item){for(Recipe r:recipes)if(r.item==item)return r;return null;}
    private static Item made(ExpansionCatalog.ItemDef def){
        Item item=new Item();
        item.name=def.hu();item.english=def.en();item.description=def.descHu();
        item.attributes[0]=def.pickupTool();item.attributes[1]=def.eatTool();
        item.attributes[3]=def.food();item.attributes[4]=def.water();
        item.attributes[6]=def.health();
        item.clothingSlot=-1;item.category=0;
        return item;
    }
}
