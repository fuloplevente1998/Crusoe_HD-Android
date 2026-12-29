package hu.crusoe.standalone;

/** Twenty medals for things he has done. What he has earned stays earned (ExpansionState.home). */
final class Achievements {
    static final int COUNT=20;
    /** In the order of the pictures in HomesteadArt.badge. */
    static final String[] NAMES={"Fedél a fej fölött","Tűzgyújtó","Első fogás","Az első tutaj","Kitárt vitorlák","Barlangok mélyén",
        "A kapitány kincse","Fény a ködben","Tíz nap","Harminc nap","Nagy vándor","Ezermester","Tollas barát","Pásztor","Kertész","Négy sziget",
        "A tenger barátja","Üzenetek a tengerről","Két evező","Otthon, édes otthon"};
    static final String[] HINTS={"Állíts fel sátrat, kunyhót vagy menedéket.","Rakj tábortüzet.","Fogj egy halat.","Készíts tutajt.","Készíts vitorlás tutajt.",
        "Járd végig mind a négy barlangot.","Ásd ki a kapitány ládáját.","Javítsd meg a világítótornyot.","Élj túl tíz napot.","Élj túl harminc napot.",
        "Tegyél meg ötezer mezőt gyalog.","Készíts huszonöt különféle tárgyat.","Szelídítsd meg a papagájt.","Terelj vadkecskét a karámba.",
        "Takaríts be saját termést.","Járj mind a négy szigeten.",
        "Láss delfineket, és nézd végig, ahogy egy teknős fészket rak.","Gyűjtsd össze mind a tíz levelet.","Evezz ki Péntekkel a kenuján.","Rendezd be teljesen a kunyhódat."};
    private static final int[] FISH={40,56,57,58,ExpansionCatalog.DRIED_FISH,ExpansionCatalog.SMOKED_FISH};
    private final GameEngine game;
    private String news;
    private int turn;
    private boolean looked;
    Achievements(GameEngine game){this.game=game;}

    int earned(){return game.expansion.home[Homestead.MEDALS];}
    boolean earned(int medal){return (earned()>>medal&1)!=0;}
    boolean fogTreasure(){return game.expansion.endgame(ExpansionState.END_TREASURE);}
    int count(){return Integer.bitCount(earned());}

    /** Twice a second; the islands are searched for buildings less often. */
    void look(){
        if(turn++%8!=0)return;
        int fresh=0;
        for(int i=0;i<COUNT;i++)if(!earned(i)&&done(i))fresh|=1<<i;
        boolean first=!looked;
        looked=true;
        if(fresh==0)return;
        game.expansion.home[Homestead.MEDALS]|=fresh;
        int n=Integer.bitCount(fresh);
        // An older save brings what he had done before.
        news=n==1?"Új eredmény: "+NAMES[Integer.numberOfTrailingZeros(fresh)]
            :first?"Eddigi eredményeid a naplóban: "+n+"/"+COUNT:"Új eredmények a naplóban: "+n;
    }
    String news(){String told=news;news=null;return told;}

    private boolean done(int medal){
        ExpansionState state=game.expansion;
        return switch(medal){
            case 0->made(GameEngine.TENT_ITEM)||made(Exposure.HUT)||made(ExpansionCatalog.SHELTER);
            case 1->made(GameEngine.CAMPFIRE_ITEM);
            case 2->{
                boolean fish=false;
                for(int item:FISH)fish|=game.inventory[item]>0||crafted(item);
                yield fish;
            }
            case 3->made(GameEngine.RAFT_ITEM)||game.afloat()||(state.areasVisited&~1)!=0||done(4);
            case 4->state.endgame(ExpansionState.SAILING_RAFT)||made(ExpansionCatalog.SAIL_RAFT);
            case 5->game.finds.cavesDone()==Discoveries.CAVES;
            case 6->game.finds.dug();
            case 7->state.endgame(ExpansionState.END_LIGHTHOUSE);
            case 8->game.day>10;
            case 9->game.day>30;
            case 10->state.distanceHundredths>=500_000;
            case 11->state.uniqueCrafted()>=25;
            case 12->game.homestead.tame();
            case 13->game.homestead.goats()>0;
            case 14->(state.home[Homestead.FLAGS]&Homestead.HARVESTED)!=0;
            case 15->state.placesVisited()==4;
            case 16->(state.sea[SeaLife.SEEN]&5)==5;
            case 17->game.homestead.sea.letters()==SeaLife.LETTERS_TEXT.length;
            case 18->game.homestead.canoe.step()==Canoe.SAILED;
            case 19->game.homestead.hut.count()==Hut.COUNT;
            default->false;
        };
    }
    private boolean crafted(int item){return (game.expansion.craftedUnique[item/64]>>>item%64&1)!=0;}
    /** Crafted, carried, or standing on the main island where it was not before. */
    private boolean made(int item){
        if(crafted(item)||game.inventory[item]>0)return true;
        byte[] world=game.objects,original=game.data.layers[GameData.OBJECTS];
        byte cell=(byte)(item+1);
        for(int i=0;i<world.length;i++)if(world[i]==cell&&original[i]!=cell)return true;
        return false;
    }
}
