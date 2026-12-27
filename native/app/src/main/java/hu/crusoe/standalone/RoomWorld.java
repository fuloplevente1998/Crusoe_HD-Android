package hu.crusoe.standalone;

import android.graphics.*;

/**
 * What the rooms share with the island outside, so that they plainly lie on it: the painted ground, the plants and
 * stones of the map, and the pictures of the things he knows from there. GameView draws the ground from the same paints.
 */
final class RoomWorld {
    /** Cells of objects.png. */
    static final int PALM=0,STONES=1,FERN=4;
    private static final float TILE=48;
    /** Crusoe is drawn so much larger in a room, and the island around it with him. */
    static final float NEARER=1.46f;
    /** Dots of the largest picture of the surroundings. */
    private static final float MOST=1100000;
    final ItemArt items;
    /** For each kind of ground its texture, fading toward the edges of a tile. */
    final Paint[] ground=new Paint[16];
    /** The roughness of the painted things: multiplies what is under it. */
    private final Paint rough=new Paint();
    private BitmapShader grain;
    private final Bitmap objects;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect from=new Rect();
    private final RectF to=new RectF();

    /** The terrain is not needed after this. */
    RoomWorld(Bitmap terrain,Bitmap objects,ItemArt items){
        this.objects=objects;this.items=items;
        Bitmap mask=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888);
        Paint maskPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        maskPaint.setShader(new RadialGradient(24,24,34,new int[]{0xbaffffff,0x00ffffff},new float[]{.2f,1},Shader.TileMode.CLAMP));
        new Canvas(mask).drawRect(0,0,48,48,maskPaint);
        for(int i=0;i<16;i++){
            int l=(i%4)*terrain.getWidth()/4,t=(i/4)*terrain.getHeight()/4;
            int r=((i%4)+1)*terrain.getWidth()/4,b=((i/4)+1)*terrain.getHeight()/4;
            Bitmap tile=Bitmap.createBitmap(terrain,l,t,r-l,b-t);
            BitmapShader detail=new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            Matrix matrix=new Matrix();matrix.setScale(.6f,.6f);detail.setLocalMatrix(matrix);
            BitmapShader fade=new BitmapShader(mask,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);tp.setAlpha(125);
            tp.setShader(new ComposeShader(detail,fade,PorterDuff.Mode.DST_IN));ground[i]=tp;
            if(i==ROUGH){
                grain=new BitmapShader(tile,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);rough.setShader(grain);
                // Bright and nearly without colour: from about .8 to 1.
                float k=1.15f,o=.955f*255-k*71;
                rough.setColorFilter(new ColorMatrixColorFilter(new float[]{.3f*k,.59f*k,.11f*k,0,o+2,.3f*k,.59f*k,.11f*k,0,o-2,.3f*k,.59f*k,.11f*k,0,o-10,0,0,0,0,255}));
                rough.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));
            }
        }
    }
    private static final int ROUGH=10;
    /** Wood has its grain along, cloth and straw are rough all over. */
    void roughen(Canvas c,RectF where,boolean wood){
        Matrix matrix=new Matrix();matrix.setScale(wood?1.1f:.42f,wood?.2f:.34f);grain.setLocalMatrix(matrix);c.drawRect(where,rough);
    }

    // ---- the plants of the map

    static boolean palm(int decoration){return decoration==5||decoration==13||decoration==18||decoration==21||decoration==22||decoration==49;}
    static int cell(int decoration){
        return switch(decoration){
            case 68,69->9;
            case 50,51,52->12;
            case 55,58,65->1;
            case 56,57,62,63->2;
            case 35->8;
            default->palm(decoration)?PALM:FERN;
        };
    }
    static float size(int decoration){return palm(decoration)?148:decoration==35?110:decoration==68||decoration==69?108:76;}

    /** x is its middle and y its foot, as on the map. */
    void sprite(Canvas c,int cell,float x,float y,float wide,float high,ColorFilter filter){
        int w=objects.getWidth(),h=objects.getHeight();
        from.set(cell%4*w/4,cell/4*h/4,(cell%4+1)*w/4,(cell/4+1)*h/4);to.set(x-wide/2,y-high,x+wide/2,y);
        p.setColorFilter(filter);c.drawBitmap(objects,from,to,p);
    }

    // ---- the island around the room

    /**
     * The real neighbourhood of that tile, drawn as on the map, for a view of width by height units of the screen.
     * A room of l to r and t to b stands on it with its middle over the tile; s, left and top are those of the room.
     */
    Bitmap around(GameEngine game,int tile,float width,float height,float s,float left,float top,float l,float t,float r,float b){
        float k=Math.min(1,(float)Math.sqrt(MOST/(width*height)));
        Bitmap picture=Bitmap.createBitmap(Math.max(1,Math.round(width*k)),Math.max(1,Math.round(height*k)),Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(picture);c.scale(k,k);c.translate(left,top);c.scale(s,s);c.translate((l+r)/2,(t+b)/2);c.scale(NEARER,NEARER);
        // From here on in the measure of the map, 0,0 at the middle of the room, which is the middle of its tile.
        int size=game.mapSize(),hx=tile%180,hy=tile/180,ground=dry(game,hx,hy);
        float hw=(r-l)/2/NEARER,hh=(b-t)/2/NEARER,x0=(-left/s-(l+r)/2)/NEARER,y0=(-top/s-(t+b)/2)/NEARER,x1=x0+width/s/NEARER,y1=y0+height/s/NEARER;
        int first=(int)Math.floor(x0/TILE)-2,last=(int)Math.ceil(x1/TILE)+2,above=(int)Math.floor(y0/TILE)-2,below=(int)Math.ceil(y1/TILE)+4;
        int wide=last-first+1,high=below-above+1;
        int[] colors=new int[wide*high];byte[] cells=new byte[wide*high];
        for(int j=0;j<high;j++)for(int i=0;i<wide;i++){
            int dx=first+i,dy=above+j,xx=hx+dx,yy=hy+dy;
            // The room is larger than the tile it stands on: under and beside it is the ground of the tile.
            boolean near=Math.abs(dx)*TILE<hw+TILE*.8f&&Math.abs(dy)*TILE<hh+TILE*.8f;
            int cell=near?ground:xx<0||yy<0||xx>=size||yy>=size?6:game.mapTile(GameData.TERRAIN,xx,yy)&15;
            cells[j*wide+i]=(byte)cell;colors[j*wide+i]=MapImages.PALETTE[cell];
        }
        p.setColorFilter(null);
        to.set((first-.5f)*TILE,(above-.5f)*TILE,(last+.5f)*TILE,(below+.5f)*TILE);c.drawBitmap(Bitmap.createBitmap(colors,wide,high,Bitmap.Config.ARGB_8888),null,to,p);
        c.save();c.translate(-TILE/2,-TILE/2);
        for(int j=0;j<high;j++)for(int i=0;i<wide;i++){float x=(first+i)*TILE,y=(above+j)*TILE;c.drawRect(x,y,x+TILE,y+TILE,ground(cells[j*wide+i]));}
        c.restore();
        // The shadow of the walls falls to the right, as that of all things.
        p.setColor(0x66201408);p.setMaskFilter(new BlurMaskFilter(16,BlurMaskFilter.Blur.NORMAL));c.drawRect(-hw+4,-hh+8,hw+16,hh-34,p);p.setMaskFilter(null);p.setColor(0xffffffff);
        for(int j=0;j<high;j++)for(int i=0;i<wide;i++){
            int dx=first+i,dy=above+j,xx=hx+dx,yy=hy+dy;
            if(xx<0||yy<0||xx>=size||yy>=size)continue;
            int decoration=game.mapTile(GameData.DECOR,xx,yy),rock=game.mapTile(GameData.ROCKS,xx,yy);
            boolean stones=decoration==0&&rock>0&&rock<50&&game.boulder(xx,yy)&&!(game.inIsland()&&IslandTrail.hasFootbridge(xx,yy))&&game.objectAt(yy*180+xx)<0;
            if(decoration<=0&&!stones)continue;
            float grown=stones?65:size(decoration),tall=stones?60:grown*(palm(decoration)?1.2f:1),x=dx*TILE,y=(dy+.5f)*TILE;
            // Nothing grows under the room, and nothing before it may be cut off by its wall.
            if(Math.abs(x)<hw+grown*.32f&&y>-hh+6&&y-tall<hh+6)continue;
            sprite(c,stones?STONES:cell(decoration),x,y,grown,tall,null);
        }
        return picture;
    }
    private Paint ground(int cell){return ground[cell&15];}
    /** The ground he has built on, or sand where the map has water. */
    private static int dry(GameEngine game,int x,int y){
        int cell=game.mapTile(GameData.TERRAIN,x,y)&15;return cell>=4&&cell<=6||cell>=12&&cell<=14?0:cell;
    }
}
