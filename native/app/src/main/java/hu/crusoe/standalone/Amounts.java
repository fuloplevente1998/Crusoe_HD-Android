package hu.crusoe.standalone;

import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntConsumer;

/** How many of it: fewer, more, or as many as go. Shown only where more than one is possible. */
final class Amounts {
    static LinearLayout row(GameActivity activity,int most,IntConsumer chosen){
        LinearLayout row=new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTag("amounts");
        if(most<=1){row.setVisibility(android.view.View.GONE);return row;}
        Button fewer=activity.panels.button("−",false),more=activity.panels.button("+",false),
            all=activity.panels.button("Max",false);
        fewer.setTag("amount:fewer");more.setTag("amount:more");all.setTag("amount:max");
        TextView count=activity.label("",16,GamePanels.GOLD);
        count.setGravity(Gravity.CENTER);count.setTag("amount:count");
        int[] amount={1};
        Runnable show=()->{
            count.setText(Texts.t("Darab: ")+amount[0]+" / "+most);
            fewer.setEnabled(amount[0]>1);more.setEnabled(amount[0]<most);all.setEnabled(amount[0]<most);
            chosen.accept(amount[0]);
        };
        fewer.setOnClickListener(v->{amount[0]--;show.run();});
        more.setOnClickListener(v->{amount[0]++;show.run();});
        all.setOnClickListener(v->{amount[0]=most;show.run();});
        row.addView(fewer,new LinearLayout.LayoutParams(activity.dp(56),-2));
        row.addView(count,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(more,new LinearLayout.LayoutParams(activity.dp(56),-2));
        row.addView(all,new LinearLayout.LayoutParams(-2,-2));
        show.run();
        return row;
    }
    /** "Elkészítés", or "Elkészítés (×3)". */
    static void label(Button button,String verb,int amount){
        button.setText(Texts.t(verb)+(amount>1?" (×"+amount+")":""));
    }
    private Amounts(){}
}
