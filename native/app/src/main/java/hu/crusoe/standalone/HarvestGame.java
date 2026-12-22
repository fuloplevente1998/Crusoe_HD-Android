package hu.crusoe.standalone;

import java.util.Random;

/** Independent touch-game simulation. Coordinates are 720 x 640 logical units. */
public final class HarvestGame {
    public static final int COCONUT=3, ROD=14, NET=83, BOW=81;
    private static final float STICK_DEAD_ZONE=.18f;
    private static final float GRAVITY=600;
    static final float LAUNCH_X=54, LAUNCH_Y=580;
    private static final float ROD_TIME=45, COCONUT_RESET=11;
    static final float ARROW_TIP=25;
    public final int tool,targetTile,targetItem,reward;
    record Quarry(int tile,int item) {}
    private Quarry other;
    private boolean hitOther;
    static final float OTHER_Y=460;
    void includeNearby(int tile,int item){other=new Quarry(tile,item);}
    Quarry other(){return other;}
    int hitTile(){return hitOther?other.tile():targetTile;}
    int earnedItem(){return hitOther?other.item():reward;}
    static float otherX(float time){return 222+(float)Math.sin(time*1.1f)*48;}

    public final float[] fishX=new float[7],fishY=new float[7],fishSpeed=new float[7];
    public final boolean[] caught=new boolean[7];
    public float hookX=360,hookY=70,netY=-40,animalX=460,animalY=370;
    public float arrowX=54,arrowY=580,arrowVX,arrowVY,angle=70,power=40,elapsed;
    public final float[] coconutX,coconutY,coconutFall,coconutAge;
    public final int[] coconutHits;
    private final boolean[] hitThisShot;
    public int attempts,total;
    public boolean hooked,dropping,flying,finished,won;
    boolean missedHook;
    record ShotPoint(float x,float y,boolean descending,boolean hit) {}
    private final Random random;
    private final int[] species={40,56,57,58};

    public HarvestGame(int tool,int tile,int item,long seed){this(tool,tile,item,seed,1);}
    /** Spot quality 0 = poor, 1 = average, 2 = rich; only the rod uses it. */
    public HarvestGame(int tool,int tile,int item,long seed,int spotQuality){
        this.tool=tool;targetTile=tile;targetItem=item;random=new Random(seed);
        reward=tool==ROD?rodCatch(spotQuality,random):tool==NET?new int[]{59,60,2}[random.nextInt(3)]:tool==COCONUT?1:item;
        resetFish();
        int count=tool==COCONUT?5+random.nextInt(3):0;
        coconutX=new float[count];coconutY=new float[count];
        coconutFall=new float[count];coconutAge=new float[count];
        coconutHits=new int[count];hitThisShot=new boolean[count];
        // Spread the two staggered rows across the crowns, within legal throwing range.
        for(int i=0;i<count;i++){
            coconutX[i]=240+350f*i/(count-1)+random.nextFloat()*12-6;
            coconutY[i]=180+(i%2)*45+random.nextFloat()*24;
        }
    }
    /** Catch tables: brown 40, blue 56, yellow 57 and puffer 58. Average keeps the original even odds. */
    public static int rodCatchForTest(int quality,Random random){return rodCatch(quality,random);}
    static int rodCatch(int quality,Random random){
        int roll=random.nextInt(100);
        if(quality<=0)return roll<60?40:roll<85?56:roll<95?57:58;
        if(quality>=2)return roll<10?40:roll<35?56:roll<65?57:58;
        return new int[]{40,56,57,58}[roll%4];
    }
    public boolean isBallistic(){return tool==BOW||tool==COCONUT;}
    /** Continuous original-style directional input; releasing the stick retains the aim. */
    public void steer(float horizontal,float vertical,float delta){
        if(finished||!Float.isFinite(horizontal)||!Float.isFinite(vertical)||!Float.isFinite(delta)||delta<=0)return;
        float length=(float)Math.hypot(horizontal,vertical);
        if(length<=STICK_DEAD_ZONE)return;
        // Smooth take-up near centre without changing the direction or full-stick speed.
        float travel=(Math.min(1,length)-STICK_DEAD_ZONE)/(1-STICK_DEAD_ZONE);
        float gain=travel*(.4f+.6f*travel)/length;
        horizontal*=gain;
        vertical*=gain;
        float dt=Math.min(.1f,delta);
        if(isBallistic())aim(angle+horizontal*50*dt,power-vertical*36*dt);
        else if(tool==ROD)moveHook(hookX+horizontal*250*dt,hookY+vertical*250*dt);
    }
    private void resetFish(){
        for(int i=0;i<7;i++){
            fishX[i]=60+random.nextFloat()*600;fishY[i]=130+i*64;
            fishSpeed[i]=(i%2==0?1:-1)*(65+random.nextFloat()*65);caught[i]=false;
        }
    }
    public void moveHook(float x,float y){
        if(finished||tool!=ROD||!Float.isFinite(x)||!Float.isFinite(y))return;
        hookX=Math.max(40,Math.min(680,x));hookY=Math.max(35,Math.min(595,y));
        if(hooked&&hookY<=65){finished=won=true;}
    }
    boolean canHookFish(){
        return tool==ROD&&!finished&&!hooked
            &&Math.abs(hookX-fishX[0])<42&&Math.abs(hookY-fishY[0])<32;
    }
    int rodSecondsLeft(){return (int)Math.ceil(Math.max(0,ROD_TIME-elapsed));}
    boolean rodTimeExpired(){return tool==ROD&&elapsed>=ROD_TIME;}
    float coconutHitRemaining(int target){
        return coconutHits[target]==1?Math.max(0,1-coconutAge[target]/COCONUT_RESET):0;
    }
    public void action(){
        if(finished)return;
        if(tool==ROD){
            if(hooked){moveHook(hookX,hookY-95);return;}
            // The rod has one fish, as in the original hook-and-reel game.
            hooked=canHookFish();
            missedHook=!hooked;
        }else if(tool==NET){
            if(dropping)return;attempts++;netY=-40;dropping=true;
        }else if(isBallistic()&&!flying&&attempts<10&&!(tool==COCONUT&&total>=5)){
            attempts++;flying=true;arrowX=LAUNCH_X;arrowY=LAUNCH_Y;
            java.util.Arrays.fill(hitThisShot,false);
            arrowVX=horizontalVelocity();arrowVY=verticalVelocity();
        }
    }
    public void aim(float degrees,float strength){
        if(!Float.isFinite(degrees)||!Float.isFinite(strength)||flying)return;
        if(finished)return;
        angle=Math.max(10,Math.min(85,degrees));power=Math.max(40,Math.min(100,strength));
    }
    public void update(float delta){
        if(finished||!Float.isFinite(delta)||delta<=0)return;
        float remaining=Math.min(delta,.1f);
        while(remaining>0&&!finished){float dt=Math.min(.01f,remaining);remaining-=dt;step(dt);}
    }

    private float horizontalVelocity(){return (float)Math.cos(Math.toRadians(angle))*(330+power*5);}
    private float verticalVelocity(){return -(float)Math.sin(Math.toRadians(angle))*(330+power*5);}
    private static float targetX(float time){return 460+(float)Math.sin(time*.7)*95;}
    static float tipOffset(float axis,float vx,float vy){return axis*ARROW_TIP/(float)Math.hypot(vx,vy);}

    private boolean bowHit(float x,float y,float vx,float vy,float targetX,float targetY){
        if(vy<=0)return false;
        float dx=(x+tipOffset(vx,vx,vy)-targetX)/52;
        float dy=(y+tipOffset(vy,vx,vy)-targetY)/40;
        return dx*dx+dy*dy<=1;
    }

    ShotPoint bowPreview(float seconds){
        float vx=horizontalVelocity(),vy=verticalVelocity()+GRAVITY*seconds;
        float x=LAUNCH_X+vx*seconds;
        float y=LAUNCH_Y+(verticalVelocity()+GRAVITY*seconds/2)*seconds;
        return new ShotPoint(x+tipOffset(vx,vx,vy),y+tipOffset(vy,vx,vy),vy>0,
            bowHit(x,y,vx,vy,targetX(elapsed+seconds),animalY)
                ||other!=null&&bowHit(x,y,vx,vy,otherX(elapsed+seconds),OTHER_Y));
    }
    ShotPoint coconutPreview(float seconds){
        float x=LAUNCH_X+horizontalVelocity()*seconds;
        float y=LAUNCH_Y+(verticalVelocity()+GRAVITY*seconds/2)*seconds;
        for(int i=0;i<coconutHits.length;i++){
            if(coconutHits[i]<2&&coconutHit(x,y,i))return new ShotPoint(x,y,false,true);
        }
        return new ShotPoint(x,y,false,false);
    }
    private boolean coconutHit(float x,float y,int target){
        return Math.hypot(x-coconutX[target],y-coconutY[target])<23;
    }
    private void step(float dt){
        elapsed+=dt;
        if(isBallistic()){
            if(tool==BOW)animalX=targetX(elapsed);
            else updateCoconuts(dt);
            if(flying){
                arrowVY+=GRAVITY*dt;arrowX+=arrowVX*dt;
                arrowY+=(arrowVY-GRAVITY*dt/2)*dt;
                if(tool==BOW){
                    hitOther=other!=null&&bowHit(arrowX,arrowY,arrowVX,arrowVY,otherX(elapsed),OTHER_Y);
                    if(hitOther||bowHit(arrowX,arrowY,arrowVX,arrowVY,animalX,animalY))finished=won=true;
                }
                else if(tool==COCONUT)for(int i=0;i<coconutHits.length;i++){
                    if(coconutHits[i]<2&&!hitThisShot[i]&&coconutHit(arrowX,arrowY,i)){
                        hitThisShot[i]=true;coconutAge[i]=0;if(++coconutHits[i]==2)total++;
                    }
                }
                if(arrowY>640||arrowX>760){flying=false;if(attempts>=10&&!(tool==COCONUT&&total>=5))finished=true;}
            }
            return;
        }
        int count=tool==NET?7:1;
        for(int i=0;i<count;i++)if(!caught[i]&&!(hooked&&i==0)){
            fishX[i]+=fishSpeed[i]*dt;
            if(fishX[i]<35){fishX[i]=35;fishSpeed[i]=Math.abs(fishSpeed[i]);}
            if(fishX[i]>685){fishX[i]=685;fishSpeed[i]=-Math.abs(fishSpeed[i]);}
        }
        if(tool==ROD){if(elapsed>=ROD_TIME)finished=true;return;}
        if(dropping){
            netY+=190*dt;
            for(int i=0;i<7;i++)if(!caught[i]&&Math.abs(fishX[i]-360)<100&&Math.abs(fishY[i]-netY)<27){caught[i]=true;total++;}
            if(netY>620){dropping=false;
                if(total>=10){finished=won=true;}else if(attempts>=5)finished=true;else resetFish();
            }
        }
    }
    private void updateCoconuts(float dt){
        boolean falling=false;
        for(int i=0;i<coconutHits.length;i++){
            if(coconutHits[i]==1){coconutAge[i]+=dt;if(coconutAge[i]>COCONUT_RESET){coconutHits[i]=0;coconutAge[i]=0;}}
            if(coconutHits[i]==2){coconutFall[i]=Math.min(580-coconutY[i],coconutFall[i]+230*dt);if(coconutY[i]+coconutFall[i]<580)falling=true;}
        }
        if(total>=5&&!falling){finished=won=true;}
    }
}
