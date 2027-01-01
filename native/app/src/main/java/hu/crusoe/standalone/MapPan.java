package hu.crusoe.standalone;

/**
 * How far the open map is magnified and which part of it is in its window: two
 * fingers magnify, one finger drags. The window is a square; the drawn map is
 * the window's side times the magnification, and always covers the window.
 */
final class MapPan {
    static final float MOST=4;
    /** A finger that moved no further than this has tapped, not dragged. */
    private static final float SLOP=14;

    private float zoom=1,x=.5f,y=.5f;   // the map's point (0..1) in the middle of the window
    private float startX,startY,lastX,lastY,span;
    private boolean moved;

    void reset(){zoom=1;x=y=.5f;moved=false;span=0;}
    boolean magnified(){return zoom>1;}

    /** The drawn map's side and left or top edge, for a window at that place. */
    float side(float window){return window*zoom;}
    float left(float windowLeft,float window){return windowLeft+window/2-x*window*zoom;}
    float top(float windowTop,float window){return windowTop+window/2-y*window*zoom;}

    void down(float px,float py){startX=lastX=px;startY=lastY=py;moved=false;span=0;}

    void drag(float px,float py,float window){
        if(!moved&&Math.hypot(px-startX,py-startY)<=SLOP)return;
        moved=true;
        x-=(px-lastX)/side(window);y-=(py-lastY)/side(window);
        lastX=px;lastY=py;
        keep();
    }

    /** Both fingers, in the window's coordinates: what lies between them stays between them. */
    void pinch(float ax,float ay,float bx,float by,float windowLeft,float windowTop,float window){
        float midX=(ax+bx)/2,midY=(ay+by)/2,apart=(float)Math.hypot(bx-ax,by-ay);
        if(span>0&&apart>0){
            float atX=(lastX-left(windowLeft,window))/side(window),atY=(lastY-top(windowTop,window))/side(window);
            zoom=Math.max(1,Math.min(MOST,zoom*apart/span));
            x=atX-(midX-windowLeft-window/2)/side(window);
            y=atY-(midY-windowTop-window/2)/side(window);
            keep();
        }
        span=apart;lastX=midX;lastY=midY;
        moved=true;
    }

    /** The mouse wheel: the point under the cursor stays under the cursor, as with a pinch. */
    void wheel(float px,float py,float windowLeft,float windowTop,float window,float factor){
        float atX=(px-left(windowLeft,window))/side(window),atY=(py-top(windowTop,window))/side(window);
        zoom=Math.max(1,Math.min(MOST,zoom*factor));
        x=atX-(px-windowLeft-window/2)/side(window);
        y=atY-(py-windowTop-window/2)/side(window);
        keep();
    }

    /** One of two fingers lifted: the one left drags on from where it is. */
    void rest(float px,float py){span=0;lastX=px;lastY=py;}

    /** Whether the finger that is lifting only tapped. */
    boolean tapped(){return !moved;}

    private void keep(){
        float half=.5f/zoom;
        x=Math.max(half,Math.min(1-half,x));
        y=Math.max(half,Math.min(1-half,y));
    }
}
