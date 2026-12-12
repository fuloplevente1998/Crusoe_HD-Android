package hu.crusoe.standalone;

import com.google.android.gms.ads.*;
import com.google.android.gms.ads.rewarded.*;
import com.google.android.ump.*;
import java.util.function.BooleanSupplier;

/** Google sample IDs only. Never request an ad before an explicit player action. */
class RestAds {
    private static final String DEMO_UNIT="ca-app-pub-3940256099942544/5224354917";
    boolean enabled(){return true;}
    // Sample ad IDs only: this is a test build, so the long rest can be
    // skipped as if the ad had been watched. A live-ads variant with real
    // ad units must return false here.
    boolean freeSkip(){return true;}
    void privacy(GameActivity activity){
        UserMessagingPlatform.showPrivacyOptionsForm(activity,error->{
            if(error!=null&&!activity.isDestroyed())activity.message("Jelenleg nincs elérhető adatvédelmi űrlap.");
        });
    }
    void request(GameActivity activity,BooleanSupplier ready,Runnable reward,Runnable done){
        Runnable unavailable=()->{
            if(ready.getAsBoolean())activity.message("A reklám most nem érhető el. A pihenés folytatódik.");
            done.run();
        };
        ConsentInformation consent=UserMessagingPlatform.getConsentInformation(activity);
        consent.requestConsentInfoUpdate(activity,new ConsentRequestParameters.Builder().build(),()->{
            if(!ready.getAsBoolean()){done.run();return;}
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,error->{
                if(error!=null||!consent.canRequestAds()){unavailable.run();return;}
                if(!ready.getAsBoolean()){done.run();return;}
                MobileAds.initialize(activity.getApplicationContext(),status->activity.runOnUiThread(()->{
                    if(!ready.getAsBoolean()){done.run();return;}
                    RewardedAd.load(activity,DEMO_UNIT,new AdRequest.Builder().build(),new RewardedAdLoadCallback(){
                        @Override public void onAdFailedToLoad(LoadAdError error){unavailable.run();}
                        @Override public void onAdLoaded(RewardedAd ad){
                            if(!ready.getAsBoolean()){done.run();return;}
                            ad.setFullScreenContentCallback(new FullScreenContentCallback(){
                                @Override public void onAdDismissedFullScreenContent(){done.run();}
                                @Override public void onAdFailedToShowFullScreenContent(AdError error){unavailable.run();}
                            });
                            ad.show(activity,item->reward.run());
                        }
                    });
                }));
            });
        },error->unavailable.run());
    }
}
