package hu.crusoe.standalone;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** The brass push pin of a recipe card: stuck in when the recipe is the one he follows. */
final class CardPin extends View {
    private final GameActivity activity;
    private final int item;

    CardPin(GameActivity activity,int item){
        super(activity);
        this.activity=activity;this.item=item;
        setTag("pin:"+item);
        describe();
        setOnClickListener(v->{
            PinnedRecipe.toggle(activity,item);
            activity.feedback();
            describe();
            // Only one recipe is followed: the others lose their pin.
            if(getParent()!=null&&getParent().getParent()!=null&&getParent().getParent().getParent() instanceof View grid)redraw(grid);
        });
    }
    private void describe(){
        setContentDescription(Texts.t(PinnedRecipe.item(activity)==item?"Recept levétele a képernyőről":"Recept kitűzése a képernyőre"));
    }
    private static void redraw(View view){
        view.invalidate();
        if(view instanceof android.view.ViewGroup group)for(int i=0;i<group.getChildCount();i++)redraw(group.getChildAt(i));
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int side=Math.round(28*getResources().getDisplayMetrics().density);
        setMeasuredDimension(side,side);
    }
    @Override protected void onDraw(Canvas canvas){
        float side=getWidth();
        HudArt.draw(canvas,"pin",side*.14f,0,side,side*.86f,PinnedRecipe.item(activity)==item?255:70);
    }
}
