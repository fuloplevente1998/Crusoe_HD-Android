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
        check(Texts.t("2,5D grafika").equals("2.5D graphics")&&Texts.t("Közepes").equals("Medium"),"graphics tiers");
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
        Texts.english=false;
        System.out.println("TextsChecks OK "+checks);
    }
}
