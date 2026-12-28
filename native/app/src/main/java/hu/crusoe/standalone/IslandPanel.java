package hu.crusoe.standalone;

import android.widget.LinearLayout;
import java.io.IOException;
import static hu.crusoe.standalone.IslandQuests.*;

final class IslandPanel {
    interface Operation {String perform(GameEngine.SaveCommit save)throws IOException;}
    static boolean available(GameEngine game){return game.islands.camp()||IslandGathering.available(game)||KeeperStory.here(game);}
    static void journal(GameActivity a,LinearLayout content){
        if(!a.engine.visit)a.sheetButton(content,TextsIsland.islands(),false).setOnClickListener(v->open(a));
    }
    static void action(GameActivity a,LinearLayout content,String title,Operation operation){
        a.sheetButton(content,title,true).setOnClickListener(v->execute(a,operation));
    }
    static void execute(GameActivity a,Operation operation){
        try{
            String message=operation.perform(()->a.saveCurrent(a.engine));
            a.panels.dismissAll();
            a.message(message);
        }catch(IOException failure){a.message(TextsIsland.failed());}
    }
    static void line(GameActivity a,LinearLayout content,String title,String body){
        content.addView(a.label(title,18,0xffefcf94));
        content.addView(a.label(body,16,0xffffffff));
    }
    static void open(GameActivity a){
        IslandQuests q=a.engine.islands;
        LinearLayout content=a.list();
        if(a.engine.inFog()||KeeperStory.stage(a.engine)>0||KeeperStory.repaired(a.engine))keeper(a,content);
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

    private static void keeper(GameActivity a,LinearLayout content){
        GameEngine e=a.engine;
        int step=KeeperStory.stage(e);
        line(a,content,TextsIsland.keeper(),TextsIsland.keeperHint(e));
        if(step==KeeperStory.CAMP&&KeeperStory.here(e))
            line(a,content,TextsIsland.chapter(step),TextsIsland.survivors());
        if(KeeperStory.ready(e)){
            if(step==KeeperStory.CAMP){
                a.sheetButton(content,TextsIsland.chapter(step),true).setOnClickListener(v->
                    a.choice(TextsIsland.keeper(),TextsIsland.tea(),TextsIsland.inspect(KeeperStory.WATER),
                        ()->execute(a,save->KeeperStory.advance(e,KeeperStory.WATER,save)),()->{},
                        TextsIsland.inspect(KeeperStory.HARBOR),
                        ()->execute(a,save->KeeperStory.advance(e,KeeperStory.HARBOR,save))));
            }else action(a,content,TextsIsland.inspect(step),save->KeeperStory.advance(e,step+1,save));
        }
        if(step>KeeperStory.CAMP)line(a,content,TextsIsland.chapter(step),TextsIsland.entry(step));
        for(int i=Math.min(step,KeeperStory.CAMP);i>0;i--)
            line(a,content,TextsIsland.chapter(i-1),TextsIsland.entry(i));
    }
}
