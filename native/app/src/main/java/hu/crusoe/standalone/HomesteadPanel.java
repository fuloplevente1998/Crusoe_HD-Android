package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;

/** The windows of the pen and the garden, and their pages with the parrot and the medals in the journal. */
final class HomesteadPanel {
    private static final int GOLD=0xffefcf94, SKY=0xff9ddbdd;
    private static final String[] STAGES={"Elvetve","Kikelt","Növekszik","Beérett"};
    private interface Deed{String run(GameEngine.SaveCommit save)throws IOException;}
    private final GameActivity activity;
    private final GameEngine game;
    private final Homestead home;
    private final HomesteadArt art;
    private HomesteadPanel(GameActivity activity){
        this.activity=activity;game=activity.engine;home=game.homestead;art=activity.gameView.homestead;
    }

    /** The button where he stands. */
    static void act(GameActivity activity,int action){
        HomesteadPanel panel=new HomesteadPanel(activity);
        switch(action){
            case Homestead.FEED->panel.deed(panel.home::feed);
            case Homestead.CATCH->panel.deed(panel.home::catchGoat);
            case Homestead.MILK->panel.deed(panel.home::milk);
            case Homestead.CHEESE->panel.deed(panel.home::takeCheese);
            case Homestead.PEN->panel.pen();
            case Homestead.GARDEN->panel.garden();
            default->{}
        }
    }
    private boolean deed(Deed deed){
        try{deed.run(()->activity.saveCurrent(game));return true;}
        catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");return false;}
        finally{activity.gameView.invalidate();}
    }

    // ---- building, from the crafting page

    static void plans(GameActivity activity){new HomesteadPanel(activity).plans();}
    private void plans(){
        LinearLayout content=activity.list();
        plan(content,true);
        plan(content,false);
        show("Karám és veteményes",content,null);
    }
    private void plan(LinearLayout content,boolean pen){
        content.addView(centred(activity.label(pen?"Karám":"Veteményes",18,GOLD)));
        content.addView(picture(pen?2:3,pen?0:1,96));
        content.addView(activity.label(pen?"Három kecske fér el benne. Naponta egyszer fejhetsz: a tej ételt és vizet is ad."
            :"Három ágyás burgonyának, ananásznak, gyapotnak vagy gyógynövénynek. Az eső magától megöntözi.",15,GamePanels.IVORY));
        int built=pen?home.pen():home.garden();
        if(built>=0){
            content.addView(activity.label(Texts.t(pen?"Már áll egy karámod.":"Már van veteményesed.")+(game.inIsland()?" ("+game.finds.way(built)+")":""),15,SKY));
            return;
        }
        int[] cost=Homestead.cost(pen);
        for(int i=0;i<cost.length;i+=2)activity.requirement(content,cost[i],cost[i+1],game.inventory[cost[i]],"építőanyag");
        content.addView(activity.label(game.inIsland()?"Előtted, a legközelebbi szabad helyen áll majd.":"Csak a fő szigeten építhető.",14,Color.LTGRAY));
        Button build=button(content,pen?"Karám építése":"Veteményes ásása",home.affordable(pen));
        build.setEnabled(home.affordable(pen)&&game.inIsland());
        build.setAlpha(build.isEnabled()?1:.5f);
        build.setOnClickListener(v->{
            int before=pen?home.pen():home.garden();
            deed(save->home.build(pen,save));
            if((pen?home.pen():home.garden())==before){activity.message(game.notice);return;}
            activity.sound.play("build",1,0,1,0);
            activity.panels.dismissAll();
        });
    }

    // ---- the pen

    private void pen(){
        LinearLayout content=activity.list(),actions=actions();
        content.addView(picture(2,home.goats(),120));
        content.addView(centred(activity.label(Texts.t("Kecskék a karámban")+": "+home.goats()+"/"+Homestead.MOST_GOATS,17,GOLD)));
        content.addView(centred(activity.label("Három kecske fér el benne. Naponta egyszer fejhetsz: a tej ételt és vizet is ad.",15,GamePanels.IVORY)));
        if(home.goats()>0)content.addView(centred(activity.label(home.milked()?"Ma már fejtél, holnap reggel lesz új tej.":"Ma még fejhetsz.",15,SKY)));
        for(int i=1;i<=home.goats();i++)CampPanel.nameButton(activity,content,i,this::pen);
        if(home.goats()>0){
            content.addView(centred(activity.label("A friss tejből sajtot is érlelhetsz: eltevés után két nap alatt megérik.",15,GamePanels.IVORY)));
            if(home.cheeseRipening())content.addView(centred(activity.label(home.cheeseRipe()?"Megérett a sajt a karámnál, kiveheted.":"Sajt érlelődik a karámnál.",15,SKY)));
        }
        if(home.goats()<Homestead.MOST_GOATS)content.addView(centred(activity.label("Vadkecskéhez kötéllel a tarisznyádban menj közel.",15,Color.LTGRAY)));
        if(home.goats()>0&&home.milked()&&!home.cheeseRipening())
            button(actions,"Sajt eltevése",false).setOnClickListener(v->{deed(home::setCheese);againPen();});
        if(home.cheeseRipe())
            button(actions,"Sajt kivétele",true).setOnClickListener(v->{deed(home::takeCheese);againPen();});
        button(actions,"Rendben",true).setOnClickListener(v->activity.panels.dismissAll());
        remove(actions,true);
        show("Karám",content,actions);
    }
    private void againPen(){activity.panels.dismissAll();pen();}
    private void remove(LinearLayout into,boolean pen){
        String title=pen?"Karám lebontása":"Veteményes felszámolása";
        button(into,title,false).setOnClickListener(v->activity.choice(title,
            Texts.t("A kihelyezett alapanyagokat visszakapod.")+" "+Texts.t(pen?"A kecskék szabadon futnak.":"Az elvetett növények elvesznek."),
            title,()->{activity.panels.dismissAll();deed(save->home.remove(pen,save));},()->{},"Mégsem",()->{}));
    }

    // ---- the garden

    private void garden(){
        LinearLayout content=activity.list(),actions=actions(),beds=new LinearLayout(activity);
        for(int i=0;i<Homestead.BEDS;i++){
            int bed=i,crop=home.crop(i),stage=home.stage(i);
            LinearLayout cell=new LinearLayout(activity);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.addView(new Picture(76){
                @Override void paint(Canvas c,float width,float height){
                    float scale=Math.min(width/52,height/62);
                    c.save();c.translate(width/2,height-4*scale);c.scale(scale,scale);
                    art.place(c,3,crop,stage+(home.wet(bed)?4:0),0,0,0);
                    c.restore();
                }
            });
            cell.addView(centred(activity.label(crop==0?"Üres ágyás":game.data.items[Homestead.CROPS[crop]].name,14,GamePanels.IVORY)));
            if(crop>0)cell.addView(centred(activity.label(Texts.t(STAGES[stage])+(stage==Homestead.RIPE?"":"\n"+Texts.t(home.wet(i)?"megöntözve":"vizet kér"))+(home.rich(bed)?"\n"+Texts.t("trágyázva"):""),13,stage==Homestead.RIPE?0xff9fd58a:SKY)));
            else button(cell,"Vetés",false).setOnClickListener(v->seeds(bed));
            beds.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
        }
        content.addView(beds);
        content.addView(activity.label("Három öntözött vagy esős nap után érik be. Guanóval trágyázva ágyásonként hatot szedhetsz négy helyett.",14,Color.LTGRAY));
        if(home.ripe())button(actions,"Betakarítás",true).setOnClickListener(v->{deed(home::harvest);activity.panels.dismissAll();});
        if(home.thirsty())button(actions,Texts.t("Öntözés")+" · 1 "+Texts.t(game.data.items[Homestead.RAINWATER].name)+" ("+game.waters.forGarden()+")",!home.ripe()).setOnClickListener(v->{
            boolean dry=home.thirsty();
            deed(home::water);
            if(dry&&home.thirsty()){activity.message(game.notice);return;}
            activity.sound.play("splash",.7f,0,1.2f,0);
            again();
        });
        int guano=game.inventory[ExpansionCatalog.GUANO];
        if(home.wantsGuano()&&guano>0)button(actions,Texts.t("Trágyázás")+" · 1 "+Texts.t(game.data.items[ExpansionCatalog.GUANO].name)+" ("+guano+")",false).setOnClickListener(v->{deed(home::fertilise);again();});
        button(actions,"Rendben",!home.ripe()&&!home.thirsty()).setOnClickListener(v->activity.panels.dismissAll());
        remove(actions,false);
        show("Veteményes",content,actions);
    }
    private void again(){activity.panels.dismissAll();garden();}
    private void seeds(int bed){
        LinearLayout content=activity.list();
        for(int i=1;i<Homestead.CROPS.length;i++){
            int crop=i,item=Homestead.CROPS[i],have=game.inventory[item];
            activity.requirement(content,item,1,have,"vetnivaló");
            Button sow=button(content,"Vetés",have>0);
            sow.setEnabled(have>0);sow.setAlpha(have>0?1:.5f);
            sow.setContentDescription(Texts.t("Vetés")+": "+Texts.t(game.data.items[item].name));
            sow.setOnClickListener(v->{deed(save->home.sow(bed,crop,save));activity.sound.play("pick_leaves",1,0,.9f,0);again();});
        }
        show("Mit vetsz?",content,null);
    }

    // ---- the journal

    /** The way there from the journal, which is long enough without it. */
    static void journal(GameActivity activity,LinearLayout content){
        HomesteadPanel panel=new HomesteadPanel(activity);
        panel.button(content,Texts.t("Eredmények és társak")+" · "+panel.home.medals.count()+"/"+Achievements.COUNT,false).setOnClickListener(v->panel.page());
    }
    static void medals(GameActivity activity){new HomesteadPanel(activity).page();}
    private void page(){
        LinearLayout content=activity.list();
        content.addView(activity.label(Texts.t("Eredmények")+" · "+home.medals.count()+"/"+Achievements.COUNT,18,GOLD));
        for(int row=0;row<Achievements.COUNT;row+=4){
            LinearLayout line=new LinearLayout(activity);
            for(int i=row;i<row+4;i++)line.addView(medal(i),new LinearLayout.LayoutParams(0,-2,1));
            content.addView(line);
        }
        content.addView(activity.label("Társak és veteményes",18,GOLD));
        boolean seen=(game.expansion.home[Homestead.FLAGS]&Homestead.PERCH_SEEN)!=0||home.trust()>0;
        content.addView(entry(1,0,home.tame()?(game.life.name(CampLife.PARROT).isEmpty()?"":game.life.name(CampLife.PARROT)+" · ")+Texts.t("Zöld papagáj, a társad"):seen?Texts.t("Bizalom")+": "+home.trust()+"/"+Homestead.TAME:"Zöld papagáj",
            home.tame()?"Elkísér, és rikolt, ha veszélyes állat vagy vihar közeleg."
                :seen?"Naponta egy gyümölcsöt fogad el. Három után megszelídül."
                :"Mesélik, hogy a dzsungelben él egy barátságos papagáj. Keresd meg, és vigyél neki gyümölcsöt."));
        CampPanel.nameButton(activity,content,CampLife.PARROT,this::page);
        if(!home.tame()&&game.inIsland())content.addView(activity.label(Texts.t("A papagáj helye")+": "+game.finds.way(Homestead.PERCH_TILE)+".",15,SKY));
        FridayPanel.journal(activity,content);SeaPanel.companions(activity,content);
        content.addView(entry(2,0,home.pen()<0?"Karám":Texts.t("Kecskék a karámban")+": "+home.goats()+"/"+Homestead.MOST_GOATS,
            !game.life.goats().isEmpty()?game.life.goats()+". "+Texts.t(home.milked()?"Ma már fejtél, holnap reggel lesz új tej.":"Ma még fejhetsz.")
                :home.pen()<0||home.goats()==0?"Három kecske fér el benne. Naponta egyszer fejhetsz: a tej ételt és vizet is ad."
                :home.milked()?"Ma már fejtél, holnap reggel lesz új tej.":"Ma még fejhetsz."));
        StringBuilder beds=new StringBuilder();
        if(home.garden()>=0)for(int i=0;i<Homestead.BEDS;i++)if(home.crop(i)>0)
            beds.append(beds.length()>0?" · ":"").append(Texts.t(game.data.items[Homestead.CROPS[home.crop(i)]].name)).append(": ").append(Texts.t(STAGES[home.stage(i)]));
        content.addView(entry(3,1,"Veteményes",beds.length()>0?beds.toString()
            :"Három ágyás burgonyának, ananásznak, gyapotnak vagy gyógynövénynek. Az eső magától megöntözi."));
        if(home.pen()<0||home.garden()<0)button(content,"Karám és veteményes",false).setOnClickListener(v->plans());
        show("Eredmények és társak",content,null);
    }
    private View medal(int index){
        boolean earned=home.medals.earned(index);
        LinearLayout cell=new LinearLayout(activity);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setTag("medal:"+index);
        cell.addView(new Picture(58){
            @Override void paint(Canvas c,float width,float height){if(index<16)art.badge(c,index,earned,width/2,height/2,height*.94f);else activity.gameView.seaArt.badge(c,index,earned,width/2,height/2,height*.94f);}
        });
        TextView name=centred(activity.label(Achievements.NAMES[index],12,earned?GOLD:0xffa3b3ad));
        name.setPadding(activity.dp(2),activity.dp(2),activity.dp(2),activity.dp(8));
        cell.addView(name);
        cell.setContentDescription(Texts.t(Achievements.NAMES[index])+". "+Texts.t(Achievements.HINTS[index]));
        cell.setOnClickListener(v->activity.message(Texts.t(Achievements.NAMES[index])+": "+Texts.t(Achievements.HINTS[index])));
        return cell;
    }
    private View entry(int kind,int a,String title,String text){
        LinearLayout row=new LinearLayout(activity),words=new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(new Picture(56){
            @Override void paint(Canvas c,float width,float height){art.icon(c,kind,a,width/2,height,height);}
        },new LinearLayout.LayoutParams(activity.dp(60),-2));
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(activity.dp(10),0,0,0);
        TextView head=activity.label(title,16,GamePanels.IVORY),body=activity.label(text,14,Color.LTGRAY);
        head.setPadding(0,activity.dp(6),0,0);body.setPadding(0,0,0,activity.dp(6));
        words.addView(head);words.addView(body);
        row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        return row;
    }

    // ---- the pieces of a window

    private void show(String title,LinearLayout content,LinearLayout actions){
        game.stop();
        activity.gameView.resetInput();
        activity.panels.show(title,content,actions,true,()->{});
    }
    private LinearLayout actions(){
        LinearLayout actions=activity.list();
        actions.setPadding(activity.dp(14),0,activity.dp(14),activity.dp(10));
        return actions;
    }
    private View picture(int kind,int a,int high){
        return new Picture(high){
            @Override void paint(Canvas c,float width,float height){art.icon(c,kind,a,width/2,height,height);}
        };
    }
    private static TextView centred(TextView view){view.setGravity(Gravity.CENTER_HORIZONTAL);return view;}
    private Button button(LinearLayout into,String title,boolean primary){
        Button button=activity.panels.button(title,primary);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(button,position);
        return button;
    }
    private abstract class Picture extends View {
        private final int high;
        Picture(int high){super(activity);this.high=activity.dp(high);}
        abstract void paint(Canvas c,float width,float height);
        @Override protected void onMeasure(int width,int height){setMeasuredDimension(MeasureSpec.getSize(width),high);}
        @Override protected void onDraw(Canvas c){paint(c,getWidth(),getHeight());}
    }
}
