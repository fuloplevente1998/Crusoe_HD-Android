package hu.crusoe.standalone;

import java.util.function.BooleanSupplier;

class RestAds {
    boolean enabled(){return false;}
    void privacy(GameActivity activity){}
    void request(GameActivity activity,BooleanSupplier ready,Runnable reward,Runnable done){done.run();}
}
