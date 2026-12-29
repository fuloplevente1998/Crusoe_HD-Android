package hu.crusoe.standalone;

/**
 * Watching the night sky: twelve constellations to find, one every clear
 * night, with the sextant. Pure logic and state: NovaDeeds offers the action,
 * saves afterwards, and hands over the STAR_CHART with the twelfth.
 *
 * State lives in Nova: STARS is one bit per constellation, in NAMES order,
 * STAR_NIGHT the night of the last find.
 */
final class StarWatch {
    static final int COUNT=12;

    static final String[] NAMES={
        "A Horgony","A Vitorla","A Teknős","A Papagáj","A Hullám","A Kés",
        "A Lámpás","A Kecske","A Pálma","A Cápauszony","A Hordó","A Hajó"};

    /** One line of sailor's lore for each, in NAMES order. */
    static final String[] LORE={
        "Négy csillag, egy kampó: ahol ez áll az égen, ott vetett horgonyt az öreg hajó.",
        "Háromszög a szélben: ha a Vitorla feszül, jó útja lesz annak, aki nézi.",
        "Lassan úszik körbe az égen, és sosem téved el: a Teknős mindig hazatalál.",
        "Zöld fény a fejed fölött: a Papagáj azt rikoltja, amit a tengerészek suttogtak.",
        "Hullámvonal a Tejút alatt: aki ezt látja, annak a víz már nem ellensége.",
        "Egyenes penge az északi égen: a Kés mindig a hazafelé vezető utat vágja.",
        "Egyetlen meleg fény a sötétben: a Lámpás annak világít, aki nem adja fel.",
        "Szarvak a domb fölött: a Kecske ott is felmászik, ahol út nincs.",
        "Öt csillag, egy korona: a Pálma alatt mindig akad árnyék és víz.",
        "Éles ív a déli égen: a Cápauszony alatt csak óvatosan fürödj.",
        "Kerek gyűrű az égen: a Hordó azt őrzi, ami a hajótöröttnek a legdrágább.",
        "Teljes hajó a csillagokból: ha ezt megtalálod, az ég is hazavezet."};

    /** A clear night: between 21:00 and 04:00, and no cloud, rain, storm or fog. */
    static boolean clearNight(GameEngine game){
        return (game.hour>=21||game.hour<4)&&SkySigns.clear(game);
    }

    static boolean found(GameEngine game,int index){
        return (game.expansion.nova[Nova.STARS]>>index&1)!=0;
    }

    static int found(GameEngine game){
        return Integer.bitCount(game.expansion.nova[Nova.STARS]&0xfff);
    }

    static boolean allFound(GameEngine game){return found(game)==COUNT;}

    /** The sky has shown him this night's constellation already. */
    static boolean seenTonight(GameEngine game){return game.expansion.nova[Nova.STAR_NIGHT]==SkySigns.night(game)+1;}

    static boolean offered(GameEngine game){
        return clearNight(game)&&!allFound(game)&&!seenTonight(game)
            &&(game.inventory[Instruments.SEXTANT]>0||game.inventory[ExpansionCatalog.NAV_KIT]>0);
    }
    /** With the finished chart the stars of a clear night lead him: they show the camp, and he is as quick as by day. */
    static boolean guides(GameEngine game){return game.inventory[ExpansionCatalog.STAR_CHART]>0&&clearNight(game);}

    /**
     * Finds the next constellation and returns what he says about it. Which
     * one turns up is fixed by the day, so the same night always shows the
     * same sky. Returns a plain message when the night is not clear or when
     * nothing is left to find. The caller saves.
     */
    static String observe(GameEngine game){
        if(!clearNight(game))return "Most nem látszanak a csillagok: felhő, eső vagy pára takarja az eget.";
        if(allFound(game))return "Mind a tizenkét csillagképet ismered már. Az ég többé nem idegen.";
        if(seenTonight(game))return "Ma éjjel már felfedeztél egy csillagképet. A következő tiszta éjszakán keresd a többit.";
        int start=Math.floorMod(game.day*31+11,COUNT);
        for(int step=0;step<COUNT;step++){
            int index=(start+step)%COUNT;
            if(found(game,index))continue;
            game.expansion.nova[Nova.STARS]|=1<<index;
            game.expansion.nova[Nova.STAR_NIGHT]=SkySigns.night(game)+1;
            return "Új csillagkép: "+NAMES[index]+". "+LORE[index];
        }
        return "Most nem látszanak a csillagok: felhő, eső vagy pára takarja az eget.";
    }

    /**
     * What Friday says when a milestone is reached, or null. The caller
     * shows it right after the observe() that reaches 3, 6 or 12 finds.
     */
    static String fridayNote(int found){
        return switch(found){
            case 3->"Péntek az eget nézi: „A nagyapám is ezeket számolta. Aki ismeri őket, sosem téved el igazán.”";
            case 6->"Péntek bólint: „Hat képet ismersz már. Az én népem a csillagokkal hajózott, térkép nélkül.”";
            case 12->"Péntek elmosolyodik: „Most már te is úgy olvasod az eget, ahogy mi. Rajzold le, hogy megmaradjon!”";
            default->null;
        };
    }

    private StarWatch(){}
}
