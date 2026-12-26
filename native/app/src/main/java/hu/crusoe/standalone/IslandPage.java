package hu.crusoe.standalone;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.webkit.WebView;

/** The page of the 3D view. On a 120 Hz screen the HUD is drawn when a picture is asked for, and
 *  the picture is often done one refresh later: Android then puts the whole screen together twice,
 *  and the pictures follow each other 8 or 25 ms apart instead of 17. With `together` a picture
 *  that is early waits for the next beat (FramePace) and comes with the HUD (Beat). */
@SuppressLint("ViewConstructor")
final class IslandPage extends WebView {
    /** Which picture waits. Pure, for FramePaceTest. */
    static final class Beat {
        boolean together;
        private boolean closed,held;
        private int due,behind;
        private long drawnAt=-1;

        /** True when the picture may go to the screen now. Otherwise open() tells about it. */
        boolean pass(){
            if(!closed)return true;
            held=true;
            return false;
        }
        void drawn(long refresh){drawnAt=refresh;if(due>0)due--;}
        /** The HUD is drawn and the next picture asked for. While one is late nothing is held up,
         *  until a picture reaches the screen in the same drawing as the HUD again. */
        void sent(boolean paced,long refresh){
            // Two pictures may reach the screen as one, and then the count would stay behind.
            if(due==0)behind=0;
            else if(++behind>30)due=behind=0;
            closed=together&&paced&&(due==0||drawnAt==refresh);
            due=Math.min(2,due+1);
        }
        /** The next refresh is the beat. True when a picture has been waiting for it. */
        boolean open(){
            boolean waited=held;
            closed=held=false;
            return waited;
        }
    }
    private final Beat beat=new Beat();
    /** From one picture on the screen to the next, only while it is measured. */
    final PerfMeter shown=new PerfMeter();
    private long shownAt;

    IslandPage(Context context){super(context);}

    void together(boolean on){beat.together=on;}
    /** Called while the HUD is drawn; the page under it has been drawn before. */
    void sent(boolean paced){beat.sent(paced,getDrawingTime());}
    void open(){if(beat.open())super.postInvalidateOnAnimation();}

    // Chromium asks for a new drawing with these two when a picture is done. The first calls
    // come from the constructor of View, before there is a beat.
    @Override public void invalidate(){if(beat==null||beat.pass())super.invalidate();}
    @Override public void postInvalidateOnAnimation(){if(beat==null||beat.pass())super.postInvalidateOnAnimation();}

    @Override protected void onDraw(Canvas canvas){
        // The same for everything drawn in one refresh.
        long now=getDrawingTime()*1_000_000;
        beat.drawn(getDrawingTime());
        if(shown.running&&shownAt!=0)shown.record(now-shownAt);
        shownAt=now;
        super.onDraw(canvas);
    }
}
