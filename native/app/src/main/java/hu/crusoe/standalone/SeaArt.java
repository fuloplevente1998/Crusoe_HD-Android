package hu.crusoe.standalone;

import android.graphics.Canvas;

/** The living sea, Friday's canoe and the furnished hut in 2D. See native/planning/LIVING_SEA.md. */
class SeaArt {
    /** Scenes. */
    static final int BOTTLE=0, TURTLE=1, PADDLE=2, WRECK=3, REPAIR=4, OUTING=5, ROOM=6;

    void place(Canvas c,int kind,int a,int b,float x,float y,float clock){}
    void company(Canvas c,int kind,float shown,float x,float y,float clock){}
    void mate(Canvas c,float x,float y,float clock){}
    void icon(Canvas c,int kind,int a,float x,float y,float size){}
    void badge(Canvas c,int medal,boolean earned,float x,float y,float size){}
    void scene(Canvas c,int scene,int a,float width,float height){}
}
