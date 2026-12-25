package hu.crusoe.standalone;

import android.view.WindowInsets;
import org.robolectric.Robolectric;

/**
 * The game started on a plain screen. Robolectric keeps telling the size of the
 * status and navigation bar after they have been hidden (FullScreen.java), a
 * phone does not. FullScreenTest has the screens with a camera hole.
 */
final class BarePhone {
    private BarePhone(){}
    static GameActivity launch(){
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.panels.dispatchApplyWindowInsets(plain());
        return activity;
    }
    /** No bars, no hole, square corners. The builder writes the corners into an
     *  object that every later builder of the same run starts from, so they are
     *  taken back one by one. */
    static WindowInsets plain(){
        WindowInsets.Builder insets=new WindowInsets.Builder();
        for(int corner=0;corner<4;corner++)insets.setRoundedCorner(corner,null);
        return insets.build();
    }
}
