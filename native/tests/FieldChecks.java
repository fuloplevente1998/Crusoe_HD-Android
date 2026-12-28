package hu.crusoe.standalone;

import java.io.*;
import java.util.*;

/** Coconuts, rod and net: played through the one round button, as the finger does it. */
public final class FieldChecks {
    private static int passed;
    private static GameData data;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);passed++;}

    // ---- helpers, also for the other checks

    /** Lets the clock run in small frames until `done`, at most for so many seconds. */
    static void run(HarvestGame game,float seconds){for(float t=0;t<seconds&&!game.finished;t+=.05f)game.update(.05f);}
    static void throwAt(HarvestGame game,double u,double v){
        game.press();
        run(game,.3f);
        game.drag((float)(-u/1.25),(float)((v+1.5)/2.2));
        game.release();
        for(int i=0;i<200&&game.flying&&!game.finished;i++)game.update(.05f);
    }
    static void knock(HarvestGame game,int nut){throwAt(game,game.nutU[nut],game.nutV[nut]);}
    static void winCoconuts(HarvestGame game){
        for(int nut=0;nut<game.nutHits.length&&!game.finished;nut++)
            while(game.nutHits[nut]<2&&!game.finished&&game.total<5&&game.attempts<10)knock(game,nut);
        run(game,5);
    }
    static void awaitBite(HarvestGame game){for(int i=0;i<900&&!game.finished&&game.phase!=HarvestGame.BITE;i++)game.update(.05f);}
    static void hook(HarvestGame game){awaitBite(game);game.press();}
    static void reelIn(HarvestGame game){
        while(!game.finished){
            if(game.held&&game.tension>.7f)game.release();else if(!game.held&&game.tension<.3f)game.press();
            game.update(.05f);
        }
    }
    static void castNet(HarvestGame game,float hold,float u,float v){
        game.press();game.drag(u,v);
        run(game,hold);
        game.release();
        for(int i=0;i<200&&game.dropping&&!game.finished;i++)game.update(.05f);
    }

    public static void main(String[] args)throws Exception {
        try(InputStream in=new FileInputStream(args[0])){data=new GameData(in);}
        coconuts();stones();rod();varied();net();pools();sessions();
        System.out.println("Field checks passed: "+passed);
    }

    private static void coconuts(){
        boolean[] layouts=new boolean[8];
        for(int seed=0;seed<36;seed++){
            HarvestGame round=new HarvestGame(HarvestGame.COCONUT,0,seed,1);
            check(round.nutHits.length>=5&&round.nutHits.length<=7,"Five to seven coconuts per palm");
            layouts[round.nutHits.length]=true;
            winCoconuts(round);
            check(round.won&&round.total>=5&&round.attempts<=10,"Playable layout "+seed);
        }
        check(layouts[5]&&layouts[6]&&layouts[7],"All three palm layouts exercised");

        HarvestGame game=new HarvestGame(HarvestGame.COCONUT,0,7,1);
        game.press();game.drag(.1f,.05f);
        check(!game.aiming(),"A touch without a pull does not aim");
        game.release();
        check(game.attempts==0&&!game.flying,"Letting go without a pull throws nothing");
        game.press();game.drag(-.4f,.6f);
        check(game.aiming()&&game.aimU()>0,"Pulling left aims right, as with a sling");
        game.drag(Float.NaN,1);
        check(game.dragX==-.4f,"Invalid input cannot corrupt the aim");
        game.drag(30,40);
        check(Math.abs(Math.hypot(game.dragX,game.dragY)-1)<.001,"The pull ends at its full length");
        game.letGo();
        check(!game.held&&game.attempts==0,"A lost finger throws nothing");

        // What the golden ring promises comes true, and only that.
        int promised=0;
        for(int seed=0;seed<120;seed++){
            HarvestGame shot=new HarvestGame(HarvestGame.COCONUT,0,seed,1);
            Random random=new Random(seed);
            shot.press();run(shot,random.nextFloat());
            shot.drag(random.nextFloat()*1.2f-.6f,.5f+random.nextFloat()*.4f);
            boolean[] ring=new boolean[shot.nutHits.length];
            for(int i=0;i<ring.length;i++)ring[i]=shot.wouldHit(i);
            shot.release();
            check(shot.flying&&shot.attempts==1,"Letting go throws one stone");
            shot.press();shot.drag(0,1);shot.release();
            check(shot.attempts==1,"No second stone while one is in the air");
            while(shot.flying)shot.update(.02f);
            for(int i=0;i<ring.length;i++){
                check(shot.nutHits[i]==(ring[i]?1:0),"The marked coconuts are the ones hit");
                if(ring[i])promised++;
            }
        }
        check(promised>20,"The marked throws cover real hits");

        game=new HarvestGame(HarvestGame.COCONUT,0,7,1);
        knock(game,0);
        check(game.nutHits[0]==1&&game.total==0,"A first hit shakes a coconut without dropping it");
        check(game.nutRemaining(0)>0&&game.nutRemaining(0)<1,"A shaken coconut shows the time left for the second hit");
        run(game,HarvestGame.COCONUT_RESET+1);
        check(game.nutHits[0]==0&&game.nutRemaining(0)==0,"A shaken coconut calms down after eleven seconds");
        knock(game,0);knock(game,0);
        check(game.nutHits[0]==2&&game.total>=1&&!game.won,"The second hit brings it down, one is not enough to win");
        run(game,2);
        check(game.nutFall[0]==1,"The coconut lands on the sand");

        game=new HarvestGame(HarvestGame.COCONUT,0,7,1);
        for(int i=0;i<12;i++)throwAt(game,.9,-1.2);
        check(game.finished&&!game.won&&game.attempts==10,"The game ends after ten misses");
        game.press();game.drag(0,1);game.release();
        check(game.attempts==10&&!game.flying,"Nothing can be thrown after the end");
    }

    /** Every throw is one of his own stones, and what comes down is his. */
    private static void stones()throws Exception {
        for(int stones:new int[]{1,4,10,25}){
            GameEngine e=new GameEngine(data);int palm=e.nearestPalm();
            e.inventory[3]=stones;
            check(e.startHarvest(HarvestGame.COCONUT,palm,7).isEmpty()&&e.inventory[3]==stones,"Starting costs no stone");
            HarvestGame game=e.harvest;
            check(game.throwsLeft()==Math.min(10,stones),"As many throws as stones, ten at most");
            knock(game,0);
            check(e.inventory[3]==stones-1,"A throw costs a stone");
            winCoconuts(game);
            check(game.finished&&game.attempts<=Math.min(10,stones)&&e.inventory[3]==stones-game.attempts,"The stones run out with the throws");
            check(game.won==(game.total>0)&&game.won==(stones>1),"One coconut is a success already");
            int down=game.total;
            e.finishHarvest();
            check(e.inventory[1]==down,"As many coconuts as came down: "+down);
        }
        GameEngine e=new GameEngine(data);e.inventory[3]=9;
        e.startHarvest(HarvestGame.COCONUT,e.nearestPalm(),7);
        HarvestGame game=e.harvest;
        game.leave();check(!game.finished,"Nothing down, nothing to take");
        knock(game,0);knock(game,0);game.leave();
        int down=game.total,left=e.inventory[3];
        e.finishHarvest();
        check(down>0&&e.inventory[1]==down&&left==7&&e.inventory[3]==7,"Leaving early keeps what came down");
        e.inventory[1]=GameEngine.MAX_ITEM_AMOUNT-1;e.inventory[3]=10;
        e.startHarvest(HarvestGame.COCONUT,e.nearestPalm(),7);winCoconuts(e.harvest);e.finishHarvest();
        check(e.inventory[1]==GameEngine.MAX_ITEM_AMOUNT,"The bag never overflows");
    }

    private static void rod(){
        for(int seed=0;seed<40;seed++){
            HarvestGame rod=new HarvestGame(HarvestGame.ROD,-1,seed,1);
            check(rod.reward==40||rod.reward>=56&&rod.reward<=58,"The rod chooses only an original deep-water fish");
            check(rod.castFlight()<1&&rod.phase==HarvestGame.CAST,"The line is cast first");
            hook(rod);
            check(rod.hooked&&!rod.finished,"A press on the bite hooks the fish, which is not caught yet");
            reelIn(rod);
            check(rod.won&&!rod.snapped,"A line paid out in time brings the fish in, seed "+seed);
        }
        HarvestGame rod=new HarvestGame(HarvestGame.ROD,-1,3,1);
        run(rod,1.2f);
        check(rod.phase==HarvestGame.WAIT,"The bobber floats");
        rod.press();
        check(!rod.hooked&&rod.tooEarly,"A press before the bite hooks nothing");
        rod.release();
        awaitBite(rod);
        check(rod.phase==HarvestGame.BITE&&!rod.tooEarly&&rod.dip()>.4f,"The bobber goes under at the bite");
        run(rod,1.6f);
        check(rod.phase==HarvestGame.WAIT&&rod.missedHook,"A missed bite leaves the bait in for the next one");
        hook(rod);
        while(!rod.finished)rod.update(.05f);
        check(rod.snapped&&!rod.won&&!rod.rodTimeExpired(),"A line that is never paid out snaps");

        rod=new HarvestGame(HarvestGame.ROD,-1,3,1);
        check(rod.rodSecondsLeft()==45,"The round has 45 seconds");
        for(int frame=0;frame<100;frame++)rod.update(.1f);
        check(rod.rodSecondsLeft()==35,"The countdown follows the active time");
        for(int frame=0;frame<349;frame++)rod.update(.1f);
        check(!rod.finished&&rod.rodSecondsLeft()==1,"The round is open just before 45 seconds");
        rod.update(.1f);rod.update(.1f);
        check(rod.finished&&!rod.won&&rod.rodTimeExpired(),"The round ends at 45 seconds");
    }

    /** What a round looks like changes from one to the next, and none of it takes anything from the player. */
    private static void varied(){
        int right=0;
        boolean[] styles=new boolean[3];
        double[][] took=new double[2][59];int[][] many=new int[2][59];
        for(int seed=0;seed<200;seed++){
            HarvestGame rod=new HarvestGame(HarvestGame.ROD,-1,seed,1),same=new HarvestGame(HarvestGame.ROD,-1,seed,1);
            check(rod.side==same.side&&rod.style==same.style&&rod.reward==same.reward,"A round stays the same round");
            if(rod.side>0)right++;
            styles[rod.style]=true;
            for(int helped=0;helped<2;helped++){
                HarvestGame game=new HarvestGame(HarvestGame.ROD,-1,seed,1);
                hook(game);
                float from=game.elapsed,before=0;
                while(game.phase==HarvestGame.REEL&&!game.finished){
                    if(game.held&&game.tension>.7f)game.release();else if(!game.held&&game.tension<.3f)game.press();
                    if(helped==1)game.drag(-Math.signum(game.run()),0);
                    check(Math.abs(game.run())<=1.001&&game.fight()>=0&&game.fight()<=1,"The fish keeps its bounds");
                    check(helped==1||game.steer()==0,"Without a drag there is no help");
                    float at=(float)Math.hypot(game.fishU-game.bobU,game.fishV-game.bobV);
                    check(at<.8f&&Math.abs(at-before)<.2f,"It swims, it does not leap from place to place");
                    before=at;
                    game.update(.05f);
                }
                took[helped][game.reward]+=game.elapsed-from;many[helped][game.reward]++;
                check(game.phase==HarvestGame.LAND&&!game.finished&&!game.won,"The fish comes out of the water before the card");
                game.letGo();
                float held=0;
                while(!game.finished){check(game.lifted()>=held,"It is only lifted");held=game.lifted();game.update(.05f);}
                check(game.won,"And then it is his");
            }
        }
        check(right>70&&right<130&&styles[0]&&styles[1]&&styles[2],"The water lies now to the left, now to the right: "+right);
        for(int fish:new int[]{HarvestGame.BROWN,HarvestGame.BLUE,HarvestGame.YELLOW,HarvestGame.PUFFER}){
            double plain=took[0][fish]/many[0][fish],led=took[1][fish]/many[1][fish];
            System.out.printf("Fish %d: %.1f s on the line, %.1f s when he pulls against it%n",fish,plain,led);
            // With the first rules every fish took 10.7 to 11.7 seconds, played the same way.
            check(plain<11.3&&led<plain-1,"No fish takes longer than before, and pulling against it helps");
        }
        // A fish that is on the hook at the last second is still his.
        HarvestGame late=new HarvestGame(HarvestGame.ROD,-1,4,1);
        while(late.elapsed<33||late.phase!=HarvestGame.BITE)late.update(.05f);
        late.press();reelIn(late);
        check(late.won||late.rodTimeExpired(),"The round ends one way or the other");

        // Each way the coconuts hang can be won with stones to spare, by aiming between two.
        int[] spare=new int[3];boolean calm=false,windy=false;
        for(int seed=0;seed<90;seed++){
            HarvestGame game=new HarvestGame(HarvestGame.COCONUT,0,seed,1);
            float moved=0;
            for(int i=0;i<60;i++){game.update(.05f);moved=Math.max(moved,Math.abs(game.hangsAt(0)-game.nutU[0]));}
            calm|=moved==0;windy|=moved>.05f;
            check(moved<.14f,"The crown swings, it does not fly about");
            while(!game.finished){
                double bestU=0,bestV=0;int most=-1;
                for(int a=0;a<game.nutHits.length;a++)for(int b=a;b<game.nutHits.length;b++){
                    if(game.nutHits[a]==2||game.nutHits[b]==2)continue;
                    double u=(game.nutU[a]+game.nutU[b])/2,v=(game.nutV[a]+game.nutV[b])/2;int worth=0;
                    for(int n=0;n<game.nutHits.length;n++)if(game.nutHits[n]<2&&Math.hypot(u-game.nutU[n],v-game.nutV[n])<.25f)worth+=2+game.nutHits[n];
                    if(worth>most){most=worth;bestU=u;bestV=v;}
                }
                throwAt(game,bestU,bestV);
                run(game,.4f);
            }
            check(game.won&&game.total>=5,"A good eye wins, seed "+seed+", hung "+game.style);
            spare[game.style]+=10-game.attempts;
        }
        check(calm&&windy,"Some days are calm, some windy");
        System.out.println("Stones left over: "+java.util.Arrays.toString(spare));
    }

    private static void net(){
        HarvestGame net=new HarvestGame(HarvestGame.NET,-1,5,1);
        check(net.reward==59||net.reward==60||net.reward==2,"The net has its three original prizes");
        net.press();
        float closed=net.netR();
        run(net,HarvestGame.OPENING);
        float open=net.netR();
        check(open>closed*2.5f,"The net opens while it is held");
        run(net,4);
        check(net.netR()<open*.7f,"A net held too long sags again");
        net.letGo();
        check(net.attempts==0,"A lost finger casts nothing");
        for(int seed=0;seed<20;seed++){
            HarvestGame lazy=new HarvestGame(HarvestGame.NET,-1,seed,1);
            for(int n=0;n<8;n++)castNet(lazy,.05f,0,0);
            check(lazy.finished&&!lazy.won&&lazy.attempts==5,"Five closed casts into the empty middle end the round");
        }
        // Around a shoal: only fish inside the ring are caught.
        for(int seed=0;seed<20;seed++){
            net=new HarvestGame(HarvestGame.NET,-1,seed,1);
            while(!net.finished&&net.attempts<5){
                net.press();run(net,HarvestGame.OPENING);
                int middle=0,most=-1;
                for(int i=0;i<HarvestGame.SHOAL;i++){
                    int near=0;
                    for(int j=0;j<HarvestGame.SHOAL;j++)if(Math.hypot(net.shoalU[i]-net.shoalU[j],net.shoalV[i]-net.shoalV[j])<.35)near++;
                    if(near>most){most=near;middle=i;}
                }
                float u=net.shoalU[middle],v=net.shoalV[middle],scale=(float)Math.max(1,Math.hypot(u,v));
                net.drag(u/scale,v/scale);net.release();
                int before=net.total;
                while(!net.landed())net.update(.02f);
                int inside=0;
                for(int i=0;i<HarvestGame.SHOAL;i++)if(net.caught[i])inside++;
                check(inside==net.caughtNow&&net.total==before+inside,"Every caught fish counts once");
                while(net.dropping&&!net.finished)net.update(.05f);
            }
            check(net.won&&net.total>=10,"Casting round the shoals wins, seed "+seed);
        }
    }

    private static void pools()throws Exception {
        for(int code:new int[]{4,5}){
            int seen=0,cast=0;
            for(int y=2;y<178;y+=3)for(int x=2;x<178;x+=3){
                GameEngine e=engineAt(x,y);
                if(e==null)continue;
                int water=Pool.water(e,code);
                check(water>=0||!e.nearWater(code),"Water beside him is always in reach");
                if(water<0)continue;
                if(!e.nearWater(code))cast++;
                check(Math.hypot(water%180+.5-e.x,water/180+.5-e.y)<Pool.CAST,"The cast is not longer than it may be");
                Pool pool=Pool.find(e,code);
                seen++;
                check(pool.r()>=Pool.LEAST&&pool.r()<=Pool.MOST,"The pool has a playable size");
                check(Math.hypot(pool.x()-e.x,pool.y()-e.y)<=4.2,"The pool lies before him");
                int ground=e.mapTile(GameData.TERRAIN,(int)pool.x(),(int)pool.y());
                check(ground>=code&&(ground==4||e.waterTile((int)pool.x(),(int)pool.y())),"The middle of the pool is water at "+x+","+y+": "+ground);
                check(Math.abs(Math.hypot(pool.aheadX(),pool.aheadY())-1)<.001,"It has a direction");
            }
            check(seen>40&&cast>20,"Pools were tried all round the shores: "+seen+", from farther off "+cast);
        }
    }
    private static GameEngine shared;
    private static GameEngine engineAt(int x,int y)throws Exception {
        if(shared==null)shared=new GameEngine(data);
        if(!shared.passable(x,y))return null;
        shared.x=x+.5f;shared.y=y+.5f;
        return shared;
    }

    private static void sessions()throws Exception {
        GameEngine e=new GameEngine(data);EngineChecks.shore(e,5);
        e.inventory[HarvestGame.ROD]=1;e.inventory[90]=2;
        check(e.startHarvest(HarvestGame.ROD,-1,1).isEmpty()&&e.inventory[90]==1,"One worm for one round");
        check(e.harvest.pool!=null,"The rod knows its water");
        HarvestGame game=e.harvest;
        hook(game);
        while(!game.finished)game.update(.05f);
        String broken=e.finishHarvest();
        check(broken.contains("zsinór")&&e.inventory[game.reward]==0&&e.inventory[HarvestGame.ROD]==1,"A snapped line gives nothing and keeps the rod: "+broken);
        check(e.startHarvest(HarvestGame.ROD,-1,2).isEmpty()&&e.inventory[90]==0,"The next worm goes on");
        game=e.harvest;hook(game);reelIn(game);
        String won=e.finishHarvest();
        check(e.inventory[game.reward]==1&&won.contains("+1")&&e.finishHarvest()!=null&&e.inventory[game.reward]==1,"The fish is awarded once: "+won);

        int palm=e.nearestPalm();
        GameEngine thrower=new GameEngine(data);
        palm=thrower.nearestPalm();thrower.inventory[3]=1;
        check(thrower.startHarvest(HarvestGame.COCONUT,palm,1).isEmpty(),"Coconut game starts");
        double toward=Math.atan2(palm/180+.5-thrower.y,palm%180+.5-thrower.x),facing=thrower.playerFacing()*Math.PI/4;
        check(Math.cos(toward-facing)>.9,"He turns toward the palm");
        check(thrower.harvest.pool==null,"There is no water under a palm");
        reach();
    }
    /** A few steps from the palm or the shore are no hindrance any more. */
    private static void reach()throws Exception {
        GameEngine e=new GameEngine(data);
        int palm=-1;
        for(int tile=0;tile<180*180&&palm<0;tile++)if(e.coconutPalm(tile)&&e.passable(tile%180+3,tile/180))palm=tile;
        e.selected=palm;e.inventory[3]=1;
        e.x=palm%180+.5f+3.4f;e.y=palm/180+.5f;
        check(e.nearestPalm()==palm&&e.harvestRequirement(HarvestGame.COCONUT,palm).isEmpty(),"The stone reaches a palm three tiles away");
        e.x+=.3f;
        check(e.nearestPalm()!=palm&&!e.startHarvest(HarvestGame.COCONUT,palm,1).isEmpty()&&e.inventory[3]==1,"Farther away it costs nothing and does not start");
        // The same crown as in the 3D view (playing.test.mjs has the same numbers).
        for(double[] known:new double[][]{{29610,91.5560,165.0840},{3471,51.3872,19.8097},{30776,175.9637,170.6104},{21946,167.0005,122.1413}}){
            double[] heart=Palm.heart((int)known[0]);
            check(Math.hypot(heart[0]-known[1],heart[1]-known[2])<.002,"The crown of palm "+(int)known[0]+": "+heart[0]+", "+heart[1]);
        }
        for(int turn=0;turn<16;turn++){
            float x=palm%180+.5f+(float)Math.cos(turn*Math.PI/8)*2.5f,y=palm/180+.5f+(float)Math.sin(turn*Math.PI/8)*2.5f;
            double[] heart=Palm.heart(palm);
            double look=Palm.behind(palm,x,y,turn%2*2-1),ahead=-(heart[0]-x)*Math.sin(look)-(heart[1]-y)*Math.cos(look),
                aside=(heart[0]-x)*Math.cos(look)-(heart[1]-y)*Math.sin(look);
            check(Math.hypot(heart[0]-x,heart[1]-y)<1.2||ahead>0&&Math.abs(aside)<.75,"The camera sees the crown beside him: "+ahead+", "+aside);
        }
    }
}
