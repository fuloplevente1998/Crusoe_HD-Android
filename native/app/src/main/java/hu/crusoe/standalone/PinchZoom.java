package hu.crusoe.standalone;

import android.view.MotionEvent;

/**
 * Két ujj a 3D világon: széthúzva közelebb jön a kamera, összecsípve távolodik.
 * Mindkét irányítással működik. A kar, a gombok és a panelek ujjai nem számítanak
 * bele, ezért séta közben is használható, és a másik kézzel mozgatott kart sem zavarja.
 */
final class PinchZoom {
    /** Two fingers that land this close in time pinch even where the stick would wake. */
    private static final long TOGETHER_MS=140;
    private static final float LEAST_SPREAD=60;
    private final GameView view;
    /** The last finger that landed on the free world, and the one that joined it. */
    private int one=-1,two=-1;
    private boolean oneByStick;
    private long landed;
    private float spread,start;

    PinchZoom(GameView view){this.view=view;}

    void reset(){one=two=-1;}
    boolean active(){return two>=0;}

    /** True when the event belongs to the pinch alone. */
    boolean touch(MotionEvent event,int action,int index,int pointer){
        if(action==MotionEvent.ACTION_DOWN)reset();
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            // A third finger has nothing to do until the pinch is over.
            if(active())return true;
            float x=x(event,index),y=y(event,index);
            if(!view.canLook()||view.onHud(x,y)||view.onAction(x,y)||view.onStickRing(x,y))return false;
            boolean byStick=view.nearStick(x,y),together=event.getEventTime()-landed<=TOGETHER_MS;
            int other=one<0?-1:event.findPointerIndex(one);
            if(other>=0&&(together||!byStick&&!oneByStick)){
                two=pointer;
                spread=spread(event);
                start=view.zoom();
                view.releaseFinger(one);
                return true;
            }
            one=pointer;oneByStick=byStick;landed=event.getEventTime();
            return false;
        }
        if(action==MotionEvent.ACTION_MOVE){
            if(active()&&event.findPointerIndex(one)>=0&&event.findPointerIndex(two)>=0)view.setZoom(start*spread/spread(event));
            // The stick under the other hand moves in the same event.
            return false;
        }
        if(pointer!=one&&pointer!=two)return false;
        boolean pinched=active();
        reset();
        if(pinched)view.rememberCamera();
        // The finger that stays down does not take over the view: it would jump.
        return pinched;
    }

    private float x(MotionEvent event,int index){return view.touchX(event.getX(index));}
    private float y(MotionEvent event,int index){return view.touchY(event.getY(index));}
    private float spread(MotionEvent event){
        int a=event.findPointerIndex(one),b=event.findPointerIndex(two);
        return Math.max(LEAST_SPREAD,(float)Math.hypot(x(event,a)-x(event,b),y(event,a)-y(event,b)));
    }
}
