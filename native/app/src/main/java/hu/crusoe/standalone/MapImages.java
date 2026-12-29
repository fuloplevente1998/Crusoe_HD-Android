package hu.crusoe.standalone;

import android.graphics.Bitmap;

/**
 * A 2D vilag talajanak szines vazlat-bitmapjai (a terkepek festett kepei: MapArt): a negy terulet
 * (fosziget, Uszadek-obol ket arapallyal, Csendes-zatony, Kodsziget)
 * paletta-alapu, pixelenkent generalott terkepkepe, teruletenkent a
 * jelolendo targyak listajaval. A GameView-bol kiszervezett, tisztan
 * adatjellegu egyseg: csak a betolteskor epit bitmapokat tartja, rajzolasi
 * allapota nincs.
 */
final class MapImages {
    static final int[] PALETTE={0xffe6d798,0xff6e9d41,0xffb77d4a,0xff777b3b,0xff78d8c2,0xff33bcd3,0xff1789bf,0xff73715a,0xffb5a26c,0xff3e732b,0xff8a603b,0xff2c502a,0xff237b85,0xff1a607a,0xff10436c,0xff4b4030};
    private static final int[] MAP_LANDMARKS={17,18,84,89,78,77,79,80,22,23,92,96,GameEngine.RAFT_ITEM};
    static final int BOULDER=21, ANCHOR_BOULDER=23*180+105;
    /** How far the mark of the boulder beside the anchor stands from the anchor's flag. */
    static final int ASIDE=24;
    private static final int[] COVE_LANDMARKS={12,GameEngine.RAFT_ITEM};
    private static final int[] REEF_LANDMARKS={9,16,50,11};
    private static final int[] FOG_LANDMARKS={9,16,18,ExpansionCatalog.TREASURE,ExpansionCatalog.LIGHTHOUSE_LENS};

    final Bitmap island,cove,coveLowTide,reef,fog;

    MapImages(GameData data){
        island=makeMap(data,false,false);
        cove=makeMap(data,true,false);
        coveLowTide=makeMap(data,true,true);
        reef=makeReefMap();
        fog=makeFogMap();
    }

    private static Bitmap makeMap(GameData data,boolean cove,boolean lowTide){
        int size=cove?DriftwoodCove.SIZE:180;
        int[] pixels=new int[size*size];
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){
            int tile=cove?DriftwoodCove.terrainArt(x,y,lowTide):data.tile(GameData.TERRAIN,x,y);
            pixels[y*size+x]=PALETTE[tile&15];
        }
        return Bitmap.createBitmap(pixels,size,size,Bitmap.Config.ARGB_8888);
    }
    private static Bitmap makeReefMap(){
        int size=QuietReef.SIZE;
        int[] pixels=new int[size*size];
        for(int y=0;y<size;y++)for(int x=0;x<size;x++)
            pixels[y*size+x]=PALETTE[QuietReef.tile(GameData.TERRAIN,x,y)&15];
        return Bitmap.createBitmap(pixels,size,size,Bitmap.Config.ARGB_8888);
    }
    private static Bitmap makeFogMap(){
        int size=FogIsland.SIZE;
        int[] pixels=new int[size*size];
        for(int y=0;y<size;y++)for(int x=0;x<size;x++)
            pixels[y*size+x]=PALETTE[FogIsland.tile(GameData.TERRAIN,x,y)&15];
        return Bitmap.createBitmap(pixels,size,size,Bitmap.Config.ARGB_8888);
    }

    /** Az aktualis terulet terkepkepe az engine allapota alapjan. */
    Bitmap current(GameEngine engine){
        if(engine.inFog())return fog;
        if(engine.inReef())return reef;
        if(!engine.inCove())return island;
        return engine.coveLowTide()?coveLowTide:cove;
    }

    /**
     * The tiles to mark on this area's map: its landmarks, then the boulders that still
     * bar the way to the anchor and to the compass. The latter are far from the compass
     * itself, so nobody would look for them there.
     */
    static int[] marks(GameEngine engine){
        int[] ids=landmarks(engine),tiles=new int[ids.length+2];
        for(int i=0;i<ids.length;i++)tiles[i]=engine.findObject(ids[i]);
        boolean island=onIsland(engine);
        tiles[ids.length]=island&&engine.findObject(79)>=0?boulder(engine,ANCHOR_BOULDER):-1;
        int south=boulder(engine,19*180+156);
        tiles[ids.length+1]=!island||engine.findObject(80)<0?-1:south>=0?south:boulder(engine,18*180+156);
        // His own buildings, when he carries the paper map; each tile once.
        java.util.stream.IntStream own=java.util.Arrays.stream(Instruments.marks(engine));
        return java.util.stream.IntStream.concat(java.util.Arrays.stream(tiles),own.filter(tile->java.util.Arrays.stream(tiles).noneMatch(t->t==tile))).toArray();
    }
    static boolean onIsland(GameEngine engine){return landmarks(engine)==MAP_LANDMARKS;}
    private static int boulder(GameEngine engine,int tile){return engine.objectAt(tile)==BOULDER?tile:-1;}

    /** Az aktualis teruleten jelolendo targyak azonositoi. */
    private static int[] landmarks(GameEngine engine){
        return engine.inFog()?FOG_LANDMARKS:engine.inReef()?REEF_LANDMARKS:engine.inCove()?COVE_LANDMARKS:MAP_LANDMARKS;
    }
}
