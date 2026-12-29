package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** The mixer and the rules of what is heard, without a phone. */
public final class SoundChecks {
    private static int checks;
    private static void check(boolean ok,String what){
        checks++;if(!ok)throw new AssertionError(what);
    }
    /** Writes down what the scene asks for. */
    private static final class Ears implements SoundScene.Out {
        final List<String> heard=new ArrayList<>();
        final List<Float> gains=new ArrayList<>(); // beside `heard`
        final Map<String,Float> loops=new HashMap<>();
        final Set<String> pieces=new LinkedHashSet<>();
        float loudest;
        @Override public void play(String name,float gain,float pan,float rate,float delay){
            check(gain>=0&&gain<=1.6f&&Math.abs(pan)<=1.01f&&rate>.4f&&rate<1.7f&&delay>=0,name+" "+gain+" "+pan+" "+rate);
            heard.add(name);gains.add(gain);
        }
        @Override public void loop(String name,float level,float pan){
            check(level>=0&&level<=1.4f&&Math.abs(pan)<=1,name+" "+level+" "+pan);
            loops.put(name,level);
        }
        @Override public void music(String piece){if(piece!=null)pieces.add(piece);}
        int count(String name){int n=0;for(String h:heard)if(h.equals(name))n++;return n;}
        boolean any(String start){for(String h:heard)if(h.startsWith(start))return true;return false;}
        float of(String loop){return loops.getOrDefault(loop,0f);}
    }
    private static final float DT=.025f;
    private static final SoundScene.Place WORLD=SoundScene.Place.WORLD,PANEL=SoundScene.Place.PANEL;

    private static void listen(SoundScene scene,GameEngine e,SoundScene.Place place,float seconds){
        for(float t=0;t<seconds;t+=DT)scene.frame(e,place,0,DT);
    }

    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));
        Path sounds=Path.of(args[0]).resolveSibling("sound");
        mixer();
        scenes(data);
        walls(data);
        files(data,sounds);
        System.out.println("Sound checks passed: "+checks);
    }

    private static SoundMix.Clip tone(int frames,int channels,int size){
        short[] pcm=new short[frames*channels];
        for(int i=0;i<frames;i++)for(int c=0;c<channels;c++)pcm[i*channels+c]=(short)(size*Math.sin(i*.09));
        return new SoundMix.Clip(pcm,channels);
    }
    private static double[] loudness(SoundMix mix,int blocks){
        short[] out=new short[SoundMix.BLOCK*4];
        double left=0,right=0;
        for(int b=0;b<blocks;b++){
            mix.render(out);
            for(int i=0;i<out.length;i+=2){left+=out[i]*(double)out[i];right+=out[i+1]*(double)out[i+1];}
        }
        double n=blocks*out.length/2.;
        return new double[]{Math.sqrt(left/n),Math.sqrt(right/n)};
    }

    private static void mixer(){
        SoundMix mix=new SoundMix();
        check(loudness(mix,4)[0]==0,"an empty mixer is silent");
        SoundMix.Clip tone=tone(SoundMix.RATE,1,Math.round(8000/SoundMix.LOUD));
        mix.play(tone,1,0,1,0);
        double[] middle=loudness(mix,20);
        check(Math.abs(middle[0]-middle[1])<2&&middle[0]>5000&&middle[0]<6200,"centre: "+middle[0]);
        loudness(mix,60);
        check(mix.voices()==0,"a finished voice is gone");
        mix.play(tone,1,-1,1,0);
        double[] left=loudness(mix,20);
        check(left[0]>7000&&left[1]<20,"left only");
        mix.silence();
        mix.play(tone,1,0,1,.5f);
        check(loudness(mix,20)[0]==0,"a delayed sound waits");
        check(loudness(mix,20)[0]>4000,"and then plays");
        mix.silence();
        for(int i=0;i<60;i++)mix.play(tone,1,0,1,0);
        check(mix.voices()<=20,"voices are limited");
        double[] many=loudness(mix,10);
        check(many[0]<32768,"many voices stay inside the range");
        check(SoundMix.limit(500000)<=32767&&SoundMix.limit(-500000)>=-32768&&SoundMix.limit(12000)==12000,"limiter");
        mix.silence();
        // A loop fades in, never jumps at its seam, and fades out.
        SoundMix.Clip flat=new SoundMix.Clip(new short[SoundMix.RATE*4],2);
        Arrays.fill(flat.pcm(),(short)Math.round(10000/SoundMix.LOUD));
        mix.add("sea",flat);
        check(loudness(mix,10)[0]==0,"a loop starts silent");
        mix.loop("sea",.5f,0);
        double before=0;
        short[] out=new short[SoundMix.BLOCK*2];
        for(int b=0;b<1200;b++){
            mix.render(out);
            for(int i=0;i<out.length;i+=2){
                if(b>300)check(out[i]>4900&&out[i]<7200,"seam: "+out[i]);
                check(Math.abs(out[i]-before)<130,"no click: "+before+" "+out[i]);
                before=out[i];
            }
        }
        mix.dim(.4f);loudness(mix,300);
        check(Math.abs(mix.level("sea")-.2f)<.02f,"dimmed behind a panel");
        mix.dim(1);
        mix.volumes(1,0);
        check(loudness(mix,5)[0]==0,"surroundings can be switched off");
        mix.volumes(1,1);
        mix.loop("sea",0,0);
        mix.drop("sea");
        check(mix.has("sea"),"an audible loop is kept");
        loudness(mix,600);
        mix.drop("sea");
        check(!mix.has("sea"),"a silent loop can be dropped");
    }

    /** Empties a square around him and paints nothing: only the map itself remains. */
    private static void clear(GameEngine e){
        for(int dy=-10;dy<=10;dy++)for(int dx=-10;dx<=10;dx++){
            int x=(int)e.x+dx,y=(int)e.y+dy;
            if(x>=0&&y>=0&&x<180&&y<180)e.objects[y*180+x]=0;
        }
    }
    /** Under a roof the world outside is quieter: the rain on it, the fire and the beasts. */
    private static void walls(GameData data)throws Exception{
        GameEngine e=new GameEngine(data);
        e.hour=10;e.expansion.weatherOverride=WeatherSystem.RAIN;
        clear(e);
        int at=(int)e.y*180+(int)e.x,place=at+1;
        e.objects[place]=(byte)(Exposure.HUT+1);
        e.objects[at-1]=(byte)(16+1); // a campfire outside
        e.objects[at+180*3]=(byte)(48+1); // a snake close by
        Ears ears=new Ears();
        SoundScene scene=new SoundScene(ears,new Random(9));
        listen(scene,e,WORLD,30);
        float rain=ears.of("rain"),fire=ears.of("fire"),wind=ears.of("wind"),snake=loudest(ears,"snake");
        check(rain>.9f&&fire>.3f&&wind>.3f&&snake>0,"outside: "+rain+" "+fire+" "+wind+" "+snake);
        HutRoom room=e.homestead.room;
        for(int i=0;i<20;i++){e.health=e.food=e.water=100;e.update(.05f,0,0);} // the hut is found
        room.go();
        for(int i=0;i<40;i++)room.tick(DT,0,0);
        check(room.inside(),"in the hut");
        ears.heard.clear();ears.gains.clear();
        listen(scene,e,WORLD,30);
        check(ears.of("rain")<rain*.6f&&ears.of("rain")>rain*.4f,"the rain on the roof: "+ears.of("rain"));
        check(ears.of("fire")<fire*.4f&&ears.of("wind")<wind*.4f,"the fire and the wind stay outside");
        check(loudest(ears,"snake")<snake*.4f,"the beasts too");
        float open=ears.of("wind"),roof=ears.of("rain");
        room.y=4.4f;room.swing();listen(scene,e,WORLD,2);
        check(room.shut()&&ears.of("wind")<open*.8f&&ears.of("rain")==roof,"quieter with the door closed: "+ears.of("wind"));
        room.go();
        for(int i=0;i<80;i++)room.tick(DT,0,0);
        listen(scene,e,WORLD,2);
        check(!room.inside()&&ears.of("rain")==rain&&ears.of("fire")==fire,"out again, as before");
    }
    private static float loudest(Ears ears,String name){
        float most=0;
        for(int i=0;i<ears.heard.size();i++)if(ears.heard.get(i).equals(name))most=Math.max(most,ears.gains.get(i));
        return most;
    }

    private static void scenes(GameData data)throws Exception{
        GameEngine e=new GameEngine(data);
        e.hour=10;e.expansion.weatherOverride=WeatherSystem.SUNNY;
        Ears ears=new Ears();
        SoundScene scene=new SoundScene(ears,new Random(4));
        listen(scene,e,SoundScene.Place.TITLE,20);
        check(ears.pieces.equals(Set.of("theme"))&&ears.of("sea")>.5f&&ears.heard.isEmpty(),"title: theme and sea");

        // Standing still is not walking; walking gives a step for every stride on that ground.
        clear(e);
        listen(scene,e,WORLD,3);
        check(!ears.any("step_"),"no steps while he stands");
        ears.heard.clear();
        String ground=SoundScene.ground(e,(int)e.x,(int)e.y);
        float x0=e.x;
        float way=0;
        for(int i=0;i<400;i++){
            float move=2.8f*DT*(i/40%2==0?1:-1);
            e.x+=move;way+=Math.abs(move);
            scene.frame(e,WORLD,0,DT);
        }
        int steps=0;
        for(String h:ears.heard)if(h.startsWith("step_"))steps++;
        double expected=way/SoundScene.cycle(2.8f,0)*2;
        check(Math.abs(steps-expected)<4,"steps "+steps+" for "+expected);
        check(ears.any("step_"+ground),"on "+ground);
        e.x=x0;
        listen(scene,e,WORLD,.1f);
        ears.heard.clear();
        // A save, a landing or the tide puts him somewhere else: that is no walk.
        e.x+=30;scene.frame(e,WORLD,0,DT);
        check(!ears.any("step_"),"moved, not walked");
        e.x=x0;scene.frame(e,WORLD,0,DT);

        // The legs of the 3D view (gait.js: cycle and duty) and the ear take the same steps.
        check(Math.abs(SoundScene.cycle(1.4f,0)*2.56f-2.5490f)<.002&&Math.abs(SoundScene.duty(1.4f,0)-.5146f)<.002
            &&Math.abs(SoundScene.duty(3.4f,1)-.2563f)<.002,"cycle "+SoundScene.cycle(1.4f,0)*2.56f+" duty "+SoundScene.duty(1.4f,0)+" "+SoundScene.duty(3.4f,1));
        // Worn out he walks slowly: his steps are softer, lower, and one foot drags.
        float[] loud=new float[2];int[] heard=new int[2];
        for(int tired=0;tired<2;tired++){
            e.energy=tired==0?80:0;
            listen(scene,e,WORLD,.5f);ears.gains.clear();ears.heard.clear();
            for(int i=0;i<300;i++){e.x+=1.4f*DT*(i/60%2==0?1:-1);scene.frame(e,WORLD,0,DT);}
            for(int i=0;i<ears.heard.size();i++)if(ears.heard.get(i).startsWith("step_")){heard[tired]++;loud[tired]=Math.max(loud[tired],ears.gains.get(i));}
        }
        check(heard[1]>=2*heard[0]-2&&loud[1]<.85f*loud[0],"worn out: "+heard[0]+" and "+heard[1]+", "+loud[0]+" and "+loud[1]);
        e.energy=80;e.x=x0;listen(scene,e,WORLD,.5f);

        // Every ground of the island has recorded steps.
        Set<String> grounds=new TreeSet<>();
        for(int y=1;y<179;y+=2)for(int x=1;x<179;x+=2)if(e.passable(x,y))grounds.add(SoundScene.ground(e,x,y));
        check(grounds.containsAll(List.of("sand","grass","leaves")),"grounds "+grounds);
        // Along the sea he wades, a step inland he does not.
        float[] was={e.x,e.y};
        int waded=0,dry=0;
        for(int y=1;y<178;y++)for(int x=1;x<178;x++){
            if(!e.passable(x,y)||!SoundScene.ground(e,x,y).equals("sand")||!SoundScene.ground(e,x+1,y).equals("wade"))continue;
            e.x=x+.9f;e.y=y+.5f;
            if(SoundScene.awash(e))waded++;
            e.x=x+.5f;
            if(SoundScene.ground(e,x-1,y).equals("sand")&&SoundScene.ground(e,x,y-1).equals("sand")&&SoundScene.ground(e,x,y+1).equals("sand")
                &&SoundScene.ground(e,x-1,y-1).equals("sand")&&SoundScene.ground(e,x-1,y+1).equals("sand")&&e.mapTile(GameData.TERRAIN,x,y)!=4&&!SoundScene.awash(e))dry++;
        }
        check(waded>0&&dry>0,"wading at the edge of the sea "+waded+", dry in the middle of the tile "+dry);
        e.x=was[0];e.y=was[1];

        // Weather and time of day.
        listen(scene,e,WORLD,1);
        check(ears.of("rain")==0&&ears.of("downpour")==0&&ears.of("night")==0,"a dry morning");
        e.expansion.weatherOverride=WeatherSystem.RAIN;listen(scene,e,WORLD,1);
        check(ears.of("rain")>.8f&&ears.of("downpour")==0,"rain");
        ears.heard.clear();
        e.expansion.weatherOverride=WeatherSystem.STORM;listen(scene,e,WORLD,60);
        check(ears.of("downpour")>.8f&&ears.of("wind")>1&&ears.any("thunder_"),"storm");
        check(ears.count("thunder_far")+ears.count("thunder_near")<=8,"thunder has pauses");
        e.expansion.weatherOverride=WeatherSystem.SUNNY;e.hour=23;listen(scene,e,WORLD,1);
        check(ears.of("night")>.5f&&ears.of("meadow")<.05f&&ears.of("jungle")<.05f,"night");
        e.hour=10;
        // The sea is loudest on the shore and gone far inland.
        float shore=0,inland=9;
        float[] home={e.x,e.y};
        for(int y=6;y<174;y+=4)for(int x=6;x<174;x+=4)if(e.passable(x,y)){
            e.x=x+.5f;e.y=y+.5f;listen(scene,e,WORLD,.3f);
            shore=Math.max(shore,ears.of("sea"));inland=Math.min(inland,ears.of("sea"));
        }
        check(shore>.9f&&inland==0,"sea "+shore+" "+inland);
        e.x=home[0];e.y=home[1];

        // A jaguar beside the path is heard from the right side, then its attack.
        clear(e);ears.heard.clear();
        int jaguar=(int)e.y*180+(int)e.x+2;
        e.objects[jaguar]=43+1; // The map stores every item one higher.
        listen(scene,e,WORLD,9);
        check(ears.any("jaguar"),"the jaguar growls before it reaches him");
        ears.heard.clear();e.health-=18;scene.frame(e,WORLD,0,DT);
        check(ears.any("hurt")&&ears.any("jaguar"),"attack");
        e.objects[jaguar]=0;

        // Things he does; one tune at a time.
        ears.heard.clear();
        e.quests.record(QuestManager.EV_PICKUP,3);scene.frame(e,WORLD,0,DT);
        check(ears.heard.contains("pick_stone"),"a stone clinks: "+ears.heard);
        ears.heard.clear();
        e.quests.record(QuestManager.EV_CRAFT,5);e.quests.record(QuestManager.EV_DAILY,0);scene.frame(e,PANEL,0,DT);
        int tunes=0;for(String h:ears.heard)if(h.startsWith("jingle_"))tunes++;
        check(tunes==1&&ears.any("hammer"),"one tune: "+ears.heard);
        QuestManager.Snapshot undo=e.quests.snapshot();
        e.quests.record(QuestManager.EV_EAT,0);e.quests.restore(undo);
        ears.heard.clear();scene.frame(e,WORLD,0,DT);
        check(!ears.any("eat"),"an undone step stays silent");
        ears.heard.clear();scene.frame(e,PANEL,0,DT);scene.frame(e,WORLD,0,DT);
        check(ears.heard.containsAll(List.of("ui_open","ui_close")),"panels");

        // Music comes and goes; a storm and death have none.
        ears.pieces.clear();
        listen(scene,e,WORLD,400);
        check(!ears.pieces.isEmpty(),"music in the world");
        ears.heard.clear();e.health=0;listen(scene,e,SoundScene.Place.DEAD,2);
        check(ears.count("jingle_death")==1&&ears.count("hurt")==1,"death is heard once");
        // The other maps have all they need as well.
        GameEngine second=new GameEngine(data);
        ears.heard.clear();
        for(int weather=0;weather<6;weather++)for(int hour=0;hour<24;hour+=5){
            second.expansion.weatherOverride=weather;second.hour=hour;listen(scene,second,WORLD,.5f);
        }
        check(!ears.any("jingle_death"),"a new adventure begins quietly");
        check(ears.loops.keySet().equals(Set.of(SoundScene.LOOPS)),"loops "+ears.loops.keySet());
    }

    private static void files(GameData data,Path folder)throws Exception{
        Map<String,Integer> takes=new TreeMap<>();
        int end=0;
        for(String line:Files.readAllLines(folder.resolve("effects.txt"))){
            String[] part=line.split(" ");
            check(Integer.parseInt(part[1])>=end,"in order: "+line);
            end=Integer.parseInt(part[1])+Integer.parseInt(part[2]);
            takes.merge(part[0],1,Integer::sum);
        }
        check(end<SoundMix.RATE*240,"short sounds fit in memory: "+end/SoundMix.RATE+" s");
        for(String loop:SoundScene.LOOPS)check(Files.size(folder.resolve("loop_"+loop+".ogg"))>20000,loop);
        for(String piece:List.of("theme","morning","jungle","campfire"))check(Files.size(folder.resolve("music_"+piece+".ogg"))>100000,piece);
        Set<String> used=new TreeSet<>();
        GameEngine e=new GameEngine(data);
        for(int item=0;item<data.items.length;item++){
            used.add(SoundScene.gathering(e,item));used.add(SoundScene.making(item));
            if(SoundScene.voice(item)!=null)used.add(SoundScene.voice(item));
            if(GameEngine.animalThreat(item)!=null)check(SoundScene.voice(item)!=null,"voice of attacker "+item);
        }
        for(String name:used)check(takes.containsKey(name),"recorded: "+name);
        // Every literal name in the source exists, and nothing is shipped that is never played.
        String code="";
        Path source=Path.of("app/src/main/java/hu/crusoe/standalone");
        for(String file:List.of("SoundScene","SoundBoard","SoundSettings","Placement","GameActivity"))code+=Files.readString(source.resolve(file+".java"));
        var calls=java.util.regex.Pattern.compile("(?:play|work)\\(\"([a-z_]+)\"").matcher(code);
        while(calls.find())if(!calls.group(1).endsWith("_"))check(takes.containsKey(calls.group(1)),"played: "+calls.group(1));
        for(String name:takes.keySet())check(code.contains("\""+name+"\"")||name.startsWith("step_")||code.contains("\""+name.split("_")[0]+"\""),"unused sound: "+name);
        for(String ground:List.of("sand","grass","leaves","wood","stone","water","wade"))check(takes.getOrDefault("step_"+ground,0)>=4,"steps on "+ground);
    }
}
