package hu.crusoe.standalone;

/**
 * When the two of them are together, Friday says a short word now and then: of a beast nearby,
 * of the weather, of what Crusoe carries. It is only said, nothing in the game changes.
 */
final class FridayTalk {
    static final float NEAR=6, EVERY=45;
    /** So long what the game has just said stays unspoken over. */
    static final float QUIET=6;
    static final String[] LINES={
        "Péntek: „Vigyázz, ott mozog valami!”",
        "Péntek: „Sebes vagy. Pihenj, majd én figyelek.”",
        "Péntek: „Alig állsz a lábadon. Ülj le egy percre.”",
        "Péntek: „Nagy vihar ez. Húzódjunk fedél alá!”",
        "Péntek: „Csillog, amit hoztál. Tedd el jól!”",
        "Péntek: „Jön az eső. A növényeknek jó, a tűznek nem.”",
        "Péntek: „Ilyen ködben maradj a part közelében.”",
        "Péntek: „Meleg van. Igyál, mielőtt megszomjazol.”",
        "Péntek: „Sötét van. Tűz mellett biztonságosabb.”",
        "Péntek: „Szép fogás! Süssük meg a tűznél.”",
        // Nothing to warn of: one of these, in turn.
        "Péntek: „Jó, hogy itt vagy.”",
        "Péntek: „A tenger ma is hoz valamit. Nézzünk le a partra.”",
        "Péntek: „Az én népem szerint aki tüzet rak, nincs egyedül.”",
    };
    /** Of a shooting star, in turn from night to night. */
    static final String[] STARS={
        "Péntek: „Láttad? Hullócsillag! Kívánj valamit!”",
        "Péntek: „Hullócsillag! Nálunk azt mondják, valaki hazatalált.”",
    };
    private static final int PLEASANT=10;
    private static final int[] FISH={40,56,57,58,ExpansionCatalog.DRIED_FISH,ExpansionCatalog.SMOKED_FISH};

    private float wait, quiet;
    private int seen=-1, last=-1, turn;

    static boolean together(GameEngine e){
        Homestead home=e.homestead;
        if(!home.friday.friend()||e.isDead())return false;
        if(home.canoe.rides())return true;
        if(home.room.inside())return home.room.guest()>=0;
        int at=home.friday.tile();
        return !e.indoors()&&e.near(at,NEAR);
    }
    private static boolean applies(GameEngine e,int line){
        int weather=e.weather();
        return switch(line){
            case 0->e.combat.threat(NEAR)>=0;
            case 1->e.health<40;
            case 2->e.energy<25;
            case 3->weather==WeatherSystem.STORM;
            case 4->e.inventory[ExpansionCatalog.TREASURE]>0||e.inventory[ExpansionCatalog.LIGHTHOUSE_LENS]>0;
            case 5->weather==WeatherSystem.RAIN;
            case 6->weather==WeatherSystem.FOG;
            case 7->weather==WeatherSystem.HEAT&&!e.exposure.dark();
            case 8->e.exposure.dark();
            default->{int fish=0;for(int id:FISH)fish+=e.inventory[id];yield fish>0;}
        };
    }
    /** What he would say now; never the same twice running. */
    int pick(GameEngine e){
        for(int line=0;line<PLEASANT;line++)if(line!=last&&applies(e,line))return line;
        return PLEASANT+turn++%(LINES.length-PLEASANT);
    }
    /** Every step of the game. */
    void tick(GameEngine e,float dt){
        wait=Math.max(0,wait-dt);
        if(e.noticeRevision!=seen){seen=e.noticeRevision;quiet=QUIET;}
        quiet=Math.max(0,quiet-dt);
        if(quiet<=0&&together(e)&&e.homestead.sky.spoken(e)){e.say(STARS[e.day%STARS.length]);seen=e.noticeRevision;wait=EVERY;return;}
        if(wait>0||quiet>0||!together(e))return;
        last=pick(e);
        e.say(LINES[last]);
        seen=e.noticeRevision;
        wait=EVERY;
    }
}
