package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ActionSheetTest {
    @Test public void everyButtonThatUsedToShowTheHandHasACellOfItsOwn(){
        String[] names={"Beszélgetés","Szigetek","Hajózás a zátonyra","Berendezés","Áthelyezés","Lerakás","Forgatás","Ide teszem",
            "Eredmények","Megnézés","Használat","Átkutatás","Ásás","Ivás a forrásból","Megfigyelés","Döntés","Hajónapló-lap",
            "Jelzőtűz","Mentőhajó jelzése","Rönk átfordítása","Világítótorony javítása","Expedíció a Ködszigetre",
            "Visszaút a zátonyra","Ajtó becsukása"};
        for(int i=0;i<names.length;i++)assertEquals(names[i],i,ActionSheet.of(names[i]));
    }

    @Test public void theTwoTranslatedButtonsKeepTheirPicturesInEnglish(){
        assertEquals(1,ActionSheet.of("Islands"));
        assertEquals(2,ActionSheet.of("Sail to the island"));
        assertEquals(2,ActionSheet.of("Hajózás a szigetre"));
        assertEquals(-1,ActionSheet.of("Felvétel"));
    }
}
