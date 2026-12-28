package hu.crusoe.standalone;

import java.io.*;
import java.util.*;

/** The bow and the blows in the world: Combat with the real map and the real animals. */
public final class CombatChecks {
    private static final int BOW=HarvestGame.BOW, ARROWS=Combat.ARROWS;
    private static int passed;
    private static GameData data;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);passed++;}

    private static boolean open(GameEngine e,int x,int y){
        for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=8;dx++)if(!e.passable(x+dx,y+dy))return false;
        return true;
    }
    /** An empty, open field with one animal `away` tiles to the right of him. */
    static GameEngine field(int item,int away)throws Exception {
        GameEngine e=new GameEngine(data);
        Arrays.fill(e.objects,(byte)0);
        for(int y=4;y<170;y++)for(int x=4;x<165;x++)if(open(e,x,y)){
            e.x=x+.5f;e.y=y+.5f;
            e.objects[y*180+x+away]=(byte)(item+1);
            return e;
        }
        throw new AssertionError("No open field");
    }
    static int beast(GameEngine e,int item){return e.findObject(item);}
    static void arm(GameEngine e,int bundles){e.inventory[BOW]=1;e.inventory[ARROWS]=bundles;}
    /** Lets only the fight run, so that the animals stand still. */
    static void wait(GameEngine e,float seconds){for(float t=0;t<seconds;t+=.05f)e.combat.update(.05f);}
    /** One arrow, drawn for so many seconds; share 0 lands in the middle of the ring, 1 on its edge. */
    static boolean shoot(GameEngine e,int tile,float drawn,float share){
        if(!e.combat.draw(tile))return false;
        wait(e,drawn);
        boolean shot=e.combat.release(0,share);
        for(int i=0;i<60&&e.combat.flight>=0;i++)e.combat.update(.02f);
        return shot;
    }
    private static void live(GameEngine e,float seconds){for(float t=0;t<seconds;t+=.05f)e.update(.05f,0,0);}

    public static void main(String[] args)throws Exception {
        try(InputStream in=new FileInputStream(args[0])){data=new GameData(in);}
        bow();foundAgain();arrows();prey();settling();blows();frightened();saved();
        System.out.println("Combat checks passed: "+passed);
    }

    private static void bow()throws Exception {
        GameEngine e=field(4,4);
        int goat=beast(e,4);
        check(!e.combat.draw(goat),"No bow, no shot");
        e.inventory[BOW]=1;
        check(!e.combat.armed()&&!e.combat.draw(goat),"No arrows, no shot");
        arm(e,1);
        check(e.combat.arrows()==10,"A bundle is ten arrows");
        check(e.combat.prey()==goat&&e.combat.draw(goat),"The goat can be aimed at");
        check(e.combat.pace()==.5f,"He walks slower with the drawn bow");
        float wide=e.combat.ring();
        wait(e,Combat.FULL);
        float tight=e.combat.ring();
        check(wide>.9f&&tight<.3f&&e.combat.strain()==1,"The ring closes: "+wide+" to "+tight);
        wait(e,3.5f);
        check(e.combat.ring()>tight+.2f,"The arms tire and the ring opens again");
        e.combat.letGo();
        check(e.combat.arrows()==10&&e.combat.pace()==1&&e.combat.shots==0,"A lowered bow keeps the arrow");
        check(!shoot(e,goat,.1f,0)&&e.combat.arrows()==10,"A hardly drawn bow does not shoot");

        check(shoot(e,goat,1.1f,0)&&e.combat.arrows()==9&&e.combat.hits==1,"A full draw hits");
        check(e.combat.downed==goat,"A goat falls to one full arrow");
        e=field(4,4);arm(e,1);goat=beast(e,4);
        check(shoot(e,goat,.6f,0)&&e.combat.downed<0&&e.combat.vigour(goat)==.5f,"A weak arrow only wounds it");
        check(shoot(e,goat,.6f,0)&&e.combat.downed==goat,"The second one brings it down");
        e=field(4,4);arm(e,1);goat=beast(e,4);
        check(shoot(e,goat,.3f,1)&&e.combat.misses==1&&e.combat.downed<0,"An arrow from the edge of a wide ring goes wide");
        check(e.combat.scared(goat)&&e.combat.lost.size()==1&&e.objectAt(goat)==4,"The missed goat takes fright, and the arrow stands in the ground");

        e=field(4,7);arm(e,1);
        check(e.combat.prey()==beast(e,4)&&e.combat.draw(beast(e,4)),"Seven tiles away the bow still reaches");
        e=field(4,8);arm(e,1);
        check(e.combat.prey()<0&&!e.combat.draw(beast(e,4)),"What a standing phone does not show is no target");
        // However he shoots, a steady full draw at close range never misses.
        for(int i=0;i<=10;i++){
            e=field(4,2);arm(e,1);
            check(shoot(e,beast(e,4),1.2f,i/10f)&&e.combat.hits==1,"A steady arrow hits at two tiles");
        }
        Map<Integer,Integer> needed=Map.of(4,1,41,1,51,1,48,1,44,2,49,2,43,3,42,4);
        for(var each:needed.entrySet()){
            e=field(each.getKey(),3);arm(e,1);
            int count=0;
            while(e.combat.downed<0&&count<9){shoot(e,beast(e,each.getKey()),1.1f,0);count++;}
            int whole=each.getValue();
            check(count==(whole>1?whole-1:1),data.items[each.getKey()].name+" falls to "+count+" full arrows when the first one comes as a surprise");
            // One that has seen him takes as many as ever.
            e=field(each.getKey(),3);arm(e,1);
            int beast=beast(e,each.getKey());
            check(e.combat.unaware(beast),"Nobody has seen him yet");
            for(int i=0;i<40&&e.combat.unaware(beast);i++){e.x+=i%2==0?.25f:-.25f;e.wary.update(.05f);}
            beast=beast(e,each.getKey());
            check(!e.combat.unaware(beast),"Running about is noticed");
            count=0;
            while(e.combat.downed<0&&count<9){shoot(e,beast(e,each.getKey()),1.1f,0);count++;}
            check(count==whole,data.items[each.getKey()].name+" falls to "+count+" full arrows");
        }
    }

    /** What went wide can be picked up again, and never makes more arrows than there were. */
    private static void foundAgain()throws Exception {
        GameEngine e=field(42,3);arm(e,1);
        int beast=beast(e,42);
        for(int i=0;i<4;i++)check(shoot(e,beast,.3f,1),"Shot "+i);
        check(e.combat.arrows()==6&&e.combat.lost.size()==4,"Four arrows stand in the ground");
        Combat.Lost arrow=e.combat.lost.get(0);
        float x=e.x;
        e.x=arrow.x()-.4f;e.y=arrow.y();
        e.combat.draw(beast);e.combat.update(.02f);
        check(e.combat.arrows()==6,"Not while he aims");
        e.combat.letGo();e.combat.update(.02f);
        check(e.combat.arrows()==10&&e.combat.lost.isEmpty()&&e.expansion.arrows==0&&e.inventory[ARROWS]==1,"Ten arrows are a whole bundle again");
        GameEngine loaded=new GameEngine(data);loaded.load(e.encodeSave());
        check(loaded.combat.arrows()==10&&loaded.combat.lost.isEmpty(),"And can be saved");
        e.x=x;
        for(int i=0;i<9;i++)shoot(e,beast,.3f,1);
        check(e.combat.lost.size()==Combat.KEPT,"No more than six are kept");
        e.combat.reset();
        check(e.combat.lost.isEmpty(),"Another map has none of them");
    }

    private static void arrows()throws Exception {
        GameEngine e=field(42,3);arm(e,2);
        int beast=beast(e,42);
        for(int i=0;i<11;i++){
            check(e.combat.arrows()==20-i,"Arrows are counted one by one");
            check(shoot(e,beast,.3f,1),"Shot "+i);
        }
        check(e.inventory[ARROWS]==0&&e.expansion.arrows==9&&e.combat.arrows()==9,"The second bundle is open");
        GameEngine loaded=new GameEngine(data);
        loaded.load(e.encodeSave());
        check(loaded.combat.arrows()==9&&loaded.expansion.arrows==9,"The opened bundle survives the save");
        for(int i=0;i<9;i++)check(shoot(e,beast,.3f,1),"Shot from the opened bundle");
        check(e.combat.arrows()==0&&!e.combat.armed()&&!e.combat.draw(beast),"No arrow is left");
        loaded.load(e.encodeSave());
        check(loaded.combat.arrows()==0,"An empty quiver is saved as empty");
        e.expansion.arrows=3;
        int[] state=e.expansion.encode();
        state[35]=Combat.SHOTS;
        try{e.expansion.decode(state);throw new AssertionError("A torn quiver was accepted");}
        catch(IllegalArgumentException expected){check(true,"An impossible quiver is refused");}
    }

    private static void prey()throws Exception {
        GameEngine e=field(4,2);arm(e,1);
        int goat=beast(e,4);
        e.objects[goat+2]=44; // a jaguar farther off
        check(e.combat.prey()==goat,"The nearest animal is aimed at");
        e.objects[goat+2]=0;e.objects[goat-1+180]=44;
        check(e.combat.prey()==goat-1+180,"An attacker comes first");
        e.selected=goat;
        check(e.combat.prey()==goat,"The animal he picked comes before all");
        // A boulder between them.
        GameEngine rocky=new GameEngine(data);
        Arrays.fill(rocky.objects,(byte)0);
        int tried=0;
        for(int y=4;y<175&&tried<20;y++)for(int x=4;x<170&&tried<20;x++){
            if(!rocky.boulder(x,y)||!rocky.passable(x-1,y)||!rocky.passable(x+1,y))continue;
            rocky.x=x-.5f;rocky.y=y+.5f;
            rocky.objects[y*180+x+1]=5;
            check(!rocky.combat.inSight(y*180+x+1),"No arrow goes through a rock");
            rocky.objects[y*180+x+1]=0;tried++;
        }
        check(tried>0,"Rocks were tried");
    }

    private static void settling()throws Exception {
        GameEngine e=field(4,3);arm(e,1);
        int goat=beast(e,4);
        e.selected=goat;
        shoot(e,goat,1.1f,0);
        try{e.combat.settle(()->{throw new IOException("disk");});throw new AssertionError("Failed save ignored");}
        catch(IOException expected){check(e.objectAt(goat)==4&&e.inventory[4]==0&&e.selected==goat,"A failed save leaves the animal and the backpack");}
        check(shoot(e,goat,.6f,0)&&e.combat.downed==goat,"It can be shot again at once");
        int[] saves={0};
        String result=e.combat.settle(()->saves[0]++);
        check(result.contains("+1 "+data.items[4].name)&&e.inventory[4]==1&&e.objectAt(goat)<0&&saves[0]==1,"The prize comes once, with its save: "+result);
        check(e.combat.settle(()->saves[0]++).isEmpty()&&e.inventory[4]==1&&saves[0]==1&&e.selected==-1,"It cannot be settled twice");
        e=field(4,3);arm(e,1);goat=beast(e,4);
        e.inventory[4]=GameEngine.MAX_ITEM_AMOUNT;
        shoot(e,goat,1.1f,0);
        result=e.combat.settle(()->{throw new IOException("nothing to save");});
        check(result.contains("tele van")&&e.objectAt(goat)==4&&e.inventory[4]==GameEngine.MAX_ITEM_AMOUNT,"A full backpack leaves the animal: "+result);
    }

    private static void blows()throws Exception {
        GameEngine e=field(48,1);
        int snake=beast(e,48);
        check(e.combat.inReach()<0&&!e.combat.strike(),"Bare hands do not strike");
        e.inventory[5]=1;
        check(e.combat.weapon()==5&&e.combat.inReach()==snake&&e.combat.strike(),"An axe reaches the snake");
        check(e.combat.scared(snake)&&e.objectAt(snake)==48&&e.inventory[48]==0,"The snake flees and gives nothing");
        check(e.combat.inReach()<0&&!e.combat.strike(),"A fleeing animal is let go");
        live(e,3);
        check(e.health==100,"A frightened snake does not bite");
        for(int item:new int[]{42,43}){
            e=field(item,1);e.inventory[GameEngine.MACHETE_ITEM]=1;
            int beast=beast(e,item);
            check(e.combat.strike()&&!e.combat.scared(beast),"A big one stands the first blow");
            check(!e.combat.strike(),"The arm needs a moment");
            wait(e,.7f);
            check(e.combat.strike()&&e.combat.scared(beast),"The second blow drives it away");
            // Struck back in the last moment of its attack.
            e=field(item,1);e.inventory[GameEngine.MACHETE_ITEM]=1;beast=beast(e,item);
            e.selected=beast; // holds it in place
            live(e,.7f);
            check(e.windup(beast)>.45f&&e.health==100,"The attack can be seen coming: "+e.windup(beast));
            check(e.combat.strike()&&e.combat.scared(beast)&&e.windup(beast)==0,"A blow in time drives it off at once");
        }
        e=field(43,1);e.selected=beast(e,43);
        live(e,1.2f);
        check(e.health==50,"Nobody is spared who does nothing");
        e=field(4,1);e.inventory[5]=1;
        check(e.combat.inReach()<0,"Peaceful animals are not struck");
    }

    private static void frightened()throws Exception {
        // A jaguar at its own home on the original map: it may go two tiles from there.
        GameEngine e=null;
        int fled=0;
        for(int home=0;home<180*180;home++){
            if(data.layers[GameData.OBJECTS][home]!=44)continue;
            e=new GameEngine(data);
            int hx=home%180,hy=home/180;
            if(e.objectAt(home)!=43||!e.passable(hx-1,hy)||!e.passable(hx+1,hy)&&!e.passable(hx,hy+1)&&!e.passable(hx,hy-1))continue;
            e.x=hx-.5f;e.y=hy+.5f;
            e.combat.scare(home,Combat.FRIGHT);
            check(e.combat.scared(home)&&e.combat.threat(1.2f)<0,"A frightened jaguar is no threat");
            live(e,12);
            check(e.health==100,"It does not attack while it flees");
            for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++){
                int tile=home+dy*180+dx;
                if(e.objectAt(tile)!=43||!e.combat.scared(tile))continue;
                if(e.combat.distance(tile)>1.6)fled++;
                wait(e,Combat.FRIGHT);
                check(!e.combat.scared(tile)&&e.combat.threat(9)>=0,"Its courage comes back");
                dy=dx=3;
            }
        }
        check(fled>0,"Frightened jaguars run away and stay frightened as they go: "+fled);
        e=field(44,3);arm(e,1);
        int boar=beast(e,44);
        shoot(e,boar,.6f,0);
        check(e.combat.vigour(boar)==.75f,"A wounded boar");
        wait(e,61);
        check(e.combat.vigour(boar)==1,"Wounds heal when it is left alone");
    }

    private static void saved()throws Exception {
        GameEngine e=field(43,2);arm(e,1);
        int beast=beast(e,43);
        shoot(e,beast,1.1f,0);e.combat.scare(beast,20);
        e.combat.draw(beast);
        GameEngine loaded=new GameEngine(data);
        loaded.load(e.encodeSave());
        check(loaded.objectAt(beast)==43&&!loaded.combat.scared(beast)&&loaded.combat.vigour(beast)==1&&!loaded.combat.drawing,"Wounds and fright are not saved");
        e.load(e.encodeSave());
        check(!e.combat.drawing&&e.combat.vigour(beast)==1&&e.combat.flight<0,"Loading ends the fight");
        check(!e.startHarvest(BOW,beast,1).isEmpty()&&e.harvest==null,"There is no hunting minigame any more");
    }
}
