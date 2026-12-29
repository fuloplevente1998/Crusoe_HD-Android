package hu.crusoe.standalone;

/** Where the picture of a deed is on {@code art/deeds.webp}, five to a row. */
final class ActionSheet {
    private ActionSheet(){}
    static final int ACROSS=5;
    private static final String[] DEEDS={
        "Beszélgetés",null,null,"Berendezés","Áthelyezés","Lerakás","Forgatás","Ide teszem","Eredmények",
        "Megnézés","Használat","Átkutatás","Ásás","Ivás a forrásból","Megfigyelés","Döntés","Hajónapló-lap","Jelzőtűz",
        "Mentőhajó jelzése","Rönk átfordítása","Világítótorony javítása","Expedíció a Ködszigetre","Visszaút a zátonyra",
        "Ajtó becsukása","Mese",
        "Péntek","Lábnyomok","Idegen tűzhely","Közös máglya","Karám","Fejés","Veteményes","Teknős","Palackposta","Kenu",
        "Törött evező","Partra mosott holmi",
        "Pihenés","Kötélhíd","Csillagles","Apálytócsa","Kaptár","Torony gondozása"};

    /** The cell of this button, or -1 if it has none here. Two buttons arrive already in the player's language. */
    static int of(String name){
        if(name.equals("Megszólítás"))return of("Péntek");
        if(name.equals("Felkelés"))return of("Pihenés");
        if(name.equals("Vizet veszek")||name.equals("Tömlő megtöltése"))return of("Ivás a forrásból");
        if(name.equals(TextsIsland.islands()))return 1;
        if(name.equals(TextsIsland.sailLabel(true))||name.equals(TextsIsland.sailLabel(false)))return 2;
        for(int i=0;i<DEEDS.length;i++)if(name.equals(DEEDS[i]))return i;
        return -1;
    }
}
