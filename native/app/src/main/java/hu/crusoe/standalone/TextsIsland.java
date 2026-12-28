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
            ?t("A befejezés utáni zátonykalandban vállalható.","Available in the reef adventure after the finale."):campHint();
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

    static String keeper(){return t("Az őr utolsó útja","The Keeper’s Last Journey");}
    static String chapter(int step){
        if(step<2)return t("Az őr feljegyzése","The Keeper’s Note");
        if(step<4)return t("A harmadik túlélő","The Third Survivor");
        return t("A következő hajótöröttnek","For the Next Castaway");
    }
    static String entry(int step){
        return switch(step){
            case 1->t("Három embert számoltam a roncsnál. Mire leértem, csak két lámpást láttam.",
                "I counted three people by the wreck. By the time I got down there, I could see only two lanterns.");
            case 2->t("A sziklába vésett nyíl a barlang felé mutat.","An arrow carved into the rock points toward the cave.");
            case 3->t("A falon három rovás van. A legalsó egy nyílban végződik.",
                "There are three marks on the wall. The lowest ends in an arrow.");
            case 4->t("A harmadik túlélő a forrásnál várta be a többieket. Az őr egy szárított halat hagyott itt.",
                "The third survivor waited here at the spring. The keeper left one dried fish.");
            case 5->t("A tea mellé útmutatást hagytál a forráshoz. Kaptál egy kötelet.",
                "You left directions to the spring with the tea and received a rope.");
            case 6->t("A tea mellé útmutatást hagytál a kikötőhöz. Kaptál egy kötelet.",
                "You left directions to the harbor with the tea and received a rope.");
            default->keeper();
        };
    }
    static String keeperHint(GameEngine e){
        if(!KeeperStory.repaired(e))return t("Javítsd meg Ködsziget világítótornyát.","Repair the lighthouse on Fog Island.");
        return switch(KeeperStory.stage(e)){
            case 0->t("Éjjel olvasd el a feljegyzést a toronynál.","Read the note by the tower at night.");
            case 1->t("Sötétben vizsgáld meg a keleti roncs melletti sziklát.","Examine the rock by the eastern wreck after dark.");
            case 2->t("Nappal keresd a jelet a barlang bejáratánál.","Look for the mark at the cave entrance in daylight.");
            case 3->t("Keresd az őr üzenetét a forrásnál.","Find the keeper’s message at the spring.");
            case 4->t("Vigyél egy gyógyteát a nyugati expedíciós táborba.","Bring one herbal tea to the western expedition camp.");
            default->t("Az út véget ért.","Journey complete.");
        };
    }
    static String inspect(int step){
        return switch(step){
            case 0->t("Feljegyzés elolvasása","Read note");
            case 1->t("Szikla vizsgálata","Examine rock");
            case 2->t("Jel vizsgálata","Examine mark");
            case 3->t("Üzenet és útravaló","Message and provisions");
            case 5->t("A forráshoz","To the spring");
            default->t("A kikötőhöz","To the harbor");
        };
    }
    static String tea(){return t("Egy gyógyteát hagysz itt. Merre mutasson az útmutatás?",
        "You will leave one herbal tea. Where should the directions lead?");}
    static String survivors(){return t("Mindhárman elértük a tábort. Aki utánunk jön, találjon itt valamit.",
        "All three of us reached camp. Let’s leave something for whoever comes next.");}

    static String sailLabel(boolean fromReef){
        return fromReef?t("Hajózás a szigetre","Sail to the island"):t("Hajózás a zátonyra","Sail to the reef");
    }
    static String shipHint(){
        return t("A hajóhoz menj: a zátonyon a kikötőpartra, a szigeten a kalózhajóhoz.",
            "Go to the ship: the harbor on the reef, the pirate ship on the island.");
    }
    static String shipStorm(){
        return t("Viharban nem indul a hajó. Várd meg a csendesebb időt.",
            "The ship stays in during a storm. Wait for calmer weather.");
    }
    static String shipArrival(boolean home){
        return home?t("Visszahajóztál a szigetre.","You sailed back to the island.")
            :t("Megérkeztél a Csendes-zátony kikötőjébe.","You have reached the harbor of the Quiet Reef.");
    }

    // The measuring tour of the test app (SpotTour).
    static String tourButton(boolean running){
        return running?t("Teszt: Helyszínmérés leállítása","Test: Stop the place tour")
            :t("Teszt: Helyszínek + grafika mérése (kb. 4 perc)","Test: Measure places + graphics (about 4 min)");
    }
    static String tourPlace(int place){
        String[] hu={"Uszadék-öböl","Csendes-zátony","Ködsziget, torony","Tengerpart","Sziklás északkelet","Mocsár","Sűrű erdő"};
        String[] en={"Driftwood Cove","Quiet Reef","Fog Island, tower","Beach","Rocky north-east","Swamp","Dense forest"};
        return t(hu[place],en[place]);
    }
    static String tourTitle(){return t("Helyszínek","Places");}
    static String tourBegins(){
        return t("Mérés indul, kb. 4 perc. Tedd le a telefont, magától végigmegy a helyszíneken.",
            "Measuring for about 4 minutes. Put the phone down; it visits the places by itself.");
    }
    static String tourNeeds3d(){return t("A helyszínmérés 3D nézetben indítható.","The place tour starts in the 3D view.");}
    static String tourStopped(){return t("Helyszínmérés leállítva.","Place tour stopped.");}
    static String tourNotLoaded(){return t("nem töltött be","did not load");}
}
