package hu.crusoe.standalone;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.webkit.WebView;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONException;

/**
 * Sebességmérés a teszt alkalmazásokban (.test és .qatest). 90 másodperc játék után
 * magától leáll. A 2D réteg képkockáit a PerfMeter, a 3D nézetét és az akadások
 * okát a lap mérője (art/island/perf.js) adja. Mentést és játékmenetet nem érint.
 */
final class PerfReport {
    static final int SECONDS=90;
    private final GameActivity a;
    PerfReport(GameActivity activity){a=activity;}

    static boolean offered(String packageName){
        return packageName!=null&&(packageName.endsWith(".test")||GameActivity.isQaPackage(packageName));
    }

    private final PerfMeter answers=new PerfMeter(),rests=new PerfMeter();
    private long answeredAt;
    /** From the request of a 3D frame to its answer, and from there to the next request. */
    void asked(long now){if(rests.running&&answeredAt!=0)rests.record(now-answeredAt);}
    void answered(long asked){
        if(!answers.running)return;
        answeredAt=System.nanoTime();
        answers.record(answeredAt-asked);
    }

    /** What Android's own drawing thread and the graphics chip spent on the whole screen. */
    private final java.util.List<PerfMeter> system=java.util.List.of(new PerfMeter(),new PerfMeter(),new PerfMeter());
    private final android.view.Window.OnFrameMetricsAvailableListener listener=(window,metrics,dropped)->{
        system.get(0).record(metrics.getMetric(android.view.FrameMetrics.TOTAL_DURATION));
        system.get(1).record(metrics.getMetric(android.view.FrameMetrics.DRAW_DURATION));
        if(Build.VERSION.SDK_INT>=31)system.get(2).record(metrics.getMetric(android.view.FrameMetrics.GPU_DURATION));
    };
    /** What the native engine found, where it draws. */
    private String told="";
    private int slowed;
    private void watch(boolean on){
        answeredAt=0;
        told=a.gameView.islandOpen()?a.gameView.island.measured(on):"";
        int now=a.gameView.islandOpen()?a.gameView.island.slowed():0;
        if(on)slowed=now;
        else if(!told.isEmpty()&&!holds())told+=String.format(java.util.Locale.ROOT,", magától lassított %d-szer, a végén %.0f FPS ütem",Math.max(0,now-slowed),1000/a.gameView.island.beat());
        for(PerfMeter meter:system)if(on)meter.start("");else meter.stop();
        PerfMeter received=a.gameView.islandOpen()?a.gameView.island.received():null;
        if(received!=null)if(on)received.start("");else received.stop();
        // The page starts its own count anew.
        if(on&&a.gameView.islandOpen())a.gameView.island.ask("window.drawTimes?.()",value->{});
        PerfMeter shown=a.gameView.islandOpen()?a.gameView.island.shown():null;
        if(shown!=null)if(on)shown.start("");else shown.stop();
        if(on){
            answers.start("");rests.start("");
            a.getWindow().addOnFrameMetricsAvailableListener(listener,new android.os.Handler(android.os.Looper.getMainLooper()));
        }else{
            answers.stop();rests.stop();
            try{a.getWindow().removeOnFrameMetricsAvailableListener(listener);}
            catch(IllegalArgumentException ignored){/* It never got to listen. */}
        }
    }
    private static String span(String name,PerfMeter meter){
        return meter.frames()==0?"":String.format(java.util.Locale.ROOT,"\n%s ms: átlag %.1f, p95 %.1f",name,meter.avgFrameMs(),meter.p95FrameMs());
    }
    private String waits(){
        PerfMeter received=a.gameView.islandOpen()?a.gameView.island.received():null;
        return "\nKét kérés egyszerre: "+(twoAtOnce()?"be":"ki")
            +span("3D kérés–válasz",answers)+span("Válasz–következő kérés",rests)
            +(received==null?"":span("Natív motor, választól a rajzolásig",received))+span("Android képkocka",system.get(0))
            +span("Kijelzők rajzolása",system.get(1))+span("Teljes képernyő a grafikus chipen",system.get(2))+beat()+told;
    }
    /** How evenly the 3D pictures reached the screen, which the page itself cannot see. */
    private String beat(){
        PerfMeter shown=a.gameView.islandOpen()?a.gameView.island.shown():null;
        if(shown==null||shown.frames()==0)return "";
        double due=a.gameView.island.beat(),early=due-4.2,late=due+4.2;
        return String.format(java.util.Locale.ROOT,
            "\n3D-kép a kijelzőn: %.0f/mp, ütem %.1f ms, ütemre %.0f%%, korán %.0f%%, legfeljebb 12 ms-ot késik %.1f%%, többet %.1f%%",
            shown.avgFps(),due,shown.share(early,late),shown.share(0,early),shown.share(late,due+12.5),shown.share(due+12.5,1000));
    }
    /** Fewer pictures: his choice, or what the round of the walk asks for. */
    private boolean fewer;
    int frames(){return !walking?a.graphics().frames():fewer?45:60;}

    /** Test app only: the same way can be measured in the sun and in the rain. The choice is
     *  the saved weatherOverride of ExpansionState; -1 follows the schedule again. */
    private int nextWeather(){
        int now=a.engine.expansion.weatherOverride;
        return now==WeatherSystem.SUNNY?WeatherSystem.RAIN:now<0?WeatherSystem.SUNNY:-1;
    }
    String skyButton(){
        int next=nextWeather();
        return next<0?"Teszt: Időjárás magától változzon":next==WeatherSystem.SUNNY?"Teszt: Legyen napsütés":"Teszt: Legyen eső";
    }
    void nextSky(){
        if(!a.measures())return;
        a.engine.expansion.weatherOverride=nextWeather();
        a.engine.say(a.engine.expansion.weatherOverride<0?"Az időjárás újra magától változik.":"Így marad az idő, amíg vissza nem állítod.");
        a.gameView.invalidate();
    }

    String engineButton(){return "Teszt: Új 3D-motor "+(NativeIsland.chosen(a)?"kikapcsolása":"bekapcsolása");}
    void nextEngine(){
        boolean on=!NativeIsland.chosen(a);
        NativeIsland.choose(a,on);
        a.engine.say(on?"Az új 3D-motor rajzol.":"A régi 3D-motor rajzol.");
        a.gameView.reloadIsland();
    }

    private boolean trying,tryingNew;
    private String over="";
    /** While the native engine tries itself the picture flickers: a cover hides it, and this stands on it. Empty when there is none. */
    String cover(){return trying&&tryingNew&&!walking?Texts.t("Grafikus próba")+over:"";}
    /** The page leaves out one thing after the other and measures each. */
    void tryParts(){
        GameView view=a.gameView;
        if(!a.measures()||trying||view.perf.running||a.spotTour.on())return;
        if(!view.islandOpen()||!view.island.loaded()){a.engine.say("A grafikus próba 3D nézetben indítható.");return;}
        tryingNew=view.island.handed();
        begin(false,tryingNew?"0":"window.startTrials()");
        over="";
        if(tryingNew)view.island.tried(NativeIsland.BEGIN);
        a.engine.say(tryingNew?"Grafikus próba, kb. egy perc. Tedd le a telefont.":"Grafikus próba, kb. másfél perc. Tedd le a telefont, a kamera magától körbefordul.");
        awaitSoon(240,a.engine);
    }

    /** The picture walks by itself, the game stands still: neither hunger nor time goes on. */
    private boolean walking;
    boolean walking(){return walking;}
    /** The graphics trial wants every picture as soon as it can be had. */
    boolean unpaced(){return trying&&!walking;}
    /** Whether a trial sets the beat, so that nothing else may change it. */
    boolean holds(){return trying;}
    String walkButton(){return walking?"Teszt: Bejárás leállítása":"Teszt: Bejárás magától (2,5 perc)";}
    void walk(){
        GameView view=a.gameView;
        if(walking){end();a.engine.say("Bejárás leállítva.");return;}
        if(!a.measures()||trying||view.perf.running)return;
        if(!view.islandOpen()||!view.island.loaded()||!a.engine.inIsland()||a.engine.afloat()||a.engine.indoors()){
            a.engine.say("A bejárás 3D nézetben, a szabadban indítható.");return;
        }
        int[] way=TestWalk.way(a.engine);
        if(way==null){a.engine.say("Innen nincs hová sétálni. Állj nyíltabb helyre.");return;}
        view.resetInput();
        begin(true,TestWalk.script(way));
        a.engine.say("Bejárás, kb. 2,5 perc, a sűrű növényzetben. Tedd le a telefont, magától sétál, a játék addig áll.");
        awaitSoon(300,a.engine);
    }
    /** What Android did with the pictures in each round. */
    String screens="";
    private String round="";
    private long roundFrom;
    /** The round that is being measured now, empty between two and after the last. */
    void leg(String name){
        if(name.equals(round))return;
        if(!round.isEmpty()){
            double seconds=(System.nanoTime()-roundFrom)/1e9;
            watch(false);
            screens+=String.format(java.util.Locale.ROOT,"\n\n%s · kijelző %d Hz, összerakva %.0f/mp",round,
                Math.round(a.getWindowManager().getDefaultDisplay().getRefreshRate()),system.get(0).frames()/seconds)+heat()+waits();
            // How long the page itself worked on its answers: it only tells a moment later.
            String of=round;
            if(a.gameView.islandOpen())a.gameView.island.ask("window.drawTimes?.()",value->{
                String told=plain(value);
                if(!told.isEmpty()&&!"null".equals(told))screens+="\n3D-oldal számolása ("+of+") ms: "+told;
            });
        }
        round=name;
        if(!name.isEmpty()){roundFrom=System.nanoTime();watch(true);}
    }
    boolean busy(){return trying||a.gameView.perf.running;}
    /** The tour of places (SpotTour) measures one place after the other through leg(). */
    private String tour="";
    void tourStart(){screens="";tour="";a.gameView.setKeepScreenOn(true);}
    /** The same three figures from the native engine's own line: pictures a second, 95%, longest; null when it did not draw. */
    static String ownResult(String told){
        java.util.regex.Matcher line=OWN.matcher(told);
        return line.find()?line.group(1)+" kép/mp, p95 "+line.group(2)+" ms, legrosszabb "+line.group(3)+" ms":null;
    }
    private static final java.util.regex.Pattern OWN=java.util.regex.Pattern.compile("([0-9.]+) FPS.*?95%: ([0-9.]+) ms, \\D+?([0-9]+) ms");
    /** What reached the screen in the place that has just been measured. */
    String legResult(){
        PerfMeter shown=a.gameView.islandOpen()?a.gameView.island.shown():null;
        if(shown==null||shown.frames()==0)shown=system.get(0);
        String result=String.format(java.util.Locale.ROOT,"%.0f kép/mp, p95 %.1f ms, legrosszabb %.0f ms",
            shown.avgFps(),shown.p95FrameMs(),shown.worstFrameMs());
        leg("");
        // The native engine draws on its own surface: the pictures of the game screen are not what is seen.
        String own=ownResult(told);
        if(own!=null)result=own;
        return result+heat();
    }
    void tourStop(){leg("");screens="";a.gameView.setKeepScreenOn(false);}
    /** The graphics trial closes the tour; its report carries the places too. */
    void tourTrial(String table){
        tour=table+"\n\nRészletek:"+screens;
        screens="";
        kept().edit().putString("last",phone()+"\n"+tour).apply();
        tryParts();
        if(!trying){a.visit.leave();show(phone()+"\n"+tour);tour="";}
    }
    private void begin(boolean walk,String script){
        screens="";
        trying=true;walking=walk;fewer=false;
        // Nobody touches the phone meanwhile.
        a.gameView.setKeepScreenOn(true);
        a.gameView.island.ask(script,value->{});
    }
    private void end(){
        GameView view=a.gameView;
        if(walking)leg("");
        if(walking&&view.islandOpen())view.island.ask("window.endWalk()",value->{});
        if(trying&&tryingNew&&!walking&&view.islandOpen())view.island.tried(NativeIsland.GIVE_UP);
        trying=walking=false;
        view.setKeepScreenOn(false);
    }
    private void awaitSoon(int left,GameEngine game){a.gameView.postDelayed(()->awaitParts(left,game),1000);}
    private void awaitParts(int left,GameEngine game){
        GameView view=a.gameView;
        if(left==0||a.isFinishing()||!view.islandOpen()||game!=a.engine||view.screen!=GameView.WORLD&&!a.paused){end();return;}
        // An open panel holds the picture up, and with it the measurement.
        if(a.paused){awaitSoon(left,game);return;}
        if(walking){
            view.island.ask("window.trialLeg()",value->{if(walking)leg(plain(value));});
            view.island.ask("window.trialSparing()",value->fewer="true".equals(value));
        }
        if(!walking&&tryingNew){
            String told=view.island.tried(NativeIsland.ASK);
            if(told.startsWith("…")){over=" · "+told.substring(1)+"%";told="";}
            tried(told,left,game);
            return;
        }
        view.island.ask("window.trialReport()",value->tried(plain(value),left,game));
    }
    private void tried(String report,int left,GameEngine game){
        if(report.isEmpty()){awaitSoon(left-1,game);return;}
        end();
        String all=phone()+"\n"+(tour.isEmpty()?"":tour+"\n\n")+report+screens;
        if(!tour.isEmpty())a.visit.leave();
        show(all);
        screens="";tour="";
    }

    void toggle(){
        if(!a.measures()||trying)return;
        if(a.gameView.perf.running){finish();return;}
        GameView view=a.gameView;
        view.perf.start(view.islandOpen()?"3D":"2D");
        if(view.islandOpen())view.island.ask("window.startPerf()",value->{});
        watch(true);
        a.engine.say("FPS-mérés fut. Játssz úgy, ahogy akadni szokott, 90 másodperc múlva jön az eredmény.");
        view.invalidate();
    }

    void finish(){
        GameView view=a.gameView;
        if(!view.perf.running)return;
        view.perf.stop();
        watch(false);
        String phone=phone()+"\n"+view.perf.summary()+waits();
        kept().edit().putString("last",phone).apply();
        if(view.islandOpen())view.island.ask("window.stopPerf()",value->show(phone+"\n"+plain(value)));
        else show(phone);
    }

    /** evaluateJavascript gives a string back as JSON. */
    static String plain(String value){
        try{return new JSONArray("["+value+"]").optString(0,"");}
        catch(JSONException e){return "";}
    }

    private String phone(){
        android.content.pm.PackageInfo web=Build.VERSION.SDK_INT>=26?WebView.getCurrentWebViewPackage():null;
        String version="";
        try{version=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        return "Crusoe "+version+" · "+Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE
            +" · WebView "+(web==null?"?":web.versionName)+" · "
            +Math.round(a.getWindowManager().getDefaultDisplay().getRefreshRate())+" Hz"+heat();
    }

    /** Finer than the seven steps: at 1.00 Android slows the phone down hard. */
    private static String headroom(float load){return load>=0?String.format(java.util.Locale.ROOT,", hőterhelés %.2f",load):"";}

    /** 0 is cool. From 2 on Android slows the phone down to cool it. */
    int warmth(){return Build.VERSION.SDK_INT<29?0:((android.os.PowerManager)a.getSystemService(Context.POWER_SERVICE)).getCurrentThermalStatus();}
    private String heat(){
        if(Build.VERSION.SDK_INT<29)return "";
        return " · melegedés "+warmth()+"/6"
            +(Build.VERSION.SDK_INT<30?"":headroom(((android.os.PowerManager)a.getSystemService(Context.POWER_SERVICE)).getThermalHeadroom(0)));
    }

    /** The last result outlives its window and the app; it is no part of the saved game. */
    private android.content.SharedPreferences kept(){return a.getSharedPreferences("crusoe-perf",Context.MODE_PRIVATE);}
    /** The next picture may be asked for before the last one has come (IslandRenderer.atOnce). On in test
     *  apps, where the test menu turns it off to compare; off in the others until a phone has proved it. */
    boolean twoAtOnce(){
        if(!a.measures())return false;
        if(two==null)two=kept().getBoolean("two",true);
        return two;
    }
    private Boolean two;
    String twoButton(){return twoAtOnce()?"Teszt: Két 3D-kérés egyszerre – kikapcsolás":"Teszt: Két 3D-kérés egyszerre – bekapcsolás";}
    void flipTwo(){
        if(!a.measures())return;
        two=!twoAtOnce();
        kept().edit().putBoolean("two",two).apply();
        a.engine.say(two?"Két 3D-kérés is úton lehet.":"Egyszerre egy 3D-kérés, mint eddig.");
    }
    boolean hasLast(){return kept().contains("last");}
    void showLast(){window(kept().getString("last",""));}

    private void show(String result){
        kept().edit().putString("last",result).apply();
        window(result);
    }

    private void window(String result){
        if(a.isFinishing())return;
        LinearLayout content=a.list();
        a.settingButton(content,"Eredmény másolása",()->{
            ClipboardManager clipboard=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
            if(clipboard!=null)clipboard.setPrimaryClip(ClipData.newPlainText("Crusoe FPS",result));
            a.engine.say("FPS-eredmény a vágólapra másolva.");
        });
        content.addView(a.label(result,14,Color.WHITE));
        GamePanels.Panel[] shown=new GamePanels.Panel[1];
        a.settingButton(content,"Bezárás",()->shown[0].dismiss());
        a.engine.stop();
        a.gameView.resetInput();
        // It opens in the middle of play: a touch beside it or the back key must not close it.
        shown[0]=a.panels.show("FPS-mérés eredménye",content,false,null);
        a.gameView.invalidate();
    }
}
