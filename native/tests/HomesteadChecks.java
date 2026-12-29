package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** The parrot, the goat pen, the garden and the medals: their rules, their save, and that old saves stay as they were. */
public final class HomesteadChecks {
    private static int checks;
    /** Everything a recipe asks for has a hint, in both languages, and the nearest is the nearest. */
    private static void hints()throws Exception{
        GameEngine e=new GameEngine(data);boolean before=Texts.english;
        for(boolean english:new boolean[]{false,true}){
            Texts.english=english;
            for(GameData.Recipe r:data.recipes){
                for(int[][] part:new int[][][]{r.ingredients,r.tools})for(int[] pair:part)
                    check(Hints.of(e,pair[0]).length()>8,"no hint for "+data.items[pair[0]].name);
                if(r.context>=0)check(Hints.of(e,r.context).length()>8,"no hint for the place "+data.items[r.context].name);
            }
            for(int[] page:Hints.PAGES)for(int item:page)check(Hints.of(e,item).length()>8,"no hint for "+data.items[item].name);
        }
        Texts.english=false;
        int rock=(int)e.y*180+(int)e.x+2;byte was=e.objects[rock];e.objects[rock]=22;
        check(Hints.nearest(e,21)==rock&&Hints.of(e,21).contains("Puskaporral"),"the nearest boulder");
        e.objects[rock]=was;
        for(int i=0;i<e.objects.length;i++)if(e.objects[i]==14)e.objects[i]=0;
        check(Hints.nearest(e,13)<0&&Hints.of(e,13).contains("hajnalban"),"none left "+Hints.of(e,13));
        Texts.english=before;
    }
    /** A rainbow stands in the sky for a while after the rain, by day, and needs nothing saved. */
    private static void rainbow()throws Exception{
        GameEngine e=new GameEngine(data);SkySigns sky=e.homestead.sky;
        e.day=3;e.hour=11.5f;e.expansion.weatherOverride=WeatherSystem.RAIN;
        run(e,2);check(sky.rainbow(e)==0,"not in the rain");
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        run(e,1);float early=sky.rainbow(e);run(e,3);
        check(early<1&&sky.rainbow(e)==1,"it comes in seconds: "+early);
        StringBuilder json=new StringBuilder();sky.write(json,e);check(json.toString().equals(",\"rainbow\":1.0"),"for the 3D view "+json);
        e.expansion.weatherOverride=WeatherSystem.CLOUDY;check(sky.rainbow(e)<1&&sky.rainbow(e)>.5f,"fainter under clouds");
        e.expansion.weatherOverride=WeatherSystem.FOG;check(sky.rainbow(e)==0,"not in fog");
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        run(e,(SkySigns.GONE+.2f)*18);check(sky.rainbow(e)==0,"gone after a while");
        json.setLength(0);sky.write(json,e);check(json.length()==0,"and then nothing is told");
        // From the schedule, the same after loading; and never at night.
        int seen=0,days=60;
        for(int day=2;day<days;day++)for(float hour=.5f;hour<24;hour+=1){
            GameEngine f=new GameEngine(data);f.day=day;f.hour=hour;f.homestead.sky.look(f);
            float bow=f.homestead.sky.rainbow(f);
            if(bow>0){
                check(hour>6&&hour<18,"by day");seen++;
                int before=WeatherSystem.scheduled(day,WeatherSystem.blockOf(hour)-1);
                check(before==WeatherSystem.RAIN||before==WeatherSystem.STORM,"after rain");
            }
        }
        System.out.println("Rainbow: "+seen+" of "+(days-2)*24+" hours");
        check(seen>20&&seen<200,"now and then: "+seen);
    }
    /** On some clear nights a star falls, for a second, at the same time however often the game is loaded. */
    private static void stars()throws Exception{
        int nights=0,all=0;
        for(int night=1;night<=400;night++){
            double was=-1;int many=0;
            for(int i=0;i<3;i++){
                double at=SkySigns.star(night,i);
                if(at<0)continue;
                double hour=at-night*24.0;
                check(hour>=20.5&&hour<27.5&&at>was+.3,"in the dark, one after the other: "+hour);
                was=at;many++;
            }
            if(many>0)nights++;all+=many;
        }
        System.out.println("Shooting stars: "+all+" on "+nights+" of 400 nights");
        check(nights>140&&nights<260&&all>nights,"on some nights: "+nights);
        GameEngine e=new GameEngine(data);SkySigns sky=e.homestead.sky;
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        int night=2;while(SkySigns.star(night,0)<0)night++;
        float hour=(float)(SkySigns.star(night,0)-night*24.0);
        e.day=night;e.hour=hour-.01f;check(sky.star(e)==-1,"not yet");
        float was=-1,side=0;int steps=0;
        for(int i=0;i<200;i++){
            e.hour=hour+i*.0005f;float t=sky.star(e);
            if(t<0){if(i>1)break;else continue;}
            check(t>was&&t<1,"on its way");was=t;steps++;
            check(side==0||side==sky.side(e),"to one side");side=sky.side(e);check(Math.abs(side)>=.35f&&Math.abs(side)<=1,"side "+side);
        }
        check(steps*.0005f*18>1&&steps*.0005f*18<1.3f,"for a second: "+steps*.0005f*18);
        e.hour=hour+SkySigns.FLIGHT/2;
        StringBuilder json=new StringBuilder();sky.write(json,e);check(json.toString().startsWith(",\"star\":[0.")&&json.toString().endsWith("]"),"for the 3D view "+json);
        for(int weather:new int[]{WeatherSystem.CLOUDY,WeatherSystem.RAIN,WeatherSystem.STORM,WeatherSystem.FOG}){e.expansion.weatherOverride=weather;check(sky.star(e)==-1,"only in a clear sky");}
        e.expansion.weatherOverride=WeatherSystem.SUNNY;e.hour=12;json.setLength(0);sky.write(json,e);check(json.length()==0,"nothing by day");
    }
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;
    private static final Set<String> told=new LinkedHashSet<>();
    private static void stand(GameEngine e,int tile){e.x=tile%180+.5f;e.y=tile/180+.5f;e.energy=100;}
    private static void run(GameEngine e,float seconds){for(float t=0;t<seconds;t+=.05f){e.food=e.water=e.health=100;e.update(.05f,0,0);if(!e.notice.isEmpty())told.add(e.notice);}}
    private static String hear(String text){told.add(text);return text;}
    /** Sleeps until after the next four o'clock with a sky that is given. */
    private static void night(GameEngine e,int sky){
        e.expansion.weatherOverride=sky;
        e.hour=3.99f;e.day++;
        run(e,.6f);
    }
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
    private static String both(GameEngine e,Act act)throws IOException {
        byte[] before=e.encodeSave();
        boolean failed=false;
        try{act.now(()->{throw new IOException("full");});}catch(IOException x){failed=true;}
        check(failed&&Arrays.equals(before,e.encodeSave()),"a failed save changes nothing");
        String text=hear(act.now(()->{}));
        check(!Arrays.equals(before,e.encodeSave()),"done: "+text);
        GameEngine back=new GameEngine(data);
        back.load(e.encodeSave());
        check(Arrays.equals(back.encodeSave(),e.encodeSave())&&Arrays.equals(back.expansion.home,e.expansion.home),"in the save: "+text);
        return text;
    }
    private static void idle(GameEngine e,Act act)throws IOException {
        byte[] before=e.encodeSave();
        hear(act.now(()->{throw new IOException("must not save");}));
        check(Arrays.equals(before,e.encodeSave()),"nothing happens");
    }
    private static void give(GameEngine e,int[] cost){for(int i=0;i<cost.length;i+=2)e.inventory[cost[i]]+=cost[i+1];}

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        hints();rainbow();stars();parrot();pen();cheese();garden();medals();saves();texts();
        System.out.println("HomesteadChecks OK "+checks);
    }

    private static void parrot()throws Exception{
        GameEngine e=new GameEngine(data);
        Homestead h=e.homestead;
        int perch=Homestead.PERCH_TILE;
        check(onFoot(e,(int)e.y*180+(int)e.x).get(perch)&&e.objectAt(perch)<0&&!IslandTrail.reservedForTrail(perch%180,perch/180),"the perch is on foot from the wreck");
        check(e.expansion.isDefault()&&h.places().equals("[[1,"+perch+",0,0]]"),"a new island: "+h.places());
        stand(e,perch+2);e.expansion.weatherOverride=0;run(e,14);
        check(e.notice.contains("papagáj"),"noticed: "+e.notice);
        stand(e,perch);
        check(e.storyAction()==Homestead.FEED&&hear(e.storyActionLabel()).equals("Papagáj etetése"),"the button");
        for(int item:Homestead.FRUIT)e.inventory[item]=0;
        idle(e,h::feed);
        e.inventory[28]=5;
        for(int day=1;day<=3;day++){
            both(e,h::feed);
            check(h.trust()==day&&e.inventory[28]==5-day,"trust "+day);
            if(day<3){idle(e,h::feed);e.day++;}
        }
        check(h.tame()&&e.storyAction()==0&&h.places().equals("[]"),"tame");
        StringBuilder json=new StringBuilder();h.parrot(json);
        check(json.toString().equals(",\"parrot\":0"),"calm "+json);
        // Every kind of danger, told once, with its direction.
        for(int animal:new int[]{42,43,48,49}){
            GameEngine f=new GameEngine(data);
            f.expansion.home[Homestead.TRUST]=3;f.expansion.weatherOverride=0;
            Arrays.fill(f.objects,(byte)0);
            stand(f,perch);run(f,14);
            int alarms=f.homestead.alarms;
            f.objects[perch+5]=(byte)(animal+1);f.say("");
            run(f,.6f);
            check(f.homestead.alarmed()&&f.homestead.alarms==alarms+1&&Math.abs(f.homestead.alarm())<.9,"warned of "+animal);
            check(told.stream().anyMatch(t->t.contains("rikolt")||t.contains("screeches")),"told");
            json=new StringBuilder();f.homestead.parrot(json);
            check(json.toString().startsWith(",\"parrot\":1,\"alarm\":"),"alarmed "+json);
            f.objects[perch+5]=0;for(int i=0;i<f.objects.length;i++)f.objects[i]=0;
            run(f,1);
            check(!f.homestead.alarmed(),"calm again");
        }
        e.expansion.weatherOverride=-1;
        boolean storm=false;
        for(int day=20;day<80&&!storm;day++)for(int block=0;block<4&&!storm;block++){
            e.day=day;e.hour=block*6+1;
            if(e.weather()==WeatherSystem.STORM||e.forecastWeather()!=WeatherSystem.STORM)continue;
            storm=true;
            for(int i=0;i<e.objects.length;i++)if(GameEngine.animalThreat(e.objects[i]-1)!=null)e.objects[i]=0;
            run(e,40);
            check(told.contains("A papagáj nyugtalan: vihar közeleg.")||told.contains("The parrot is restless: a storm is coming."),"the storm is told");
        }
        check(storm,"there was a storm to come");
    }

    private static int clearing(GameEngine e,boolean pen){
        // The first ground on foot where it can be built.
        BitSet walk=onFoot(e,(int)e.y*180+(int)e.x);
        for(int t=walk.nextSetBit(0);t>=0;t=walk.nextSetBit(t+1)){stand(e,t);if(e.homestead.site(pen)>=0)return t;}
        throw new AssertionError("no room");
    }
    private static void pen()throws Exception{
        GameEngine e=new GameEngine(data);
        Homestead h=e.homestead;
        int start=(int)e.y*180+(int)e.x,places=0;
        BitSet before=onFoot(e,start);
        // Wherever it may stand, it closes no path.
        for(int t=before.nextSetBit(0);t>=0;t=before.nextSetBit(t+97)){
            stand(e,t);
            int site=h.site(true);
            if(site<0)continue;
            places++;
            e.expansion.home[Homestead.PEN_TILE]=site+1;
            BitSet now=onFoot(e,start);
            for(int y=0;y<2;y++)for(int x=0;x<3;x++)check(!now.get(site+y*180+x),"the fence stands");
            check(now.cardinality()==before.cardinality()-6&&e.passable((int)e.x,(int)e.y),"every other tile is still on foot");
            e.expansion.home[Homestead.PEN_TILE]=0;
        }
        check(places>10,"room for it in many places: "+places);
        stand(e,start);clearing(e,true);
        idle(e,s->h.build(true,s));
        give(e,Homestead.PEN_COST);
        both(e,s->h.build(true,s));
        for(int i=0;i<Homestead.PEN_COST.length;i+=2)check(e.inventory[Homestead.PEN_COST[i]]==0,"paid");
        idle(e,s->h.build(true,s));
        int pen=h.pen();
        check(h.places().contains("[2,"+pen+",0,0]"),"seen "+h.places());
        for(int site:e.buildingSites())check(!h.covers(site),"nothing is built into it");
        // Goats, by the rope.
        stand(e,pen+180*2+1);
        check(e.storyAction()==Homestead.PEN&&hear(e.storyActionLabel()).equals("Karám"),"at the fence");
        for(int goats=1;goats<=3;goats++){
            stand(e,start);e.objects[start+1]=(byte)(Homestead.GOAT+1);
            check(e.storyAction()!=Homestead.CATCH,"not without a rope");
            e.inventory[Homestead.ROPE]=1;
            check(e.storyAction()==Homestead.CATCH&&!hear(e.storyActionLabel()).isEmpty(),"catch");
            both(e,h::catchGoat);
            check(h.goats()==goats&&e.objects[start+1]==0&&e.inventory[Homestead.ROPE]==0,"goat "+goats);
        }
        e.objects[start+1]=(byte)(Homestead.GOAT+1);e.inventory[Homestead.ROPE]=1;
        check(e.storyAction()!=Homestead.CATCH,"it is full");
        e.objects[start+1]=0;e.inventory[Homestead.ROPE]=0;
        stand(e,pen+180*2+1);e.food=20;e.water=20;
        check(e.storyAction()==Homestead.MILK&&!hear(e.storyActionLabel()).isEmpty(),"milk");
        both(e,h::milk);
        check(e.food==44&&e.water==62&&h.milked()&&e.storyAction()==Homestead.PEN,"drunk "+e.food+" "+e.water);
        idle(e,h::milk);
        e.day++;check(e.storyAction()==Homestead.MILK,"again the next day");
        both(e,s->h.remove(true,s));
        int wild=0;for(int y=0;y<2;y++)for(int x=0;x<3;x++)if(e.objectAt(pen+y*180+x)==Homestead.GOAT)wild++;
        check(wild==3&&h.pen()<0&&h.goats()==0&&e.inventory[8]==8&&e.inventory[Homestead.ROPE]==2,"taken down");
        idle(e,s->h.remove(true,s));
    }

    private static void cheese()throws Exception{
        // A save without the second-wave block loads as it was, and the cheese rides in layout 6.
        ExpansionState old=new ExpansionState();
        check(old.encode().length==21&&old.encode()[0]==1,"an old save has no nova block");
        ExpansionState wave=new ExpansionState();
        wave.nova[Nova.CHEESE_DAY]=5;wave.nova[Nova.CHEESE_GOATS]=2;
        int[] block=wave.encode();
        check(block[0]==6,"layout 6 once a cheese is on its way");
        ExpansionState back=new ExpansionState();back.decode(block);
        check(back.nova[Nova.CHEESE_DAY]==5&&back.nova[Nova.CHEESE_GOATS]==2,"the cheese is in the save");
        back.decode(old.encode());
        check(back.nova[Nova.CHEESE_DAY]==0&&back.nova[Nova.CHEESE_GOATS]==0,"an old save clears the cheese");

        GameEngine e=new GameEngine(data);
        Homestead h=e.homestead;
        int start=(int)e.y*180+(int)e.x;
        stand(e,start);clearing(e,true);
        give(e,Homestead.PEN_COST);
        both(e,s->h.build(true,s));
        int pen=h.pen();
        idle(e,h::setCheese);idle(e,h::takeCheese);
        for(int goats=1;goats<=2;goats++){
            stand(e,start);e.objects[start+1]=(byte)(Homestead.GOAT+1);e.inventory[Homestead.ROPE]=1;
            both(e,h::catchGoat);
            check(h.goats()==goats,"goat "+goats);
        }
        stand(e,pen+180*2+1);
        idle(e,h::setCheese);
        check(e.storyAction()==Homestead.MILK,"milk first");
        both(e,h::milk);
        both(e,h::setCheese);
        check(h.cheeseRipening()&&h.cheeseDay()==e.day&&e.expansion.nova[Nova.CHEESE_GOATS]==2,"set to ripen");
        check(e.storyAction()==Homestead.PEN,"the pen while it ripens");
        idle(e,h::setCheese);
        idle(e,h::takeCheese);
        e.day++;
        idle(e,h::takeCheese);
        check(e.storyAction()!=Homestead.CHEESE,"not ripe the next day");
        e.day++;
        check(e.storyAction()==Homestead.CHEESE&&hear(e.storyActionLabel()).equals("Sajt kivétele"),"ripe on the second day");
        both(e,h::takeCheese);
        check(e.inventory[ExpansionCatalog.GOAT_CHEESE]==2,"one cheese for every goat");
        check(!h.cheeseRipening()&&e.expansion.nova[Nova.CHEESE_GOATS]==0,"taken out");
        idle(e,h::takeCheese);
        // A second round, and a full satchel refuses it whole.
        both(e,h::milk);
        both(e,h::setCheese);
        e.day+=2;
        e.inventory[ExpansionCatalog.GOAT_CHEESE]=GameEngine.MAX_ITEM_AMOUNT;
        idle(e,h::takeCheese);
        e.inventory[ExpansionCatalog.GOAT_CHEESE]=GameEngine.MAX_ITEM_AMOUNT-2;
        both(e,h::takeCheese);
        check(e.inventory[ExpansionCatalog.GOAT_CHEESE]==GameEngine.MAX_ITEM_AMOUNT,"up to the brim, not over it");
    }

    private static void garden()throws Exception{
        GameEngine e=new GameEngine(data);
        Homestead h=e.homestead;
        clearing(e,false);
        give(e,Homestead.GARDEN_COST);
        both(e,s->h.build(false,s));
        idle(e,s->h.build(false,s));
        int garden=h.garden();
        for(int i=0;i<3;i++)check(e.passable(garden%180+i,garden/180)&&h.covers(garden+i),"beds can be walked on");
        stand(e,garden+1);
        check(e.storyAction()==Homestead.GARDEN&&hear(e.storyActionLabel()).equals("Veteményes"),"the button");
        idle(e,s->h.sow(0,1,s));idle(e,h::water);idle(e,h::harvest);
        for(int crop=1;crop<=4;crop++)e.inventory[Homestead.CROPS[crop]]=1;
        both(e,s->h.sow(0,1,s));both(e,s->h.sow(1,3,s));both(e,s->h.sow(2,4,s));
        idle(e,s->h.sow(0,2,s));
        check(e.inventory[26]==0&&e.inventory[27]==1&&h.thirsty(),"sown");
        night(e,0);
        check(h.stage(0)==0,"nothing grows without water");
        for(int dry:new int[]{WeatherSystem.CLOUDY,WeatherSystem.FOG,WeatherSystem.HEAT}){
            e.expansion.weatherOverride=dry;e.hour=10;run(e,.6f);
            night(e,dry);
            check(h.stage(0)==0&&!h.wet(0)&&h.thirsty(),"no rain, no water: "+WeatherSystem.NAMES[dry]);
        }
        idle(e,h::water);
        e.inventory[Homestead.RAINWATER]=1;
        both(e,h::water);
        check(!h.thirsty()&&h.wet(0)&&h.places().contains(",1,4]"),"wet "+h.places());
        night(e,0);
        check(h.stage(0)==1&&h.stage(2)==1&&!h.wet(0),"one step");
        e.expansion.weatherOverride=WeatherSystem.RAIN;e.hour=10;run(e,.6f);
        check(h.wet(1)&&!h.thirsty(),"the rain waters it");
        night(e,0);night(e,WeatherSystem.STORM);
        check(h.stage(1)==3&&h.ripe(),"ripe after three wet nights");
        for(int i=0;i<14;i++)run(e,1);
        check(told.contains("Beérett a termés a veteményesben."),"told");
        night(e,WeatherSystem.RAIN);check(h.stage(1)==3,"it waits for him");
        stand(e,garden+1);
        both(e,h::harvest);
        check(e.inventory[26]==4&&e.inventory[98]==4&&e.inventory[120]==4&&!h.ripe()&&h.crop(0)==0,"harvest");
        both(e,s->h.sow(0,2,s));
        both(e,s->h.remove(false,s));
        check(h.garden()<0&&h.crop(0)==0&&!h.places().contains("[3,"),"cleared");
    }

    private static void medals()throws Exception{
        GameEngine e=new GameEngine(data);
        run(e,6);
        check(e.homestead.medals.earned()==0&&e.expansion.home[Homestead.MEDALS]==0,"a new island has no medals: "+e.homestead.medals.earned());
        e.inventory[GameEngine.RAFT_ITEM]=1;run(e,14);
        check(e.homestead.medals.earned()==1<<3&&told.contains("Új eredmény: Az első tutaj"),"the first raft");
        e.inventory[GameEngine.RAFT_ITEM]=0;run(e,5);
        check(e.homestead.medals.earned(3),"it stays earned");
        // An older save gets everything at once, with one message.
        GameEngine old=new GameEngine(data);
        old.day=31;old.objects[(int)old.y*180+(int)old.x+1]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        old.expansion.distanceHundredths=600_000;old.expansion.caves=255;old.expansion.areasVisited=15;
        old.expansion.craftedUnique[0]=0x3ffffffL<<30;
        old.say("");run(old,45);
        Achievements m=old.homestead.medals;
        for(int medal:new int[]{1,3,5,8,9,10,11,15})check(m.earned(medal),"earned "+Achievements.NAMES[medal]);
        check(!m.earned(12)&&!m.earned(13)&&!m.earned(14)&&!m.earned(7),"not these");
        check(told.contains("Eddigi eredményeid a naplóban: "+m.count()+"/"+Achievements.COUNT),"one message");
        int before=m.count();
        old.expansion.home[Homestead.TRUST]=3;old.expansion.endgameFlags|=ExpansionState.END_LIGHTHOUSE|ExpansionState.SAILING_RAFT;old.expansion.findFlags|=Discoveries.DUG;
        old.expansion.home[Homestead.FLAGS]|=Homestead.HARVESTED;old.expansion.home[Homestead.PEN_TILE]=20*180+21;old.expansion.home[Homestead.GOATS]=1;
        old.inventory[40]=1;old.inventory[GameEngine.TENT_ITEM]=1;
        run(old,5);
        check(m.count()==16&&before<16,"all of them: "+m.count());
    }

    private static void saves()throws Exception{
        ExpansionState plain=new ExpansionState();
        check(plain.encode().length==21,"nothing new, the old block");
        plain.arrows=1;check(plain.encode().length==40&&plain.encode()[0]==3,"layout 3 as before");
        ExpansionState state=new ExpansionState();
        state.home[Homestead.TRUST]=2;state.home[Homestead.GARDEN_TILE]=20*180+21;state.home[Homestead.BED]=1|2<<3|32;state.arrows=2;
        int[] block=state.encode();
        check(block.length==56&&block[0]==4,"layout 4");
        ExpansionState back=new ExpansionState();back.decode(block);
        check(Arrays.equals(back.encode(),block)&&back.arrows==2,"read back");
        back.decode(plain.encode());
        check(back.home[Homestead.TRUST]==0,"an older save clears it");
        for(int[] bad:new int[][]{{40,4},{41,-1},{42,179},{43,1},{43,4},{45,0},{46,64},{46,5},{46,8},{49,1<<Achievements.COUNT},{50,4},{51,1},{55,1},{36,6}}){
            int[] broken=block.clone();broken[bad[0]]=bad[1];
            boolean refused=false;
            try{new ExpansionState().decode(broken);}catch(IllegalArgumentException x){refused=true;}
            check(refused,"refused "+Arrays.toString(bad));
        }
        int[] shorter=Arrays.copyOf(block,40);
        boolean refused=false;
        try{new ExpansionState().decode(shorter);}catch(IllegalArgumentException x){refused=true;}
        check(refused,"a cut block");
    }

    private static void texts(){
        told.addAll(List.of(Achievements.NAMES));told.addAll(List.of(Achievements.HINTS));
        Texts.english=true;
        for(String text:told){
            String english=Texts.t(text);
            check(!english.matches("(?s).*[áéíóöőúüűÁÉÍÓÖŐÚÜŰ].*"),"English: "+text+" -> "+english);
        }
    }
}
