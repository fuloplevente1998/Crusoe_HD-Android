package hu.crusoe.standalone;

import java.util.function.BooleanSupplier;

class RestAds {
    boolean enabled(){return false;}
    // No AdMob is configured in this build, so the long rest can be skipped
    // in all releases instead of waiting out the timer. A live-ads variant
    // must return false here so the reward cannot be bypassed.
    boolean freeSkip(){return true;}
    void privacy(GameActivity activity){}
    void request(GameActivity activity,BooleanSupplier ready,Runnable reward,Runnable done){done.run();}
}
