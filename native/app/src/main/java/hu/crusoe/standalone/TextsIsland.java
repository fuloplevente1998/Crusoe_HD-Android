package hu.crusoe.standalone;

import static hu.crusoe.standalone.IslandQuests.*;

final class TextsIsland {
    private static final String[][] TITLES={
        {"Két út a partra","Two Ways Ashore"},{"A vihar nyoma","In the Storm’s Wake"},
        {"Éjjeli kapás","Night Bite"},{"Kötél a visszaútra","A Rope for the Way Back"},
        {"Tájékozódás a ködben","Finding Our Way in Fog"},{"Útravaló két főre","Provisions for Two"}
    };
    private static final String[][] ASK={
        {"Merre juthatunk vissza, ha feljön a víz?","How do we get back when the tide comes in?"},
        {"Vajon az öbölbe is jutott belőle?","Did any of it reach the cove?"},
        {"Hol harapnak sötétedés után?","Where do they bite after dark?"},
        {"Próbáljuk ki, meddig ér a kötél!","Let’s see how far the rope reaches!"},
        {"Elvezet a víz hangja a forráshoz?","Can the sound of water guide you to the spring?"},
        {"Én hozom a gyümölcsöt. Te meddig jutnál vele?","I’ll bring the fruit. How far could you go on it?"}
    };
    private static final String[][] THANKS={
        {"Most már dagálykor is hazatalálunk!","Now we can find our way home at high tide!"},
        {"A szél mindkét partra hozott valamit.","The wind brought something to both shores."},
        {"Ebből finom vacsora lesz!","This will make a fine supper!"},
        {"Most már tudjuk, milyen széles a csatorna.","Now we know how wide the channel is."},
        {"A víz hangja jó útmutató.","The sound of water is a good guide."},
        {"Épp elég volt az útra!","Just enough for the journey!"}
    };
    static String title(int id){return TITLES[id][Texts.english?1:0];}
    static String thanks(int id){return THANKS[id][Texts.english?1:0];}
    static String campHint(){return t("Keresd Pénteket a fő szigeti táboránál.","Meet Friday at his camp on the main island.");}
    static String fish(){return t("Hozz egy halat!","Bring one fish.");}
    static String full(){return t("Nincs elég hely a tarisznyában.","Not enough room in your bag.");}
    static String islands(){return t("Szigetek","Islands");}
    static String accept(){return t("Vállalom","Accept");}
    static String finish(){return t("Beszámolok","Report back");}
    static String failed(){return t("Nem sikerült menteni. Próbáld újra.","Could not save. Try again.");}
    static String status(IslandQuests q,int id){
        int step=q.state[id];
        if(step==DONE)return t("Teljesítve","Completed");
        if(id==FRUIT&&!q.game.homestead.friday.helps())
            return t("Építsétek meg együtt a kunyhót, hogy Péntek segíthessen!","Build the hut together so Friday can help!");
        if(step==0&&!q.unlocked(id))return id>=FISH&&!q.reefRoute()
            ?t("A zátonyhoz oda-vissza út szükséges.","A round trip to the reef is required."):campHint();
        if(step==READY)return (id==FISH?fish()+" ":"")+campHint();
        return (step==0?(q.camp()?ASK[id][Texts.english?1:0]:campHint())+" ":"")+objective(q,id,Math.max(1,step));
    }
    static String objective(IslandQuests q,int id,int step){
        return switch(id){
            case TIDES->step<4?t("Uszadék-öböl · Apálykor kelj át a gázlón nyugatról keletre.","Driftwood Cove · Cross the ford west to east at low tide.")
                :t("Dagálykor a keleti partról a felső kerülőn térj vissza nyugatra.","At high tide take the upper path from the east bank back west.");
            case STORM->switch(step){
                case 1->q.game.homestead.washed.tile()>=0
                    ?t("Előbb szedd fel a régi csomagot. Vihar után keress újat a fő sziget partján!","Clear the old bundle first. Search the main shore after a storm for a new one.")
                    :t("Vihar után nézz körül a fő sziget partján!","Search the main shore after a storm!");
                case 2->t("Vedd fel az új csomagot!","Pick up the new bundle!");
                default->Texts.t(Washed.TAKEN[q.state[LOOT]-1])+" "+(step==3
                    ?t("Uszadék-öböl · Dagálykor keresd fel a vászon helyét északon.","Driftwood Cove · Visit the northern sailcloth site at high tide.")
                    :t("Apálykor keresd fel a szögek helyét a vászontól délkeletre.","At low tide visit the nail site southeast of the sailcloth."));
            };
            case FISH->step==1?t("Éjjel figyeld meg a vizet a Csendes-zátony kikötőpartján.","Watch the water at Quiet Reef harbor at night.")
                :t("Éjjel fogj halat bottal. A fő szigeten is lehet.","Catch a fish with a rod at night. The main island works too.");
            case ROPE->switch(step){
                case 1->t("Készíts kötelet a zátony csatornájának méréséhez.","Craft a rope to measure the reef channel.");
                case 2->t("Kötéllel menj a rönk déli végéhez a zátonyon.","Take a rope to the south end of the reef log.");
                default->t("Most az északi véghez vidd a kötelet.","Now take the rope to the north end.");
            };
            case FOG->switch(step){
                case 1->t("Ködben vagy éjjel indulj a ködszigeti expedíció táborából.","Set out from the Fog Island expedition camp in fog or at night.");
                case 2->t("Menj gyalog a forráshoz.","Walk to the spring.");
                default->t("Gyalog térj vissza a kikötőbe.","Walk back to the harbor.");
            };
            default->switch(step){
                case 1->t("Kérj gyümölcsszedést Péntektől, majd vedd át a banánt.","Ask Friday to gather fruit, then collect the bananas.");
                case 2->t("Egyél egy banánt Ködsziget keleti roncsánál.","Eat a banana at the eastern wreck on Fog Island.");
                default->t("Egyél egy banánt a világítótoronynál.","Eat a banana at the lighthouse.");
            };
        };
    }

    static String gatherTitle(IslandGathering site){
        return switch(site){
            case WOOD->t("Apályi uszadék","Ebb Tide Driftwood");
            case SHELL->t("Kagylók a sekélyben","Shells in the Shallows");
            case LEAVES->t("Friss hajtások","Fresh Shoots");
        };
    }
    static String gatherHint(IslandGathering site){
        return switch(site){
            case WOOD->lowTide();
            case SHELL->daylight();
            case LEAVES->t("Ködsziget · A forrás partján friss leveleket szedhetsz.","Fog Island · Pick fresh leaves beside the spring.");
        };
    }
    static String lowTide(){return t("Uszadék-öböl · Apálykor keress ágakat a gázló nyugati partján.","Driftwood Cove · Look for branches on the west bank of the ford at low tide.");}
    static String daylight(){return t("Csendes-zátony · Nappal keress kagylókat a Kikötőparton.","Quiet Reef · Look for shells on the harbor beach in daylight.");}
    static String gather(){return t("Gyűjtés","Gather");}
    static String nextDay(int day){return Texts.english?"Available again from day "+day:day+". naptól újra gyűjthető.";}
}
