package hu.crusoe.standalone;

import com.google.android.gms.ads.*;
import com.google.android.gms.ads.rewarded.*;
import com.google.android.ump.*;
import java.util.function.BooleanSupplier;

/** Requests rewarded ads only after an explicit player action and UMP clearance. */
class RestAds {
    boolean enabled(){return true;}
    boolean freeSkip(){return false;}
    void privacy(GameActivity activity){
        ConsentInformation consent=UserMessagingPlatform.getConsentInformation(activity);
        Runnable unavailable=()->{
            if(!activity.isDestroyed())activity.message("Jelenleg nincs elérhető adatvédelmi űrlap.");
        };
        consent.requestConsentInfoUpdate(activity,new ConsentRequestParameters.Builder().build(),()->{
            if(activity.isDestroyed()||!activity.inForeground())return;
            if(consent.getPrivacyOptionsRequirementStatus()==ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED){
                UserMessagingPlatform.showPrivacyOptionsForm(activity,error->{if(error!=null)unavailable.run();});
            }else{
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,error->{if(error!=null)unavailable.run();});
            }
        },error->unavailable.run());
    }
    void request(GameActivity activity,BooleanSupplier ready,Runnable reward,Runnable done){
        Runnable unavailable=()->{
            if(ready.getAsBoolean())activity.message("A reklám most nem érhető el.");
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
                    RewardedAd.load(activity,BuildConfig.REWARDED_AD_UNIT_ID,new AdRequest.Builder().build(),new RewardedAdLoadCallback(){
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
