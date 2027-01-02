package hu.crusoe.standalone;

/**
 * The finger that landed on the free left half of the world and may become the stick. It does once it
 * has moved a little or been held for a moment; then the middle of the stick is where it landed.
 */
final class FloatingStick {
    /** How far the finger slips, in view units, and how long it is held, before it is the stick. */
    private static final float SLIP=24;
    private static final long HOLD_NANOS=150_000_000;
    private int pointer=-1;
    private float x,y,lastX,lastY;
    private long landedAt;

    boolean active(){return pointer>=0;}
    boolean is(int id){return pointer>=0&&pointer==id;}
    int pointer(){return pointer;}
    float x(){return x;}
    float y(){return y;}
    float lastX(){return lastX;}
    float lastY(){return lastY;}

    void land(int id,float atX,float atY){pointer=id;x=lastX=atX;y=lastY=atY;landedAt=System.nanoTime();}
    void clear(){pointer=-1;}
    /** The finger lifted or was taken by a pinch. */
    void release(int id){if(is(id))pointer=-1;}
    /** Held long enough to be the stick. */
    boolean held(){return pointer>=0&&System.nanoTime()-landedAt>=HOLD_NANOS;}
    /** The finger is now here: true when it has slipped far enough to be the stick. */
    boolean slipped(float atX,float atY){
        lastX=atX;lastY=atY;
        return Math.hypot(atX-x,atY-y)>SLIP;
    }
}
