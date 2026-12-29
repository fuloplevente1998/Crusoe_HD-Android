package hu.crusoe.standalone;

import android.graphics.*;
import java.io.File;
import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/** What the saved adventure looks like from the title screen. Reading it changes nothing. */
final class SaveSummary {
    private static final String[] NAMES={"Élet","Élelem","Víz","Erő"};
    private static final int[] COLORS={0xffe88d7c,0xffe5b75c,0xff6cc3d6,0xff93bd80};
    final int day;
    final float hour;
    final long savedAt;
    private final String area;
    private final float[] values;

    private SaveSummary(GameEngine game,long savedAt){
        day=game.day;
        hour=game.hour;
        area=area(game);
        values=new float[]{game.health,game.food,game.water,game.energy};
        this.savedAt=savedAt;
    }

    /** The adventure that "Folytatás" would open, or null if it cannot be read. */
    static SaveSummary read(GameData data,File directory,File primary,boolean journal){
        GameEngine game=load(data,directory,primary,journal);
        return game==null?null:new SaveSummary(game,primary.lastModified());
    }
    /** The saved game itself, or null. */
    static GameEngine load(GameData data,File directory,File primary,boolean journal){
        GameEngine game=new GameEngine(data);
        try{
            boolean died=journal&&RecoveryJournal.load(directory,false,primary,game);
            if(!died)game.load(primary);
            return game;
        }catch(IOException|RuntimeException e){return null;}
    }

    static String area(GameEngine e){
        return e.inFog()?"KÖDSZIGET"
            :e.inReef()?"CSENDES-ZÁTONY"
            :e.inCove()?(e.afloat()?"USZADÉK-ÖBÖL · TUTAJON":"USZADÉK-ÖBÖL")
            :e.afloat()?"TUTAJON":e.y>120?"DÉLI PART":e.x>115?"KELETI RENGETEG":"A SZIGET BELSEJE";
    }

    String time(){
        return Texts.t(day+". nap")+String.format(Locale.ROOT," · %02d:%02d",(int)hour,(int)((hour%1)*60));
    }

    String place(){
        String name=Texts.t(area).toLowerCase(locale());
        return name.substring(0,1).toUpperCase(locale())+name.substring(1);
    }

    String saved(){return saved(savedAt,System.currentTimeMillis());}

    static String saved(long at,long now){
        if(at<=0)return "";
        Calendar then=Calendar.getInstance(),day=Calendar.getInstance();
        then.setTimeInMillis(at);
        day.setTimeInMillis(now);
        String clock=new SimpleDateFormat("HH:mm",Locale.ROOT).format(new Date(at));
        if(sameDay(then,day))return Texts.t("Mentve ma")+" "+clock;
        day.add(Calendar.DAY_OF_YEAR,-1);
        if(sameDay(then,day))return Texts.t("Mentve tegnap")+" "+clock;
        return Texts.t("Mentve")+" "+DateFormat.getDateInstance(DateFormat.MEDIUM,locale()).format(new Date(at));
    }

    private static boolean sameDay(Calendar a,Calendar b){
        return a.get(Calendar.YEAR)==b.get(Calendar.YEAR)&&a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR);
    }

    private static Locale locale(){return Texts.english?Locale.ENGLISH:new Locale("hu");}

    /** Four captioned bars, 24 units tall, y is the top. */
    void bars(Canvas c,Paint p,float x,float y,float width){bars(c,p,x,y,width,0xffb4c8bd,0xff0a2322);}
    void bars(Canvas c,Paint p,float x,float y,float width,int words,int track){
        float stride=(width+12)/4,bar=stride-12;
        p.setShader(null);
        p.setTypeface(GamePanels.BODY);
        for(int i=0;i<4;i++){
            float left=x+i*stride,top=y+17;
            p.setTextSize(11);
            p.setColor(words);
            c.drawText(Texts.t(NAMES[i]),left,y+10,p);
            p.setColor(track);
            c.drawRoundRect(left,top,left+bar,top+6,3,3,p);
            float full=Math.max(0,Math.min(1,values[i]/100))*bar;
            p.setColor(COLORS[i]);
            if(full>0)c.drawRoundRect(left,top,left+Math.max(6,full),top+6,3,3,p);
        }
    }
}
