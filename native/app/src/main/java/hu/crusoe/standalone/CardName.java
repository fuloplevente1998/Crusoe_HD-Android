package hu.crusoe.standalone;

import android.content.Context;
import android.text.TextPaint;
import android.util.TypedValue;
import android.widget.TextView;

/** A name on a narrow card: its letters shrink until the longest word fits, so no word is torn apart. */
final class CardName extends TextView {
    /** A width of nothing: where a hyphenated name may break. */
    static final char PARTING=0x200B;
    private final float full;

    CardName(Context context,String text,int size,int color){
        super(context);
        // Android would rather tear the word than part it at its hyphen unless it is told it may.
        setText(text.replace("-","-"+PARTING));setTextSize(size);setTextColor(color);setTypeface(GamePanels.BODY);
        full=getTextSize();
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int room=MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight();
        if(MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED&&room>0){
            TextPaint paint=new TextPaint(getPaint());paint.setTextSize(full);
            float longest=0;
            for(String word:getText().toString().split("[\\s"+PARTING+"]+"))longest=Math.max(longest,paint.measureText(word));
            float wanted=longest>room?full*room/longest*.98f:full;
            if(Math.abs(wanted-getTextSize())>.5f)setTextSize(TypedValue.COMPLEX_UNIT_PX,wanted);
        }
        super.onMeasure(widthSpec,heightSpec);
    }
}
