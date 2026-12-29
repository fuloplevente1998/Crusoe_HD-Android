package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

/**
 * The settings: one full page with a tab each for the game, the picture and
 * the saves. Test builds get a fourth tab. All tabs are built at once, so a
 * switch only shows another one. Opened in a game it is the pause as well:
 * going on, saving and leaving stay in view whichever tab is open.
 */
final class SettingsPanel {
    static final int GAME=0,LOOK=1,SAVES=2,TESTS=3;
    static final int SOFT=0xffb4c8bd;
    private static final String[] TABS={"Játék","Látvány","Mentés","Teszt"};
    private static final int[] ICONS={MenuIcons.SOUND,MenuIcons.PICTURE,MenuIcons.CLOUD,MenuIcons.SLIDERS};

    final GameActivity a;
    private final SharedPreferences prefs;
    private final ArrayList<Button> tabs=new ArrayList<>();
    private final ArrayList<View> pages=new ArrayList<>();
    private GamePanels.Panel panel;
    private Page page;

    SettingsPanel(GameActivity activity,SharedPreferences prefs){
        a=activity;
        this.prefs=prefs;
    }

    void show(int tab,SaveSync sync,DrivePanel drive){
        page=new Page();
        FrameLayout holder=new FrameLayout(a);
        page.scroll.addView(holder);
        Columns[] columns=new Columns[a.measures()?4:3];
        for(int i=0;i<columns.length;i++){
            columns[i]=new Columns();
            holder.addView(columns[i],new FrameLayout.LayoutParams(-1,-2));
            pages.add(columns[i]);
            page.tabs.addView(tab(i,columns.length));
        }
        panel=a.panels.showPage(page.paused?"Pihenő":"Beállítások",page);
        game(columns[GAME]);
        a.graphics().build(this,columns[LOOK]);
        saves(columns[SAVES],sync,drive);
        if(a.measures())tests(columns[TESTS]);
        select(Math.min(tab,columns.length-1));
    }

    void close(){panel.dismiss();}

    private Button tab(int index,int count){
        Button button=count>3?new Button(a):new IconButton(a,ICONS[index],Paper.CREAM);
        plain(button,TABS[index],count>3?14:16);
        button.setMaxLines(1);
        button.setAutoSizeTextTypeUniformWithConfiguration(10,count>3?14:16,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        button.setTag("settings-tab:"+index);
        button.setGravity(Gravity.CENTER);
        button.setOnClickListener(v->{
            if(v.isSelected())return;
            a.feedback();
            select(index);
            a.settingsTab=index;
        });
        tabs.add(button);
        return button;
    }

    private void select(int tab){
        for(int i=0;i<pages.size();i++){
            tabs.get(i).setSelected(i==tab);
            pages.get(i).setVisibility(i==tab?View.VISIBLE:View.GONE);
        }
        page.scroll.scrollTo(0,0);
    }

    // ---- the tabs

    private void game(Columns page){
        LinearLayout sound=page.card("Hang és rezgés",0);
        TextView volumes=toggle(sound,MenuIcons.SOUND,"Hang","Hangerők: zene, környezet, hatások ›","sound");
        volumes.setTag("volumes");
        volumes.setTextColor(Paper.AMBER);
        volumes.setMinHeight(dp(36));
        volumes.setGravity(Gravity.TOP);
        volumes.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f6e4a),null,a.panels.surface(Color.WHITE,10,Color.TRANSPARENT)));
        volumes.setOnClickListener(v->{a.feedback();new SoundSettings(a,prefs,this).show();});
        toggle(sound,MenuIcons.BUZZ,"Rezgés","Rövid rezgés érintéskor","vibration");
        LinearLayout language=page.card(null,0);
        Button hungarian=segment("Magyar"),english=segment("English");
        hungarian.setSelected(!Texts.english);
        english.setSelected(Texts.english);
        for(Button choice:new Button[]{hungarian,english})choice.setOnClickListener(v->{
            if(v.isSelected())return;
            a.feedback();
            a.setLanguage(v==english);
        });
        choice(language,"Nyelv · Language",hungarian,english);
        look(language);
        a.cameraSettings().build(page.card(null,1));
    }

    /** Light, dark, or dark only when it is night in the game. */
    private void look(LinearLayout card){
        String[] names={"Napszak","Világos","Sötét"};
        Button[] choices=new Button[names.length];
        for(int i=0;i<names.length;i++){
            final int look=i;
            choices[i]=segment(names[i]);
            choices[i].setTag("look:"+i);
            choices[i].setSelected(prefs.getInt(Paper.LOOK,0)==i);
            choices[i].setOnClickListener(v->{
                if(v.isSelected())return;
                a.feedback();
                prefs.edit().putInt(Paper.LOOK,look).apply();
                Paper.follow(a);
                a.panels.dismissAll();
                a.settings();
                a.gameView.invalidate();
            });
        }
        choice(card,"Felület",choices);
    }

    private void saves(Columns page,SaveSync sync,DrivePanel drive){
        LinearLayout now=page.card("Mentett kaland",0);
        SaveSummary saved=a.hasSave()?a.saveSummary():null;
        if(saved==null)now.addView(text(a.hasSave()?"A mentés adatai nem olvashatók.":"Még nincs mentett kaland.",15,SOFT));
        else{
            LinearLayout line=new LinearLayout(a);
            line.setBaselineAligned(true);
            TextView time=text(saved.time(),18,GamePanels.IVORY);
            time.setTypeface(GamePanels.HEADING);
            line.addView(time,new LinearLayout.LayoutParams(0,-2,1));
            line.addView(text(saved.saved(),13,SOFT));
            now.addView(line);
            now.addView(text(saved.place(),14,GamePanels.GOLD));
            now.addView(new View(a){
                private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas canvas){
                    float unit=dp(1);
                    canvas.scale(unit,unit);
                    saved.bars(canvas,paint,0,0,getWidth()/unit,Paper.MUTED,Paper.DULL);
                }
            },new LinearLayout.LayoutParams(-1,dp(30)){{topMargin=dp(6);}});
        }
        drive.build(this,page.card("Google Drive",1));
        LinearLayout file=page.card("Mentésfájl",0);
        boolean connected=sync.connected();
        TextView status=status(sync.status(),connected?0xff93bd80:0xff7d938a);
        status.setMinLines(2);
        file.addView(status);
        row(file,action("Fájl választása",false,true,()->{close();sync.pickDocument(false);}),
            action("Új mentésfájl",false,a.hasSave(),()->{close();sync.pickDocument(true);}));
        row(file,action("Szinkronizálás",false,connected,()->{close();sync.synchronize();}),
            action("Fájl leválasztása",false,connected,()->{close();sync.disconnect();a.settings();}));
    }

    private void tests(Columns page){
        if(!a.qaBuild()){
            LinearLayout speed=page.card("Mérés",0);
            speed.addView(text("Indítsd el, és játssz 90 másodpercig ott, ahol akadni szokott. Az eredmény magától megjelenik, másold ki és küldd el.",15,SOFT));
            measure(speed);
            islands(page);
            return;
        }
        LinearLayout list=page.card("Teszt",0);
        test(list,"Teszt: Csendes-zátony",a::openQaReefTest);
        test(list,"Teszt: Világító ösvény",a::openQaGlowingPathTest);
        test(list,"Teszt: Ködsziget",a::openQaFogTest);
        test(list,"Teszt: Időjárás és végjáték",a::openQaWeatherTest);
        test(list,"Teszt: Küldetések",a::openQaQuestTest);
        test(list,"Teszt: Kunyhó",()->goInside(Exposure.HUT));
        test(list,"Teszt: Sátor",()->goInside(GameEngine.TENT_ITEM));
        test(list,"Teszt: Barlang",this::goIntoCave);
        islands(page);
        LinearLayout tools=page.card("Mérés és mentés",1);
        measure(tools);
        test(tools,a.quickSaves()?"Teszt: Csak alvás-mentés":"Teszt: Gyorsmentés",()->{
            prefs.edit().putBoolean("qaSleepOnly",a.quickSaves()).apply();
            a.settings();
        });
        if(a.gameView.screen!=GameView.WORLD)return;
        a.settingButton(tools,"Teszt: Halál",()->{a.engine.health=0;a.checkGameOver();});
        a.settingButton(tools,"Teszt: Horgászbotkopás",a::wearOutRod);
    }

    /** QA-only: one stands beside him, and he goes in. */
    private void goInside(int home){
        GameEngine e=a.engine;
        if(!e.inIsland()||e.afloat())return;
        e.homestead.room.out();
        e.objects[((int)e.y-1)*180+(int)e.x]=(byte)(home+1);
        (home==Exposure.HUT?e.homestead.hut:e.homestead.tent).update();
        e.homestead.room.go();
    }

    /** QA-only: he stands before the first cave with a lantern, and goes in. */
    private void goIntoCave(){
        GameEngine e=a.engine;
        if(!e.inIsland()||e.afloat())return;
        a.gameView.room.out();
        int door=Discoveries.doorstep(Discoveries.caveTile(0));
        e.x=door%180+.5f;e.y=door/180+.5f;
        e.inventory[ExpansionCatalog.LANTERN]=Math.max(1,e.inventory[ExpansionCatalog.LANTERN]);
        e.finds.cave.go();
    }

    /** The small islands, to look at, in test apps only. */
    private void islands(Columns page){
        if(!a.measures())return;
        LinearLayout list=page.card("Szigetek",0);
        list.addView(text("Csak nézelődés: a saját mentésed nem változik. Visszatérés a Szünet menüből.",15,SOFT));
        test(list,"Uszadék-öböl",()->a.visit.go(GameEngine.Area.COVE));
        test(list,"Csendes-zátony",()->a.visit.go(GameEngine.Area.REEF));
        test(list,"Ködsziget",()->a.visit.go(GameEngine.Area.FOG));
    }
    private void measure(LinearLayout list){
        test(list,a.gameView.perf.running?"Teszt: FPS-mérés leállítása":"Teszt: FPS-mérés indítása",a.perfReport::toggle);
        test(list,a.spotTour.button(),a.spotTour::toggle);
        test(list,a.perfReport.walkButton(),a.perfReport::walk);
        test(list,"Teszt: Grafikus próba",a.perfReport::tryParts);
        test(list,a.perfReport.skyButton(),a.perfReport::nextSky);
        test(list,a.perfReport.twoButton(),a.perfReport::flipTwo);
        if(NativeIsland.possible(a))test(list,a.perfReport.engineButton(),a.perfReport::nextEngine);
        if(a.perfReport.hasLast())test(list,"Teszt: Utolsó mérés eredménye",a.perfReport::showLast);
    }

    private void test(LinearLayout list,String name,Runnable run){
        a.settingButton(list,name,()->{close();run.run();});
    }

    // ---- shared pieces

    int dp(float value){return a.dp(value);}

    TextView text(String text,float size,int color){
        TextView view=new TextView(a);
        view.setText(Texts.t(text));
        view.setTextSize(size);
        view.setTextColor(Paper.ink(color));
        view.setTypeface(GamePanels.BODY);
        view.setLineSpacing(0,1.08f);
        view.setPadding(0,dp(2),0,dp(3));
        return view;
    }

    /** A line of state with a coloured dot before it. */
    TextView status(String text,int color){
        TextView view=text(text,14,SOFT);
        GradientDrawable dot=new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        dot.setBounds(0,0,dp(10),dp(10));
        view.setCompoundDrawablesRelative(dot,null,null,null);
        view.setCompoundDrawablePadding(dp(10));
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    Button action(String name,boolean primary,boolean enabled,Runnable run){
        Button button=a.panels.button(name,primary);
        button.setPadding(dp(4),dp(6),dp(4),dp(6));
        button.setEnabled(enabled);
        button.setOnClickListener(v->run.run());
        return button;
    }

    void row(LinearLayout card,Button... buttons){
        LinearLayout row=new LinearLayout(a);
        for(Button button:buttons){
            LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(0,-1,1);
            if(row.getChildCount()>0)at.setMarginStart(dp(8));
            row.addView(button,at);
        }
        LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(-1,-2);
        at.topMargin=dp(8);
        card.addView(row,at);
    }

    private TextView toggle(LinearLayout card,int icon,String name,String hint,String key){
        LinearLayout row=new LinearLayout(a);
        ImageView mark=new ImageView(a);
        mark.setImageDrawable(new MenuIcons.Icon(icon,dp(24),Paper.INK,Paper.INK,1.8f));
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(dp(24),dp(48));
        left.setMarginEnd(dp(12));
        row.addView(mark,left);
        LinearLayout words=new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        Switch control=new Switch(a);
        control.setText(Texts.t(name));
        control.setTextColor(Paper.INK);
        control.setTextSize(17);
        control.setTypeface(GamePanels.BODY);
        control.setShowText(false);
        control.setMinHeight(dp(48));
        control.setSwitchMinWidth(dp(52));
        control.setThumbDrawable(knob());
        control.setTrackDrawable(track());
        control.setChecked(prefs.getBoolean(key,true));
        control.setOnCheckedChangeListener((button,on)->{
            prefs.edit().putBoolean(key,on).apply();
            a.sound.applyVolumes();
            a.feedback();
        });
        words.addView(control,new LinearLayout.LayoutParams(-1,-2));
        TextView below=text(hint,13,SOFT);
        LinearLayout.LayoutParams under=new LinearLayout.LayoutParams(-1,-2);
        under.topMargin=-dp(11);
        words.addView(below,under);
        row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(row);
        return below;
    }

    private Drawable knob(){
        GradientDrawable dot=new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Paper.CARD);
        dot.setStroke(dp(1),Paper.TAN);
        dot.setSize(dp(24),dp(24));
        return new InsetDrawable(dot,dp(3));
    }

    private Drawable track(){
        StateListDrawable track=new StateListDrawable();
        for(int on=1;on>=0;on--){
            GradientDrawable bar=a.panels.surface(on==1?Paper.TEAL:Paper.DULL,15,Paper.TAN);
            bar.setSize(dp(52),dp(30));
            track.addState(on==1?new int[]{android.R.attr.state_checked}:new int[]{},bar);
        }
        return track;
    }

    private void plain(Button button,String name,float size){
        button.setText(Texts.t(name));
        button.setAllCaps(false);
        button.setTypeface(GamePanels.HEADING);
        button.setTextSize(size);
        button.setMinHeight(dp(46));
        button.setMinimumHeight(dp(46));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(6),dp(4),dp(6),dp(4));
        button.setStateListAnimator(null);
        button.setTextColor(new ColorStateList(
            new int[][]{{android.R.attr.state_selected},{}},new int[]{Paper.CREAM,Paper.INK}));
        StateListDrawable background=new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_selected},a.panels.surface(Paper.TEAL,13,Paper.TAN));
        background.addState(new int[]{},a.panels.surface(Color.TRANSPARENT,13,Color.TRANSPARENT));
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f6e4a),background,a.panels.surface(Color.WHITE,13,Color.TRANSPARENT)));
    }

    /** The icon stands right before the words, and both are centred together. */
    private static final class IconButton extends Button {
        private final MenuIcons.Icon icon;
        private final int size,gap;

        IconButton(GameActivity activity,int kind,int selected){
            super(activity);
            size=activity.dp(20);
            gap=activity.dp(7);
            icon=new MenuIcons.Icon(kind,size,Paper.INK,selected,1.8f);
        }
        @Override public void setPadding(int left,int top,int right,int bottom){
            super.setPadding(left+activityPad(),top,right,bottom);
        }
        // Called by the constructor of Button before the sizes are known.
        private int activityPad(){return icon==null?0:size+gap;}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            float words=getPaint().measureText(getText().toString());
            float middle=(getPaddingLeft()+getWidth()-getPaddingRight())/2f;
            canvas.save();
            canvas.translate(getScrollX()+Math.max(0,middle-words/2-gap-size),(getHeight()-size)/2f);
            icon.setState(getDrawableState());
            icon.draw(canvas);
            canvas.restore();
        }
    }

    Button segment(String name){
        Button button=new Button(a);
        plain(button,name,15);
        button.setMaxLines(1);
        button.setPadding(dp(3),0,dp(3),0);
        button.setMinHeight(dp(40));
        button.setMinimumHeight(dp(40));
        button.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return button;
    }

    /** A dark well with the choices side by side, the chosen one in gold. */
    void segments(LinearLayout card,Button... choices){
        LinearLayout well=new LinearLayout(a);
        well.setPadding(dp(3),dp(3),dp(3),dp(3));
        // Smaller words must not push their button down.
        well.setBaselineAligned(false);
        well.setBackground(a.panels.surface(Paper.DULL,16,Paper.TAN));
        for(Button choice:choices)well.addView(choice,new LinearLayout.LayoutParams(0,dp(40),1));
        LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(-1,-2);
        at.topMargin=dp(4);
        card.addView(well,at);
    }

    /** One line: the name at the left, the choices beside it. */
    void choice(LinearLayout card,String name,Button... choices){
        LinearLayout row=new LinearLayout(a),well=new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // Three in a row all get the size that the longest needs.
        if(choices.length>2)for(Button choice:choices)
            choice.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        TextView caption=text(name,choices.length>2?14:15,GamePanels.IVORY);
        caption.setPadding(0,0,dp(6),0);
        row.addView(caption,new LinearLayout.LayoutParams(0,-2,.34f));
        segments(well,choices);
        row.addView(well,new LinearLayout.LayoutParams(0,-2,.66f));
        card.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }

    /** A thick track and a large knob, easier to grab than the system's. */
    void slider(SeekBar bar){
        LayerDrawable track=new LayerDrawable(new Drawable[]{a.panels.surface(Paper.DULL,3,Paper.TAN),
            new ClipDrawable(a.panels.surface(Paper.TEAL,3,Color.TRANSPARENT),Gravity.START,ClipDrawable.HORIZONTAL)});
        for(int i=0;i<2;i++){
            track.setLayerHeight(i,dp(6));
            track.setLayerGravity(i,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);
        }
        track.setId(0,android.R.id.background);
        track.setId(1,android.R.id.progress);
        bar.setProgressDrawable(track);
        GradientDrawable knob=new GradientDrawable();
        knob.setShape(GradientDrawable.OVAL);
        knob.setColor(Paper.CARD);
        knob.setStroke(dp(3),Paper.TEAL);
        knob.setSize(dp(26),dp(26));
        bar.setThumb(knob);
        bar.setThumbOffset(dp(13));
        bar.setPadding(dp(20),0,dp(20),0);
        bar.setSplitTrack(false);
    }

    TextView heading(String title){
        TextView view=text(title,17,GamePanels.GOLD);
        view.setTypeface(GamePanels.HEADING);
        if(android.os.Build.VERSION.SDK_INT>=28)view.setAccessibilityHeading(true);
        return view;
    }

    /** Cards below each other, on a wide page in two columns. */
    final class Columns extends ViewGroup {
        private static final int BOTH=2;
        private final ArrayList<Integer> side=new ArrayList<>();

        Columns(){super(a);}

        LinearLayout card(String title,int column){
            LinearLayout card=new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14),dp(8),dp(14),dp(10));
            card.setBackground(a.panels.surface(Paper.CARD,18,Paper.TAN));
            if(title!=null)card.addView(heading(title));
            put(card,column);
            return card;
        }
        void put(View view,int column){
            side.add(column);
            addView(view);
        }
        void across(View view){put(view,BOTH);}

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            setMeasuredDimension(MeasureSpec.getSize(widthSpec),place(MeasureSpec.getSize(widthSpec),false));
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){place(r-l,true);}

        private int place(int width,boolean layout){
            int gap=dp(10),column=width>=dp(560)?(width-gap)/2:width;
            int[] y={0,0};
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child.getVisibility()==GONE)continue;
                boolean both=side.get(i)==BOTH||column==width;
                int at=both?0:side.get(i),wide=both?width:column;
                if(both)y[0]=y[1]=Math.max(y[0],y[1]);
                if(layout)child.layout(at*(column+gap),y[at],at*(column+gap)+wide,y[at]+child.getMeasuredHeight());
                else child.measure(MeasureSpec.makeMeasureSpec(wide,MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
                y[at]+=child.getMeasuredHeight()+gap;
                if(both)y[1]=y[0];
            }
            return Math.max(0,Math.max(y[0],y[1])-gap);
        }
    }

    /** Upright the tabs lie under the title, on a wide screen they stand at the left. */
    private final class Page extends ViewGroup {
        final boolean paused=a.gameView.screen==GameView.WORLD;
        final TextView title=text(paused?"Pihenő":"Beállítások",25,GamePanels.IVORY);
        final LinearLayout actions=new LinearLayout(a),others=new LinearLayout(a);
        final Button close=a.panels.button("",false),back=new IconButton(a,MenuIcons.BACK,Paper.INK);
        final LinearLayout tabs=new LinearLayout(a);
        final ScrollView scroll=new ScrollView(a);
        final LinearLayout footer=new LinearLayout(a);

        Page(){
            super(a);
            setBackground(new Paper.Frame(a.getResources().getDisplayMetrics().density,true));
            setWillNotDraw(false);
            title.setTypeface(GamePanels.HEADING);
            title.setGravity(Gravity.CENTER_VERTICAL);
            title.setMaxLines(1);
            if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
            close.setContentDescription(Texts.t("Bezárás"));
            close.setPadding(0,0,0,0);
            close.setForeground(new MenuIcons.Icon(MenuIcons.CLOSE,dp(22),Paper.INK,Paper.INK,2.2f));
            close.setForegroundGravity(Gravity.CENTER);
            plain(back,"Vissza",16);
            back.setBackground(a.panels.surface(Paper.CARD,14,Paper.TAN));
            for(Button button:new Button[]{close,back})button.setOnClickListener(v->panel.cancel());
            tabs.setPadding(dp(5),dp(5),dp(5),dp(5));
            tabs.setBackground(a.panels.surface(Paper.DULL,18,Paper.TAN));
            scroll.setTag("panel-scroll");
            scroll.setVerticalFadingEdgeEnabled(true);
            footer.setGravity(Gravity.CENTER);
            footer.addView(text("Verzió "+a.versionLabel,12,SOFT));
            Button privacy=new Button(a);
            privacy.setText(Texts.t("Adatvédelem"));
            privacy.setAllCaps(false);
            privacy.setTypeface(GamePanels.BODY);
            privacy.setTextSize(13);
            privacy.setTextColor(Paper.MUTED);
            privacy.setPaintFlags(privacy.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);
            privacy.setMinWidth(0);
            privacy.setMinimumWidth(0);
            privacy.setPadding(dp(12),0,dp(4),0);
            privacy.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f6e4a),null,a.panels.surface(Color.WHITE,10,Color.TRANSPARENT)));
            privacy.setOnClickListener(v->a.privacy());
            footer.addView(privacy,new LinearLayout.LayoutParams(-2,-1));
            if(paused)pauseActions();
            for(View child:new View[]{title,close,tabs,scroll,footer,back,actions})addView(child);
        }

        private void pauseActions(){
            actions.addView(action("Játék folytatása",true,true,()->panel.cancel()));
            if(a.gameView.screen==GameView.WORLD)others.addView(action("Fotó mód",false,true,()->{panel.dismiss();a.gameView.photo.open();}));
            if(a.visit.on())others.addView(action("Vissza a saját játékomba",false,true,()->{panel.dismiss();a.visit.leave();}));
            if(a.quickSaves()&&!a.visit.on())others.addView(action("Mentés most",false,true,()->{panel.dismiss();a.saveNow();}));
            if(a.bonusAvailable()&&!a.visit.on())others.addView(action("Jutalom bónusz",false,true,()->{panel.dismiss();a.openBonus();}));
            others.addView(action("Főmenü",false,true,()->{panel.dismiss();a.leaveToTitle();}));
            actions.addView(others);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);
            setMeasuredDimension(w,h);
            place(w,h,false);
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){place(r-l,b-t,true);}

        private void place(int w,int h,boolean layout){
            int left=getPaddingLeft(),top=getPaddingTop(),right=w-getPaddingRight(),bottom=h-getPaddingBottom();
            boolean wide=right-left>bottom-top;
            int side=dp(16),bar=dp(48),gap=dp(8);
            // Lying down the actions are one row under the page, upright two rows.
            int under=!paused?0:wide?bar:2*bar+gap;
            if(!layout){turn(wide);if(paused)line(wide,bar,gap);}
            if(wide){
                int span=Math.min(right-left,dp(1100)),x=left+(right-left-span)/2+side,rail=dp(196),y=top+dp(12);
                box(title,x+dp(4),y,rail-dp(4),bar,layout);
                y+=bar+dp(6);
                int foot=bottom-dp(12)-bar;
                box(back,x,foot,paused?0:rail,paused?0:bar,layout);
                int note=paused?bottom-dp(52):foot-dp(42);
                box(footer,x,note,rail,dp(40),layout);
                int count=tabs.getChildCount(),most=note-dp(4)-y;
                box(tabs,x,y,rail,Math.max(0,Math.min(most,count*dp(54)+dp(10))),layout);
                box(close,x,y,0,0,layout);
                int from=x+rail+side;
                int content=x-side+span-side-from;
                box(scroll,from,top+dp(12),content,Math.max(0,bottom-top-dp(18)-(paused?under+gap:0)),layout);
                box(actions,from,bottom-dp(12)-under,paused?content:0,under,layout);
            }else{
                int span=Math.min(right-left-2*side,dp(620)),x=left+(right-left-span)/2,y=top+dp(14);
                box(title,x,y,span-bar-dp(8),bar,layout);
                box(close,x+span-bar,y,bar,bar,layout);
                y+=bar+dp(12);
                box(tabs,x,y,span,dp(60),layout);
                y+=dp(60)+dp(12);
                box(back,x,y,0,0,layout);
                int foot=bottom-dp(44);
                box(footer,x,foot,span,dp(40),layout);
                box(actions,x,foot-under,paused?span:0,under,layout);
                box(scroll,x,y,span,Math.max(0,foot-y-(paused?under+gap:0)),layout);
            }
        }

        private void box(View view,int x,int y,int width,int height,boolean layout){
            if(layout)view.layout(x,y,x+width,y+height);
            else view.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
        }

        private void line(boolean wide,int bar,int gap){
            actions.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            View resume=actions.getChildAt(0);
            resume.setLayoutParams(new LinearLayout.LayoutParams(wide?0:-1,bar,wide?1:0));
            LinearLayout.LayoutParams rest=new LinearLayout.LayoutParams(wide?0:-1,bar,wide?2:0);
            if(wide)rest.setMarginStart(gap);else rest.topMargin=gap;
            others.setLayoutParams(rest);
            for(int i=0;i<others.getChildCount();i++){
                LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(0,-1,1);
                if(i>0)at.setMarginStart(gap);
                others.getChildAt(i).setLayoutParams(at);
            }
        }

        private void turn(boolean wide){
            int direction=wide?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL;
            if(tabs.getOrientation()==direction&&tabs.getTag()!=null)return;
            tabs.setTag("settings-tabs");
            tabs.setOrientation(direction);
            for(int i=0;i<tabs.getChildCount();i++)
                tabs.getChildAt(i).setLayoutParams(new LinearLayout.LayoutParams(wide?-1:0,wide?0:-1,1));
        }
    }
}
