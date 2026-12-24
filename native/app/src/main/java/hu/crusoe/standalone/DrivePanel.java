package hu.crusoe.standalone;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import com.google.android.gms.auth.api.identity.*;
import java.text.DateFormat;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class DrivePanel {
    static final int CONSENT=4072;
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
            settings.row(card,settings.action("Bejelentkezés és automatikus mentés",true,true,()->{settings.close();authorize();}));
            return;
        }
        boolean failed=p.getBoolean("failed",false);
        card.addView(settings.text(p.getString("email",""),15,GamePanels.IVORY));
        card.addView(settings.status(failed
            ?"A mentés sikertelen. Ellenőrizd a hálózatot és az engedélyt."
            :p.contains("last")?"Utolsó feltöltés: "+date(p.getLong("last",0)):"Még nincs sikeres feltöltés.",
            failed?0xffe88d7c:p.contains("last")?0xff93bd80:0xff7d938a));
        settings.row(card,settings.action("Feltöltés most",true,a.hasSave(),()->{
                DriveBackupJob.schedule(a,true);
                a.message("Mentés ütemezve. A feltöltéshez internet szükséges.");
            }),
            settings.action("Visszaállítás",false,true,()->{settings.close();authorize();}));
        settings.row(card,settings.action("Fiók leválasztása",false,true,()->{
            settings.close();
            a.choice("Fiók leválasztása","Az automatikus mentés leáll. A helyi és a Drive-on tárolt mentések megmaradnak.",
                "Leválasztás",()->{DriveBackupJob.unlink(a);show();},this::show,null,null);
        }));
    }

    private void authorize(){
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
                    }catch(Exception e){failure();}
                });
        }catch(RuntimeException e){failure();}
    }

    void result(int code,Intent data){
        if(!active())return;
        if(code!=Activity.RESULT_OK||data==null){progress.dismiss();show();return;}
        try{authorized(Identity.getAuthorizationClient(a).getAuthorizationResultFromIntent(data));}
        catch(Exception e){failure();}
    }

    private void authorized(AuthorizationResult auth)throws Exception{
        DriveStore store=new DriveStore(auth.getAccessToken());
        boolean linking=!p.contains("session");
        String expected=p.getString("sub","");
        run(()->new Listing(store.profile(expected),store.copies()),listing->{
            if(linking){
                a.choice("Automatikus mentés",listing.user().email()+"\nIde kerüljenek a játékmentéseid?",
                    "Engedélyezés",()->{
                        DriveBackupJob.link(a,listing.user());
                        if(a.hasSave())DriveBackupJob.schedule(a,true);
                        copies(store,listing.copies());
                    },this::show,null,null);
            }else copies(store,listing.copies());
        });
    }

    private record Listing(DriveStore.Profile user,List<DriveStore.Copy> copies){}

    private void copies(DriveStore store,List<DriveStore.Copy> copies){
        if(copies.isEmpty()){show();a.message("Még nincs mentés a Drive-on.");return;}
        LinearLayout list=a.list();
        GamePanels.Panel panel=a.panels.show("Drive-mentések",list,false,this::show);
        for(DriveStore.Copy copy:copies){
            String name=copy.name().equals(DriveStore.PREFIX+p.getString("slot",""))?"Aktuális":"Másik mentés";
            String time=date(Instant.parse(copy.modified()).toEpochMilli());
            a.settingButton(list,name+" · "+time,()->{
                panel.dismiss();
                progress=a.progress("Mentés ellenőrzése…");
                run(()->store.download(copy,a.data),save->confirm(save,time));
            });
        }
    }

    private void confirm(SaveBackup.Snapshot save,String time){
        a.choice("Mentés visszaállítása","A Drive-mentés ("+time+") felülírja a helyi játékállást és az utolsó élő mentést.",
            "Visszaállítás",()->{
                try{
                    a.useSaveDirectory(SaveBackup.restore(a.getFilesDir(),save,a.data));
                    a.gameView.invalidate();
                    a.message("A Drive-mentést visszaállítottam.");
                }catch(Exception e){a.message("A visszaállítás sikertelen.");}
                show();
            },this::show,null,null);
    }

    private boolean active(){return !a.isFinishing()&&!a.isDestroyed()&&progress!=null&&progress.isShowing();}
    private void failure(){
        if(!active())return;
        progress.dismiss();
        show();
        a.message("A Drive nem érhető el. Ellenőrizd a Google-fiókot, az engedélyt és a hálózatot.");
    }

    private <T> void run(Callable<T> work,Consumer<T> success){
        worker.execute(()->{
            try{
                T result=work.call();
                a.runOnUiThread(()->{
                    if(!active())return;
                    progress.dismiss();
                    success.accept(result);
                });
            }catch(Exception e){a.runOnUiThread(this::failure);}
        });
    }

    void close(){worker.shutdownNow();}
}
