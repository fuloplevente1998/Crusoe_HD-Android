package hu.crusoe.standalone;

import android.widget.LinearLayout;
import java.io.IOException;
import static hu.crusoe.standalone.IslandQuests.*;

final class IslandPanel {
    interface Operation {String perform(GameEngine.SaveCommit save)throws IOException;}
    static boolean available(GameEngine game){return game.islands.camp()||IslandGathering.available(game);}
    static void journal(GameActivity a,LinearLayout content){
        if(!a.engine.visit)a.sheetButton(content,TextsIsland.islands(),false).setOnClickListener(v->open(a));
    }
    static void action(GameActivity a,LinearLayout content,String title,Operation operation){
        a.sheetButton(content,title,true).setOnClickListener(v->{
            try{
                String message=operation.perform(()->a.saveCurrent(a.engine));
                a.panels.dismissAll();
                a.message(message);
            }catch(IOException failure){a.message(TextsIsland.failed());}
        });
    }
    static void line(GameActivity a,LinearLayout content,String title,String body){
        content.addView(a.label(title,18,0xffefcf94));
        content.addView(a.label(body,16,0xffffffff));
    }
    static void open(GameActivity a){
        IslandQuests q=a.engine.islands;
        LinearLayout content=a.list();
        for(IslandGathering site:IslandGathering.values()){
            if(!site.here(a.engine)&&site.next(a.engine)==0)continue;
            String name=TextsIsland.gatherTitle(site)+" · "+site.count+" "+Texts.t(a.data.items[site.item].name);
            line(a,content,name,site.status(a.engine));
            if(site.ready(a.engine))action(a,content,TextsIsland.gather(),save->site.gather(a.engine,save));
        }
        for(int i=0;i<6;i++){
            int id=i;
            String reward=" · +"+COUNTS[i]+" "+Texts.t(a.data.items[REWARDS[i]].name);
            line(a,content,TextsIsland.title(i)+reward,TextsIsland.status(q,i));
            if(q.camp()&&q.unlocked(i)&&(q.state[i]==0||q.state[i]==READY))
                action(a,content,q.state[i]==0?TextsIsland.accept():TextsIsland.finish(),save->q.interact(id,save));
        }
        a.panel(TextsIsland.islands(),content,true);
    }
}
