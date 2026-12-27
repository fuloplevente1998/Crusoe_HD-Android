package hu.crusoe.standalone;

import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import java.io.IOException;
import java.net.*;
import java.text.DateFormat;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class DrivePanel {
    static final int CONSENT=4072;
    static final String UPLOAD="upload", RESTORE="restore";
    private static final String NO_FOLDER="A játék nem kapott engedélyt a Drive-hoz. Próbáld újra, és a Google ablakában pipáld be a Google Drive melletti négyzetet is.";
    private static final String UNKNOWN_APP="A Google nem ismeri fel a játéknak ezt a telepítését, ezért nem enged belépni. Ezt a fejlesztő tudja beállítani, a te fiókoddal nincs gond.";
    private static final String STOPPED="A bejelentkezés félbeszakadt, ezért mentés nem készült. Ha kiválasztottad a fiókodat, és utána záródott be az ablak, akkor a Google utasította el a játékot, nem te hibáztál.";
    private final GameActivity a;
    private final SharedPreferences p;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private GamePanels.Panel progress;

    DrivePanel(GameActivity activity){
        a=activity;
        p=DriveBackupJob.prefs(a);
    }

    private String date(long time){
        return DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(time));
    }

    /** Back to the settings, where the Drive card shows the new state. */
    void show(){a.settings(SettingsPanel.SAVES);}

    void build(SettingsPanel settings,LinearLayout card){
        if(!p.contains("session")){
            card.addView(settings.text("Automatikus mentés a Google Drive rejtett alkalmazásmappájába. "
                +"Minden telepítés külön másolatot kap. A visszaállítás kézi.",14,SettingsPanel.SOFT));
            settings.row(card,settings.action("Bejelentkezés és automatikus mentés",true,true,()->{settings.close();authorize(UPLOAD);}));
            return;
        }
        boolean failed=p.getBoolean("failed",false);
        card.addView(settings.text(p.getString("email",""),15,GamePanels.IVORY));
        card.addView(settings.status(failed
            ?"A mentés sikertelen. Ellenőrizd a hálózatot és az engedélyt."
            :p.contains("last")?"Utolsó feltöltés: "+date(p.getLong("last",0)):"Még nincs sikeres feltöltés.",
            failed?0xffe88d7c:p.contains("last")?0xff93bd80:0xff7d938a));
        settings.row(card,settings.action("Feltöltés most",true,a.hasSave(),()->{
                settings.close();
                authorize(UPLOAD);
            }),
            settings.action("Visszaállítás",false,true,()->{settings.close();authorize(RESTORE);}));
        settings.row(card,settings.action("Fiók leválasztása",false,true,()->{
            settings.close();
            a.choice("Fiók leválasztása","Az automatikus mentés leáll. A helyi és a Drive-on tárolt mentések megmaradnak.",
                "Leválasztás",()->{DriveBackupJob.unlink(a);show();},this::show,null,null);
        }));
    }

    /**
     * Asks Google for the permission. What it is for is written down, because Android may
     * end the game while Google's own window is open; the answer then reaches a new activity.
     */
    private void authorize(String step){
        p.edit().putString("step",step).apply();
        progress=a.progress("Google-fiók ellenőrzése…");
        try{
            Identity.getAuthorizationClient(a).authorize(DriveBackupJob.request(p.getString("email","")))
                .addOnCompleteListener(task->{
                    if(!active())return;
                    try{
                        AuthorizationResult result=task.getResult();
                        if(result.hasResolution()){
                            a.startIntentSenderForResult(result.getPendingIntent().getIntentSender(),CONSENT,null,0,0,0);
                        }else authorized(result);
                    }catch(Exception e){failure(e);}
                });
        }catch(RuntimeException e){failure(e);}
    }

    void result(int code,Intent data){
        if(a.isFinishing()||a.isDestroyed())return;
        if(!active())progress=a.progress("Google-fiók ellenőrzése…");
        if(data==null){failure(null);return;}
        // Google also explains a refusal in the data of a cancelled window.
        try{authorized(Identity.getAuthorizationClient(a).getAuthorizationResultFromIntent(data));}
        catch(Exception e){failure(e);}
    }

    private void authorized(AuthorizationResult auth)throws Exception{
        if(!auth.getGrantedScopes().contains(DriveBackupJob.FOLDER)){
            finished("A mentés nem sikerült",NO_FOLDER);
            return;
        }
        signedIn(new DriveStore(auth.getAccessToken()));
    }

    void signedIn(DriveStore store){
        if(!active())progress=a.progress("Google-fiók ellenőrzése…");
        boolean linking=!p.contains("session");
        String expected=p.getString("sub",""),step=p.getString("step",RESTORE);
        run(worker,()->new Listing(store.profile(expected),store.copies()),listing->{
            if(linking){
                a.choice("Automatikus mentés",listing.user().email()+"\nIde kerüljenek a játékmentéseid?",
                    "Engedélyezés",()->{
                        DriveBackupJob.link(a,listing.user());
                        upload(store,listing);
                    },()->finished("Nincs bekapcsolva","A Drive-mentést nem kapcsoltad be. A játékod továbbra is a telefonon van."),null,null);
            }else if(step.equals(UPLOAD))upload(store,listing);
            else copies(store,listing.copies());
        });
    }

    /** Sends the save while he watches, and says what became of it. */
    private void upload(DriveStore store,Listing listing){
        boolean others=!listing.copies().isEmpty();
        Runnable older=()->copies(store,listing.copies());
        if(!a.hasSave()){
            finished("Bejelentkezve",listing.user().email()+"\nMég nincs feltölteni való mentés. Az első alvás után magától felkerül a Drive-ra.",others?older:null);
            return;
        }
        progress=a.progress("Mentés feltöltése a Drive-ra…");
        String session=p.getString("session","");
        run(DriveBackupJob.uploads,()->{
            if(!DriveBackupJob.upload(a.getApplicationContext(),store,session))throw new IOException("Nothing sent");
            DriveBackupJob.report(a,true);
            return true;
        },sent->finished("A mentés sikerült",listing.user().email()+"\nA játékod a Google Drive-on van. Feltöltve: "+date(p.getLong("last",0))
            +"\nInnentől minden alvás után magától frissül.",others?older:null));
    }

    private record Listing(DriveStore.Profile user,List<DriveStore.Copy> copies){}

    private void copies(DriveStore store,List<DriveStore.Copy> copies){
        if(copies.isEmpty()){finished("Drive-mentések","Még nincs mentés a Drive-on.");return;}
        LinearLayout list=a.list();
        GamePanels.Panel panel=a.panels.show("Drive-mentések",list,false,this::show);
        for(DriveStore.Copy copy:copies){
            String name=copy.name().equals(DriveStore.PREFIX+p.getString("slot",""))?"Aktuális":"Másik mentés";
            String time=date(Instant.parse(copy.modified()).toEpochMilli());
            a.settingButton(list,name+" · "+time,()->{
                panel.dismiss();
                progress=a.progress("Mentés ellenőrzése…");
                run(worker,()->store.download(copy,a.data),save->confirm(save,time));
            });
        }
    }

    private void confirm(SaveBackup.Snapshot save,String time){
        a.choice("Mentés visszaállítása","A Drive-mentés ("+time+") felülírja a helyi játékállást és az utolsó élő mentést.",
            "Visszaállítás",()->{
                try{
                    a.useSaveDirectory(SaveBackup.restore(a.getFilesDir(),save,a.data));
                    a.gameView.invalidate();
                }catch(Exception e){finished("Mentés visszaállítása","A visszaállítás sikertelen.");return;}
                finished("Mentés visszaállítása","A Drive-mentést visszaállítottam.");
            },this::show,null,null);
    }

    private boolean active(){return !a.isFinishing()&&!a.isDestroyed()&&progress!=null&&progress.isShowing();}
    /** Every attempt ends here: a window that stays until he has read it. */
    private void finished(String title,String text){finished(title,text,null);}
    private void finished(String title,String text,Runnable older){
        if(progress!=null&&progress.isShowing())progress.dismiss();
        LinearLayout content=a.list();
        content.addView(a.label(text,16,GamePanels.IVORY));
        GamePanels.Panel panel=a.panels.show(title,content,false,this::show);
        a.settingButton(content,"Rendben",()->{panel.dismiss();show();});
        if(older!=null)a.settingButton(content,"Korábbi mentések megnyitása",()->{panel.dismiss();older.run();});
    }

    private void failure(Exception e){
        if(!active())return;
        if(e instanceof ExecutionException&&e.getCause() instanceof Exception cause)e=cause;
        if(p.contains("session")&&p.getString("step","").equals(UPLOAD)){
            DriveBackupJob.report(a,false);
            if(offline(e))DriveBackupJob.schedule(a,false);
        }
        finished(p.getString("step","").equals(RESTORE)?"A Drive nem érhető el":"A mentés nem sikerült",reason(e));
    }
    private static boolean offline(Exception e){
        return e instanceof ApiException api?api.getStatusCode()==CommonStatusCodes.NETWORK_ERROR||api.getStatusCode()==CommonStatusCodes.TIMEOUT
            :e instanceof UnknownHostException||e instanceof SocketException||e instanceof SocketTimeoutException;
    }
    /** What went wrong, in words he can act on; the number helps whoever has to look into it. */
    static String reason(Exception e){
        if(e==null)return STOPPED;
        if(offline(e))return "Nincs internetkapcsolat, vagy a Google most nem válaszol. A játékod a telefonon megvan, próbáld újra később.";
        if(e instanceof ApiException api){
            int code=api.getStatusCode();
            return (code==CommonStatusCodes.DEVELOPER_ERROR?UNKNOWN_APP:code==CommonStatusCodes.CANCELED?STOPPED
                :"A Google nem engedélyezte a bejelentkezést.")+"\nHibakód: "+code;
        }
        if(e instanceof DriveStore.WrongAccount)return "Ez másik Google-fiók, mint amelyikhez a mentés tartozik. Válaszd az eredetit, vagy előbb válaszd le a fiókot.";
        if(e instanceof DriveStore.Refused refused){
            boolean off=refused.detail.contains("accessNotConfigured")||refused.detail.contains("SERVICE_DISABLED");
            return (off?"A játék Google-projektjében nincs bekapcsolva a Google Drive API."
                :refused.detail.contains("storageQuotaExceeded")?"Megtelt a Google-tárhelyed."
                :refused.status==401||refused.status==403?NO_FOLDER:"A Google Drive most nem fogadta a kérést. Próbáld újra később.")+"\nHibakód: "+refused.status;
        }
        return "A mentést nem sikerült feldolgozni. A telefonon lévő játékod nem változott.";
    }

    private <T> void run(ExecutorService on,Callable<T> work,Consumer<T> success){
        on.execute(()->{
            try{
                T result=work.call();
                a.runOnUiThread(()->{
                    if(!active())return;
                    progress.dismiss();
                    success.accept(result);
                });
            }catch(Exception e){a.runOnUiThread(()->failure(e));}
        });
    }

    void close(){worker.shutdownNow();}
}
