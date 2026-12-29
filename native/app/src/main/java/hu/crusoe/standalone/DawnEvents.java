package hu.crusoe.standalone;

/** What the sea brings while the island sleeps: one event at each dawn. */
final class DawnEvents {
    private static final int[] FRUIT={0,24,25,27}, SHELLS={67,71,72,66}, SNAILS={65,64,68};
    private DawnEvents(){}

    /**
     * One gentle dynamic-world event per dawn, deterministic by day and
     * recorded so a reload cannot replay it. Events only add supplies or
     * information; they never remove anything or block a route.
     */
    static void arrive(GameEngine game){
        if(game.expansion.lastEventDay==game.day)return;
        game.expansion.lastEventDay=game.day;
        int kind=1+(int)Math.floorMod(game.day*1103515245L+12345,8);
        game.expansion.lastEventKind=kind;
        // The same kind comes back every eight days, with something else each time.
        int turn=game.day/8;
        switch(kind){
            case ExpansionState.EVENT_CRATE->{
                // What was in it lies there loose: a rope and a plank.
                boolean rope=spawnOnShore(game,Homestead.ROPE),plank=spawnOnShore(game,37);
                if(rope||plank)game.say("Éjjel egy széttört láda sodródott partra a közelben. Szedd össze, ami benne volt.");
            }
            case ExpansionState.EVENT_FRUIT->{
                if(spawnOnShore(game,FRUIT[turn%FRUIT.length]))game.say("A parti fákon érett gyümölcs jelent meg.");
            }
            case ExpansionState.EVENT_BIRDS->{
                spawnOnShore(game,SNAILS[turn%SNAILS.length]);
                game.say("Madárraj húzott át a sziget fölött; a part mentén tollak és csigaházak maradtak.");
            }
            case ExpansionState.EVENT_FISH->game.say("Ma különösen gazdag a haljárás a part menti vizekben.");
            case ExpansionState.EVENT_WRECK->{
                if(turn%2==1){
                    if(spawnOnShore(game,13))game.say("Szögekkel teli roncsdarab sodródott partra.");
                }else if(spawnOnShore(game,37))game.say("Új roncsdarab, deszkák sodródtak partra.");
            }
            case ExpansionState.EVENT_SHELL->{
                if(spawnOnShore(game,SHELLS[turn%SHELLS.length]))game.say("Apálykor kagylók maradtak a homokban.");
            }
            case ExpansionState.EVENT_BOTTLE->game.say(game.finds.tell()?"Palackpostát vetett partra a víz: egy régi rajzot. Bejelöltem a helyet a térképen."
                :"Palackpostát vetett partra a víz: „A köd mögött világítótorony áll. A fénye hazavezet.”");
            case ExpansionState.EVENT_SHIP->game.say(game.expansion.endgame(ExpansionState.END_LIGHTHOUSE)
                ?"Távoli hajó fényei látszottak az éjjel; a világítótorony fénye felé tartott."
                :"Távoli hajó fényei látszottak az éjjel, de jelzés nélkül továbbhaladt.");
            default->{}
        }
    }
    /** Place an item on a free passable tile near the player, if any. */
    private static boolean spawnOnShore(GameEngine game,int item){
        byte[] world=game.currentObjects();
        for(int r=4;r<=8;r++)
            for(int yy=Math.max(0,(int)game.y-r);yy<=Math.min(game.mapSize()-1,(int)game.y+r);yy++)
                for(int xx=Math.max(0,(int)game.x-r);xx<=Math.min(game.mapSize()-1,(int)game.x+r);xx++){
                    int tile=yy*180+xx;
                    if(world[tile]==0&&!Gaps.onWay(game,tile)&&game.passable(xx,yy)&&game.mapTile(GameData.TERRAIN,xx,yy)==0){
                        world[tile]=(byte)(item+1);return true;
                    }
                }
        return false;
    }

    /** The beach gets one new sailcloth, unless the last one still lies there. */
    static void restoreSailcloth(GameEngine game){
        byte cloth=(byte)(GameEngine.SAILCLOTH_ITEM+1);
        byte[] original=game.data.layers[GameData.OBJECTS];
        if(original[GameEngine.SAILCLOTH_SITE]!=cloth)return;
        // A spare copy may still be waiting on a neighboring tile from a previous dawn.
        for(byte item:game.objects)if(item==cloth)return;
        int playerTile=!game.inIsland()?-1:(int)game.y*180+(int)game.x;
        if(game.objects[GameEngine.SAILCLOTH_SITE]==0&&playerTile!=GameEngine.SAILCLOTH_SITE){
            game.objects[GameEngine.SAILCLOTH_SITE]=cloth;
            return;
        }

        // Old saves may have a building on the original beach tile.
        int col=GameEngine.SAILCLOTH_SITE%180,row=GameEngine.SAILCLOTH_SITE/180;
        for(int yy=row-1;yy<=row+1;yy++){
            for(int xx=col-1;xx<=col+1;xx++){
                int tile=yy*180+xx;
                if(tile!=playerTile&&original[tile]==0&&game.objects[tile]==0&&!IslandTrail.reservedForTrail(xx,yy)
                    &&!game.waterTile(GameEngine.Area.ISLAND,xx,yy)&&game.passable(GameEngine.Area.ISLAND,game.objects,xx,yy,game.hour)){
                    game.objects[tile]=cloth;
                    return;
                }
            }
        }
    }
}
