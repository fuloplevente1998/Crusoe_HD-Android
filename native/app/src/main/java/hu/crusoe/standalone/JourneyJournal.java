package hu.crusoe.standalone;

/** Suggested next steps on the playable route, derived from the current save. */
final class JourneyJournal {
    private static final int TENT=9, SAILCLOTH=12, KNIFE=76, BROKEN_RAFT=84;

    record Waypoint(String label,int tile) {}
    record Entry(String title,String guidance,Waypoint waypoint,GameData.Recipe recipe,boolean showMap) {}

    private JourneyJournal() {}

    static Entry current(GameEngine game){
        int remaining=game.remainingCoveSalvage();
        if(game.inCove())return inCove(game,remaining);
        if(game.visitedCove()&&remaining==0){
            if(game.afloat())return atSea("Köss ki a szigeten",
                "A szigeti bójától északnyugatra van a roncs. A szabad partszakasz mellett válaszd a Kikötés gombot.");
            return new Entry("Visszaértél az "+DriftwoodCove.NAME+"ből",
                "Az öböl partra vetett készletét összegyűjtötted. A térképen kijelölheted a következő úti célodat.",
                waypoint("Út a sátorhoz",game.findObject(TENT)),null,true);
        }
        int raft=game.findObject(GameEngine.RAFT_ITEM);
        String reminder=game.visitedCove()?" Az öböl készletéből még "+remaining+" darab maradt.":"";
        if(game.afloat())return atSea("Kelj át az "+DriftwoodCove.NAME+"be",
            "A roncs helyétől délkeletre narancsszínű bója jelöli az átjárót. Kormányozz oda, és válaszd az Átkelés gombot."+reminder);
        if(raft>=0)return new Entry("Indulj az "+DriftwoodCove.NAME+"be",
            "Menj a tutajhoz, és a víz szélén válaszd a Felszállás gombot. Az átjárót narancsszínű bója jelzi."+reminder,
            waypoint("Út a tutajhoz",raft),null,false);

        int knife=game.findObject(KNIFE);
        if(game.inventory[KNIFE]==0&&knife>=0)return new Entry("Keresd meg a kést",
            "A kezdőparton egy láda mellett hever. A kés kell a sátorhoz és a lián begyűjtéséhez.",
            waypoint("Út a késhez",knife),null,false);
        if(game.findObject(TENT)<0){
            if(game.inventory[TENT]>0)return new Entry("Állítsd fel a sátrad",
                "A sátrad a tarisznyában van. Szabad talaj mellett válaszd a Felállítás gombot a sátor adatlapján.",
                null,null,false);
            int sailcloth=game.inventory[SAILCLOTH]==0?game.findObject(SAILCLOTH):-1;
            return new Entry("Állíts sátrat",
                "Készíts sátrat ágakból és vitorlavászonból. A sátornál kötelet és deszkát készíthetsz a tutajhoz.",
                waypoint("Út a vitorlavászonhoz",sailcloth),game.data.recipe(TENT),false);
        }
        return new Entry("Javítsd meg a törött tutajt",
            "A kötelet és a deszkát a sátornál készítsd el. A deszkához gyalú, a javításhoz fűrész és kalapács kell. A szerszámok helyét a térkép mutatja.",
            waypoint("Út a törött tutajhoz",game.findObject(BROKEN_RAFT)),game.data.recipe(GameEngine.RAFT_ITEM),false);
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
        if(game.afloat())return atSea("Térj vissza a szigetre",guidance);
        return new Entry("Térj vissza a szigetre","Szállj vissza a tutajra. "+guidance,
            waypoint("Út a tutajhoz",game.findObject(GameEngine.RAFT_ITEM)),null,false);
    }

    private static Entry atSea(String title,String guidance){
        return new Entry(title,guidance,null,null,true);
    }

    private static Waypoint waypoint(String label,int tile){
        return tile>=0?new Waypoint(label,tile):null;
    }
}
