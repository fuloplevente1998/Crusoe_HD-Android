package hu.crusoe.standalone;

import android.app.Activity;
import android.view.Display;
import android.view.WindowManager;

/** The 3D view makes sixty pictures a second. A screen that refreshes 120 times puts the window
 *  together up to twice for each of them, and a picture that comes a little late is shown at an odd
 *  moment. Measured on the phone: at 60 Hz 95% of the pictures come within 18 ms, at 120 Hz 23. */
final class ScreenRate {
    private final Activity activity;
    private int wanted;
    ScreenRate(Activity activity){this.activity=activity;}

    /** Sixty pictures a second for the 3D view, or whatever the phone likes. */
    void sixty(boolean on){want(on?60:0);}

    private void want(int hertz){
        if(hertz==wanted)return;
        wanted=hertz;
        Display display=activity.getWindowManager().getDefaultDisplay();
        WindowManager.LayoutParams how=activity.getWindow().getAttributes();
        how.preferredDisplayModeId=hertz==0?0:mode(display.getSupportedModes(),display.getMode(),hertz);
        activity.getWindow().setAttributes(how);
    }

    /** The mode with the size the screen has now. 0, the phone's own choice, when there is none:
     *  then FramePace leaves out refreshes instead. */
    static int mode(Display.Mode[] all,Display.Mode now,int hertz){
        for(Display.Mode mode:all)if(Math.abs(mode.getRefreshRate()-hertz)<1
            &&mode.getPhysicalWidth()==now.getPhysicalWidth()&&mode.getPhysicalHeight()==now.getPhysicalHeight())return mode.getModeId();
        return 0;
    }
}
