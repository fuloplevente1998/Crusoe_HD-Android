package hu.crusoe.standalone;

import java.io.*;
import java.util.Arrays;

/**
 * The names of his animals and the story by the evening fire: nothing of it changes what they give or what he can do.
 * The tail of a CSV13 save holds it; as long as there is no name and no story was told today, nothing is written.
 */
final class CampLife {
    static final int PARROT=0, NAMES=1+Homestead.MOST_GOATS, LONGEST=16;
    /** The hours of the evening in which a story is told. */
    static final float EVENING=18;
    private final GameEngine game;
    private final String[] names=new String[NAMES];
    private int told;
    CampLife(GameEngine game){this.game=game;Arrays.fill(names,"");}

    /** Copied with the rest of the story, so that a failed save takes it back too. */
    record Snapshot(String[] names,int told) {}
    Snapshot snapshot(){return new Snapshot(names.clone(),told);}
    void restore(Snapshot from){System.arraycopy(from.names(),0,names,0,NAMES);told=from.told();}

    // ---- the names

    /** Empty while he has not given one. Goats are 1, 2 and 3 in the order in which they came. */
    String name(int animal){return names[animal];}
    boolean has(int animal){return animal==PARROT?game.homestead.tame():animal>0&&animal<=game.homestead.goats();}
    /** How the parrot is called in what the game says. */
    String parrot(){return names[PARROT].isEmpty()?Texts.t("A papagáj"):names[PARROT];}
    /** The names of the goats, one after the other, or nothing. */
    String goats(){
        StringBuilder all=new StringBuilder();
        for(int i=1;i<NAMES;i++)if(has(i)&&!names[i].isEmpty())all.append(all.length()>0?", ":"").append(names[i]);
        return all.toString();
    }
    /** One line, no signs that cannot be seen, and short enough for every place it stands in. */
    static String clean(String text){
        String line=text.replaceAll("[\\p{Cntrl}\\p{Cf}\\p{Co}\\p{Cn}\\p{Cs}\\s]+"," ").trim();
        if(line.length()<=LONGEST)return line;
        // Never half of a sign that takes two places.
        return line.substring(0,Character.isHighSurrogate(line.charAt(LONGEST-1))?LONGEST-1:LONGEST).trim();
    }
    /** An empty name takes the old one away. */
    void rename(int animal,String text,GameEngine.SaveCommit save)throws IOException {
        if(!has(animal))return;
        String name=clean(text);
        game.savingStory(()->names[animal]=name,()->{},save);
    }
    /** They ran away with their names, or a new one has come that has none. */
    void forget(int from){for(int i=from;i<NAMES;i++)names[i]="";}

    // ---- the story

    private static final String[] ALONE={
        "A tűz pattog, és eszedbe jut a kikötő, ahonnan elindultál. Apád azt mondta, a tenger mindenkinek mesél. Most te mesélsz neki.",
        "Megszámolod a szikrákat, ahogy fölszállnak. Száznál feladod. Annyi csillag van fölötted, hogy egyik se hiányzik senkinek.",
        "Régi matróztörténet jut eszedbe a bálnáról, amelyik hazakísért egy eltévedt hajót. Gyerekként nevettél rajta. Ma este elhiszed.",
        "Hangosan mondod el a napodat a tűznek. A tűz jó hallgatóság: sosem vág közbe, és a végén mindig bólint egyet.",
        "A hajótörés éjszakájára gondolsz. Akkor azt hitted, mindennek vége. Azóta tüzet raksz, tetőt építesz, és holnapra is van terved.",
        "Anyád kenyerének az illata jut eszedbe. A sült hal nem olyan, de a parázs melege igen.",
        "Kitalálsz egy történetet a barlangok régi lakójáról, aki kincset rejtett el, aztán elfelejtette, hová. Kicsit te is keresed.",
        "Dúdolsz egy hajósdalt. A harmadik versszakot elfelejtetted, hát költesz helyette egy újat, a szigetről."};
    private static final String[] TOGETHER={
        "Péntek botot vesz a kezébe, és a homokba rajzolja a népe szigeteit. A legkisebbre rámutat, aztán magára. Onnan jött.",
        "Elmeséled Pénteknek, milyen a hó. Hosszan néz rád, azután nevetve megrázza a fejét. Ezt az egyet nem hiszi el.",
        "Péntek arról a halról mesél, amelyik elvitte a csónakját. A keze egyre nagyobbra nyílik. A végén már akkora volt, mint a kunyhód.",
        "Felváltva mondjátok a csillagok nevét, te a tiédet, ő a magáét. Ugyanaz az ég, kétszer annyi szóval.",
        "Péntek énekel, halkan, hogy a tűz is hallja. Egy szavát sem érted, mégis tudod, hogy a hazaútról szól.",
        "Arról beszélgettek, mit visztek magatokkal, ha egyszer hajó jön. Péntek hosszan gondolkodik. Aztán azt mondja: téged."};

    /** By the fire, in the evening, once a day. */
    boolean storyTime(){
        return told!=game.day&&game.hour>=EVENING&&!game.isDead()&&!game.afloat()&&!game.indoors()
            &&!game.finds.cave.inside()&&game.exposure.byFire()&&game.combat.threat(3.2f)<0;
    }
    boolean withFriday(){return FridayTalk.together(game);}
    /** What is told tonight; "" when it is not the time. */
    String tell(GameEngine.SaveCommit save)throws IOException {
        if(!storyTime())return "";
        String[] from=withFriday()?TOGETHER:ALONE;
        String story=from[game.day%from.length];
        game.savingStory(()->told=game.day,()->{},save);
        return story;
    }
    static String[] stories(boolean friday){return (friday?TOGETHER:ALONE).clone();}

    // ---- the save

    /** Yesterday's story is of no use any more, so that the save goes back to its older layout. */
    boolean touched(){
        for(String name:names)if(!name.isEmpty())return true;
        return told==game.day;
    }
    void write(DataOutputStream out)throws IOException {
        for(String name:names)out.writeUTF(name);
        out.writeInt(told);
    }
    static Snapshot read(DataInputStream in,boolean present,int day)throws IOException {
        String[] names=new String[NAMES];
        Arrays.fill(names,"");
        if(!present)return new Snapshot(names,0);
        for(int i=0;i<NAMES;i++){
            // A sign this phone does not know must not cost him the whole save.
            names[i]=clean(in.readUTF());
        }
        int told=in.readInt();
        if(told<0||told>day)throw new IOException("Invalid story day");
        return new Snapshot(names,told);
    }
}
