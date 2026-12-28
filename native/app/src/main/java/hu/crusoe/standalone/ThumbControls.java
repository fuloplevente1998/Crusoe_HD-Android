package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import java.util.List;

/**
 * Kétkezes irányítás: a bal hüvelykujj alatt a mozgás karja, a képernyő többi
 * részén húzva a kamera fordul és emelkedik, jobbra lent egy nagy gomb a
 * legfontosabb művelettel, körülötte ívben a többi. A műveletek, a feltételeik
 * és a koppintásos útkeresés ugyanaz, mint a klasszikus irányításnál (GameView).
 */
final class ThumbControls {
    static final float MAIN=56, SMALL=38;
    /** The middles of the small buttons, seen from the big one. */
    private static final float[] ARC={-172,15, -139,-105, -31,-170, -290,-30, -258,-150, -150,-228, -385,-100, -300,-262};
    private static final float TAP_SLOP=16, STICK=76;
    private static final long TAP_MS=230;
    private final GameView view;
    private final IslandHud hud;
    private float width,height,stickX,stickY;
    private boolean wide;
    // The stick settles under the thumb that lands beside it.
    private float restX,restY,stickStartX,stickStartY;
    private long stickDown;
    private boolean stickMoved;
    private int thumb=-1;
    private float startX,startY,lastX,lastY;
    private boolean dragging,onHud;
    private GameView.WorldAction pressed;

    ThumbControls(GameView view,IslandHud hud){this.view=view;this.hud=hud;}

    void layout(float width,float height){
        this.width=width;this.height=height;
        wide=width>height;
        restX=wide?122:112;restY=height-(wide?122:215);
        if(view.joyPointer<0){stickX=restX;stickY=restY;}
    }

    void reset(){
        thumb=-1;dragging=false;pressed=null;
        stickX=restX;stickY=restY;
    }

    /** After a pick-up the walk goes on: only the finger on the button is done. */
    void release(){thumb=-1;dragging=false;pressed=null;}
    /** The pinch takes over a finger that began to look round or to walk. */
    void release(int pointer){
        if(pointer==thumb)release();
        if(view.joyPointer<0){stickX=restX;stickY=restY;}
    }

    float mainX(){return width-(wide?170:123);}
    float mainY(){return height-(wide?122:215);}
    /** The torch has a place of its own: it is there as long as he has one, and never moves. */
    private float torchX(){return wide?width-58:mainX();}
    private float torchY(){return height-(wide?66:76);}
    private float smallX(int slot){return mainX()+ARC[slot*2];}
    private float smallY(int slot){return mainY()+ARC[slot*2+1];}

    /** The action of the big button: a blow at an attacker beside him, the bow while
     *  one comes near or he picked an animal, otherwise the nearest thing. Without a
     *  bow the hunt only explains what is missing. Packing up a tent and the torch stay small. */
    static int main(GameEngine game,List<GameView.WorldAction> actions){
        for(int i=0;i<actions.size();i++)if(actions.get(i).tool()==GameView.STRIKE)return i;
        for(int i=0;i<actions.size();i++){
            GameView.WorldAction action=actions.get(i);
            if(action.tool()==HarvestGame.BOW&&game.combat.armed()&&(game.combat.drawing||game.combat.threat(3)==action.target()
                    ||game.selected==action.target()))return i;
        }
        for(int i=0;i<actions.size();i++)if(actions.get(i).tool()!=GameView.PACK_TENT&&actions.get(i).tool()!=GameView.SWITCH&&actions.get(i).tool()!=GameView.REST)return i;
        return -1;
    }

    GameView.WorldAction at(float x,float y){
        view.updateWorldActions();
        List<GameView.WorldAction> actions=view.worldActions;
        int main=main(view.activity.engine,actions);
        if(main>=0&&Math.hypot(x-mainX(),y-mainY())<=MAIN+12)return actions.get(main);
        GameView.WorldAction found=null;
        double closest=SMALL+14;
        for(int i=0,slot=0;i<actions.size()&&slot*2<ARC.length;i++){
            if(i==main)continue;
            if(actions.get(i).tool()==GameView.SWITCH){
                if(Math.hypot(x-torchX(),(y-torchY()-9)*.88f)<=closest)return actions.get(i);
                continue;
            }
            // The label below the disc belongs to the button.
            double away=Math.hypot(x-smallX(slot),(y-smallY(slot)-9)*.88f);
            if(away<=closest){closest=away;found=actions.get(i);}
            slot++;
        }
        return found;
    }

    void draw(Canvas c,float travelX,float travelY,float yaw){
        hud.joystick(c,stickX,stickY,view.joyX,view.joyY,travelX,travelY,yaw,view.activity.engine.running());
        if(view.runner.offered()||view.runner.running())hud.runButton(c,stickX,stickY-RunButton.ABOVE,view.runner.running(),view.sceneryTime);
        GameEngine game=view.activity.engine;
        List<GameView.WorldAction> actions=view.worldActions;
        int main=main(game,actions);
        for(int i=0,slot=0;i<actions.size()&&slot*2<ARC.length;i++){
            if(i==main)continue;
            if(actions.get(i).tool()==GameView.SWITCH){button(c,game,actions.get(i),torchX(),torchY(),SMALL,18);continue;}
            button(c,game,actions.get(i),smallX(slot),smallY(slot),SMALL,18);
            slot++;
        }
        if(main<0)return;
        GameView.WorldAction action=actions.get(main);
        button(c,game,action,mainX(),mainY(),MAIN,22);
        String name=view.targetName(action);
        if(name!=null)label(c,name,mainX(),mainY()-MAIN-34,19,Math.min(300,2*(width-mainX()-10)),0xe7102e2e);
    }

    private void button(Canvas c,GameEngine game,GameView.WorldAction action,float x,float y,float radius,float font){
        c.save();
        c.translate(x,y);
        c.scale(pressed!=null&&pressed.equals(action)?.93f:1,pressed!=null&&pressed.equals(action)?.93f:1);
        int item=action.target()>=0?game.objectAt(action.target()):-1;
        hud.actionDisc(c,action.label(),item,radius);
        c.restore();
        boolean drawn=action.tool()==HarvestGame.BOW&&game.combat.drawing;
        label(c,Texts.t(drawn?"Engedd el":action.label()),x,y+radius-10,font,radius*2+46,0xf2102e2e);
    }

    /** A dark pill with its text, `top` is its upper edge. */
    private void label(Canvas c,String text,float x,float top,float font,float most,int color){
        Paint p=view.p;
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(font);
        float size=Math.min(font,font*(most-22)/p.measureText(text));
        p.setTextSize(size);
        float half=Math.max(font+6,p.measureText(text)/2+11);
        x=Math.min(x,width-half-6);
        hud.pill(c,x-half,top,x+half,top+font+10,color);
        p.setShader(null);p.setColor(0xfffff6df);p.setTypeface(GamePanels.BODY);p.setTextSize(size);
        c.drawText(text,x-p.measureText(text)/2,top+5+font*.5f+size*.36f,p);
    }

    boolean onRing(float x,float y){return Math.hypot(x-restX,y-restY)<=110;}
    boolean onStick(float x,float y){
        return onRing(x,y)||x<Math.min(width*.38f,340)&&y>height*(wide?.46f:.62f);
    }

    boolean touch(MotionEvent event,int action,int index,int pointer,float x,float y){
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            boolean busy=view.onHud(x,y)||at(x,y)!=null;
            if(view.joyPointer<0&&!busy&&onStick(x,y)){
                view.joyPointer=pointer;
                view.runner.stop();
                stickDown=event.getEventTime();
                stickStartX=x;stickStartY=y;
                // Close to the drawn stick its middle stays put, so a tap on the rim steers at once.
                stickMoved=Math.hypot(x-restX,y-restY)<=STICK;
                stickX=stickMoved?restX:Math.max(96,x);
                stickY=stickMoved?restY:Math.min(height-96,y);
                steer(x,y);
            }else if(thumb<0){
                thumb=pointer;startX=lastX=x;startY=lastY=y;
                dragging=false;
                pressed=at(x,y);
                view.fight.press(pressed);
                onHud=view.onHud(x,y);
            }
        }else if(action==MotionEvent.ACTION_MOVE){
            int stick=event.findPointerIndex(view.joyPointer);
            if(stick>=0){
                float px=view.touchX(event.getX(stick)),py=view.touchY(event.getY(stick));
                stickMoved|=Math.hypot(px-stickStartX,py-stickStartY)>TAP_SLOP;
                steer(px,py);
            }
            int look=event.findPointerIndex(thumb);
            if(look>=0)look(view.touchX(event.getX(look)),view.touchY(event.getY(look)));
        }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
            if(pointer==view.joyPointer){
                boolean tapped=!stickMoved&&event.getEventTime()-stickDown<TAP_MS;
                view.runner.lift(view.runner.over(view.touchX(event.getX(index))-stickX,view.touchY(event.getY(index))-stickY));
                view.joyPointer=-1;view.joyX=view.joyY=0;
                stickX=restX;stickY=restY;
                if(tapped){view.performClick();view.tap(x,y);}
            }
            if(pointer==thumb){
                GameView.WorldAction chosen=pressed;
                boolean hudTap=onHud,turned=dragging;
                release();
                if(view.fight.release())chosen=null;
                else if(turned)view.rememberCamera();
                else if(Math.hypot(x-startX,y-startY)<40){
                    view.performClick();
                    GameView.WorldAction current=at(x,y);
                    if(chosen!=null&&chosen.equals(current))view.activity.performWorldAction(chosen);
                    else if(chosen==null&&current==null&&hudTap==view.onHud(x,y))view.tap(x,y);
                }
            }
        }
        view.touched();
        return true;
    }

    private void steer(float x,float y){
        float dx=x-stickX,dy=y-stickY,length=(float)Math.hypot(dx,dy),full=Math.max(58,length);
        if(view.runner.over(dx,dy)){view.joyX=0;view.joyY=-1;return;}
        view.joyX=dx/full;view.joyY=dy/full;
    }

    /** The finger turns the view at once, without a jump when the drag begins. */
    private void look(float x,float y){
        if(!dragging){
            double away=Math.hypot(x-startX,y-startY);
            // A press on a button may slip a little more before it becomes a drag.
            if(onHud||view.activity.engine.combat.drawing||!view.canLook()||away<(pressed!=null?34:TAP_SLOP))return;
            dragging=true;pressed=null;
            lastX=x;lastY=y;
        }
        view.look(x-lastX,y-lastY);
        lastX=x;lastY=y;
    }
}
