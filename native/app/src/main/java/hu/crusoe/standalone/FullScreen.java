package hu.crusoe.standalone;

import android.app.Activity;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.RoundedCorner;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/**
 * The game has the whole screen, standing and lying: no status bar, no
 * navigation bar. A swipe from the edge shows them for a moment. The picture
 * reaches behind the camera hole, the controls stay clear of it.
 */
final class FullScreen {
    private FullScreen(){}

    /** After every return to the game too: the file picker or an ad may have brought the bars back. */
    static void enter(Activity activity){
        Window window=activity.getWindow();
        if(Build.VERSION.SDK_INT>=28){
            WindowManager.LayoutParams how=window.getAttributes();
            int mode=Build.VERSION.SDK_INT>=30?WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                :WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            if(how.layoutInDisplayCutoutMode!=mode){how.layoutInDisplayCutoutMode=mode;window.setAttributes(how);}
        }
        if(Build.VERSION.SDK_INT>=30){
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController bars=window.getDecorView().getWindowInsetsController();
            if(bars!=null){
                bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                bars.hide(WindowInsets.Type.systemBars());
            }
        }else window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            |View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            |View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    /** The margins the controls keep: the camera hole, a keyboard, or bars that would not go. */
    static Rect safe(WindowInsets insets){
        Rect safe=new Rect(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
            insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
        if(Build.VERSION.SDK_INT>=30){
            Insets all=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            grow(safe,all.left,all.top,all.right,all.bottom);
        }else if(Build.VERSION.SDK_INT>=28){
            DisplayCutout hole=insets.getDisplayCutout();
            if(hole!=null)grow(safe,hole.getSafeInsetLeft(),hole.getSafeInsetTop(),hole.getSafeInsetRight(),hole.getSafeInsetBottom());
        }
        // Lying down nothing keeps the panels off the round corners of the glass any more.
        if(Build.VERSION.SDK_INT>=31&&safe.top==0)grow(safe,
            corner(insets,RoundedCorner.POSITION_TOP_LEFT),0,corner(insets,RoundedCorner.POSITION_TOP_RIGHT),0);
        return safe;
    }
    private static void grow(Rect safe,int left,int top,int right,int bottom){
        safe.set(Math.max(safe.left,left),Math.max(safe.top,top),Math.max(safe.right,right),Math.max(safe.bottom,bottom));
    }
    /** So much to the side that a panel with its own margin and round corner is whole. */
    private static int corner(WindowInsets insets,int position){
        RoundedCorner corner=Build.VERSION.SDK_INT>=31?insets.getRoundedCorner(position):null;
        return corner==null?0:corner.getRadius()/5;
    }
}
