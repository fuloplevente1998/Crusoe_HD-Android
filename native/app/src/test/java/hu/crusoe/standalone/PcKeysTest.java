package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;
import org.junit.Test;

/** The PC keyboard state: WASD and the arrows steer, Shift runs, letters are left alone otherwise. */
public class PcKeysTest {

    private static void key(PcKeys keys,int code,int action){
        assertTrue(keys.event(code,action));
    }

    @Test public void wSteersUpAndReleaseStops(){
        PcKeys keys=new PcKeys();
        key(keys,KeyEvent.KEYCODE_W,KeyEvent.ACTION_DOWN);
        assertTrue(keys.active());
        assertEquals(0,keys.x(),.001f);
        assertEquals(-1,keys.y(),.001f);
        key(keys,KeyEvent.KEYCODE_W,KeyEvent.ACTION_UP);
        assertFalse(keys.active());
        assertEquals(0,keys.y(),.001f);
    }

    @Test public void arrowsSteerToo(){
        PcKeys keys=new PcKeys();
        key(keys,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.ACTION_DOWN);
        assertEquals(1,keys.x(),.001f);
        key(keys,KeyEvent.KEYCODE_DPAD_DOWN,KeyEvent.ACTION_DOWN);
        assertEquals(.7071f,keys.x(),.001f);
        assertEquals(.7071f,keys.y(),.001f);
    }

    @Test public void diagonalIsNormalised(){
        PcKeys keys=new PcKeys();
        key(keys,KeyEvent.KEYCODE_W,KeyEvent.ACTION_DOWN);
        key(keys,KeyEvent.KEYCODE_A,KeyEvent.ACTION_DOWN);
        assertEquals(-.7071f,keys.x(),.001f);
        assertEquals(-.7071f,keys.y(),.001f);
        assertEquals(1,Math.hypot(keys.x(),keys.y()),.001);
    }

    @Test public void opposingKeysCancel(){
        PcKeys keys=new PcKeys();
        key(keys,KeyEvent.KEYCODE_W,KeyEvent.ACTION_DOWN);
        key(keys,KeyEvent.KEYCODE_S,KeyEvent.ACTION_DOWN);
        assertEquals(0,keys.y(),.001f);
        key(keys,KeyEvent.KEYCODE_S,KeyEvent.ACTION_UP);
        assertEquals(-1,keys.y(),.001f);
    }

    @Test public void shiftIsRunNotSteering(){
        PcKeys keys=new PcKeys();
        key(keys,KeyEvent.KEYCODE_SHIFT_LEFT,KeyEvent.ACTION_DOWN);
        assertTrue(keys.run());
        assertFalse(keys.active());
        key(keys,KeyEvent.KEYCODE_SHIFT_LEFT,KeyEvent.ACTION_UP);
        assertFalse(keys.run());
    }

    @Test public void otherKeysAndMovesAreNotConsumed(){
        PcKeys keys=new PcKeys();
        assertFalse(keys.event(KeyEvent.KEYCODE_X,KeyEvent.ACTION_DOWN));
        assertFalse(keys.event(KeyEvent.KEYCODE_W,KeyEvent.ACTION_MULTIPLE));
        assertFalse(keys.active());
    }

    @Test public void resetClearsEverything(){
        PcKeys keys=new PcKeys();
        key(keys,KeyEvent.KEYCODE_D,KeyEvent.ACTION_DOWN);
        key(keys,KeyEvent.KEYCODE_SHIFT_RIGHT,KeyEvent.ACTION_DOWN);
        keys.reset();
        assertFalse(keys.active());
        assertFalse(keys.run());
    }
}
