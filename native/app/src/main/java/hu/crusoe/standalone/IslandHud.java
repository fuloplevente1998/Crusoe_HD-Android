package hu.crusoe.standalone;

import android.graphics.*;

/** Logical scene coordinates shared by drawing, hit-testing and camera gesture exclusion. */
final class IslandHud {
    private static final int GOLD=0xffffd182, INK=0xff102f30;
    private static final float R=39, STEP=94, MAP=76;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF area=new RectF();
    private float right, middle, mapX, mapY;
    private Bitmap source, base;

    void layout(float width,float height){
        boolean wide=width>height;
        right=width-65;
        middle=wide?height/2:height-168;
        mapX=wide?103:width-105;
        mapY=wide?282:190;
    }
    private static boolean inside(float x,float y,float radius){return x*x+y*y<=radius*radius;}
    int tab(float x,float y){
        for(int i=0;i<3;i++)if(inside(x-right,y-middle-(i-1)*STEP,R+5))return i;
        return -1;
    }
    boolean mapHit(float x,float y){
        return inside(x-mapX,y-mapY,MAP+3)||inside(x-mapX-54,y-mapY-54,21);
    }
    private Paint fill(int color){
        pen.setStyle(Paint.Style.FILL);pen.setColor(color);return pen;
    }
    private Paint line(int color,float width){
        pen.setStyle(Paint.Style.STROKE);pen.setColor(color);pen.setStrokeWidth(width);
        pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);return pen;
    }
    private void shape(Canvas c,Paint paint,float... xy){
        path.rewind();path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        c.drawPath(path,paint);
    }
    private void disc(Canvas c,float radius){
        c.drawCircle(0,4,radius+4,fill(0x55061215));
        c.drawCircle(0,0,radius+2,fill(INK));
        c.drawCircle(0,0,radius,line(GOLD,2.4f));
        c.drawCircle(0,0,radius-4,line(0x5577b6a2,1));
    }
    void menu(Canvas c){
        for(int i=0;i<3;i++){
            c.save();c.translate(right,middle+(i-1)*STEP);
            disc(c,R);
            line(GOLD,3);
            if(i==0){
                c.drawRoundRect(-16,-14,16,19,7,7,pen);
                c.drawArc(-7,-22,7,-6,180,180,false,pen);
                c.drawRoundRect(-11,1,11,13,3,3,pen);
                c.drawLine(-6,-6,6,-6,pen);
                for(int s:new int[]{-1,1})shape(c,pen,s*16,-1,s*21,1,s*21,12,s*16,13);
            }else if(i==1)hammer(c);
            else{
                c.drawRoundRect(-16,-19,16,16,4,4,pen);
                c.drawLine(-8,-18,-8,15,pen);
                c.drawLine(-2,-10,10,-10,pen);
                shape(c,pen,1,12,1,23,6,19,11,23,11,12);
                c.drawLine(-15,11,15,11,pen);
            }
            c.restore();
        }
    }
    private void hammer(Canvas c){
        shape(c,pen,-19,15,1,-5,-6,-12,1,-20,20,-1,13,6,6,-1,-14,20,-19,15);
        c.drawLine(1,-5,6,-1,pen);
    }
    // Static details are rasterized only on a change of map or tide.
    private Bitmap terrainLayer(GameEngine game,Bitmap terrain){
        if(source==terrain)return base;
        source=terrain;
        int n=game.mapSize(),side=n*5;
        base=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(base);
        area.set(0,0,side,side);
        pen.setFilterBitmap(true);
        c.drawBitmap(terrain,null,area,fill(Color.WHITE));
        pen.setFilterBitmap(false);
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            int u=x*5+2,v=y*5+2;
            if(game.mapTile(GameData.DECOR,x,y)>0){
                c.drawCircle(u,v+1,2.6f,fill(0xb51b482e));
                c.drawCircle(u+1,v,1.9f,fill(0xec51873e));
                c.drawCircle(u,v-1,1.2f,fill(0xdfa6bc43));
            }else if(game.mapTile(GameData.ROCKS,x,y)>0&&game.mapTile(GameData.ROCKS,x,y)<50){
                c.drawCircle(u,v,1.8f,fill(0x88564c36));
                c.drawCircle(u-1,v-1,1,fill(0xbbeadaac));
            }
            if(!game.inCove()&&IslandTrail.hasFootbridge(x,y))
                c.drawRect(u-2,v-1,u+3,v+2,fill(0xffbb8343));
        }
        return base;
    }

    void minimap(Canvas c,GameEngine game,Bitmap terrain){
        c.save();c.translate(mapX,mapY);
        disc(c,MAP);
        c.save();
        path.rewind();path.addCircle(0,0,MAP-3,Path.Direction.CW);
        c.clipPath(path);
        c.drawColor(0xff1a8caf);
        int size=game.mapSize();
        float unit=game.inCove()?10:7;
        float x=-game.x*unit,y=-game.y*unit;
        Bitmap layer=terrainLayer(game,terrain);
        area.set(x,y,x+size*unit,y+size*unit);
        pen.setFilterBitmap(true);
        c.drawBitmap(layer,null,area,fill(Color.WHITE));
        pen.setFilterBitmap(false);
        int span=(int)Math.ceil(MAP/unit);
        for(int row=Math.max(0,(int)game.y-span);row<=Math.min(size-1,(int)game.y+span);row++){
            for(int col=Math.max(0,(int)game.x-span);col<=Math.min(size-1,(int)game.x+span);col++){
                float px=x+(col+.5f)*unit,py=y+(row+.5f)*unit;
                if(!inside(px,py,MAP))continue;
                int tile=row*180+col,id=game.objectAt(tile);
                if(tile==game.passageTile()||id==GameEngine.RAFT_ITEM){
                    c.drawCircle(px,py,5,fill(INK));c.drawCircle(px,py,3,fill(0xffff903c));
                }
                if(id==17||id==9||id==10||id==16){
                    c.save();c.translate(px,py);
                    if(id==17){
                        c.drawLine(0,0,0,-15,line(INK,3));
                        shape(c,fill(0xffdc3820),1,-16,15,-11,1,-6);
                    }else{
                        shape(c,fill(GOLD),-8,3,0,-9,8,3);
                        shape(c,line(INK,1.8f),-8,3,0,-9,8,3,-8,3);
                    }
                    c.restore();
                }
            }
        }
        int goal=game.selected>=0?game.selected:game.route.isEmpty()?-1:game.route.peekLast();
        if(goal>=0){
            float dx=x+game.visibleX(goal)*unit,dy=y+game.visibleY(goal)*unit;
            float distance=(float)Math.hypot(dx,dy);
            float k=distance>0?distance/Math.max(23,Math.min(distance,MAP-12)):1;
            c.drawCircle(dx/k,dy/k,7,line(INK,5));
            c.drawCircle(dx/k,dy/k,7,line(0xffffed83,3));
        }
        c.rotate(90+45*game.playerFacing());
        shape(c,fill(GOLD),0,-19,12,13,0,7,-12,13);
        shape(c,line(INK,2.6f),0,-19,12,13,0,7,-12,13,0,-19);
        c.restore();
        c.translate(54,54);disc(c,19);
        shape(c,line(GOLD,2.5f),-7,7,7,-7,7,3);
        c.drawLine(-3,-7,7,-7,pen);
        c.restore();
    }

    void action(Canvas c,float x,float y,float width,float height,String name){
        c.save();c.translate(x,y);
        c.drawRoundRect(-2,3,width+2,height+5,32,32,fill(0x66041313));
        c.drawRoundRect(0,0,width,height,31,31,fill(0xffffcd78));
        c.drawRoundRect(0,0,width,height,31,31,line(INK,3));
        c.drawRoundRect(4,4,width-4,height-4,28,28,line(0x88fff1b7,2));
        c.translate(33,height/2);c.scale(.87f,.87f);
        line(INK,3);
        switch(name){
            case "Készítés","Építés" -> hammer(c);
            case "Pihenés" -> {
                path.rewind();path.moveTo(6,-18);path.cubicTo(-22,-18,-22,21,5,17);
                path.quadTo(15,15,18,6);path.cubicTo(4,12,-7,-9,6,-18);c.drawPath(path,pen);
            }
            case "Levágás","Favágás","Bozótvágó" -> {
                shape(c,pen,-14,18,6,-17,10,-14,-9,19,-14,18);
                shape(c,pen,4,-13,17,-8,19,5,0,-6);
            }
            case "Főzés" -> {
                shape(c,pen,-19,-2,-14,-2,-11,15,11,15,14,-2,19,-2);
                c.drawLine(-14,-2,14,-2,pen);c.drawArc(-13,-12,13,6,180,180,false,pen);
                c.drawLine(0,-12,0,-17,pen);
            }
            case "Kikötés","Felszállás","Átkelés" -> {
                c.drawLine(-4,4,16,-16,pen);
                shape(c,pen,-17,9,-7,1,-1,7,-9,17,-17,9);
                c.drawLine(12,-20,20,-12,pen);
            }
            case "Horgászat","Horgászat ★" -> {
                shape(c,pen,-15,17,-7,-10,9,-17,9,10);
                c.drawArc(-3,4,9,16,0,180,false,pen);
            }
            case "Hálózás" -> {
                c.drawOval(-10,-18,17,9,pen);c.drawLine(-16,18,-5,6,pen);
                for(int i=-3;i<=10;i+=6){c.drawLine(i,-14,i,5,pen);c.drawLine(-6,i-5,13,i-5,pen);}
            }
            case "Vadászat" -> {
                c.drawCircle(0,0,13,pen);c.drawLine(-18,0,18,0,pen);c.drawLine(0,-18,0,18,pen);
            }
            case "Tároló","Sátor bontása" -> {
                c.drawRoundRect(-17,-11,17,14,4,4,pen);c.drawLine(-16,-3,16,-3,pen);
                c.drawRect(-3,-3,3,4,pen);
            }
            case "Kókusz" -> {
                c.drawCircle(0,1,16,pen);c.drawCircle(-5,-4,2,pen);c.drawCircle(3,-7,2,pen);c.drawCircle(2,1,2,pen);
            }
            case "Eredmény" -> shape(c,pen,-11,17,-11,-16,15,-8,-11,0);
            default -> {
                shape(c,pen,-20,6,-12,15,6,13,20,1,16,-2,6,4,-3,4,4,0,1,-4,-10,-2,-20,6);
                shape(c,pen,-4,-13,0,-19,4,-13,0,-8,-4,-13);
            }
        }
        c.restore();
    }
}
