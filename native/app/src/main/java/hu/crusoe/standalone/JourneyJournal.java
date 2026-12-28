package hu.crusoe.standalone;

/** Suggested next steps on the playable route, derived from the current save. */
final class JourneyJournal {
    private static final int TENT=9, KNIFE=76, BROKEN_RAFT=84;
    private static final int SEXTANT=22, ISLAND_MAP=23;
    private static final int ANCHOR=79, COMPASS=80, GUNPOWDER=92;
    private static final int CABIN=10, THREAD=116, LOOM=117, FABRIC=118;

    record Waypoint(String label,int tile) {}
    record Entry(String title,String guidance,Waypoint waypoint,GameData.Recipe recipe,boolean showMap) {}

    private JourneyJournal() {}

    /** Held or camp-stored: a stored special tool must not be re-collected. */
    private static boolean has(GameEngine game,int item){
        return game.inventory[item]>0||game.campAmount(item)>0;
    }

    static Entry current(GameEngine game){
        if(game.inFog())return inFog(game);
        if(game.inReef())return inReef(game);
        if(game.voyageCompleted()){
            int ship=game.findObject(GameEngine.PIRATE_SHIP);
            if(game.story.storyHas(GameEngine.STORY_REEF_STARTED))return new Entry("A hajó indulásra kész",
                "A hajónál átkelhetsz a Csendes-zátonyra, a zátony kikötőjéből pedig visszahajózhatsz.",
                waypoint("Út a kalózhajóhoz",ship),null,true);
            return new Entry("Sikeres expedíció",
                "A hajó elkészült. A hajónál az Eredmény gombbal választhatsz: Befejezés, "
                    +"vagy Új kaland: A Csendes-zátony. A folytatás külön mentésből indul, "
                    +"a klasszikus befejezett állás megmarad.",
                waypoint("Út a kalózhajóhoz",ship),null,true);
        }
        int remaining=game.remainingCoveSalvage();
        if(game.inCove())return inCove(game,remaining);
        if(game.visitedCove()&&remaining==0){
            if(game.afloat())return atSea("Köss ki a szigeten",
                "A szigeti bójától északnyugatra van a roncs. A szabad partszakasz mellett válaszd a Kikötés gombot.");
            return afterCove(game);
        }
        int raft=game.findObject(GameEngine.RAFT_ITEM);
        String reminder=game.visitedCove()?" Az öböl készletéből még "+remaining+" darab maradt.":"";
        if(game.afloat())return atSea("Kelj át az "+DriftwoodCove.NAME+"be",
            "A roncs helyétől délkeletre narancsszínű bója jelöli az átjárót. Kormányozz oda, és válaszd az Átkelés gombot."+reminder);
        if(raft>=0)return new Entry("Indulj az "+DriftwoodCove.NAME+"be",
            "Menj a tutajhoz, és a víz szélén válaszd a Felszállás gombot. Az átjárót narancsszínű bója jelzi."+reminder,
            waypoint("Út a tutajhoz",raft),null,false);

        int knife=game.findObject(KNIFE);
        if(game.inventory[KNIFE]==0&&game.campAmount(KNIFE)>0)return new Entry("Vedd ki a kést a tárolóból",
            "A késed a tábori tárolóban van. Vedd ki a zászlónál, sátornál vagy kunyhónál: kell a sátorhoz és a lián begyűjtéséhez.",
            waypoint("Út a táborhoz",campTile(game)),null,false);
        if(game.inventory[KNIFE]==0&&knife>=0)return new Entry("Keresd meg a kést",
            "A kezdőparton egy láda mellett hever. A kés kell a sátorhoz és a lián begyűjtéséhez.",
            waypoint("Út a késhez",knife),null,false);
        if(game.findObject(TENT)<0){
            if(game.inventory[TENT]>0)return new Entry("Állítsd fel a sátrad",
                "A sátrad a tarisznyában van. Szabad talaj mellett válaszd a Felállítás gombot a sátor adatlapján.",
                null,null,false);
            if(game.campAmount(TENT)>0)return new Entry("Vedd ki a sátrad a tárolóból",
                "A sátrad a tábori tárolóban van. Vedd ki a zászlónál, sátornál vagy kunyhónál, majd szabad talaj mellett állítsd fel.",
                waypoint("Út a táborhoz",campTile(game)),null,false);
            int sailcloth=game.inventory[GameEngine.SAILCLOTH_ITEM]==0?game.findObject(GameEngine.SAILCLOTH_ITEM):-1;
            return new Entry("Állíts sátrat",
                "Készíts sátrat ágakból és vitorlavászonból. A sátornál kötelet és deszkát készíthetsz a tutajhoz. "
                    +"Utána tűzrakóhely és élelem is jól jön, de egyik sem zárja el a tutaj útját.",
                waypoint("Út a vitorlavászonhoz",sailcloth),game.data.recipe(TENT),false);
        }
        return new Entry("Javítsd meg a törött tutajt",
            "A kötelet és a deszkát a sátornál készítsd el. A deszkához gyalú, a javításhoz fűrész és kalapács kell. A szerszámok helyét a térkép mutatja. "
                +"Kókuszdobálás, horgászás és gyűjtés közben is segíthet, csak tényleges sikernél számít.",
            waypoint("Út a törött tutajhoz",game.findObject(BROKEN_RAFT)),game.data.recipe(GameEngine.RAFT_ITEM),false);
    }

    private static Entry afterCove(GameEngine game){
        GameData.Recipe recipe=game.data.recipe(GameEngine.PIRATE_SHIP);
        boolean needsBlast=!has(game,ANCHOR)||!has(game,COMPASS);
        if(needsBlast&&!has(game,GUNPOWDER)&&game.findObject(GUNPOWDER)>=0){
            boolean explored=has(game,SEXTANT)||has(game,ISLAND_MAP)
                ||has(game,ANCHOR)||has(game,COMPASS);
            return new Entry(explored?"Szerezd meg a puskaport":"Visszaértél az "+DriftwoodCove.NAME+"ből",
                "A délkeleti parton puskapor vár. Tutajjal közelítsd meg. Ezzel nyithatod meg a horgony és az iránytű előtti utat.",
                null,recipe,true);
        }
        if(needsBlast||!has(game,SEXTANT)||!has(game,ISLAND_MAP)){
            return new Entry("Gyűjtsd be a kalózhajó eszközeit",
                "A horgonyhoz és az iránytűhöz puskapor kell: az odavezető sziklatömböket a térkép jelöli az északi parton és az északkeleti öbölnél. Köss ki mellettük tutajjal. Az északnyugati óriásrönköt fűrésszel bontsd el a térképért. A szextáns a keleti parton van.",
                null,recipe,true);
        }
        if(!has(game,GameEngine.LARGE_SAIL_ITEM))return sailPlan(game);
        if(!game.hasRecipeIngredients(recipe))return new Entry("Gyűjts anyagot a hajótesthez",
            "Készítsd elő a roncsnál szükséges anyagokat. A szög és a moha a fő sziget lelőhelyein hajnalban újra megjelenik.",
            null,recipe,true);
        return new Entry("Keresd fel a kalózhajóroncsot",
            "Az északkeleti öbölben köss ki. A parti ösvényen szedd fel az osztrigát, hogy megnyíljon az út a roncshoz.",
            null,recipe,true);
    }

    private static Entry sailPlan(GameEngine game){
        if(!has(game,FABRIC)){
            int cabin=game.findObject(CABIN);
            if(cabin<0&&game.campAmount(CABIN)>0)return new Entry("Vedd ki a kunyhót a tárolóból",
                "A kunyhód a tábori tárolóban van. Vedd ki és állítsd fel, mert a szövőszékhez és a szövethez kunyhó kell.",
                waypoint("Út a táborhoz",campTile(game)),null,true);
            if(cabin<0&&!has(game,CABIN))return new Entry("Építs kunyhót a szövéshez",
                "A kunyhó receptjéhez a sátornál dolgozz. A szövőszékhez és a szövethez később a kunyhó kell.",
                waypoint("Út a sátorhoz",game.findObject(TENT)),game.data.recipe(CABIN),true);
            if(game.findObject(LOOM)<0&&!has(game,LOOM))return new Entry("Készíts szövőszéket",
                "A szövőszéket a kunyhó mellett építheted meg.",
                waypoint("Út a kunyhóhoz",cabin),game.data.recipe(LOOM),true);
            if(has(game,THREAD))return new Entry("Készíts szövetet",
                "A szövetet a kunyhónál, a szövőszékkel készítheted el. A vitorlához még egy adag pamutfonal kell.",
                waypoint("Út a kunyhóhoz",cabin),game.data.recipe(FABRIC),true);
        }
        if(!has(game,THREAD))return new Entry("Készíts pamutfonalat",
            "A pamutfonalat a sátornál készítheted el.",
            waypoint("Út a sátorhoz",game.findObject(TENT)),game.data.recipe(THREAD),true);
        return new Entry("Készíts nagy vitorlát",
            "A kezdőparton hajnalban új vitorlavászon jelenik meg. A többi hozzávalót és eszközt a recept mutatja.",
            null,game.data.recipe(GameEngine.LARGE_SAIL_ITEM),true);
    }

    private static Entry inFog(GameEngine game){
        if(!game.expansion.endgame(ExpansionState.END_LIGHTHOUSE))
            return new Entry("A Ködsziget világítótornya",
                "A kikötőtől északkeletre, a sziklás magaslaton áll a jelzőállomás. "
                    +"A táborban jelzőfény-alkatrész, a keleti roncsnál lencse vár; "
                    +"a javításhoz faszén és gyanta is kell. A forrás a sziget közepén "
                    +"ivóvizet ad, a barlangban kincs rejtőzik. A kikötőből bármikor "
                    +"visszatérhetsz a Csendes-zátonyra.",
                waypoint("Út a világítótoronyhoz",FogIsland.LIGHTHOUSE_TILE),null,true);
        if(!game.expansion.endgame(ExpansionState.END_RESCUE_SIGNAL))
            return new Entry("Jelzés a mentőhajónak",
                "A világítótorony újra működik. A jelzőállomásnál jelezhetsz a "
                    +"mentőhajónak; a játék utána is folytatódik, a mentésed megmarad.",
                waypoint("Út a világítótoronyhoz",FogIsland.LIGHTHOUSE_TILE),null,true);
        return new Entry("Szabad játék a Ködszigeten",
            "A mentőhajó megkapta a jelzést. A sziget szabadon bejárható; "
                +"a kikötőből bármikor visszatérhetsz a Csendes-zátonyra.",
            waypoint("Út a kikötőhöz",FogIsland.HARBOR_TILE),null,true);
    }

    private static Entry inReef(GameEngine game){
        if(game.storyHas(GameEngine.STORY_HOME))
            return new Entry("Hazatérés",
                "A jelzést észrevették, a következő hajó tudni fogja, hol köthet ki. "
                    +"A kaland lezárult; a főmenüből a klasszikus állás is elérhető.",
                null,null,true);
        if(!game.storyHas(GameEngine.STORY_CAMP_FOUND)&&!game.storyHas(GameEngine.STORY_SIGNAL_LIT))
            return new Entry("Az elhagyott tábor",
                "Füstöt láttam a zátony mögött. Mire a partra értem, már elült. "
                    +"Keresd meg az elhagyott tábort nyugat felé, és nézd meg a hordót.",
                waypoint("Út az elhagyott táborhoz",QuietReef.CAMP_TILE),null,true);
        if(!game.storyHas(GameEngine.STORY_SIGNAL_LIT))
            return new Entry("Jelzőtűz a szirten",
                "A lap üzenete: gyújts tüzet az északi szirten. A hosszú nyugati ösvény vezet fel; "
                    +"a tűzhöz 3 száraz fű, 2 ág és 2 kő kell, mind beszerezhető a zátonyon. "
                    +"Útközben a csatorna rönkjét is átfordíthatod rövidítésnek.",
                waypoint("Út a jelzőhelyhez",QuietReef.SIGNAL_TILE),null,true);
        if(game.glowingPathCount()<3)
            return new Entry("A világító ösvény",
                "Opcionális melléktörténet: a válaszfény után három megfigyelőpont vár "
                    +"tetszőleges sorrendben — az elhagyott tábor, a kikötőpart és a szirt jelzőhelye. "
                    +"Kész: "+game.glowingPathCount()+"/3. A hazatérés a kikötőben bármikor elérhető marad.",
                waypoint("Út a következő megfigyelőponthoz",
                    !game.storyHas(GameEngine.STORY_PATH_CAMP)?QuietReef.CAMP_TILE
                    :!game.storyHas(GameEngine.STORY_PATH_HARBOR)?QuietReef.HARBOR_TILE
                    :QuietReef.SIGNAL_TILE),null,true);
        if(game.storyHas(GameEngine.STORY_STAY))
            return new Entry("Szabad játék a zátonyon",
                "A jelzésre fény válaszolt. A megnyitott helyszínek szabadon bejárhatók; "
                    +"a napi feladatok a Naplóban vannak. A kikötőparton később is hazatérhetsz.",
                waypoint("Út a kikötőparthoz",QuietReef.HARBOR_TILE),null,true);
        return new Entry("Döntés a kikötőben",
            "A túloldalról fény válaszolt. Térj vissza a kikötőpartra "
                +"(a rönkös rövidítésen vagy a rendes úton), és dönts: Hazatérek, vagy Maradok még a szigeten.",
            waypoint("Út a kikötőparthoz",QuietReef.HARBOR_TILE),null,true);
    }

    private static Entry inCove(GameEngine game,int remaining){
        if(remaining>0){
            if(game.afloat())return atSea("Köss ki az "+DriftwoodCove.NAME+"ben",
                "Kormányozz északra, a homokos part mellé. Felszedni csak a partról tudsz.");
            return new Entry("Gyűjtsd össze az uszadékot",
                "Az északi sziklafal alatt még "+remaining+" darab maradt a partra vetett készletből.",
                waypoint("Út a készlethez",game.nextCoveSalvage()),null,false);
        }
        String guidance="A déli bójánál válaszd az Átkelés gombot, hogy visszatérj a szigetre.";
        if(game.storyHas(GameEngine.STORY_COVE_LANDED)&&!game.storyHas(GameEngine.STORY_COVE_LOG))
            guidance+=" Apálykor valami megcsillant a gázlón túl: a keleti füves sáv végén hajónapló-lap vár. "
                +"Apálykor a gázlón át, dagálykor a felső kerülőn érheted el. Kihagyható, nem zár el semmit.";
        if(game.coveKeepsakeAvailable()&&!game.afloat())guidance+=" Ha van kedved kitérni: a keleti füves sáv végén, a sziklák között csigaház hever. Apálykor a gázlón át rövidebb az út, dagálykor északról kerülheted meg.";
        if(game.afloat())return atSea("Térj vissza a szigetre",guidance);
        return new Entry("Térj vissza a szigetre","Szállj vissza a tutajra. "+guidance,
            waypoint("Út a tutajhoz",game.findObject(GameEngine.RAFT_ITEM)),null,false);
    }

    private static Entry atSea(String title,String guidance){
        return new Entry(title,guidance,null,null,true);
    }

    private static int campTile(GameEngine game){
        int tile=game.findObject(17);
        if(tile<0)tile=game.findObject(TENT);
        if(tile<0)tile=game.findObject(CABIN);
        return tile;
    }

    private static Waypoint waypoint(String label,int tile){
        return tile>=0?new Waypoint(label,tile):null;
    }
}
