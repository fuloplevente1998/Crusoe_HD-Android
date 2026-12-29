package hu.crusoe.standalone;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/**
 * The card of a thing: its picture, its name and a line about it. That line may sit in a corner as a
 * badge instead, and a recipe has its pin in the other; neither makes the card any taller.
 */
final class ItemCard extends LinearLayout {
    private View badge, pin;
    private boolean badgeLeft;

    ItemCard(Context context){super(context);setOrientation(VERTICAL);setChildrenDrawingOrderEnabled(true);}

    /** The badge lies on the picture, so it is drawn after everything else. */
    @Override protected int getChildDrawingOrder(int count,int drawn){
        int top=badge==null?-1:indexOfChild(badge);
        if(top<0)return drawn;
        return drawn==count-1?top:drawn<top?drawn:drawn+1;
    }

    /** The line about the thing, already a child of the card, goes to a top corner. */
    void corner(View line,boolean left){badge=line;badgeLeft=left;requestLayout();}
    /** A small mark of its own in the top right corner. */
    void pin(View mark){pin=mark;addView(mark);}

    /** The badge and the pin take their own size and no room of the card's. */
    @Override protected void measureChildWithMargins(View child,int widthSpec,int widthUsed,int heightSpec,int heightUsed){
        if(child==badge||child==pin){
            int free=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);
            child.measure(free,free);
        }else super.measureChildWithMargins(child,widthSpec,widthUsed,heightSpec,heightUsed);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        super.onMeasure(widthSpec,heightSpec);
        if(badge==null&&pin==null||MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY)return;
        int high=getPaddingTop()+getPaddingBottom();
        for(int i=0;i<getChildCount();i++){
            View child=getChildAt(i);
            if(child==badge||child==pin||child.getVisibility()==GONE)continue;
            LayoutParams room=(LayoutParams)child.getLayoutParams();
            high+=child.getMeasuredHeight()+room.topMargin+room.bottomMargin;
        }
        setMeasuredDimension(getMeasuredWidth(),Math.max(high,getSuggestedMinimumHeight()));
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        int edge=Math.round(2*getResources().getDisplayMetrics().density),width=right-left;
        if(badge!=null){
            int wide=badge.getMeasuredWidth(),x=badgeLeft?edge:width-edge-wide;
            badge.layout(x,edge,x+wide,edge+badge.getMeasuredHeight());
        }
        if(pin!=null)pin.layout(width-pin.getMeasuredWidth(),0,width,pin.getMeasuredHeight());
    }
}
