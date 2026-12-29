package hu.crusoe.standalone;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;

/** Backpack, item details, placement and recipe panels. */
final class InventoryPanels {
    private final GameActivity activity;

    InventoryPanels(GameActivity activity){
        this.activity=activity;
    }

    ImageView icon(int id,int size){
        ImageView image=new ImageView(activity);image.setImageDrawable(activity.gameView.itemArt.icon(id));
        image.setContentDescription(Texts.t(activity.data.items[id].name));image.setTag("icon:"+id);
        image.setLayoutParams(new LinearLayout.LayoutParams(activity.dp(size),activity.dp(size)));return image;
    }
    enum CardStyle { NORMAL, HIGHLIGHT, MISSING }

    ItemCard itemCard(int id,String subtitle,CardStyle style){
        boolean highlighted=style==CardStyle.HIGHLIGHT,missing=style==CardStyle.MISSING;
        ItemCard card=new ItemCard(activity);card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(activity.dp(4),activity.dp(4),activity.dp(4),activity.dp(5));
        card.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x44edc37e),
            Paper.slip(density(),highlighted?Paper.BRIGHT:missing?Paper.DULL:Paper.CARD,highlighted?Paper.TEAL:Paper.TAN,11),null));
        View picture=icon(id,40);if(missing)picture.setAlpha(.55f);card.addView(picture);
        TextView title=new CardName(activity,Texts.t(activity.data.items[id].name),13,missing?Paper.MUTED:Paper.INK);
        title.setGravity(Gravity.CENTER);card.addView(title);
        int tint=highlighted?GamePanels.GOLD:missing?0xffe6bc9a:0xffbddbc9;
        TextView status=activity.label(subtitle,12,tint);
        status.setPadding(0,activity.dp(1),0,0);status.setGravity(Gravity.CENTER);card.addView(status);
        card.setClickable(true);card.setFocusable(true);return card;
    }
    private float density(){return activity.getResources().getDisplayMetrics().density;}
    /** The line about the thing as a badge in a corner of its card. */
    private void badge(ItemCard card,boolean left,int fill){
        TextView line=(TextView)card.getChildAt(2);
        line.setBackground(Paper.badge(density(),fill));line.setTextColor(Paper.CREAM);line.setTextSize(11);
        line.setPadding(activity.dp(5),0,activity.dp(5),activity.dp(1));
        line.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        card.corner(line,left);
    }
    void addCards(LinearLayout list,java.util.List<LinearLayout> cards,boolean compact){
        if(compact)list.setPadding(activity.dp(6),list.getPaddingTop(),activity.dp(6),list.getPaddingBottom());
        LinearLayout grid=new LinearLayout(activity){
            private int columns;
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                float scale=Math.max(1,getResources().getConfiguration().fontScale);
                int cell=activity.dp((compact?64:94)*scale);
                int count=Math.max(2,Math.min(compact?6:4,MeasureSpec.getSize(widthSpec)/cell));
                if(columns!=count){
                    columns=count;
                    removeAllViews();
                    int gap=activity.dp(compact?2:3);
                    for(int i=0;i<cards.size();i+=columns){
                        LinearLayout row=new LinearLayout(getContext());
                        row.setWeightSum(columns);
                        for(int n=i;n<Math.min(i+columns,cards.size());n++){
                            LinearLayout card=cards.get(n);
                            if(card.getParent()!=null)((ViewGroup)card.getParent()).removeView(card);
                            LayoutParams params=new LayoutParams(0,-1,1);
                            params.setMargins(gap,gap,gap,gap);
                            row.addView(card,params);
                        }
                        addView(row,new LayoutParams(-1,-2));
                    }
                }
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        grid.setOrientation(LinearLayout.VERTICAL);
        // Keep cards accessible before the first layout pass.
        for(LinearLayout card:cards){
            if(compact)card.setPadding(activity.dp(2),activity.dp(3),activity.dp(2),activity.dp(4));
            grid.addView(card);
        }
        list.addView(grid,new LinearLayout.LayoutParams(-1,-2));
    }
    /** In the satchel, also when it is only an empty water skin. */
    private boolean carried(int id){return activity.engine.inventory[id]>0||emptySkins(id)>0;}
    private int emptySkins(int id){return id==ExpansionCatalog.WATER_SKIN?activity.engine.expansion.emptySkins:0;}
    private String amount(int id){
        int full=activity.engine.inventory[id];
        return full==0&&emptySkins(id)>0?"üres × "+emptySkins(id):"× "+full;
    }
    private void updateBagSummary(TextView summary){
        int kinds=0,total=0,worn=0;
        for(int id=0;id<activity.engine.inventory.length;id++){
            boolean equipped=activity.engine.isWorn(id);
            if(equipped)worn++;
            if(carried(id)||equipped)kinds++;
            total+=activity.engine.inventory[id]+emptySkins(id);
        }
        summary.setText(Texts.english ? kinds+" types  ·  "+total+" in bag  ·  "+worn+" worn"
            : kinds+" féle  ·  "+total+" db a táskában  ·  "+worn+" viselve");
    }

    private int bagGroup;
    private GamePanels.Panel bag;
    void inventory(){bagGroup=BagGroups.ALL;showBag();}
    private void showBag(){
        LinearLayout content=activity.list();ArrayList<LinearLayout> cards=new ArrayList<>();
        TextView summary=activity.label("",13,GamePanels.GOLD);
        summary.setTag("bag-summary");
        updateBagSummary(summary);
        content.addView(summary);
        content.addView(groups());
        boolean carries=false;
        for(int id=0;id<activity.data.items.length;id++)if(carried(id)||activity.engine.isWorn(id)){
            carries=true;
            if(bagGroup!=BagGroups.ALL&&BagGroups.group(activity.engine,id)!=bagGroup)continue;
            final int item=id;boolean worn=activity.engine.isWorn(id);
            String status=worn?"Viselve":amount(id);
            ItemCard card=itemCard(id,status,worn?CardStyle.HIGHLIGHT:CardStyle.NORMAL);card.setTag("inventory:"+id);
            badge(card,false,worn?Paper.TEAL:Paper.RUST);
            card.setContentDescription(Texts.t(activity.data.items[id].name+", "+status));
            card.setOnClickListener(v->itemDetails(item,card));
            if(worn)cards.add(0,card);
            else cards.add(card);
        }
        if(!carries){content.addView(activity.label("Még üres a tarisznyád.",20,Color.WHITE));content.addView(activity.label("Sétálj egy tárgyhoz, majd koppints a Felvétel gombra. A kés a parton lévő láda mellett hever.",16,Color.LTGRAY));}
        else if(cards.isEmpty())content.addView(activity.label("Ebben a csoportban nincs semmi.",16,Color.LTGRAY));
        else addCards(content,cards,true);
        bag=activity.panel("Tarisznya",content,true);
        bag.onReveal=()->updateBagSummary(summary);
        bag.headerAction(quickEatButton());
    }
    private View groups(){
        LinearLayout row=new LinearLayout(activity);
        for(int i=0;i<BagGroups.GROUPS.length;i++){
            final int group=i;boolean chosen=group==bagGroup;
            TextView tab=activity.label(BagGroups.GROUPS[i],12,Color.WHITE);
            tab.setTextColor(chosen?Paper.CREAM:Paper.INK);tab.setGravity(Gravity.CENTER);tab.setTag("bag-group:"+i);
            tab.setMaxLines(1);tab.setSelected(chosen);
            tab.setPadding(activity.dp(1),activity.dp(7),activity.dp(1),activity.dp(7));
            if(android.os.Build.VERSION.SDK_INT>=26)
                tab.setAutoSizeTextTypeUniformWithConfiguration(8,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            tab.setBackground(Paper.slip(density(),chosen?Paper.TEAL:Paper.CARD,Paper.TAN,9));
            tab.setOnClickListener(v->{activity.feedback();bagGroup=group;bag.dismiss();showBag();});
            LinearLayout.LayoutParams room=new LinearLayout.LayoutParams(0,activity.dp(36),1);
            room.setMargins(activity.dp(1),0,activity.dp(1),activity.dp(2));
            row.addView(tab,room);
        }
        return row;
    }
    /** Beside the title: one tap eats what would do him the most good. */
    private View quickEatButton(){
        int meal=BagGroups.bestMeal(activity.engine);
        FrameLayout button=new FrameLayout(activity);
        button.setBackground(Paper.badge(density(),Paper.TEAL));
        ImageView picture=icon(Math.max(0,meal),30);picture.setTag(null);picture.setContentDescription(null);
        button.addView(picture,new FrameLayout.LayoutParams(activity.dp(30),activity.dp(30),Gravity.CENTER));
        button.setTag("quick-eat");button.setContentDescription(Texts.t("Gyors evés"));
        button.setAlpha(meal<0?.35f:1);button.setClickable(true);button.setFocusable(true);
        button.setOnClickListener(v->{if(eatSomething()){bag.dismiss();showBag();}});
        button.setLayoutParams(new LinearLayout.LayoutParams(activity.dp(40),activity.dp(40)));
        return button;
    }
    /** Eats one of the best thing carried. False when there was nothing worth eating. */
    boolean eatSomething(){
        int meal=BagGroups.bestMeal(activity.engine);
        if(meal<0){activity.message("Most nincs mit ennie.");return false;}
        String result;
        try{result=Batches.eat(activity.engine,meal,1,()->activity.saveCurrent(activity.engine));}
        catch(IOException e){activity.message("Az étkezést nem sikerült menteni. Próbáld újra.");return false;}
        activity.engine.say(result);activity.message(result);activity.checkGameOver(true);
        return true;
    }
    private void itemDetails(int id,LinearLayout card){
        LinearLayout content=activity.list();
        LinearLayout actions=activity.detailActions();
        LinearLayout overview=new LinearLayout(activity);overview.setGravity(Gravity.CENTER_VERTICAL);
        overview.addView(icon(id,62));
        TextView count=activity.label("Nálad: "+activity.engine.inventory[id],17,GamePanels.GOLD);
        overview.addView(count);content.addView(overview);
        content.addView(activity.label(activity.data.items[id].description,16,Color.LTGRAY));
        TextView empties=activity.label("",15,GamePanels.GOLD);
        Runnable skins=()->{
            empties.setVisibility(emptySkins(id)>0?View.VISIBLE:View.GONE);
            empties.setText(Texts.t("Üres tömlő")+": "+emptySkins(id));
        };
        empties.setTag("empty-skins");skins.run();content.addView(empties);
        if(activity.engine.isClothing(id)){
            boolean worn=activity.engine.isWorn(id);
            content.addView(activity.label(activity.engine.clothingProtection(id),16,Color.LTGRAY));
            String good=Clothes.about(id);
            if(!good.isEmpty())content.addView(activity.label(good,16,Color.LTGRAY));
            if(worn)content.addView(activity.label("Viselve",15,GamePanels.GOLD));
            activity.sheetButton(actions,worn?"Leveszem":"Felveszem",true).setOnClickListener(v->{
                try {
                    if(activity.engine.toggleClothing(id,()->activity.saveCurrent(activity.engine))){
                        activity.panels.dismissAll();showBag();
                    }
                }catch(IOException e){activity.message("A ruházat változását nem sikerült menteni.");}
            });
        }
        if(id==ExpansionCatalog.TORCH){
            boolean can=activity.engine.exposure.canLightCarried();
            if(!can&&activity.engine.exposure.hasTorch())content.addView(activity.label(
                "Most is van égő vagy eloltott fáklyád. A következőt akkor gyújthatod meg, ha az már majdnem leégett.",15,Color.LTGRAY));
            Button light=activity.sheetButton(actions,"Meggyújtom",true);
            light.setEnabled(can);
            light.setOnClickListener(v->{activity.panels.dismissAll();activity.lightTorch();});
        }
        if(id==GameEngine.TENT_ITEM||GameEngine.isMovableCampItem(id)){
            activity.sheetButton(actions,id==GameEngine.TENT_ITEM?"Felállítás":"Lerakás",true).setOnClickListener(v->choosePlace(id,false));
        }
        if(activity.data.items[id].attributes[1]>=0){
            TextView preview=activity.label(activity.engine.consumptionPreview(id),17,activity.data.items[id].attributes[6]<0?0xffe5a18a:0xffb7d2a1);
            content.addView(preview);
            int tool=activity.data.items[id].attributes[1];
            if(tool>0)content.addView(activity.label(tool==GameEngine.CAMPFIRE_ITEM
                ?"Szükséges: "+activity.data.items[tool].name+" a közelben · a tűz megmarad."
                :"Szükséges: "+activity.data.items[tool].name+" · az eszköz megmarad.",15,Color.LTGRAY));
            if(activity.data.items[id].attributes[6]<0)content.addView(activity.label("Vigyázat: ez a tárgy életet vesz el!",17,0xffe5a18a));
            String need=activity.engine.consumptionRequirement(id);
            if(!need.isEmpty())content.addView(activity.label(need,15,0xffe5a18a));
            Button eat=activity.sheetButton(actions,"Fogyasztás",true);eat.setEnabled(need.isEmpty());
            int[] amount={1};
            LinearLayout amounts=new LinearLayout(activity);amounts.setOrientation(LinearLayout.VERTICAL);
            Runnable offer=()->{
                amount[0]=1;amounts.removeAllViews();
                amounts.addView(Amounts.row(activity,Batches.mostToEat(activity.engine,id),n->{
                    amount[0]=n;Amounts.label(eat,"Fogyasztás",n);
                    preview.setText(Texts.t(activity.engine.consumptionEffects(id)+"\n"+activity.engine.consumptionPreview(id,n)));
                }));
            };
            content.addView(amounts,1);offer.run();
            eat.setOnClickListener(v->{
                String result;
                try{
                    result=Batches.eat(activity.engine,id,amount[0],
                        ()->activity.saveCurrent(activity.engine));
                }catch(IOException e){
                    activity.message("Az étkezést nem sikerült menteni. Próbáld újra.");
                    return;
                }
                activity.engine.say(result);activity.message(result);
                count.setText(Texts.t("Nálad: "+activity.engine.inventory[id]));
                eat.setEnabled(activity.engine.consumptionRequirement(id).isEmpty());
                offer.run();
                skins.run();
                ((TextView)card.getChildAt(2)).setText(Texts.t(amount(id)));
                card.setContentDescription(Texts.t(activity.data.items[id].name+", "+amount(id)));
                if(!carried(id))card.setVisibility(View.GONE);
                activity.checkGameOver(true);
            });
        }
        activity.detailPanel(activity.data.items[id].name,content,actions);
    }
    /** Closes the panels and lets the player pick a tile around Robinson. */
    private void choosePlace(int item,boolean build){
        HutRoom room=activity.engine.homestead.room;
        if(room.inside()){
            if(build){activity.message("Ezt a szabadban építheted meg. Előbb lépj ki.");return;}
            int before=activity.engine.inventory[item];
            try{room.place().bring(item,()->activity.saveCurrent(activity.engine));}
            catch(IOException e){activity.engine.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            if(activity.engine.inventory[item]<before){activity.panels.dismissAll();activity.sound.play("put_down",1,0,1,0);}else activity.message(activity.engine.notice);
            activity.gameView.invalidate();
            return;
        }
        activity.gameView.placement=Placement.begin(activity,item,build);
        if(activity.gameView.placement!=null)activity.panels.dismissAll();
        else activity.message(build?"Nincs szabad építési hely a közelben.":"A lerakáshoz keress szabad, száraz helyet.");
    }

    void crafting(){showCrafting(false,-1);}
    private GamePanels.Panel currentCraft;

    void clearCrafting(){
        currentCraft=null;
    }
    void showCrafting(boolean readyOnly,int workshop){
        LinearLayout content=activity.list();int readyCount=0;
        ArrayList<GameData.Recipe> recipes=new ArrayList<>();
        for(GameData.Recipe recipe:activity.data.recipes){
            if(workshop>=0&&recipe.context!=workshop&&!recipe.usesTool(workshop))continue;
            recipes.add(recipe);
            if(activity.engine.missing(recipe).isEmpty())readyCount++;
        }
        content.addView(craftSwitch(readyOnly,workshop,recipes.size(),readyCount));
        if(workshop<0&&activity.engine.inIsland())activity.sheetButton(content,"Karám és veteményes",false).setOnClickListener(v->HomesteadPanel.plans(activity));
        recipes.sort(Comparator.comparingInt(r->activity.engine.missing(r).isEmpty()?0:1));
        ArrayList<LinearLayout> cards=new ArrayList<>();
        for(GameData.Recipe r:recipes){
            boolean ready=activity.engine.missing(r).isEmpty();if(readyOnly&&!ready)continue;
            ItemCard card=itemCard(r.item,"×"+(ready?Batches.mostToCraft(activity.engine,r.item):0),ready?CardStyle.NORMAL:CardStyle.MISSING);
            card.setTag("recipe:"+r.item);
            // A count only where he could make one: a grey card says enough.
            if(ready)badge(card,true,Paper.RUST);
            else card.getChildAt(2).setVisibility(View.GONE);
            card.pin(new CardPin(activity,r.item));
            card.setContentDescription(Texts.t(activity.data.items[r.item].name+", "+(ready?"elkészíthető":"hozzávalók hiányoznak")));
            card.setOnClickListener(v->recipeDetails(r,readyOnly,workshop));cards.add(card);
        }
        if(cards.isEmpty())content.addView(activity.label("Még nincs elég alapanyagod vagy eszközöd. Az összes receptnél láthatod, mire van szükséged.",16,Color.WHITE));
        else addCards(content,cards,true);
        currentCraft=activity.panel(workshop<0?"Készítés":activity.data.items[workshop].name,content,true);
    }
    /** All the recipes, or only those he could make now. */
    private View craftSwitch(boolean readyOnly,int workshop,int all,int ready){
        LinearLayout row=new LinearLayout(activity);
        for(int i=0;i<2;i++){
            boolean only=i==1;
            Button side=activity.panels.button(only?"Elkészíthető · "+ready:"Mind · "+all,false);
            side.setTag(only?"craft-ready":"craft-all");side.setSelected(only==readyOnly);
            side.setOnClickListener(v->{if(only!=readyOnly){currentCraft.dismiss();showCrafting(only,workshop);}});
            LinearLayout.LayoutParams room=new LinearLayout.LayoutParams(0,-2,only?3:2);
            room.setMargins(activity.dp(1),0,activity.dp(1),activity.dp(4));
            row.addView(side,room);
        }
        return row;
    }
    LinearLayout requirement(LinearLayout content,int id,int need,int have,String kind){
        LinearLayout row=new LinearLayout(activity);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(activity.dp(4),activity.dp(2),activity.dp(4),activity.dp(2));
        row.addView(icon(id,36));LinearLayout description=new LinearLayout(activity);description.setOrientation(LinearLayout.VERTICAL);description.setPadding(activity.dp(7),0,0,0);
        TextView name=activity.label(activity.data.items[id].name,15,GamePanels.IVORY);
        name.setPadding(0,0,0,0);description.addView(name);
        TextView quantity=activity.label(kind+" · "+Math.max(0,have)+" / "+need,13,have>=need?0xffb7d2a1:0xffe5a18a);
        quantity.setPadding(0,0,0,0);quantity.setTag("quantity:"+id);description.addView(quantity);
        String hint=have<need?Hints.of(activity.engine,id):"";
        if(!hint.isEmpty()){
            TextView where=activity.label(hint,13,0xffc9d6c4);
            where.setPadding(0,0,0,0);where.setTag("hint:"+id);description.addView(where);
        }
        row.addView(description,new LinearLayout.LayoutParams(0,-2,1));content.addView(row);
        return row;
    }
    /** The same row for another number of pieces: "Nálad / szükséges · 7 / 6". */
    static void need(LinearLayout row,int id,int need,int have,String kind){
        TextView quantity=row.findViewWithTag("quantity:"+id);
        quantity.setText(Texts.t(kind+" · "+Math.max(0,have)+" / "+need));
        quantity.setTextColor(Paper.ink(have>=need?0xffb7d2a1:0xffe5a18a));
    }
    void recipeDetails(GameData.Recipe recipe,boolean readyOnly,int workshop){
        LinearLayout content=activity.list();
        LinearLayout actions=activity.detailActions();
        String missing=activity.engine.missing(recipe);
        boolean ready=missing.isEmpty();
        LinearLayout overview=new LinearLayout(activity);
        overview.setGravity(Gravity.CENTER_VERTICAL);
        overview.addView(icon(recipe.item,52));
        TextView status=activity.label(ready?"Elkészíthető":"Hiányzik · "+missing,14,ready?0xffb7d2a1:GamePanels.GOLD);
        status.setPadding(activity.dp(8),activity.dp(6),activity.dp(8),activity.dp(6));
        status.setBackground(Paper.slip(density(),Paper.CARD,Paper.TAN,10));
        overview.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        content.addView(overview);
        content.addView(activity.label("Alapanyagok · felhasználódnak",18,0xffefcf94));
        int[] consumed=new int[activity.data.items.length];for(int[] pair:recipe.ingredients)consumed[pair[0]]+=pair[1];
        java.util.List<LinearLayout> materials=new ArrayList<>();
        for(int[] pair:recipe.ingredients){
            int item=pair[0],have=activity.engine.inventory[item];
            LinearLayout row=requirement(content,item,pair[1],have,"Nálad / szükséges");
            materials.add(row);
            if(have<pair[1])addRecipeMapButton(row,item,"ingredient-map:");
        }
        if(recipe.tools.length>0)content.addView(activity.label("Eszközök · megmaradnak",18,0xffefcf94));
        for(int[] pair:recipe.tools){
            int tool=pair[0],have=activity.engine.toolAmount(tool)-consumed[tool];
            LinearLayout row=requirement(content,tool,pair[1],have,"Elérhető / szükséges");
            if(have<pair[1])addRecipeMapButton(row,tool,"tool-map:");
        }
        if(recipe.context>=0){content.addView(activity.label("Készítés helye",18,0xffefcf94));requirement(content,recipe.context,1,activity.engine.contextAvailable(recipe.context)?1:0,"Elérhető / szükséges");}
        Button create=activity.sheetButton(actions,"Elkészítés",true);create.setEnabled(ready);
        int[] amount={1};
        content.addView(Amounts.row(activity,Batches.mostToCraft(activity.engine,recipe.item),n->{
            amount[0]=n;Amounts.label(create,"Elkészítés",n);
            for(int i=0;i<materials.size();i++){
                int[] pair=recipe.ingredients[i];
                need(materials.get(i),pair[0],pair[1]*n,activity.engine.inventory[pair[0]],"Nálad / szükséges");
            }
        }),1);
        GamePanels.Panel detail=activity.detailPanel(activity.data.items[recipe.item].name,content,actions);
        create.setOnClickListener(v->{
            if(Placement.chooses(recipe.item)){choosePlace(recipe.item,true);return;}
            String result;
            try{
                result=Batches.craft(activity.engine,recipe.item,amount[0],
                    ()->activity.saveCurrent(activity.engine));
            }catch(IOException e){
                activity.message("A készítést nem sikerült menteni. Próbáld újra.");
                return;
            }
            activity.engine.say(result);
            if(recipe.item==GameEngine.PIRATE_SHIP&&activity.engine.voyageCompleted()){
                activity.showVoyageSummary();
                return;
            }
            activity.message(result);
            detail.dismiss();
            if(currentCraft!=null)currentCraft.dismiss();
            showCrafting(readyOnly,workshop);
        });
    }
    /** Only if there is one on the map: the nearest is shown. */
    void addRecipeMapButton(LinearLayout row,int item,String tagPrefix){
        if(activity.engine.campAmount(item)>0||activity.engine.findObject(item)<0)return;
        Button show=activity.panels.button("Térképen",false);
        row.addView(show,new LinearLayout.LayoutParams(-2,-2));
        show.setContentDescription(Texts.t(activity.data.items[item].name+" a térképen"));
        show.setTag(tagPrefix+item);
        show.setOnClickListener(v->{
            int near=Hints.nearest(activity.engine,item),tile=near>=0?near:activity.engine.findObject(item);
            if(tile<0){activity.message("A tárgy már nincs ezen a térképen.");return;}
            activity.gameView.openMap(tile);
            activity.panels.dismissAll();
        });
    }
}
