package hu.crusoe.standalone;

/**
 * What he walks into without a button: the door of his hut or tent, the mouth of a cave, his raft, the shore, and the
 * passage between two waters. He has to keep walking at it for a moment, so whoever only passes by stays outside, and
 * the next one waits until the stick has let go or turned, or he has gone some way. Nothing of it is saved.
 */
final class Doorway {
    static final int NONE=0,HUT=1,TENT=2,CAVE=3,RAFT=4,PASSAGE=5;
    /** Seconds he walks at a door, and pushes against his raft or the shore. */
    static final float LEAN=.14f,PUSH=.35f;
    /** From the middle of a home, a cave or the buoy, in tiles: half the width of the way in, and how far before it. */
    private static final float DOOR=.38f,MOUTH=.6f,BEFORE=1.32f,BUOY=.85f,AWAY=1.6f,GONE=1.5f;
    /** How much the raft or his feet still get on in a second when something is in the way. */
    private static final float STUCK=.35f;

    private GameEngine known;
    private int area,wish;
    private float leaned,lastX,lastY;
    /** The way the stick pointed at the last door, and how far he has come since. */
    private float heldX,heldY,far;
    private boolean held,crossed;
    /** The raft he pushes against. */
    int raft=-1;

    /** After a door, whichever way he took it: the same push does not lead on through the next one. */
    void hold(float stickX,float stickY){
        held=true;heldX=stickX;heldY=stickY;leaned=far=0;
    }

    /**
     * One step of the game. `push` is the way he goes on the island, `stick` the same as his thumb has it on the
     * screen: the camera may turn at a door, the thumb has not. A cave is only walked into where `caves` says so.
     */
    int ask(GameEngine game,float dt,float pushX,float pushY,float stickX,float stickY,boolean caves){
        if(known!=game||area!=game.areaId()){
            // Where a game goes on and where a passage has led is no way back at once.
            known=game;area=game.areaId();crossed=true;
            hold(stickX,stickY);
        }
        float push=(float)Math.hypot(pushX,pushY),gone=(float)Math.hypot(game.x-lastX,game.y-lastY);
        lastX=game.x;lastY=game.y;
        if(crossed&&buoy(game)>AWAY)crossed=false;
        if(held){
            float stick=(float)Math.hypot(stickX,stickY);
            if((far+=gone)<GONE&&stick>.12f&&(stickX*heldX+stickY*heldY)>.5f*stick*Math.hypot(heldX,heldY))return NONE;
            held=false;
        }
        int now=push>.3f&&dt>0&&!game.isDead()?before(game,pushX/push,pushY/push,gone<STUCK*dt,caves):NONE;
        if(now!=wish){wish=now;leaned=0;}
        if(now==NONE)return NONE;
        leaned+=dt;
        if(leaned<(now==RAFT?PUSH:now==PASSAGE?0:LEAN))return NONE;
        if(now==PASSAGE)crossed=true;
        hold(stickX,stickY);
        return now;
    }

    private static float buoy(GameEngine game){
        int tile=game.passageTile();
        return (float)Math.hypot(game.x-tile%180-.5,game.y-tile/180-.5);
    }
    private int before(GameEngine game,float wayX,float wayY,boolean stuck,boolean caves){
        if(game.afloat()){
            if(!crossed&&game.atSeaPassage()&&buoy(game)<BUOY)return PASSAGE;
            raft=-1;
            int shore=stuck?beside(game,wayX,wayY):-1;
            return shore>=0&&shore==game.landingTile()?RAFT:NONE;
        }
        if(game.inIsland()){
            Homestead home=game.homestead;
            // The hut and the tent stand a little askew (live.js), each with its door to the south.
            if(home.hut.action()==Hut.ENTER&&faces(game,home.hut.tile(),HutWalls.TURN,DOOR,wayX,wayY))return HUT;
            if(home.tent.action()==Hut.ENTER&&faces(game,home.tent.tile(),TENT_TURN,DOOR,wayX,wayY))return TENT;
            int cave=caves?game.finds.nearCave():-1;
            if(cave>=0&&faces(game,Discoveries.caveTile(cave),0,MOUTH,wayX,wayY))return CAVE;
        }
        if(!stuck)return NONE;
        raft=beside(game,wayX,wayY);
        int item=raft<0?-1:game.objectAt(raft);
        return (item==GameEngine.RAFT_ITEM||item==ExpansionCatalog.SAIL_RAFT)&&game.raftRequirement(raft).isEmpty()?RAFT:NONE;
    }
    static final double TENT_TURN=.64;
    /** Whether he stands before the door of what is on this tile and walks at it. */
    private static boolean faces(GameEngine game,int tile,double most,float half,float wayX,float wayY){
        double turn=Math.sin(tile)*most,sin=Math.sin(turn),cos=Math.cos(turn),dx=game.x-tile%180-.5,dy=game.y-tile/180-.5;
        double across=dx*cos-dy*sin,along=dx*sin+dy*cos;
        return Math.abs(across)<half&&along>.4&&along<BEFORE&&-(wayX*sin+wayY*cos)>.7;
    }
    /** The tile he pushes against, or -1. */
    private static int beside(GameEngine game,float wayX,float wayY){
        boolean across=Math.abs(wayX)>Math.abs(wayY);
        if(Math.max(Math.abs(wayX),Math.abs(wayY))<.8f)return -1;
        int x=(int)game.x+(across?wayX<0?-1:1:0),y=(int)game.y+(across?0:wayY<0?-1:1);
        return x<0||y<0||x>=game.mapSize()||y>=game.mapSize()?-1:y*180+x;
    }
}
