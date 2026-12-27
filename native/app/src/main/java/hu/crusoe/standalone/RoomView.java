package hu.crusoe.standalone;

import android.graphics.Canvas;
import java.io.IOException;
import java.util.List;

/** The hut from the inside on the screen: its buttons, its 2D picture, and the dark moment at the door. */
final class RoomView {
    /** Targets of GameView.ROOM. */
    static final int OUT=0, DOWN=1, TURN=2, CANCEL=3, CRAFT=4, MEDALS=5, FURNISH=6, TALK=7, LIFT=10;
    /** Room for the big button and the small ones around it. */
    private static final int MOST=4;
    private static final int DARK=0x07120f;
    private final GameView view;
    private RoomArt art;
    private TentArt tent;
    private HutRoom known;
    private int changes;
    private float outside;
    RoomView(GameView view){this.view=view;}

    private HutRoom room(){return view.activity.engine.homestead.room;}
    boolean inside(){return room().inside();}

    void actions(List<GameView.WorldAction> into){
        GameEngine game=view.activity.engine;
        HutRoom room=room();
        if(room.busy())return;
        if(room.held()>=0){
            into.add(action(DOWN,"Lerakás"));
            if(room.turns())into.add(action(TURN,"Forgatás"));
            into.add(action(CANCEL,"Mégsem"));
            return;
        }
        int hut=room.place().tile();
        if(room.atDoor())into.add(action(OUT,"Kilépés"));
        if(room.atGuest())into.add(action(TALK,"Beszélgetés"));
        if((room.near(HutRoom.BED)||!room.place().has(HutRoom.BED))&&game.interactionTarget()==hut&&game.canRestAt(hut))
            into.add(new GameView.WorldAction(GameView.INTERACT,hut,"Pihenés"));
        if((room.atChest()||room.near(HutRoom.SHELF))&&game.canOpenCampStorage(hut))
            into.add(new GameView.WorldAction(GameView.CAMP_STORAGE,hut,"Tároló"));
        if(room.near(HutRoom.TABLE))into.add(action(CRAFT,"Készítés"));
        if(room.near(HutRoom.TROPHIES))into.add(action(MEDALS,"Eredmények"));
        int thing=room.beside();
        while(into.size()>MOST-(thing>=0?2:1))into.remove(into.size()-1);
        if(thing>=0)into.add(action(LIFT+thing,"Áthelyezés"));
        into.add(action(FURNISH,"Berendezés"));
    }
    private static GameView.WorldAction action(int what,String label){return new GameView.WorldAction(GameView.ROOM,what,label);}
    /** What the button is about, above it. */
    String name(int what){return what>=LIFT?room().place().name(what-LIFT):null;}

    void act(int what){
        GameActivity activity=view.activity;
        GameEngine game=activity.engine;
        HutRoom room=room();
        switch(what){
            case OUT->room.go();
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
        room.tick(dt,joyX,joyY);
        if(known!=room){known=room;changes=room.changes;}
        if(changes!=room.changes){
            changes=room.changes;
            if(view.island!=null){
                IslandCamera camera=view.island.camera;
                if(room.inside()){outside=camera.heading();camera.face(0);}
                else camera.face(outside);
            }
            view.activity.sound.play("step_wood",.8f,0,1,0);
        }
        return room.inside();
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
        float dark=room().shade();
        if(dark>0)c.drawColor(Math.round(255*dark*dark*(3-2*dark))<<24|DARK);
    }
}
