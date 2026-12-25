package hu.crusoe.standalone;

/**
 * Merre visz a kar. Amíg a hüvelykujj egy helyben tartja, Crusoe egyenesen megy
 * tovább, akárhogyan fordul közben a kamera. A lenyomáskor és minden határozott
 * irányváltáskor az éppen látott kép szerint értendő a „fel”.
 */
final class Course {
    /** The thumb has to swing this far before the direction is read afresh, about 20 degrees. */
    static final double SWING=.35;
    private boolean held;
    private float view;
    private double thumb;

    /** The heading of the camera that the stick refers to. */
    float view(boolean stick,float x,float y,float yaw){
        if(!stick||Math.hypot(x,y)<.12){
            held=false;
            return yaw;
        }
        double angle=Math.atan2(x,-y);
        if(!held||Math.abs(Math.IEEEremainder(angle-thumb,2*Math.PI))>SWING){
            held=true;
            thumb=angle;
            view=yaw;
        }
        return view;
    }
}
