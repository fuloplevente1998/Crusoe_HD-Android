package hu.crusoe.standalone;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.util.Base64;
import android.view.PixelCopy;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * The 3D view drawn by a native engine (native/proba). The page still works out the scene and
 * answers each step with what has changed; this draws it on a surface under the HUD and the page.
 * Only in test builds that were packed with it, where a switch of the test menu turns it off.
 */
final class NativeIsland implements SurfaceHolder.Callback {
    private static native long start(AssetManager assets,boolean vulkan,boolean light,boolean soft);
    private static native void surface(long link,Surface surface,int wide,int high,float density);
    private static native int packet(long link,byte[] bytes,boolean draw,long now,long due,float beat,float hertz,boolean calm);
    private static native String measure(long link,boolean begin);
    private static native String parts(long link,int what);
    private static native void stop(long link);

    /** 0 Vulkan, 1 OpenGL, 2 not on this phone. A start that never reached its first pictures moves on by one. */
    private static final String STEP="step",STARTING="starting",BUILD="build",ON="on";
    private static final int SETTLED=30;
    private static Boolean packed;
    private final GameActivity activity;
    private final SharedPreferences kept;
    private final HandlerThread thread=new HandlerThread("island",Process.THREAD_PRIORITY_DISPLAY);
    private final Handler draw;
    private final AtomicInteger waiting=new AtomicInteger();
    final SurfaceView view;
    /** Told on the main thread after a picture is drawn (true once the chip has finished earlier ones) or left out while the game waited, and once when the engine cannot start. */
    private final Consumer<Boolean> drawn;
    private final Runnable failed;
    private volatile boolean asked;
    /** Milliseconds the chip lately needed for a picture at the smallest size, 0 while it is not known. */
    volatile float load;
    // Only on the drawing thread.
    private long link;
    private int pictures;
    /**
     * A 32-bit system: the engine has not been played through on such a phone, so it is watched as long as it draws,
     * not only at its start. An end of the app meanwhile counts, and the next start moves on by one step.
     */
    private static boolean narrow(){return !android.os.Process.is64Bit();}
    /** Only the first look of a run of the app can tell of an end: later the flag is this run's own. */
    private static boolean looked;
    /** Whether the flag is up; on the screen's thread only. */
    private boolean watched=true;

    /** The step of this start, from the one kept: `unfinished` is a start, or on a narrow phone a game, that never ended well. */
    static int next(int step,boolean newBuild,boolean unfinished){return newBuild?0:unfinished?step+1:step;}

    private static SharedPreferences kept(Context context){return context.getSharedPreferences("crusoe-native",Context.MODE_PRIVATE);}

    /** Whether this build has the engine and this phone may run it. */
    static boolean possible(GameActivity activity){
        if(Build.VERSION.SDK_INT<29)return false;
        if(packed==null){
            packed=false;
            try{
                String[] files=activity.getAssets().list("native");
                if(files!=null&&files.length>0){System.loadLibrary("island");packed=true;}
            }catch(IOException|UnsatisfiedLinkError missing){
                // The page draws, as always.
            }
        }
        return packed;
    }
    static boolean chosen(GameActivity activity){return possible(activity)&&kept(activity).getBoolean(ON,true);}
    static void choose(GameActivity activity,boolean on){
        kept(activity).edit().putBoolean(ON,on).putInt(STEP,0).putBoolean(STARTING,false).commit();
    }
    static boolean wanted(GameActivity activity){
        if(!chosen(activity))return false;
        SharedPreferences kept=kept(activity);
        int step=kept.getInt(STEP,0),build=installed(activity);
        // A new build gets another chance.
        step=next(step,kept.getInt(BUILD,0)!=build,kept.getBoolean(STARTING,false)&&!(narrow()&&looked));
        looked=true;
        kept.edit().putInt(BUILD,build).putInt(STEP,step).putBoolean(STARTING,false).commit();
        return step<2;
    }
    private static int installed(Context context){
        try{return context.getPackageManager().getPackageInfo(context.getPackageName(),0).versionCode;}
        catch(android.content.pm.PackageManager.NameNotFoundException impossible){return 0;}
    }

    NativeIsland(GameActivity activity,Consumer<Boolean> drawn,Runnable failed){
        this.activity=activity;
        this.drawn=drawn;
        this.failed=failed;
        kept=kept(activity);
        view=new SurfaceView(activity);
        view.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        view.getHolder().addCallback(this);
        thread.start();
        draw=new Handler(thread.getLooper());
        boolean vulkan=kept.getInt(STEP,0)==0;
        kept.edit().putBoolean(STARTING,true).commit();
        AssetManager assets=activity.getAssets();
        boolean light=activity.graphics().light(),soft=activity.graphics().softSixty();
        draw.post(()->{
            link=start(assets,vulkan,light,soft);
            if(link==0)activity.runOnUiThread(failed);
        });
    }

    /** Of the island that lies ready for the engine: the page hands over any other one whole. */
    String sign(){
        try(java.io.InputStream in=activity.getAssets().open("native/sign")){
            byte[] text=new byte[16];
            return new String(text,0,Math.max(0,in.read(text)),java.nio.charset.StandardCharsets.US_ASCII).trim();
        }catch(IOException none){return "";}
    }

    /** Whether the engine still has two pictures to draw: a third would only wait. Its end is told by `drawn`. */
    boolean behind(){
        if(waiting.get()<2)return false;
        asked=true;
        // It may have finished in between.
        return waiting.get()>=2;
    }

    /** An answer of the page, a string of JSON. All of them have to come here, in their order.
     *  `began` is the refresh it was asked for, in nanoseconds; it is to be seen two beats after it. */
    /** From an answer of the page until the engine has sent its picture to the chip, while it is measured. */
    final PerfMeter received=new PerfMeter();
    void take(String answer,boolean shown,long began,float beat,float hertz,boolean calm){
        waiting.incrementAndGet();
        long from=System.nanoTime();
        draw.post(()->{
            int done=0;
            if(link!=0){
                byte[] bytes=Base64.decode(answer.substring(1,answer.length()-1),Base64.DEFAULT);
                // What waits behind it is newer: that one is drawn.
                boolean last=waiting.get()==1;
                int told=packet(link,bytes,shown&&last,began,began+(long)(2e6*beat-.5e9/hertz),beat,hertz,calm);
                done=told&255;
                if(done>0)load=(told>>8)/10f;
            }
            long took=System.nanoTime()-from;
            waiting.decrementAndGet();
            if(done>0&&++pictures==SETTLED&&!narrow())kept.edit().putBoolean(STARTING,false).apply();
            boolean waited=asked;
            asked=false;
            boolean picture=done>1;
            if(done>0||waited)activity.runOnUiThread(()->{
                if(received.running)received.record(took);
                // Back from the background: watched again.
                if(narrow()&&!watched&&activity.foreground()&&link!=0){watched=true;kept.edit().putBoolean(STARTING,true).apply();}
                drawn.accept(picture);
            });
        });
    }

    /** What is on its surface now, or null. */
    void picture(Consumer<Bitmap> to){
        int wide=view.getWidth(),high=view.getHeight();
        if(wide<=0||high<=0||!view.getHolder().getSurface().isValid()){to.accept(null);return;}
        try{
            Bitmap into=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);
            into.setHasAlpha(false);
            PixelCopy.request(view,into,done->to.accept(done==PixelCopy.SUCCESS?into:null),new Handler(Looper.getMainLooper()));
        }catch(IllegalArgumentException|OutOfMemoryError none){to.accept(null);}
    }

    /** Starts a measurement, or ends it and tells what it found. */
    String measured(boolean begin){
        String[] told={""};
        await(()->{if(link!=0)told[0]=measure(link,begin);});
        return told[0];
    }

    /** The graphics trial: what the chip saves without one thing after the other. While it runs … and the percentage that is over. */
    static final int ASK=0,BEGIN=1,GIVE_UP=2;
    String tried(int what){
        String[] told={""};
        await(()->{if(link!=0)told[0]=parts(link,what);});
        return told[0];
    }

    private void await(Runnable work){
        CountDownLatch done=new CountDownLatch(1);
        if(!draw.post(()->{work.run();done.countDown();}))return;
        try{done.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}
    }

    void close(){
        // Left on purpose: not a failed start.
        kept.edit().putBoolean(STARTING,false).apply();
        await(()->{if(link!=0)stop(link);link=0;});
        thread.quitSafely();
    }
    /** The app goes to the background, where Android may end it at any time. */
    void rest(){watched=false;kept.edit().putBoolean(STARTING,false).apply();}

    @Override public void surfaceCreated(SurfaceHolder holder){}
    @Override public void surfaceChanged(SurfaceHolder holder,int format,int wide,int high){
        Surface surface=holder.getSurface();
        if(Build.VERSION.SDK_INT>=30)surface.setFrameRate(FramePace.fastest(activity.getWindowManager().getDefaultDisplay()),Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
        float density=activity.getResources().getDisplayMetrics().density;
        draw.post(()->{if(link!=0&&surface.isValid())surface(link,surface,wide,high,density);});
    }
    @Override public void surfaceDestroyed(SurfaceHolder holder){
        // The window goes away when this returns.
        await(()->{if(link!=0)surface(link,null,0,0,1);});
    }
}
