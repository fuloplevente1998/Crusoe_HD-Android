package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Magnifying and dragging the open map. */
public class MapPanTest {
    private static final float WINDOW=600;

    @Test public void twoFingersMagnifyAroundWhatIsBetweenThem(){
        MapPan pan=new MapPan();
        pan.down(150,150);
        pan.pinch(100,150,200,150,0,0,WINDOW);
        pan.pinch(50,150,250,150,0,0,WINDOW);
        assertEquals(1200,pan.side(WINDOW),.5);
        // The map's point under (150,150) is still there.
        assertEquals(.25,(150-pan.left(0,WINDOW))/pan.side(WINDOW),.001);
        assertFalse(pan.tapped());
    }

    @Test public void theMapAlwaysCoversItsWindow(){
        MapPan pan=new MapPan();
        pan.down(300,300);
        pan.drag(500,500,WINDOW);
        assertEquals("nothing to drag while it is whole",0,pan.left(0,WINDOW),.001);
        pan.pinch(250,300,350,300,0,0,WINDOW);
        pan.pinch(0,300,900,300,0,0,WINDOW);
        assertEquals(MapPan.MOST*WINDOW,pan.side(WINDOW),.5);
        pan.down(300,300);
        pan.drag(9000,9000,WINDOW);
        assertEquals(0,pan.left(0,WINDOW),.001);
        pan.drag(-9000,-9000,WINDOW);
        assertEquals(WINDOW-pan.side(WINDOW),pan.top(0,WINDOW),.001);
    }

    @Test public void aFingerThatStaysPutTaps(){
        MapPan pan=new MapPan();
        pan.down(100,100);
        pan.drag(105,108,WINDOW);
        assertTrue(pan.tapped());
        pan.drag(140,100,WINDOW);
        assertFalse(pan.tapped());
    }
}
