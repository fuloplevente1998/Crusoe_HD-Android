package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.io.InputStream;

/**
 * A 3D nézet grafikai fokozata ("graphicsQuality"). Az érték a WebGL-oldal
 * címében jut el a megjelenítőhöz (art/island/quality.js), a játékmentést és
 * a 2D nézetet nem érinti. A közepes fokozat a 0.14-test143 fényeit őrzi.
 */
final class GraphicsSettings {
    static final String MEDIUM="medium",HIGH="high",ULTRA="ultra";
    static final String[] LEVELS={"low",MEDIUM,HIGH,ULTRA};
    private static final String[] NAMES={"Alacsony","Közepes","Magas","Ultra"};
    private static final String[] NOTES={"","Alapbeállítás","","Erős telefonra"};
    private static final String[] HINTS={
        "Folyamatosabb játék régebbi telefonon, kevesebb részlettel.",
        "Kiegyensúlyozott látvány és sebesség.",
        "Az Ultra vize, fényei és esője, ritkább aljnövényzettel. Könnyebb, mint az Ultra.",
        "Tükröződő víz, fénysugarak, dúsabb növényzet és eső. Jobban melegít."};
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

    /** What the 3D page is asked for: his choice, unless a heavy tier did not start since the game was opened. */
    String running(){return activity.easedGraphics&&heavy(level())?MEDIUM:level();}
    /** Too much for some phones: these give way to medium when they do not start. */
    static boolean heavy(String level){return HIGH.equals(level)||ULTRA.equals(level);}

    void setLevel(String level){activity.easedGraphics=false;prefs.edit().putString("graphicsQuality",level).commit();}

    /** One card for each tier, with a picture of the same shore in that tier. */
    void build(SettingsPanel settings,SettingsPanel.Columns page){
        page.across(settings.text("A 3D nézet részletessége. A 2D nézetet nem érinti.",14,SettingsPanel.SOFT));
        View[] cards=new View[LEVELS.length];
        for(int i=0;i<LEVELS.length;i++){
            String level=LEVELS[i];
            cards[i]=card(settings,i);
            cards[i].setSelected(level.equals(level()));
            cards[i].setOnClickListener(v->{
                if(v.isSelected()&&!activity.easedGraphics)return;
                setLevel(level);
                for(View card:cards)card.setSelected(card==v);
                activity.feedback();
                activity.gameView.reloadIsland();
            });
            page.put(cards[i],i%2);
        }
    }

    private View card(SettingsPanel settings,int tier){
        LinearLayout card=new LinearLayout(activity){
            private final Path corners=new Path();
            @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
                corners.rewind();
                corners.addRoundRect(0,0,w,h,activity.dp(18),activity.dp(18),Path.Direction.CW);
            }
            @Override protected void dispatchDraw(Canvas canvas){
                canvas.save();
                canvas.clipPath(corners);
                super.dispatchDraw(canvas);
                canvas.restore();
            }
        };
        card.setTag("graphics:"+LEVELS[tier]);
        card.setFocusable(true);
        card.setMinimumHeight(activity.dp(148));
        StateListDrawable background=new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_selected},activity.panels.shaded(0xff2b5a50,0xff173f3b,18,0xff537266));
        background.addState(new int[]{},activity.panels.shaded(0xff204b45,0xff113331,18,0xff537266));
        card.setBackground(background);
        StateListDrawable frame=new StateListDrawable();
        GradientDrawable gold=activity.panels.surface(Color.TRANSPARENT,18,Color.TRANSPARENT);
        gold.setStroke(activity.dp(3),GamePanels.GOLD);
        frame.addState(new int[]{android.R.attr.state_selected},gold);
        card.setForeground(new RippleDrawable(ColorStateList.valueOf(0x44edc37e),frame,
            activity.panels.surface(Color.WHITE,18,Color.TRANSPARENT)));
        ImageView picture=new ImageView(activity);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try(InputStream in=activity.getAssets().open("art/graphics-"+LEVELS[tier]+".jpg")){
            picture.setImageBitmap(BitmapFactory.decodeStream(in));
        }catch(IOException ignored){
            // The names alone are enough to choose.
        }
        // The picture follows the height of the words beside it.
        FrameLayout window=new FrameLayout(activity){
            @Override protected void onMeasure(int w,int h){
                boolean known=MeasureSpec.getMode(h)==MeasureSpec.EXACTLY;
                super.onMeasure(w,known?h:MeasureSpec.makeMeasureSpec(activity.dp(148),MeasureSpec.EXACTLY));
            }
        };
        window.addView(picture,new FrameLayout.LayoutParams(-1,-1));
        card.addView(window,new LinearLayout.LayoutParams(0,-1,.46f));
        LinearLayout words=new LinearLayout(activity);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setGravity(Gravity.CENTER_VERTICAL);
        words.setPadding(activity.dp(14),activity.dp(10),activity.dp(12),activity.dp(10));
        TextView name=settings.text(NAMES[tier],19,GamePanels.IVORY);
        name.setTypeface(GamePanels.HEADING);
        StateListDrawable check=new StateListDrawable();
        check.addState(new int[]{android.R.attr.state_selected},
            new MenuIcons.Icon(MenuIcons.CHECK,activity.dp(24),GamePanels.GOLD,GamePanels.GOLD,2.8f));
        check.setBounds(0,0,activity.dp(24),activity.dp(24));
        name.setCompoundDrawablesRelative(null,null,check,null);
        words.addView(name,new LinearLayout.LayoutParams(-1,-2));
        if(!NOTES[tier].isEmpty()){
            TextView note=settings.text(NOTES[tier],13,GamePanels.GOLD);
            note.setTypeface(GamePanels.HEADING);
            words.addView(note);
        }
        words.addView(settings.text(HINTS[tier],14,SettingsPanel.SOFT));
        card.addView(words,new LinearLayout.LayoutParams(0,-2,.54f){{gravity=Gravity.CENTER_VERTICAL;}});
        return card;
    }
}
