package hu.crusoe.standalone;

/**
 * Where the camera of the 3D view stands in a minigame: `look` is the way back
 * from the target, `lift` and `zoom` as IslandCamera takes them. Far enough to
 * see the water with him on it, and from his other side in another round.
 */
record FieldShot(float look,float lift,float zoom) {
    static FieldShot of(HarvestGame game,float px,float py,boolean wide){
        float x=game.pool!=null?game.pool.x():game.targetTile%180+.5f,y=game.pool!=null?game.pool.y():game.targetTile/180+.5f;
        if(game.tool==HarvestGame.COCONUT){
            // A palm farther off is low enough for a closer look.
            float off=Math.max(0,Math.min(1,((float)Math.hypot(px-x,py-y)-1.5f)/2));
            return new FieldShot(Palm.behind(game.targetTile,px,py,game.side),.06f,(wide?1.12f:.98f)-(wide?.20f:.10f)*off);
        }
        // A little from the side, so that he does not stand before his target.
        boolean net=game.tool==HarvestGame.NET;
        float look=(float)Math.atan2(px-x,py-y)+game.side*(net?.30f:.34f);
        return net?new FieldShot(look,wide?.95f:.60f,wide?.94f:1.02f):new FieldShot(look,wide?.44f:.34f,wide?.85f:.96f);
    }
}
