package hu.crusoe.standalone;

/** Where the picture of a deed is on {@code art/deeds.webp}, five to a row. */
final class ActionSheet {
    private ActionSheet(){}
    static final int ACROSS=5;
    private static final String[] DEEDS={
        "Beszélgetés","Szigetek","Hajózás","Berendezés","Áthelyezés","Lerakás","Forgatás","Ide teszem","Eredmények",
        "Megnézés","Használat","Átkutatás","Ásás","Ivás a forrásból","Megfigyelés","Döntés","Hajónapló-lap","Jelzőtűz",
        "Mentőhajó jelzése","Rönk átfordítása","Világítótorony javítása","Expedíció a Ködszigetre","Visszaút a zátonyra",
        "Ajtó becsukása"};

    /** The cell of this button, or -1 if it has none here. Two buttons arrive already in the player's language. */
    static int of(String name){
        if(name.equals("Islands"))return 1;
        if(name.startsWith("Hajózás ")||name.startsWith("Sail to "))return 2;
        for(int i=0;i<DEEDS.length;i++)if(DEEDS[i].equals(name))return i;
        return -1;
    }
}
