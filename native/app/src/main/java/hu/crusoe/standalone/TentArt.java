package hu.crusoe.standalone;

import android.graphics.Canvas;

/** The tent from the inside in 2D. See native/planning/LIVING_SEA.md. */
class TentArt {
    void draw(Canvas c,HutRoom room,GameEngine game,float width,float height,float clock,Runnable hero){
        c.drawColor(0xff2a2418);
        c.save();c.translate(width/2,height/2);hero.run();c.restore();
    }
}
