package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The mouse wheel on the open map: it magnifies around the cursor and never past the pinch limits. */
public class MapPanWheelTest {
    private static final float WINDOW=672;

    @Test public void wheelMagnifies(){
        MapPan pan=new MapPan();
        assertEquals(WINDOW,pan.side(WINDOW),.01f);
        pan.wheel(336,336,0,0,WINDOW,2);
        assertEquals(WINDOW*2,pan.side(WINDOW),.01f);
        assertTrue(pan.magnified());
    }

    @Test public void pointUnderCursorStays(){
        MapPan pan=new MapPan();
        float px=140,py=500;
        float beforeX=(px-pan.left(0,WINDOW))/pan.side(WINDOW);
        float beforeY=(py-pan.top(0,WINDOW))/pan.side(WINDOW);
        pan.wheel(px,py,0,0,WINDOW,1.6f);
        float afterX=(px-pan.left(0,WINDOW))/pan.side(WINDOW);
        float afterY=(py-pan.top(0,WINDOW))/pan.side(WINDOW);
        assertEquals(beforeX,afterX,.001f);
        assertEquals(beforeY,afterY,.001f);
    }

    @Test public void wheelOutStopsAtWholeMap(){
        MapPan pan=new MapPan();
        pan.wheel(336,336,0,0,WINDOW,3);
        pan.wheel(336,336,0,0,WINDOW,.1f);
        assertEquals(WINDOW,pan.side(WINDOW),.01f);
    }

    @Test public void wheelInStopsAtPinchLimit(){
        MapPan pan=new MapPan();
        pan.wheel(336,336,0,0,WINDOW,100);
        assertEquals(WINDOW*MapPan.MOST,pan.side(WINDOW),.01f);
    }
}
