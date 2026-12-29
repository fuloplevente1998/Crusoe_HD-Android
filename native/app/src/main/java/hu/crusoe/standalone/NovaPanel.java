package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import java.io.IOException;

/** The windows of the second wave: the plan of a rope bridge, the cave lake of the 2D view, the trial pot and its dishes. */
final class NovaPanel {
    private NovaPanel(){}
    private interface Deed{String run(GameEngine.SaveCommit save)throws IOException;}

    private static String deed(GameActivity activity,Deed deed){
        GameEngine game=activity.engine;
        String told;
        try{told=deed.run(()->activity.saveCurrent(game));}
        catch(IOException e){told="A műveletet nem sikerült menteni. Próbáld újra.";}
        if(!told.isEmpty())game.say(told);
        activity.gameView.invalidate();
        return told;
    }
    /** The button where he stands. */
    static void act(GameActivity activity,int action){
        NovaDeeds wave=activity.engine.wave;
        switch(action){
            case NovaDeeds.HIVE->deed(activity,wave::harvestHive);
            case NovaDeeds.STARS->activity.message(deed(activity,wave::observeStars));
            case NovaDeeds.BRIDGE->bridge(activity);
            default->{}
        }
    }
    /** What the bridge costs and what is still missing, before anything is used up. */
    private static void bridge(GameActivity activity){
        GameEngine game=activity.engine;
        int site=game.wave.gorge();
        if(site<0)return;
        LinearLayout content=activity.list();
        content.addView(activity.label("Keskeny szoros zárja el az utat. Egy kötélhíddal egyenesen átjuthatsz a túloldalra.",16,GamePanels.IVORY));
        int[] cost=RopeBridges.cost(site);
        for(int i=0;i<cost.length;i+=2)activity.requirement(content,cost[i],cost[i+1],game.inventory[cost[i]],"építőanyag");
        boolean ready=RopeBridges.canBuild(game,site);
        Button build=button(activity,content,"Kötélhíd építése",ready);
        build.setEnabled(ready);build.setAlpha(ready?1:.5f);
        build.setOnClickListener(v->{
            activity.panels.dismissAll();
            deed(activity,game.wave::buildBridge);
            if(RopeBridges.built(game,site))activity.sound.play("build",1,0,1,0);
        });
        show(activity,"Kötélhíd",content);
    }
    /** The 2D view has no chambers to walk in: from the mouth of the cave this window leads to the lake. */
    static void lake(GameActivity activity){
        GameEngine game=activity.engine;
        CaveRoom cave=game.finds.cave;
        if(!game.finds.hasLight()){game.say(Discoveries.TOO_DARK);return;}
        LinearLayout content=activity.list();
        content.addView(new View(activity){
            @Override protected void onMeasure(int width,int height){setMeasuredDimension(MeasureSpec.getSize(width),activity.dp(150));}
            @Override protected void onDraw(Canvas c){
                float wide=Math.min(getWidth(),getHeight()*2.2f);
                c.save();c.translate((getWidth()-wide)/2,0);Painted.scene(c,"cave",wide,getHeight());c.restore();
            }
        });
        content.addView(activity.label("A legmélyebb teremben földalatti tó fekszik. A sötét vízben vakhalak úsznak, a fal tövében guanó gyűlik.",16,GamePanels.IVORY));
        if(!cave.fishedToday())button(activity,content,"Horgászás",true).setOnClickListener(v->lake(activity,cave::fish));
        if(cave.guanoReady())button(activity,content,"Guanógyűjtés",cave.fishedToday()).setOnClickListener(v->lake(activity,cave::gather));
        button(activity,content,"Vissza a napfényre",false).setOnClickListener(v->activity.panels.dismissAll());
        show(activity,"Földalatti tó",content);
    }
    private static void lake(GameActivity activity,Deed deed){
        CaveRoom cave=activity.engine.finds.cave;
        activity.engine.exposure.needLight();
        cave.window=true;
        String told;
        try{told=deed(activity,deed);}finally{cave.window=false;}
        activity.panels.dismissAll();
        if(cave.lakeCalls())lake(activity);
        activity.message(told);
    }

    // ---- the trial pot

    static void experiment(GameActivity activity,int fire,LinearLayout into,Runnable again){
        if(!DiscoveryCooking.anyPair(activity.engine))return;
        button(activity,into,"Kísérletezés: alapanyagok együtt",false).setOnClickListener(v->{
            String told=deed(activity,save->activity.engine.wave.experimentCook(fire,save));
            again.run();
            activity.message(told);
        });
    }
    /** In the journal, below the herbs: the dishes he has come upon. */
    static void dishes(GameActivity activity,LinearLayout into){
        int known=DiscoveryCooking.discoveredCount(activity.engine);
        into.addView(activity.label(Texts.t("Kikísérletezett ételek")+" · "+known+"/"+DiscoveryCooking.DISHES,18,GamePanels.GOLD));
        if(known==0)into.addView(activity.label("Ha a tűznél összeillő alapanyagok vannak nálad, a Főzés ablakban kísérletezhetsz velük.",15,GamePanels.IVORY));
        for(int dish=0;dish<DiscoveryCooking.DISHES;dish++)if(DiscoveryCooking.discovered(activity.engine,dish))
            into.addView(activity.label(Texts.t(DiscoveryCooking.NAMES[dish])+": "+DiscoveryCooking.recipe(activity.engine,dish),15,GamePanels.IVORY));
    }

    private static void show(GameActivity activity,String title,LinearLayout content){
        activity.engine.stop();
        activity.gameView.resetInput();
        activity.panels.show(title,content,null,true,()->{});
    }
    private static Button button(GameActivity activity,LinearLayout into,String title,boolean primary){
        Button button=activity.panels.button(title,primary);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(button,position);
        return button;
    }
}
