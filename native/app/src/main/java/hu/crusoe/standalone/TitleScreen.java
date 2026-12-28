package hu.crusoe.standalone;

import android.graphics.*;

/**
 * The title screen. Everything is laid out in units of 1/412 of a phone's
 * width, so the same numbers serve the drawing and the touch targets.
 * With a saved adventure "Folytatás" is the main button.
 */
final class TitleScreen {
    static final int NONE=0,RESUME=1,NEW=2,SAVES=3,SETTINGS=4,HUNGARIAN=5,ENGLISH=6;
    private static final float UNIT=720/412f;
    private static final int GOLD=GamePanels.GOLD,IVORY=GamePanels.IVORY,INK=0xff102e2e,SOFT=0xffb4c8bd,NIGHT=0x081f21;
    // Robinson's place in the painting.
    private static final float HERO=1235;

    private final GameActivity activity;
    private final Bitmap art;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF box=new RectF();
    private final RectF[] targets=new RectF[7];
    private SaveSummary summary;
    private String summaryKey="";
    /** As it was drawn last: starting a new adventure keeps its first save at once. */
    private boolean saved;

    TitleScreen(GameActivity activity,Bitmap art){
        this.activity=activity;
        this.art=art;
        for(int i=0;i<targets.length;i++)targets[i]=new RectF();
    }

    /** The button under a point of the 720 unit wide scene. */
    int at(float x,float y){
        for(int i=1;i<targets.length;i++)if(targets[i].contains(x/UNIT,y/UNIT))return i;
        return NONE;
    }

    /** Where a button lies in the scene, empty while it is not shown. */
    RectF bounds(int target){
        RectF at=targets[target];
        return new RectF(at.left*UNIT,at.top*UNIT,at.right*UNIT,at.bottom*UNIT);
    }

    void tap(float x,float y){
        int target=at(x,y);
        if(target==NONE)return;
        activity.feedback();
        switch(target){
            case RESUME -> activity.start(true);
            case NEW -> {if(activity.hasSave())activity.confirmNewGame();else activity.start(false);}
            case SAVES -> activity.settings(SettingsPanel.SAVES);
            case SETTINGS -> activity.settings(SettingsPanel.GAME);
            default -> activity.setLanguage(target==ENGLISH);
        }
    }

    private SaveSummary summary(){
        String key=activity.saveKey();
        if(!key.equals(summaryKey)){
            summaryKey=key;
            summary=activity.saveSummary();
        }
        return summary;
    }

    /** `edge` holds the cutout margins around the scene, all in scene units. */
    void draw(Canvas c,float width,float height,RectF edge){
        for(RectF target:targets)target.setEmpty();
        float w=width/UNIT,h=height/UNIT;
        c.save();
        c.scale(UNIT,UNIT);
        RectF full=new RectF(-edge.left/UNIT,-edge.top/UNIT,w+edge.right/UNIT,h+edge.bottom/UNIT);
        boolean save=saved=activity.hasSave();
        // Too low for the tall layout as well: small landscape windows and square screens.
        if(w>h||h<600)beside(c,w,h,full,save);else below(c,w,h,full,save);
        language(c,w-14-94,14);
        c.restore();
    }

    /** The same painting and name without the buttons, until the island is there: `ready` fills the bar, `words` lets it come. */
    void loading(Canvas c,float width,float height,RectF edge,float ready,float words,boolean slow){
        float w=width/UNIT,h=height/UNIT;
        c.save();
        c.scale(UNIT,UNIT);
        RectF full=new RectF(-edge.left/UNIT,-edge.top/UNIT,w+edge.right/UNIT,h+edge.bottom/UNIT);
        float x=18,wide=w-36,y;
        if(w>h||h<600){
            x=Math.min(28,w*.06f);wide=Math.min(384,w-2*x);y=(88+h)/2;
            besidePicture(c,full,x+wide);
            logo(c,x,88,46,false);
        }else{
            float bottom=h-16,card=bottom-17-14-64-14-178,first=bottom-17-8-48-10-66-14-66;
            belowPicture(c,w,full,(saved?card:first-34)-32);
            logo(c,x,saved?card-16:first-50,66,true);
            y=(saved?card:first)+40;
        }
        if(words>0){
            int layer=c.saveLayerAlpha(null,Math.round(255*words));
            text(c,"A sziget betöltése…",x,y,17,IVORY,wide);
            box.set(x,y+16,x+wide,y+24);
            p.setColor(0xff102e2e);
            c.drawRoundRect(box,4,4,p);
            box.right=x+Math.max(8,wide*ready);
            p.setColor(GOLD);
            c.drawRoundRect(box,4,4,p);
            if(slow)text(c,"Koppints, ha addig 2D-ben kezdenéd.",x,y+54,15,SOFT,wide);
            c.restoreToCount(layer);
        }
        c.restore();
    }

    private void below(Canvas c,float w,float h,RectF full,boolean save){
        // The painting ends behind the title, so Robinson stays whole on short screens too.
        float x=18,width=w-36,bottom=h-16;
        float row=bottom-17-14-64,card=row-14-178,gear=bottom-17-8-48,first=gear-10-66-14-66;
        belowPicture(c,w,full,(save?card:first-34)-32);
        version(c,w/2,bottom-3,true);
        if(save){
            small(c,row,x,width,64);
            card(c,x,card,width,54);
            logo(c,x,card-16,66,true);
        }else{
            quiet(c,x,gear,width);
            restore(c,x,gear-10-66,width,66);
            primary(c,NEW,"Új kaland",x,first,width,66,23);
            text(c,"Egy sziget. Egy esély a túlélésre.",x,first-20,16,IVORY,width);
            logo(c,x,first-50,66,true);
        }
    }
    private void belowPicture(Canvas c,float w,RectF full,float ends){
        float tall=Math.max(360,ends),dusk=tall*.52f,zoom=(tall-full.top)/art.getHeight(),wide=art.getWidth()*zoom;
        float left=Math.max(full.right-wide,Math.min(full.left,w*.64f-HERO*zoom));
        p.setColor(0xff000000|NIGHT);
        c.drawRect(full,p);
        paint(c,left,full.top,wide,tall-full.top);
        p.setShader(new LinearGradient(0,dusk,0,tall,
            new int[]{NIGHT,0x8c000000|NIGHT,0xff000000|NIGHT},new float[]{0,.45f,.98f},Shader.TileMode.CLAMP));
        c.drawRect(full.left,dusk,full.right,tall+1,p);
        p.setShader(null);
    }

    private void beside(Canvas c,float w,float h,RectF full,boolean save){
        float x=Math.min(28,w*.06f),width=Math.min(384,w-2*x);
        besidePicture(c,full,x+width);
        logo(c,x,88,46,false);
        // The language switch needs the corner on narrow windows.
        if(w>x+width+120)version(c,x+width,78,false);
        float row=h-14-56;
        if(save){
            small(c,row,x,width,56);
            card(c,x,(88+row-172)/2,width,48);
        }else{
            float first=Math.max(100,(88+h-14-196)/2);
            text(c,"Egy sziget. Egy esély a túlélésre.",x,first+14,15,IVORY,width);
            primary(c,NEW,"Új kaland",x,first+30,width,58,21);
            restore(c,x,first+100,width,60);
            quiet(c,x,first+166,width);
        }
    }
    private void besidePicture(Canvas c,RectF full,float words){
        float zoom=Math.max(full.width()/art.getWidth(),full.height()/art.getHeight());
        float wide=art.getWidth()*zoom,tall=art.getHeight()*zoom;
        paint(c,full.left+(full.width()-wide)*.72f,full.top+(full.height()-tall)*.5f,wide,tall);
        float solid=words-full.left,span=full.width();
        p.setShader(new LinearGradient(full.left,0,full.right,0,
            new int[]{0xf0000000|NIGHT,0xcc000000|NIGHT,NIGHT},
            new float[]{0,Math.min(.8f,solid*.85f/span),Math.min(1,solid*1.4f/span)},Shader.TileMode.CLAMP));
        c.drawRect(full,p);
        p.setShader(null);
    }

    private void paint(Canvas c,float left,float top,float width,float height){
        p.setShader(null);
        p.setColor(Color.WHITE);
        box.set(left,top,left+width,top+height);
        c.drawBitmap(art,null,box,p);
    }

    private void logo(Canvas c,float x,float bottom,float size,boolean subtitle){
        float y=bottom;
        if(subtitle){
            p.setLetterSpacing(.2f);
            p.setTypeface(GamePanels.HEADING);
            p.setTextSize(13);
            p.setColor(GOLD);
            String name=Texts.t("HAJÓTÖRÖTT");
            c.drawText(name,x,y-4,p);
            float line=x+p.measureText(name)+8;
            p.setLetterSpacing(0);
            c.drawRect(line,y-9,x+300,y-8,p);
            y-=26;
        }
        p.setTypeface(GamePanels.HEADING);
        p.setColor(IVORY);
        p.setShadowLayer(9,0,3,0xc0001414);
        p.setTextSize(size);
        c.drawText("CRUSOE",x-size*.04f,y-size*.1f,p);
        p.setTextSize(size*.44f);
        p.setLetterSpacing(.26f);
        c.drawText("ROBINSON",x,y-size*.98f,p);
        p.setLetterSpacing(0);
        p.clearShadowLayer();
    }

    private void card(Canvas c,float x,float y,float width,float button){
        SaveSummary saved=summary();
        plate(c,x,y,width,button+124,18,0xf5204b45,0xf7113331,0xff537266,1);
        float in=x+14,inner=width-28;
        if(saved==null)text(c,"Mentett kaland",in,y+36,20,IVORY,inner);
        else{
            String when=saved.saved();
            p.setTypeface(GamePanels.BODY);
            p.setTextSize(13);
            float room=p.measureText(when);
            text(c,when,in+inner-room,y+35,13,SOFT,inner);
            heading(c,saved.time(),in,y+36,20,IVORY,inner-room-10);
            text(c,saved.place(),in,y+58,14,GOLD,inner);
            saved.bars(c,p,in,y+72,inner);
        }
        primary(c,RESUME,"Folytatás",in,y+110,inner,button,20);
    }

    private void small(Canvas c,float y,float x,float width,float height){
        float side=(width-20)/3;
        for(int i=0;i<3;i++){
            float left=x+i*(side+10);
            secondary(c,i==0?NEW:i==1?SAVES:SETTINGS,left,y,side,height);
            int icon=i==0?MenuIcons.FLAG:i==1?MenuIcons.CLOUD:MenuIcons.SLIDERS;
            MenuIcons.draw(c,p,icon,left+side/2-11,y+height/2-24,22,GOLD,1.8f);
            middle(c,i==0?"Új kaland":i==1?"Mentések":"Beállítások",left+side/2,y+height/2+18,14,IVORY,side-10,GamePanels.BODY);
        }
    }

    private void restore(Canvas c,float x,float y,float width,float height){
        secondary(c,SAVES,x,y,width,height);
        MenuIcons.draw(c,p,MenuIcons.CLOUD,x+18,y+height/2-13,26,GOLD,1.7f);
        heading(c,"Van már mentésem",x+58,y+height/2-4,17,IVORY,width-72);
        text(c,"Visszatöltés Google Drive-ból vagy fájlból",x+58,y+height/2+17,13,SOFT,width-72);
    }

    private void quiet(Canvas c,float x,float y,float width){
        targets[SETTINGS].set(x,y,x+width,y+48);
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(16);
        float half=(p.measureText(Texts.t("Beállítások"))+30)/2,middle=x+width/2;
        MenuIcons.draw(c,p,MenuIcons.SLIDERS,middle-half,y+14,20,GOLD,1.8f);
        text(c,"Beállítások",middle-half+30,y+30,16,IVORY,width);
    }

    private void language(Canvas c,float x,float y){
        targets[HUNGARIAN].set(x-6,y-8,x+47,y+50);
        targets[ENGLISH].set(x+47,y-8,x+106,y+50);
        plate(c,x,y,94,44,14,0xe0102e2e,0xe0102e2e,GOLD,1.5f);
        boolean english=Texts.english;
        c.save();
        c.clipRect(english?x+47:x,y,english?x+94:x+47,y+44);
        plate(c,x,y,94,44,14,GOLD,GOLD,GOLD,1.5f);
        c.restore();
        for(int i=0;i<2;i++){
            boolean on=i==1==english;
            middle(c,i==0?"HU":"EN",x+24+i*46,y+27,14,on?INK:IVORY,40,on?GamePanels.HEADING:GamePanels.BODY);
        }
    }

    private void primary(Canvas c,int target,String name,float x,float y,float width,float height,float size){
        targets[target].set(x,y,x+width,y+height);
        plate(c,x,y,width,height,16,0xffffda92,0xffe6aa56,0xffffe9bd,2);
        p.setTypeface(GamePanels.HEADING);
        p.setTextSize(size);
        float half=(p.measureText(Texts.t(name))+34)/2,middle=x+width/2;
        heading(c,name,middle-half,y+height/2+size*.35f,size,INK,width-60);
        MenuIcons.draw(c,p,MenuIcons.ARROW,middle+half-22,y+height/2-11,22,INK,2.4f);
    }

    private void secondary(Canvas c,int target,float x,float y,float width,float height){
        targets[target].set(x,y,x+width,y+height);
        plate(c,x,y,width,height,15,0xff28554e,0xff163d39,GOLD,1.5f);
    }

    private void plate(Canvas c,float x,float y,float width,float height,float radius,int top,int base,int edge,float line){
        float inset=line/2;
        box.set(x+inset,y+inset,x+width-inset,y+height-inset);
        p.setColor(Color.WHITE);
        p.setShader(new LinearGradient(0,y,0,y+height,top,base,Shader.TileMode.CLAMP));
        c.drawRoundRect(box,radius,radius,p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(line);
        p.setColor(edge);
        c.drawRoundRect(box,radius,radius,p);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeWidth(0);
    }

    private void version(Canvas c,float x,float y,boolean centre){
        String name=Texts.t("Verzió ")+activity.versionLabel;
        p.setTypeface(GamePanels.BODY);
        p.setTextSize(12);
        p.setColor(SOFT);
        c.drawText(name,x-p.measureText(name)*(centre?.5f:1),y,p);
    }

    private void heading(Canvas c,String s,float x,float y,float size,int color,float most){
        write(c,Texts.t(s),x,y,size,color,most,GamePanels.HEADING);
    }
    private void text(Canvas c,String s,float x,float y,float size,int color,float most){
        write(c,Texts.t(s),x,y,size,color,most,GamePanels.BODY);
    }
    private void middle(Canvas c,String s,float x,float y,float size,int color,float most,Typeface face){
        String shown=Texts.t(s);
        p.setTypeface(face);
        p.setTextSize(size);
        float width=Math.min(most,p.measureText(shown));
        write(c,shown,x-width/2,y,size,color,most,face);
    }
    /** Long words shrink to the room they have. */
    private void write(Canvas c,String s,float x,float y,float size,int color,float most,Typeface face){
        p.setTypeface(face);
        p.setTextSize(size);
        p.setColor(color);
        float width=p.measureText(s);
        if(width>most)p.setTextSize(size*most/width);
        c.drawText(s,x,y,p);
    }
}
