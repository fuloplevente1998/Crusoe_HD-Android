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
        activity.panels.dispatchApplyWindowInsets(new WindowInsets.Builder().build());
        return activity;
    }
}
