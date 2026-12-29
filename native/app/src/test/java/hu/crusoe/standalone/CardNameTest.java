package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class,qualifiers="w360dp-h740dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CardNameTest {
    @Test public void noNameInTheSatchelIsTornInTheMiddleOfAWord(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        for(int id=0;id<activity.data.items.length;id++)activity.engine.inventory[id]=1;
        activity.inventory();
        View panels=activity.panels;
        panels.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1480,View.MeasureSpec.EXACTLY));
        panels.layout(0,0,720,1480);
        List<CardName> names=new ArrayList<>();
        collect(panels,names);
        assertTrue("cards: "+names.size(),names.size()>100);
        List<String> torn=new ArrayList<>();
        for(CardName name:names){
            Layout layout=name.getLayout();
            String text=name.getText().toString();
            for(int line=0;layout!=null&&line<layout.getLineCount()-1;line++){
                int end=layout.getLineEnd(line);
                char last=text.charAt(end-1);
                if(!Character.isWhitespace(last)&&last!=CardName.PARTING)torn.add(text);
            }
        }
        assertEquals("[]",torn.toString());
    }

    private static void collect(View view,List<CardName> into){
        if(view instanceof CardName words)into.add(words);
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),into);
    }
}
