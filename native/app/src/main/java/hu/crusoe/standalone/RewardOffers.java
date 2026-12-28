package hu.crusoe.standalone;

import java.io.IOException;
import java.util.function.BooleanSupplier;

/** One session's latest earned reward. Ad callbacks can grant at most one bonus per view. */
final class RewardOffers {
    private final GameActivity activity;
    private GameEngine owner;
    private int item, amount, remaining;
    private boolean busy;
    private long requestId, offerId;

    RewardOffers(GameActivity activity){this.activity=activity;}

    void earned(GameEngine game,int item,int amount,int views){
        if(!activity.ads.enabled()||amount<=0||game.visit)return;
        owner=game;
        this.item=item;
        this.amount=amount;
        remaining=views;
        offerId++;
    }

    boolean available(){
        return !busy&&currentOffer();
    }

    private boolean currentOffer(){
        return activity.ads.enabled()&&owner!=null&&owner==activity.engine&&remaining>0
            &&owner.canAddReward(item,amount);
    }

    void open(GameEngine.SaveCommit save){
        if(!available())return;
        GameEngine game=owner;
        int rewardItem=item,rewardAmount=amount;
        long offer=offerId;
        activity.choice("Jutalom bónusz","Egy jutalmazott reklám után még ugyanennyi tárgyat kapsz.",
            "Reklám megtekintése",()->request(()->offerId==offer&&currentOffer(),()->{
                try{
                    if(game.addRewardBonus(rewardItem,rewardAmount,save)){
                        remaining--;
                        activity.message("+ "+rewardAmount+" × "+game.data.items[rewardItem].name);
                    }
                }catch(IOException e){activity.message("A mentés nem sikerült. Ellenőrizd a szabad tárhelyet.");}
            }),()->{},null,null);
    }

    void request(BooleanSupplier eligible,Runnable grant){
        if(busy||!eligible.getAsBoolean())return;
        busy=true;
        long id=++requestId;
        boolean[] earned={false};
        activity.ads.request(activity,()->!activity.isDestroyed()&&activity.inForeground()&&eligible.getAsBoolean(),
            ()->{if(busy&&id==requestId)earned[0]=true;},()->{
                if(!busy||id!=requestId)return;
                busy=false;
                if(earned[0]&&!activity.isDestroyed()&&eligible.getAsBoolean()){
                    earned[0]=false;
                    grant.run();
                }
            });
    }
}
