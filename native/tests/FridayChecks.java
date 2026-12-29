package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Friday's story from the first footprint to the great fire: its rules, its save, and that no path is closed. */
public final class FridayChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;
    private static final Set<String> told=new LinkedHashSet<>();
    private static void stand(GameEngine e,int tile){e.x=tile%180+.5f;e.y=tile/180+.5f;e.energy=100;}
    private static void run(GameEngine e,float seconds){for(float t=0;t<seconds;t+=.05f){e.food=e.water=e.health=100;e.update(.05f,0,0);if(!e.notice.isEmpty())told.add(e.notice);}}
    private static BitSet onFoot(GameEngine e,int start){
        BitSet seen=new BitSet();ArrayDeque<Integer> way=new ArrayDeque<>();
        seen.set(start);way.add(start);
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
    private interface Act{String now(GameEngine.SaveCommit save)throws IOException;}
    /** A save that fails must leave no trace; then the same thing for good. */
    private static void both(GameEngine e,Act act)throws IOException {
        byte[] before=e.encodeSave();
        boolean failed=false;
        try{act.now(()->{throw new IOException("full");});}catch(IOException x){failed=true;}
        check(failed&&Arrays.equals(before,e.encodeSave()),"a failed save changes nothing: "+e.notice);
        String text=act.now(()->{});
        told.add(text);
        check(!Arrays.equals(before,e.encodeSave()),"done: "+text);
        GameEngine back=new GameEngine(data);
        back.load(e.encodeSave());
        check(Arrays.equals(back.encodeSave(),e.encodeSave())&&Arrays.equals(back.expansion.home,e.expansion.home),"in the save: "+text);
    }
    private static void idle(GameEngine e,Act act)throws IOException {
        byte[] before=e.encodeSave();
        told.add(act.now(()->{throw new IOException("must not save");}));
        check(Arrays.equals(before,e.encodeSave()),"nothing happens");
    }
    private static void give(GameEngine e,int[] cost){for(int i=0;i<cost.length;i+=2)e.inventory[cost[i]]+=cost[i+1];}
    private static void button(GameEngine e,int action,String label){
        check(e.storyAction()==action&&e.storyActionLabel().equals(label),label+", not "+e.storyActionLabel());
        told.add(label);
    }
    private static boolean shows(GameEngine e,String place){return e.homestead.places().contains(place);}

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        story();crowded();saves();texts();
        System.out.println("FridayChecks OK "+checks);
    }

    private static void story()throws Exception{
        GameEngine e=new GameEngine(data);
        Friday f=e.homestead.friday;
        e.expansion.weatherOverride=0;
        int start=(int)e.y*180+(int)e.x;
        BitSet walk=onFoot(e,start);
        e.day=Friday.FIRST_DAY-1;run(e,2);
        check(f.step()==Friday.NONE&&!shows(e,"[5,"),"not before the fourth day");
        e.day=Friday.FIRST_DAY;run(e,30);
        int shore=f.shore(),camp=f.camp();
        check(f.step()==Friday.TRACKS&&shore==163*180+23&&camp==158*180+36,"begun at "+shore+", "+camp);
        check(told.stream().anyMatch(t->t.contains("lábnyom")||t.contains("footprints")),"told of the tracks");
        check(shows(e,"[4,"+shore+",0,0]")&&shows(e,"[5,"+camp+",0,0]")&&!shows(e,"[6,"),"tracks and a hearth "+e.homestead.places());
        check(walk.get(shore)&&walk.get(camp),"both on foot");

        stand(e,shore);button(e,Friday.LOOK,"Lábnyomok");
        both(e,f::look);
        check(f.step()==Friday.TRAIL&&e.storyAction()==0,"he knows the way");
        stand(e,camp+1);button(e,Friday.HEARTH,"Idegen tűzhely");
        for(int item:Friday.GIFTS)e.inventory[item]=0;
        idle(e,f::leaveGift);
        e.inventory[28]=2;both(e,f::leaveGift);
        check(e.inventory[28]==1&&f.step()==Friday.WAITING&&shows(e,"[5,"+camp+",1,0]")&&e.storyAction()==0,"the gift is there");

        // By his own fire at night, but not on the same day.
        int fire=145*180+27;
        e.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        stand(e,fire+1);
        e.hour=22;run(e,2);
        check(f.tile()<0,"not the same night");
        e.day++;e.hour=12;run(e,1);
        check(f.tile()<0,"not by day");
        e.hour=22;run(e,14);
        int guest=f.tile();
        check(guest>=0&&walk.get(guest)&&shows(e,"[6,"+guest+",0,1]"),"he came");
        check(told.stream().anyMatch(t->t.contains("fényének szélén")||t.contains("firelight")),"told of the guest");
        idle(e,f::greet);
        check(Arrays.equals(new GameEngine(data).encodeSave(),new GameEngine(data).encodeSave()),"steady");
        e.hour=5.9f;run(e,1);check(f.tile()<0,"gone in the morning");
        e.hour=22;run(e,1);guest=f.tile();
        check(guest>=0,"and back the next night");
        stand(e,guest);button(e,Friday.TALK,"Megszólítás");
        both(e,f::greet);
        check(f.friend()&&f.tile()==camp+1&&shows(e,"[6,"+(camp+1)+",1,1]")&&shows(e,"[5,"+camp+",2,0]"),"he lives in his camp "+e.homestead.places());

        // The hut.
        e.hour=10;stand(e,camp+2);button(e,Friday.TALK,"Péntek");
        for(int i=0;i<Friday.HUT_COST.length;i+=2)e.inventory[Friday.HUT_COST[i]]=0;
        idle(e,f::buildHut);idle(e,s->f.ask(Friday.WOOD,s));idle(e,f::shareMeal);
        give(e,Friday.HUT_COST);
        stand(e,camp-180);idle(e,f::buildHut);
        stand(e,camp+2);both(e,f::buildHut);
        check(f.helps()&&!e.passable(camp%180,camp/180-1)&&!e.passable(camp%180,camp/180),"the hut stands");
        check(e.inventory[Friday.HUT_COST[0]]==0,"paid");
        closesNothing(e,walk,start);

        // One thing a day.
        for(int work=Friday.FISHING;work<=Friday.FRUIT;work++){
            int w=work,item=Friday.BRINGS[work][0],had=e.inventory[item];
            both(e,s->f.ask(w,s));
            idle(e,s->f.ask(Friday.WOOD,s));idle(e,f::take);
            check(!f.done(),"not yet");
            e.day++;run(e,1);
            check(f.done(),"the next day");
            both(e,f::take);
            check(e.inventory[item]==had+Friday.BRINGS[work][1]&&f.work()==0,"brought "+item);
            idle(e,f::take);
        }
        // A carving for his own gathering, the first one at once and then once a week.
        check(!f.tradeReady(),"nothing carved, nothing to trade");
        e.inventory[ExpansionCatalog.CARVED_BIRD]=e.inventory[ExpansionCatalog.CARVED_GOAT]=1;
        int herbs=e.inventory[ExpansionCatalog.HERB];
        check(e.day<30&&f.tradeReady(),"he looks at the carvings");
        both(e,f::tradeCarving);
        check(e.inventory[ExpansionCatalog.CARVED_BIRD]==0&&e.inventory[ExpansionCatalog.HERB]==herbs+2&&!f.tradeReady(),"herbs for the bird");
        idle(e,f::tradeCarving);
        e.expansion.nova[Nova.TRADE_DAY]-=7;
        check(e.expansion.nova[Nova.TRADE_DAY]<=0||f.tradeReady(),"a week later");
        e.expansion.nova[Nova.TRADE_DAY]=0;e.inventory[ExpansionCatalog.CARVED_GOAT]=0;
        idle(e,s->f.ask(Friday.WATERING,s));
        watering(e);

        // The meal.
        for(int item:Friday.MEAL)e.inventory[item]=0;
        e.inventory[40]=1;idle(e,f::shareMeal);
        e.inventory[56]=3;e.food=50;both(e,f::shareMeal);
        check(f.step()==Friday.SHARED&&e.inventory[40]==0&&e.inventory[56]==2,"eaten");

        // The great fire.
        give(e,Friday.BONFIRE_COST);
        e.hour=12;run(e,1);
        check(f.tile()==camp+1,"by day in the camp");
        stand(e,shore+1);button(e,Friday.LIGHT,"Közös máglya");idle(e,f::light);
        e.hour=22;run(e,1);
        check(f.tile()==shore+1,"at night on the shore");
        stand(e,shore);check(e.storyAction()==Friday.TALK,"he can be spoken to");idle(e,f::light);
        stand(e,shore-181);button(e,Friday.LIGHT,"Közös máglya");
        both(e,f::light);
        check(f.step()==Friday.BONFIRE&&f.tile()==camp+1&&shows(e,"[7,"+shore+",1,0]"),"it burns "+e.homestead.places());
        check(e.exposure.byFire(),"and warms");
        e.hour=12;check(shows(e,"[7,"+shore+",0,0]"),"burnt down by day");
        closesNothing(e,walk,start);
        stand(e,camp+2);both(e,s->f.ask(Friday.WOOD,s));
        // On another island there is none of it.
        check(e.homestead.covers(camp)&&e.homestead.covers(shore+181),"nothing is built there");
    }
    private static void closesNothing(GameEngine e,BitSet before,int start){
        BitSet lost=(BitSet)before.clone();
        lost.andNot(onFoot(e,start));
        for(int t=lost.nextSetBit(0);t>=0;t=lost.nextSetBit(t+1))if(e.objectAt(t)<0)check(e.homestead.friday.blocks(t),"still on foot: "+t%180+","+t/180);
    }
    private static void watering(GameEngine e)throws Exception{
        Friday f=e.homestead.friday;
        int[] home=e.expansion.home;
        home[Homestead.GARDEN_TILE]=145*180+30+1;home[Homestead.BED]=1;home[Homestead.BED+1]=2;
        both(e,s->f.ask(Friday.WATERING,s));
        e.hour=3.99f;e.day++;run(e,.6f);
        check(e.homestead.stage(0)==1&&e.homestead.stage(1)==1&&f.work()==0,"watered");
        e.hour=3.99f;e.day++;run(e,.6f);
        check(e.homestead.stage(0)==1,"once");
        for(int i=0;i<Homestead.BEDS;i++)home[Homestead.BED+i]=0;
        home[Homestead.GARDEN_TILE]=0;e.hour=10;
    }

    /** An old island where he built on the very places. */
    private static void crowded()throws Exception{
        GameEngine e=new GameEngine(data);
        BitSet walk=onFoot(e,(int)e.y*180+(int)e.x);
        for(int tile:new int[]{163*180+23,158*180+36})for(int y=-3;y<=3;y+=2)for(int x=-3;x<=3;x+=2)
            if(e.passable((tile+x)%180,tile/180+y)&&e.objectAt(tile+x+y*180)<0)e.objects[tile+x+y*180]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        byte[] world=e.objects.clone();
        e.day=40;run(e,1);
        Friday f=e.homestead.friday;
        check(f.step()==Friday.TRACKS&&f.shore()!=163*180+23&&f.camp()!=158*180+36,"other places");
        check(walk.get(f.shore())&&walk.get(f.camp())&&Math.abs(f.shore()%180-f.camp()%180)+Math.abs(f.shore()/180-f.camp()/180)>5,"on foot and apart");
        for(int t:new int[]{f.shore(),f.camp()})for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++)check(world[t+x+y*180]==0,"free ground");
    }

    private static void saves(){
        int[] good=new int[Homestead.FIELDS];
        good[Friday.STEP]=5;good[Friday.DAY]=9;good[Friday.CAMP]=158*180+37;good[Friday.SHORE]=163*180+24;good[Friday.WORK]=2;
        check(Homestead.valid(good,0)&&Homestead.valid(new int[Homestead.FIELDS],0),"good");
        int[][] bad={{Friday.STEP,8},{Friday.STEP,-1},{Friday.STEP,0},{Friday.STEP,4},{Friday.CAMP,0},{Friday.CAMP,99_999},{Friday.SHORE,1},{Friday.WORK,5},{Friday.DAY,-1}};
        for(int[] b:bad){int[] f=good.clone();f[b[0]]=b[1];check(!Homestead.valid(f,0),"refused "+Arrays.toString(b));}
        check(new GameEngine(data).expansion.isDefault(),"a new game has none of it");
    }
    private static void texts(){
        boolean english=Texts.english;
        Texts.english=true;
        for(String text:told)if(text!=null&&!text.isEmpty())check(!Texts.t(text).matches(".*[őűáéíóöúüŐŰÁÉÍÓÖÚÜ].*"),"English: "+Texts.t(text));
        Texts.english=english;
    }
}
