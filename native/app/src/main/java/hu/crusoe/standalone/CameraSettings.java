package hu.crusoe.standalone;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * A 3D kamera beallitasai: az automatikus kovetes valasztoja es a
 * forgasi erzekenyseg csuszkaja, a hozzajuk tartozo ket SharedPreferences
 * ertekkel ("autoCamera", "cameraSensitivityPercent"), valamint a
 * kamera tavolsaga ("cameraZoom") es a nezet ("view3d").
 *
 * A GameActivity-bol szerveztem ki valtozatlan viselkedessel: a panelt a
 * beallitasok es a piheno menu is hasznalja, a GameView pedig a ket
 * erteklekerdezot hivja. A gazda feluleteit (cimke, gomb, rezges/hang
 * visszajelzes) az activity adja, ez az osztaly csak a sajat UI-t epit.
 */
final class CameraSettings {
    private final GameActivity activity;
    private final SharedPreferences prefs;

    CameraSettings(GameActivity activity,SharedPreferences prefs){
        this.activity=activity;
        this.prefs=prefs;
    }

    boolean autoCamera(){return prefs.getBoolean("autoCamera",true);}
    boolean twoHanded(){return prefs.getBoolean("twoHandedControls",true);}
    /** A kétkezes irányítás kamerájának utoljára beállított magassága. */
    float lift(){return prefs.getFloat("cameraLift",IslandCamera.DEFAULT_LIFT);}
    void keepLift(float lift){prefs.edit().putFloat("cameraLift",lift).apply();}
    /** A kamera távolsága a szokásoshoz mérve, csúszkával és két ujjal állítható. */
    float zoom(){return prefs.getFloat("cameraZoom",1);}
    void keepZoom(float zoom){prefs.edit().putFloat("cameraZoom",zoom).apply();}
    /** Melyik nézetben hagyta abba a játékot: a következő indulás abban nyílik meg. */
    boolean view3d(){return prefs.getBoolean("view3d",!shortOfMemory());}
    /** Az első indulás is 3D, kivéve a kevés memóriájú telefonon: ott a gomb nyitja meg. */
    private boolean shortOfMemory(){
        return activity.getSystemService(Context.ACTIVITY_SERVICE) instanceof ActivityManager memory&&memory.isLowRamDevice();
    }
    void keepView3d(boolean open){if(open!=view3d())prefs.edit().putBoolean("view3d",open).apply();}

    int sensitivity(){
        return prefs.getInt("cameraSensitivityPercent",IslandCamera.DEFAULT_PERCENT);
    }

    /** Felépíti a kamera-blokkot a kapott tartályba; a visszaadott frissítő
     *  a panel újramegjelenésekor szinkronizálja a vezérlőket. */
    Runnable build(LinearLayout content){
        SettingsPanel look=new SettingsPanel(activity,prefs);
        content.addView(look.heading("Irányítás"));
        Button thumbs=look.segment("Kétkezes"),classic=look.segment("Klasszikus");
        look.segments(content,thumbs,classic);
        TextView guide=look.text("",14,SettingsPanel.SOFT);
        guide.setPadding(0,activity.dp(8),0,activity.dp(12));
        guide.setMinLines(2);
        content.addView(guide);
        content.addView(look.heading("3D kamera"));
        Button manual=look.segment("Kézi");
        Button follow=look.segment("Követés");
        look.segments(content,manual,follow);
        TextView hint=look.text("",14,SettingsPanel.SOFT);
        hint.setPadding(0,activity.dp(8),0,activity.dp(4));
        hint.setMinLines(2);
        content.addView(hint);
        final int step=5;
        TextView speed=look.text("",14,GamePanels.IVORY);
        SeekBar slider=new SeekBar(activity);
        slider.setTag("camera-sensitivity");
        slider.setMax((IslandCamera.MAX_PERCENT-IslandCamera.MIN_PERCENT)/step);
        look.slider(slider);
        content.addView(range(speed,slider),new LinearLayout.LayoutParams(-1,-2));
        String caption=Texts.t("Forgásérzékenység");
        slider.setContentDescription(caption);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar bar,int progress,boolean user){
                int percent=IslandCamera.MIN_PERCENT+progress*step;
                speed.setText(caption+"\n"+percent+"%");
                if(percent!=sensitivity()){
                    prefs.edit().putInt("cameraSensitivityPercent",percent).apply();
                    activity.gameView.updateCameraSensitivity(percent);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar){}
            @Override public void onStopTrackingTouch(SeekBar bar){}
        });
        TextView away=look.text("",14,GamePanels.IVORY);
        SeekBar distance=new SeekBar(activity);
        distance.setTag("camera-distance");
        final int near=Math.round(IslandCamera.NEAREST*100);
        distance.setMax((Math.round(IslandCamera.FARTHEST*100)-near)/step);
        look.slider(distance);
        content.addView(range(away,distance),new LinearLayout.LayoutParams(-1,-2));
        String reach=Texts.t("Kameratávolság"),pinch="% · "+Texts.t("két ujjal is");
        distance.setContentDescription(reach);
        distance.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar bar,int progress,boolean user){
                int percent=near+progress*step;
                // A pinch leaves values between the steps: only a moved slider rounds them.
                if(progress==Math.round((zoom()*100-near)/step))return;
                away.setText(reach+"\n"+percent+pinch);
                keepZoom(percent/100f);
                activity.gameView.setZoom(percent/100f);
            }
            @Override public void onStartTrackingTouch(SeekBar bar){}
            @Override public void onStopTrackingTouch(SeekBar bar){}
        });
        Runnable refresh=()->{
            distance.setProgress(Math.round((zoom()*100-near)/step));
            away.setText(reach+"\n"+Math.round(zoom()*100)+pinch);
            slider.setProgress((sensitivity()-IslandCamera.MIN_PERCENT)/step);
            speed.setText(caption+"\n"+sensitivity()+"%");
            boolean enabled=autoCamera();
            manual.setSelected(!enabled);
            follow.setSelected(enabled);
            boolean both=twoHanded();
            thumbs.setSelected(both);
            classic.setSelected(!both);
            guide.setText(Texts.t(both
                ?"Bal hüvelykujj: mozgás, máshol húzva kamera. Jobbra lent a nagy gomb a fő művelet."
                :"Magas kamera, a műveletek feliratos gombokon."));
            hint.setText(Texts.t(!enabled
                ?both?"A kamera csak akkor fordul, ha húzod.":"A kamera szögét vízszintes húzással állíthatod."
                :both?"Séta közben a kamera mögéd fordul. Húzás után másfél másodpercig vár."
                :"A kamera menetirányba fordul. Húzás után 4 másodpercig vár."));
        };
        View.OnClickListener choose=v->{
            if(v.isSelected())return;
            prefs.edit().putBoolean("autoCamera",v==follow).apply();
            refresh.run();
            activity.feedback();
        };
        View.OnClickListener controls=v->{
            if(v.isSelected())return;
            prefs.edit().putBoolean("twoHandedControls",v==thumbs).apply();
            activity.gameView.applyControls();
            refresh.run();
            activity.feedback();
        };
        thumbs.setOnClickListener(controls);
        classic.setOnClickListener(controls);
        manual.setOnClickListener(choose);
        follow.setOnClickListener(choose);
        refresh.run();
        return refresh;
    }

    /** Name and value on the left, the slider beside them: one row for each setting. */
    private LinearLayout range(TextView caption,SeekBar slider){
        LinearLayout range=new LinearLayout(activity);
        range.setGravity(android.view.Gravity.CENTER_VERTICAL);
        range.addView(caption,new LinearLayout.LayoutParams(activity.dp(136),-2));
        range.addView(slider,new LinearLayout.LayoutParams(0,activity.dp(48),1));
        return range;
    }
}
