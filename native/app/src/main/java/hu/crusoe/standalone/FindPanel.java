package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;

/** The window of a find (a chamber of a cave, a stash, the chest), and the page of the treasure map in the journal. */
final class FindPanel {
    private FindPanel(){}

    /** In a cave he walks in the find is a line on the screen; only a piece of the map has its window. */
    static void inCave(GameActivity activity){
        GameEngine game=activity.engine;
        String hold=game.finds.cave.hold();
        if(!hold.isEmpty()){game.say(hold);return;}
        try {
            Discoveries.Find find=game.finds.search(()->activity.saveCurrent(game));
            if(find.piece())show(activity,find,false);
            else game.say(find.anything()?Texts.t(find.text())+" "+game.finds.list(find.items()):find.text());
        }catch(IOException e){
            game.say("A műveletet nem sikerült menteni. Próbáld újra.");
        }
        activity.gameView.invalidate();
    }
    /** Searches where he stands and shows what came of it. */
    static void search(GameActivity activity){
        GameEngine game=activity.engine;
        Discoveries.Find find;
        try {
            find=game.finds.search(()->activity.saveCurrent(game));
        }catch(IOException e){
            game.say("A műveletet nem sikerült menteni. Próbáld újra.");
            return;
        }
        show(activity,find,true);
    }
    /** `on`: whether he can go on from here into the next chamber. */
    private static void show(GameActivity activity,Discoveries.Find find,boolean on){
        GameEngine game=activity.engine;
        LinearLayout content=activity.list(),actions=activity.list();
        actions.setPadding(activity.dp(14),0,activity.dp(14),activity.dp(10));
        DiscoveryArt art=activity.gameView.finds;
        if(find.piece())content.addView(find.map()==2?treasureMap(activity,art,game.finds.drawn2(),"Második kincsestérkép",game.finds.pieceCount2(),Discoveries.MAP2_PIECES):firstMap(activity,art));
        else {
            int kind=find.kind()==Discoveries.NOTHING?Discoveries.STASH:find.kind();
            // What he finds in a cave and under the cross has a painting of its own.
            boolean painting=find.anything()&&(kind==Discoveries.CAVE||kind==Discoveries.CROSS);
            content.addView(new Picture(activity,painting?150:112){
                @Override void paint(Canvas c,float width,float height){
                    if(painting){
                        float wide=Math.min(width,height*2.2f);
                        c.save();c.translate((width-wide)/2,0);Painted.scene(c,kind==Discoveries.CAVE?"cave":"treasure",wide,height);c.restore();
                    }else art.draw(c,kind,kind!=Discoveries.CAVE&&find.anything(),width/2,height,height);
                }
            });
        }
        if(find.kind()==Discoveries.CAVE)content.addView(centred(activity.label(depth(find.depth()),15,0xff9ddbdd)));
        content.addView(centred(activity.label(find.text(),16,GamePanels.IVORY)));
        if(find.items().length>0)content.addView(items(activity,find.items()));
        if(find.piece()&&find.map()==2)content.addView(centred(activity.label(game.finds.mapComplete2()
            ?"Összeállt a második kincsestérkép! A kereszt mutatja, hol áss."
            :"Új térképdarab: "+game.finds.pieceCount2()+"/"+Discoveries.MAP2_PIECES,16,0xffefcf94)));
        else if(find.piece())content.addView(centred(activity.label(game.finds.mapComplete()
            ?"Összeállt a kincsestérkép! A kereszt a térképen mutatja, hol áss."
            :"Térképdarab: "+game.finds.pieceCount()+"/"+Discoveries.PIECES,16,0xffefcf94)));
        boolean further=on&&find.kind()==Discoveries.CAVE&&find.anything()&&find.depth()<Discoveries.DEPTH;
        if(further)button(activity,actions,"Tovább a mélybe",true).setOnClickListener(v->{activity.panels.dismissAll();search(activity);});
        button(activity,actions,on&&find.kind()==Discoveries.CAVE&&find.anything()?"Vissza a napfényre":"Rendben",!further)
            .setOnClickListener(v->activity.panels.dismissAll());
        game.stop();
        activity.gameView.resetInput();
        activity.panels.show(find.title(),content,actions,true,()->{});
        activity.gameView.invalidate();
    }
    /** "● ● ○": how deep he is. */
    private static String depth(int depth){return "●  ".repeat(depth)+"○  ".repeat(Discoveries.DEPTH-depth).trim();}

    /** The part of the journal about the places of the island. */
    static void journal(GameActivity activity,LinearLayout content){
        Discoveries finds=activity.engine.finds;
        content.addView(activity.label("Kincsestérkép · "+finds.pieceCount()+"/"+Discoveries.PIECES+" darab",18,0xffefcf94));
        content.addView(firstMap(activity,activity.gameView.finds));
        content.addView(activity.label("Barlangok: "+finds.cavesDone()+"/"+Discoveries.CAVES
            +" · Rejtekhelyek: "+finds.stashesDone()+"/"+Discoveries.STASHES,15,GamePanels.IVORY));
        String hint=finds.nextHint();
        content.addView(activity.label(finds.dug()?"Megtaláltad a kapitány kincsét!"
            :finds.mapComplete()?"Összeállt a kincsestérkép! A kereszt a térképen mutatja, hol áss."
            :"A sziget barlangjai és kőrakásai egy régi térkép darabjait rejtik. A barlangokba lámpás vagy fáklya kell.",14,Color.LTGRAY));
        if(finds.hunting2()){
            content.addView(activity.label(Texts.t("Második kincsestérkép")+" · "+finds.pieceCount2()+"/"+Discoveries.MAP2_PIECES,18,0xffefcf94));
            content.addView(treasureMap(activity,activity.gameView.finds,finds.drawn2(),"Második kincsestérkép",finds.pieceCount2(),Discoveries.MAP2_PIECES));
            content.addView(activity.label(finds.dug2()?"Megtaláltad a második kincset!":finds.mapComplete2()?"Összeállt a második kincsestérkép! A kereszt mutatja, hol áss."
                :"Három darabja van: egy kőrakás alatt, a legkeletibb barlang mélyén az első kincs után, és egy palackban.",14,Color.LTGRAY));
        }
        if(!hint.isEmpty())content.addView(activity.label(Texts.t("A következő nyom: ")+hint+".",15,0xff9ddbdd));
        if(finds.marked().length>0&&activity.engine.inIsland()){
            Button map=button(activity,content,"Felfedezések a térképen",false);
            map.setOnClickListener(v->{activity.gameView.openMap(-1);activity.panels.dismissAll();});
        }
    }

    private static View firstMap(GameActivity activity,DiscoveryArt art){
        Discoveries finds=activity.engine.finds;
        return treasureMap(activity,art,finds.pieces(),"Kincsestérkép",finds.pieceCount(),Discoveries.PIECES);
    }
    private static View treasureMap(GameActivity activity,DiscoveryArt art,int pieces,String name,int have,int all){
        View map=new Picture(activity,132){
            @Override void paint(Canvas c,float width,float height){
                float wide=Math.min(width,height*1.8f);
                art.treasureMap(c,(width-wide)/2,0,wide,height,pieces);
            }
        };
        map.setContentDescription(Texts.t(name+" · "+have+"/"+all+" darab"));
        return map;
    }
    private static View items(GameActivity activity,int[] items){
        LinearLayout row=new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_HORIZONTAL);
        for(int i=0;i<items.length;i+=2){
            LinearLayout cell=new LinearLayout(activity);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView icon=new ImageView(activity);
            icon.setImageDrawable(activity.gameView.itemArt.icon(items[i]));
            cell.addView(icon,new LinearLayout.LayoutParams(activity.dp(52),activity.dp(52)));
            cell.addView(centred(activity.label("+"+items[i+1]+" "+activity.data.items[items[i]].name,14,0xffefcf94)));
            row.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
        }
        return row;
    }
    private static TextView centred(TextView view){view.setGravity(Gravity.CENTER_HORIZONTAL);return view;}
    private static Button button(GameActivity activity,LinearLayout into,String title,boolean primary){
        Button button=activity.panels.button(title,primary);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=activity.dp(6);
        into.addView(button,position);
        return button;
    }

    private abstract static class Picture extends View {
        private final int high;
        Picture(GameActivity activity,int high){super(activity);this.high=activity.dp(high);}
        abstract void paint(Canvas c,float width,float height);
        @Override protected void onMeasure(int width,int height){setMeasuredDimension(MeasureSpec.getSize(width),high);}
        @Override protected void onDraw(Canvas c){paint(c,getWidth(),getHeight());}
    }
}
