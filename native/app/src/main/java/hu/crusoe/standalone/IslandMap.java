package hu.crusoe.standalone;

import android.graphics.*;

import static hu.crusoe.standalone.GameView.*;

/** The full map, its markers and touch-to-route navigation. */
final class IslandMap {
    private final GameView view;

    IslandMap(GameView view){
        this.view=view;
    }

    private static final int MAP_LABEL_SIZE=16;

    private int mapFocus=-1;
    private String mapNotice;

    void openMap(int focus){
        mapFocus=focus;mapNotice=null;view.screen=MAP;view.activity.panels.mapNavigation(true);view.resetInput();view.invalidate();
    }

    void closeMap(){
        mapFocus=-1;mapNotice=null;view.screen=WORLD;view.activity.panels.mapNavigation(false);view.lastFrame=0;view.invalidate();
    }

    private static final float MAP_SIDE=672;
    private final Path mapClip=new Path();
    private final ReliefMap reliefMap=new ReliefMap();
    private final PanelRope mapRope=new PanelRope(1.7f);
    private final RectF mapBack=new RectF();
    boolean backAt(float x, float y){
        return mapBack.contains(x,y);
    }

    private float mapLeft(){return (view.wide()-MAP_SIDE-(view.landscape()?360:0))/2;}
    private float mapTop(){return (view.high()-MAP_SIDE)/2;}
    private static float mapPosition(int tile,float origin,float side,int size){return origin+(tile+.5f)*side/size;}
    private static float mapLabelLeft(float markerX,float labelWidth,float mapRight){
        return markerX+10+labelWidth>mapRight?markerX-10-labelWidth:markerX+10;
    }
    // The atlas is a legend. Only the current area accepts route targets.
    private void atlasEntry(Canvas c,Bitmap terrain,String name,boolean active,float x,float y,float width){
        view.box(c,x,y,x+width,y+73,12,active?GOLD:0xff43665c);
        view.box(c,x+3,y+3,x+width-3,y+70,10,active?0xff354b36:INK);
        view.dest.set(x+10,y+11,x+61,y+62);
        view.p.setColor(WHITE);
        c.drawBitmap(terrain,null,view.dest,view.p);
        view.p.setTextSize(21);
        view.p.setTypeface(view.body);
        float size=21*Math.min(1,(width-85)/view.p.measureText(Texts.t(name)));
        view.text(c,name,x+72,y+43,size,active?GOLD:WHITE);
    }

    void drawMap(Canvas c){
        view.drawBackdrop(c);
        c.drawColor(0xa5102425);
        float side=MAP_SIDE,left=mapLeft(),top=mapTop(),right=left+side,bottom=top+side;
        boolean wide=view.landscape(),relief=view.islandOpen();
        GameEngine e=view.activity.engine;
        int size=e.mapSize();
        float cardTop=top-(wide?14:100),cardRight=right+(wide?374:14),cardBottom=bottom+(wide?14:102);
        view.box(c,left-14,cardTop,cardRight,cardBottom,32,0xffa38e62);
        view.box(c,left-12,cardTop+2,cardRight-2,cardBottom-2,30,INK);
        mapRope.draw(c,left-11,cardTop+3,cardRight-3,cardBottom-3,29);
        float titleX=wide?right+34:left+14,titleY=wide?top+90:top-59;
        if(relief)view.hud.compass(c,titleX+22,titleY-10);
        String title=Texts.t(e.inFog()?"KÖDSZIGET":e.inReef()?"CSENDES-ZÁTONY":e.inCove()?"USZADÉK-ÖBÖL":"A SZIGET");
        view.text(c,title,titleX+(relief?58:0),titleY,wide&&relief?25:29,GOLD);
        view.p.setTextSize(29);
        view.text(c,IslandHud.place(e),wide?titleX:titleX+(relief?76:18)+view.p.measureText(title),wide?titleY+64:titleY,19,0xffffedc4);
        view.text(c,e.inCove()?DriftwoodCove.tideStatus(e.hour)+" · "+e.weatherName():e.weatherName(),titleX,titleY+34,19,e.inCove()&&e.coveLowTide()?GOLD:0xff9ddbdd);
        if(wide)mapBack.set(titleX,bottom-110,cardRight-34,bottom-30);
        else mapBack.set(right-165,top-86,right,top-14);
        view.box(c,mapBack.left,mapBack.top,mapBack.right,mapBack.bottom,22,0xff234943);
        view.centered(c,"VISSZA",mapBack.centerX(),mapBack.centerY()+8,22,WHITE);
        view.box(c,left-2,top-2,right+2,bottom+2,20,0xffb49b69);
        view.dest.set(left,top,right,bottom);
        mapClip.rewind();
        mapClip.addRoundRect(view.dest,18,18,Path.Direction.CW);
        c.save();
        c.clipPath(mapClip);
        view.p.setColor(Color.WHITE);
        view.p.setFilterBitmap(e.inIsland()||relief);
        Bitmap classic=view.maps.current(e);
        c.drawBitmap(relief?reliefMap.terrain(e,classic,view.objects):classic,null,view.dest,view.p);
        view.p.setFilterBitmap(true);
        view.hud.grid(c,left,top,side,size);
        c.restore();
        if(e.inIsland()){
            view.p.setStrokeCap(Paint.Cap.ROUND);
            for(IslandTrail.Footbridge bridge:IslandTrail.FOOTBRIDGES){
                float py=mapPosition(bridge.row(),top,side,size);
                float bx0=mapPosition(bridge.westBank(),left,side,size),bx1=mapPosition(bridge.eastBank(),left,side,size);
                view.p.setColor(0xaa18404a);view.p.setStrokeWidth(6);c.drawLine(bx0,py+1,bx1,py+1,view.p);   // shadow on the water
                view.p.setColor(DECK_EDGE);view.p.setStrokeWidth(5);c.drawLine(bx0,py,bx1,py,view.p);
                view.p.setColor(DECK);view.p.setStrokeWidth(3);c.drawLine(bx0,py,bx1,py,view.p);
                view.p.setColor(0xffd9b27a);view.p.setStrokeWidth(1);c.drawLine(bx0,py-.8f,bx1,py-.8f,view.p);
            }
            view.p.setStrokeCap(Paint.Cap.BUTT);
        }else if(e.inCove()){
            float fordX=mapPosition(DriftwoodCove.FORD_EAST,left,side,size);
            float fordY=mapPosition(DriftwoodCove.FORD_ROW,top,side,size);
            view.text(c,"Keleti gázló",fordX+13,fordY+13,MAP_LABEL_SIZE,WHITE);
        }
        if(MapImages.onIsland(e))for(int i=0;i<180*180;i++)if(i!=MapImages.ANCHOR_BOULDER&&e.objectAt(i)==MapImages.BOULDER)
            view.itemArt.draw(c,MapImages.BOULDER,mapPosition(i%180,left,side,size),mapPosition(i/180,top,side,size)+7,17,17);
        for(int i:MapImages.marks(e)){
            int id=i<0?-1:e.objectAt(i);if(id<0||i==mapFocus)continue;
            boolean boulder=id==MapImages.BOULDER;
            // The one beside the anchor makes way for the anchor's flag and name.
            boolean aside=boulder&&i==MapImages.ANCHOR_BOULDER;
            int up=aside?-5:9;
            float px=mapPosition(i%180,left,side,size),py=mapPosition(i/180,top,side,size);
            if(aside)px-=MapImages.ASIDE;
            if(relief&&!boulder){view.p.setColor(0x99152d23);c.drawCircle(px,py+1,9,view.p);}
            view.itemArt.draw(c,boulder?id:17,px,py+8,boulder?26:30,boulder?26:30);
            view.p.setTextSize(MAP_LABEL_SIZE);view.p.setTypeface(view.body);
            String name=Texts.t(view.activity.data.items[id].name);
            float labelX=mapLabelLeft(px,view.p.measureText(name),left+side);
            if(aside)labelX=px-15-view.p.measureText(name);
            if(relief){
                view.p.setStyle(Paint.Style.STROKE);view.p.setStrokeWidth(3);
                view.text(c,name,labelX,py-up,MAP_LABEL_SIZE,0xbe122b24);
                view.p.setStyle(Paint.Style.FILL);
            }
            view.p.setShadowLayer(3,0,1,INK);
            view.text(c,name,labelX,py-up,MAP_LABEL_SIZE,WHITE);
            view.p.clearShadowLayer();
        }
        view.finds.marks(c,e,left,top,side);
        view.trail.map(c,e.trail,left,top,side/size,2.2f,Integer.MAX_VALUE);
        if(!e.inReef()&&!e.inFog()){
            int passage=e.passageTile();
            float buoyX=mapPosition(passage%180,left,side,size),buoyY=mapPosition(passage/180,top,side,size);
            view.p.setColor(INK);c.drawCircle(buoyX,buoyY,8,view.p);
            view.p.setColor(BUOY);c.drawCircle(buoyX,buoyY,5,view.p);
            view.text(c,e.inCove()?"Átjáró a szigetre":"Átjáró az öbölbe",buoyX+11,buoyY+19,MAP_LABEL_SIZE,WHITE);
        }
        float px=left+e.x/size*side,py=top+e.y/size*side;
        if(relief)view.hud.mapArrow(c,px,py,90+45*e.playerFacing());
        else{
            view.p.setColor(WHITE);c.drawCircle(px,py,7,view.p);
            view.p.setColor(0xffcf785b);c.drawCircle(px,py,4,view.p);
        }
        if(mapFocus>=0&&e.objectAt(mapFocus)>=0){
            float markerX=mapPosition(mapFocus%180,left,side,size),markerY=mapPosition(mapFocus/180,top,side,size);
            String name=Texts.t(view.activity.data.items[e.objectAt(mapFocus)].name);
            view.p.setTypeface(view.body);view.p.setTextSize(MAP_LABEL_SIZE);
            float width=view.p.measureText(name),labelX=mapLabelLeft(markerX,width,left+side);
            view.box(c,labelX-4,markerY-31,labelX+width+4,markerY-4,5,INK);
            view.p.setColor(0x88fff0b7);c.drawOval(markerX-14,markerY-6,markerX+14,markerY+5,view.p);
            view.itemArt.draw(c,17,markerX,markerY+8,38,38);
            view.text(c,name,labelX,markerY-9,MAP_LABEL_SIZE,GOLD);
        }
        if(wide ? left>=350 : cardBottom+182<view.high()){
            float x=wide?left-342:left, y=wide?top+178:cardBottom+12;
            float w=wide?310:330, step=wide?0:w+12;
            atlasEntry(c,view.maps.island,"A sziget",e.inIsland(),x,y,w);
            atlasEntry(c,view.maps.reef,"Csendes-zátony",e.inReef(),x+step,y+(wide?80:0),w);
            atlasEntry(c,view.maps.cove,"Uszadék-öböl",e.inCove(),x,y+(wide?160:80),w);
            atlasEntry(c,view.maps.fog,"Ködsziget",e.inFog(),x+step,y+(wide?240:80),w);
        }
        if(relief&&mapNotice==null){
            float cx=wide?titleX+152:left+side/2,cy=wide?top+226:bottom+31;
            view.hud.mapArrow(c,cx-129,cy,0);
            view.text(c,e.afloat()?"Tutaj":"Robinson",cx-99,cy+7,21,WHITE);
            view.p.setColor(GOLD);c.drawCircle(cx+37,cy,7,view.p);
            view.text(c,"Célpont",cx+56,cy+7,21,WHITE);
            view.wrapped(c,e.afloat()?"A narancssárga bója az átjáró.":"Koppints a célra az induláshoz.",
                    wide?titleX:cx-150,cy+(wide?64:43),wide?304:440,20,WHITE,3);
            return;
        }
        String hint=e.afloat()?"A fehér pont a tutajod, a narancssárga bója az átjáró."
            :"A fehér pont Robinson. Koppints a célodra vagy egy arany jelölőre az induláshoz.";
        view.wrapped(c,mapNotice==null?hint:mapNotice,titleX,wide?top+200:bottom+32,
                wide?304:644,wide?24:21,mapNotice==null?WHITE:GOLD,wide?10:3);
    }
    void navigateFromMap(float x,float y){
        float side=MAP_SIDE,left=mapLeft(),top=mapTop();
        if(y<=top||y>=top+side||x<=left||x>=left+side)return;
        GameEngine engine=view.activity.engine;
        int size=engine.mapSize();
        int marker=mapMarkerAt(engine,x,y,left,side,size);
        int place=marker>=0?marker:engine.finds.markNear((x-left)/side*size,(y-top)/side*size,side/size);
        int tx=place>=0?place%180:(int)((x-left)/side*size),ty=place>=0?place/180:(int)((y-top)/side*size);
        if(marker<0&&mapFocus==ty*180+tx&&engine.objectAt(mapFocus)<0){
            mapFocus=-1;
            mapNotice="A kijelölt tárgy már nincs ezen a helyen.";
            view.invalidate();
            return;
        }
        if(engine.navigate(tx,ty)){
            view.room.out();
            if(marker>=0)engine.selected=marker;
            closeMap();
        }else{
            mapFocus=marker;
            mapNotice=engine.notice;
        }
    }

    private int mapMarkerAt(GameEngine engine,float x,float y,float left,float side,int size){
        if(mapFocus>=0&&Double.isFinite(mapMarkerDistance(mapFocus,x,y,left,side,size)))return mapFocus;
        int marker=-1;
        double closest=Double.POSITIVE_INFINITY;
        for(int tile:MapImages.marks(engine)){
            if(tile<0)continue;
            double distance=mapMarkerDistance(tile,x,y,left,side,size);
            if(distance<closest){marker=tile;closest=distance;}
        }
        return marker;
    }

    private static double distance(float px,float py,float x,float y){
        double distance=Math.hypot(x-px,y-py);
        return distance<18?distance:Double.POSITIVE_INFINITY;
    }
    private double mapMarkerDistance(int tile,float x,float y,float left,float side,int size){
        if(view.activity.engine.objectAt(tile)<0)return Double.POSITIVE_INFINITY;
        float px=mapPosition(tile%180,left,side,size),py=mapPosition(tile/180,mapTop(),side,size);
        if(tile==MapImages.ANCHOR_BOULDER&&MapImages.onIsland(view.activity.engine))return distance(px-MapImages.ASIDE,py,x,y);
        view.p.setTextSize(MAP_LABEL_SIZE);view.p.setTypeface(view.body);
        float width=view.p.measureText(Texts.t(view.activity.data.items[view.activity.engine.objectAt(tile)].name));
        float labelX=mapLabelLeft(px,width,left+side);
        double distance=Math.hypot(x-px,y-py);
        boolean label=x>=labelX&&x<=labelX+width&&y>=py-29&&y<=py-5;
        return label||distance<18?distance:Double.POSITIVE_INFINITY;
    }
}
