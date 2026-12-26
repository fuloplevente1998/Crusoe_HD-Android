package hu.crusoe.standalone;

import java.util.Random;

/**
 * Coconuts, rod and net, played on the real palm and the real water. Only the
 * rules and the clock live here: FieldView draws them over the 2D map, field.js
 * into the 3D island. Everything is worked with one round button, so the whole
 * input is press, drag and release.
 */
public final class HarvestGame {
    public static final int COCONUT=3, ROD=14, NET=83;
    /** The bow is a tool of the hunt in the world (Combat), not a minigame. */
    public static final int BOW=81;
    static final int THROWS=10, NUTS=5, CASTS=5, FISH=10, SHOAL=10;
    static final float ROD_TIME=45, COCONUT_RESET=11;

    public final int tool,targetTile,reward;
    /** The water in front of him, null under a palm. */
    Pool pool;
    public float elapsed;
    public int attempts,total;
    public boolean finished,won;
    /** The finger is on the button, for so many seconds, dragged so far (1 is a full pull). */
    boolean held;
    float heldFor,dragX,dragY;
    private final Random random;
    /** His own things: every throw at the coconuts takes a stone out of them. */
    int[] bag;

    /** Spot quality 0 = poor, 1 = average, 2 = rich; only the rod uses it. */
    public HarvestGame(int tool,int tile,long seed,int spotQuality){
        this.tool=tool;targetTile=tile;random=new Random(seed);
        reward=tool==ROD?rodCatch(spotQuality,random):tool==NET?new int[]{59,60,2}[random.nextInt(3)]:1;
        int count=tool==COCONUT?NUTS+random.nextInt(3):0;
        nutU=new float[count];nutV=new float[count];nutFall=new float[count];nutAge=new float[count];nutHits=new int[count];
        for(int i=0;i<count;i++){
            // Two staggered rows round the heart of the crown: a stone between two nuts hits both.
            nutU[i]=-.62f+1.24f*i/(count-1)+between(-.03f,.03f);
            nutV[i]=(i%2==0?-.12f:.16f)+between(-.04f,.04f);
        }
        if(tool==ROD){bobU=between(-.35f,.35f);bobV=between(-.35f,.35f);wait(between(2.2f,4.2f));}
        if(tool==NET){shoalStart=between(0,6.28f);for(int i=0;i<SHOAL;i++)enter(i);}
    }
    /** Catch tables: brown 40, blue 56, yellow 57 and puffer 58. Average keeps the original even odds. */
    public static int rodCatch(int quality,Random random){
        int roll=random.nextInt(100);
        if(quality<=0)return roll<60?40:roll<85?56:roll<95?57:58;
        if(quality>=2)return roll<10?40:roll<35?56:roll<65?57:58;
        return new int[]{40,56,57,58}[roll%4];
    }
    private float between(float from,float to){return from+random.nextFloat()*(to-from);}

    // ---- the button

    void press(){
        if(finished||held)return;
        held=true;heldFor=dragX=dragY=0;
        if(tool==ROD){
            if(phase==BITE){phase=REEL;hooked=true;missedHook=tooEarly=false;tension=.25f;}
            else if(phase==WAIT){tooEarly=true;biteIn=Math.min(biteWait,biteIn+.9f);}
        }
    }
    /** Dragged from where the finger came down; for the net in the directions of the map. */
    void drag(float x,float y){
        if(!held||!Float.isFinite(x)||!Float.isFinite(y))return;
        float length=Math.max(1,(float)Math.hypot(x,y));
        dragX=x/length;dragY=y/length;
    }
    void release(){
        if(!held)return;
        if(!finished)let();
        held=false;
    }
    private void let(){
        if(tool==COCONUT&&aiming()&&!flying&&throwsLeft()>0&&total<NUTS){
            attempts++;if(bag!=null)bag[COCONUT]--;flying=true;flight=0;
            stoneU=aimU();stoneV=aimV();
        }else if(tool==NET&&!dropping&&attempts<CASTS){
            attempts++;dropping=true;flight=0;
            castU=netU();castV=netV();castR=netR();caughtNow=0;
        }
    }
    /** As many throws as he has stones, ten at most. */
    int throwsLeft(){return bag==null?THROWS-attempts:Math.min(THROWS-attempts,bag[COCONUT]);}
    /** He stops before the end: what he has already knocked down is his. */
    void leave(){if(tool==COCONUT&&total>0)finished=won=true;}
    /** How many pieces a success brings. */
    int amount(){return tool==COCONUT?Math.max(1,total):1;}
    /** Another finger, a call or a panel took the button away: nothing is thrown. */
    void letGo(){held=false;dragX=dragY=0;}

    public void update(float delta){
        if(finished||!Float.isFinite(delta)||delta<=0)return;
        float left=Math.min(delta,.1f);
        while(left>0&&!finished){
            float dt=Math.min(.02f,left);left-=dt;
            elapsed+=dt;
            if(held)heldFor+=dt;
            if(tool==COCONUT)coconuts(dt);else if(tool==ROD)rod(dt);else net(dt);
        }
    }

    // ---- coconuts: u to the right and v upward from the heart of the crown, 1 is a crown's reach

    public final float[] nutU,nutV,nutFall,nutAge;
    public final int[] nutHits;
    /** A stone, or later the net, is on its way; `flight` runs from 0 to 1 and a little past the target. */
    public boolean flying;
    float flight,stoneU,stoneV;
    static final float FLIGHT=.5f, PAST=1.6f, REACH=.28f;

    boolean aiming(){return held&&Math.hypot(dragX,dragY)>.18;}
    // The hand is never quite still.
    float aimU(){return -dragX*1.25f+.05f*(float)Math.sin(elapsed*1.9);}
    float aimV(){return -1.5f+dragY*2.2f+.045f*(float)Math.sin(elapsed*2.7+1);}
    boolean wouldHit(int nut){return nutHits[nut]<2&&Math.hypot(aimU()-nutU[nut],aimV()-nutV[nut])<REACH;}
    /** What is left of the time in which the second hit counts, 1 to 0. */
    float nutRemaining(int nut){return nutHits[nut]==1?Math.max(0,1-nutAge[nut]/COCONUT_RESET):0;}

    private void coconuts(float dt){
        boolean falling=false;
        for(int i=0;i<nutHits.length;i++){
            if(nutHits[i]==1&&(nutAge[i]+=dt)>COCONUT_RESET){nutHits[i]=0;nutAge[i]=0;}
            if(nutHits[i]==2&&nutFall[i]<1){nutFall[i]=Math.min(1,nutFall[i]+dt*(.4f+2.6f*nutFall[i]));falling|=nutFall[i]<1;}
        }
        if(flying){
            float before=flight;
            flight+=dt/FLIGHT;
            if(before<1&&flight>=1)for(int i=0;i<nutHits.length;i++){
                if(nutHits[i]>=2||Math.hypot(stoneU-nutU[i],stoneV-nutV[i])>=REACH)continue;
                nutAge[i]=0;
                if(++nutHits[i]==2){total++;falling=true;}
            }
            if(flight>=PAST)flying=false;
        }
        if(total>=NUTS){if(!falling&&!flying)finished=won=true;}
        else if(throwsLeft()<=0&&!flying&&!falling){finished=true;won=total>0;}
    }

    // ---- the rod: u and v are shares of the pool, as Pool.worldX and worldY take them

    static final int CAST=0, WAIT=1, BITE=2, REEL=3;
    int phase=CAST;
    float bobU,bobV,fishU,fishV,fishTurn;
    /** The fish is on the hook; how much of the line is in, and how hard it pulls (red from RED). */
    public boolean hooked;
    float reeled,tension,strain;
    static final float RED=.8f;
    private static final float CAST_TIME=.9f, BITE_TIME=1.35f, SNAP=.9f;
    boolean missedHook,tooEarly,snapped;
    private float phaseTime,biteIn,biteWait;

    private void wait(float seconds){biteIn=biteWait=seconds;fishTurn=random.nextFloat()*6.28f;}
    /** The bobber goes under: 0 floats, 1 is gone. */
    float dip(){
        if(phase==BITE)return .75f+.25f*(float)Math.sin(elapsed*17);
        if(phase!=WAIT)return phase==REEL?1:0;
        // A nibble or two before the real bite.
        float nibble=(float)Math.sin(elapsed*3.1f)*(biteIn<1.6f?1:.3f);
        return nibble>.8f?(nibble-.8f)*1.6f:0;
    }
    float castFlight(){return phase==CAST?Math.min(1,phaseTime/CAST_TIME):1;}
    /** How hard the fish fights just now, 0 to 1. */
    float fight(){return .5f+.5f*(float)Math.sin(elapsed*1.7f+reward)*(float)Math.sin(elapsed*.9f);}
    int rodSecondsLeft(){return (int)Math.ceil(Math.max(0,ROD_TIME-elapsed));}
    boolean rodTimeExpired(){return tool==ROD&&elapsed>=ROD_TIME;}

    private void rod(float dt){
        phaseTime+=dt;
        if(phase==CAST&&phaseTime>=CAST_TIME)next(WAIT);
        else if(phase==WAIT){
            biteIn-=dt;
            float near=Math.max(0,biteIn/biteWait),away=.1f+.7f*near;
            fishTurn+=dt*(1.1f+.8f*(1-near));
            fishU=bobU+away*(float)Math.cos(fishTurn);fishV=bobV+away*(float)Math.sin(fishTurn);
            if(biteIn<=0){next(BITE);missedHook=tooEarly=false;}
        }else if(phase==BITE){
            fishU=bobU;fishV=bobV;
            if(phaseTime>=BITE_TIME){next(WAIT);missedHook=true;wait(between(1.8f,3.4f));}
        }else if(phase==REEL){
            float pull=fight();
            tension+=dt*(held?.30f+.55f*pull:-.85f);
            tension=Math.max(0,Math.min(1,tension));
            reeled+=dt*(held?.20f-.07f*pull:-.035f);
            reeled=Math.max(0,reeled);
            strain=Math.max(0,strain+(tension>=RED+.1f?dt:-dt*1.5f));
            fishTurn+=dt*(1.5f+2*pull);
            fishU=bobU+.12f*(float)Math.sin(fishTurn);fishV=bobV+.12f*(float)Math.cos(fishTurn*.8f);
            if(reeled>=1){finished=won=true;return;}
            if(strain>=SNAP){snapped=true;hooked=false;finished=true;return;}
        }
        if(elapsed>=ROD_TIME)finished=true;
    }
    private void next(int phase){this.phase=phase;phaseTime=0;}

    // ---- the net: the same shares of the pool

    final float[] shoalU=new float[SHOAL],shoalV=new float[SHOAL],shoalTurn=new float[SHOAL],shoalFright=new float[SHOAL];
    final boolean[] caught=new boolean[SHOAL];
    private float shoalStart;
    /** The net is thrown and then hauled in. */
    public boolean dropping;
    float castU,castV,castR;
    int caughtNow;
    static final float NARROW=.14f, WIDE=.40f, OPENING=1.15f, NET_FLIGHT=.5f, HAUL=2.6f;

    float netR(){
        if(!held)return NARROW;
        float open=Math.min(1,heldFor/OPENING);
        // The arms tire: a net held open too long sags again.
        float sag=Math.max(0,Math.min(1,(heldFor-OPENING-1.2f)/2.4f));
        return NARROW+(WIDE-NARROW)*(open*(2-open))*(1-.55f*sag);
    }
    float netU(){return share(dragX,dragY)*dragX;}
    float netV(){return share(dragX,dragY)*dragY;}
    private static float share(float x,float y){return 1.05f-.2f*(float)Math.min(1,Math.hypot(x,y));}
    boolean landed(){return dropping&&flight>=1;}
    /** 0 while it lies on the water, 1 when it is back in his hands. */
    float hauled(){return dropping?Math.max(0,Math.min(1,(flight-1.5f)/(HAUL-1.5f))):0;}

    private float shoalAngle(int fish){return elapsed*.55f+fish%2*(float)Math.PI+shoalStart;}
    private void enter(int fish){
        // They come in on the side of their own shoal, not across the middle.
        double turn=shoalAngle(fish)+between(-.7f,.7f);
        caught[fish]=false;shoalFright[fish]=0;
        shoalU[fish]=1.05f*(float)Math.cos(turn);shoalV[fish]=1.05f*(float)Math.sin(turn);
        shoalTurn[fish]=(float)(turn+Math.PI);
    }
    private void net(float dt){
        for(int i=0;i<SHOAL;i++){
            if(caught[i])continue;
            // Two shoals circle the pool on opposite sides, each fish on its own small path.
            float t=shoalAngle(i),own=i*1.26f+elapsed*.9f,away=.62f+.12f*(float)Math.sin(elapsed*.7f+i%2*2);
            float wantU=away*(float)Math.cos(t)+.24f*(float)Math.cos(own),wantV=away*(float)Math.sin(t)+.22f*(float)Math.sin(own*1.1f);
            float du=wantU-shoalU[i],dv=wantV-shoalV[i];
            shoalFright[i]=Math.max(0,shoalFright[i]-dt);
            if(shoalFright[i]>0){du=shoalU[i]*1.4f;dv=shoalV[i]*1.4f;}
            float mix=Math.min(1,dt*1.5f),mu=du*mix,mv=dv*mix,step=(float)Math.hypot(mu,mv),most=dt*.75f;
            if(step>most){mu*=most/step;mv*=most/step;}
            shoalU[i]+=mu;shoalV[i]+=mv;
            float far=(float)Math.hypot(shoalU[i],shoalV[i]);
            if(far>1.05f){shoalU[i]*=1.05f/far;shoalV[i]*=1.05f/far;}
            if(step>1e-5f)shoalTurn[i]+=(float)Math.IEEEremainder(Math.atan2(mv,mu)-shoalTurn[i],Math.PI*2)*Math.min(1,dt*6);
        }
        if(!dropping)return;
        float before=flight;
        flight+=dt/NET_FLIGHT;
        if(before<1&&flight>=1)for(int i=0;i<SHOAL;i++){
            if(caught[i])continue;
            if(Math.hypot(shoalU[i]-castU,shoalV[i]-castV)<=castR){caught[i]=true;caughtNow++;total++;}
            else shoalFright[i]=.8f;
        }
        if(flight<HAUL)return;
        dropping=false;
        if(total>=FISH)finished=won=true;
        else if(attempts>=CASTS)finished=true;
        else for(int i=0;i<SHOAL;i++)if(caught[i])enter(i);
    }
}
