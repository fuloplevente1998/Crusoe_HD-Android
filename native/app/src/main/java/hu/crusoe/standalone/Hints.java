package hu.crusoe.standalone;

/** Where a thing is to be had: said beside every missing thing, and on the Journal's "Mit hol találok?" page. */
final class Hints {
    /** The pages of the Journal: tools, what the ship needs, materials. */
    static final String[] TITLES={"Szerszámok","A hajóhoz","Alapanyagok","Gyógyfüvek és ízek"};
    static final int[][] PAGES={{76,89,78,77,96,92,97,86},{22,23,79,80},
        {12,13,3,8,6,7,11,38,20,39,35,98,21,93,4,44,68,64,65,70,72,ExpansionCatalog.RESIN,ExpansionCatalog.HERB,ExpansionCatalog.RAINWATER},
        {ExpansionCatalog.HERB,ExpansionCatalog.HERB_TEA,ExpansionCatalog.HONEY_TEA,ExpansionCatalog.HONEY,ExpansionCatalog.SALT,ExpansionCatalog.GOAT_CHEESE,ExpansionCatalog.VAKHAL,ExpansionCatalog.GUANO}};
    private static final int ROD=14, NET=83, BOW=81;

    private Hints() {}

    /** The nearest one on the main island, or -1. */
    static int nearest(GameEngine game,int item){
        if(!game.inIsland()||item<0)return -1;
        int found=-1;double best=Double.MAX_VALUE;
        for(int i=0;i<180*180;i++)if(game.objectAt(i)==item){
            double away=Math.hypot(i%180+.5-game.x,i/180+.5-game.y);
            if(away<best){best=away;found=i;}
        }
        return found;
    }
    /** In the player's language, or empty. */
    static String of(GameEngine game,int item){
        if(game.campAmount(item)>0)return Texts.t("A tábori tárolóban van.");
        GameData.Item thing=game.data.items[item];
        String how=special(item);
        if(!how.isEmpty())how=Texts.t(how);
        else{
            GameData.Recipe recipe=game.data.recipe(item);
            int tool=thing.attributes[0],catcher=thing.attributes[2];
            if(recipe!=null)how=recipe.context<0?Texts.t("Te készítheted el, bárhol."):Texts.t("Te készítheted el itt")+": "+Texts.t(game.data.items[recipe.context].name)+".";
            else if(catcher==ROD||catcher==NET)how=Texts.t(catcher==ROD?"Horgászbottal foghatod a parton.":"Hálóval foghatod a sekély víznél.");
            else if(catcher==BOW)how=Texts.t("Íjjal ejtheted el.");
            else if(tool>0&&game.inventory[tool]==0)how=Texts.t("Kell hozzá")+": "+Texts.t(game.data.items[tool].name)+".";
        }
        int near=nearest(game,item);
        String where="";
        if(near>=0)where=Texts.t("Legközelebb")+": "+game.finds.way(near)+".";
        else if(game.inIsland()&&game.data.recipe(item)==null&&ResourceRespawn.isRecurringResource(item+1))
            where=Texts.t("Most nincs a szigeten, hajnalban újra terem.");
        return where.isEmpty()||how.isEmpty()?where+how:where+" "+how;
    }
    private static String special(int item){
        return switch(item){
            case 12->"A kezdőparton 04:00-kor új vitorlavásznat sodor partra a víz.";
            case 21->"Puskaporral robbantsd fel. A térkép sziklajellel mutatja.";
            case 22,86,92,96,97->"Tutajjal közelítsd meg, és köss ki mellette.";
            case 23->"Óriásrönk zárja el, fűrésszel vágd át.";
            case 79->"Tutajjal köss ki az északi parton. A mellette álló sziklát robbantsd fel.";
            case 80->"Az út az északkeleti öbölből indul. Két sziklát kell felrobbantanod hozzá.";
            case ExpansionCatalog.RESIN->"Barlangokban és a Ködszigeten találsz, ott fejsze kell hozzá.";
            case ExpansionCatalog.HERB->"A Ködszigeten terem, bozótvágó kell hozzá.";
            case ExpansionCatalog.RAINWATER->"Az esővízgyűjtőből és a hordóból vehetsz, eső után is.";
            case ExpansionCatalog.SALT->"A sólepárló adja a parton: napos napokon só marad benne.";
            case ExpansionCatalog.HONEY,ExpansionCatalog.WAX->"Vadkaptárból gyűjtheted az erdőben, füstölő fáklyával a kézben.";
            case ExpansionCatalog.VAKHAL->"A barlang földalatti tavában foghatod horgászbottal.";
            case ExpansionCatalog.GUANO->"A barlang mélyén, a földalatti tónál gyűjtheted.";
            case ExpansionCatalog.GOAT_CHEESE->"A karámnál érlelheted a reggeli fejés tejéből.";
            default->"";
        };
    }
}
