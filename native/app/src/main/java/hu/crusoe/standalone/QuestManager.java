package hu.crusoe.standalone;

import java.util.Arrays;

/**
 * Quest state on top of the existing journal/story system. Pure logic:
 * the engine feeds events, this class tracks activation (prerequisite
 * quest completed), progress, completion and one-time reward claims.
 * State is three small int arrays so the save block stays compact and
 * old saves simply start from defaults.
 */
final class QuestManager {
    static final int EV_PICKUP=1, EV_CRAFT=2, EV_EAT=3, EV_REST=4, EV_SAIL=5,
        EV_COVE=6, EV_REEF=7, EV_STORY=8, EV_MINIGAME=9, EV_DAILY=10,
        EV_FOG=11, EV_ENDGAME=12;

    /** What just happened, for the ears only: never saved, dropped when a step is undone. */
    record Heard(int event,int item) {}
    static final int HEARD_DONE=100;
    final java.util.ArrayDeque<Heard> heard=new java.util.ArrayDeque<>();
    private void hear(int event,int item){
        if(heard.size()<8)heard.add(new Heard(event,item));
    }

    private final int[] progress=new int[QuestCatalog.DEFS.length];
    private final boolean[] done=new boolean[QuestCatalog.DEFS.length];
    private final boolean[] claimed=new boolean[QuestCatalog.DEFS.length];

    record Snapshot(int[] progress,boolean[] done,boolean[] claimed) {}
    Snapshot snapshot(){return new Snapshot(progress.clone(),done.clone(),claimed.clone());}
    void restore(Snapshot s){
        heard.clear();
        System.arraycopy(s.progress(),0,progress,0,progress.length);
        System.arraycopy(s.done(),0,done,0,done.length);
        System.arraycopy(s.claimed(),0,claimed,0,claimed.length);
    }
    boolean isDefault(){
        for(int p:progress)if(p!=0)return false;
        for(boolean b:done)if(b)return false;
        for(boolean b:claimed)if(b)return false;
        return true;
    }
    boolean active(int i){
        if(done[i])return false;
        String pre=QuestCatalog.DEFS[i].prereq();
        if(pre.isEmpty())return true;
        int p=QuestCatalog.indexOf(pre);
        return p>=0&&done[p];
    }
    boolean visible(int i){
        // Secret quests stay hidden until completed or actively progressing.
        return !"secret".equals(QuestCatalog.DEFS[i].kind())||done[i]||progress[i]>0;
    }
    int progress(int i){return progress[i];}
    boolean done(int i){return done[i];}
    boolean claimed(int i){return claimed[i];}
    int completedCount(){int n=0;for(boolean b:done)if(b)n++;return n;}

    /** Feed one gameplay event; returns how many quests just completed. */
    int record(int event,int item){
        int completed=0;
        hear(event,item);
        for(int i=0;i<QuestCatalog.DEFS.length;i++){
            QuestCatalog.Def d=QuestCatalog.DEFS[i];
            if(done[i]||d.event()!=event||!active(i))continue;
            if(d.item()>=0&&d.item()!=item)continue;
            if(++progress[i]>=d.target()){progress[i]=d.target();done[i]=true;completed++;}
        }
        if(completed>0)hear(HEARD_DONE,-1);
        return completed;
    }
    /** Story flags can already be set in an old save: sync without rewards lost. */
    void syncStory(int storyFlags){
        for(int i=0;i<QuestCatalog.DEFS.length;i++){
            QuestCatalog.Def d=QuestCatalog.DEFS[i];
            if(d.event()==EV_STORY&&(storyFlags&d.item())!=0&&active(i)){
                progress[i]=d.target();done[i]=true;
            }
        }
    }
    boolean canClaim(int i){return done[i]&&!claimed[i];}
    /** Mark claimed; engine grants the reward item and rolls back on save failure. */
    void markClaimed(int i){claimed[i]=true;}

    // Save block: count, then per non-default quest: index, progress, flags.
    int[] encode(){
        int n=0;
        for(int i=0;i<progress.length;i++)if(progress[i]>0||done[i]||claimed[i])n++;
        int[] out=new int[1+n*3];out[0]=n;int k=1;
        for(int i=0;i<progress.length;i++)if(progress[i]>0||done[i]||claimed[i]){
            out[k++]=i;out[k++]=progress[i];
            out[k++]=(done[i]?1:0)|(claimed[i]?2:0);
        }
        return out;
    }
    /** Strict validation; throws on anything the encoder would not write. */
    void decode(int[] data){
        Arrays.fill(progress,0);Arrays.fill(done,false);Arrays.fill(claimed,false);
        if(data.length<1)throw new IllegalArgumentException("quest block");
        int n=data[0];
        if(n<0||data.length!=1+n*3)throw new IllegalArgumentException("quest block size");
        int previous=-1;
        for(int k=0;k<n;k++){
            int i=data[1+k*3],p=data[2+k*3],flags=data[3+k*3];
            if(i<=previous||i>=progress.length)throw new IllegalArgumentException("quest index");
            previous=i;
            if(p<0||p>QuestCatalog.DEFS[i].target())throw new IllegalArgumentException("quest progress");
            if(flags<0||flags>3)throw new IllegalArgumentException("quest flags");
            boolean d=(flags&1)!=0,c=(flags&2)!=0;
            if(c&&!d)throw new IllegalArgumentException("claimed before done");
            if(d&&p<QuestCatalog.DEFS[i].target())throw new IllegalArgumentException("done before target");
            progress[i]=p;done[i]=d;claimed[i]=c;
        }
    }
}
