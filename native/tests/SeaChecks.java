package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** The living sea, Friday's canoe, the furnished hut and the daily challenge: rules, saves, and that no path is closed. */
public final class SeaChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;
    private static final Set<String> told=new LinkedHashSet<>();
    private static void stand(GameEngine e,int tile){e.x=tile%180+.5f;e.y=tile/180+.5f;e.energy=100;}
    private static void run(GameEngine e,float seconds){for(float t=0;t<seconds;t+=.05f){e.food=e.water=e.health=100;e.update(.05f,0,0);if(!e.notice.isEmpty())told.add(e.notice);}}
    /** The clock stands still at this hour while the game goes on. */
    private static void hold(GameEngine e,int day,float hour,float seconds){for(float t=0;t<seconds;t+=.05f){e.day=day;e.hour=hour;run(e,.05f);}}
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
        check(Arrays.equals(back.encodeSave(),e.encodeSave())&&Arrays.equals(back.expansion.sea,e.expansion.sea),"in the save: "+text);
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
    private static GameEngine game(){GameEngine e=new GameEngine(data);e.expansion.weatherOverride=0;return e;}

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        turtle();bottles();letters();company();canoe();hut();bed();room();tent();challenge();saves();texts();
        System.out.println("SeaChecks OK "+checks);
    }

    private static void turtle()throws Exception{
        GameEngine e=game();
        SeaLife s=e.homestead.sea;
        hold(e,1,22,3);check(s.turtle()<0,"not on the first night");
        hold(e,3,12,3);check(s.turtle()<0,"not by day");
        hold(e,3,22,30);
        int t=s.turtle();
        check(t>=0&&shows(e,"[8,"+t+",")&&e.passable(t%180,t/180),"ashore");
        check(told.stream().anyMatch(x->x.contains(Texts.t("Valami nagy és lassú mozog a parton"))),"told of her");
        stand(e,t+1);button(e,SeaLife.WATCH,"Teknős");
        both(e,s::watch);
        check(s.nest()==t&&s.turtle()<0&&shows(e,"[9,"+t+",0,"),"a nest");
        hold(e,3,23,2);hold(e,5,22,2);check(s.turtle()<0,"one nest at a time");
        hold(e,9,2,1);check(!s.hatching(),"not before dawn");
        hold(e,9,5,2);check(s.hatching()&&shows(e,"[9,"+t+",1,")&&(e.expansion.sea[SeaLife.SEEN]&SeaLife.HATCHED)!=0,"they hatch");
        hold(e,9,9,2);check(s.nest()<0&&!shows(e,"[9,"),"and are gone");
        GameEngine missed=game();
        missed.expansion.sea[SeaLife.NEST]=t+1;missed.expansion.sea[SeaLife.NEST_DAY]=3;
        hold(missed,20,12,1);check(missed.homestead.sea.nest()<0,"an old nest is cleared");
    }
    private static void bottles()throws Exception{
        GameEngine e=game();
        SeaLife s=e.homestead.sea;
        hold(e,3,10,2);check(s.bottle()<0,"not yet");
        Set<Integer> places=new HashSet<>();
        for(int n=0,day=4;n<SeaLife.LETTERS_TEXT.length;n++,day+=3){
            hold(e,day,10,4);
            int b=s.bottle();
            check(b>=0&&shows(e,"[10,"+b+","),"bottle "+n);places.add(b);
            int known=Integer.bitCount(e.expansion.placesKnown);
            stand(e,b);button(e,SeaLife.READ,"Palackposta");
            both(e,s::open);
            check(s.letters()==n+1&&s.bottle()<0,"read "+n);
            check(Integer.bitCount(e.expansion.placesKnown)-known==(n==2||n==5||n==8||n==11?1:0),"a drawing with some "+n);
            hold(e,day+1,10,1);check(s.bottle()<0,"not every day");
        }
        hold(e,80,10,2);check(s.bottle()<0&&s.next()<0,"fourteen letters");
        idle(e,s::open);
    }
    /** The second wave of bottles: fourteen letters, each translated, and the treasure letter carries a drawing. */
    private static void letters()throws Exception{
        check(SeaLife.LETTERS_TEXT.length==14,"fourteen letters, not "+SeaLife.LETTERS_TEXT.length);
        boolean english=Texts.english;
        Texts.english=true;
        for(int i=0;i<SeaLife.LETTERS_TEXT.length;i++){
            String letter=SeaLife.LETTERS_TEXT[i];
            check(Texts.has(letter),"a translation for letter "+i);
            check(!Texts.t(letter).equals(letter)&&!Texts.t(letter).matches(".*[őűáéíóöúüŐŰÁÉÍÓÖÚÜ].*"),"letter "+i+" in English");
        }
        Texts.english=english;
        java.lang.reflect.Field maps=SeaLife.class.getDeclaredField("MAPS");maps.setAccessible(true);
        int withMaps=maps.getInt(null);
        check(withMaps==(1<<2|1<<5|1<<8|1<<11),"the drawings ride with letters 2, 5, 8 and 11");
        check((withMaps>>11&1)==1,"the treasure letter (11) carries a drawing");
    }
    private static void company()throws Exception{
        GameEngine e=game();
        SeaLife s=e.homestead.sea;
        int sea=-1;
        for(int t=20*180;t<160*180&&sea<0;t++){
            boolean deep=t%180>8&&t%180<170;
            for(int y=-4;deep&&y<=4;y++)for(int x=-4;x<=4;x++)deep&=e.waterTile(t%180+x,t/180+y)&&e.objectAt(t+x+y*180)<0;
            if(deep)sea=t;
        }
        hold(e,3,10,60);check(s.company()==0&&s.shown==0,"nobody on land");
        java.lang.reflect.Field afloat=GameEngine.class.getDeclaredField("afloat");afloat.setAccessible(true);afloat.set(e,true);
        stand(e,sea);
        hold(e,3,10,5);check(s.company()==0,"not at once");
        e.energy=50;hold(e,3,10,8);
        check(s.company()==SeaLife.DOLPHINS&&s.shown>.5f&&e.energy>55,"dolphins cheer "+s.company()+" "+e.energy);
        StringBuilder json=new StringBuilder();e.homestead.company(json);check(json.toString().equals(",\"sea\":1"),"for the 3D view");
        float tired=e.energy;hold(e,3,10,150);check(e.energy<=tired,"once a day");
        e.expansion.weatherOverride=WeatherSystem.STORM;hold(e,3,10,3);check(s.company()!=SeaLife.DOLPHINS,"not in a storm");
        e.expansion.weatherOverride=0;
        boolean fin=false;for(int i=0;i<50;i++){hold(e,3,21,2);fin|=s.company()==SeaLife.FIN;check(s.company()!=SeaLife.DOLPHINS,"not at night");}
        check(fin&&e.health==100,"a fin that does no harm");
    }
    private static void canoe()throws Exception{
        GameEngine e=game();
        Canoe c=e.homestead.canoe;Friday f=e.homestead.friday;
        BitSet walk=onFoot(e,(int)e.y*180+(int)e.x);
        hold(e,4,10,2);
        e.expansion.home[Friday.STEP]=Friday.SHARED;check(!c.asks(),"not before the fire");
        idle(e,c::ask);
        e.expansion.home[Friday.STEP]=Friday.BONFIRE;
        stand(e,f.camp()+1);check(c.asks(),"he asks");
        both(e,c::ask);
        int oar=c.oar(),hull=c.hull();
        check(walk.get(oar)&&walk.get(hull)&&shows(e,"[11,"+oar+",0,0]")&&!shows(e,"[12,"),"on foot "+walk.get(oar)+oar%180+","+oar/180+" "+walk.get(hull)+hull%180+","+hull/180);
        for(int t:new int[]{oar,hull}){
            boolean near=false;for(int y=-6;y<=6;y++)for(int x=-6;x<=6;x++)near|=e.waterTile(t%180+x,t/180+y);
            check(near,"by the water "+t%180+","+t/180);
        }
        idle(e,c::look);
        stand(e,oar+1);button(e,Canoe.LOOK,"Törött evező");both(e,c::look);
        check(!shows(e,"[11,")&&shows(e,"[12,"+hull+",0,")&&!e.passable(hull%180,hull/180),"the canoe");
        stand(e,hull+1);button(e,Canoe.BOAT,"Kenu");both(e,c::find);
        BitSet after=onFoot(e,(int)e.y*180+(int)e.x);
        BitSet lost=(BitSet)walk.clone();lost.andNot(after);
        check(lost.cardinality()<8,"no way is closed "+lost.cardinality());
        idle(e,c::mend);
        give(e,Canoe.COST);both(e,c::mend);
        check(shows(e,"[12,"+hull+",1,")&&e.inventory[37]==0,"mended");
        idle(e,c::sail);
        e.day++;e.hour=23;idle(e,c::sail);
        e.hour=10;int fish=e.inventory[40]+e.inventory[56];both(e,c::sail);
        check(e.inventory[40]+e.inventory[56]==fish+2&&c.step()==Canoe.SAILED,"two fish");
        idle(e,c::sail);e.day++;both(e,c::sail);
        float alone=e.homestead.ease();
        both(e,save->c.ride(true,save));
        java.lang.reflect.Field afloat=GameEngine.class.getDeclaredField("afloat");afloat.setAccessible(true);afloat.set(e,true);
        StringBuilder json=new StringBuilder();e.homestead.company(json);
        check(c.rides()&&f.tile()<0&&json.toString().equals(",\"mate\":1")&&e.homestead.ease()==alone/2,"he rides along");
        afloat.set(e,false);check(!c.rides()&&f.tile()>=0,"and is back");
        both(e,save->c.decide(Canoe.LEAVES,save));check(c.leaves()&&!c.stays()&&c.aboard(),"comes along");
        both(e,save->c.decide(Canoe.STAYS,save));check(c.stays()&&!c.leaves()&&c.aboard(),"stays");
        both(e,save->c.ride(false,save));check(c.stays()&&!c.aboard(),"both kept");
    }
    private static void walk(GameEngine e,float dx,float dy,float seconds){
        HutRoom r=e.homestead.room;
        for(float t=0;t<seconds;t+=.02f){e.food=e.water=e.health=100;e.update(.02f,0,0);r.tick(.02f,dx,dy);if(!e.notice.isEmpty())told.add(e.notice);}
    }
    private static String told(HutRoom r){StringBuilder json=new StringBuilder();r.write(json);return json.toString();}
    private static void room()throws Exception{
        GameEngine e=game();
        HutRoom r=e.homestead.room;
        int at=(int)e.y*180+(int)e.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&e.passable(t%180,t/180)&&e.objectAt(t)<0)place=t;
        r.go();walk(e,0,0,1);check(!r.inside(),"no hut, no room");
        e.objects[place]=(byte)(Exposure.HUT+1);hold(e,2,10,1);
        float x=e.x,y=e.y;
        r.go();check(!r.inside()&&r.busy(),"first it gets dark");
        walk(e,0,0,1);check(r.inside()&&r.shade()==0,"inside");
        byte[] saved=e.encodeSave();
        // The free places never wall anything in, and every wall holds.
        for(int i=0;i<Hut.COUNT;i++){give(e,Hut.COSTS[i]);e.homestead.hut.furnish(i,()->{});}
        for(int i=0;i<Hut.COUNT;i++)check(r.fits(i,r.place(i)),"stands well: "+Hut.NAMES[i]);
        Random random=new Random(7);
        int moved=0,refused=0;
        for(int go=0;go<400;go++){
            double way=random.nextInt(8)*Math.PI/4;
            // The door leads out, so he turns back before it.
            for(int step=0;step<10&&!(r.y>4.3);step++)walk(e,(float)Math.cos(way),(float)Math.sin(way),.1f);
            for(int step=0;step<20&&r.y>4.3;step++)walk(e,0,-1,.1f);
            check(r.inside()&&e.x==x&&e.y==y,"he stays in the room "+r.x+" "+r.y);
            check(r.x>=.2&&r.x<=6.8&&r.y>=.2&&r.y<=4.8,"within the walls");
            int thing=r.beside();
            if(thing<0)continue;
            int was=r.place(thing);
            r.lift(thing);if(random.nextBoolean())r.turn();
            if(r.place(thing)==was)r.letGo();
            else if(r.fits()){both(e,r::putDown);moved++;check(r.held()<0&&r.fits(thing,r.place(thing)),"put down");}
            else{idle(e,r::putDown);refused++;r.letGo();}
        }
        check(moved>40&&refused>20,"moved "+moved+", refused "+refused);
        StringBuilder json=new StringBuilder();r.write(json);
        check(json.toString().startsWith(",\"room\":{\"tile\":"+place+",\"things\":[[0,"),"for the 3D view: "+json);
        GameEngine back=new GameEngine(data);back.load(e.encodeSave());
        check(!back.homestead.room.inside()&&back.x==x,"a saved game goes on outside");
        for(int i=0;i<Hut.COUNT;i++)check(back.homestead.room.place(i)==r.place(i),"where it was");
        back.load(saved);check(back.homestead.hut.count()==0,"the older save");
        r.go();walk(e,0,0,1);check(!r.inside()&&e.x==x&&e.y==y,"out again");
        r.go();walk(e,0,0,1);check(r.inside(),"in again");
        // The hanging lantern: burning at night as ever, until he puts it out.
        Hut hut=e.homestead.hut;float then=e.hour;
        r.x=r.place(HutRoom.LAMP)/4%HutRoom.WIDE+.5f;r.y=Math.min(4.4f,r.place(HutRoom.LAMP)/4/HutRoom.WIDE+.9f);
        e.hour=12;check(!r.lit()&&!r.atLamp(),"not by day");
        e.hour=23;check(r.lit()&&r.atLamp()&&told(r).contains("\"lit\":1"),"it burns");
        r.turnLamp();check(!r.lit()&&r.atLamp()&&told(r).contains("\"lit\":0"),"out");
        check(hut.count()==Hut.COUNT&&hut.things()==Hut.ALL,"still there");
        StringBuilder seen=new StringBuilder();hut.places(seen);check(seen.toString().contains("[13,"+hut.tile()+",63,2]"),"and seen from outside: "+seen);
        GameEngine dark=new GameEngine(data);dark.load(e.encodeSave());check(dark.homestead.hut.lampOut()&&dark.homestead.hut.count()==Hut.COUNT,"saved");
        r.turnLamp();check(r.lit(),"lit again");
        r.x=.3f;r.y=.3f;r.turnLamp();check(r.lit(),"out of his reach");
        // The windows are closed with the door, in the evening from there too, and stay so.
        r.x=3.5f;r.y=4.4f;e.hour=12;check(!r.atShutters(),"not at the door by day");
        e.hour=20;check(r.atShutters()&&!told(r).contains("shutters"),"toward the night");
        r.turnShutters();check(r.shutters()&&r.shut()&&told(r).contains(",\"shut\":1,\"shutters\":1"),"all closed");
        r.swing();check(r.shutters()&&!r.shut(),"the door by itself");
        seen.setLength(0);hut.places(seen);check(seen.toString().contains(",63,1]"),"and seen from outside: "+seen);
        check(hut.count()==Hut.COUNT,"not a thing of his");
        e.hour=12;check(r.atShutters()&&r.lit(),"behind them the lantern burns by day");
        dark.load(e.encodeSave());check(dark.homestead.hut.closed()&&!dark.homestead.hut.lampOut(),"saved");
        check(!dark.homestead.tent.closed()&&!dark.homestead.room.shut(),"but the door");
        r.x=2.5f;r.y=1.2f;check(r.atShutters(),"at a window");
        r.turnShutters();check(!r.shutters()&&!r.shut()&&!r.lit(),"open");
        e.hour=then;
        // The door closes from the inside, and only for as long as he is in there.
        byte[] ajar=e.encodeSave();
        r.x=3.5f;r.y=1.5f;r.swing();check(!r.shut(),"too far from the door");
        r.y=4.4f;check(!told(r).contains("shut"),"it stands open");
        r.swing();check(r.shut()&&told(r).contains(",\"shut\":1"),"closed");
        check(Arrays.equals(ajar,e.encodeSave()),"nothing of it is saved");
        r.swing();check(!r.shut(),"open again");
        r.swing();walk(e,0,-1,.2f);check(r.shut()&&r.inside(),"closed behind him");
        r.y=4.4f;r.go();check(!r.shut(),"going out opens it");walk(e,0,0,1);check(!r.inside(),"out");
        r.go();walk(e,0,0,1);check(r.inside()&&!r.shut(),"open when he comes in");
        r.y=4.4f;r.swing();walk(e,0,1,1);check(!r.inside()&&!r.shut(),"he pushes it open");
        r.go();walk(e,0,0,1);
        walk(e,0,1,1);check(!r.inside(),"he walks out of the door");
        r.go();walk(e,0,0,1);e.objects[place]=0;walk(e,0,0,2);check(!r.inside()||e.homestead.hut.tile()<0,"nothing keeps him in a hut that is gone");
        // Friday looks in on every other evening.
        GameEngine f=game();HutRoom q=f.homestead.room;
        f.day=6;f.hour=18;check(q.guest()<0,"not before they are friends");
        f.expansion.home[Friday.STEP]=Friday.HOUSED;check(q.guest()>=0,"a guest");
        f.day=7;check(q.guest()<0,"not every day");f.day=6;f.hour=12;check(q.guest()<0,"in the evening");
    }
    private static void tent()throws Exception{
        GameEngine e=game();
        HutRoom r=e.homestead.room;Hut h=e.homestead.tent;
        int at=(int)e.y*180+(int)e.x;List<Integer> free=new ArrayList<>();
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(e.passable(t%180,t/180)&&e.objectAt(t)<0)free.add(t);
        int place=free.get(0);
        idle(e,save->h.furnish(0,save));
        e.objects[place]=(byte)(GameEngine.TENT_ITEM+1);hold(e,2,10,1);button(e,Hut.ENTER,"Belépés");
        check(e.restMinutes(place)==3,"on the bare ground");
        r.go();walk(e,0,0,1);check(r.inside()&&r.tent()&&r.guest()<0&&!r.atChest(),"in the tent");
        idle(e,save->h.furnish(HutRoom.TABLE,save));
        for(int i=0;i<Hut.COUNT;i++)if(h.takes(i)){int thing=i;give(e,h.cost(i));both(e,save->h.furnish(thing,save));check(r.fits(i,r.place(i)),"stands well "+i);}
        check(h.count()==h.most()&&e.homestead.hut.count()==0&&e.homestead.ease()==1,"the tent alone");
        check(e.restMinutes(place)==2,"a sleeping bag");
        Random random=new Random(3);
        int moved=0;
        for(int go=0;go<300;go++){
            double way=random.nextInt(8)*Math.PI/4;
            for(int step=0;step<6&&!(r.y>3.3);step++)walk(e,(float)Math.cos(way),(float)Math.sin(way),.1f);
            for(int step=0;step<20&&r.y>3.3;step++)walk(e,0,-1,.1f);
            check(r.inside()&&r.x>=.2&&r.x<=2.8&&r.y>=.2&&r.y<=3.8,"within the canvas "+r.x+" "+r.y);
            int thing=r.beside();
            if(thing<0)continue;
            int was=r.place(thing);
            r.lift(thing);if(random.nextBoolean())r.turn();
            if(r.place(thing)==was)r.letGo();
            else if(r.fits()){both(e,r::putDown);moved++;}
            else{idle(e,r::putDown);r.letGo();}
        }
        check(moved>10,"moved "+moved);
        StringBuilder json=new StringBuilder();r.write(json);check(json.toString().contains("\"tent\":1,\"things\":[[0,"),"for the 3D view "+json);
        int bag=r.place(HutRoom.BED);
        walk(e,0,-1,.1f);r.go();walk(e,0,0,1);check(!r.inside(),"out");
        // Taken down and put up elsewhere, beside a hut of its own.
        e.objects[place]=0;hold(e,2,10,1);check(h.action()==0,"packed");
        e.objects[place]=(byte)(Exposure.HUT+1);hold(e,2,10,1);r.go();walk(e,0,0,1);
        check(r.inside()&&!r.tent()&&r.wide()==HutRoom.WIDE,"the hut is a room of its own");
        r.go();walk(e,0,0,1);e.objects[place]=(byte)(GameEngine.TENT_ITEM+1);hold(e,2,10,1);r.go();walk(e,0,0,1);
        check(r.inside()&&r.tent()&&r.place(HutRoom.BED)==bag&&h.count()==3,"all came along");
        // Of two tents the one beside him.
        GameEngine two=game();
        two.objects[60*180+90]=(byte)(GameEngine.TENT_ITEM+1);two.objects[place]=(byte)(GameEngine.TENT_ITEM+1);
        hold(two,2,10,1);check(two.homestead.tent.tile()==place,"the near one");
    }
    /** The bed of the ordinary recipe goes into the hut as well. */
    private static void bed()throws Exception{
        GameEngine e=game();HutRoom r=e.homestead.room;Hut h=e.homestead.hut;
        int at=(int)e.y*180+(int)e.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&e.passable(t%180,t/180)&&e.objectAt(t)<0)place=t;
        e.objects[place]=(byte)(Exposure.HUT+1);hold(e,2,10,1);
        r.go();walk(e,0,0,1);check(r.inside()&&e.restMinutes(place)==3,"in a hut without a bed");
        int bed=GameEngine.DOUBLE_BED_ITEM;
        idle(e,save->h.bring(bed,save));
        e.inventory[bed]=2;e.inventory[16]=1;
        idle(e,save->h.bring(16,save));
        both(e,save->h.bring(bed,save));
        check(e.inventory[bed]==1&&h.has(HutRoom.BED)&&h.count()==1&&r.fits(HutRoom.BED,r.place(HutRoom.BED))&&e.restMinutes(place)==1&&e.expansion.bigBed==1,"the large bed stands");
        idle(e,save->h.bring(bed,save));
        // So does the woven rug.
        idle(e,save->h.bring(Hut.CARPET,save));
        e.inventory[Hut.CARPET]=2;float weary=h.ease();
        both(e,save->h.bring(Hut.CARPET,save));
        check(e.inventory[Hut.CARPET]==1&&h.has(HutRoom.RUG)&&h.count()==2&&h.ease()<weary&&r.fits(HutRoom.RUG,r.place(HutRoom.RUG)),"the rug lies");
        idle(e,save->h.bring(Hut.CARPET,save));
        GameEngine back=new GameEngine(data);back.load(e.encodeSave());
        check(back.restMinutes(place)==1&&back.homestead.hut.has(HutRoom.RUG),"both are saved");
        // One of the ordinary size, and a bed of before: two minutes.
        back.expansion.bigBed=0;check(back.restMinutes(place)==2,"a small bed");
    }
    private static void hut()throws Exception{
        GameEngine e=game();
        Hut h=e.homestead.hut;
        hold(e,2,10,1);idle(e,save->h.furnish(0,save));
        int at=(int)e.y*180+(int)e.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&e.passable(t%180,t/180)&&e.objectAt(t)<0)place=t;
        e.objects[place]=(byte)(Exposure.HUT+1);
        hold(e,2,10,1);button(e,Hut.ENTER,"Belépés");
        check(h.ease()==1&&shows(e,"[13,"+place+",0,0]"),"bare, on trodden ground");
        check(e.restMinutes(place)==3,"no bed yet");
        for(int i=0;i<Hut.COUNT;i++){
            int thing=i;
            Arrays.fill(e.inventory,0);
            idle(e,save->h.furnish(thing,save));
            give(e,Hut.COSTS[i]);both(e,save->h.furnish(thing,save));
            for(int item=0;item<e.inventory.length;item++)check(e.inventory[item]==0,"all used");
            check(h.has(i)&&h.count()==i+1,"in its place");
        }
        idle(e,save->h.furnish(0,save));
        check(e.restMinutes(place)==2&&e.campPreview(place).contains("2 "),"a bed of his own, from outside too");
        check(Math.abs(h.ease()-.82f)<.001&&shows(e,"[13,"+place+",63,0]"),"home");
        e.objects[place]=0;hold(e,2,10,1);check(h.ease()==1&&e.storyAction()!=Hut.ENTER,"without the hut");
    }
    private static void challenge()throws Exception{
        boolean[] seen=new boolean[Challenge.COUNT+1];
        GameEngine e=game();
        Challenge c=e.homestead.challenge;
        e.expansion.guide=FirstDay.OFF;
        hold(e,1,10,2);check(c.kind()==0,"not on the first day");
        int won=0;
        for(int day=2;day<60;day++){
            e.inventory[3]=1;
            hold(e,day,3,1);check(c.kind()==0,"asleep");
            hold(e,day,9,1);
            int kind=c.kind();
            check(kind>0&&c.progress()==0,"a new one on day "+day);seen[kind]=true;
            if(day%7==0){hold(e,day,20.5f,1);check(c.kind()==0&&c.done()==won,"over at eight");continue;}
            int event=switch(kind){case Challenge.CRAFT->QuestManager.EV_CRAFT;case Challenge.EAT->QuestManager.EV_EAT;case Challenge.PLAY->QuestManager.EV_MINIGAME;default->QuestManager.EV_PICKUP;};
            int item=switch(kind){case Challenge.SHELLS->67;case Challenge.FRUIT->24;default->8;};
            if(kind==Challenge.WALK)e.expansion.addDistance(200);
            else for(int i=0;i<c.goal();i++){check(c.kind()==kind,"not before");e.recordQuestEvent(event,item);}
            int[] bag=e.inventory.clone(),present=Challenge.present(won+1);
            hold(e,day,10,1);won++;
            check(c.kind()==0&&c.done()==won&&c.wonToday(),"won "+kind);
            for(int i=0;i<present.length;i+=2)check(e.inventory[present[i]]==bag[present[i]]+present[i+1],"the present");
            hold(e,day,12,1);check(c.kind()==0,"one a day");
            GameEngine back=new GameEngine(data);back.load(e.encodeSave());check(Arrays.equals(back.expansion.sea,e.expansion.sea),"kept");
        }
        for(int i=1;i<seen.length;i++)check(seen[i],"kind "+i+" comes");
        for(String name:Challenge.NAMES)told.add(name);
    }
    private static void saves(){
        check(new GameEngine(data).expansion.isDefault(),"a new game has none of it");
        ExpansionState s=new ExpansionState();
        s.home[Homestead.TRUST]=1;check(s.encode().length==56&&s.encode()[0]==4,"layout 4 as before");
        s.sea[Hut.THINGS]=5;int[] block=s.encode();
        check(block.length==88&&block[0]==5,"layout 5");
        ExpansionState t=new ExpansionState();t.decode(block);check(Arrays.equals(t.encode(),block),"there and back");
        int[][] bad={{SeaLife.SEEN,16},{SeaLife.NEST,40_000},{SeaLife.NEST_DAY,2},{SeaLife.LETTERS,16384},{Canoe.STEP,6},{Canoe.STEP,1},{Canoe.PLAN,1},{Hut.THINGS,256},{Hut.TENT_THINGS,64|2},{Challenge.KIND,9},{Challenge.PROGRESS,1},{Hut.TENT_THINGS,2},{Hut.TENT_THINGS+1,49},{Hut.TENT_THINGS+1,(3*3)*4+1},{HutRoom.PLACES,141},{HutRoom.PLACES,(4*7)*4+1},{Washed.AT,180*180+1},{Washed.KIND,Washed.LOOT.length},{Washed.KIND,-1},{SeaLife.BOTTLE,-1}};
        for(int[] b:bad){
            int[] f=block.clone();f[56+b[0]]=b[1];
            boolean refused=false;
            try{new ExpansionState().decode(f);}catch(IllegalArgumentException x){refused=true;}
            check(refused,"refused "+Arrays.toString(b));
        }
    }
    private static void texts(){
        for(String[] list:new String[][]{SeaLife.LETTERS_TEXT,Hut.NAMES,{"Hálózsák","Fonott láda"},Achievements.NAMES,Achievements.HINTS})told.addAll(Arrays.asList(list));
        boolean english=Texts.english;
        Texts.english=true;
        for(String text:told)if(text!=null&&!text.isEmpty())check(!Texts.t(text).matches(".*[őűáéíóöúüŐŰÁÉÍÓÖÚÜ].*"),"English: "+Texts.t(text));
        Texts.english=english;
    }
}
