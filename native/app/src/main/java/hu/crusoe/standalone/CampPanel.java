package hu.crusoe.standalone;

import android.app.Activity;
import android.graphics.Color;
import android.text.InputFilter;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.io.IOException;

/** The small windows of the camp: what his animals are called, and the story by the evening fire. */
final class CampPanel {
    private CampPanel(){}

    /** What the row of an animal is headed with, in the player's language. */
    static String title(GameEngine game,int animal){
        String name=game.life.name(animal),kind=animal==CampLife.PARROT?Texts.t("Zöld papagáj"):animal+". "+Texts.t("kecske");
        return name.isEmpty()?kind:kind+": "+name;
    }
    /** Below what it is about: gives the animal a name or another one. `after` shows the window anew. */
    static void nameButton(GameActivity activity,LinearLayout into,int animal,Runnable after){
        GameEngine game=activity.engine;
        if(!game.life.has(animal))return;
        Button button=activity.panels.button("",false);
        button.setText(title(game,animal)+" · "+Texts.t(game.life.name(animal).isEmpty()?"nevet adok":"átnevezem"));
        button.setTag("name:"+animal);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(button,position);
        button.setOnClickListener(v->rename(activity,animal,after));
    }
    private static void rename(GameActivity activity,int animal,Runnable after){
        GameEngine game=activity.engine;
        LinearLayout content=activity.list(),actions=activity.detailActions();
        content.addView(activity.label("Hogy hívják? Legfeljebb 16 betű. Üresen hagyva nem lesz neve.",15,GamePanels.IVORY));
        EditText input=new EditText(activity);
        input.setTag("name-input");
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_FLAG_NO_FULLSCREEN);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(CampLife.LONGEST)});
        input.setText(game.life.name(animal));
        input.setSelection(input.length());
        input.setTextSize(19);input.setTypeface(GamePanels.BODY);input.setTextColor(Paper.INK);
        input.setContentDescription(Texts.t("Név"));
        input.setPadding(activity.dp(12),activity.dp(10),activity.dp(12),activity.dp(10));
        input.setBackground(Paper.slip(activity.getResources().getDisplayMetrics().density,Paper.CARD,Paper.TAN,12));
        content.addView(input,new LinearLayout.LayoutParams(-1,-2));
        Runnable save=()->{
            try{game.life.rename(animal,input.getText().toString(),()->activity.saveCurrent(game));}
            catch(IOException e){activity.message("A műveletet nem sikerült menteni. Próbáld újra.");return;}
            if(activity.getSystemService(Activity.INPUT_METHOD_SERVICE) instanceof InputMethodManager keys)
                keys.hideSoftInputFromWindow(input.getWindowToken(),0);
            activity.panels.dismissAll();
            after.run();
        };
        activity.sheetButton(actions,"Mentés",true).setOnClickListener(v->save.run());
        input.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_DONE)return false;
            save.run();return true;
        });
        activity.detailPanel("Név",content,actions);
        input.requestFocus();
    }

    /** The story of tonight; Friday sits there too when he is near. */
    static void story(GameActivity activity){
        GameEngine game=activity.engine;
        boolean friday=game.life.withFriday();
        String told;
        try{told=game.life.tell(()->activity.saveCurrent(game));}
        catch(IOException e){game.say("A műveletet nem sikerült menteni. Próbáld újra.");return;}
        if(told.isEmpty())return;
        LinearLayout content;
        if(friday)content=FridayPanel.scene(activity,FridayPanel.FRIENDS,told);
        else{
            content=activity.list();
            content.addView(activity.label(told,17,GamePanels.IVORY));
        }
        content.setTag("fire-story");
        content.addView(activity.label("Holnap este új mese jön.",14,Color.LTGRAY));
        LinearLayout actions=activity.detailActions();
        activity.sheetButton(actions,"Rendben",true).setOnClickListener(v->activity.panels.dismissAll());
        activity.detailPanel("Mese a tűznél",content,actions);
        activity.gameView.invalidate();
    }
}
