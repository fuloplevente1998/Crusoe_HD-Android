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
        for(int[] bad:new int[][]{{27,256},{28,64},{29,1024},{30,8},{31,-1},{35,10},{36,6}}){
            int[] block=e.expansion.encode();block[bad[0]]=bad[1];
            boolean refused=false;
            try{new ExpansionState().decode(block);}catch(IllegalArgumentException x){refused=true;}
            check(refused,"refused "+Arrays.toString(bad));
        }

        // The second map, beside the first: two more stashes, another cross, and
        // a chest that is not there until its three pieces are.
        GameEngine second=new GameEngine(data);
        BitSet walk2=onFoot(second);
        int stashA=Discoveries.stash2Tile(0),stashB=Discoveries.stash2Tile(1);
        check(second.finds.kindAt(stashA)==Discoveries.STASH&&second.finds.kindAt(stashB)==Discoveries.STASH
            &&second.finds.kindAt(Discoveries.CROSS2_TILE)==Discoveries.NOTHING,"the second map's places");
        for(int tile:new int[]{stashA,stashB,Discoveries.CROSS2_TILE}){
            check(walk2.get(tile)&&second.objectAt(tile)<0,"on foot to the second map's "+tile%180+","+tile/180);
        }
        check(second.expansion.encode().length==21&&second.finds.pieceCount2()==0&&!second.finds.mapComplete2()
            &&second.finds.action()==0,"an untouched island writes no second-map state");

        // The trinket stash first: no piece in it, and the hunt stays silent.
        stand(second,stashB);
        check(second.storyAction()==Discoveries.STASH_ACTION,"the trinket stash offers a search");
        Discoveries.Find trinkets=second.finds.search(()->{});
        check(trinkets.anything()&&!trinkets.piece()&&trinkets.map()==2&&second.finds.pieceCount2()==0
            &&second.inventory[125]>=1&&second.inventory[122]>=2&&second.finds.emptied(stashB),"trinkets only");

        // The piece stash: one piece, told as the second map's.
        stand(second,stashA);
        Discoveries.Find pieceStash=second.finds.search(()->{});
        check(pieceStash.piece()&&pieceStash.map()==2&&second.finds.pieceCount2()==1
            &&second.notice.startsWith("Új térképdarab: 1/3"),"the first piece: "+second.notice);
        check(!second.finds.nextHint().isEmpty(),"the second hunt now points somewhere");

        // Four days later the stash is full again, but the piece is not given twice.
        second.day+=Discoveries.REFILL_DAYS;
        stand(second,stashA);
        check(second.storyAction()==Discoveries.STASH_ACTION&&!second.finds.emptied(stashA),"the stash refills");
        Discoveries.Find again=second.finds.search(()->{});
        check(again.anything()&&!again.piece()&&second.finds.pieceCount2()==1,"no second piece from the same stash");

        // The cave piece refuses before the first chest is dug, and comes after.
        second.inventory[ExpansionCatalog.LANTERN]=1;
        stand(second,Discoveries.doorstep(SITES[3]));
        for(int depth=0;depth<3;depth++)check(second.finds.search(()->{}).anything(),"the deep cave, chamber "+depth);
        second.day+=Discoveries.REFILL_DAYS;
        Discoveries.Find washed=second.finds.search(()->{});
        check(washed.anything()&&!washed.piece()&&second.finds.pieceCount2()==1,"no cave piece before the first chest");
        second.expansion.findFlags|=Discoveries.DUG;
        second.day+=Discoveries.REFILL_DAYS;
        stand(second,Discoveries.doorstep(SITES[3]));
        Discoveries.Find cavePiece=second.finds.search(()->{});
        check(cavePiece.piece()&&cavePiece.map()==2&&second.finds.pieceCount2()==2,"the cave piece after the first chest");

        // No cross, and no digging, with a piece missing.
        stand(second,Discoveries.CROSS2_TILE);
        check(second.finds.kindAt(Discoveries.CROSS2_TILE)==Discoveries.NOTHING&&second.finds.action()==0,"no cross with two pieces");

        // The bottle letter carries the third piece: once read, the map is whole.
        // (Letter 11, the treasure letter with the drawing; letter 10 is the keeper's.)
        second.expansion.sea[SeaLife.LETTERS]|=1<<11;
        check(second.finds.pieceCount2()==3&&second.finds.mapComplete2()
            &&second.finds.kindAt(Discoveries.CROSS2_TILE)==Discoveries.CROSS,"the bottle piece completes the map");
        stand(second,Discoveries.CROSS2_TILE);
        check(second.storyAction()==Discoveries.DIG_ACTION,"dig the second cross");
        second.energy=5;
        check(!second.finds.search(()->{}).anything()&&!second.finds.dug2(),"too tired for the second chest");
        second.energy=100;
        Discoveries.Find chest2=second.finds.search(()->{});
        check(chest2.kind()==Discoveries.CROSS&&chest2.map()==2&&second.finds.dug2()
            &&second.inventory[ExpansionCatalog.TREASURE]==1&&second.inventory[13]>=6
            &&second.finds.action()==0&&second.finds.kindAt(Discoveries.CROSS2_TILE)==Discoveries.NOTHING,"the second chest");

        // In the save: layout 6 carries the second hunt, and nonsense is refused.
        // (The treasure letter's bit is cleared first, so the round trip below
        // counts only the two pieces that live in the Nova block itself.)
        second.expansion.sea[SeaLife.LETTERS]&=~(1<<11);
        check(second.expansion.encode().length==40+Homestead.FIELDS+SeaLife.FIELDS+Nova.FIELDS,"layout 6 is written");
        GameEngine back2=new GameEngine(data);back2.load(second.encodeSave());
        check(back2.finds.dug2()&&back2.finds.pieceCount2()==2
            &&Arrays.equals(back2.expansion.nova,second.expansion.nova),"the second hunt in the save");
        for(int[] bad:new int[][]{{Nova.PIECES2,8},{Nova.STASH2,4},{Nova.DUG2,2}}){
            int[] block=second.expansion.encode();block[40+Homestead.FIELDS+SeaLife.FIELDS+bad[0]]=bad[1];
            boolean refused=false;
            try{new ExpansionState().decode(block);}catch(IllegalArgumentException x){refused=true;}
            check(refused,"refused nova "+Arrays.toString(bad));
        }

        // A bottle marks the places one after the other, then it is the old message again.
        GameEngine bottle=new GameEngine(data);
        for(int i=0;i<10;i++)check(bottle.finds.tell()&&bottle.finds.marked().length==i+1,"bottle "+i);
        check(!bottle.finds.tell(),"nothing more to tell");

        // Everything he reads has an English twin.
        Texts.english=true;
        for(String text:new String[]{dark.text(),chest.title(),chest.text(),"Barlang","Rejtekhely","Kincs","Átkutatás","Ásás","Térképdarab: 3/6",
                "Megtaláltad a kapitány kincsét!","Összeállt a kincsestérkép! A kereszt a térképen mutatja, hol áss.",
                pieceStash.text(),cavePiece.text(),chest2.title(),chest2.text(),"Új térképdarab: 1/3",
                "Megtaláltad a második kincset!","Összeállt a második kincsestérkép! A kereszt mutatja, hol áss.",
                "Egymásra rakott kövek: valaki elrejtett itt valamit."})
            check(!Texts.t(text).matches(".*[áéíóöőúüű].*")&&!Texts.t(text).equals(text),"English: "+Texts.t(text));
        System.out.println("DiscoveryChecks OK "+checks);
    }
}
