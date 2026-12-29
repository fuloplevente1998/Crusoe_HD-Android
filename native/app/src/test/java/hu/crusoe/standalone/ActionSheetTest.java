package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ActionSheetTest {
    @Test public void everyButtonThatUsedToShowTheHandHasACellOfItsOwn(){
        String[] names={"Beszélgetés",TextsIsland.islands(),TextsIsland.sailLabel(false),"Berendezés","Áthelyezés","Lerakás","Forgatás","Ide teszem",
            "Eredmények","Megnézés","Használat","Átkutatás","Ásás","Ivás a forrásból","Megfigyelés","Döntés","Hajónapló-lap",
            "Jelzőtűz","Mentőhajó jelzése","Rönk átfordítása","Világítótorony javítása","Expedíció a Ködszigetre",
            "Visszaút a zátonyra","Ajtó becsukása","Mese",
            "Péntek","Lábnyomok","Idegen tűzhely","Közös máglya","Karám","Fejés","Veteményes","Teknős","Palackposta","Kenu",
            "Törött evező","Partra mosott holmi",
            "Pihenés","Kötélhíd","Csillagles","Apálytócsa","Kaptár","Torony gondozása"};
        for(int i=0;i<names.length;i++)assertEquals(names[i],i,ActionSheet.of(names[i]));
    }

    @Test public void theTwoTranslatedButtonsKeepTheirPicturesInEnglish(){
        boolean before=Texts.english;
        for(boolean english:new boolean[]{false,true}){
            Texts.english=english;
            assertEquals(1,ActionSheet.of(TextsIsland.islands()));
            assertEquals(2,ActionSheet.of(TextsIsland.sailLabel(true)));
            assertEquals(2,ActionSheet.of(TextsIsland.sailLabel(false)));
        }
        Texts.english=before;
        assertEquals(-1,ActionSheet.of("Felvétel"));
    }
}
