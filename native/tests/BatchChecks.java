package hu.crusoe.standalone;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Several at once (Batches.java): the same things are used up and made as one by one, and saved once. */
public final class BatchChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}

    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));
        int crafted=0;
        for(GameData.Recipe recipe:data.recipes){
            GameEngine one=new GameEngine(data),lot=new GameEngine(data);
            for(GameEngine game:new GameEngine[]{one,lot}){
                for(int[] pair:recipe.ingredients)game.inventory[pair[0]]=Math.min(GameEngine.MAX_ITEM_AMOUNT,pair[1]*3);
                for(int[] pair:recipe.tools)game.inventory[pair[0]]=Math.max(game.inventory[pair[0]],pair[1]);
            }
            int most=Batches.mostToCraft(lot,recipe.item);
            check(Arrays.equals(one.inventory,lot.inventory),"Counting takes nothing: "+recipe.item);
            if(most==0)continue;
            check(Batches.many(recipe.item)||most==1,"What is placed is made one at a time: "+recipe.item);
            if(!Batches.many(recipe.item))continue;
            for(int i=0;i<most;i++)check(one.craft(recipe.item).startsWith("Elkészült"),"One by one: "+recipe.item);
            int[] saves={0};
            String said=Batches.craft(lot,recipe.item,1000,()->saves[0]++);
            check(saves[0]==1,"One save for the lot: "+recipe.item);
            check(Arrays.equals(one.inventory,lot.inventory),"As one by one: "+recipe.item);
            check(most==1||said.startsWith("Elkészült: "+most+" × "),"It says how many: "+said);
            if(most<2)continue;
            crafted++;
            GameEngine failed=new GameEngine(data);
            for(int[] pair:recipe.ingredients)failed.inventory[pair[0]]=Math.min(GameEngine.MAX_ITEM_AMOUNT,pair[1]*3);
            for(int[] pair:recipe.tools)failed.inventory[pair[0]]=Math.max(failed.inventory[pair[0]],pair[1]);
            int[] before=failed.inventory.clone();
            try{Batches.craft(failed,recipe.item,most,()->{throw new IOException("full");});check(false,"The failed save is told");}
            catch(IOException expected){check(Arrays.equals(before,failed.inventory),"Nothing is lost: "+recipe.item);}
        }
        check(crafted>10,"Many recipes can be made several at once: "+crafted);

        // Eating: only as many as it takes to fill what they feed, and one of what harms.
        int food=-1,poison=-1;
        for(int id=0;id<data.items.length;id++){
            int[] a=data.items[id].attributes;
            if(a[1]==0&&a[3]>0&&a[6]>=0&&food<0)food=id;
            if(a[1]>=0&&a[6]<0&&poison<0)poison=id;
        }
        check(food>=0&&poison>=0,"There is food and there is poison");
        int[] a=data.items[food].attributes;
        GameEngine hungry=new GameEngine(data);
        hungry.inventory[food]=200;hungry.food=10;hungry.water=100;hungry.health=100;
        int most=Batches.mostToEat(hungry,food);
        check(most==(int)Math.ceil(90f/a[3]),"Until he is full: "+most);
        hungry.inventory[food]=2;
        check(Batches.mostToEat(hungry,food)==Math.min(2,most),"No more than he has");
        hungry.food=100;
        check(Batches.mostToEat(hungry,food)==1,"Full, one may still be eaten");
        hungry.inventory[food]=200;hungry.food=10;
        float expected=Math.min(100,10+most*a[3]);
        int[] saves={0};
        String said=Batches.eat(hungry,food,1000,()->saves[0]++);
        check(saves[0]==1&&hungry.inventory[food]==200-most&&hungry.food==expected,"Eaten as one by one: "+said);
        check(most==1||said.startsWith("Elfogyasztottad: "+most+" × "),"It says how many: "+said);
        hungry.food=10;
        try{Batches.eat(hungry,food,2,()->{throw new IOException("full");});check(false,"The failed save is told");}
        catch(IOException kept){check(hungry.inventory[food]==200-most&&hungry.food==10,"Nothing is lost");}
        hungry.inventory[poison]=5;
        int tool=data.items[poison].attributes[1];
        if(tool>0)hungry.inventory[tool]=1;
        check(Batches.mostToEat(hungry,poison)<=1,"Poison goes one at a time");
        System.out.println("BatchChecks OK: "+checks+" checks, "+crafted+" recipes made several at once");
    }
}
