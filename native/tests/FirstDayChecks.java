package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** The guided first day: played through by a bot that knows nothing but the card. */
public final class FirstDayChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;

    private static void look(GameEngine e){for(int i=0;i<16;i++)e.update(.05f,0,0);}

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);

        // Follow the card from the beach to the first morning.
        GameEngine e=new GameEngine(data);
        check(e.firstDay.shown()==null&&e.expansion.isDefault(),"no guide of its own accord");
        e.firstDay.begin();look(e);
        List<Integer> seen=new ArrayList<>();
        float played=0;
        for(int turn=0;turn<120&&e.expansion.guide!=FirstDay.OFF;turn++){
            FirstDay.Step step=e.firstDay.shown();
            check(step!=null&&step.number()==e.expansion.guide&&!step.title().isEmpty(),"a card is shown");
            if(seen.isEmpty()||seen.get(seen.size()-1)!=step.number())seen.add(step.number());
            Texts.english=true;
            check(!(Texts.t(step.title())+Texts.t(step.text())).matches(".*[áéíóöőúüű].*"),"English: "+Texts.t(step.title())+" / "+Texts.t(step.text()));
            int day=e.day;float hour=e.hour;
            if(step.number()==FirstDay.WALK){for(int i=0;i<60;i++)e.update(.05f,i%40<20?1:0,i%40<20?0:1);}
            else if(step.target()>=0){
                EngineTravel.approach(e,step.target());
                e.selected=step.target();
                if(step.number()==FirstDay.REST)e.longRest(step.target(),()->{});
                else if(step.number()==FirstDay.FIRE){String made=e.craft(GameEngine.CAMPFIRE_ITEM);check(made.startsWith("Elkészült"),made);}
                else {String got=e.interact();check(got.startsWith("+1")||got.startsWith("Fel"),"picked up: "+got);}
            }else if(step.number()==FirstDay.TENT){String made=e.craft(GameEngine.TENT_ITEM);check(made.startsWith("Elkészült"),made);}
            else if(step.number()==FirstDay.FOOD){
                boolean ate=false;
                for(int item:new int[]{0,24,25,26,27,28})if(!ate&&e.inventory[item]>0){e.eat(item);ate=e.expansion.eats>0;}
                if(!ate&&e.inventory[1]>0){e.inventory[3]=Math.max(1,e.inventory[3]);e.eat(1);}
            }else throw new AssertionError("Nowhere to go: "+step);
            played+=(e.day-day)*24+e.hour-hour;
            look(e);
        }
        check(e.expansion.guide==FirstDay.OFF&&e.firstDay.finished&&e.firstDay.shown()==null,"finished "+seen+" "+e.firstDay.shown());
        for(int step:new int[]{FirstDay.WALK,FirstDay.KNIFE,FirstDay.TENT_PARTS,FirstDay.TENT,FirstDay.FIRE_PARTS,FirstDay.FIRE,FirstDay.REST})
            check(seen.contains(step),"step "+step+" in "+seen);
        check(e.notice.contains("Naplóban"),"farewell "+e.notice);
        System.out.println("First day: steps "+seen+", woke on day "+e.day+" at "+e.hour+", "+Math.round(played*18/60)+" real minutes with the sleep, life "+e.health);

        // Things done in another order are not asked for again.
        GameEngine quick=new GameEngine(data);
        quick.firstDay.begin();quick.expansion.distanceHundredths=500;
        quick.inventory[76]=1;quick.objects[(int)quick.y*180+(int)quick.x+1]=(byte)(GameEngine.TENT_ITEM+1);
        look(quick);
        check(quick.expansion.guide==FirstDay.FIRE_PARTS,"skips to the fire: "+quick.expansion.guide);

        // Closed on the water and on other islands, gone when he does not want it.
        check(quick.firstDay.shown()!=null,"open");
        quick.firstDay.skip();look(quick);
        check(quick.firstDay.shown()==null&&quick.expansion.guide==FirstDay.OFF&&!quick.firstDay.finished,"skipped");

        // Saved with the game and refused when it makes no sense.
        GameEngine saved=new GameEngine(data);
        saved.firstDay.begin();saved.expansion.distanceHundredths=500;look(saved);
        GameEngine back=new GameEngine(data);back.load(saved.encodeSave());
        check(back.expansion.guide==FirstDay.KNIFE,"in the save "+back.expansion.guide);
        look(back);check(back.firstDay.shown().number()==FirstDay.KNIFE&&back.firstDay.shown().target()>=0,"goes on after loading");
        int[] block=saved.expansion.encode();block[26]=FirstDay.STEPS+1;
        boolean refused=false;
        try{new ExpansionState().decode(block);}catch(IllegalArgumentException x){refused=true;}
        check(refused,"an unknown step is refused");
        System.out.println("FirstDayChecks OK "+checks);
    }

    /** Walks like a player who waits for an animal to get out of the way. */
    private static final class EngineTravel {
        static void approach(GameEngine e,int tile){
            for(int i=0;i<400&&!e.near(tile,1.7f)&&!e.isDead();i++){
                if(!e.navigate(tile%180,tile/180))for(int k=0;k<10;k++)e.update(.05f,0,0);
                for(int k=0;k<2000&&!e.route.isEmpty();k++)e.update(.05f,0,0);
            }
            check(e.near(tile,1.8f)&&!e.isDead(),"on foot to "+tile%180+","+tile/180+" from "+e.x+","+e.y+": "+e.notice);
        }
    }
}
