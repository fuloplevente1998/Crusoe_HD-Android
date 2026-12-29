package hu.crusoe.standalone;

/**
 * Gameplay-expansion items and recipes (stages 2-5), defined in code on
 * top of the pinned 120-item / 45-recipe world.pack. New ids start at 120
 * and never renumber the original catalog; old saves load with zero counts
 * for every new id, and a save only moves to CSV10 once expansion state
 * (new items, Fog Island, weather/statistics/endgame) actually differs.
 *
 * Attribute columns follow the original meaning: [0] pickup tool
 * (0 = by hand, -1 = placed structure, not a pickup), [1] eating tool
 * (-1 = not consumable, 0 = consumable, 16 = campfire), [2] special
 * action tool, [3] food, [4] water, [6] health.
 */
final class ExpansionCatalog {
    static final int FIRST_ID = 120;
    static final int HERB=120, RESIN=121, COIR=122, CHARCOAL=123,
        DRIED_FISH=124, HERB_TEA=125, RAINWATER=126, SMOKED_FISH=127,
        PRESERVED_FRUIT=128, RAIN_COLLECTOR=129, DRYING_RACK=130,
        BIG_CHEST=131, HAMMOCK=132, FISH_TRAP=133, LANTERN=134,
        REPAIR_KIT=135, WATER_SKIN=136, SHELTER=137, SAIL_RAFT=138,
        NAV_KIT=139, SIGNAL_PART=140, EXPEDITION_PACK=141,
        LIGHTHOUSE_LENS=142, TREASURE=143;
    static final int ITEM_COUNT = 24;
    /** After the cooked foods: a bundle that is not lit yet. The burning one is ExpansionState.torch. */
    static final int TORCH=160;
    /** The second wave (Nova). Its ids go to the end, so no old id ever moves; ExpansionChecks pins them. */
    static final int EXTRA_FIRST=161;
    static final int VAKHAL=161, SALT=162, SALT_PAN=163,
        SALTED_FISH=164, SALTED_MEAT=165, HONEY=166,
        WAX=167, HONEY_TEA=168, GOAT_CHEESE=169,
        GUANO=170, CARVED_BIRD=171, CARVED_GOAT=172,
        CARVED_SHIP=173, STAR_CHART=174,
        SEAFOOD_POT=175, MUSHROOM_OMELETTE=176, SNAKE_STEW=177;
    /** The cooked pair of the blind fish (Kitchen makes it); the other cooked foods stand before the torch. */
    static final int COOKED_VAKHAL=178;
    static final int TOTAL_ITEMS=179;

    record ItemDef(String hu,String en,String descHu,String descEn,
                   int pickupTool,int eatTool,int food,int water,int health) {}
    // food/water use -1 for "no effect", like the original catalog.
    static final ItemDef[] ITEMS = {
        new ItemDef("Gyógynövény","Medicinal herb","Keserű levelű növény; teának főzve gyógyít.","Bitter-leafed plant; brewed as tea it heals.",96,-1,-1,-1,0),
        new ItemDef("Gyanta","Resin","Ragadós fagyanta; vízhatlanít és ragaszt.","Sticky tree resin; waterproofs and glues.",5,-1,-1,-1,0),
        new ItemDef("Kókuszrost","Coconut fibre","Erős rost kötélhez és vitorlához.","Strong fibre for rope and sails.",0,-1,-1,-1,0),
        new ItemDef("Faszén","Charcoal","Lassan, füst nélkül ég; tartósításhoz is jó.","Burns slow and smokeless; good for preserving.",0,-1,-1,-1,0),
        new ItemDef("Szárított hal","Dried fish","Nap és szél szárította; sokáig eláll.","Dried by sun and wind; keeps for long.",0,0,35,-1,0),
        new ItemDef("Gyógytea","Herbal tea","Meleg, keserű tea; erőt ad a gyógyuláshoz.","Warm bitter tea that helps recovery.",0,0,-1,20,25),
        new ItemDef("Esővíz","Rainwater","Tiszta esővíz a gyűjtőből vagy a hordóból. Innivaló, teához és öntözéshez is kell.","Clean rainwater from the collector or the barrel. A drink, and good for tea and watering.",0,0,-1,40,0),
        new ItemDef("Füstölt hal","Smoked fish","Füstön tartósított hal, laktató.","Smoke-preserved fish, very filling.",0,0,50,-1,5),
        new ItemDef("Tartósított gyümölcs","Preserved fruit","Szárított gyümölcs méz nélkül is édes.","Dried fruit, sweet even without honey.",0,0,30,10,0),
        new ItemDef("Esővízgyűjtő","Rain collector","Esőben óránként egy adag vizet gyűjt, legfeljebb ötöt. A többi a hordóba folyik, ha áll egy a szigeten.","Gathers one portion of water for every hour of rain, five at most. The rest runs into a barrel if one stands on the island.",-1,-1,-1,-1,0),
        new ItemDef("Szárítóállvány","Drying rack","Hal és gyümölcs szárítására.","For drying fish and fruit.",-1,-1,-1,-1,0),
        new ItemDef("Fejlesztett láda","Reinforced chest","Nagyobb, gyantával vízhatlanított tároló.","A larger, resin-sealed storage chest.",-1,-1,-1,-1,0),
        new ItemDef("Függőágy","Hammock","Két fa között a legjobb pihenés.","The best rest hangs between two trees.",-1,-1,-1,-1,0),
        new ItemDef("Halcsapda","Fish trap","Naponta egyszer fog barna halat: víz melletti mezőn kettőt, máshol egyet.","Catches brown fish once a day: two on a tile beside water, one elsewhere.",-1,-1,-1,-1,0),
        new ItemDef("Lámpás","Lantern","Gyantával táplált fény a sötét órákra.","Resin-fed light for the dark hours.",0,-1,-1,-1,0),
        new ItemDef("Javítókészlet","Repair kit","Szög, rost és gyanta. Ha a horgászbotod eltörne, elfogy, és a bot megmarad.","Nails, fibre and resin. When your fishing rod would break, it is used up and the rod is saved.",0,-1,-1,-1,0),
        new ItemDef("Víztömlő","Water skin","Ivás után üres lesz, de megmarad. Esővízgyűjtőnél, hordónál vagy a Ködsziget forrásánál újratöltheted.","It is empty after you drink, but you keep it. Refill it at a rain collector, a barrel or the spring of Fog Island.",0,0,-1,60,0),
        new ItemDef("Fejlesztett menedék","Reinforced shelter","Viharban is száraz, kényelmes menedék.","A dry, comfortable shelter even in a storm.",-1,-1,-1,-1,0),
        new ItemDef("Vitorlás tutaj","Sailing raft","A vitorlával csaknem harmadával gyorsabb a vízen.","With its sail it is nearly a third faster on the water.",-1,-1,-1,-1,0),
        new ItemDef("Hajózási készlet","Navigation kit","Iránytű, térkép és lámpás egy csomagban: mindhármat pótolja.","Compass, map and lantern in one pack: it stands in for all three.",0,-1,-1,-1,0),
        new ItemDef("Jelzőfény-alkatrész","Signal-light part","Régi fémalkatrész a világítótoronyhoz.","An old metal part for the lighthouse.",0,-1,-1,-1,0),
        new ItemDef("Expedíciós csomag","Expedition pack","Élelem, víz és eszköz egy hosszabb útra.","Food, water and gear for a longer voyage.",0,-1,-1,-1,0),
        new ItemDef("Világítótorony-lencse","Lighthouse lens","Csiszolt üveglencse; messzire viszi a fényt.","Polished glass lens; carries light far.",0,-1,-1,-1,0),
        new ItemDef("Kincsesláda","Treasure chest","A Ködsziget elrejtett kincse. Emléke a kunyhód polcán áll.","The hidden treasure of Fog Island. A keepsake of it stands on the shelf of your hut.",0,-1,-1,-1,0),
    };

    static final ItemDef TORCH_ITEM=new ItemDef("Fáklya","Torch",
        "Bárhol összekötheted egy ágból és egy száraz fűből, és bárhol meggyújthatod. Hat játékórán át világít, esőben hamarabb elalszik. Barlangban is jó.",
        "You can tie it anywhere from a branch and some dry grass, and light it anywhere. It gives light for six game hours, less in the rain. Good in caves too.",0,-1,-1,-1,0);
    /** Second-wave items (ids EXTRA_FIRST..): salt, bees, cheese, carvings, the cave fish. */
    static final ItemDef[] ITEMS2 = {
        new ItemDef("Vakhal","Blind fish","A földalatti tó hala; sosem látott napfényt. Sütve a legjobb.","A fish of the underground lake; it has never seen sunlight. Best roasted.",-1,16,12,-1,0),
        new ItemDef("Só","Salt","Nap és szél lepárolta tengeri só; tartósít és ízesít.","Sea salt left by sun and wind; preserves and seasons.",0,-1,-1,-1,0),
        new ItemDef("Sólepárló","Salt pan","Sekély agyagtálca a parton: a tengervíz sóvá párolog benne.","A shallow clay tray on the shore: seawater evaporates into salt in it.",-1,-1,-1,-1,0),
        new ItemDef("Sózott hal","Salted fish","Sóban tartósított hal; hosszú úton is eláll.","Fish preserved in salt; keeps on long voyages.",0,0,45,-1,0),
        new ItemDef("Sózott hús","Salted meat","Sózott pekarihús; sűrű, laktató falat.","Salted peccary meat; a dense, filling bite.",0,0,55,-1,0),
        new ItemDef("Méz","Honey","Vadméhek méze; édes és erőt ad.","Honey of wild bees; sweet and strengthening.",0,0,30,10,5),
        new ItemDef("Viasz","Beeswax","Puha méhviasz a kaptárból; a világítótorony lámpájában is elég.","Soft beeswax from the hive; it burns in the lighthouse lamp too.",0,-1,-1,-1,0),
        new ItemDef("Mézes tea","Honey tea","Gyógytea mézzel; a betegségre is jó.","Herbal tea with honey; good against illness too.",0,0,10,25,35),
        new ItemDef("Kecskesajt","Goat cheese","A karámnál érlelt sajt; sokáig eláll.","Cheese ripened at the pen; keeps for long.",0,0,40,-1,0),
        new ItemDef("Guanó","Guano","Denevérguanó a barlangból. A veteményesre szórva bővebb a termés.","Bat guano from the cave. Spread on the garden it brings a richer harvest.",0,-1,-1,-1,0),
        new ItemDef("Faragott madár","Carved bird","Ágból faragott madár. Péntek szívesen elcseréli.","A bird carved from a branch. Friday gladly trades for it.",0,-1,-1,-1,0),
        new ItemDef("Faragott kecske","Carved goat","Ágból faragott kecske; Péntek kedvence.","A goat carved from branches; Friday's favourite.",0,-1,-1,-1,0),
        new ItemDef("Faragott hajó","Carved ship","Deszkából faragott kis hajó. Péntek szívesen elcseréli.","A little ship carved from a plank. Friday gladly trades for it.",0,-1,-1,-1,0),
        new ItemDef("Csillagtérkép","Star chart","A megtalált csillagképek rajza. Tiszta éjszakán a táborhoz vezet, és sötétben sem lassulsz le.","The constellations you found. On a clear night it leads you to camp, and the dark does not slow you.",0,-1,-1,-1,0),
        new ItemDef("Tenger gyümölcsei fazék","Seafood pot","Rák és kagyló egy fazékban, tűzön rotyogva.","Crab and shellfish in one pot, simmering over the fire.",0,0,35,5,0),
        new ItemDef("Gombás tojásrántotta","Mushroom omelette","Tojás és fehér gomba, serpenyőben összesütve.","Eggs and white mushroom, fried together in a pan.",0,0,25,-1,0),
        new ItemDef("Kígyós burgonyapörkölt","Snake and potato stew","Kígyóhús burgonyával, sűrű pörköltnek főzve.","Snake meat with potato, cooked into a thick stew.",0,0,40,-1,0),
    };

    record RecipeDef(int item,int context,int[][] ingredients,int[][] tools) {}
    private static int[][] pairs(int... values){
        int[][] out=new int[values.length/2][2];
        for(int i=0;i<out.length;i++){out[i][0]=values[2*i];out[i][1]=values[2*i+1];}
        return out;
    }
    // Context -1 = anywhere; otherwise the placed structure must be near.
    // Original ids: 0 mango, 1 coconut, 3 stone, 6 vine, 7 dry grass,
    // 8 branch, 11 log, 12 sailcloth, 16 campfire, 20 clay, 24 banana,
    // 37 planks, 38 bamboo, 40 brown fish, 50 barrel, 76 knife,
    // 78 saw, 80 compass, 87 pot, 91 rope, 94 raft, 96 machete.
    static final RecipeDef[] RECIPES = {
        new RecipeDef(CHARCOAL,16,pairs(8,2,7,1),pairs()),
        new RecipeDef(COIR,-1,pairs(1,1),pairs(76,1)),
        new RecipeDef(DRIED_FISH,DRYING_RACK,pairs(40,1,7,1),pairs()),
        new RecipeDef(SMOKED_FISH,16,pairs(40,1,CHARCOAL,1),pairs()),
        new RecipeDef(PRESERVED_FRUIT,DRYING_RACK,pairs(0,1,24,1),pairs()),
        new RecipeDef(HERB_TEA,16,pairs(HERB,2,RAINWATER,1),pairs(87,1)),
        new RecipeDef(RAIN_COLLECTOR,-1,pairs(38,3,12,1,91,1),pairs()),
        new RecipeDef(DRYING_RACK,-1,pairs(38,4,91,1),pairs()),
        new RecipeDef(BIG_CHEST,-1,pairs(37,4,RESIN,1,13,2),pairs(77,1)),
        new RecipeDef(HAMMOCK,-1,pairs(12,1,91,2,COIR,2),pairs()),
        new RecipeDef(FISH_TRAP,-1,pairs(38,3,COIR,1,3,1),pairs()),
        new RecipeDef(LANTERN,-1,pairs(20,1,RESIN,2,COIR,1),pairs()),
        new RecipeDef(REPAIR_KIT,-1,pairs(13,2,COIR,1,RESIN,1),pairs()),
        new RecipeDef(WATER_SKIN,-1,pairs(29,1,RESIN,1,91,1),pairs(86,1)),
        new RecipeDef(SHELTER,-1,pairs(11,4,12,2,91,2,RESIN,1),pairs(5,1)),
        new RecipeDef(SAIL_RAFT,94,pairs(12,1,38,2,91,2),pairs()),
        new RecipeDef(NAV_KIT,-1,pairs(80,1,23,1,LANTERN,1),pairs()),
        new RecipeDef(SIGNAL_PART,-1,pairs(13,4,RESIN,1,CHARCOAL,1),pairs(77,1)),
        new RecipeDef(EXPEDITION_PACK,-1,pairs(DRIED_FISH,2,WATER_SKIN,1,LANTERN,1),pairs()),
        // The campfire asks for no tool to be lit either.
        new RecipeDef(TORCH,-1,pairs(Exposure.BRANCH,1,Exposure.DRY_GRASS,1),pairs()),
        new RecipeDef(SALT_PAN,-1,pairs(20,2,37,1),pairs()),
        new RecipeDef(SALTED_FISH,16,pairs(40,1,SALT,1),pairs()),
        new RecipeDef(SALTED_MEAT,16,pairs(44,1,SALT,1),pairs()),
        new RecipeDef(HONEY_TEA,16,pairs(HERB_TEA,1,HONEY,1),pairs(87,1)),
        new RecipeDef(CARVED_BIRD,-1,pairs(8,1),pairs(76,1)),
        new RecipeDef(CARVED_GOAT,-1,pairs(8,2),pairs(76,1)),
        new RecipeDef(CARVED_SHIP,-1,pairs(37,1,8,1),pairs(76,1)),
    };

    static boolean isStructure(int id){
        return id==RAIN_COLLECTOR||id==DRYING_RACK||id==BIG_CHEST||id==HAMMOCK
            ||id==FISH_TRAP||id==SHELTER||id==SAIL_RAFT||id==SALT_PAN;
    }
    private ExpansionCatalog() {}
}
