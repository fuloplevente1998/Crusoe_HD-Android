package hu.crusoe.standalone;

/** Placed-item classification behind the building-ground rules: which
 * items count as movable camp gear and which items stand on dry building
 * ground once placed. Pure functions of the item id — no engine state —
 * split out of GameEngine as the first step of its decomposition.
 * GameEngine keeps one-line delegates under the original names, so every
 * existing caller is unchanged. */
final class BuildingGround {
    private BuildingGround(){}

    /** Placed camp gear Levi can pick up and set down elsewhere. Buildings
     * (hut, campfire, flag) and vessels stay put; the reef story barrel is
     * part of that scene and cannot be packed. */
    static boolean isMovableCampItem(int id){
        return id==GameEngine.SINGLE_BED_ITEM||id==GameEngine.DOUBLE_BED_ITEM||id==GameEngine.ROASTING_SPIT_ITEM
            ||id==GameEngine.POT_ITEM||id==50||id==60||id==34||id==117||id==88
            ||id==ExpansionCatalog.RAIN_COLLECTOR||id==ExpansionCatalog.DRYING_RACK
            ||id==ExpansionCatalog.BIG_CHEST||id==ExpansionCatalog.HAMMOCK
            ||id==ExpansionCatalog.FISH_TRAP||id==ExpansionCatalog.SHELTER||id==ExpansionCatalog.SALT_PAN;
    }

    /** Items that stand on dry building ground once placed: the tent,
     * movable camp gear and every crafted structure that funnels through
     * nearbyBuildingSite(). Vessels belong on the water — the raft, the
     * pirate ship and the sail raft are never building-ground items. */
    static boolean standsOnBuildingGround(int id){
        if(id==GameEngine.PIRATE_SHIP||id==GameEngine.RAFT_ITEM||id==ExpansionCatalog.SAIL_RAFT)return false;
        return id==GameEngine.TENT_ITEM||isMovableCampItem(id)
            ||id==10||id==15||id==GameEngine.CAMPFIRE_ITEM||id==34||id==50||id==60
            ||id==82||id==85||id==87||id==88||id==117
            ||ExpansionCatalog.isStructure(id);
    }
}
