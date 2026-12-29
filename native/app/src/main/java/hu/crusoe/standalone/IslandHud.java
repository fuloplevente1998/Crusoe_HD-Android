package hu.crusoe.standalone;

import android.graphics.*;

/** Logical scene coordinates shared by drawing, hit-testing and camera gesture exclusion. */
final class IslandHud {
    private static final int GOLD=0xffffd182, INK=0xff102f30;
    private static final float R=39, MAP=76;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF area=new RectF();
    private float right, middle, step, tabs, mapX, mapY;
    private Bitmap source, base;
    private final Bitmap menuIcons, actionIcons, doorIcons, deedIcons;
    /** He is at a cave or in one: its mouth stands for the door. */
    boolean cave;
    private final NightVeil torch=new NightVeil();
    private final ItemArt itemArt;
    private final TrailArt trail=new TrailArt();
    private final Rect cell=new Rect();
    private final Paint image=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint brass=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint enamel=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint honey=new Paint(Paint.ANTI_ALIAS_FLAG);

    IslandHud(Bitmap menuIcons,Bitmap actionIcons,Bitmap doorIcons,Bitmap deedIcons,ItemArt itemArt){
        this.deedIcons=deedIcons;
        this.doorIcons=doorIcons;
        this.menuIcons=menuIcons;
        this.actionIcons=actionIcons;
        this.itemArt=itemArt;
        enamel.setShader(new LinearGradient(0,0,0,100,0xf21e4944,0xf2092629,Shader.TileMode.CLAMP));
        brass.setShader(new LinearGradient(0,-R,0,R,
            new int[]{0xffffefa9,0xffd7913b,0xff855122,0xffffce72},null,Shader.TileMode.CLAMP));
        honey.setShader(new LinearGradient(0,0,0,64,
            new int[]{0xffffe8a4,0xffffd17c,0xffe6a14c},null,Shader.TileMode.CLAMP));
    }

    /** With `thumbs` the big action button takes the corner below the three tabs. */
    void layout(float width,float height,boolean thumbs){
        boolean wide=width>height;
        // Lying down the map takes the corner and the three buttons hang below it, a little smaller.
        tabs=wide?.88f:1;
        step=wide?84:94;
        right=width-(wide?63:65);
        middle=wide?306:height-(thumbs?492:168);
        mapX=width-(wide?98:105);
        mapY=wide?92:190;
    }
    private static boolean inside(float x,float y,float radius){return x*x+y*y<=radius*radius;}
    int tab(float x,float y){
        for(int i=0;i<3;i++)if(inside(x-right,y-middle-(i-1)*step,R*tabs+5))return i;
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
    void compass(Canvas c,float x,float y){
        c.save();c.translate(x,y);
        c.drawCircle(0,0,15,line(GOLD,1.5f));
        for(int i=0;i<4;i++){
            shape(c,fill(GOLD),0,-24,5,0,0,0);
            shape(c,line(GOLD,1),0,-24,-5,0);
            c.rotate(90);
        }
        c.restore();
    }

    void mapArrow(Canvas c,float x,float y,float angle){
        c.save();c.translate(x,y);c.rotate(angle);
        c.drawCircle(0,0,20,fill(0xaa124a4c));
        c.drawCircle(0,0,20,line(0xff8ce6d0,1.5f));
        shape(c,line(INK,4),0,-15,11,11,0,6,-11,11,0,-15);
        shape(c,fill(0xfffffae9),0,-15,11,11,0,6,-11,11);
        c.restore();
    }

    void statusPanel(Canvas c,float width,float bottom){
        c.save();
        c.translate(16,14);
        float h=bottom-14;
        c.drawRoundRect(0,0,width,h,20,20,enamel);
        c.drawRoundRect(1,1,width-1,h-1,19,19,line(0xc9e4b773,2));
        c.restore();
    }

    void meter(Canvas c,float x,float y,float width,float value,int color){
        c.drawRoundRect(x,y,x+width,y+9,4,4,fill(0xff081f22));
        c.drawRoundRect(x,y,x+width,y+9,4,4,line(0x8078a49a,1));
        float w=width*Math.max(0,Math.min(1,value/100f));
        if(w<=0)return;
        c.drawRoundRect(x,y,x+w,y+9,4,4,fill(color));
        if(w>6)c.drawLine(x+3,y+2,x+w-3,y+2,line(0x66ffffff,1.5f));
    }

    void cameraControls(Canvas c){
        c.save();
        c.translate(532,29);
        c.drawRoundRect(0,0,80,60,16,16,honey);
        c.drawRoundRect(1,1,79,59,15,15,line(0xff895d30,2));
        c.drawRoundRect(4,4,76,56,12,12,line(0xaafff3cc,1.5f));
        c.translate(94,0);
        c.drawRoundRect(0,0,58,60,16,16,enamel);
        c.drawRoundRect(1,1,57,59,15,15,line(GOLD,2));
        c.drawRoundRect(19,18,26,42,2,2,brass);
        c.drawRoundRect(32,18,39,42,2,2,brass);
        c.restore();
    }

    /** The 3D view is on its way: a light runs along the foot of its button. */
    void loading(Canvas c,float seconds){
        c.drawRoundRect(546,74,598,80,3,3,line(0x55402610,1.5f));
        float at=558+28*(.5f-.5f*(float)Math.cos(seconds*4));
        c.drawRoundRect(at-11,74.5f,at+11,79.5f,3,3,enamel);
    }

    void joystick(Canvas c,float x,float y,float stickX,float stickY,float dx,float dy,float yaw,boolean running){
        c.save();
        c.translate(x,y);
        c.drawCircle(0,0,81,fill(0x88102f30));
        c.drawCircle(0,0,79,line(0xc0ffd182,2));
        c.drawCircle(0,0,59,line(0x70fff0bb,1.5f));
        for(int tick=0;tick<8;tick++){
            c.drawLine(0,-73,0,tick%2==0?-63:-69,line(0xbbffdf9a,2));
            c.rotate(45);
        }
        // The thumb stays under the finger. Only the rim marker turns with the view.
        if(dx*dx+dy*dy>=.0005f*.0005f){
            c.save();
            c.rotate((float)Math.toDegrees(Math.atan2(dy,dx)+yaw));
            if(running){
                // The pushed knob reaches as far as 64.
                chevron(c,80);
                chevron(c,95);
            }else{
                path.rewind();path.moveTo(84,0);path.lineTo(65,-11);path.lineTo(65,11);path.close();
                c.drawPath(path,line(INK,4));
                c.drawPath(path,fill(GOLD));
            }
            c.restore();
        }
        c.translate(stickX*34,stickY*34);
        c.drawCircle(0,3,30,fill(0x66041214));
        c.drawCircle(0,0,28,brass);
        c.drawCircle(0,0,24,fill(INK));
        compass(c,0,0);
        c.restore();
    }

    /** Above the stick after a while of walking (RunButton): slide the thumb onto it to run. */
    void runButton(Canvas c,float x,float y,boolean on,float seconds){
        c.save();
        c.translate(x,y);
        if(!on){
            // It asks to be seen without flashing.
            float beat=1+.05f*(float)Math.sin(seconds*4);
            c.scale(beat,beat);
        }
        c.drawCircle(0,3,37,fill(0x66041214));
        c.drawCircle(0,0,35,fill(on?GOLD:0xcc102f30));
        c.drawCircle(0,0,35,line(on?INK:GOLD,2.4f));
        c.rotate(-90);
        for(float tip:new float[]{0,14}){
            path.rewind();path.moveTo(tip-12,-10);path.lineTo(tip,0);path.lineTo(tip-12,10);
            c.drawPath(path,line(on?INK:GOLD,4));
        }
        c.restore();
        String name=Texts.t("Futás");
        Paint p=fill(0xfffff6df);
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(17);
        float half=p.measureText(name)/2;
        pill(c,x-half-10,y+40,x+half+10,y+64,0xe7102e2e);
        p=fill(0xfffff6df);
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(17);
        c.drawText(name,x-half,y+58,p);
    }

    private void chevron(Canvas c,float tip){
        path.rewind();path.moveTo(tip-11,-9);path.lineTo(tip,0);path.lineTo(tip-11,9);
        c.drawPath(path,line(INK,7));
        c.drawPath(path,line(GOLD,3.5f));
    }

    private void disc(Canvas c,float radius){
        c.drawCircle(0,4,radius+4,fill(0x55061215));
        c.drawCircle(0,0,radius+2,fill(INK));
        c.drawCircle(0,0,radius,line(GOLD,2.4f));
        c.drawCircle(0,0,radius-4,line(0x5577b6a2,1));
    }
    private void icon(Canvas c,Bitmap sheet,int count,int index,float radius){
        int size=sheet.getWidth()/count, x=index%count*size, y=index/count*size;
        cell.set(x,y,x+size,y+size);
        area.set(-radius,-radius,radius,radius);
        path.rewind();
        path.addCircle(0,0,radius,Path.Direction.CW);
        c.save();
        c.clipPath(path);
        c.drawBitmap(sheet,cell,area,image);
        c.restore();
    }

    void panelIcon(Canvas c,int index,float radius){
        icon(c,menuIcons,2,index,radius);
        c.drawCircle(0,0,radius,line(0xffcd9954,radius*.055f));
    }

    /** What flies into the satchel, over everything else of the screen. */
    void flights(Canvas c,Flights flights,float now,float fromX,float fromY){
        float toX=right,toY=middle-step;
        for(int i=0;i<Flights.MOST;i++){
            float t=flights.way(i,now);
            if(t<0)continue;
            // Off with a little hop, then ever faster into the bag.
            float u=t*t*(2-t),x=fromX+(toX-fromX)*u,y=fromY+(toY-fromY)*u-(float)Math.sin(Math.PI*t)*90;
            float size=76*(1-.45f*u)*Math.min(1,.35f+4*t); // Out of his hand it grows first, so that it does not hide him.
            c.drawCircle(x,y,size*.55f,fill(0xa8102e2e));
            c.drawCircle(x,y,size*.55f,line(0xfff3bd65,2));
            itemArt.draw(c,flights.item(i),x,y+size*.4f,size*.8f,size*.8f);
            String more="+"+flights.count(i);
            pen.setStyle(Paint.Style.FILL);pen.setTextSize(26);pen.setFakeBoldText(true);pen.setTextAlign(Paint.Align.LEFT);
            pen.setColor(0xff102f30);c.drawText(more,x+size*.42f+2,y-size*.25f+2,pen);
            pen.setColor(GOLD);c.drawText(more,x+size*.42f,y-size*.25f,pen);
            pen.setFakeBoldText(false);
        }
    }

    void menu(Canvas c){menu(c,0);}
    /** `bump` swells the satchel as something lands in it. */
    void menu(Canvas c,float bump){
        for(int i=0;i<3;i++){
            c.save();c.translate(right,middle+(i-1)*step);c.scale(tabs,tabs);
            if(i==0&&bump>0)c.scale(1+.18f*bump,1+.18f*bump);
            c.drawCircle(0,4,R+4,fill(0x73061215));
            c.drawCircle(0,0,R+3,fill(0xff402514));
            c.drawCircle(0,0,R+1,brass);
            c.drawCircle(0,0,R-3,fill(0xff5d3415));
            icon(c,menuIcons,2,i,R-5);
            c.drawCircle(0,0,R-5,line(0xfff3bd65,1.5f));
            c.restore();
        }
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
                    // Painted camp sprites on the minimap, not flat shapes.
                    itemArt.draw(c,id,px,py+6,id==17?26:30,id==17?26:30);
                }
            }
        }
        trail.map(c,game.trail,x,y,unit,1.7f,(int)(MAP/unit*2));
        int goal=game.selected>=0?game.selected:game.route.isEmpty()?game.trail.goal():game.route.peekLast();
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
        // Where he stands, in the numbers along the edge of the big map.
        int here=(int)game.y*180+(int)game.x;
        if(here!=placeTile){placeTile=here;place=place(game);}
        pen.setTypeface(null);pen.setTextSize(15);
        float half=pen.measureText(place)/2+9;
        area.set(-14-half,MAP-13,-14+half,MAP+10);
        c.drawRoundRect(area,11,11,fill(INK));
        c.drawRoundRect(area,11,11,line(GOLD,1.6f));
        fill(0xffffedc4).setTextAlign(Paint.Align.CENTER);
        c.drawText(place,-14,MAP+4,pen);
        pen.setTextAlign(Paint.Align.LEFT);
        c.translate(54,54);disc(c,19);
        shape(c,line(GOLD,2.5f),-7,7,7,-7,7,3);
        c.drawLine(-3,-7,7,-7,pen);
        c.restore();
    }
    private int placeTile=-1;
    private String place="";
    /** His coordinates: tiles from the western and from the northern edge of the map. */
    static String place(GameEngine game){return (int)game.x+" · "+(int)game.y;}

    /** Lines over the big map with their numbers at the edge, every so many tiles. */
    void grid(Canvas c,float left,float top,float side,int size){
        int every=size>=100?20:size>=40?10:5;
        float unit=side/size;
        for(int i=every;i<size;i+=every){
            float at=i*unit;
            line(0x3d102f30,2.4f);
            c.drawLine(left+at,top,left+at,top+side,pen);c.drawLine(left,top+at,left+side,top+at,pen);
            line(0x52fff3d0,1);
            c.drawLine(left+at,top,left+at,top+side,pen);c.drawLine(left,top+at,left+side,top+at,pen);
        }
        pen.setTypeface(null);pen.setTextSize(15);
        for(int i=every;i<size;i+=every){
            String number=Integer.toString(i);
            float at=i*unit,wide=pen.measureText(number);
            for(int pass=0;pass<2;pass++){
                if(pass==0)line(0xd0102f30,3.4f);else fill(0xffffedc4);
                c.drawText(number,left+at-wide/2,top+17,pen);
                c.drawText(number,left+6,top+at+5,pen);
            }
        }
    }

    void action(Canvas c,float x,float y,float width,float height,String name){
        c.save();c.translate(x,y);
        float r=height/2;
        c.drawRoundRect(-2,3,width+2,height+5,r,r,fill(0x66041313));
        c.drawRoundRect(0,0,width,height,r,r,honey);
        c.drawRoundRect(0,0,width,height,r,r,line(0xff52311c,3));
        c.drawRoundRect(4,4,width-4,height-4,r-4,r-4,line(0xbafff2c5,2));
        c.translate(r,r);
        actionIcon(c,name,r);
        c.restore();
    }

    /** A round button of the two-handed controls. Things lying around show themselves. */
    void actionDisc(Canvas c,String name,int item,float radius){
        c.drawCircle(0,4,radius+5,fill(0x66041313));
        c.drawCircle(0,0,radius+3,fill(0xff402514));
        c.save();
        c.scale(radius/R,radius/R);
        c.drawCircle(0,0,R+1,brass);
        c.restore();
        c.drawCircle(0,0,radius-3,fill(INK));
        if(name.equals("Felvétel")&&item>=0){
            float size=radius*1.28f;
            itemArt.draw(c,item,0,size*.42f,size,size);
        }else actionIcon(c,name,radius+1);
    }

    void pill(Canvas c,float left,float top,float right,float bottom,int color){
        float r=(bottom-top)/2;
        c.drawRoundRect(left,top,right,bottom,r,r,fill(color));
        c.drawRoundRect(left,top,right,bottom,r,r,line(0x8cffd182,1.5f));
    }

    private void actionIcon(Canvas c,String name,float r){
        c.drawCircle(0,0,r-4,fill(0xff94561e));
        c.drawCircle(0,0,r-6,fill(INK));
        int index=switch(name){
            case "Pihenés","Pihenő","Felkelés" -> 0;
            case "Levágás","Favágás","Bozótvágó" -> 1;
            case "Főzés" -> 2;
            case "Kikötés","Felszállás","Átkelés" -> 3;
            case "Horgászat","Horgászat ★" -> 4;
            case "Hálózás" -> 5;
            case "Vadászat" -> 6;
            case "Tároló" -> 7;
            case "Kókusz" -> 8;
            default -> -1;
        };
        if(index>=0)icon(c,actionIcons,3,index,r-6);
        else if(ActionSheet.of(name)>=0)icon(c,deedIcons,ActionSheet.ACROSS,ActionSheet.of(name),r-6);
        else if(name.equals("Ajtó kinyitása"))icon(c,doorIcons,2,1,r-6);
        else if(name.equals("Belépés")||name.equals("Kilépés")||name.equals("Barlang"))icon(c,doorIcons,2,(cave?2:0)+(name.equals("Kilépés")?1:0),r-6);
        else if(name.equals("Ütés"))itemArt.draw(c,GameEngine.MACHETE_ITEM,0,r*.62f,r*1.24f,r*1.24f);
        else if(name.equals("Fáklya")||name.equals("Eloltás"))torch.torch(c,-2,8,r/34,0,true);
        else if(name.equals("Meggyújtás"))torch.torch(c,-2,8,r/34,0,false);
        else if(name.equals("Sátor bontása")){
            itemArt.draw(c,GameEngine.TENT_ITEM,0,r-10,2*r-16,2*r-16);
        }
        else if(name.equals("Eredmény")){
            c.drawLine(-10,-16,-10,16,line(GOLD,3));
            shape(c,fill(0xffff6743),-9,-16,16,-8,-9,1);
        }else if(name.equals("Mégsem")){
            c.drawLine(-10,-10,10,10,line(GOLD,4));
            c.drawLine(10,-10,-10,10,pen);
        }else{
            boolean craft=name.equals("Készítés")||name.equals("Építés");
            icon(c,menuIcons,2,craft?1:3,r-6);
        }
    }
}
