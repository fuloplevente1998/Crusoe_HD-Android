package hu.crusoe.standalone;

/** What the action buttons offer beside a thing on the map. */
final class CampActions {
    private CampActions(){}

    /** Name of the plain "use this" button, or null when the thing only has
     * buttons of its own. Placed camp gear is picked up with PACK_TENT: a
     * second "Felvétel" here would only show a message. */
    static String label(GameEngine engine,int target,int tool){
        int item=engine.objectAt(target);
        if(engine.canRestAt(target))return "Pihenés";
        if(engine.waters.holds(target))return "Vizet veszek";
        if(item==ExpansionCatalog.FISH_TRAP||item==ExpansionCatalog.SALT_PAN||item==ExpansionCatalog.TREASURE)return "Használat";
        if(item==18||item==84)return "Építés";
        if(GameEngine.isWorkshop(item))return "Készítés";
        if(item==11)return "Favágás";
        if(item==GameEngine.PIRATE_SHIP)return "Eredmény";
        if(tool>0)return "Használat";
        // The barrel of the abandoned reef camp stays where it is and holds a note.
        if(engine.inReef()&&target==QuietReef.CAMP_BARREL_TILE&&item==50)return "Megnézés";
        return GameEngine.isMovableCampItem(item)?null:"Felvétel";
    }

    /** The fire he can cook on: the one he stands at, or one within reach of
     * the roasting spit or pot he stands at. -1 when there is none. */
    static int fire(GameEngine engine,int target){
        if(engine.canCookAt(target))return target;
        int item=target<0?-1:engine.objectAt(target);
        if(item!=GameEngine.ROASTING_SPIT_ITEM&&item!=GameEngine.POT_ITEM)return -1;
        for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++){
            int x=(int)engine.x+dx,y=(int)engine.y+dy;
            if(x>=0&&y>=0&&x<engine.mapSize()&&y<engine.mapSize()&&engine.canCookAt(y*180+x))return y*180+x;
        }
        return -1;
    }
}
