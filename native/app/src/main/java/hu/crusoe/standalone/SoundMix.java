package hu.crusoe.standalone;

import java.util.ArrayList;
import java.util.List;

/**
 * Software mixer without any Android type: background loops that fade in and
 * out, and short voices with volume, direction and pitch. The whole game is
 * one audio stream, so rain, waves and steps can never cut each other off.
 */
final class SoundMix {
    static final int RATE=32000;
    private static final int VOICES=20, SEAM=RATE/4;
    /** Share of the way to the wanted volume in one block of `BLOCK` frames. */
    static final int BLOCK=320;
    /** The recordings leave room for peaks; a phone needs them louder. */
    static final float LOUD=1.8f;
    private static final float EASE=BLOCK/(RATE*.7f);

    /** Interleaved 16-bit sound at 32 kHz; `from` and `frames` count frames. */
    record Clip(short[] pcm,int channels,int from,int frames) {
        Clip(short[] pcm,int channels){this(pcm,channels,0,pcm.length/channels);}
        Clip part(int start,int length){return new Clip(pcm,channels,from+start,Math.min(length,frames-start));}
        float at(int frame,int channel){return pcm[(from+frame)*channels+(channels==1?0:channel)];}
    }

    private static final class Loop {
        final String name;final Clip clip;float level,target,pan,panTarget;int at;
        Loop(String name,Clip clip,int at){this.name=name;this.clip=clip;this.at=at;}
    }
    private static final class Voice {
        Clip clip;float left,right,rate;double at;int wait;
    }

    private final List<Loop> loops=new ArrayList<>();
    private final List<Voice> voices=new ArrayList<>();
    private final float[] sum=new float[BLOCK*2];
    private float effects=1,ambience=1,quiet=1,quietTarget=1;

    synchronized void volumes(float effects,float ambience){this.effects=effects;this.ambience=ambience;}
    /** Lowers the background softly, for example behind an open panel. */
    synchronized void dim(float level){quietTarget=level;}

    synchronized boolean has(String loop){return find(loop)!=null;}
    synchronized void add(String name,Clip clip){
        if(find(name)==null&&clip.frames()>SEAM*2)loops.add(new Loop(name,clip,(name.hashCode()&0xffff)%(clip.frames()-SEAM)));
    }
    /** Wanted volume and direction (-1 left, 1 right) of a background sound. */
    synchronized void loop(String name,float target,float pan){
        Loop loop=find(name);
        if(loop!=null){loop.target=target;loop.panTarget=pan;}
    }
    /** Silent loops hand back their memory. */
    synchronized void drop(String name){loops.removeIf(loop->loop.name.equals(name)&&loop.level<.002f&&loop.target==0);}
    synchronized float level(String name){Loop loop=find(name);return loop==null?0:loop.level;}
    private Loop find(String name){
        for(Loop loop:loops)if(loop.name.equals(name))return loop;
        return null;
    }

    synchronized void play(Clip clip,float gain,float pan,float rate,float delay){
        if(voices.size()>=VOICES)voices.remove(0);
        Voice voice=new Voice();
        voice.clip=clip;voice.rate=Math.max(.25f,Math.min(4,rate));voice.wait=Math.round(delay*RATE);
        double angle=(Math.max(-1,Math.min(1,pan))+1)*Math.PI/4;
        voice.left=(float)Math.cos(angle)*1.414f*gain;voice.right=(float)Math.sin(angle)*1.414f*gain;
        voices.add(voice);
    }
    synchronized int voices(){return voices.size();}
    synchronized void silence(){voices.clear();for(Loop loop:loops)loop.level=loop.target=0;}

    /** Fills `out` with stereo sound; its length is a multiple of 2*BLOCK. */
    synchronized void render(short[] out){
        for(int start=0;start<out.length;start+=BLOCK*2){
            java.util.Arrays.fill(sum,0);
            quiet+=(quietTarget-quiet)*EASE;
            for(Loop loop:loops)mix(loop);
            for(int i=voices.size()-1;i>=0;i--)if(!mix(voices.get(i)))voices.remove(i);
            for(int i=0;i<sum.length;i++)out[start+i]=limit(sum[i]*LOUD);
        }
    }

    private void mix(Loop loop){
        float wanted=loop.target*quiet,from=loop.level,to=from+(wanted-from)*EASE;
        if(Math.abs(to-wanted)<.0005f)to=wanted;
        loop.level=to;
        loop.pan+=(loop.panTarget-loop.pan)*EASE;
        int end=loop.clip.frames();
        if(from==0&&to==0){loop.at=(loop.at+BLOCK)%(end-SEAM);return;}
        // Turning one side down keeps the stereo picture of the recording.
        float left=ambience*Math.min(1,1-loop.pan),right=ambience*Math.min(1,1+loop.pan);
        for(int i=0;i<BLOCK;i++){
            float gain=from+(to-from)*i/BLOCK;
            float a=loop.clip.at(loop.at,0),b=loop.clip.at(loop.at,1);
            int late=loop.at-(end-SEAM);
            if(late>=0){
                float in=(float)Math.sqrt((late+.5f)/SEAM),out=(float)Math.sqrt(1-(late+.5f)/SEAM);
                a=a*out+loop.clip.at(late,0)*in;b=b*out+loop.clip.at(late,1)*in;
            }
            sum[i*2]+=a*gain*left;sum[i*2+1]+=b*gain*right;
            if(++loop.at>=end)loop.at=SEAM;
        }
    }

    private boolean mix(Voice voice){
        Clip clip=voice.clip;
        int last=clip.frames()-1;
        for(int i=0;i<BLOCK;i++){
            if(voice.wait>0){voice.wait--;continue;}
            int frame=(int)voice.at;
            if(frame>=last)return false;
            float part=(float)(voice.at-frame);
            float a=clip.at(frame,0)*(1-part)+clip.at(frame+1,0)*part;
            float b=clip.channels()==1?a:clip.at(frame,1)*(1-part)+clip.at(frame+1,1)*part;
            sum[i*2]+=a*voice.left*effects;sum[i*2+1]+=b*voice.right*effects;
            voice.at+=voice.rate;
        }
        return true;
    }

    /** Loud moments are rounded off instead of crackling. */
    static short limit(float value){
        float size=Math.abs(value);
        if(size>22000)size=22000+10500*(float)Math.tanh((size-22000)/10500);
        return (short)Math.round(value<0?-size:size);
    }
}
