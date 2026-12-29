package hu.crusoe.standalone;

import android.graphics.Canvas;
import java.io.IOException;
import java.util.List;

/** The hut from the inside on the screen: its buttons, its 2D picture, and the dark moment at the door. */
final class RoomView {
    /** Targets of GameView.ROOM. */
    static final int OUT=0, DOWN=1, TURN=2, CANCEL=3, CRAFT=4, MEDALS=5, FURNISH=6, TALK=7, SEARCH=8, DOOR=9, LIFT=10, FISH=11, GUANO=12, LAMP=30, SHUTTERS=31;
    /** Room for the big button and the small ones around it. */
    private static final int MOST=4;
    private static final int DARK=0x07120f;
    private final GameView view;
    private RoomArt art;
    private TentArt tent;
    private HutRoom known;
    private int changes;
    private float outside;
    final Crossing crossing;
    private final Doorway doorway=new Doorway();
    RoomView(GameView view){this.view=view;crossing=new Crossing(view);}

    private HutRoom room(){return view.activity.engine.homestead.room;}
    private CaveRoom cave(){return view.activity.engine.finds.cave;}
    boolean inside(){return room().inside()||cave().inside();}
    boolean busy(){return room().busy()||cave().busy()||crossing.busy();}
    void out(){room().out();cave().out();}
    /** He could walk into the cave he stands at. */
    boolean atCave(){
        GameEngine game=view.activity.engine;
        return game.storyAction()==Discoveries.CAVE_ACTION&&solid()&&game.finds.hasLight();
    }
    /** Seen in 3D, or on the way to it. */
    private boolean solid(){return view.island!=null&&view.island.overheadAlpha()<255;}
    /** What stands for the door on the buttons: that of a cave. */
    boolean cavern(){return cave().inside()||!room().inside()&&view.activity.engine.storyAction()==Discoveries.CAVE_ACTION;}
    /** Where he is, in tiles: on the island, or in the room. */
    float atX(){return cave().inside()?cave().islandX():room().inside()?room().x*HutRoom.CELL:view.activity.engine.x;}
    float atY(){return cave().inside()?cave().islandZ():room().inside()?room().y*HutRoom.CELL:view.activity.engine.y;}
    /** In the 3D view, and with a light, he walks into the cave he stands at. */
    boolean enterCave(){
        if(view.island==null||view.island.overheadAlpha()==255||!view.activity.engine.finds.hasLight())return false;
        cave().go();
        return true;
    }

    void actions(List<GameView.WorldAction> into){
        GameEngine game=view.activity.engine;
        HutRoom room=room();
        if(busy())return;
        if(cave().inside()){
            if(cave().atFind())into.add(action(SEARCH,"Átkutatás"));
            if(cave().atLake())into.add(action(FISH,"Horgászás"));
            if(cave().atGuano())into.add(action(GUANO,"Guanógyűjtés"));
            if(cave().atMouth())into.add(action(OUT,"Kilépés"));
            if(game.exposure.canLightTorch())into.add(new GameView.WorldAction(GameView.TORCH,-1,"Fáklya"));
            return;
        }
        if(room.held()>=0){
            into.add(action(DOWN,"Lerakás"));
            if(room.turns())into.add(action(TURN,"Forgatás"));
            into.add(action(CANCEL,"Mégsem"));
            return;
        }
        int hut=room.place().tile();
        if(room.atDoor())into.add(action(OUT,"Kilépés"));
        // Only the 3D room has a door to close. It takes the place of no other button.
        boolean door=room.atDoor()&&!room.tent()&&solid();
        if(door)into.add(action(DOOR,room.shut()?"Ajtó kinyitása":"Ajtó becsukása"));
        if(room.atGuest())into.add(action(TALK,"Beszélgetés"));
        if((room.near(HutRoom.BED)||!room.place().has(HutRoom.BED))&&game.interactionTarget()==hut&&game.canRestAt(hut))
            into.add(new GameView.WorldAction(GameView.INTERACT,hut,"Pihenés"));
        if((room.atChest()||room.near(HutRoom.SHELF))&&game.canOpenCampStorage(hut))
            into.add(new GameView.WorldAction(GameView.CAMP_STORAGE,hut,"Tároló"));
        if(room.near(HutRoom.TABLE))into.add(action(CRAFT,"Készítés"));
        if(room.near(HutRoom.TROPHIES))into.add(action(MEDALS,"Eredmények"));
        int thing=room.beside();
        while(into.size()>MOST+(door?1:0)-(thing>=0?2:1))into.remove(into.size()-1);
        // For the night. Neither takes the place of another button, nor that of the big one.
        if(room.atShutters())into.add(action(SHUTTERS,room.shutters()?"Ablakok kinyitása":"Zárás éjszakára"));
        if(room.atLamp())into.add(action(LAMP,room.lit()?"Lámpás eloltása":"Lámpás meggyújtása"));
        if(thing>=0)into.add(action(LIFT+thing,"Áthelyezés"));
        into.add(action(FURNISH,"Berendezés"));
    }
    private static GameView.WorldAction action(int what,String label){return new GameView.WorldAction(GameView.ROOM,what,label);}
    /** What the button is about, above it. */
    String name(int what){return what>=LIFT&&what<LIFT+Hut.COUNT?room().place().name(what-LIFT):null;}

    void act(int what){
        GameActivity activity=view.activity;
        GameEngine game=activity.engine;
        HutRoom room=room();
        switch(what){
            case OUT->{if(cave().inside())cave().go();else room.go();}
            case DOOR->{room.swing();activity.sound.play("step_wood",.9f,0,room.shut()?.7f:.85f,0);}
            case SHUTTERS->{room.turnShutters();activity.sound.play("step_wood",1,0,room.shutters()?.6f:.75f,0);}
            case LAMP->{room.turnLamp();activity.sound.play(room.lit()?"fire_light":"put_down",room.lit()?.45f:.35f,0,room.lit()?1.3f:1.5f,0);}
            case SEARCH->FindPanel.inCave(activity);
            case FISH->{
                try{String said=cave().fish(()->activity.saveCurrent(game));if(!said.isEmpty())game.say(said);}
                catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            }
            case GUANO->{
                try{String said=cave().gather(()->activity.saveCurrent(game));if(!said.isEmpty())game.say(said);}
                catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            }
            case DOWN->{
                boolean fits=room.fits();
                try{room.putDown(()->activity.saveCurrent(game));if(fits)activity.sound.play("build",.6f,0,1.1f,0);}
                catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            }
            case TURN->room.turn();
            case CANCEL->room.letGo();
            case CRAFT->activity.crafting();
            case MEDALS->HomesteadPanel.medals(activity);
            case FURNISH->SeaPanel.furnish(activity);
            case TALK->FridayPanel.visit(activity);
            default->{if(what>=LIFT)room.lift(what-LIFT);}
        }
        view.invalidate();
    }

    /** After the game's own step. Returns whether he is walking in the room. */
    boolean tick(float dt,float joyX,float joyY){
        HutRoom room=room();
        CaveRoom cave=cave();
        if(known!=room)crossing.drop();
        crossing.tick(dt);
        if(!inside()&&!busy())walkIn(doorway.ask(view.activity.engine,dt,joyX,joyY,view.joyX,view.joyY,view.island!=null&&view.island.overheadAlpha()<255));
        room.tick(dt,joyX,joyY);
        cave.tick(dt,joyX,joyY);
        // The 2D view has no cave to walk in.
        if(cave.inside()&&(view.island==null||view.island.overheadAlpha()==255))cave.out();
        int now=room.changes+cave.changes;
        if(known!=room){known=room;changes=now;}
        if(changes!=now){
            changes=now;
            if(view.island!=null){
                IslandCamera camera=view.island.camera;
                if(inside()){outside=camera.heading();camera.face(0);}
                else camera.face(outside);
            }
            doorway.hold(view.joyX,view.joyY);
            view.activity.sound.play(cave.inside()?"step_stone":"step_wood",.8f,0,1,0);
        }
        return inside();
    }
    /** What he has walked into, as if the button had been pressed: only his thumb stays on the stick. */
    private void walkIn(int door){
        GameActivity activity=view.activity;
        Homestead home=activity.engine.homestead;
        switch(door){
            case Doorway.HUT->room().go(home.hut);
            case Doorway.TENT->room().go(home.tent);
            case Doorway.CAVE->{if(!enterCave())activity.engine.say(Discoveries.TOO_DARK);}
            case Doorway.RAFT->activity.board(doorway.raft);
            case Doorway.PASSAGE->activity.cross();
            default->{}
        }
    }
    void draw(Canvas c,float width,float height,float clock){
        GameEngine game=view.activity.engine;
        canvas=c;time=clock;
        if(room().tent()){
            if(tent==null)tent=new TentArt(view.world);
            tent.draw(c,room(),game,width,height,clock,hero);
        }else{
            if(art==null)art=new RoomArt(view.world);
            art.draw(c,room(),game,width,height,clock,hero);
        }
    }
    private Canvas canvas;
    private float time;
    private final Runnable hero=this::hero;
    private void hero(){
        GameEngine game=view.activity.engine;
        boolean away=game.playerFacing()>=5&&game.playerFacing()<=7;
        if(away)view.night.held(canvas,game,view.itemArt,0,0,time);
        view.playerArt.walk(canvas,game,0,0);
        if(!away)view.night.held(canvas,game,view.itemArt,0,0,time);
    }
    void shade(Canvas c){
        float dark=Math.max(crossing.shade(),Math.max(room().shade(),cave().shade()));
        if(dark>0)c.drawColor(Math.round(255*dark*dark*(3-2*dark))<<24|DARK);
    }
}
