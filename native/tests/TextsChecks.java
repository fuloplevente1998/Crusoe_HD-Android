package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;

/** English UI layer: completeness, passthrough and item names. */
public final class TextsChecks {
    private static int checks;
    private static void check(boolean ok,String what){
        checks++;if(!ok)throw new AssertionError(what);
    }
    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        check(Texts.dictionarySize()>=700,"dictionary size "+Texts.dictionarySize());
        for(String s:HungarianTexts.DESCRIPTIONS)check(Texts.has(s),"missing description: "+s);
        for(String s:HungarianTexts.EVENT_TEXTS)check(Texts.has(s),"missing event: "+s);
        Texts.english=false;
        check(Texts.t("Beállítások").equals("Beállítások"),"hungarian passthrough");
        check(Texts.t("Nálad: 3").equals("Nálad: 3"),"hungarian fragment passthrough");
        Texts.english=true;
        check(Texts.t("Beállítások").equals("Settings"),"settings");
        check(Texts.t("Közeleg a dagály! Hagyd el a gázlót!").equals("High tide is coming! Leave the ford!"),"ford warning");
        check(Texts.t("Napló").equals("Journal"),"journal");
        check(Texts.t("Látvány").equals("Graphics")&&Texts.t("Közepes").equals("Medium"),"graphics tiers");
        check(Texts.t("Elrakok × 300").equals("Store × 300"),"partial camp deposit label");
        check(Texts.t("Kiveszek × 2").equals("Take out × 2"),"partial camp withdrawal label");
        check(Texts.t("Teszt: Csendes-zátony").equals("Test: Quiet Reef"),"qa entry");
        check(Texts.t("Nálad: 3").equals("You have: 3"),"fragment: "+Texts.t("Nálad: 3"));
        check(Texts.t("3. nap  ·  06:00").equals("Day 3  ·  06:00"),"day: "+Texts.t("3. nap  ·  06:00"));
        check(Texts.t("Elkészült: "+data.items[5].name).contains(data.items[5].english),
            "item name in message: "+Texts.t("Elkészült: "+data.items[5].name));
        for(GameData.Item item:data.items)
            check(!Texts.t(item.name).equals(item.name)||item.name.equals(item.english),
                "untranslated item name: "+item.name);
        check(!Texts.t(HungarianTexts.EVENT_TEXTS[0]).contains("Hol vagyok"),"event translated");
        // What the minigames and the fights say, put together from pieces.
        String[][] said={
            {"Kókusz 2/5 · dobás 3/10","Coconut 2/5 · throw 3/10"},{"Hal 4/10 · dobás 1/5","Fish 4/10 · throw 1/5"},
            {"Jaguár elmenekült.",data.items[43].english+" ran away."},{"támad!","attacks!"},{"közeledik","coming closer"},{"Nyíl","Arrows"},{"Ütés","Strike"},{"Várj","Wait"},
            {"Sikeres vadászat! +1 Jaguár","Successful hunt! +1 "+data.items[43].english},
            {"Tartsd nyomva a gombot, és engedd el, amikor a kör összeszűkült.","Hold the button, and let go when the ring has closed."},
            {"Elszakadt a zsinór. Engedj rajta, amikor a mutató pirosba ér.","The line snapped. Ease off when the mark gets into the red."}};
        for(String[] pair:said)check(Texts.t(pair[0]).equals(pair[1]),pair[0]+" -> "+Texts.t(pair[0]));
        Texts.english=false;
        System.out.println("TextsChecks OK "+checks);
    }
}
