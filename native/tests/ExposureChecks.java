package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Night and weather: soaking, drying, cold, light, torch, fire and what is saved of them. */
public final class ExposureChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;
    private static final float DT=.05f;

    /** Noon on day two under a fixed sky, on open ground with nothing near. */
    private static GameEngine at(float hour,int weather){
        GameEngine e=new GameEngine(data);
        e.day=2;e.hour=hour;e.expansion.weatherOverride=weather;e.expansion.lastEventDay=2;
        for(int y=(int)e.y-8;y<=(int)e.y+8;y++)for(int x=(int)e.x-8;x<=(int)e.x+8;x++)
            if(x>=0&&y>=0&&x<180&&y<180)e.objects[y*180+x]=0;
        return e;
    }
    private static void live(GameEngine e,float seconds){
        float hour=e.hour;
        // The clock stands still, so that only the seconds count.
        for(float t=0;t<seconds-DT/2;t+=DT){e.food=e.water=100;e.hour=hour;e.update(DT,0,0);}
        e.hour=hour;
    }
    private static void put(GameEngine e,int dx,int dy,int item){e.objects[((int)e.y+dy)*180+(int)e.x+dx]=(byte)(item+1);}
    private static boolean near(float a,float b,float by){return Math.abs(a-b)<=by;}

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));

        // The dark comes with an hour of dusk and goes with an hour of dawn.
        check(Exposure.darkness(12)==0&&Exposure.darkness(19)==0&&Exposure.darkness(20)==1&&Exposure.darkness(23.9f)==1
            &&Exposure.darkness(0)==1&&Exposure.darkness(4.5f)==1&&Exposure.darkness(5.5f)==0,"dusk and dawn");

        // Rain soaks him, the storm faster, clothes keep some of it off.
        GameEngine rain=at(12,WeatherSystem.RAIN),storm=at(12,WeatherSystem.STORM),dressed=at(12,WeatherSystem.RAIN);
        for(int item:new int[]{101,105,110,114}){
            dressed.inventory[item]=1;
            check(dressed.toggleClothing(item,()->{}),"wear "+item);
        }
        for(GameEngine e:List.of(rain,storm,dressed))live(e,20);
        check(near(rain.expansion.wet,28,.5f),"rain "+rain.expansion.wet);
        check(near(storm.expansion.wet,50,.5f),"storm "+storm.expansion.wet);
        check(near(dressed.expansion.wet,28*.52f,.5f),"clothes "+dressed.expansion.wet);
        GameEngine dry=at(12,WeatherSystem.SUNNY);live(dry,20);
        check(dry.expansion.wet==0&&dry.expansion.isDefault()==false&&dry.exposure.status().equals("Napsütés"),"no rain, not wet");

        // A tent keeps the rain off, a fire dries him, the sun does it slowly.
        put(rain,1,0,GameEngine.TENT_ITEM);live(rain,5);
        check(near(rain.expansion.wet,28-8.5f,.5f),"under a roof "+rain.expansion.wet);
        GameEngine fire=at(12,WeatherSystem.CLOUDY),sun=at(12,WeatherSystem.SUNNY);
        fire.expansion.wet=sun.expansion.wet=90;put(fire,2,0,GameEngine.CAMPFIRE_ITEM);
        live(fire,10);live(sun,10);
        check(near(fire.expansion.wet,30,1)&&near(sun.expansion.wet,73,1),"drying "+fire.expansion.wet+" "+sun.expansion.wet);

        // Soaked he tires sooner; soaked at night he is cold, but never to death.
        GameEngine cold=at(23,WeatherSystem.CLOUDY);
        cold.expansion.wet=100;cold.health=100;
        check(cold.exposure.cold()&&cold.exposure.energyFactor()>1,"cold");
        live(cold,30);
        check(near(cold.health,96.4f,.1f),"cold costs "+cold.health);
        check(cold.notice.contains("fázol")&&cold.exposure.status().endsWith("fázol"),"he says so: "+cold.notice);
        cold.health=20.5f;cold.expansion.wet=100;live(cold,60);
        check(cold.health==Exposure.COLD_FLOOR,"the cold does not kill "+cold.health);
        cold.health=9;cold.expansion.wet=100;live(cold,5);
        check(cold.health==9,"nor heal "+cold.health);
        dressed.hour=23;dressed.expansion.wet=100;dressed.health=80;live(dressed,10);
        check(dressed.health==80&&!dressed.exposure.cold(),"wool and fur keep him warm");
        put(cold,1,1,GameEngine.CAMPFIRE_ITEM);live(cold,1);
        check(!cold.exposure.cold(),"a fire ends the cold");

        // The dark slows him down unless he carries or stands in a light.
        float[] way=new float[4];
        for(int i=0;i<4;i++){
            GameEngine e=at(i==0?12:23,WeatherSystem.SUNNY);
            if(i==2)e.inventory[ExpansionCatalog.LANTERN]=1;
            if(i==3)e.expansion.torch=2;
            check(e.exposure.canSee()==(i!=1),"sight "+i);
            float x=e.x,y=e.y;
            for(int k=0;k<10;k++)e.update(DT,1,0);
            way[i]=(float)Math.hypot(e.x-x,e.y-y);
        }
        check(way[0]>1.3f&&near(way[1],way[0]*Exposure.DARK_PACE,.05f)&&near(way[2],way[0],.001f)&&near(way[3],way[0],.001f),
            "pace "+Arrays.toString(way));
        GameEngine bright=at(23,WeatherSystem.SUNNY);
        check(!bright.exposure.canSee(),"dark");
        put(bright,3,0,GameEngine.CAMPFIRE_ITEM);live(bright,.5f);
        check(bright.exposure.canSee()&&bright.exposure.pace()==1&&bright.exposure.lamp()==Exposure.NO_LIGHT,"by firelight");

        // Nightfall is said once, and only after another message has been read.
        GameEngine dusk=at(19.5f,WeatherSystem.SUNNY);
        dusk.update(DT,0,0);dusk.hour=20;dusk.say("Fontos!");
        live(dusk,3);check(dusk.notice.equals("Fontos!"),"the other message stays");
        live(dusk,4);check(dusk.notice.startsWith("Besötétedett"),"nightfall "+dusk.notice);
        dusk.say("ok");live(dusk,8);check(dusk.notice.equals("ok"),"once a night");
        GameEngine loaded=at(23,WeatherSystem.SUNNY);loaded.say("ok");live(loaded,8);
        check(loaded.notice.equals("ok"),"a game loaded at midnight stays quiet");

        // The torch: a branch and dry grass at a fire, all or nothing with the save.
        GameEngine torch=at(19,WeatherSystem.SUNNY);
        torch.inventory[Exposure.BRANCH]=2;torch.inventory[Exposure.DRY_GRASS]=1;
        check(!torch.exposure.canLightTorch(),"needs a fire");
        put(torch,1,0,GameEngine.CAMPFIRE_ITEM);live(torch,.5f);
        check(torch.exposure.canLightTorch(),"at the fire");
        boolean failed=false;
        try{torch.exposure.lightTorch(()->{throw new IOException("full");});}catch(IOException e){failed=true;}
        check(failed&&torch.inventory[Exposure.BRANCH]==2&&torch.inventory[Exposure.DRY_GRASS]==1&&torch.expansion.torch==0,"rolled back");
        torch.exposure.lightTorch(()->{});
        check(torch.inventory[Exposure.BRANCH]==1&&torch.inventory[Exposure.DRY_GRASS]==0&&torch.expansion.torch==6,"lit");
        check(!torch.exposure.canLightTorch(),"one at a time");
        torch.hour=22;check(torch.exposure.lamp()==Exposure.TORCH,"carried");
        // Put out it keeps its hours, over a night and through a save; it can be lit as often as he likes.
        torch.exposure.switchTorch();
        check(torch.exposure.hasTorch()&&!torch.exposure.burning()&&torch.exposure.lamp()==Exposure.NO_LIGHT&&!torch.exposure.canSee()||torch.exposure.firelit(),"put out");
        live(torch,30);check(torch.expansion.torch==6,"does not burn down "+torch.expansion.torch);
        check(torch.finds.hasLight(),"he could light it");
        ExpansionState kept=new ExpansionState();kept.decode(torch.expansion.encode());
        check(kept.torch==6&&(kept.findFlags&Discoveries.TORCH_OUT)!=0,"saved as put out");
        torch.exposure.switchTorch();
        check(torch.exposure.burning()&&torch.expansion.torch==6&&(torch.expansion.findFlags&Discoveries.TORCH_OUT)==0,"and lit again");
        torch.exposure.switchTorch();torch.exposure.needLight();
        check(torch.exposure.burning(),"at a cave he lights it himself");
        torch.objects[(int)torch.y*180+(int)torch.x+1]=0;
        live(torch,54);check(near(torch.expansion.torch,3,.05f),"burns down "+torch.expansion.torch);
        torch.expansion.weatherOverride=WeatherSystem.RAIN;
        live(torch,19);check(torch.expansion.torch==0&&!torch.exposure.canSee(),"the rain puts it out "+torch.expansion.torch);

        // One from the satchel needs no fire: tied and lit wherever he is, all or nothing with the save.
        GameEngine carried=at(19,WeatherSystem.SUNNY);
        carried.inventory[Exposure.BRANCH]=carried.inventory[Exposure.DRY_GRASS]=2;
        check(carried.craft(ExpansionCatalog.TORCH).startsWith("Elkészült")&&carried.craft(ExpansionCatalog.TORCH).startsWith("Elkészült")
            &&carried.inventory[ExpansionCatalog.TORCH]==2&&carried.inventory[Exposure.BRANCH]==0&&carried.inventory[Exposure.DRY_GRASS]==0,"two in the bag, no fire");
        check(carried.exposure.lamp()==Exposure.NO_LIGHT&&carried.exposure.canLightTorch(),"not lit yet");
        failed=false;
        try{carried.exposure.lightTorch(()->{throw new IOException("full");});}catch(IOException e){failed=true;}
        check(failed&&carried.inventory[ExpansionCatalog.TORCH]==2&&carried.expansion.torch==0,"rolled back");
        carried.exposure.lightTorch(()->{});
        check(carried.inventory[ExpansionCatalog.TORCH]==1&&carried.expansion.torch==6&&carried.exposure.burning(),"the first one");
        check(!carried.exposure.canLightTorch()&&!carried.exposure.canLightCarried(),"not two at once");
        carried.expansion.torch=.01f;carried.hour=22;live(carried,1);
        check(carried.expansion.torch==0&&carried.notice.contains("a Fáklya gombbal")&&carried.exposure.canLightTorch(),"the next is offered: "+carried.notice);
        carried.exposure.lightTorch(()->{});
        carried.expansion.torch=.01f;live(carried,7);carried.expansion.torch=.01f;live(carried,1);
        check(carried.inventory[ExpansionCatalog.TORCH]==0&&carried.notice.contains("bárhol készíthetsz"),"none left: "+carried.notice);
        check(!carried.exposure.canLightTorch(),"nothing to light");
        // From the bag at any hour; the button by day only where it is of use.
        GameEngine noon=at(12,WeatherSystem.SUNNY);
        noon.inventory[ExpansionCatalog.TORCH]=1;
        check(noon.exposure.canLightCarried()&&!noon.exposure.canLightTorch(),"noon");
        noon.inventory[ExpansionCatalog.LANTERN]=1;noon.hour=20;
        check(!noon.exposure.canLightTorch(),"with a lantern no button");

        // Big cats stay out of the light of a fire and do not touch him in it.
        GameEngine camp=at(23,WeatherSystem.SUNNY);
        put(camp,1,0,43);camp.health=100;live(camp,6);
        check(camp.health<100,"a jaguar bites");
        GameEngine safe=at(23,WeatherSystem.SUNNY);
        put(safe,0,-1,GameEngine.CAMPFIRE_ITEM);put(safe,1,0,43);safe.health=100;live(safe,30);
        check(safe.health==100,"not at the fire "+safe.health);
        GameEngine snake=at(23,WeatherSystem.SUNNY);
        put(snake,0,-1,GameEngine.CAMPFIRE_ITEM);put(snake,1,0,48);snake.health=100;live(snake,6);
        check(snake.health<100,"a snake does not care");

        // Sleep: dry by a fire, soaked in the open rain, and undone with a failed save.
        GameEngine sleeper=at(22,WeatherSystem.RAIN);
        put(sleeper,1,0,17);sleeper.selected=(int)sleeper.y*180+(int)sleeper.x+1;
        int flag=sleeper.selected;
        sleeper.expansion.wet=60;sleeper.expansion.torch=2;sleeper.health=50;
        failed=false;
        try{sleeper.longRest(flag,()->{throw new IOException("full");});}catch(IOException e){failed=true;}
        check(failed&&sleeper.expansion.wet==60&&sleeper.expansion.torch==2&&sleeper.hour==22,"sleep rolled back");
        sleeper.longRest(flag,()->{});
        check(sleeper.expansion.wet==100&&sleeper.expansion.torch==0&&sleeper.hour<8,"slept in the rain "+sleeper.expansion.wet);
        put(sleeper,0,1,GameEngine.CAMPFIRE_ITEM);sleeper.food=sleeper.water=100;
        sleeper.longRest(flag,()->{});
        check(sleeper.expansion.wet==0,"slept by the fire");
        GameEngine bed=at(22,WeatherSystem.SUNNY);
        put(bed,1,0,GameEngine.TENT_ITEM);bed.health=10;
        float good=bed.weatherRestFactor((int)bed.y*180+(int)bed.x+1);
        bed.expansion.wet=90;
        check(good==1&&bed.weatherRestFactor((int)bed.y*180+(int)bed.x+1)==1,"a tent is good enough");

        // Saved only while there is something to save, older blocks still load.
        ExpansionState state=new ExpansionState();
        check(state.encode().length==21&&state.isDefault(),"nothing to save");
        state.rodCatches=1;check(state.encode().length==24,"layout 2 unchanged");
        state.wet=43.21f;state.torch=1.5f;
        int[] block=state.encode();
        check(block.length==40&&block[0]==3&&!state.isDefault(),"layout 3");
        ExpansionState again=new ExpansionState();again.decode(block);
        check(again.wet==43.21f&&again.torch==1.5f&&again.rodCatches==1&&Arrays.equals(again.encode(),block),"round trip");
        for(int[] bad:new int[][]{{24,10_001},{24,-1},{25,601},{36,6},{36,-1},{37,21},{38,-1},{38,1_000_001},{39,2}}){
            int[] broken=block.clone();broken[bad[0]]=bad[1];
            boolean refused=false;
            try{new ExpansionState().decode(broken);}catch(IllegalArgumentException e){refused=true;}
            check(refused,"refused "+Arrays.toString(bad));
        }
        GameEngine wet=at(12,WeatherSystem.RAIN);live(wet,20);wet.expansion.torch=2;
        GameEngine back=new GameEngine(data);back.load(wet.encodeSave());
        check(near(back.expansion.wet,wet.expansion.wet,.006f)&&back.expansion.torch==2,"in the save");

        // Everything he says about it exists in English.
        Texts.english=true;
        for(String line:List.of("Csillagos ég · sötét van","Eső · átáztál","Trópusi vihar · fázol","Felhős idő · tűz melegít"))
            check(!Texts.t(line).matches(".*[áéíóöőúüű].*"),Texts.t(line));
        System.out.println("ExposureChecks OK "+checks);
    }
}
