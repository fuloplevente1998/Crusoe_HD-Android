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

    void toggle(){
        if(!a.measures())return;
        if(a.gameView.perf.running){finish();return;}
        GameView view=a.gameView;
        view.perf.start(view.islandOpen()?"3D":"2D");
        if(view.islandOpen())view.island.ask("window.startPerf()",value->{});
        a.engine.say("FPS-mérés fut. Játssz úgy, ahogy akadni szokott, 90 másodperc múlva jön az eredmény.");
        view.invalidate();
    }

    void finish(){
        GameView view=a.gameView;
        if(!view.perf.running)return;
        view.perf.stop();
        String phone=phone()+"\n"+view.perf.summary();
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
            +Math.round(a.getWindowManager().getDefaultDisplay().getRefreshRate())+" Hz";
    }

    private void show(String result){
        if(a.isFinishing())return;
        LinearLayout content=a.list();
        a.settingButton(content,"Eredmény másolása",()->{
            ClipboardManager clipboard=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
            if(clipboard!=null)clipboard.setPrimaryClip(ClipData.newPlainText("Crusoe FPS",result));
            a.engine.say("FPS-eredmény a vágólapra másolva.");
        });
        content.addView(a.label(result,14,Color.WHITE));
        a.engine.stop();
        a.gameView.resetInput();
        a.panels.show("FPS-mérés eredménye",content,false,()->{});
        a.gameView.invalidate();
    }
}
