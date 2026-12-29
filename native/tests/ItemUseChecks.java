package hu.crusoe.standalone;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;

/** Every thing is good for something: what the things promise is what they do. */
public final class ItemUseChecks {
    private static int checks;
    private static GameData data;
    private static final Set<String> told=new LinkedHashSet<>();
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static String hear(String text){told.add(text);return text;}
    private static GameEngine game(){
        GameEngine e=new GameEngine(data);
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        return e;
    }
    /** Sets a thing on a free tile beside him. */
    private static int put(GameEngine e,int item){
        for(int tile:e.buildingSites()){
            e.currentObjects()[tile]=(byte)(item+1);e.selected=tile;
            return tile;
        }
        throw new AssertionError("no room for "+item);
    }

    private static void promises()throws Exception{
        // The kit holds the compass and the map, so the ship can still be built.
        GameEngine e=game();
        GameData.Recipe ship=data.recipe(GameEngine.PIRATE_SHIP);
        for(int[] p:ship.ingredients)e.inventory[p[0]]=p[1];
        for(int[] p:ship.tools)e.inventory[p[0]]=Math.max(e.inventory[p[0]],p[1]);
        put(e,ship.context);
        check(e.missing(ship).isEmpty(),"everything for the ship: "+e.missing(ship));
        e.inventory[23]=e.inventory[80]=0;
        check(e.missing(ship).contains("Iránytű")&&e.missing(ship).contains("Térkép"),"both are missed: "+e.missing(ship));
        e.inventory[ExpansionCatalog.NAV_KIT]=1;
        check(e.missing(ship).isEmpty(),"the kit stands in for both: "+e.missing(ship));
        check(e.toolAmount(23)==1&&e.toolAmount(22)==1&&e.toolAmount(5)>=0,"only these two");
        GameData.Recipe kit=data.recipe(ExpansionCatalog.NAV_KIT);
        check(e.missing(kit).contains("Iránytű"),"a second kit needs its own compass");

        // A broken crate leaves what it held, and both can be picked up by hand.
        GameEngine d=game();
        do d.day++;while(1+(int)Math.floorMod(d.day*1103515245L+12345,8)!=ExpansionState.EVENT_CRATE);
        List<Integer> before=new ArrayList<>();
        for(int i=0;i<d.objects.length;i++)before.add((int)d.objects[i]);
        DawnEvents.arrive(d);hear(d.notice);
        List<Integer> came=new ArrayList<>();
        for(int i=0;i<d.objects.length;i++)if(d.objects[i]!=before.get(i))came.add(i);
        check(came.size()==2,"two things: "+came);
        for(int tile:came){
            int id=d.objectAt(tile),had=d.inventory[id];
            check(id==Homestead.ROPE||id==37,"a rope and a plank, no barrel");
            d.x=tile%180+.5f;d.y=tile/180+.5f;d.selected=tile;
            check(d.interact().startsWith("+1 ")&&d.inventory[id]==had+1,"by hand: "+id);
        }

        // Nobody shoots a shark.
        GameEngine s=game();
        int shark=put(s,GameEngine.SHARK_ITEM);
        check(hear(s.interact()).contains("Maradj távol")&&s.objectAt(shark)==GameEngine.SHARK_ITEM,"keep away");
        check(CampActions.label(s,shark,-1)!=null,"the button is there");

        // The treasure promises what it gives, and is remembered on the shelf.
        GameEngine t=game();
        put(t,ExpansionCatalog.TREASURE);
        check(Keepsakes.of(t.homestead.medals)==0,"no chest yet");
        int compass=t.inventory[80];
        String found=hear(t.interact());
        check(found.contains("Kincsesláda")&&!found.contains("iránytű")&&t.inventory[80]==compass,"no compass is promised: "+found);
        check(Keepsakes.of(t.homestead.medals)==Keepsakes.CHEST,"the chest is on the shelf");
    }

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        promises();
        boolean before=Texts.english;
        Texts.english=true;
        for(String text:told)check(text.isEmpty()||!Texts.t(text).equals(text),"in English too: "+text);
        Texts.english=before;
        System.out.println("PASS "+checks+" item use checks");
    }
}
