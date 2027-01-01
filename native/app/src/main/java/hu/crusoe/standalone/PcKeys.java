package hu.crusoe.standalone;

import android.view.KeyEvent;

/**
 * Billentyűzet PC-n (Google Play Games on PC): a WASD és a nyilak ugyanazt a
 * mozgásvektort adják, mint az érintőkar, a Shift a kitolt kar (futás). Tiszta
 * állapotgép Android-felület nélkül, hogy egységteszt fedhesse. A betűk csak
 * akkor jelentenek mozgást, ha nincs szövegmező fókuszban — azt a hívó nézi.
 */
final class PcKeys {
    private boolean up,down,left,right,run;

    /** True, ha az esemény irányítóbillentyű volt; a hívó ilyenkor elfogyasztja. */
    boolean event(int code,int action){
        if(action!=KeyEvent.ACTION_DOWN&&action!=KeyEvent.ACTION_UP)return false;
        boolean held=action==KeyEvent.ACTION_DOWN;
        switch(code){
            case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_DPAD_UP: up=held; return true;
            case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_DPAD_DOWN: down=held; return true;
            case KeyEvent.KEYCODE_A: case KeyEvent.KEYCODE_DPAD_LEFT: left=held; return true;
            case KeyEvent.KEYCODE_D: case KeyEvent.KEYCODE_DPAD_RIGHT: right=held; return true;
            case KeyEvent.KEYCODE_SHIFT_LEFT: case KeyEvent.KEYCODE_SHIFT_RIGHT: run=held; return true;
            default: return false;
        }
    }

    boolean active(){return up||down||left||right;}
    boolean run(){return run;}

    /** A kar kitolása, egységnyi hosszal, mint az érintőkar teljes kitérése. */
    float x(){return axis(right,left);}
    float y(){return axis(down,up);}

    private float axis(boolean plus,boolean minus){
        float v=(plus?1:0)-(minus?1:0);
        return active()&&(x0()!=0&&y0()!=0)?v*.7071f:v;
    }
    private int x0(){return (right?1:0)-(left?1:0);}
    private int y0(){return (down?1:0)-(up?1:0);}

    void reset(){up=down=left=right=run=false;}
}
