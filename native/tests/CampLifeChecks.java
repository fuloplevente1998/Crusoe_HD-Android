package hu.crusoe.standalone;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;

/** The names of the animals and the story by the evening fire: once a day, saved, taken back with a failed save. */
public final class CampLifeChecks {
    private static GameData data;
    private static int checks;
    private static void check(boolean good,String what){checks++;if(!good)throw new AssertionError(what);}
    private static final int CSV13=0x43535643;

    private static GameEngine game(){
        GameEngine e=new GameEngine(data);
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        return e;
    }
    private static GameEngine reloaded(GameEngine e)throws IOException {
        byte[] saved=e.encodeSave();
        GameEngine back=new GameEngine(data);back.load(saved);
        byte[] again=back.encodeSave();
        check(Arrays.equals(again,saved),"the same again, but from byte "+Arrays.mismatch(again,saved)+" of "+saved.length+": "+back.exposure.burning());
        return back;
    }

    private static void names()throws Exception{
        GameEngine e=game();
        e.life.rename(CampLife.PARROT,"Rikkancs",()->{throw new IOException("must not save");});
        check(e.life.name(0).isEmpty()&&e.life.parrot().equals("A papagáj"),"a wild one has no name");
        e.expansion.home[Homestead.TRUST]=Homestead.TAME;
        e.expansion.home[Homestead.PEN_TILE]=100*180+50+1;e.expansion.home[Homestead.GOATS]=2;
        byte[] unnamed=e.encodeSave();
        check(ByteBuffer.wrap(unnamed).getInt()<CSV13,"no name, no new layout");
        try{e.life.rename(CampLife.PARROT,"Rikkancs",()->{throw new IOException("full");});check(false,"must throw");}
        catch(IOException expected){check(e.life.name(0).isEmpty()&&Arrays.equals(unnamed,e.encodeSave()),"taken back");}
        e.life.rename(CampLife.PARROT,"  Rikkancs\n úr  ",()->{});
        check(e.life.name(0).equals("Rikkancs úr"),"cleaned: "+e.life.name(0));
        e.life.rename(1,"Bözsi",()->{});
        e.life.rename(2,"Nagyon hosszú kecskenév",()->{});
        check(e.life.name(2).length()<=CampLife.LONGEST&&e.life.goats().startsWith("Bözsi, Nagyon"),"short enough: "+e.life.goats());
        e.life.rename(3,"Senki",()->{});
        check(e.life.name(3).isEmpty(),"there is no third");
        check(ByteBuffer.wrap(e.encodeSave()).getInt()==CSV13,"CSV13");
        GameEngine back=reloaded(e);
        check(back.life.name(0).equals("Rikkancs úr")&&back.life.name(1).equals("Bözsi")&&back.life.name(2).equals(e.life.name(2)),"saved");

        // Heard where they are spoken of.
        Arrays.fill(back.objects,(byte)0);
        back.x=60.5f;back.y=100.5f;
        for(int i=181;i<32219;i++)if(back.passable(i%180,i/180)&&back.passable(i%180+3,i/180)){back.x=i%180+.5f;back.y=i/180+.5f;break;}
        back.objects[(int)back.y*180+(int)back.x+3]=(byte)(42+1);
        for(int i=0;i<20&&!back.notice.contains("rikolt");i++)back.homestead.update(.6f);
        check(back.notice.startsWith("Rikkancs úr rikolt: "),"by its name: "+back.notice);

        GameEngine milk=reloaded(e);
        Arrays.fill(milk.objects,(byte)0);
        milk.hour=12;
        milk.x=51;milk.y=99.5f;
        if(milk.homestead.action()==Homestead.MILK)check(milk.homestead.milk(()->{}).equals("Friss kecsketejet ittál. ("+e.life.goats()+")"),milk.notice);
        else throw new AssertionError("not at the pen");

        // The pen is taken down: they run away, and the next ones have no name yet.
        GameEngine free=reloaded(e);
        byte[] before=free.encodeSave();
        try{free.homestead.remove(true,()->{throw new IOException("full");});check(false,"must throw");}
        catch(IOException expected){check(Arrays.equals(before,free.encodeSave())&&free.life.name(1).equals("Bözsi"),"names taken back too");}
        free.homestead.remove(true,()->{});
        check(free.life.goats().isEmpty(),"gone");
        free.expansion.home[Homestead.PEN_TILE]=100*180+50+1;free.expansion.home[Homestead.GOATS]=1;
        check(free.life.name(1).isEmpty()&&free.life.name(0).equals("Rikkancs úr"),"the parrot keeps its name");
        free.life.rename(0,"",()->{});
        check(ByteBuffer.wrap(free.encodeSave()).getInt()<CSV13,"without names the older layout");
    }

    private static void damaged()throws Exception{
        GameEngine e=game();
        e.expansion.home[Homestead.TRUST]=Homestead.TAME;
        e.life.rename(0,"Rikkancs",()->{});
        byte[] saved=e.encodeSave();
        int tail=saved.length-8-4-3*2-8;
        check(saved[tail]=='R',"the name in the tail");
        for(int[] bad:new int[][]{{saved.length-8-1,99},{saved.length-8-4,-1}}){
            byte[] broken=saved.clone();broken[bad[0]]=(byte)bad[1];
            java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(broken,0,broken.length-8);
            ByteBuffer.wrap(broken).putLong(broken.length-8,crc.getValue());
            GameEngine other=game();byte[] was=other.encodeSave();
            boolean refused=false;
            try{other.load(broken);}catch(IOException x){refused=true;}
            check(refused&&Arrays.equals(was,other.encodeSave()),"refused, and nothing changed");
        }
    }

    private static void oddNames()throws Exception{
        String wide="Rikkancs az ősz\uD83E\uDD9C\uD83E\uDD9C";
        String cut=CampLife.clean(wide);
        check(cut.equals("Rikkancs az ősz")&&CampLife.clean(cut).equals(cut),"no half sign: "+cut);
        GameEngine e=game();
        e.expansion.home[Homestead.TRUST]=Homestead.TAME;
        e.life.rename(0,"\uD83E\uDD9C Rikkancs \uD83E",()->{});
        check(e.life.name(0).equals("\uD83E\uDD9C Rikkancs"),"a whole sign stays: "+e.life.name(0));
        check(reloaded(e).life.name(0).equals(e.life.name(0)),"and is saved");
    }

    private static void story()throws Exception{
        GameEngine e=game();
        for(int i=0;i<e.objects.length;i++)if(GameEngine.animalThreat((e.objects[i]&255)-1)!=null)e.objects[i]=0;
        e.hour=20;e.day=4;
        check(!e.life.storyTime()&&e.life.tell(()->{}).isEmpty(),"no fire, no story");
        int fire=e.buildingSites()[0];
        e.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        for(int i=0;i<4;i++)e.update(.2f,0,0);
        check(e.life.storyTime()&&!e.life.withFriday(),"by the fire");
        e.hour=15;check(!e.life.storyTime(),"not in the afternoon");
        e.hour=20;
        byte[] before=e.encodeSave();
        try{e.life.tell(()->{throw new IOException("full");});check(false,"must throw");}
        catch(IOException expected){check(e.life.storyTime()&&Arrays.equals(before,e.encodeSave()),"not told yet");}
        float food=e.food,energy=e.energy,hour=e.hour;
        int[] bag=e.inventory.clone();
        String told=e.life.tell(()->{});
        check(Arrays.asList(CampLife.stories(false)).contains(told),told);
        check(e.food==food&&e.energy==energy&&e.hour==hour&&Arrays.equals(bag,e.inventory),"it is only a story");
        check(!e.life.storyTime()&&!reloaded(e).life.storyTime()&&ByteBuffer.wrap(e.encodeSave()).getInt()==CSV13,"once a day, also after loading");
        e.day++;
        check(e.life.storyTime()&&ByteBuffer.wrap(e.encodeSave()).getInt()<CSV13,"the next evening, in the older layout");
        check(!e.life.tell(()->{}).equals(told),"another one");
        e.day++;
        e.expansion.home[Friday.STEP]=Friday.HOUSED;
        e.expansion.home[Friday.CAMP]=(int)e.y*180+(int)e.x+1;
        check(e.life.withFriday(),"with Friday");
        told=e.life.tell(()->{});
        check(Arrays.asList(CampLife.stories(true)).contains(told),told);
        boolean before2=Texts.english;Texts.english=true;
        for(boolean friday:new boolean[]{false,true})for(String text:CampLife.stories(friday)){
            check(Texts.has(text)&&text.length()<200,"told in English too: "+text);
        }
        Texts.english=before2;
    }

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        boolean before=Texts.english;
        Texts.english=false;
        names();oddNames();damaged();story();
        Texts.english=before;
        System.out.println("CampLifeChecks OK "+checks);
    }
}
