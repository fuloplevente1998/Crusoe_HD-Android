package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AmountsTest {
    private GameActivity start(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        return activity;
    }
    private static void click(View root,String tag){((Button)root.findViewWithTag(tag)).performClick();}

    @Test public void theRowCountsUpToTheMostAndBack(){
        int[] chosen={0};
        LinearLayout row=Amounts.row(start(),4,n->chosen[0]=n);
        TextView count=row.findViewWithTag("amount:count");
        assertEquals(1,chosen[0]);
        click(row,"amount:more");
        assertEquals(2,chosen[0]);
        assertEquals("Darab: 2 / 4",count.getText().toString());
        click(row,"amount:max");
        assertEquals(4,chosen[0]);
        assertEquals(false,row.findViewWithTag("amount:more").isEnabled());
        click(row,"amount:fewer");
        assertEquals(3,chosen[0]);
    }

    @Test public void oneThingHasNoRow(){
        assertEquals(View.GONE,Amounts.row(start(),1,n->{}).getVisibility());
    }

    @Test public void severalAreEatenFromTheSatchelAtOnce(){
        GameActivity activity=start();
        GameEngine game=activity.engine;
        int food=-1;
        for(int id=0;id<game.data.items.length&&food<0;id++){
            int[] a=game.data.items[id].attributes;
            if(a[1]==0&&a[3]>0&&a[6]>=0)food=id;
        }
        game.inventory[food]=3;game.food=1;
        activity.inventory();
        View card=activity.panels.top().findViewWithTag("inventory:"+food);
        assertNotNull("The card of the food",card);
        card.performClick();
        GamePanels.Panel detail=activity.panels.top();
        click(detail,"amount:max");
        Button eat=find(detail,"Fogyasztás (×3)");
        assertNotNull(eat);
        eat.performClick();
        assertEquals(0,game.inventory[food]);
    }

    private static Button find(ViewGroup group,String text){
        for(int i=0;i<group.getChildCount();i++){
            View child=group.getChildAt(i);
            if(child instanceof Button&&text.contentEquals(((Button)child).getText()))return (Button)child;
            if(child instanceof ViewGroup){
                Button found=find((ViewGroup)child,text);
                if(found!=null)return found;
            }
        }
        return null;
    }
}
