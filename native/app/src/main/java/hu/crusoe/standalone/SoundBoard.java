package hu.crusoe.standalone;

import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The sound of the game on the phone: unpacks the recordings, runs the mixer
 * on its own thread and plays the music. Stays silent while the app is in the
 * background and leaves the music to another player that is already running.
 */
final class SoundBoard implements SoundScene.Out {
    static final String MUSIC="musicVolume", AMBIENCE="ambienceVolume", EFFECTS="effectsVolume";
    private static final int USUAL=80;
    private static final AudioAttributes GAME=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();

    private final AssetManager assets;
    private final AudioManager audio;
    private final SharedPreferences prefs;
    private final Random random=new Random();
    private final SoundMix mix=new SoundMix();
    final SoundScene scene=new SoundScene(this,random);
    /** Takes of a short sound by name; filled in the background. */
    private volatile Map<String,SoundMix.Clip[]> takes=Map.of();
    private final Map<String,Integer> lastTake=new HashMap<>();
    private final Set<String> loading=new HashSet<>();
    private final Map<String,Long> silentSince=new HashMap<>();
    private ExecutorService loader;
    private volatile Thread speaker;
    private MediaPlayer player;
    private String piece;
    private float musicLevel;
    private boolean foreign,active,ready,broken;
    /** While the volumes are being set, nothing is held back behind the panel. */
    GamePanels.Panel volumes;
    private final GameActivity activity;
    private final Handler clock=new Handler(Looper.getMainLooper());
    private final Runnable tick=this::tick;
    private long lastTick;

    SoundBoard(GameActivity activity,SharedPreferences prefs){
        this.activity=activity;this.prefs=prefs;assets=activity.getAssets();
        audio=activity.getSystemService(AudioManager.class);
        // The volume keys belong to the game even while it is quiet.
        activity.setVolumeControlStream(AudioManager.STREAM_MUSIC);
        applyVolumes();
    }

    // ---- settings

    boolean on(){return prefs.getBoolean("sound",true);}
    int percent(String key){return Math.max(0,Math.min(100,prefs.getInt(key,USUAL)));}
    /** Equal steps of a slider should sound like equal steps. */
    static float gain(int percent){return (float)Math.pow(percent/(float)USUAL,1.7);}
    void applyVolumes(){
        mix.volumes(gain(percent(EFFECTS)),gain(percent(AMBIENCE)));
        if(!on()){stopMusic();rest();}
        else if(active)wake();
    }

    // ---- life cycle

    void resume(){
        active=true;
        foreign=audio!=null&&audio.isMusicActive();
        lastTick=0;
        clock.removeCallbacks(tick);clock.post(tick);
        if(on())wake();
        if(ready)try{player.start();}catch(IllegalStateException e){stopMusic();}
    }
    void pause(){
        active=false;
        clock.removeCallbacks(tick);
        rest();
        if(ready)try{player.pause();}catch(IllegalStateException e){stopMusic();}
    }
    void close(){
        pause();stopMusic();mix.silence();
        if(loader!=null)loader.shutdownNow();
        loader=null;
    }
    private void wake(){
        if(speaker!=null)return;
        if(loader==null){
            loader=Executors.newSingleThreadExecutor(work->{
                Thread thread=new Thread(work,"sound-loader");
                thread.setPriority(Thread.MIN_PRIORITY);
                return thread;
            });
            loader.execute(this::loadEffects);
        }
        Thread thread=new Thread(this::speak,"sound");
        speaker=thread;
        thread.start();
    }
    private void rest(){
        Thread thread=speaker;
        speaker=null;
        if(thread!=null)thread.interrupt();
    }

    private void speak(){
        try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);}
        catch(RuntimeException ignored){}
        // Plugging in a headset can end a stream: open another one, but not forever.
        for(int tries=0;tries<20&&speaker==Thread.currentThread();tries++){
            stream();
            try{Thread.sleep(250);}catch(InterruptedException e){return;}
        }
    }

    private void stream(){
        Thread me=Thread.currentThread();
        AudioTrack track=null;
        try{
            AudioFormat format=new AudioFormat.Builder().setSampleRate(SoundMix.RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build();
            int least=AudioTrack.getMinBufferSize(SoundMix.RATE,AudioFormat.CHANNEL_OUT_STEREO,AudioFormat.ENCODING_PCM_16BIT);
            // About 60 ms: steps stay on the foot, and a slow frame does not tear the sound.
            track=new AudioTrack.Builder().setAudioAttributes(GAME).setAudioFormat(format)
                .setBufferSizeInBytes(Math.max(least,SoundMix.BLOCK*4*6)).setTransferMode(AudioTrack.MODE_STREAM).build();
            if(track.getState()!=AudioTrack.STATE_INITIALIZED)return;
            short[] block=new short[SoundMix.BLOCK*4];
            track.play();
            long begin=System.nanoTime(),frames=0;
            while(speaker==me){
                mix.render(block);
                if(track.write(block,0,block.length)<block.length)break;
                frames+=block.length/2;
                // An output that takes everything at once plays nothing: do not feed it.
                if(frames*1_000_000_000L/SoundMix.RATE-(System.nanoTime()-begin)>2_000_000_000L)break;
            }
        }catch(RuntimeException ignored){
            // Without an audio output the game goes on in silence.
        }finally{
            if(track!=null)track.release();
        }
    }

    // ---- the scene speaks

    private void tick(){
        if(!active)return;
        long now=System.nanoTime();
        float dt=lastTick==0?.025f:(now-lastTick)/1e9f;
        lastTick=now;
        GameView view=activity.gameView;
        if(view!=null){
            SoundScene.Place place=switch(view.screen){
                case GameView.TITLE->SoundScene.Place.TITLE;case GameView.DEAD->SoundScene.Place.DEAD;
                case GameView.HARVEST->SoundScene.Place.HARVEST;case GameView.MAP->SoundScene.Place.PANEL;
                default->activity.paused?SoundScene.Place.PANEL:SoundScene.Place.WORLD;
            };
            scene.flat=view.island==null;
            frame(activity.engine,place,view.island==null?0:view.island.yaw(),dt);
        }
        // Panels and the title screen draw no frames of their own, so the ears keep their own time.
        clock.postDelayed(tick,25);
    }

    void frame(GameEngine engine,SoundScene.Place place,float yaw,float dt){
        if(!on()){engine.quests.heard.clear();return;}
        boolean behind=place==SoundScene.Place.PANEL&&(volumes==null||!volumes.isShowing());
        mix.dim(behind?.45f:1);
        scene.frame(engine,place,yaw,dt);
        if(player==null&&piece!=null&&!broken&&!foreign&&percent(MUSIC)>0)startMusic();
        float wanted=piece==null||foreign?0:gain(percent(MUSIC))*(behind?.7f:1);
        musicLevel+=(wanted-musicLevel)*Math.min(1,dt*1.6f);
        if(player!=null){
            float level=Math.min(1,musicLevel*.5f);
            try{player.setVolume(level,level);}catch(IllegalStateException e){stopMusic();}
            if(piece==null&&musicLevel<.01f)stopMusic();
        }
    }
    /** Plays something while the music slider is being set. */
    void sampleMusic(){if(piece==null)scene.playNow();}

    void tap(){play("ui_tap",1,0,1,0);}

    @Override public void play(String name,float gain,float pan,float rate,float delay){
        SoundMix.Clip[] all=takes.get(name);
        if(all==null||!on()||!active)return;
        int take=random.nextInt(all.length);
        // The same take twice in a row sounds like a machine.
        if(all.length>1&&Integer.valueOf(take).equals(lastTake.get(name)))take=(take+1)%all.length;
        lastTake.put(name,take);
        mix.play(all[take],gain,pan,rate,delay);
    }

    @Override public void loop(String name,float level,float pan){
        if(!mix.has(name)){
            if(level<=0||loader==null||!loading.add(name))return;
            loader.execute(()->{
                SoundMix.Clip clip=decode("sound/loop_"+name+".ogg");
                if(clip!=null)mix.add(name,clip);
            });
            return;
        }
        mix.loop(name,level,pan);
        long now=System.nanoTime();
        if(level>0||mix.level(name)>0)silentSince.put(name,now);
        else if(now-silentSince.getOrDefault(name,now)>90_000_000_000L){
            mix.drop(name);
            if(!mix.has(name)){loading.remove(name);silentSince.remove(name);}
        }
    }

    @Override public void music(String wish){
        if(java.util.Objects.equals(wish,piece))return;
        if(wish!=null)stopMusic();
        piece=wish;broken=false;
    }
    private void startMusic(){
        MediaPlayer next=new MediaPlayer();
        try(AssetFileDescriptor file=assets.openFd("sound/music_"+piece+".ogg")){
            next.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            next.setDataSource(file.getFileDescriptor(),file.getStartOffset(),file.getLength());
            next.setVolume(0,0);
            next.setOnPreparedListener(prepared->{
                if(prepared!=player)return;
                ready=true;
                musicLevel=gain(percent(MUSIC))*.5f;
                if(active)prepared.start();
            });
            next.setOnErrorListener((failed,what,extra)->{if(failed==player){String was=piece;stopMusic();piece=was;broken=true;}return true;});
            player=next;
            next.prepareAsync();
        }catch(IOException|RuntimeException e){
            player=null;broken=true;next.release();
        }
    }
    private void stopMusic(){
        MediaPlayer old=player;
        player=null;piece=null;musicLevel=0;ready=false;
        if(old!=null)old.release();
    }

    // ---- files

    /** Every short sound is in one file, with a click at the start that shows where the decoder begins. */
    private void loadEffects(){
        SoundMix.Clip all=decode("sound/effects.ogg");
        if(all==null)return;
        int shift=start(all)-SoundMix.RATE/10;
        Map<String,List<SoundMix.Clip>> found=new HashMap<>();
        try(BufferedReader list=new BufferedReader(new InputStreamReader(assets.open("sound/effects.txt"),"UTF-8"))){
            for(String line;(line=list.readLine())!=null;){
                String[] part=line.split(" ");
                int from=Math.max(0,Integer.parseInt(part[1])+shift);
                found.computeIfAbsent(part[0],k->new java.util.ArrayList<>()).add(all.part(from,Integer.parseInt(part[2])));
            }
        }catch(IOException|RuntimeException e){return;}
        Map<String,SoundMix.Clip[]> ready=new HashMap<>();
        found.forEach((name,clips)->ready.put(name,clips.toArray(new SoundMix.Clip[0])));
        takes=ready;
    }
    static int start(SoundMix.Clip clip){
        int best=SoundMix.RATE/10;
        float peak=6000;
        for(int i=0;i<Math.min(clip.frames(),SoundMix.RATE/4);i++)if(Math.abs(clip.at(i,0))>peak){peak=Math.abs(clip.at(i,0));best=i;}
        return best;
    }

    private SoundMix.Clip decode(String asset){
        MediaExtractor source=new MediaExtractor();
        MediaCodec codec=null;
        try(AssetFileDescriptor file=assets.openFd(asset)){
            source.setDataSource(file.getFileDescriptor(),file.getStartOffset(),file.getLength());
            if(source.getTrackCount()==0)return null;
            MediaFormat format=source.getTrackFormat(0);
            source.selectTrack(0);
            codec=MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format,null,null,0);
            codec.start();
            int channels=format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            long micros=format.containsKey(MediaFormat.KEY_DURATION)?format.getLong(MediaFormat.KEY_DURATION):0;
            short[] pcm=new short[(int)(micros*SoundMix.RATE/1_000_000+SoundMix.RATE/2)*channels];
            int size=0,idle=0;
            boolean fed=false;
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            while(!Thread.currentThread().isInterrupted()&&idle<400){
                if(!fed){
                    int slot=codec.dequeueInputBuffer(5000);
                    if(slot>=0){
                        ByteBuffer buffer=codec.getInputBuffer(slot);
                        int read=source.readSampleData(buffer,0);
                        fed=read<0;
                        codec.queueInputBuffer(slot,0,Math.max(0,read),fed?0:source.getSampleTime(),fed?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
                        if(!fed)source.advance();
                    }
                }
                int slot=codec.dequeueOutputBuffer(info,5000);
                if(slot<0){idle++;continue;}
                idle=0;
                ByteBuffer buffer=codec.getOutputBuffer(slot);
                buffer.position(info.offset).limit(info.offset+info.size);
                ShortBuffer samples=buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                int count=samples.remaining();
                if(size+count>pcm.length)pcm=java.util.Arrays.copyOf(pcm,(size+count)*3/2);
                samples.get(pcm,size,count);
                size+=count;
                codec.releaseOutputBuffer(slot,false);
                if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
            }
            return size<SoundMix.RATE/10?null:new SoundMix.Clip(size==pcm.length?pcm:java.util.Arrays.copyOf(pcm,size),channels);
        }catch(IOException|RuntimeException e){
            return null;
        }finally{
            if(codec!=null)codec.release();
            source.release();
        }
    }
}
