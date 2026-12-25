package hu.crusoe.standalone;

import android.accounts.Account;
import android.app.job.*;
import android.content.*;
import android.os.PersistableBundle;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Tasks;
import java.io.InputStream;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.*;

/** Network-constrained, coalesced uploads. A background job never launches consent. */
public final class DriveBackupJob extends JobService {
    /** The game's own hidden folder; nothing else on the Drive is asked for. */
    static final String FOLDER="https://www.googleapis.com/auth/drive.appdata";
    private static final int JOB=4071;
    /** One at a time, so that two uploads can never make two files of one slot. */
    static final ExecutorService uploads=Executors.newSingleThreadExecutor();
    private Future<?> current;
    private JobParameters running;

    static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("drive-backup",MODE_PRIVATE);
    }

    static AuthorizationRequest request(String email){
        AuthorizationRequest.Builder builder=AuthorizationRequest.builder().setRequestedScopes(Arrays.asList(
            new Scope("openid"),new Scope("https://www.googleapis.com/auth/userinfo.email"),
            new Scope(FOLDER)));
        if(!email.isEmpty())builder.setAccount(new Account(email,"com.google"));
        return builder.build();
    }

    static void link(Context c,DriveStore.Profile profile){
        SharedPreferences p=prefs(c);
        SharedPreferences.Editor edit=p.edit();
        if(!p.contains("slot"))edit.putString("slot",UUID.randomUUID().toString());
        edit.putString("email",profile.email()).putString("sub",profile.sub())
            .putString("session",UUID.randomUUID().toString()).remove("failed").apply();
    }

    static void unlink(Context c){
        prefs(c).edit().remove("slot").remove("email").remove("sub").remove("session")
            .remove("last").remove("failed").apply();
        c.getSystemService(JobScheduler.class).cancel(JOB);
    }

    static void schedule(Context c,boolean now){
        SharedPreferences p=prefs(c);
        if(!p.contains("session"))return;
        try{
            JobScheduler scheduler=c.getSystemService(JobScheduler.class);
            if(!now&&scheduler.getPendingJob(JOB)!=null)return;
            PersistableBundle extras=new PersistableBundle();
            extras.putString("session",p.getString("session",""));
            JobInfo job=new JobInfo.Builder(JOB,new ComponentName(c,DriveBackupJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(now?0:60000).setExtras(extras).build();
            if(scheduler.schedule(job)==JobScheduler.RESULT_SUCCESS)return;
        }catch(RuntimeException ignored){ /* Local saves must still succeed. */ }
        p.edit().putBoolean("failed",true).apply();
    }

    @Override public boolean onStartJob(JobParameters params){
        String session=params.getExtras().getString("session","");
        SharedPreferences p=prefs(this);
        if(!session.equals(p.getString("session",null)))return false;
        running=params;
        current=uploads.submit(()->{
            boolean retry=false,success=false;
            try{
                DriveStore store=authorize(p);
                success=upload(this,store,session);
            }catch(Exception e){retry=e instanceof java.io.IOException;}
            boolean done=success,reschedule=retry;
            if(Thread.currentThread().isInterrupted())return;
            new android.os.Handler(getMainLooper()).post(()->{
                if(running!=params||!session.equals(p.getString("session",null)))return;
                running=null;
                report(this,done);
                jobFinished(params,reschedule);
            });
        });
        return true;
    }

    /** Sends the local save to the linked account. False when there is nothing to send. */
    static boolean upload(Context c,DriveStore store,String session)throws Exception{
        SharedPreferences p=prefs(c);
        String slot=p.getString("slot","");
        DriveStore.Copy own=DriveStore.ownCopy(store.copies(),slot);
        SaveBackup.Snapshot save;
        try(InputStream pack=c.getAssets().open("world.pack")){
            GameData data=new GameData(pack);
            synchronized(SaveBackup.class){
                save=SaveBackup.readLocal(SaveBackup.activeDirectory(c.getFilesDir()),data);
            }
        }
        if(save==null||Thread.currentThread().isInterrupted()||!session.equals(p.getString("session",null)))return false;
        store.upload(own,slot,save);
        return true;
    }
    static void report(Context c,boolean done){
        SharedPreferences.Editor edit=prefs(c).edit().putBoolean("failed",!done);
        if(done)edit.putLong("last",System.currentTimeMillis());
        edit.apply();
    }

    private DriveStore authorize(SharedPreferences p)throws Exception{
        AuthorizationResult auth=Tasks.await(Identity.getAuthorizationClient(getApplicationContext())
            .authorize(request(p.getString("email",""))),30,TimeUnit.SECONDS);
        if(auth.hasResolution())throw new IllegalStateException("Consent required");
        DriveStore store=new DriveStore(auth.getAccessToken());
        store.profile(p.getString("sub",""));
        return store;
    }

    @Override public boolean onStopJob(JobParameters params){
        if(running==params){running=null;current.cancel(true);}
        return true;
    }
}
