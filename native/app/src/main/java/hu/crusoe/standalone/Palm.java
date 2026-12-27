package hu.crusoe.standalone;

/** A coconut palm of the map: which one is thrown at, and where its crown is in the 3D view. */
final class Palm {
    /** So many tiles away the coconuts can be hit from. */
    static final float THROW=3.5f;
    private Palm(){}

    /** The one he picked, or the nearest; -1 without one in reach. */
    static int nearest(GameEngine game){
        if(game.coconutPalm(game.selected)&&game.near(game.selected,THROW))return game.selected;
        int best=-1,r=(int)THROW+1;
        double distance=THROW;
        for(int y=Math.max(0,(int)game.y-r);y<=Math.min(game.mapSize()-1,(int)game.y+r);y++)
            for(int x=Math.max(0,(int)game.x-r);x<=Math.min(game.mapSize()-1,(int)game.x+r);x++){
                double away=Math.hypot(x+.5-game.x,y+.5-game.y);
                if(away<=distance&&game.coconutPalm(y*180+x)){distance=away;best=y*180+x;}
            }
        return best;
    }

    /** The heart of the leaning crown in tiles, as `crown` in art/island/world.js counts it. */
    static double[] heart(int tile){
        final double unit=2.56;
        int x=tile%180,y=tile/180;
        double r=fraction(Math.sin(38.1*x+73.79*y)*43758.5453),angle=r*Math.PI*2,scale=.74+.28*r;
        double seed=fraction(x*unit*.27639+y*unit*.82719)-.5,dx=1.48+3.2*seed,dy=.166+1.2*seed;
        return new double[]{x+.5+(dx*Math.cos(angle)+dy*Math.sin(angle))*scale/unit,
            y+.5+(dy*Math.cos(angle)-dx*Math.sin(angle))*scale/unit};
    }
    private static double fraction(double value){return value-Math.floor(value);}

    /** The way from the crown to him, for the camera behind his back. Under the very
     *  crown the trunk shows the way. */
    static float behind(int tile,float px,float py,int side){
        double[] heart=heart(tile);
        double x=px-heart[0],y=py-heart[1],away=Math.hypot(x,y),tx=px-tile%180-.5,ty=py-tile/180-.5,trunk=Math.max(.01,Math.hypot(tx,ty));
        double near=Math.max(0,1-away/1.2);
        x+=tx/trunk*near*1.5;y+=ty/trunk*near*1.5;
        // A step aside, to the one or the other side, so that he does not stand before it.
        return (float)(Math.atan2(x,y)+side*Math.min(.42,.7/Math.max(.6,away)));
    }
}
