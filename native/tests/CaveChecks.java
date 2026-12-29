package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** The walk through a cave: in with a light, three chambers one after the other, out again, and nothing of it in the save. */
public final class CaveChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static final float STEP=1/30f;

    /** Walks to a place in the cave as the player would, by the shortest way over a grid; false when there is none. */
    private static boolean walk(CaveRoom cave,float toX,float toZ,float near){
        final int wide=120,deep=520;final float cell=.1f;
        int from=grid(cave.x)+grid2(cave.z)*wide;
        int[] back=new int[wide*deep];Arrays.fill(back,-1);
        ArrayDeque<Integer> way=new ArrayDeque<>();back[from]=from;way.add(from);
        int end=-1;
        while(!way.isEmpty()&&end<0){
            int at=way.remove();
            if(Math.hypot(at%wide*cell-6-toX,1.5f-at/wide*cell-toZ)<near){end=at;break;}
            for(int step:new int[]{1,-1,wide,-wide}){
                int next=at+step;
                if(next<0||next>=back.length||back[next]>=0||!cave.open(next%wide*cell-6,1.5f-next/wide*cell))continue;
                back[next]=at;way.add(next);
            }
        }
        if(end<0)return false;
        ArrayList<Integer> path=new ArrayList<>();
        for(int at=end;at!=from;at=back[at])path.add(0,at);
        for(int at:path){
            float px=at%wide*cell-6,pz=1.5f-at/wide*cell;
            for(int i=0;i<40&&cave.inside()&&!cave.busy()&&Math.hypot(px-cave.x,pz-cave.z)>.06f;i++){
                float dx=px-cave.x,dz=pz-cave.z,far=(float)Math.hypot(dx,dz),push=Math.min(1,Math.max(.13f,far/(4.35f*STEP)));
                cave.tick(STEP,dx/far*push,dz/far*push);
            }
        }
        return Math.hypot(cave.x-toX,cave.z-toZ)<near+.2f||cave.busy()||!cave.inside();
    }
    private static int grid(float x){return Math.round((x+6)/.1f);}
    private static int grid2(float z){return Math.round((1.5f-z)/.1f);}
    private static void wait(CaveRoom cave){for(int i=0;i<30;i++)cave.tick(STEP,0,0);}

    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        for(int number=0;number<4;number++){
            GameEngine e=new GameEngine(data);
            CaveRoom cave=e.finds.cave;
            int door=Discoveries.doorstep(Discoveries.caveTile(number));
            cave.go();wait(cave);
            check(!cave.inside(),"no cave here");
            e.x=door%180+.5f;e.y=door/180+.5f;e.energy=100;e.inventory[ExpansionCatalog.LANTERN]=1;
            cave.go();check(cave.busy()&&!cave.inside(),"over a dark moment");wait(cave);
            check(cave.inside()&&!cave.busy()&&cave.shade()==0&&cave.mirrored()==(number%2==1),"in cave "+number);
            check(e.indoors()&&e.exposure.sheltered(),"dry in there");
            e.hour=12;check(e.exposure.lamp()==Exposure.LANTERN,"the lantern burns in there by day");
            check(cave.atMouth()&&!cave.atFind(),"at the mouth");
            byte[] save=e.encodeSave();
            float side=cave.mirrored()?-1:1;

            // He cannot leave the open ground, whichever way he pushes.
            Random random=new Random(number);
            for(int i=0;i<3000&&cave.inside();i++){
                double a=random.nextInt(8)*Math.PI/4;
                for(int k=0;k<12&&cave.inside()&&!cave.busy();k++){
                    if(cave.z>-.6f)a=-Math.PI/2;
                    cave.tick(STEP,(float)Math.cos(a),(float)Math.sin(a));
                    check(Float.isFinite(cave.x)&&(cave.open(cave.x,cave.z)),"on open ground");
                }
            }
            check(cave.inside(),"still inside");
            // Only the way he looks, as in the hut.
            e.face(0,-1);
            check(Arrays.equals(e.encodeSave(),save),"walking in there is not in the save");

            // The chambers go in their order.
            for(int depth=0;depth<3;depth++){
                for(int far=2;far>depth;far--){
                    check(walk(cave,side*CaveRoom.SPOTS[far][0],CaveRoom.SPOTS[far][1],.5f),"on foot to "+far+" in "+number);
                    check(cave.atFind()&&!cave.hold().isEmpty(),"first the one before "+far);
                }
                check(walk(cave,side*CaveRoom.SPOTS[depth][0],CaveRoom.SPOTS[depth][1],.5f),"on foot to "+depth);
                check(cave.atFind()&&cave.hold().isEmpty(),"its turn: "+depth);
                Discoveries.Find find=e.finds.search(()->{});
                check(find.anything()&&find.depth()==depth+1&&find.piece()==(depth==2),"found in "+depth);
                check(!cave.atFind(),"nothing more in "+depth);
                e.energy=100;
            }
            // What the sea brings later lies in the first one.
            e.day+=Discoveries.REFILL_DAYS;e.expansion.lastEventDay=e.day;
            check(!cave.atFind()&&walk(cave,side*CaveRoom.SPOTS[0][0],CaveRoom.SPOTS[0][1],.5f)&&cave.atFind()&&cave.hold().isEmpty(),"washed in");
            check(e.finds.search(()->{}).anything()&&!cave.atFind(),"taken");
            StringBuilder json=new StringBuilder();cave.write(json);
            check(json.toString().equals(",\"cave\":{\"tile\":"+Discoveries.caveTile(number)+",\"flip\":"+number%2+",\"depth\":3,\"fresh\":0}"),json.toString());
            check(Math.abs(cave.islandX()-Discoveries.caveTile(number)%180)<2.5f,"on the island");

            // Out through the mouth, and he stands where he stood.
            float x=e.x,y=e.y;
            check(walk(cave,0,1.2f,.1f),"to the mouth");wait(cave);
            check(!cave.inside()&&!cave.busy()&&e.x==x&&e.y==y,"outside again");
            json.setLength(0);cave.write(json);check(json.length()==0,"nothing is told outside");
            cave.go();wait(cave);check(cave.inside(),"in again");
            cave.out();check(!cave.inside(),"at once for the 2D view");
            wait(cave);cave.go();wait(cave);e.health=0;cave.tick(STEP,0,0);
            check(!cave.inside(),"not when he is dead");
        }
        // ---- the underground lake in the fourth chamber of the lake cave
        check(CaveRoom.ROOMS.length==4&&CaveRoom.WAYS.length==4&&CaveRoom.BLOCKS.length==12,"a fourth chamber and its way");
        check(Math.hypot(CaveRoom.LAKE[0]-CaveRoom.BLOCKS[8][0],CaveRoom.LAKE[1]-CaveRoom.BLOCKS[8][1])
            <CaveRoom.BLOCKS[8][2]+1.55f,"the fishing shore is at the lake");
        {
            GameEngine e=new GameEngine(data);
            CaveRoom cave=e.finds.cave;
            int number=CaveRoom.LAKE_CAVE,door=Discoveries.doorstep(Discoveries.caveTile(number));
            e.x=door%180+.5f;e.y=door/180+.5f;e.energy=100;e.inventory[ExpansionCatalog.LANTERN]=1;
            cave.go();wait(cave);
            check(cave.inside(),"in the lake cave");
            float side=cave.mirrored()?-1:1;
            // The way into the fourth chamber is shut until the third chamber is his.
            check(!cave.deepOpen()&&!walk(cave,side*CaveRoom.LAKE[0],CaveRoom.LAKE[1],.5f)&&!cave.atLake(),"the deep way is shut at first");
            for(int depth=0;depth<3;depth++){
                check(walk(cave,side*CaveRoom.SPOTS[depth][0],CaveRoom.SPOTS[depth][1],.5f),"on foot to chamber "+depth+" of the lake cave");
                e.energy=100;
                check(e.finds.search(()->{}).anything(),"searched chamber "+depth+" of the lake cave");
            }
            check(cave.deepOpen(),"the deep way opens after the third chamber");
            check(cave.open(side*CaveRoom.LAKE[0],CaveRoom.LAKE[1]),"the lake shore can be stood on");
            e.inventory[HarvestGame.ROD]=1;
            check(walk(cave,side*CaveRoom.LAKE[0],CaveRoom.LAKE[1],.5f)&&cave.atLake(),"on foot to the lake");
            check(!cave.open(side*CaveRoom.BLOCKS[8][0],CaveRoom.BLOCKS[8][1]),"the lake itself is water, not ground");
            // One blind fish a day, and the rod wears as it does on the shore.
            e.energy=100;
            String said=cave.fish(()->{});
            check(said.contains("+1")&&e.inventory[ExpansionCatalog.VAKHAL]==1
                &&e.expansion.nova[Nova.LAKE_DAY]==e.day&&e.expansion.rodCatches==1,"the first blind fish: "+said);
            check(cave.fish(()->{}).startsWith("Ma már")&&e.inventory[ExpansionCatalog.VAKHAL]==1,"only one fish a day");
            e.day++;e.energy=100;
            check(cave.fish(()->{}).contains("+1")&&e.inventory[ExpansionCatalog.VAKHAL]==2&&e.expansion.rodCatches==2,"the second blind fish");
            e.day++;e.energy=100;
            said=cave.fish(()->{});
            check(said.contains("eltört")&&e.inventory[ExpansionCatalog.VAKHAL]==3
                &&e.inventory[HarvestGame.ROD]==0&&e.expansion.rodCatches==0,"the rod breaks on the third catch: "+said);
            e.day++;e.energy=100;
            check(cave.fish(()->{}).startsWith("Horgászbot nélkül")&&e.inventory[ExpansionCatalog.VAKHAL]==3,"no rod, no fish");
            // Guano at the shore: two at a time, and again in three days.
            check(walk(cave,side*CaveRoom.GUANO[0],CaveRoom.GUANO[1],.5f)&&cave.atGuano(),"on foot to the guano");
            e.energy=100;
            said=cave.gather(()->{});
            check(said.contains("+2")&&e.inventory[ExpansionCatalog.GUANO]==2
                &&e.expansion.nova[Nova.GUANO_DAY]==e.day,"the first guano: "+said);
            check(cave.gather(()->{}).startsWith("Itt most")&&e.inventory[ExpansionCatalog.GUANO]==2,"no guano twice in a day");
            e.day+=2;e.energy=100;
            check(cave.gather(()->{}).startsWith("Itt most")&&e.inventory[ExpansionCatalog.GUANO]==2,"no guano after two days");
            e.day++;e.energy=100;
            check(cave.gather(()->{}).contains("+2")&&e.inventory[ExpansionCatalog.GUANO]==4,"guano again in three days");
            // Without a light the deep chamber gives nothing: the dark answers.
            e.inventory[ExpansionCatalog.LANTERN]=0;
            check(walk(cave,side*CaveRoom.LAKE[0],CaveRoom.LAKE[1],.5f)&&cave.atLake(),"back at the lake");
            e.inventory[HarvestGame.ROD]=1;e.energy=100;
            check(cave.fish(()->{}).startsWith("Koromsötét")&&e.inventory[ExpansionCatalog.VAKHAL]==3,"no fishing in the dark");
            check(walk(cave,side*CaveRoom.GUANO[0],CaveRoom.GUANO[1],.5f)&&cave.gather(()->{}).startsWith("Koromsötét")
                &&e.inventory[ExpansionCatalog.GUANO]==4,"no gathering in the dark");
        }
        {
            // Another cave has no fourth chamber, however deep he searches it.
            GameEngine e=new GameEngine(data);
            CaveRoom cave=e.finds.cave;
            int door=Discoveries.doorstep(Discoveries.caveTile(0));
            e.x=door%180+.5f;e.y=door/180+.5f;e.energy=100;e.inventory[ExpansionCatalog.LANTERN]=1;
            cave.go();wait(cave);
            check(cave.inside(),"in the first cave");
            float side=cave.mirrored()?-1:1;
            for(int depth=0;depth<3;depth++){
                check(walk(cave,side*CaveRoom.SPOTS[depth][0],CaveRoom.SPOTS[depth][1],.5f),"on foot to chamber "+depth+" of the first cave");
                e.energy=100;
                check(e.finds.search(()->{}).anything(),"searched chamber "+depth+" of the first cave");
            }
            check(!cave.deepOpen()&&!walk(cave,side*CaveRoom.LAKE[0],CaveRoom.LAKE[1],.5f)&&!cave.atLake(),"no lake in the first cave");
        }
        Texts.english=true;
        for(String text:new String[]{"A láda be van szorulva. Előbb nézz szét az előző teremben.","Előbb nézz szét az előző teremben.","Átkutatás","Kilépés","Teszt: Barlang",
                "Horgászás","Guanógyűjtés","Koromsötét van idelent. Lámpás vagy égő fáklya nélkül nem látszik a tó vize.",
                "Koromsötét van idelent. Lámpás vagy égő fáklya nélkül nem találod a guanót.",
                "Ma már horgásztál a tavon. A vakhalak holnap újra harapnak.","Horgászbot nélkül nem fogsz vakhalat.",
                "Itt most csak vékony réteg maradt. A denevérek pár nap alatt újra összehordják."})
            check(!Texts.t(text).equals(text)&&!Texts.t(text).matches(".*[áéíóöőúüű].*"),"English: "+Texts.t(text));
        System.out.println("CaveChecks OK "+checks);
    }
}
