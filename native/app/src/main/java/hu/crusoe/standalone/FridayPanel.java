package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import java.io.IOException;

/** The pages of Friday's story: a picture, what happens, and what they can do together. */
final class FridayPanel {
    private static final int GOLD=0xffefcf94, SKY=0xff9ddbdd;
    /** The pictures of FridayArt.scene. */
    static final int TRACKS=0, HEARTH=1, MEETING=2, HUT=3, MEAL=4, BONFIRE=5, FRIENDS=6;
    private static final String[] WORKS={"","Halászat","Favágás","Gyümölcsszedés","Veteményes öntözése"};
    private static final String[] TALES={
        "Péntek a csillagokat mutatja. Mindegyiknek van neve az ő nyelvén is, és most már kettőt te is tudsz.",
        "Péntek azt meséli kézzel-lábbal, hogyan sodorta ide a vihar a csónakját. Pontosan tudod, milyen érzés.",
        "Péntek nevetve javítja a halászcsomódat. Az övé tényleg jobb.",
        "Megtanítottad Pénteknek a sakkot kagylókkal. Harmadszorra már ő nyert."};
    private interface Deed{String run(GameEngine.SaveCommit save)throws IOException;}
    private final GameActivity activity;
    private final GameEngine game;
    private final Friday friday;
    private FridayPanel(GameActivity activity){this.activity=activity;game=activity.engine;friday=game.homestead.friday;}

    static void open(GameActivity activity,int action){
        FridayPanel panel=new FridayPanel(activity);
        switch(action){
            case Friday.LOOK->panel.look();
            case Friday.HEARTH->panel.hearth();
            case Friday.TALK->panel.talk();
            case Friday.LIGHT->panel.bonfire();
            default->{}
        }
    }

    private void look(){
        page("Lábnyomok",TRACKS,"Mezítlábas nyomok a homokban. Melléjük állsz: az övé keskenyebb a tiédnél. Friss lehet, a víz még nem mosta el.",
            "A nyomok követése",true,friday::look,null);
    }
    private void hearth(){
        int gift=friday.gift();
        page("Idegen tűzhely",HEARTH,"Kihűlt tűz, gondosan körberakva kövekkel. Nem te raktad. Aki itt él, fél tőled, vagy óvatos. Talán egy kis ennivaló többet mond minden szónál.",
            gift<0?"Étel hagyása":Texts.t("Étel hagyása")+": "+Texts.t(game.data.items[gift].name),gift>=0,friday::leaveGift,
            gift<0?"Nincs nálad ennivaló, amit itt hagyhatnál.":null);
    }
    private void talk(){
        switch(friday.step()){
            case Friday.WAITING->page("A tűz fényénél",MEETING,
                "Előlép a fénybe, és leteszi eléd a levelet, amin az ételt hagytad. Üres. Mosolyog.\nMagára mutat, és kimondja a nevét. Háromszor próbálod utána, háromszor nevet. Végül a rovásfádra böksz: ma péntek van. Bólint. Itt, a szigeten Péntek lesz, te pedig neki Robin.",
                "Hellyel kínálod a tűznél",true,friday::greet,null);
            case Friday.MET->{
                LinearLayout content=scene(HUT,"Péntek egy ágakból kirakott rajzot mutat a homokban: egy kunyhó. Rád néz, azután a két kezére. Egyedül nehéz, ketten egy délután.");
                needs(content,Friday.HUT_COST);
                offer(content,"Kunyhó építése együtt",friday.has(Friday.HUT_COST),friday::buildHut,"build");
                show("Péntek",content);
            }
            default->together();
        }
    }
    /** After the hut is up: the next page of the story, and the work of the day. */
    /** He looks in for the evening. */
    static void visit(GameActivity activity){
        FridayPanel panel=new FridayPanel(activity);
        LinearLayout content=panel.scene(FRIENDS,"Péntek körülnéz a kunyhódban, elismerően bólint, és leül. Kinyitsz egy kókuszt kettőtöknek.");
        content.addView(activity.label(TALES[panel.game.day/2%TALES.length],16,GamePanels.IVORY));
        panel.show("Péntek",content);
    }
    private void together(){
        int step=friday.step();
        LinearLayout content=step==Friday.HOUSED
            ?scene(MEAL,"Péntek szárított levelekbe csomagolt sót vesz elő. Hal kellene hozzá, és ma este ünnepi vacsora lesz.")
            :step==Friday.SHARED?scene(BONFIRE,"Péntek terve egyszerű: a parton, ahol először láttad a nyomait, sötétedés után nagy tüzet raktok. Ha jár arra hajó, látni fogja.")
            :scene(FRIENDS,TALES[game.day%TALES.length]);
        if(step==Friday.HOUSED){
            int fish=friday.fish();
            content.addView(activity.label(Texts.t("Hal a vacsorához")+": "+Math.min(fish,Friday.MEAL_FISH)+"/"+Friday.MEAL_FISH,15,fish>=Friday.MEAL_FISH?GOLD:Color.LTGRAY));
            offer(content,"Közös vacsora",fish>=Friday.MEAL_FISH,friday::shareMeal,null);
        }
        if(step==Friday.SHARED)content.addView(activity.label(Texts.t("A máglya helye")+": "+game.finds.way(friday.shore())+".",15,SKY));
        content.addView(activity.label("Segítség",18,GOLD));
        if(friday.done()){
            int[] brought=Friday.BRINGS[friday.work()];
            content.addView(activity.label("Péntek elkészült a munkával, és elosztja veled, amit hozott.",15,GamePanels.IVORY));
            for(int i=0;i<brought.length;i+=2)content.addView(activity.label(brought[i+1]+" × "+Texts.t(game.data.items[brought[i]].name),15,SKY));
            offer(content,"Köszönöm, elfogadom",true,friday::take,"pick_leaves");
        }else if(friday.work()>0)content.addView(activity.label(Texts.t("Péntek munkája")+": "+Texts.t(WORKS[friday.work()])+". "+Texts.t("Holnap nézz vissza hozzá."),15,GamePanels.IVORY));
        else{
            content.addView(activity.label("Naponta egy dologban segít. Mi legyen ma?",15,GamePanels.IVORY));
            for(int i=Friday.FISHING;i<=Friday.WATERING;i++){
                int work=i;
                if(work==Friday.WATERING&&game.homestead.garden()<0)continue;
                offer(content,WORKS[work],true,save->friday.ask(work,save),null);
            }
        }
        if(friday.tradeReady()){
            content.addView(activity.label("Péntek a faragványaidra néz. Cserélne.",15,GamePanels.IVORY));
            offer(content,"Faragvány cseréje",true,friday::tradeCarving,null);
        }
        if(step==Friday.BONFIRE)SeaPanel.talk(activity,content);
        show("Péntek",content);
    }
    private void bonfire(){
        boolean dark=game.exposure.dark();
        LinearLayout content=scene(BONFIRE,dark?"Péntek már vár. Egymás kezébe adjátok az ágakat, és a máglya magasabb lesz nálatok. A fáklyát együtt fogjátok."
            :"Itt láttad meg először a nyomait. Sötétedés után Péntek is itt lesz, a tűz fénye akkor látszik messzire.");
        needs(content,Friday.BONFIRE_COST);
        offer(content,"Máglya meggyújtása",dark&&friday.has(Friday.BONFIRE_COST),friday::light,"build");
        show("Közös máglya",content);
    }

    // ---- the journal

    static void journal(GameActivity activity,LinearLayout into){new FridayPanel(activity).journal(into);}
    private void journal(LinearLayout into){
        int step=friday.step();
        if(step==Friday.NONE)return;
        into.addView(activity.label(friday.friend()?"Péntek":"Idegen a szigeten",18,GOLD));
        String text=switch(step){
            case Friday.TRACKS->"Idegen lábnyomok a parton. Nézd meg őket közelről.";
            case Friday.TRAIL->"A nyomok a szárazföld felé tartanak. Vigyél magaddal ennivalót.";
            case Friday.WAITING->"Ételt hagytál a tűzhelynél. Holnap estétől ülj a saját tábortüzedhez, és várj.";
            case Friday.MET->"Péntek kunyhót szeretne. Vigyél neki 6 ágat, 4 bambuszt és 2 kötelet.";
            case Friday.HOUSED->"Péntek közös vacsorára hív. Vigyél két halat.";
            case Friday.SHARED->"Sötétedés után gyújtsatok máglyát a parton. 10 ág és 4 száraz fű kell hozzá.";
            default->"Barátok vagytok. Naponta egy dologban segít, és mindig van egy története.";
        };
        into.addView(activity.label(text,14,Color.LTGRAY));
        if(friday.done())into.addView(activity.label("Péntek elkészült a mai munkával, várja, hogy benézz hozzá.",14,SKY));
        int place=step==Friday.TRACKS||step==Friday.SHARED?friday.shore():step==Friday.WAITING?-1:friday.camp();
        if(place>=0&&game.inIsland())into.addView(activity.label(Texts.t(friday.friend()&&step!=Friday.SHARED?"Péntek tábora":"Merre")+": "+game.finds.way(place)+".",15,SKY));
    }

    // ---- the pieces of a page

    private void page(String title,int scene,String text,String action,boolean possible,Deed deed,String missing){
        LinearLayout content=scene(scene,text);
        if(missing!=null)content.addView(activity.label(missing,14,Color.LTGRAY));
        offer(content,action,possible,deed,null);
        show(title,content);
    }
    static LinearLayout scene(GameActivity activity,int scene,String text){return new FridayPanel(activity).scene(scene,text);}
    private LinearLayout scene(int scene,String text){
        LinearLayout content=activity.list();
        View picture=new View(activity){
            @Override protected void onMeasure(int width,int height){
                int wide=MeasureSpec.getSize(width);
                setMeasuredDimension(wide,Math.min(wide*9/20,activity.dp(190)));
            }
            @Override protected void onDraw(Canvas c){activity.gameView.friday.scene(c,scene,getWidth(),getHeight());}
        };
        picture.setTag("friday:"+scene);
        content.addView(picture,new LinearLayout.LayoutParams(-1,-2));
        for(String line:text.split("\n"))content.addView(activity.label(line,16,GamePanels.IVORY));
        return content;
    }
    private void needs(LinearLayout into,int[] cost){
        for(int i=0;i<cost.length;i+=2)activity.requirement(into,cost[i],cost[i+1],game.inventory[cost[i]],"építőanyag");
    }
    private void offer(LinearLayout into,String title,boolean possible,Deed deed,String sound){
        Button button=activity.panels.button(title,possible);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(button,position);
        button.setEnabled(possible);
        button.setAlpha(possible?1:.5f);
        button.setOnClickListener(v->{
            int[] state=game.expansion.home.clone();
            try{deed.run(()->activity.saveCurrent(game));}
            catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            activity.gameView.invalidate();
            if(java.util.Arrays.equals(state,game.expansion.home)){activity.message(game.notice);return;}
            if(sound!=null)activity.sound.play(sound,1,0,1,0);
            activity.panels.dismissAll();
        });
    }
    private void show(String title,LinearLayout content){
        game.stop();
        activity.gameView.resetInput();
        activity.panels.show(title,content,null,true,()->{});
    }
}
