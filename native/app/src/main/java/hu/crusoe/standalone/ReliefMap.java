package hu.crusoe.standalone;

import android.graphics.*;

/** A north-up relief layer. Only static terrain is baked, never items or player state. */
final class ReliefMap {
    private static final int SIDE=720;
    // Same tile order as the classic map. Light falls from the north-west.
    private static final int[] COLOR={
        0xfff4d28a,0xff78a441,0xffbd733f,0xff718236,0xff60dec7,0xff14b7bd,0xff066786,0xff999174,
        0xffc7a969,0xff438636,0xff975531,0xff20532a,0xff167e76,0xff116673,0xff073c57,0xff624834};
    private static final int[] HEIGHT={2,5,11,8,0,0,0,14,2,7,16,10,0,0,0,20};
    private Bitmap source,relief;

    Bitmap terrain(GameEngine game,Bitmap classic,Bitmap objects){
        // The classic bitmap changes with the area and the ford's tide.
        if(source==classic)return relief;
        int n=game.mapSize();
        int[] tiles=new int[n*n],height=new int[n*n],colors=new int[n*n];
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            int i=y*n+x;
            int tile=game.inCove()?DriftwoodCove.terrainArt(x,y,game.coveLowTide()):game.mapTile(GameData.TERRAIN,x,y);
            tiles[i]=tile&15;
            int h=HEIGHT[tiles[i]];
            height[i]=h==0?0:h+((noise(x,y)&7)*h)/16;
        }
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            int i=y*n+x;
            int west=height[x==0?i:i-1],east=height[x==n-1?i:i+1];
            int north=height[y==0?i:i-n],south=height[y==n-1?i:i+n];
            int light=height[i]==0?(north+south+west+east>0?40:0)
                    :Math.max(-61,Math.min(52,5*(east+south-west-north)));
            colors[i]=shade(COLOR[tiles[i]],light);
        }
        Bitmap base=Bitmap.createBitmap(colors,n,n,Bitmap.Config.ARGB_8888);
        Bitmap result=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(result);
        Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
        c.drawBitmap(base,null,new Rect(0,0,SIDE,SIDE),paint);
        base.recycle();
        float unit=(float)SIDE/n;
        Rect cell=new Rect();
        RectF dest=new RectF();
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            int seed=noise(x,y);
            float cx=(x+.5f)*unit,cy=(y+.5f)*unit;
            if(height[y*n+x]==0){
                if((seed&7)==0){
                    paint.setColor(0x54b8fff6);
                    c.drawOval(cx-2,cy-.5f,cx+3,cy+.6f,paint);
                }
                continue;
            }
            int decor=game.mapTile(GameData.DECOR,x,y);
            int rock=game.mapTile(GameData.ROCKS,x,y);
            boolean cliff=rock>0&&rock<50;
            boolean palms=decor==5||decor==13||decor==18||decor==21||decor==22||decor==49;
            boolean grove=tiles[y*n+x]==9||tiles[y*n+x]==11;
            if(!cliff&&!palms&&!(grove&&(seed&3)==0))continue;
            int sprite=cliff?1:palms?0:4;
            int w=objects.getWidth()/4,h=objects.getHeight()/4;
            cell.set(sprite%4*w,sprite/4*h,(sprite%4+1)*w,(sprite/4+1)*h);
            float span=Math.min(34,unit*2.6f+((seed>>>4)&7));
            float tall=span*(cliff?.62f:palms?1.12f:.7f);
            paint.setColor(0x45212b15);
            c.drawOval(cx-span*.32f,cy-span*.12f,cx+span*.57f,cy+span*.24f,paint);
            dest.set(cx-span/2,cy-tall+unit*.25f,cx+span/2,cy+unit*.25f);
            paint.setColor(Color.WHITE);
            c.drawBitmap(objects,cell,dest,paint);
        }
        source=classic;
        relief=result;
        return result;
    }

    private static int noise(int x,int y){
        int value=x*73856093^y*19349663;
        return value^(value>>>13);
    }
    private static int shade(int rgb,int light){
        return Color.rgb(channel(Color.red(rgb)+light),channel(Color.green(rgb)+light),channel(Color.blue(rgb)+light));
    }
    private static int channel(int v){return Math.max(0,Math.min(255,v));}
}
