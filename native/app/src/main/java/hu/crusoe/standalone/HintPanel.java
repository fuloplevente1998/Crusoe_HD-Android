package hu.crusoe.standalone;

import android.widget.*;

/** The Journal's page about what is to be found where. */
final class HintPanel {
    private HintPanel() {}

    static void journal(GameActivity activity,LinearLayout into){
        Button open=activity.panels.button("Mit hol találok?",false);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(open,position);
        open.setOnClickListener(v->page(activity));
    }
    private static void page(GameActivity activity){
        GameEngine game=activity.engine;
        LinearLayout content=activity.list();
        for(int i=0;i<Hints.PAGES.length;i++){
            content.addView(activity.label(Hints.TITLES[i],18,GamePanels.GOLD));
            for(int item:Hints.PAGES[i]){
                LinearLayout row=activity.requirement(content,item,1,game.inventory[item]+game.campAmount(item),"Nálad vagy a táborban");
                if(game.inventory[item]+game.campAmount(item)==0)activity.addRecipeMapButton(row,item,"hint-map:");
            }
        }
        NovaPanel.dishes(activity,content);
        activity.panels.show("Mit hol találok?",content,null,true,()->{});
    }
}
