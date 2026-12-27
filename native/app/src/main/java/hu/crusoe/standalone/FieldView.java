package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import java.io.IOException;

/**
 * The minigames where they happen: over the 2D map, which comes closer, or on
 * the 3D island behind this view (field.js). One plate says how it goes, one
 * round button works everything, and the prize is told on a card.
 */
final class FieldView {
    private static final int INK=0xff102e2e,GOLD=0xffedc37e,WHITE=0xfff6efd9,FOAM=0xfffff3cf;
    static final float CLOSER=1.45f, BUTTON=62;
    /** How far the finger goes for a full pull. */
    private static final float PULL=112;
    private static final float TILE=48, CROWN=2.42f;
    private final GameView view;
    private final IslandHud hud;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path path=new Path();
    private final RectF back=new RectF(),card=new RectF(),done=new RectF();
    private final Shader strain=new LinearGradient(0,0,1,0,new int[]{0xff4f9b63,0xff7fb36a,0xffe0b34e,0xffd2452f},new float[]{0,.45f,.68f,.86f},Shader.TileMode.CLAMP);
    private float closer=1;
    /** The way the camera of the 3D view stands behind him. */
    float look;

    private HarvestGame shown;
    private String result;
    private boolean saveFailed;
    private int thumb=-1,tapped=-1;
    private float startX,startY,fingerX,fingerY,tapX,tapY;

    FieldView(GameView view,IslandHud hud){
        this.view=view;this.hud=hud;
        pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
    }

    private GameEngine engine(){return view.activity.engine;}
    private boolean wide(){return view.width()>view.height();}
    HarvestGame onScreen(){return view.screen==GameView.HARVEST?shown:null;}
    boolean moving(){return shown!=null&&!shown.finished||engine().harvest!=null&&shown==null;}

    /** The palm he throws at is not faded, however near he stands. */
    boolean aimedPalm(int tile){return view.screen==GameView.HARVEST&&shown!=null&&shown.targetTile==tile;}

    /** The scale of the 2D map: close to him in a minigame, back again after it. */
    float closer(boolean flat,float dt){
        if(!flat)return closer=1;
        float wanted=view.screen!=GameView.HARVEST?1:shown!=null&&shown.tool==HarvestGame.COCONUT?wide()?1.75f:1.95f:CLOSER;
        closer+=(wanted-closer)*(1-(float)Math.exp(-dt*6));
        if(Math.abs(closer-wanted)<.004f)closer=wanted;
        return closer;
    }

    // ---- one frame

    void frame(Canvas c){
        HarvestGame active=engine().harvest;
        if(active!=null)remember(active);
        HarvestGame game=shown;
        if(game==null){view.screen=GameView.WORLD;view.lastFrame=0;return;}
        long now=System.nanoTime();
        float dt=view.lastFrame==0?0:Math.min(.1f,(now-view.lastFrame)/1e9f);
        view.lastFrame=now;
        if(!view.activity.paused)game.update(dt);
        if(game.finished&&active!=null&&!saveFailed)settle(active);
        if(view.screen==GameView.DEAD){view.drawDeath(c);return;}
        aim(game,dt);
        view.drawScene(c,dt);
        view.drawHUD(c,0);
        hud(c,game);
    }

    /** Turns both views toward the palm or the water. */
    private void aim(HarvestGame game,float dt){
        GameEngine e=engine();
        float x=targetX(game),y=targetY(game);
        if(view.island!=null){
            FieldShot shot=FieldShot.of(game,e.x,e.y,wide());
            look=shot.look();
            view.island.camera.field(look,shot.lift(),shot.zoom());
        }
        // Between him and the target; the crown is high above the foot of the palm.
        if(game.tool==HarvestGame.COCONUT)view.lookAt((e.x+x)/2,(e.y-1.1f+y+.5f-CROWN)/2,dt);
        else view.lookAt((e.x+x)/2,(e.y-.6f+y)/2,dt);
    }
    private static float targetX(HarvestGame game){return game.pool!=null?game.pool.x():game.targetTile%180+.5f;}
    private static float targetY(HarvestGame game){return game.pool!=null?game.pool.y():game.targetTile/180+.5f;}

    // ---- over the 2D map

    void world(Canvas c,float ox,float oy){
        HarvestGame game=shown;
        if(game==null)return;
        float x=ox+engine().x*TILE,y=oy+engine().y*TILE;
        view.drawPlayer(c,ox,oy); // Nothing may stand before him here.
        if(game.tool==HarvestGame.COCONUT)palm(c,game,x,y,ox+targetX(game)*TILE+3,oy+(targetY(game)+.5f-CROWN)*TILE);
        else if(game.tool==HarvestGame.ROD)rod(c,game,x,y,ox,oy);
        else net(c,game,x,y,ox,oy);
    }

    private Paint fill(int color){pen.setShader(null);pen.setPathEffect(null);pen.setStyle(Paint.Style.FILL);pen.setColor(color);return pen;}
    private Paint line(int color,float width){pen.setShader(null);pen.setPathEffect(null);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(width);pen.setColor(color);return pen;}

    /** Dots along an arc from (x,y) to (tx,ty), as high as `rise` over the straight way. */
    private void dots(Canvas c,float x,float y,float tx,float ty,float rise,int color){
        int count=Math.max(6,(int)(Math.hypot(tx-x,ty-y)/9));
        for(int i=1;i<=count;i++){
            float t=i/(float)count,px=x+(tx-x)*t,py=y+(ty-y)*t-4*rise*t*(1-t);
            float r=2.6f-.9f*t;
            c.drawCircle(px,py,r+1.2f,fill(0x99102e2e));
            c.drawCircle(px,py,r,fill(color));
        }
    }

    /** The reach of the crown on the map. */
    private static final float SPREAD=48;
    private void palm(Canvas c,HarvestGame game,float x,float y,float crownX,float crownY){
        float handX=x+(crownX>=x?15:-15),handY=y-58,ground=y+8;
        boolean aiming=game.aiming()&&!game.flying;
        for(int i=0;i<game.nutHits.length;i++){
            if(game.nutHits[i]==2&&game.nutFall[i]>=1){lying(c,crownX+game.nutU[i]*SPREAD*1.25f,ground+(i%3-1)*6);continue;}
            float shake=game.nutHits[i]==1?(float)Math.sin(game.nutAge[i]*26)*4*Math.max(.12f,1-game.nutAge[i]*1.4f):0;
            float nx=crownX+game.hangsAt(i)*SPREAD+shake,top=crownY-game.nutV[i]*SPREAD;
            float fall=game.nutFall[i];
            float ny=top+(ground+(i%3-1)*6-top)*fall;
            if(fall>0)c.drawLine(nx,ny-26,nx,ny-13,line(0x99ffffff,1.6f));
            nut(c,nx+game.nutU[i]*SPREAD*.25f*fall,ny,9.5f);
            if(aiming&&game.wouldHit(i)){
                c.drawCircle(nx,ny,13,line(0xb0102e2e,4.2f));
                c.drawCircle(nx,ny,13,line(GOLD,2.4f));
            }else if(game.nutHits[i]==1){
                c.drawArc(nx-13,ny-13,nx+13,ny+13,-90,360*game.nutRemaining(i),false,line(0xb0102e2e,4.2f));
                c.drawArc(nx-13,ny-13,nx+13,ny+13,-90,360*game.nutRemaining(i),false,line(FOAM,2.2f));
            }
        }
        if(aiming)dots(c,handX,handY,crownX+game.aimU()*SPREAD,crownY-game.aimV()*SPREAD,16,FOAM);
        if(game.held||game.flying)sling(c,handX,handY,aiming?game.dragX*13:0,aiming?game.dragY*13:0);
        if(!game.flying)return;
        float tx=crownX+game.stoneU*SPREAD,ty=crownY-game.stoneV*SPREAD,t=Math.min(1,game.flight),past=Math.max(0,game.flight-1);
        float sx=handX+(tx-handX)*t+past*(tx-handX)*.35f,sy=handY+(ty-handY)*t-64*t*(1-t)+past*past*190;
        c.drawCircle(sx,sy,4.4f,fill(0xff5d625c));
        c.drawCircle(sx-1,sy-1.2f,2.4f,fill(0xffc9cbbd));
    }
    private void nut(Canvas c,float x,float y,float r){
        c.drawCircle(x,y+1,r+1.4f,fill(0x99211208));
        c.drawCircle(x,y,r,fill(0xff6b4426));
        c.drawCircle(x-r*.25f,y-r*.3f,r*.6f,fill(0xff8d5e36));
        c.drawCircle(x-r*.4f,y-r*.45f,r*.22f,fill(0xffc79a68));
        c.drawCircle(x+r*.3f,y+r*.25f,r*.13f,fill(0xff2f1a0c));
        c.drawCircle(x+r*.55f,y+r*.05f,r*.11f,fill(0xff2f1a0c));
    }
    private void lying(Canvas c,float x,float y){
        c.drawOval(x-12,y-1,x+13,y+6,fill(0x55201408));
        nut(c,x,y-6,9);
    }
    /** A forked branch in the outstretched hand; the pocket follows the pull. */
    private void sling(Canvas c,float x,float y,float pullX,float pullY){
        path.rewind();path.moveTo(x,y+12);path.lineTo(x,y+2);path.quadTo(x-7,y-1,x-6,y-10);
        path.moveTo(x,y+2);path.quadTo(x+7,y-1,x+6,y-10);
        c.drawPath(path,line(0xff4b2d17,4.6f));c.drawPath(path,line(0xffa8713f,2.6f));
        c.drawLine(x-6,y-9,x+pullX,y-3+pullY,line(0xffe6d3a5,1.5f));
        c.drawLine(x+6,y-9,x+pullX,y-3+pullY,line(0xffe6d3a5,1.5f));
        c.drawCircle(x+pullX,y-3+pullY,3,fill(0xff8b8f86));
    }

    private void rod(Canvas c,HarvestGame game,float x,float y,float ox,float oy){
        Pool pool=game.pool;
        boolean left=pool.x()<engine().x;
        float side=left?-1:1,bend=game.phase==HarvestGame.REEL?.35f+.65f*game.tension:game.phase==HarvestGame.LAND?.45f:game.phase==HarvestGame.BITE?.3f:0;
        float handX=x+side*13,handY=y-48;
        float bx=ox+pool.worldX(game.bobU)*TILE,by=oy+pool.worldY(game.bobV)*TILE;
        // The fish is drawn to the shore, right to his feet.
        float in=game.phase==HarvestGame.REEL?Math.min(1,game.reeled):0;
        float shoreX=x+(bx-x)*.22f,shoreY=y+(by-y)*.22f;
        float fx=ox+pool.worldX(game.fishU)*TILE,fy=oy+pool.worldY(game.fishV)*TILE;
        boolean landing=game.phase==HarvestGame.LAND;
        if(landing)in=1;
        if(game.phase==HarvestGame.REEL||landing){bx=fx+(shoreX-fx)*in;by=fy+(shoreY-fy)*in;}
        // In the air it is the fish itself, not its shadow.
        float leap=game.jump>=0?4*game.jump*(1-game.jump):0,lift=game.lifted();
        if(landing){float up=lift*lift*(3-2*lift);bx+=(handX+side*20-bx)*up;by+=(handY+16-by)*up-26*(float)Math.sin(Math.PI*up);}
        double toward=Math.atan2(by-y,bx-x);
        float tipX=handX+side*(46-10*bend)+(float)Math.cos(toward)*bend*10,tipY=handY-40+30*bend+(float)Math.sin(toward)*bend*8;
        if(game.phase==HarvestGame.WAIT)fish(c,fx,fy,.85f,game.fishTurn+(float)Math.PI/2,.42f);
        else if(landing||game.jump>=0){
            float top=by-34*leap;
            if(game.jump>=0){
                for(int i=0;i<2;i++){float r=9+26*((game.jump+i*.5f)%1);c.drawOval(bx-r,by-r*.55f,bx+r,by+r*.55f,line(Color.argb((int)(190*(1-(game.jump+i*.5f)%1)),255,255,255),2));}
                fish(c,bx,by,.8f,(float)toward,.3f);
            }
            c.save();c.rotate(landing?-side*70+9*(float)Math.sin(game.elapsed*23):side*(90*game.jump-45),bx,top);
            view.itemArt.draw(c,game.reward,bx,top+17,34,34);
            c.restore();
            by=top;
        }else if(game.phase==HarvestGame.REEL)fish(c,bx,by,1.05f+.35f*game.puffed(),(float)toward+.9f*game.run()+.5f*(float)Math.sin(game.elapsed*9),.75f);
        float flight=game.castFlight();
        if(flight<1){
            float sx=tipX+(bx-tipX)*flight,sy=tipY+(by-tipY)*flight-120*flight*(1-flight);
            lineTo(c,handX,handY,tipX,tipY,side,.15f,sx,sy,0);bob(c,sx,sy,0);
            return;
        }
        float dip=game.dip();
        if(!landing&&game.jump<0)for(int i=0;i<3;i++){
            float t=(game.elapsed*(dip>.3f?1.5f:.5f)+i/3f)%1,r=6+30*t;
            c.drawOval(bx-r,by-r*.62f,bx+r,by+r*.62f,line(Color.argb((int)((dip>.3f?190:95)*(1-t)),255,255,255),1.6f));
        }
        lineTo(c,handX,handY,tipX,tipY,side,Math.max(.12f,bend),bx,by-4,game.phase>=HarvestGame.REEL?0:18);
        if(game.phase<HarvestGame.REEL)bob(c,bx,by+dip*5,dip);
        if(game.phase==HarvestGame.BITE)mark(c,bx,by-24,1+.12f*(float)Math.sin(game.elapsed*14));
    }
    private void lineTo(Canvas c,float handX,float handY,float tipX,float tipY,float side,float bend,float x,float y,float slack){
        path.rewind();path.moveTo(handX-side*9,handY+8);path.lineTo(handX,handY);
        // Straight at rest, bowed when a fish pulls.
        path.quadTo((handX+tipX)/2-side*7*bend,(handY+tipY)/2-24*bend,tipX,tipY);
        c.drawPath(path,line(0xff47301c,4.6f));c.drawPath(path,line(0xffc9924f,2.5f));
        path.rewind();path.moveTo(tipX,tipY);path.quadTo((tipX+x)/2,(tipY+y)/2+slack,x,y);
        c.drawPath(path,line(0x88102e2e,2.6f));c.drawPath(path,line(0xfff4f1e2,1.2f));
    }
    private void bob(Canvas c,float x,float y,float dip){
        int alpha=(int)(255*(1-.55f*dip));
        c.drawCircle(x,y,6.4f,fill(Color.argb(alpha,40,28,20)));
        c.drawCircle(x,y,5.4f,fill(Color.argb(alpha,255,255,255)));
        c.drawArc(x-5.4f,y-5.4f,x+5.4f,y+5.4f,180,180,true,fill(Color.argb(alpha,229,68,47)));
    }
    void mark(Canvas c,float x,float y,float size){
        pen.setTypeface(GamePanels.HEADING);pen.setTextSize(30*size);
        float half=pen.measureText("!")/2;
        line(0xff4a3312,5);c.drawText("!",x-half,y,pen);
        fill(0xffffe08a);c.drawText("!",x-half,y,pen);
    }
    /** The shadow of a fish below the surface; `turn` is the way it swims. */
    private void fish(Canvas c,float x,float y,float size,float turn,float alpha){
        c.save();c.translate(x,y);c.scale(size,size*.8f);c.rotate((float)Math.toDegrees(turn));
        float wag=(float)Math.sin(shown.elapsed*9+x*.05f)*3.2f;
        path.rewind();path.moveTo(17,0);path.quadTo(5,-8.5f,-11,-1.5f+wag*.3f);path.lineTo(-20,-6+wag);path.quadTo(-17,wag,-20,6+wag);
        path.lineTo(-11,1.5f+wag*.3f);path.quadTo(5,8.5f,17,0);path.close();
        c.drawPath(path,fill(Color.argb((int)(255*alpha),12,62,84)));
        c.restore();
    }

    private void net(Canvas c,HarvestGame game,float x,float y,float ox,float oy){
        Pool pool=game.pool;
        float unit=pool.r()*TILE;
        for(int i=0;i<HarvestGame.SHOAL;i++){
            if(game.caught[i])continue;
            fish(c,ox+pool.worldX(game.shoalU[i])*TILE,oy+pool.worldY(game.shoalV[i])*TILE,.42f+.2f*pool.r(),game.shoalTurn[i],.5f);
        }
        boolean left=pool.x()<engine().x;
        float handX=x+(left?-13:13),handY=y-50;
        if(game.dropping){
            float t=Math.min(1,game.flight),in=game.hauled();
            float cx=ox+pool.worldX(game.castU)*TILE,cy=oy+pool.worldY(game.castV)*TILE;
            float nx=handX+(cx-handX)*t,ny=handY+(cy-handY)*t-90*t*(1-t);
            nx+=(x-nx)*in*.8f;ny+=(y-ny)*in*.8f;
            float r=game.castR*unit*(.25f+.75f*t)*(1-.7f*in);
            c.drawLine(handX,handY,nx,ny,line(0xffe6d3a5,1.4f));
            web(c,nx,ny,r,1,t>=1);
            if(t>=1)for(int i=0;i<Math.min(6,game.caughtNow);i++){
                double a=i*2.4;
                fish(c,nx+(float)Math.cos(a)*r*.5f,ny+(float)Math.sin(a)*r*.42f,.5f,(float)a+game.elapsed*3,.85f);
            }
            float splash=(game.flight-1)/.8f;
            if(splash>0&&splash<1)c.drawCircle(cx,cy,r*(1+.5f*splash),line(Color.argb((int)(200*(1-splash)),255,255,255),2.4f));
        }else if(game.held){
            float cx=ox+pool.worldX(game.netU())*TILE,cy=oy+pool.worldY(game.netV())*TILE,r=game.netR()*unit;
            web(c,cx,cy,r,.6f,false);
            dots(c,handX,handY,cx,cy,30,FOAM);
        }
    }
    private void web(Canvas c,float x,float y,float r,float alpha,boolean wet){
        int a=(int)(255*alpha);
        c.drawCircle(x,y,r,fill(Color.argb((int)(38*alpha),255,255,255)));
        path.rewind();path.addCircle(x,y,r,Path.Direction.CW);
        c.save();c.clipPath(path);
        line(Color.argb((int)(a*.62f),255,243,207),1.1f);
        float gap=Math.max(7,r/3.2f);
        for(float d=0;d<r;d+=gap)for(int s=-1;s<=1;s+=2){
            c.drawLine(x-r,y+s*d,x+r,y+s*d,pen);c.drawLine(x+s*d,y-r,x+s*d,y+r,pen);
        }
        c.restore();
        c.drawCircle(x,y,r,line(0x77102e2e,4.6f));
        c.drawCircle(x,y,r,line(Color.argb(a,255,243,207),wet?2:2.8f));
    }

    // ---- plate, button and card

    /** What is going on, in a few words. */
    String plate(HarvestGame game){
        if(game.tool==HarvestGame.COCONUT)return "Kókusz "+game.total+"/"+HarvestGame.NUTS+" · dobás "+game.attempts+"/"+(game.attempts+game.throwsLeft());
        if(game.tool==HarvestGame.NET)return "Hal "+game.total+"/"+HarvestGame.FISH+" · dobás "+game.attempts+"/"+HarvestGame.CASTS;
        if(game.phase==HarvestGame.BITE)return "Kapás! Nyomd meg a gombot";
        if(game.phase==HarvestGame.LAND)return "Megvan!";
        if(game.phase==HarvestGame.REEL)return game.tension>=HarvestGame.RED?"Engedj a zsinóron!":game.jump>=0?"Ugrik a hal! Most könnyebb"
            :runs(game)?"Oldalra húz! Tarts ellen a nyíl felé":"Húzd be a halat";
        if(game.tooEarly)return "Még ne! Várj, amíg elmerül az úszó";
        if(game.missedHook)return "Elment. Várd a következő kapást";
        return "Várd a kapást";
    }
    private static boolean runs(HarvestGame game){return game.phase==HarvestGame.REEL&&game.jump<0&&Math.abs(game.run())>.45f;}
    private String button(HarvestGame game){
        if(game.tool==HarvestGame.COCONUT)return game.flying?"Repül a kő":"Húzd és engedd";
        if(game.tool==HarvestGame.NET)return game.dropping?"Húzod a hálót":"Tartsd, majd engedd";
        return game.phase==HarvestGame.LAND?"Kifogtad":game.phase==HarvestGame.REEL?"Tartsd nyomva":game.phase==HarvestGame.BITE?"Nyomd meg":"Várj";
    }
    private String icon(HarvestGame game){return game.tool==HarvestGame.COCONUT?"Kókusz":game.tool==HarvestGame.NET?"Hálózás":"Horgászat";}
    float buttonX(){return view.width()-(wide()?170:123);}
    float buttonY(){return view.height()-(wide()?122:215);}
    RectF backArea(){return back;}
    RectF doneArea(){return done;}

    private float measure(String text,float size){pen.setTypeface(GamePanels.BODY);pen.setTextSize(size);return pen.measureText(text);}
    private void text(Canvas c,String text,float x,float y,float size,int color){
        float w=measure(text,size);
        fill(color);
        c.drawText(text,x-w/2,y,pen);
    }
    void pill(Canvas c,String words,float x,float top,float size,int color){
        String text=Texts.t(words);
        size=Math.min(size,size*(view.width()-56)/measure(text,size));
        float half=measure(text,size)/2+size*.8f;
        x=Math.max(half+8,Math.min(view.width()-half-8,x));
        hud.pill(c,x-half,top,x+half,top+size*1.75f,0xf0102e2e);
        text(c,text,x,top+size*1.2f,size,color);
    }
    /** The plates stand in the middle at the top, below the status panel when there is no room beside it. */
    float plateX(){return view.width()/2;}
    float plateTop(){return wide()?18:view.statusBottom()+14;}

    /** What is left of the time at the rod. */
    static String seconds(HarvestGame game){return game.rodSecondsLeft()+(Texts.english?" s":" mp");}
    private void hud(Canvas c,HarvestGame game){
        back.set(view.width()-150,24,view.width()-16,84);
        key(c,back,"Vissza",false,22);
        if(game.finished){card(c,game);return;}
        boolean urgent=game.tool==HarvestGame.ROD&&(game.phase==HarvestGame.BITE||game.phase==HarvestGame.REEL&&game.tension>=HarvestGame.RED);
        pill(c,plate(game),plateX(),plateTop(),24,urgent?GOLD:WHITE);
        if(game.tool==HarvestGame.ROD&&game.phase<HarvestGame.REEL){
            String spot=Texts.t(engine().fishingSpotName());
            pill(c,(spot.isEmpty()?"":Character.toUpperCase(spot.charAt(0))+spot.substring(1)+" · ")+seconds(game),plateX(),plateTop()+50,18,0xffb9cdbb);
        }else if(game.tool==HarvestGame.ROD&&game.phase!=HarvestGame.LAND)pill(c,seconds(game),plateX(),plateTop()+50,18,0xffb9cdbb);
        float x=buttonX(),y=buttonY();
        if(game.tool==HarvestGame.COCONUT&&game.held){
            float px=x+game.dragX*PULL,py=y+game.dragY*PULL;
            pen.setPathEffect(null);
            line(GOLD,5);pen.setPathEffect(new DashPathEffect(new float[]{2,11},0));
            c.drawLine(x,y,px,py,pen);pen.setPathEffect(null);
        }
        c.save();c.translate(x,y);
        if(game.held)c.scale(.93f,.93f);
        hud.actionDisc(c,icon(game),-1,BUTTON);
        c.restore();
        pill(c,button(game),x,y+BUTTON-8,20,WHITE);
        if(game.tool==HarvestGame.COCONUT&&game.held){
            float px=x+game.dragX*PULL,py=y+game.dragY*PULL;
            c.drawCircle(px,py,22,fill(0x55ffffff));c.drawCircle(px,py,22,line(0xe6ffffff,2.6f));
        }
        if(game.phase==HarvestGame.REEL)gauge(c,game,x-BUTTON-168,y-10);
        if(runs(game)&&game.pool!=null)against(c,game,x,y);
    }
    /** Three arrow heads beside the button: this way he pulls against the run of the fish. */
    private void against(Canvas c,HarvestGame game,float x,float y){
        float[] right=rightward(game);
        float way=-Math.signum(game.run()),dx=right[0]*way,dy=right[1]*way,length=(float)Math.hypot(dx,dy);
        if(length<.01f)return;
        dx/=length;dy/=length;
        boolean good=game.steer()>.25f;
        for(int i=0;i<3;i++){
            float at=game.held?14+i*17:BUTTON*.35f+i*17,px=x+dx*at,py=y+dy*at,beat=.45f+.55f*Math.max(0,(float)Math.sin(game.elapsed*7-i*.9f));
            path.rewind();path.moveTo(px-dx*8-dy*11,py-dy*8+dx*11);path.lineTo(px+dx*4,py+dy*4);path.lineTo(px-dx*8+dy*11,py-dy*8-dx*11);
            c.drawPath(path,line(Color.argb((int)(200*beat),16,46,46),9));
            c.drawPath(path,line(good?Color.argb((int)(255*beat),143,214,122):Color.argb((int)(255*beat),255,243,207),4.6f));
        }
    }
    private void gauge(Canvas c,HarvestGame game,float x,float y){
        pill(c,"Zsinór",x+66,y-46,18,WHITE);
        c.drawRoundRect(x-3,y-3,x+135,y+21,12,12,fill(INK));
        c.save();c.translate(x,y);c.scale(132,1);
        fill(Color.WHITE);pen.setShader(strain);
        c.drawRoundRect(0,0,1,18,.07f,9,pen);pen.setShader(null);
        c.restore();
        float at=x+4+124*game.tension;
        c.drawRoundRect(at-4,y-5,at+4,y+23,4,4,fill(INK));
        c.drawRoundRect(at-2.6f,y-4,at+2.6f,y+22,3,3,fill(Color.WHITE));
        // How much of the line is in.
        c.drawRoundRect(x,y+32,x+132,y+39,4,4,fill(0xcc102e2e));
        c.drawRoundRect(x,y+32,x+Math.max(6,132*Math.min(1,game.reeled)),y+39,4,4,fill(FOAM));
    }

    private void key(Canvas c,RectF area,String label,boolean primary,float size){
        boolean down=tapped>=0&&area.contains(tapX,tapY);
        c.drawRoundRect(area.left-2,area.top,area.right+2,area.bottom+4,20,20,fill(0x88081e1c));
        c.drawRoundRect(area.left,area.top,area.right,area.bottom,18,18,fill(primary?0xffad7036:GOLD));
        c.drawRoundRect(area.left+2,area.top+2,area.right-2,area.bottom-2,16,16,fill(primary?(down?0xffdfa65d:GOLD):(down?0xff34645b:0xff143a38)));
        String words=Texts.t(label);
        size=Math.min(size,size*(area.width()-24)/measure(words,size));
        text(c,words,area.centerX(),area.centerY()+size*.35f,size,primary?INK:WHITE);
    }

    static String heading(HarvestGame game,boolean saveFailed){
        if(saveFailed)return "MENTÉSRE VÁR";
        if(!game.won)return "PRÓBÁLD ÚJRA";
        return game.tool==HarvestGame.COCONUT?"SIKERES KÓKUSZSZÜRET":"SIKERES FOGÁS";
    }
    private void card(Canvas c,HarvestGame game){
        String detail=Texts.t(saveFailed?"Az eredmény mentése nem sikerült. Ellenőrizd a tárhelyet, majd próbáld újra.":result==null?"":result);
        float width=Math.min(560,view.width()-60),inner=width-56,cx=view.width()/2;
        java.util.List<String> rows=new java.util.ArrayList<>();
        String row="";
        measure("",22);
        for(String word:detail.split("\\s+")){
            String longer=row.isEmpty()?word:row+" "+word;
            if(!row.isEmpty()&&measure(longer,22)>inner){rows.add(row);row=word;}else row=longer;
        }
        rows.add(row);
        boolean prize=game.won&&!saveFailed;
        float height=64+(prize?104:0)+29*rows.size()+100,top=(view.height()-height)/2;
        card.set(cx-width/2,top,cx+width/2,top+height);
        c.drawRoundRect(card.left-4,card.top+2,card.right+4,card.bottom+8,26,26,fill(0x77061215));
        c.drawRoundRect(card,24,24,fill(GOLD));
        c.drawRoundRect(card.left+2,card.top+2,card.right-2,card.bottom-2,22,22,fill(0xff102e2e));
        String title=Texts.t(heading(game,saveFailed));
        text(c,title,cx,top+46,Math.min(28,28*inner/measure(title,28)),GOLD);
        float y=top+64;
        if(prize){view.itemArt.draw(c,game.reward,cx,y+100,100,100);y+=104;}
        for(String each:rows){text(c,each,cx,y+26,22,WHITE);y+=29;}
        done.set(cx-Math.min(170,inner/2),card.bottom-82,cx+Math.min(170,inner/2),card.bottom-20);
        key(c,done,saveFailed?"MENTÉS ÚJRA":"VISSZA A SZIGETRE",true,24);
    }

    // ---- the finger

    void letGo(){
        thumb=tapped=-1;
        if(shown!=null)shown.letGo();
    }

    boolean touch(MotionEvent event,int action,int index,int pointer,float x,float y){
        if(view.activity.paused)return true;
        HarvestGame game=engine().harvest!=null?engine().harvest:shown;
        if(game==null)return true;
        boolean down=action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN;
        boolean up=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP;
        if(down){
            boolean key=back.contains(x,y)||game.finished&&done.contains(x,y);
            if(key&&tapped<0){tapped=pointer;tapX=x;tapY=y;}
            else if(!game.finished&&thumb<0&&Math.hypot(x-buttonX(),y-buttonY())<=BUTTON+26){
                thumb=pointer;startX=x;startY=y;
                boolean bite=game.phase==HarvestGame.BITE&&game.tool==HarvestGame.ROD;
                game.press();
                if(bite)view.activity.feedback();
            }
        }else if(action==MotionEvent.ACTION_MOVE){
            int at=event.findPointerIndex(thumb);
            if(at>=0){fingerX=view.touchX(event.getX(at));fingerY=view.touchY(event.getY(at));pull(game);}
        }else if(up){
            if(pointer==thumb){
                thumb=-1;fingerX=x;fingerY=y;pull(game);
                int before=game.attempts;
                game.release();
                if(game.attempts>before)view.activity.feedback();
            }else if(pointer==tapped){
                tapped=-1;
                // Only a press that began on the button closes the card.
                if(Math.hypot(x-tapX,y-tapY)<45){
                    if(game.finished&&done.contains(x,y)&&engine().harvest==game)settle(game);
                    else close();
                }
            }
        }
        view.touched();
        return true;
    }
    /** What is to his right when he looks at the water, as a direction on the screen. */
    private float[] rightward(HarvestGame game){
        float yaw=view.island==null?0:view.island.yaw(),sin=(float)Math.sin(yaw),cos=(float)Math.cos(yaw),x=-game.pool.aheadY(),y=game.pool.aheadX();
        return new float[]{x*cos-y*sin,x*sin+y*cos};
    }
    private void pull(HarvestGame game){
        float dx=(fingerX-startX)/PULL,dy=(fingerY-startY)/PULL;
        if(game.tool==HarvestGame.NET){
            // Thrown where the finger points on the screen, however the island is turned.
            float yaw=view.island==null?0:view.island.yaw(),sin=(float)Math.sin(yaw),cos=(float)Math.cos(yaw);
            game.drag(dx*cos+dy*sin,dy*cos-dx*sin);
        }else if(game.tool==HarvestGame.ROD&&game.pool!=null){
            // Left and right as he sees the water.
            float[] right=rightward(game);
            game.drag(dx*right[0]+dy*right[1],0);
        }else game.drag(dx,dy);
    }

    // ---- the prize

    private void remember(HarvestGame game){
        if(game==shown)return;
        shown=game;result=null;saveFailed=false;
    }
    private boolean settle(HarvestGame game){
        remember(game);
        view.resetInput();
        try{result=view.activity.settleHarvest();saveFailed=false;}
        catch(IOException e){saveFailed=true;}
        view.invalidate();
        return !saveFailed;
    }
    boolean settleOnPause(){
        if(view.screen!=GameView.HARVEST)return false;
        HarvestGame active=engine().harvest;
        if(active==null)return result!=null;
        if(!active.finished)return false;
        settle(active);
        return true;
    }
    void close(){
        HarvestGame active=engine().harvest;
        if(active!=null){
            active.leave();
            if(active.finished){
                if(!settle(active)||view.screen==GameView.DEAD)return;
            }else{
                engine().cancelHarvest();
                view.activity.save();
            }
        }
        shown=null;result=null;saveFailed=false;
        view.screen=GameView.WORLD;view.lastFrame=0;view.resetInput();
        if(view.island!=null)view.island.camera.leaveField();
        view.invalidate();
    }
}
