package hu.crusoe.standalone;

import android.graphics.RectF;

/** Maps the fixed game field (20..700, 0..640) and controls into the safe display area. */
final class HarvestLayout {
    final RectF action=new RectF(),back=new RectF();
    float left,top,sx,sy,stickX,stickY,side;

    void update(float width,float height,boolean net){
        if(width>height){
            // Preserve the artwork's aspect ratio and leave room for both thumbs.
            sx=sy=Math.min((width-456)/680,height/640);
            left=width/2-360*sx;
            top=(height-640*sy)/2;
            side=Math.min(328,left+20*sx);
            stickX=side/2;
            stickY=height-146;
            action.set(width-side+14,stickY-51,width-14,stickY+51);
            back.set(width-172,16,width-14,92);
        }else{
            sx=1;
            sy=Math.max(320,Math.min(1040,height-480))/640f;
            left=0;
            top=205;
            stickX=128;
            stickY=height-153;
            action.set(net?30:300,height-210,net?690:694,height-122);
            back.set(570,0,width,90);
        }
    }

    float fieldX(float x){return (x-left)/sx;}
    float fieldY(float y){return (y-top)/sy;}
}
