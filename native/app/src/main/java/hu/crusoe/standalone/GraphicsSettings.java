package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * A 3D nézet grafikai fokozata ("graphicsQuality"). Az érték a WebGL-oldal
 * címében jut el a megjelenítőhöz (art/island/quality.js), a játékmentést és
 * a 2D nézetet nem érinti. A közepes fokozat a 0.14-test143 fényeit őrzi.
 */
final class GraphicsSettings {
    static final String MEDIUM="medium",HIGH="high",ULTRA="ultra",CUSTOM="custom";
    static final String[] LEVELS={"low",MEDIUM,HIGH,ULTRA,CUSTOM};
    private static final String[] NAMES={"Alacsony","Közepes","Magas","Ultra","Egyedi"};
    private static final String[] HINTS={
        "Folyamatosabb játék régebbi telefonon, kevesebb részlettel.",
        "Alapbeállítás: kiegyensúlyozott látvány, kisebb felbontással és közelebbi látótávval. Kevésbé melegít.",
        "Az Ultra vize, fényei és esője, kisebb felbontással és ritkább aljnövényzettel. Kb. 80%-a az Ultra terhelésének.",
        "Tükröződő víz, fénysugarak, dúsabb növényzet és eső. Jobban melegít.",
        "Magadnak állítod össze. A legtöbbet a felbontás, a növényzet és a fények számítanak. A teljes felbontás erős telefonra való."};
    /** The parts of the custom tier in the order of quality.js, and what each can be: 0, 1 or 2, the size also 3. */
    static final String[] PARTS={"Felbontás","Fények és víz","Árnyékok","Növényzet","Látótávolság","Kidolgozás"};
    private static final String[][] STEPS={{"Kicsi","Közepes","Nagy","Teljes"},{"Egyszerű","Szép","Teljes"},
        {"Alacsony","Közepes","Magas"},{"Ritka","Közepes","Dús"},{"Közeli","Közepes","Távoli"},{"Alacsony","Közepes","Magas"}};
    /** The four tiers in the same words: the custom one starts from the tier used before it. */
    private static final String[] SAME={"000000","101111","111111","222222"};
    private static final int[] FRAMES={30,45,60};
    private static final long REBUILD_MS=900;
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
    static boolean heavy(String level){return HIGH.equals(level)||ULTRA.equals(level)||CUSTOM.equals(level);}

    /** The tier as the 3D page reads it from its address. */
    String address(){return running()+(CUSTOM.equals(running())?"&parts="+parts():"");}

    /** For weak chips: the native engine leaves out what they cannot carry (Trial::LIGHT). */
    boolean light(){return LEVELS[0].equals(running())||CUSTOM.equals(running())&&parts().charAt(1)=='0';}

    void setLevel(String level){
        activity.easedGraphics=false;
        SharedPreferences.Editor edit=prefs.edit();
        if(CUSTOM.equals(level)&&!prefs.contains("graphicsParts"))edit.putString("graphicsParts",parts());
        edit.putString("graphicsQuality",level).commit();
    }

    /** One digit for each part ("graphicsParts"); until he sets any, those of his tier. */
    String parts(){
        String saved=prefs.getString("graphicsParts","");
        if(saved.matches("[0-3][012]{"+(PARTS.length-1)+"}"))return saved;
        int tier=Arrays.asList(LEVELS).indexOf(level());
        return SAME[tier<SAME.length?tier:1];
    }

    private void setPart(int part,int step){
        StringBuilder parts=new StringBuilder(parts());
        parts.setCharAt(part,(char)('0'+step));
        activity.easedGraphics=false;
        prefs.edit().putString("graphicsParts",parts.toString()).commit();
    }

    /** "autoFrames": the game may take fewer pictures a second by itself (Stamina). */
    boolean autoFrames(){return prefs.getBoolean("autoFrames",true);}
    /** A softer picture in place of dropped ones on a hot phone (Pace.h). Off unless he asks for it. */
    boolean softSixty(){return prefs.getBoolean("softSixty",false);}
    /** The pictures a second he wishes for ("frameRate"). The screen makes it an even number. */
    int frames(){
        int saved=prefs.getInt("frameRate",60);
        return saved==30||saved==45?saved:60;
    }

    /** The tiers in one row, the custom one under them with its parts; the pictures a second apart. */
    void build(SettingsPanel settings,SettingsPanel.Columns page){
        LinearLayout tiers=page.card("3D grafika",0),row=new LinearLayout(activity);
        TextView hint=settings.text("",14,SettingsPanel.SOFT);
        hint.setMinLines(2);
        pictures(settings,page.card(null,1));
        LinearLayout own=page.card("Egyedi grafika",1);
        for(int part=0;part<PARTS.length;part++)part(settings,own,part);
        View[] cards=new View[LEVELS.length];
        Runnable refresh=()->{
            int chosen=Arrays.asList(LEVELS).indexOf(level());
            for(int i=0;i<cards.length;i++)cards[i].setSelected(i==chosen);
            hint.setText(Texts.t(HINTS[chosen]));
            own.setVisibility(CUSTOM.equals(level())?View.VISIBLE:View.GONE);
            for(int part=0;part<PARTS.length;part++)for(int step=0;step<STEPS[part].length;step++)
                own.findViewWithTag("part:"+part+step).setSelected(parts().charAt(part)-'0'==step);
        };
        for(int i=0;i<LEVELS.length;i++){
            String level=LEVELS[i];
            boolean custom=CUSTOM.equals(level);
            cards[i]=custom?settings.segment(NAMES[i]):card(settings,i);
            cards[i].setTag("graphics:"+level);
            cards[i].setOnClickListener(v->{
                if(v.isSelected()&&!activity.easedGraphics)return;
                setLevel(level);
                refresh.run();
                activity.feedback();
                activity.gameView.reloadIsland();
            });
            LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(0,-1,1);
            if(custom){
                settings.segments(tiers,(Button)cards[i]);
            }else{
                if(i>0)at.setMarginStart(activity.dp(6));
                row.addView(cards[i],at);
            }
        }
        tiers.addView(row,1,new LinearLayout.LayoutParams(-1,-2));
        tiers.addView(hint);
        refresh.run();
    }

    private void part(SettingsPanel settings,LinearLayout card,int part){
        Button[] steps=new Button[STEPS[part].length];
        for(int i=0;i<steps.length;i++){
            int step=i;
            steps[i]=settings.segment(STEPS[part][i]);
            steps[i].setTag("part:"+part+i);
            steps[i].setContentDescription(Texts.t(PARTS[part])+": "+Texts.t(STEPS[part][i]));
            steps[i].setOnClickListener(v->{
                if(v.isSelected())return;
                setPart(part,step);
                for(Button other:steps)other.setSelected(other==v);
                activity.feedback();
                // He often sets more than one: the 3D view is built again once he has stopped.
                View panel=v.getRootView();
                Object now=new Object();
                panel.setTag(now);
                activity.gameView.postDelayed(()->{if(panel.getTag()==now)activity.gameView.reloadIsland();},REBUILD_MS);
            });
        }
        settings.choice(card,PARTS[part],steps);
    }

    private void pictures(SettingsPanel settings,LinearLayout card){
        float hertz=FramePace.fastest(activity.getWindowManager().getDefaultDisplay());
        ArrayList<Button> choices=new ArrayList<>();
        // "Auto" is sixty that may become less by itself; a number stays what it says.
        boolean auto=autoFrames()&&FramePace.most(hertz,frames())==FramePace.most(hertz,60);
        for(int wish:FRAMES){
            // On 60 Hz the middle one is the same as the fewest.
            if(wish==45&&FramePace.most(hertz,45)==FramePace.most(hertz,30))continue;
            Button choice=settings.segment(String.valueOf(FramePace.most(hertz,wish)));
            choice.setTag("frames:"+wish);
            choice.setSelected(!auto&&FramePace.most(hertz,wish)==FramePace.most(hertz,frames()));
            choices.add(choice);
        }
        Button by=settings.segment("Auto");
        by.setTag("frames:auto");
        by.setSelected(auto);
        choices.add(by);
        for(Button choice:choices)choice.setOnClickListener(v->{
            if(v.isSelected())return;
            int wish=v==by?60:Integer.parseInt(((String)v.getTag()).substring("frames:".length()));
            prefs.edit().putInt("frameRate",wish).putBoolean("autoFrames",v==by).commit();
            for(Button other:choices)other.setSelected(other==v);
            activity.feedback();
        });
        settings.choice(card,"FPS",choices.toArray(new Button[0]));
        card.addView(settings.text("Auto: ha a telefon nem bírja, egyenletesen kevesebbel megy. Szám: mindig annyi.",14,SettingsPanel.SOFT));
        if(NativeIsland.possible(activity))soft(settings,card);
    }

    private void soft(SettingsPanel settings,LinearLayout card){
        Button off=settings.segment("Ki"),on=settings.segment("Be");
        off.setTag("soft:off");on.setTag("soft:on");
        off.setSelected(!softSixty());on.setSelected(softSixty());
        for(Button choice:new Button[]{off,on})choice.setOnClickListener(v->{
            if(v.isSelected())return;
            prefs.edit().putBoolean("softSixty",v==on).commit();
            off.setSelected(v==off);on.setSelected(v==on);
            activity.feedback();
            // The engine takes it when the 3D view is built.
            activity.gameView.reloadIsland();
        });
        settings.choice(card,"Stabil 60, lágyabb kép",off,on);
        card.addView(settings.text("Meleg telefonon inkább lágyabb lesz a kép, mint akadozó. Hűvös telefonon nem változtat.",14,SettingsPanel.SOFT));
    }

    private View card(SettingsPanel settings,int tier){
        LinearLayout card=new LinearLayout(activity){
            private final Path corners=new Path();
            @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
                corners.rewind();
                corners.addRoundRect(0,0,w,h,activity.dp(13),activity.dp(13),Path.Direction.CW);
            }
            @Override protected void dispatchDraw(Canvas canvas){
                canvas.save();
                canvas.clipPath(corners);
                super.dispatchDraw(canvas);
                canvas.restore();
            }
        };
        card.setOrientation(LinearLayout.VERTICAL);
        card.setFocusable(true);
        StateListDrawable background=new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_selected},activity.panels.surface(Paper.BRIGHT,13,Paper.TEAL));
        background.addState(new int[]{},activity.panels.surface(Paper.CARD,13,Paper.TAN));
        card.setBackground(background);
        StateListDrawable frame=new StateListDrawable();
        GradientDrawable gold=activity.panels.surface(Color.TRANSPARENT,13,Color.TRANSPARENT);
        gold.setStroke(activity.dp(3),Paper.TEAL);
        frame.addState(new int[]{android.R.attr.state_selected},gold);
        card.setForeground(new RippleDrawable(ColorStateList.valueOf(0x44edc37e),frame,
            activity.panels.surface(Color.WHITE,13,Color.TRANSPARENT)));
        ImageView picture=new ImageView(activity);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try(InputStream in=activity.getAssets().open("art/graphics-"+LEVELS[tier]+".jpg")){
            picture.setImageBitmap(BitmapFactory.decodeStream(in));
        }catch(IOException ignored){
            // The names alone are enough to choose.
        }
        card.addView(picture,new LinearLayout.LayoutParams(-1,activity.dp(58)));
        Button name=settings.segment(NAMES[tier]);
        name.setBackground(null);
        name.setTextColor(Paper.INK);
        // The card takes the touch.
        name.setClickable(false);
        name.setFocusable(false);
        name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.setContentDescription(Texts.t(NAMES[tier]));
        name.setPadding(activity.dp(3),0,activity.dp(3),0);
        name.setMinHeight(activity.dp(34));
        name.setMinimumHeight(activity.dp(34));
        card.addView(name,new LinearLayout.LayoutParams(-1,activity.dp(34)));
        return card;
    }
}
