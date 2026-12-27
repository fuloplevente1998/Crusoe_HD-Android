package hu.crusoe.standalone;

import java.nio.file.*;

/** The way to a goal of the Journal (Trail.java): it leads there, he walks it by himself, and it goes away. */
public final class TrailChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}

    /** Follows the dots with the stick, as a player does. */
    private static int follow(GameEngine game){
        int steps=0;
        while(game.trail.shown()){
            check(steps++<40000,"he gets there");
            int next=game.trail.node(Math.min(1,game.trail.left()));
            if(Math.hypot(Gaps.x(next)-game.x,Gaps.y(next)-game.y)<.05)next=game.trail.node(Math.min(2,game.trail.left()));
            float dx=Gaps.x(next)-game.x,dy=Gaps.y(next)-game.y,length=(float)Math.hypot(dx,dy);
            game.health=game.food=game.water=game.energy=100;
            game.update(1/30f,length<.01f?0:dx/length,length<.01f?0:dy/length);
        }
        return steps;
    }

    public static void main(String[] args)throws Exception{
        GameData data;
        try(var in=Files.newInputStream(Path.of(args[0]))){data=new GameData(in);}

        // Nobody but the player moves him.
        GameEngine game=new GameEngine(data);
        int knife=game.findObject(76);
        check(!game.trail.shown()&&game.trail.told().equals("[]"),"no way until he asks");
        check(game.trail.show(knife),"the knife can be reached");
        float x=game.x,y=game.y;
        for(int i=0;i<90;i++)game.update(1/30f,0,0);
        check(game.x==x&&game.y==y&&game.route.isEmpty(),"he stands until the player walks");
        check(game.trail.shown()&&game.trail.dots()==2*Math.min(Trail.AHEAD,game.trail.left()),"the dots wait for him");

        // The way is made of free neighbours, from his tile to one beside the goal.
        int last=game.trail.node(game.trail.left());
        check(game.trail.node(0)==(int)game.y*180+(int)game.x,"it starts below his feet");
        check(Math.abs(last%180-knife%180)+Math.abs(last/180-knife/180)==1,"it ends beside the knife");
        for(int k=1;k<=game.trail.left();k++){
            int a=game.trail.node(k-1),b=game.trail.node(k),dx=Math.abs(a%180-b%180),dy=Math.abs(a/180-b/180);
            check(dx<=1&&dy<=1&&dx+dy>0&&game.passable(b%180,b/180),"step "+k);
        }
        for(int i=0;i<game.trail.dots();i++)
            check(game.passable((int)game.trail.dotX(i),(int)game.trail.dotY(i)),"dot "+i+" lies on free ground");

        // The dots keep their places while he walks along them.
        float fourthX=game.trail.dotX(5),fourthY=game.trail.dotY(5);
        int before=game.trail.left(),second=game.trail.node(1);
        while(game.trail.left()==before)game.update(1/30f,Gaps.x(second)-game.x,Gaps.y(second)-game.y);
        check(Math.abs(game.trail.dotX(3)-fourthX)+Math.abs(game.trail.dotY(3)-fourthY)<1e-5,"the dots do not jump");
        follow(game);
        check(game.near(knife,1.8f)&&game.selected==knife,"he stands beside it and it is selected");
        check(game.trail.told().equals("[]")&&game.notice.equals("Megérkeztél."),"the way is gone: "+game.notice);
        game.selected=-1;
        check(game.trail.show(knife)&&!game.trail.shown()&&game.selected==knife&&game.notice.equals("Megérkeztél."),"asked beside it, he is there already");

        // The first long way of the adventure: to the broken raft, over the bridges.
        int raft=game.findObject(84);
        check(game.trail.show(raft),"to the broken raft");
        int tiles=game.trail.left();
        long start=System.nanoTime();
        for(int i=0;i<10;i++)game.trail.show(raft);
        System.out.println("Way to the raft: "+tiles+" steps, measured in "+(System.nanoTime()-start)/10000000f+" ms");
        // A detour does not matter: the dots start from wherever he is.
        for(int i=0;i<60;i++)game.update(1/30f,-1,.4f);
        check(game.trail.shown()&&game.trail.node(0)==(int)game.y*180+(int)game.x,"found again after a detour");
        follow(game);
        check(game.near(raft,1.8f),"at the broken raft");

        // Something closes the way: another one is shown, or the reason why there is none.
        game=new GameEngine(data);knife=game.findObject(76);
        game.trail.show(knife);
        int closed=game.trail.node(4);
        game.objects[closed]=9+1;
        second=game.trail.node(1);
        for(int i=0;i<40&&game.trail.node(0)!=second;i++)game.update(1/30f,Gaps.x(second)-game.x,Gaps.y(second)-game.y);
        check(game.trail.shown(),"another way");
        for(int k=0;k<=game.trail.left();k++)check(game.trail.node(k)!=closed,"around what stands there");
        // Taken by somebody, or switched off.
        game.objects[knife]=0;game.update(1/30f,0,0);
        check(!game.trail.shown(),"gone with its goal");
        game.trail.show(game.findObject(84));game.trail.hide();
        check(!game.trail.shown()&&game.trail.left()==0&&game.trail.dots()==0,"switched off");
        // No way: the same words as before, and no dots.
        int compass=game.findObject(80);
        check(!game.trail.show(compass)&&game.notice.contains("Puskapor")&&!game.trail.shown(),"why there is none: "+game.notice);
        // Not saved, and not kept over a load.
        game.trail.show(game.findObject(84));
        Path saved=Files.createTempFile("crusoe-trail",".save");
        game.save(saved.toFile());game.load(saved.toFile());Files.delete(saved);
        check(!game.trail.shown(),"a loaded game starts without it");
        Texts.registerItems(data);Texts.english=true;
        for(String text:new String[]{"Az út elrejtése","Megérkeztél.","Fénylő pöttyök mutatják az utat. A Naplóban elrejtheted őket.","Előbb köss ki. Az utat a szárazföldön mutatom."})
            check(Texts.has(text),text);
        System.out.println("TrailChecks: "+checks+" checks passed");
    }
}
