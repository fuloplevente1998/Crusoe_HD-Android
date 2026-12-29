package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * Two things on the game screen beside the usual ones: the slip of the recipe he follows,
 * and a button to eat with when he is hungry or thirsty.
 */
final class HudExtras {
    /** Below this he is offered the button. */
    static final float HUNGRY=35;
    private static final float ROUND=30;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF slip=new RectF(), eat=new RectF();
    private String line;
    private int pinned=-1, meal=-1;
    private float looked=-1;

    /** What the two show, asked twice a second: not a thing for every picture. */
    void look(GameActivity activity,float seconds){
        int now=PinnedRecipe.item(activity);
        if(now==pinned&&looked>=0&&Math.abs(seconds-looked)<.5f)return;
        pinned=now;looked=seconds;
        line=PinnedRecipe.line(activity);
        GameEngine game=activity.engine;
        meal=game.food<HUNGRY||game.water<HUNGRY?BagGroups.bestMeal(game):-1;
    }
    /** What he would eat now, or -1 while he is not hungry. */
    int meal(){return meal;}
    /** He has just eaten: look again at once. */
    void forget(){looked=-1;}

    void clear(){slip.setEmpty();eat.setEmpty();}

    boolean hit(float x,float y){return slip.contains(x,y)||eat.contains(x,y);}

    /** The pinned recipe under `top`, shrunk into `most`; returns the height it took. */
    float slip(Canvas c,float left,float top,float most){
        slip.setEmpty();
        if(line==null)return 0;
        pen.setTypeface(GamePanels.BODY);pen.setTextSize(17);
        float size=Math.min(17,17*(most-24)/pen.measureText(line));
        pen.setTextSize(size);
        slip.set(left,top,left+pen.measureText(line)+24,top+32);
        fill(c,slip,9,Paper.CARD,Paper.TAN);
        pen.setStyle(Paint.Style.FILL);pen.setColor(Paper.INK);
        c.drawText(line,left+12,top+16+size*.36f,pen);
        return 38;
    }

    /** The button with the picture of what he would eat. */
    void eat(Canvas c,ItemArt art,float x,float y){
        eat.setEmpty();
        if(meal<0)return;
        eat.set(x-ROUND-6,y-ROUND-6,x+ROUND+6,y+ROUND+6);
        pen.setStyle(Paint.Style.FILL);pen.setColor(0x55061215);c.drawCircle(x,y+4,ROUND+1,pen);
        HudArt.draw(c,"button",x-ROUND-2,y-ROUND-2,x+ROUND+2,y+ROUND+2,255);
        art.draw(c,meal,x,y+ROUND*.55f,ROUND*1.3f,ROUND*1.3f);
    }

    private void fill(Canvas c,RectF box,float round,int ground,int edge){
        pen.setStyle(Paint.Style.FILL);pen.setColor(ground);c.drawRoundRect(box,round,round,pen);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.6f);pen.setColor(edge);c.drawRoundRect(box,round,round,pen);
    }
}
