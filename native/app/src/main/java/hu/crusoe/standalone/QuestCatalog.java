package hu.crusoe.standalone;

/** Stable quest definitions for the gameplay expansion (stage 1).
 *  Ids never change; new quests are appended so saved indices stay valid.
 *  Events: 1 pickup(item) 2 craft(item) 3 eat 4 rest 5 sail 6 cove
 *  7 reef 8 story(flag) 9 minigame win 10 daily reward claimed. */
final class QuestCatalog {
    record Def(String id,String kind,String chain,int event,int item,int target,
               String prereq,int rewardItem,int rewardCount,int markerItem,
               String titleHu,String titleEn,String descHu,String descEn) {}
    private QuestCatalog() {}
    static final Def[] DEFS = {
        new Def("expedition_log","main","expedition",8,2,1,"",0,2,-1,"Szétszóródott lapok","Scattered pages","Olvasd el az Uszadék-öböl hajónapló-lapját.","Read the log page in Driftwood Cove."),
        new Def("expedition_camp","main","expedition",8,16,1,"expedition_log",0,2,-1,"Az elhagyott tábor","The abandoned camp","Kutasd át a Csendes-zátony elhagyott táborát.","Search the abandoned camp on Quiet Reef."),
        new Def("expedition_map","main","expedition",1,23,1,"expedition_camp",12,1,23,"Térképrészletek","Map fragments","Szerezd meg a sziget térképét.","Obtain the island map."),
        new Def("expedition_route","main","expedition",8,64,1,"expedition_map",0,3,-1,"Az elfeledett útvonal","The forgotten route","Lásd meg a válaszfényt a jelzőtűz után.","See the answering light after the signal fire."),
        new Def("lighthouse_ruins","main","lighthouse",7,-1,1,"",0,2,-1,"Régi romok","Old ruins","Érkezz meg a Csendes-zátonyra.","Reach Quiet Reef."),
        new Def("lighthouse_parts","main","lighthouse",1,92,1,"lighthouse_ruins",3,3,92,"Alkatrészek","Spare parts","Szerezd meg a puskaport a jelzéshez.","Obtain gunpowder for the signal."),
        new Def("lighthouse_light","main","lighthouse",8,32,1,"lighthouse_parts",0,3,-1,"A jelzőfény","The signal light","Gyújts jelzőtüzet a szirten.","Light the signal fire on the crag."),
        new Def("lighthouse_sailing","main","lighthouse",8,2048,1,"lighthouse_light",12,1,-1,"Új hajózási lehetőség","A new sailing route","Figyeld meg a szirtet a világító ösvényen.","Observe the crag on the glowing path."),
        new Def("storm_cargo","main","storm",6,-1,1,"",0,2,-1,"Partra sodródott rakomány","Washed-up cargo","Köss ki az Uszadék-öbölben.","Land in Driftwood Cove."),
        new Def("storm_repair","main","storm",2,94,1,"storm_cargo",38,2,84,"Sérült felszerelés","Damaged gear","Készíts tutajt a sérült eszközök helyett.","Build a raft to replace damaged gear."),
        new Def("storm_clues","main","storm",1,22,1,"storm_repair",0,2,22,"Nyomok új szigethez","Clues to a new island","Szerezd meg a szextánst.","Obtain the sextant."),
        new Def("storm_expedition","main","storm",2,19,1,"storm_clues",0,5,19,"Az expedíció előkészítése","Preparing the expedition","Építsd meg a kalózhajót.","Build the pirate ship."),
        new Def("side_stones","side","",1,3,10,"",0,2,3,"Kőgyűjtés","Stone gathering","Gyűjts 10 követ.","Collect 10 stones."),
        new Def("side_knife","side","",1,76,1,"",0,1,76,"A kés","The knife","Találd meg a kést a kezdőparton.","Find the knife on the starting beach."),
        new Def("side_tent","side","",2,9,1,"",0,2,9,"Első menedék","First shelter","Készíts sátrat.","Craft a tent."),
        new Def("side_fire","side","",2,16,1,"",0,2,16,"Tábortűz","Campfire","Készíts tűzrakóhelyet.","Build a campfire."),
        new Def("side_cabin","side","",2,10,1,"",0,3,10,"Kunyhó","Cabin","Építs kunyhót.","Build a cabin."),
        new Def("side_eat","side","",3,-1,5,"",0,2,-1,"Rendszeres étkezés","Regular meals","Egyél ötször.","Eat five times."),
        new Def("side_rest","side","",4,-1,3,"",0,2,-1,"Pihenés","Rest","Pihenj háromszor.","Rest three times."),
        new Def("side_minigame","side","",9,-1,3,"",0,2,-1,"Ügyesség","Dexterity","Nyerj három minijátékot.","Win three minigames."),
        new Def("side_sail","side","",5,-1,2,"",0,2,-1,"Tutajozás","Rafting","Szállj tutajra kétszer.","Board a raft twice."),
        new Def("side_daily","side","",10,-1,3,"",0,2,-1,"Napi rutin","Daily routine","Vedd át három napi feladat jutalmát.","Claim three daily task rewards."),
        new Def("side_bamboo","side","",1,38,5,"",0,2,38,"Bambusz","Bamboo","Gyűjts 5 bambuszt.","Collect 5 bamboo."),
        new Def("side_thread","side","",2,116,1,"",0,2,-1,"Pamutfonal","Cotton thread","Készíts pamutfonalat.","Craft cotton thread."),
        new Def("side_loom","side","",2,117,1,"",0,2,117,"Szövőszék","Loom","Készíts szövőszéket.","Build a loom."),
        new Def("side_fabric","side","",2,118,1,"",12,1,-1,"Szövet","Fabric","Készíts szövetet.","Craft fabric."),
        new Def("side_sailcloth","side","",1,12,1,"",0,1,12,"Vitorlavászon","Sailcloth","Szerezz vitorlavásznat.","Obtain sailcloth."),
        new Def("secret_gunpowder","secret","",1,92,1,"",0,3,92,"Délkeleti titok","Southeastern secret","Találd meg a puskaport.","Find the gunpowder."),
        new Def("secret_anchor","secret","",1,79,1,"",0,3,79,"A horgony","The anchor","Szerezd meg a horgonyt.","Obtain the anchor."),
        new Def("secret_compass","secret","",1,80,1,"",0,3,80,"Az iránytű","The compass","Szerezd meg az iránytűt.","Obtain the compass."),
        new Def("secret_machete","secret","",1,96,1,"",0,3,96,"A bozótvágó","The machete","Találd meg a bozótvágót.","Find the machete."),
        new Def("secret_path","secret","",8,512,1,"",0,3,-1,"Világító ösvény","Glowing path","Figyeld meg a tábort a világító ösvényen.","Observe the camp on the glowing path."),
        // Endgame goals (stages 2-5), appended so saved indices stay valid.
        new Def("end_fog","main","endgame",11,-1,1,"expedition_route",0,3,-1,"A Ködsziget","Fog Island","Expedícióval érkezz meg a Ködszigetre.","Reach Fog Island on an expedition."),
        new Def("end_lighthouse","main","endgame",12,1,1,"end_fog",0,5,-1,"A világítótorony","The lighthouse","Állítsd helyre a Ködsziget világítótornyát.","Restore the Fog Island lighthouse."),
        new Def("end_rescue","main","endgame",12,2,1,"end_lighthouse",0,5,-1,"Mentőhajó jelzése","Signalling a rescue ship","Adj jelzést a helyreállított világítótoronyból.","Signal from the restored lighthouse."),
        new Def("end_selfsufficient","side","endgame",12,8,1,"",0,5,-1,"Önellátó tábor","Self-sufficient camp","Legyen menedéked, esővízgyűjtőd, ládád és szárítóállványod.","Have a shelter, rain collector, chest and drying rack."),
        new Def("end_treasure","secret","endgame",1,143,1,"",0,5,-1,"A barlang kincse","The cave treasure","Találd meg a Ködsziget barlangjának kincsét.","Find the treasure in the Fog Island cave."),
        new Def("end_expeditions","side","endgame",11,-1,3,"end_fog",0,5,-1,"Tengeri expedíciók","Sea expeditions","Tegyél három expedíciót a Ködszigetre.","Make three expeditions to Fog Island."),
    };
    static int indexOf(String id){
        for(int i=0;i<DEFS.length;i++)if(DEFS[i].id().equals(id))return i;
        return -1;
    }
}
