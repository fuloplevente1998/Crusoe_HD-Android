package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import java.io.IOException;

/** The windows of the living sea, the canoe, the hut and the challenge of the day, and their part of the journal. */
final class SeaPanel {
    private static final int GOLD=0xffefcf94, SKY=0xff9ddbdd;
    private interface Deed{String run(GameEngine.SaveCommit save)throws IOException;}
    private final GameActivity activity;
    private final GameEngine game;
    private final Homestead home;
    private final Canoe canoe;
    private SeaPanel(GameActivity activity){this.activity=activity;game=activity.engine;home=game.homestead;canoe=home.canoe;}

    static void open(GameActivity activity,int action){
        SeaPanel panel=new SeaPanel(activity);
        switch(action){
            case SeaLife.WATCH->panel.page("Éjszakai vendég",SeaArt.TURTLE,
                "Hatalmas teknős húzza magát a homokon a hold fényében. Megáll, ásni kezd, és nem törődik veled. Lekuporodsz mellé, és meg sem mozdulsz.",
                "Csendben megvárom",panel.home.sea::watch,"steps");
            case SeaLife.READ->panel.bottle();
            // No window for it: he bends down and it is in his bag.
            case Washed.TAKE->{try{panel.home.washed.take(()->activity.saveCurrent(panel.game));}catch(IOException failed){activity.message("Nem sikerült menteni.");}}
            case Canoe.LOOK->panel.page("Törött evező",SeaArt.PADDLE,
                "Félig a homok alatt egy evező hever, a nyelén faragott hal. Péntek leguggol, végighúzza rajta az ujját, és elmosolyodik: ő faragta.",
                "Tovább a kenuhoz",panel.canoe::look,null);
            case Canoe.BOAT->panel.boat();
            case Hut.ENTER->panel.home.room.go();
            default->{}
        }
    }

    private void bottle(){
        int letter=home.sea.next();
        if(letter<0)return;
        page("Palackposta",SeaArt.BOTTLE,SeaLife.LETTERS_TEXT[letter],"A levél eltétele",home.sea::open,"pick_leaves");
    }

    // ---- the canoe

    private void boat(){
        switch(canoe.step()){
            case Canoe.OAR_FOUND->page("Péntek kenuja",SeaArt.WRECK,
                "A kenu a part menti gaz között fekszik, félig tele homokkal. Az egyik oldala végighasadt, az oldalúszója eltört. De megvan.",
                "Kimerjük a homokot",canoe::find,"steps");
            case Canoe.FOUND->{
                LinearLayout content=scene(SeaArt.WRECK,0,"Péntek a hasadásra mutat, aztán a deszkáidra. Ketten egy délután alatt megfoltozzátok, gyantával és kötéllel.");
                needs(content,Canoe.COST);
                offer(content,"A kenu közös javítása",home.friday.has(Canoe.COST),canoe::mend,"build");
                show("Péntek kenuja",content);
            }
            default->{
                boolean first=canoe.step()==Canoe.MENDED;
                LinearLayout content=scene(first?SeaArt.REPAIR:SeaArt.OUTING,0,first
                    ?"A foltok tartanak, az oldalúszó egyenes. Péntek megveregeti az orrát, mint egy régi barátét."
                    :"Péntek a tenger fölött köröző madarakat figyeli: ahol ők vannak, ott a hal is.");
                if(!canoe.ready())content.addView(activity.label(first?"A gyanta még szárad. Holnap kievezhettek.":"Ma már kint voltatok. Holnap újra mehettek.",15,SKY));
                offer(content,first?"Az első közös út":"Közös halászat",canoe.ready(),canoe::sail,"splash");
                show("Péntek kenuja",content);
            }
        }
    }
    /** What follows in the window of Friday once the great fire has burnt. */
    static void talk(GameActivity activity,LinearLayout into){new SeaPanel(activity).talk(into);}
    private void talk(LinearLayout into){
        if(canoe.asks()){
            into.addView(activity.label("Péntek kenuja",18,GOLD));
            into.addView(activity.label("Péntek a homokba rajzol: egy kenu, nagy hullámok, azután egy kérdő tekintet. A csónakját sosem találta meg a vihar óta.",15,GamePanels.IVORY));
            offer(into,"Keressük meg együtt",true,canoe::ask,null);
        }
        if(canoe.step()==Canoe.NONE)return;
        into.addView(activity.label("Péntek kenuja",18,GOLD));
        into.addView(activity.label(told(),15,GamePanels.IVORY));
        way(into);
        if(canoe.step()<Canoe.SAILED)return;
        offer(into,canoe.aboard()?"Várj meg a szigeten":"Gyere velem a tutajra",true,save->canoe.ride(!canoe.aboard(),save),null);
        into.addView(activity.label("Ha egyszer hazahív a tenger…",18,GOLD));
        into.addView(activity.label(canoe.stays()?"Péntek itt marad, és vigyáz a szigetre."
            :canoe.leaves()?"Péntek veled tart haza.":"Még nem döntöttétek el. Bármikor megbeszélhetitek, és meg is gondolhatjátok magatokat.",15,GamePanels.IVORY));
        if(!canoe.leaves())offer(into,"Tarts velem haza",true,save->canoe.decide(Canoe.LEAVES,save),null);
        if(!canoe.stays())offer(into,"Ez a te otthonod",true,save->canoe.decide(Canoe.STAYS,save),null);
    }
    private String told(){
        return switch(canoe.step()){
            case Canoe.ASKED->"Péntek szerint az áramlat a nyugati partra sodorja, amit elvisz. Keress ott egy evezőt.";
            case Canoe.OAR_FOUND->"Az evező megvan. A kenunak is itt kell lennie, feljebb a parton.";
            case Canoe.FOUND->"Megvan a kenu, de javításra szorul: 3 deszka, 2 kötél és 1 gyanta kell hozzá.";
            case Canoe.MENDED->"A kenu megjavítva. Napfényben és jó időben indulhat az első közös út.";
            default->"Naponta egyszer kievezhettek halászni, ha süt a nap.";
        };
    }
    private void way(LinearLayout into){
        int place=canoe.lies()?canoe.oar():canoe.hull();
        if(game.inIsland())into.addView(activity.label(Texts.t("Merre")+": "+game.finds.way(place)+".",15,SKY));
    }

    // ---- the hut

    static void furnish(GameActivity activity){new SeaPanel(activity).hut();}
    private void hut(){
        Hut hut=home.room.place();
        boolean all=hut.count()==hut.most();
        LinearLayout content=hut.tent
            ?scene(SeaArt.TENT,hut.things(),all?"Kicsi, de minden kéznél van.":"Vászonfal, földes padló. Pár dologgal kényelmesebb lenne az éjszaka.")
            :scene(SeaArt.ROOM,hut.things(),all?"Ez már nem menedék, hanem otthon."
                :hut.count()==0?"Négy fal és egy tető. Kis munkával otthon lehetne belőle.":"Egyre otthonosabb idebent.");
        String rest=hut.has(HutRoom.BED)?Texts.t("Hosszú pihenés itt")+": 2 "+Texts.t("perc"):Texts.t("Ággyal rövidebb a hosszú pihenés");
        content.addView(activity.label(Texts.t("Berendezés")+" · "+hut.count()+"/"+hut.most()
            +(hut.tent?"":" · "+Texts.t("lassabban fáradsz")+": "+3*hut.count()+"%"),17,GOLD));
        content.addView(activity.label(rest,14,SKY));
        StringBuilder done=new StringBuilder();
        for(int i=0;i<Hut.COUNT;i++)if(hut.has(i))done.append(done.length()>0?", ":"").append(Texts.t(hut.name(i)));
        if(done.length()>0)content.addView(activity.label(Texts.t("A helyén van")+": "+done+".",14,SKY));
        if(done.length()>0)content.addView(activity.label("Bent rendezheted el: állj a tárgy mellé, és válaszd az Áthelyezést.",14,Color.LTGRAY));
        if(hut.tent)content.addView(activity.label("Ha lebontod a sátrat, a berendezése veled megy.",14,Color.LTGRAY));
        for(int i=0;i<Hut.COUNT;i++){
            int thing=i;
            if(!hut.takes(i)||hut.has(i))continue;
            content.addView(activity.label(hut.name(i),16,GOLD));
            needs(content,hut.cost(i));
            boolean able=home.friday.has(hut.cost(i));
            Button make=button(content,"Elkészítem",able);
            make.setContentDescription(Texts.t("Elkészítem")+": "+Texts.t(hut.name(i)));
            make.setOnClickListener(v->{
                if(!deed(save->hut.furnish(thing,save),"build"))return;
                activity.message(game.notice);
                hut();
            });
        }
        show(hut.tent?"Sátor":"Otthon",content);
    }

    // ---- the journal

    static void journal(GameActivity activity,LinearLayout content){new SeaPanel(activity).journal(content);}
    private void journal(LinearLayout content){
        Challenge day=home.challenge;
        if(day.kind()>0||day.done()>0){
            content.addView(activity.label(Texts.t("Napi kihívás")+" · "+Texts.t("teljesítve")+": "+day.done(),18,GOLD));
            if(day.kind()>0){
                content.addView(activity.label(Texts.t(Challenge.NAMES[day.kind()])+": "+day.progress()+"/"+day.goal(),16,GamePanels.IVORY));
                content.addView(activity.label("Este nyolcig van rá idő.",14,Color.LTGRAY));
            }else content.addView(activity.label(day.wonToday()?"A mai megvan! Holnap reggel új vár.":"Holnap reggel új kihívás vár.",15,SKY));
            int left=Challenge.GREAT-day.done()%Challenge.GREAT;
            content.addView(activity.label(Texts.t("Nagy ajándékig még")+": "+left,14,Color.LTGRAY));
        }
        if(home.sea.letters()>0)button(content,Texts.t("Palackposta")+" · "+home.sea.letters()+"/"+SeaLife.LETTERS_TEXT.length,true).setOnClickListener(v->letters());
    }
    private void letters(){
        LinearLayout content=scene(SeaArt.BOTTLE,0,"Levelek, amelyeket a tenger hozott.");
        for(int i=0;i<SeaLife.LETTERS_TEXT.length;i++)if(home.sea.read(i))content.addView(activity.label(SeaLife.LETTERS_TEXT[i],15,GamePanels.IVORY));
        show("Palackposta",content);
    }
    /** For the page of the companions. */
    static void companions(GameActivity activity,LinearLayout into){
        SeaPanel panel=new SeaPanel(activity);
        int nest=panel.home.sea.nest();
        if(nest>=0){
            into.addView(activity.label("Teknősfészek",18,GOLD));
            into.addView(activity.label(Texts.t("Hajnalban kelnek ki, ennyi nap múlva")+": "+Math.max(0,panel.game.expansion.sea[SeaLife.NEST_DAY]+SeaLife.HATCHING-panel.game.day),14,Color.LTGRAY));
            if(panel.game.inIsland())into.addView(activity.label(Texts.t("Merre")+": "+panel.game.finds.way(nest)+".",15,SKY));
        }
        if(panel.canoe.step()>Canoe.NONE){
            into.addView(activity.label("Péntek kenuja",18,GOLD));
            into.addView(activity.label(panel.told(),14,Color.LTGRAY));
            panel.way(into);
        }
    }

    // ---- the pieces of a page

    private void page(String title,int scene,String text,String action,Deed deed,String sound){
        LinearLayout content=scene(scene,0,text);
        offer(content,action,true,deed,sound);
        show(title,content);
    }
    private LinearLayout scene(int scene,int a,String text){
        LinearLayout content=activity.list();
        View picture=new View(activity){
            @Override protected void onMeasure(int width,int height){
                int wide=MeasureSpec.getSize(width);
                setMeasuredDimension(wide,Math.min(wide*9/20,activity.dp(190)));
            }
            @Override protected void onDraw(Canvas c){activity.gameView.seaArt.scene(c,scene,a,getWidth(),getHeight());}
        };
        picture.setTag("sea:"+scene+":"+a);
        content.addView(picture,new LinearLayout.LayoutParams(-1,-2));
        content.addView(activity.label(text,16,GamePanels.IVORY));
        return content;
    }
    private void needs(LinearLayout into,int[] cost){
        for(int i=0;i<cost.length;i+=2)activity.requirement(into,cost[i],cost[i+1],game.inventory[cost[i]],"építőanyag");
    }
    private Button button(LinearLayout into,String title,boolean possible){
        Button button=activity.panels.button(title,possible);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(button,position);
        button.setEnabled(possible);
        button.setAlpha(possible?1:.5f);
        return button;
    }
    private void offer(LinearLayout into,String title,boolean possible,Deed deed,String sound){
        button(into,title,possible).setOnClickListener(v->deed(deed,sound));
    }
    /** Closes the windows when it went through. */
    private boolean deed(Deed deed,String sound){
        int[] state=game.expansion.sea.clone();
        try{deed.run(()->activity.saveCurrent(game));}
        catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");}
        activity.gameView.invalidate();
        if(java.util.Arrays.equals(state,game.expansion.sea)){activity.message(game.notice);return false;}
        if(sound!=null)activity.sound.play(sound,1,0,1,0);
        activity.panels.dismissAll();
        return true;
    }
    private void show(String title,LinearLayout content){
        game.stop();
        activity.gameView.resetInput();
        activity.panels.show(title,content,null,true,()->{});
    }
}
