package hu.crusoe.standalone;

import android.graphics.*;

/** The second wave on the 2D map: the wild hives, the rope bridges and the tide pools of the reef. */
final class NovaView {
    private static final int DARK=0xff33200f, ROPE=0xffc9a466, PLANK=0xff9a6a3a, PLANK_LIT=0xffbb8850;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private final ItemArt art;
    NovaView(ItemArt art){this.art=art;p.setStrokeCap(Paint.Cap.ROUND);}

    /** (x,y): the middle of the lower edge of its tile, `tile` its side, `time` in seconds. */
    void onTile(Canvas c,GameEngine game,int at,float x,float y,float tile,float time){
        if(game.inIsland()){
            int hive=WildHive.hiveAt(at);
            if(hive>=0)hive(c,x+tile*.2f,y-tile*1.05f,WildHive.ready(game,hive),time);
            int site=RopeBridges.siteAt(at);
            if(site>=0){
                boolean built=RopeBridges.built(game,site);
                if(at==RopeBridges.deckTile(site)){if(built)deck(c,x,y-tile/2,tile);}
                else if(!built)post(c,x+(at<RopeBridges.deckTile(site)?1:-1)*tile*.3f,y-tile*.3f);
            }
        }else if(game.inReef()&&DriftwoodCove.lowTide(game.hour))
            for(int i=0;i<QuietReef.POOL_TILES.length;i++)if(QuietReef.POOL_TILES[i]==at)pool(c,x,y-tile*.45f,game.story.poolSearched(i),i,time);
    }
    private void dot(Canvas c,float x,float y,float rx,float ry,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);box.set(x-rx,y-ry,x+rx,y+ry);c.drawOval(box,p);}
    private void line(Canvas c,float x0,float y0,float x1,float y1,float width,int color){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);c.drawLine(x0,y0,x1,y1,p);}

    /** It hangs from the palm behind it: rings of straw-coloured wax, and bees around a full one. */
    private void hive(Canvas c,float x,float y,boolean full,float time){
        line(c,x,y-64,x,y-46,3,DARK);
        for(int i=0;i<5;i++){
            float wide=new float[]{9,14,17,15,9}[i],high=y-42+i*8;
            dot(c,x,high,wide+1.5f,6.5f,DARK);
            dot(c,x,high,wide,5.2f,full?i%2==0?0xffdca23c:0xffc88a2c:i%2==0?0xffa8875c:0xff947650);
            dot(c,x-wide*.35f,high-1.5f,wide*.4f,1.8f,0x66fff2c0);
        }
        dot(c,x+2,y-19,4.5f,4,DARK);
        if(full)for(int i=0;i<4;i++){
            float t=time*(1.5f+i*.23f)+i*1.7f,bx=x+(20+3*i)*(float)Math.cos(t),by=y-28+13*(float)Math.sin(t*1.3f);
            dot(c,bx-1.5f,by-2.5f,2.4f,1.4f,0xaaffffff);dot(c,bx,by,2.6f,1.9f,DARK);dot(c,bx+.6f,by,1.1f,1.8f,0xfff3c335);
        }
    }
    /** Two ropes on each side and the planks between them, from west to east. */
    private void deck(Canvas c,float x,float y,float tile){
        float half=tile*.72f,wide=tile*.27f;
        for(int side=-1;side<=1;side+=2)line(c,x-half,y+side*wide,x+half,y+side*wide,5,DARK);
        for(int i=0;i<8;i++){
            float px=x-half+(i+.5f)*half/4;
            p.setStyle(Paint.Style.FILL);p.setColor(DARK);c.drawRect(px-half/8,y-wide-2,px+half/8,y+wide+2,p);
            p.setColor(i%3==1?PLANK_LIT:PLANK);c.drawRect(px-half/8+1.3f,y-wide,px+half/8-1.3f,y+wide,p);
        }
        for(int side=-1;side<=1;side+=2){
            line(c,x-half,y+side*wide,x+half,y+side*wide,2.6f,ROPE);
            for(int end=-1;end<=1;end+=2){dot(c,x+end*half,y+side*wide,5,5,DARK);dot(c,x+end*half,y+side*wide-1,3.4f,3.4f,PLANK_LIT);}
        }
    }
    /** A post with a coil of rope: here a bridge could be tied. */
    private void post(Canvas c,float x,float y){
        dot(c,x,y,9,4,0x55201408);
        line(c,x,y,x,y-26,9,DARK);line(c,x,y-1,x,y-25,6,PLANK);
        art.draw(c,RopeBridges.ROPE,x,y-6,24,24);
    }
    /** For the window of the cave lake: dark water between the walls, a blind fish in it and guano on the shore. */
    void lake(Canvas c,float width,float height){
        float wide=Math.min(width,height*2.2f);
        c.save();c.translate((width-wide)/2,0);c.scale(wide/330,height/150);
        Path cave=new Path();cave.addRoundRect(0,0,330,150,10,10,Path.Direction.CW);c.clipPath(cave);
        p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(165,70,190,new int[]{0xff4a4238,0xff2a2621,0xff12110f},new float[]{0,.55f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,330,150,p);p.setShader(null);
        for(int i=0;i<9;i++){
            float x=12+i*39,deep=26+i*29%23;
            cave.rewind();cave.moveTo(x-15,-1);cave.quadTo(x-4,deep*.4f,x,deep);cave.quadTo(x+4,deep*.4f,x+15,-1);cave.close();
            p.setColor(i%2==0?0xff38322a:0xff2c2822);c.drawPath(cave,p);
        }
        dot(c,165,104,122,34,0xff5a5044);dot(c,165,104,115,29,0xff0d2b33);dot(c,160,107,96,20,0xff14404a);
        for(int i=0;i<4;i++)line(c,105+i*34,92+i*17%26,125+i*34,92+i*17%26,1.6f,0x66a8dcd8);
        art.draw(c,ExpansionCatalog.VAKHAL,178,127,54,54);
        art.draw(c,ExpansionCatalog.GUANO,42,140,46,46);
        c.restore();
    }
    private void pool(Canvas c,float x,float y,boolean searched,int which,float time){
        dot(c,x,y,25,15,0xff6d6250);dot(c,x,y-1,23,13,0xffa49578);
        dot(c,x,y,20,10.5f,0xff23707e);dot(c,x-1,y+1,16,7.5f,0xff3fa3a8);
        float shine=(float)Math.sin(time*1.4f+which)*2;
        dot(c,x-6+shine,y-3,6,1.4f,0x99e8fff8);
        if(!searched)art.draw(c,which%2==0?73:67,x+5,y+7,17,17);
    }
}
