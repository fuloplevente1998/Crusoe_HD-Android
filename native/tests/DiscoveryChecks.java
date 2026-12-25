package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Caves, stashes, the map in pieces and the chest: every place on foot, once, and in the save. */
public final class DiscoveryChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;
    private static final int[] SITES={at(27,127),at(30,73),at(120,53),at(160,45),at(57,165),at(95,115),at(53,117),at(81,90),at(168,81),at(68,26)};
    private static int at(int x,int y){return y*180+x;}
    private static void stand(GameEngine e,int tile){e.x=tile%180+.5f;e.y=tile/180+.5f;e.energy=100;}
    private static void look(GameEngine e){for(int i=0;i<16;i++)e.update(.05f,0,0);}

    /** Every tile he can walk to from the wreck on a new island. */
    private static BitSet onFoot(GameEngine e){
        BitSet seen=new BitSet();ArrayDeque<Integer> way=new ArrayDeque<>();
        int start=at((int)e.x,(int)e.y);seen.set(start);way.add(start);
        while(!way.isEmpty()){
            int t=way.remove();
            for(int step:new int[]{1,-1,180,-180}){
                int next=t+step;
                if(next<0||next>=180*180||seen.get(next)||!e.passable(next%180,next/180))continue;
                seen.set(next);way.add(next);
            }
        }
        return seen;
    }

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        GameEngine e=new GameEngine(data);
        BitSet walk=onFoot(e);
        for(int tile:SITES){
            check(e.finds.kindAt(tile)==(tile==SITES[0]||tile==SITES[1]||tile==SITES[2]||tile==SITES[3]?Discoveries.CAVE:Discoveries.STASH),"a place at "+tile);
            check(walk.get(Discoveries.doorstep(tile)),"on foot to "+tile%180+","+tile/180);
            check(e.objectAt(tile)<0&&e.objectAt(Discoveries.doorstep(tile))<0,"nothing lies on it");
        }
        check(walk.get(Discoveries.CROSS_TILE)&&e.finds.kindAt(Discoveries.CROSS_TILE)==Discoveries.NOTHING,"no cross without the map");
        check(e.expansion.isDefault()&&e.finds.action()==0&&e.finds.pieceCount()==0&&e.finds.marked().length==0,"a new island says nothing");
        byte[] before=e.objects.clone();

        // A cave is noticed, dark, and asks for a light.
        stand(e,Discoveries.doorstep(SITES[0]));e.say("Más hír.");look(e);
        check(e.expansion.placesKnown==1&&e.finds.marked().length==1&&e.notice.equals("Más hír."),"marked at once, told later");
        for(int i=0;i<120;i++)e.update(.05f,0,0);
        check(e.notice.contains("barlang"),"noticed: "+e.notice);
        check(e.storyAction()==Discoveries.CAVE_ACTION&&e.storyActionLabel().equals("Barlang"),"offered");
        int[] bag=e.inventory.clone();
        Discoveries.Find dark=e.finds.search(()->{});
        check(!dark.anything()&&dark.text().contains("fáklya")&&Arrays.equals(bag,e.inventory)&&e.finds.caveDepth(0)==0,"too dark");
        check(e.finds.wantsTorch(),"now a torch makes sense by day");
        e.objects[at((int)e.x+1,(int)e.y)]=(byte)(GameEngine.CAMPFIRE_ITEM+1);e.inventory[8]=2;e.inventory[7]=2;e.hour=11;look(e);
        check(e.exposure.canLightTorch(),"by day at a fire");
        e.exposure.lightTorch(()->{});
        check(e.exposure.lamp()==Exposure.TORCH&&e.finds.hasLight(),"torch in hand by day");
        e.objects[at((int)e.x+1,(int)e.y)]=before[at((int)e.x+1,(int)e.y)];

        // Three chambers, the last with a piece of the map; a failing save changes nothing.
        byte[] state=e.encodeSave();
        try{e.finds.search(()->{throw new IOException("full");});check(false,"must throw");}catch(IOException expected){checks++;}
        check(Arrays.equals(e.encodeSave(),state),"a failed save leaves everything as it was");
        for(int depth=1;depth<=3;depth++){
            float energy=e.energy;
            Discoveries.Find find=e.finds.search(()->{});
            check(find.anything()&&find.depth()==depth&&find.piece()==(depth==3)&&e.energy<energy,"chamber "+depth);
            for(int i=0;i<find.items().length;i+=2)check(e.inventory[find.items()[i]]>=find.items()[i+1],"in the bag");
        }
        check(e.finds.pieceCount()==1&&e.finds.action()==0,"the cave is done for now");
        e.day+=Discoveries.REFILL_DAYS;e.expansion.lastEventDay=e.day;
        check(e.finds.action()==Discoveries.CAVE_ACTION&&e.finds.search(()->{}).items().length==2&&e.finds.action()==0,"the water brings something later");
        e.inventory[ExpansionCatalog.LANTERN]=1;e.expansion.torch=0;

        // All the others; the hint always points at the nearest one left.
        for(int i=1;i<4;i++){
            stand(e,Discoveries.doorstep(SITES[i]));
            for(int depth=0;depth<3;depth++)check(e.finds.search(()->{}).anything(),"cave "+i);
        }
        check(e.finds.cavesDone()==4&&!e.finds.wantsTorch()&&!e.finds.mapComplete(),"all caves");
        for(int i=4;i<SITES.length;i++){
            stand(e,SITES[i]);
            check(!e.finds.nextHint().isEmpty()&&!e.finds.emptied(SITES[i]),"a hint "+e.finds.nextHint());
            check(e.storyAction()==Discoveries.STASH_ACTION&&e.finds.search(()->{}).anything()&&e.finds.emptied(SITES[i])&&e.finds.action()==0,"stash "+i);
        }
        check(e.finds.stashesDone()==6&&e.finds.mapComplete()&&e.finds.kindAt(Discoveries.CROSS_TILE)==Discoveries.CROSS,"the map is whole");
        stand(e,Discoveries.CROSS_TILE);
        check(e.storyAction()==Discoveries.DIG_ACTION,"dig here");
        e.energy=5;check(!e.finds.search(()->{}).anything()&&!e.finds.dug(),"too tired");
        e.energy=100;
        Discoveries.Find chest=e.finds.search(()->{});
        check(chest.kind()==Discoveries.CROSS&&e.finds.dug()&&e.inventory[100]==1&&e.finds.action()==0&&e.finds.nextHint().isEmpty(),"the chest");
        for(int tile:SITES)check(e.objectAt(tile)<0,"the island itself is unchanged at "+tile);

        // In the save, and refused when it makes no sense.
        GameEngine back=new GameEngine(data);back.load(e.encodeSave());
        check(Arrays.equals(back.encodeSave(),e.encodeSave())&&back.finds.dug()&&back.finds.mapComplete()&&back.finds.cavesDone()==4
            &&back.expansion.caveDays[0]==e.expansion.caveDays[0],"in the save");
        for(int[] bad:new int[][]{{27,256},{28,64},{29,1024},{30,4},{31,-1},{35,10},{36,1}}){
            int[] block=e.expansion.encode();block[bad[0]]=bad[1];
            boolean refused=false;
            try{new ExpansionState().decode(block);}catch(IllegalArgumentException x){refused=true;}
            check(refused,"refused "+Arrays.toString(bad));
        }

        // A bottle marks the places one after the other, then it is the old message again.
        GameEngine bottle=new GameEngine(data);
        for(int i=0;i<10;i++)check(bottle.finds.tell()&&bottle.finds.marked().length==i+1,"bottle "+i);
        check(!bottle.finds.tell(),"nothing more to tell");

        // Everything he reads has an English twin.
        Texts.english=true;
        for(String text:new String[]{dark.text(),chest.title(),chest.text(),"Barlang","Rejtekhely","Kincs","Átkutatás","Ásás","Térképdarab: 3/6",
                "Megtaláltad a kapitány kincsét!","Összeállt a kincsestérkép! A kereszt a térképen mutatja, hol áss."})
            check(!Texts.t(text).matches(".*[áéíóöőúüű].*")&&!Texts.t(text).equals(text),"English: "+Texts.t(text));
        System.out.println("DiscoveryChecks OK "+checks);
    }
}
