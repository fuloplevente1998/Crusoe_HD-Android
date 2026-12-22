package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * A 2,5D kamera beallitasai: az automatikus kovetes valasztoja es a
 * forgasi erzekenyseg csuszkaja, a hozzajuk tartozo ket SharedPreferences
 * ertekkel ("autoCamera", "cameraSensitivityPercent").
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

    int sensitivity(){
        return prefs.getInt("cameraSensitivityPercent",IslandCamera.DEFAULT_PERCENT);
    }

    /** Felépíti a kamera-blokkot a kapott tartályba; a visszaadott frissítő
     *  a panel újramegjelenésekor szinkronizálja a vezérlőket. */
    Runnable build(LinearLayout content){
        content.addView(activity.label("2,5D kamera",17,GamePanels.GOLD));
        LinearLayout row=new LinearLayout(activity);
        content.addView(row,new LinearLayout.LayoutParams(-1,-2));
        Button manual=activity.panels.button("Kézi",false);
        Button follow=activity.panels.button("Követés",false);
        row.addView(manual,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-1,1);
        right.setMarginStart(activity.dp(6));
        row.addView(follow,right);
        final int step=5;
        TextView speed=activity.label("",14,GamePanels.IVORY);
        content.addView(speed);
        SeekBar slider=new SeekBar(activity);
        slider.setTag("camera-sensitivity");
        slider.setMax((IslandCamera.MAX_PERCENT-IslandCamera.MIN_PERCENT)/step);
        slider.setProgressTintList(ColorStateList.valueOf(GamePanels.GOLD));
        slider.setThumbTintList(ColorStateList.valueOf(GamePanels.GOLD));
        content.addView(slider,new LinearLayout.LayoutParams(-1,activity.dp(48)));
        String caption=Texts.t("Forgásérzékenység");
        slider.setContentDescription(caption);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar bar,int progress,boolean user){
                int percent=IslandCamera.MIN_PERCENT+progress*step;
                speed.setText(caption+" · "+percent+"%");
                if(percent!=sensitivity()){
                    prefs.edit().putInt("cameraSensitivityPercent",percent).apply();
                    activity.gameView.updateCameraSensitivity(percent);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar){}
            @Override public void onStopTrackingTouch(SeekBar bar){}
        });
        TextView hint=activity.label("",14,Color.LTGRAY);
        content.addView(hint);
        Runnable refresh=()->{
            slider.setProgress((sensitivity()-IslandCamera.MIN_PERCENT)/step);
            speed.setText(caption+" · "+sensitivity()+"%");
            boolean enabled=autoCamera();
            manual.setSelected(!enabled);
            follow.setSelected(enabled);
            hint.setText(Texts.t(enabled
                ?"A kamera menetirányba fordul. Húzás után 4 másodpercig vár."
                :"A kamera szögét vízszintes húzással állíthatod."));
        };
        View.OnClickListener choose=v->{
            if(v.isSelected())return;
            prefs.edit().putBoolean("autoCamera",v==follow).apply();
            refresh.run();
            activity.feedback();
        };
        manual.setOnClickListener(choose);
        follow.setOnClickListener(choose);
        refresh.run();
        return refresh;
    }
}
