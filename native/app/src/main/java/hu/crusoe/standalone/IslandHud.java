package hu.crusoe.standalone;

import android.graphics.*;

/** Logical scene coordinates shared by drawing, hit-testing and camera gesture exclusion. */
final class IslandHud {
    private static final int GOLD=0xffffd182, INK=0xff102f30;
    private static final float R=39, MAP=76;
    /** The leather ring's outer radius: its inner edge (431 of 503 in the painting) covers the map's rim. */
    private static final float RING=(MAP-3)*503/431;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF area=new RectF();
    private float right, middle, step, tabs, mapX, mapY;
    private final Bitmap menuIcons, actionIcons, doorIcons, deedIcons;
    /** He is at a cave or in one: its mouth stands for the door. */
    boolean cave;
    private final NightVeil torch=new NightVeil();
    private final ItemArt itemArt;
    private final TrailArt trail=new TrailArt();
    private final Rect cell=new Rect(), box=new Rect();
    private final Paint image=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint stitch=new Paint(Paint.ANTI_ALIAS_FLAG);
        
    IslandHud(Bitmap menuIcons,Bitmap actionIcons,Bitmap doorIcons,Bitmap deedIcons,ItemArt itemArt){
        this.deedIcons=deedIcons;
        this.doorIcons=doorIcons;
        this.menuIcons=menuIcons;
        this.actionIcons=actionIcons;
        this.itemArt=itemArt;
        stitch.setStyle(Paint.Style.STROKE);stitch.setStrokeWidth(1.4f);
        stitch.setPathEffect(new android.graphics.DashPathEffect(new float[]{6,5},0));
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
    /** Beside the satchel, on the side of the play: where the button to eat with stands. */
    float eatX(){return right-(R*tabs+44);}
    float eatY(){return middle-step;}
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
    void compass(Canvas c,float x,float y){compass(c,x,y,GOLD);}
    private void compass(Canvas c,float x,float y,int colour){
        c.save();c.translate(x,y);
        c.drawCircle(0,0,15,line(colour,1.5f));
        for(int i=0;i<4;i++){
            shape(c,fill(colour),0,-24,5,0,0,0);
            shape(c,line(colour,1),0,-24,-5,0);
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
        c.drawRoundRect(0,3,width,h+3,18,18,fill(0x55061215));
        pen.setStyle(Paint.Style.FILL);pen.setColor(Color.WHITE);pen.setShader(HudArt.ground("parchment",560));
        pen.setColorFilter(HudArt.tint("parchment"));
        c.drawRoundRect(0,0,width,h,18,18,pen);
        pen.setShader(null);pen.setColorFilter(null);
        stitch.setColor(Paper.TAN);
        c.drawRoundRect(1,1,width-1,h-1,17,17,line(Paper.LEATHER,2.4f));
        c.drawRoundRect(6,6,width-6,h-6,13,13,stitch);
        c.restore();
    }

    void meter(Canvas c,float x,float y,float width,float value,int color){
        c.drawRoundRect(x,y,x+width,y+9,4,4,fill(Paper.DULL));
        float w=width*Math.max(0,Math.min(1,value/100f));
        if(w>0){
            c.drawRoundRect(x,y,x+w,y+9,4,4,fill(color));
            if(w>6)c.drawLine(x+3,y+2,x+w-3,y+2,line(0x66ffffff,1.5f));
        }
        c.drawRoundRect(x,y,x+width,y+9,4,4,line(0xff8a6a40,1.1f));
    }

    /** The two round buttons of the top corner: the view and the pause. */
    void cameraControls(Canvas c){
        c.save();
        c.translate(572,59);
        round(c,31);
        c.translate(83,0);
        round(c,31);
        c.drawRoundRect(-10,-12,-3,12,2,2,fill(Paper.INK));
        c.drawRoundRect(3,-12,10,12,2,2,pen);
        c.restore();
    }

    /** A cream button: a shadow, the tan rim and the ring inside it. */
    private void round(Canvas c,float radius){
        c.drawCircle(0,4,radius+2,fill(0x55061215));
        HudArt.draw(c,"button",-radius-3,-radius-3,radius+3,radius+3,255);
        // The darkened button loses its rim against the night.
        if(Paper.night())c.drawCircle(0,0,radius+1,line(Paper.TAN,2));
    }

    /** The 3D view is on its way: a light runs along the foot of its button. */
    void loading(Canvas c,float seconds){
        c.drawRoundRect(546,74,598,80,3,3,line(0x55402610,1.5f));
        float at=558+28*(.5f-.5f*(float)Math.cos(seconds*4));
        c.drawRoundRect(at-11,74.5f,at+11,79.5f,3,3,fill(Paper.TEAL));
    }

    void joystick(Canvas c,float x,float y,float stickX,float stickY,float dx,float dy,float yaw,boolean running){
        c.save();
        c.translate(x,y);
        fill(Paper.CARD).setAlpha(112);c.drawCircle(0,0,81,pen);
        line(Paper.TAN,2.4f).setAlpha(224);c.drawCircle(0,0,79,pen);
        line(Paper.CARD,1.5f).setAlpha(160);c.drawCircle(0,0,59,pen);
        for(int tick=0;tick<8;tick++){
            c.drawLine(0,-73,0,tick%2==0?-63:-69,line(0xe08b5431,2));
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
        round(c,28);
        compass(c,0,0,Paper.night()?Paper.INK:Paper.TEAL);
        c.restore();
    }

    /** Beyond the thumb after a while of walking (RunButton): push out onto it to run that way. */
    void runButton(Canvas c,RunButton runner,float stickX,float stickY,float bottom,float seconds){
        boolean on=runner.running();
        if(!on&&!runner.offered())return;
        // It stays on the screen by the edges; the thumb reaches the run before the edge all the same.
        float x=Math.max(40,stickX+runner.wayX()*RunButton.FAR),y=Math.min(bottom-40,stickY+runner.wayY()*RunButton.FAR);
        c.save();
        c.translate(x,y);
        if(!on){
            // It asks to be seen without flashing.
            float beat=1+.05f*(float)Math.sin(seconds*4);
            c.scale(beat,beat);
        }
        c.drawCircle(0,3,37,fill(0x66041214));
        c.drawCircle(0,0,35,fill(on?Paper.TEAL:Paper.CARD));
        c.drawCircle(0,0,34,line(on?Paper.CREAM:Paper.LEATHER,2.4f));
        c.rotate((float)Math.toDegrees(Math.atan2(runner.wayY(),runner.wayX())));
        for(float tip:new float[]{0,14}){
            path.rewind();path.moveTo(tip-12,-10);path.lineTo(tip,0);path.lineTo(tip-12,10);
            c.drawPath(path,line(on?Paper.CREAM:Paper.INK,4));
        }
        c.restore();
        String name=Texts.t("Futás");
        Paint p=fill(Paper.INK);
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(17);
        float half=p.measureText(name)/2;
        // Under the button, or over it where the screen ends.
        float top=y+64>bottom?y-64:y+40,middle=Math.max(x,half+12);
        pill(c,middle-half-10,top,middle+half+10,top+24,Paper.CARD);
        p=fill(Paper.INK);
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(17);
        c.drawText(name,middle-half,top+18,p);
    }

    private void chevron(Canvas c,float tip){
        path.rewind();path.moveTo(tip-11,-9);path.lineTo(tip,0);path.lineTo(tip-11,9);
        c.drawPath(path,line(INK,7));
        c.drawPath(path,line(GOLD,3.5f));
    }

    private void icon(Canvas c,Bitmap sheet,int count,int index,float radius){
        int size=sheet.getWidth()/count, x=index%count*size, y=index/count*size;
        cell.set(x,y,x+size,y+size);
        area.set(-radius,-radius,radius,radius);
        c.drawBitmap(sheet,cell,area,image);
    }

    /** The tab's drawing on its cream button. */
    void panelIcon(Canvas c,int index,float radius){
        icon(c,menuIcons,2,index,radius*.94f);
        c.drawCircle(0,0,radius,line(Paper.TAN,radius*.08f));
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
            fill(Paper.CARD).setAlpha(216);c.drawCircle(x,y,size*.55f,pen);
            c.drawCircle(x,y,size*.55f,line(Paper.LEATHER,2));
            itemArt.draw(c,flights.item(i),x,y+size*.4f,size*.8f,size*.8f);
            String more="+"+flights.count(i);
            pen.setStyle(Paint.Style.FILL);pen.setTextSize(26);pen.setFakeBoldText(true);pen.setTextAlign(Paint.Align.LEFT);
            pen.setColor(Paper.CARD);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(5);
            c.drawText(more,x+size*.42f,y-size*.25f,pen);
            pen.setStyle(Paint.Style.FILL);pen.setColor(Paper.INK);c.drawText(more,x+size*.42f,y-size*.25f,pen);
            pen.setFakeBoldText(false);
        }
    }

    void menu(Canvas c){menu(c,0);}
    /** `bump` swells the satchel as something lands in it. */
    void menu(Canvas c,float bump){
        for(int i=0;i<3;i++){
            c.save();c.translate(right,middle+(i-1)*step);c.scale(tabs,tabs);
            if(i==0&&bump>0)c.scale(1+.18f*bump,1+.18f*bump);
            round(c,R+1);
            icon(c,menuIcons,2,i,R-4);
            c.restore();
        }
    }

    // Static details are rasterized only on a change of map or tide.

    void minimap(Canvas c,GameEngine game,Bitmap terrain){
        c.save();c.translate(mapX,mapY);
        c.drawCircle(0,4,RING,fill(0x55061215));
        c.save();
        path.rewind();path.addCircle(0,0,MAP-4,Path.Direction.CW);
        c.clipPath(path);
        c.drawColor(terrain.getPixel(1,1)); // past the painting's edge: its own open sea
        int size=game.mapSize();
        float unit=game.inCove()?10:7;
        float x=-game.x*unit,y=-game.y*unit;
        area.set(x,y,x+size*unit,y+size*unit);
        pen.setFilterBitmap(true);
        c.drawBitmap(terrain,null,area,fill(Color.WHITE));
        pen.setFilterBitmap(false);
        if(game.inIsland())for(IslandTrail.Footbridge bridge:IslandTrail.FOOTBRIDGES){
            float deck=y+(bridge.row()+.5f)*unit;
            c.drawLine(x+(bridge.westBank()+.5f)*unit,deck,x+(bridge.eastBank()+.5f)*unit,deck,line(0xffbb8343,3));
        }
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
        campMark(c,game,x,y,unit);
        if(Paper.night())c.drawColor(0x700a1830); // the little map is a picture of the day
        c.rotate(90+45*game.playerFacing());
        shape(c,fill(GOLD),0,-19,12,13,0,7,-12,13);
        shape(c,line(INK,2.6f),0,-19,12,13,0,7,-12,13,0,-19);
        c.restore();
        HudArt.draw(c,"ring",-RING,-RING,RING,RING,255);
        // Where he stands, in the numbers along the edge of the big map.
        int here=(int)game.y*180+(int)game.x;
        if(here!=placeTile){placeTile=here;place=place(game);}
        pen.setTypeface(null);pen.setTextSize(15);
        float half=pen.measureText(place)/2+9;
        area.set(-14-half,MAP-13,-14+half,MAP+10);
        c.drawRoundRect(area,11,11,fill(Paper.CARD));
        c.drawRoundRect(area,11,11,line(Paper.LEATHER,1.6f));
        fill(Paper.INK).setTextAlign(Paint.Align.CENTER);
        c.drawText(place,-14,MAP+4,pen);
        pen.setTextAlign(Paint.Align.LEFT);
        c.translate(54,54);round(c,19);
        shape(c,line(Paper.INK,2.5f),-7,7,7,-7,7,3);
        c.drawLine(-3,-7,7,-7,pen);
        c.restore();
    }
    private int campFrom=-1,campTile=-1;
    private GameEngine campOf;
    /** With a compass he knows where his camp lies: its picture waits at the rim until it is on the little map itself. */
    private void campMark(Canvas c,GameEngine game,float x,float y,float unit){
        if(!Instruments.compass(game))return;
        int here=(int)game.y*180+(int)game.x+game.mapSize()*40_000;
        if(here!=campFrom||campOf!=game){campFrom=here;campOf=game;campTile=Instruments.camp(game);}
        int item=campTile<0?-1:game.objectAt(campTile);
        if(item<0)return;
        float dx=x+(campTile%180+.5f)*unit,dy=y+(campTile/180+.5f)*unit,away=(float)Math.hypot(dx,dy);
        if(away<=MAP-16)return;
        float k=(MAP-22)/away;
        c.drawCircle(dx*k,dy*k,14,fill(0xd0fff3d0));
        c.drawCircle(dx*k,dy*k,14,line(Paper.RUST,2));
        itemArt.draw(c,item,dx*k,dy*k+10,21,21);
    }
    private int placeTile=-1;
    private String place="";
    /** His coordinates: tiles from the western and from the northern edge of the map. */
    static String place(GameEngine game){return (int)game.x+" · "+(int)game.y;}

    /** Lines over the big map with their numbers at the edge, every so many tiles. */
    /** Lines over the whole drawn map; the numbers stay at the top and left of its window. */
    void grid(Canvas c,float left,float top,float side,int size,float fromX,float fromY,float window){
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
                float across=left+at,down=top+at;
                if(across>fromX+wide/2&&across<fromX+window-wide/2)c.drawText(number,across-wide/2,fromY+17,pen);
                if(down>fromY+24&&down<fromY+window-5)c.drawText(number,fromX+6,down+5,pen);
            }
        }
    }

    void action(Canvas c,float x,float y,float width,float height,String name){
        stitch.setColor(Paper.TAN);
        c.save();c.translate(x,y);
        float r=height/2;
        c.drawRoundRect(-2,3,width+2,height+5,r,r,fill(0x66041313));
        c.drawRoundRect(0,0,width,height,r,r,fill(Paper.CARD));
        c.drawRoundRect(0,0,width,height,r,r,line(Paper.LEATHER,2.4f));
        c.drawRoundRect(5,5,width-5,height-5,r-5,r-5,stitch);
        c.translate(r,r);
        actionIcon(c,name,r);
        c.restore();
    }

    /** A round button of the two-handed controls. Things lying around show themselves. */
    void actionDisc(Canvas c,String name,int item,float radius){
        round(c,radius+1);
        if(name.equals("Felvétel")&&item>=0){
            float size=radius*1.28f;
            itemArt.draw(c,item,0,size*.42f,size,size);
        }else actionIcon(c,name,radius+1);
    }

    /** A window drawn on the game's own picture: parchment in the stitched leather frame. */
    void sheet(Canvas c,float left,float top,float right,float bottom){
        float border=20;
        pen.setStyle(Paint.Style.FILL);pen.setColor(Color.WHITE);pen.setShader(HudArt.ground("parchment",560));
        pen.setColorFilter(HudArt.tint("parchment"));
        c.drawRect(left+border*.8f,top+border*.8f,right-border*.8f,bottom-border*.8f,pen);
        pen.setShader(null);pen.setColorFilter(null);
        box.set((int)left,(int)top,(int)right,(int)bottom);
        HudArt.frame(c,box,border);
    }

    /** A slip of paper for a name or a few lines on the game screen. */
    void slip(Canvas c,float left,float top,float right,float bottom,float radius,int alpha){
        area.set(left,top,right,bottom);
        fill(Paper.CARD).setAlpha(alpha);c.drawRoundRect(area,radius,radius,pen);
        line(Paper.LEATHER,1.5f).setAlpha(alpha*3/4);c.drawRoundRect(area,radius,radius,pen);
    }

    void pill(Canvas c,float left,float top,float right,float bottom,int color){
        float r=(bottom-top)/2;
        c.drawRoundRect(left,top+2,right,bottom+2,r,r,fill(0x40061215));
        c.drawRoundRect(left,top,right,bottom,r,r,fill(color));
        c.drawRoundRect(left,top,right,bottom,r,r,line(Paper.LEATHER,1.5f));
    }

    /** The buttons of the second wave show the thing they are about; -1 for all others. */
    private static int thing(String name){
        return switch(name){
            case "Kaptár" -> ExpansionCatalog.HONEY;
            case "Csillagles" -> ExpansionCatalog.STAR_CHART;
            case "Kötélhíd" -> RopeBridges.ROPE;
            case "Apálytócsa" -> 73;
            case "Sajt kivétele" -> ExpansionCatalog.GOAT_CHEESE;
            case "Guanógyűjtés" -> ExpansionCatalog.GUANO;
            // Until the rest has a picture of its own; the moon stays with the sleep.
            case "Pihenés","Felkelés" -> ExpansionCatalog.HAMMOCK;
            default -> -1;
        };
    }
    private void actionIcon(Canvas c,String name,float r){
        int index=switch(name){
            case "Alvás" -> 0;
            case "Levágás","Favágás","Bozótvágó" -> 1;
            case "Főzés" -> 2;
            case "Kikötés","Felszállás","Átkelés" -> 3;
            case "Horgászat","Horgászat ★","Horgászás" -> 4;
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
        else if(name.equals("Papagáj etetése")||name.equals("Kecske befogása"))
            Painted.fit(c,name.equals("Kecske befogása")?"goat":"parrot",0,r*.62f,r*1.3f);
        else if(name.equals("Ütés"))itemArt.draw(c,GameEngine.MACHETE_ITEM,0,r*.62f,r*1.24f,r*1.24f);
        else if(name.equals("Fáklya")||name.equals("Eloltás"))torch.torch(c,-2,8,r/34,0,true);
        else if(name.equals("Meggyújtás"))torch.torch(c,-2,8,r/34,0,false);
        else if(thing(name)>=0)itemArt.draw(c,thing(name),0,r*.62f,r*1.24f,r*1.24f);
        else if(HutIcons.draw(c,name,r-6)){/* the lantern, the shutters */}
        else if(name.equals("Sátor bontása")){
            itemArt.draw(c,GameEngine.TENT_ITEM,0,r-10,2*r-16,2*r-16);
        }
        else if(name.equals("Eredmény")){
            c.drawLine(-10,-16,-10,16,line(Paper.LEATHER,3));
            shape(c,fill(0xffff6743),-9,-16,16,-8,-9,1);
        }else if(name.equals("Mégsem")){
            c.drawLine(-12,-12,12,12,line(Paper.RUST,6));
            c.drawLine(12,-12,-12,12,pen);
        }else{
            boolean craft=name.equals("Készítés")||name.equals("Építés");
            icon(c,menuIcons,2,craft?1:3,r-6);
        }
    }
}
