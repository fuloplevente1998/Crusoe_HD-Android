package hu.crusoe.standalone;

import android.graphics.Canvas;

/** The hut from the inside in 2D. See native/planning/LIVING_SEA.md. */
class RoomArt {
    void draw(Canvas c,HutRoom room,GameEngine game,float width,float height,float clock,Runnable hero){
        c.drawColor(0xff2a1c12);
        float cell=Math.min(width/8,height/8);
        c.save();
        c.translate(width/2+(room.x-3.5f)*cell,height/2+(room.y-2.5f)*cell);
        hero.run();
        c.restore();
    }
}
