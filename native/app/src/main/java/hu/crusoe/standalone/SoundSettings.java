package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Three volumes on a sheet of their own; every slider can be heard while it moves. */
final class SoundSettings {
    private static final int STEP=5;
    private final GameActivity activity;
    private final SharedPreferences prefs;
    private final SettingsPanel look;

    SoundSettings(GameActivity activity,SharedPreferences prefs,SettingsPanel look){
        this.activity=activity;this.prefs=prefs;this.look=look;
    }

    void show(){
        LinearLayout content=activity.list();
        SoundBoard sound=activity.sound;
        add(content,"Zene",SoundBoard.MUSIC,sound::sampleMusic);
        add(content,"Környezet",SoundBoard.AMBIENCE,()->{});
        add(content,"Hatások",SoundBoard.EFFECTS,()->sound.play("pick_wood",1,0,1,0));
        TextView hint=look.text("Környezet: tenger, erdő, időjárás. Hatások: lépések, állatok, műveletek. Ha már szól zene a telefonon, a játék nem indít másikat.",14,SettingsPanel.SOFT);
        hint.setPadding(0,activity.dp(8),0,activity.dp(4));
        content.addView(hint);
        GamePanels.Panel[] panel=new GamePanels.Panel[1];
        activity.settingButton(content,"Vissza",()->panel[0].cancel());
        panel[0]=sound.volumes=activity.panels.show(Texts.t("Hangerő"),content,true,()->{});
    }

    private void add(LinearLayout content,String name,String key,Runnable sample){
        SoundBoard sound=activity.sound;
        String caption=Texts.t(name);
        LinearLayout row=new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView words=look.text(caption,16,GamePanels.IVORY),value=look.text("",15,GamePanels.GOLD);
        value.setGravity(Gravity.END);
        SeekBar bar=new SeekBar(activity);
        bar.setTag("volume:"+key);
        bar.setMax(100/STEP);
        bar.setContentDescription(caption);
        look.slider(bar);
        row.addView(words,new LinearLayout.LayoutParams(activity.dp(112),-2));
        row.addView(bar,new LinearLayout.LayoutParams(0,activity.dp(56),1));
        row.addView(value,new LinearLayout.LayoutParams(activity.dp(48),-2));
        content.addView(row,new LinearLayout.LayoutParams(-1,-2));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar view,int progress,boolean user){
                int percent=progress*STEP;
                value.setText(percent==0?Texts.t("Ki"):percent+"%");
                if(percent==sound.percent(key))return;
                prefs.edit().putInt(key,percent).apply();
                sound.applyVolumes();
            }
            @Override public void onStartTrackingTouch(SeekBar view){}
            @Override public void onStopTrackingTouch(SeekBar view){sample.run();}
        });
        bar.setProgress(Math.round(sound.percent(key)/(float)STEP));
        if(value.length()==0)value.setText(Texts.t("Ki"));
    }
}
