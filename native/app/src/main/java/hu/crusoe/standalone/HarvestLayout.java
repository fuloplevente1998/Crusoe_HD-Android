package hu.crusoe.standalone;

import android.graphics.RectF;

/** Maps the fixed game field (20..700, 0..640) and controls into the safe display area. */
final class HarvestLayout {
    final RectF action=new RectF(),back=new RectF(),panel=new RectF();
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
            // Fit the field between the instructions and controls without stretching it.
            float available=height-480;
            sx=sy=Math.min((width-40)/680,available/640);
            left=width/2-360*sx;
            top=205+(available-640*sy)/2;
            stickX=128;
            float margin=Math.max(10,(height-1230)/2);
            panel.set(8,margin,width-8,height-margin);
            float controls=Math.min(height,panel.bottom+25);
            stickY=controls-153;
            action.set(net?30:300,controls-210,net?690:694,controls-122);
            back.set(556,margin+4,width-16,margin+86);
        }
    }

    float fieldX(float x){return (x-left)/sx;}
    float fieldY(float y){return (y-top)/sy;}
}
