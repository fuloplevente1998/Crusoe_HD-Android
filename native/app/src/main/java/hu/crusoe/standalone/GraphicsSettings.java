package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A 2,5D nézet grafikai fokozata ("graphicsQuality"). Az érték a WebGL-oldal
 * címében jut el a megjelenítőhöz (art/island/quality.js), a játékmentést és
 * a 2D nézetet nem érinti. A közepes fokozat a 0.14-test143 fényeit őrzi.
 */
final class GraphicsSettings {
    static final String MEDIUM="medium",ULTRA="ultra";
    static final String[] LEVELS={"low",MEDIUM,ULTRA};
    private static final String[] NAMES={"Alacsony","Közepes","Ultra"};
    private static final String[] HINTS={
        "Folyamatosabb játék régebbi telefonon, kevesebb részlettel.",
        "Kiegyensúlyozott látvány és sebesség. Ez az alapbeállítás.",
        "Tükröződő víz, fénysugarak, dúsabb növényzet és eső. Erős telefonra, jobban melegít és több energiát használ."};
    private final GameActivity activity;
    private final SharedPreferences prefs;

    GraphicsSettings(GameActivity activity,SharedPreferences prefs){
        this.activity=activity;
        this.prefs=prefs;
    }

    /** Ismeretlen vagy hiányzó érték esetén a közepes fokozat. */
    String level(){
        String saved=prefs.getString("graphicsQuality",MEDIUM);
        for(String level:LEVELS)if(level.equals(saved))return level;
        return MEDIUM;
    }

    void setLevel(String level){prefs.edit().putString("graphicsQuality",level).apply();}

    void build(LinearLayout content){
        content.addView(activity.label("2,5D grafika",17,GamePanels.GOLD));
        LinearLayout row=new LinearLayout(activity);
        content.addView(row,new LinearLayout.LayoutParams(-1,-2));
        Button[] choices=new Button[LEVELS.length];
        TextView hint=activity.label("",14,Color.LTGRAY);
        Runnable refresh=()->{
            String current=level();
            for(int i=0;i<LEVELS.length;i++){
                boolean active=LEVELS[i].equals(current);
                choices[i].setSelected(active);
                if(active)hint.setText(Texts.t(HINTS[i]));
            }
        };
        for(int i=0;i<LEVELS.length;i++){
            String level=LEVELS[i];
            Button choice=activity.panels.button(NAMES[i],false);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-1,1);
            if(i>0)params.setMarginStart(activity.dp(6));
            row.addView(choice,params);
            choices[i]=choice;
            choice.setOnClickListener((View v)->{
                if(v.isSelected())return;
                setLevel(level);
                refresh.run();
                activity.feedback();
                activity.gameView.reloadIsland();
            });
        }
        content.addView(hint);
        refresh.run();
    }
}
