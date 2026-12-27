package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.regex.*;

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
            {"Kókusz 2/5 · dobás 3/10","Coconut 2/5 · throw 3/10"},{"Siker! +5 Kókusz","Success! +5 Coconut"},{"Hal 4/10 · dobás 1/5","Fish 4/10 · throw 1/5"},
            {"Jaguár elmenekült.",data.items[43].english+" ran away."},{"támad!","attacks!"},{"közeledik","coming closer"},{"Nyíl","Arrows"},{"Ütés","Strike"},{"Várj","Wait"},
            {"Sikeres vadászat! +1 Jaguár","Successful hunt! +1 "+data.items[43].english},
            {"Tartsd nyomva a gombot, és engedd el, amikor a kör összeszűkült.","Hold the button, and let go when the ring has closed."},
            {"Elszakadt a zsinór. Engedj rajta, amikor a mutató pirosba ér.","The line snapped. Ease off when the mark gets into the red."}};
        for(String[] pair:said)check(Texts.t(pair[0]).equals(pair[1]),pair[0]+" -> "+Texts.t(pair[0]));
        // A short word of the dictionary is not to be swapped inside the name of a thing.
        for(GameData.Item item:data.items)for(String around:new String[]{"Szükséges: %s","%s elmenekült.","+1 %s","%s (2)"}){
            String at=around.replace("%s",""),english=Texts.t(around.replace("%s",item.name));
            check(english.contains(item.english),"name in a sentence: "+at+item.name+" -> "+english);
        }
        everyMessageIsTranslated(Path.of(args[0]).resolve("../../java").normalize());
        Texts.english=false;
        System.out.println("TextsChecks OK "+checks);
    }
    /** No message in the sources keeps Hungarian letters in the English game. The
     *  measuring tools of the test builds and the goals (with their own English) aside. */
    private static void everyMessageIsTranslated(Path sources)throws IOException{
        Pattern literal=Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\""),hungarian=Pattern.compile("[áéíóöőúüűÁÉÍÓÖŐÚÜŰ]");
        java.util.Set<String> own=java.util.Set.of(" db a táskában  ·  "," féle  ·  "," lépés"," lépésre","Eredmény másolása");
        java.util.List<Path> files;
        try(var all=Files.walk(sources)){files=all.filter(f->f.toString().endsWith(".java")).toList();}
        check(files.size()>40,"sources to read at "+sources);
        for(Path file:files){
            String name=file.getFileName().toString();
            if(name.startsWith("Texts")||name.equals("QuestCatalog.java")||name.equals("PerfReport.java")||name.equals("BulkTable.java"))continue;
            String code=Files.readString(file).replaceAll("(?m)^\\s*(/?\\*|//).*$","").replaceAll("\"\\s*\\+\\s*\"","");
            for(Matcher found=literal.matcher(code);found.find();){
                String hu=found.group(1).translateEscapes();
                if(own.contains(hu)||hu.contains("FPS")||hu.startsWith("Teszt")||hu.contains("Mérj külön"))continue;
                check(!hungarian.matcher(Texts.t(hu)).find(),name+", untranslated: "+hu+" -> "+Texts.t(hu));
            }
        }
    }
}
