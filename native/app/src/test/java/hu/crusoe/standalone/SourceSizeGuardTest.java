package hu.crusoe.standalone;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Forrasmeret-or: megallitja a nagy Java fajlok tovabbi novekedeset.
 *
 * A három fő játékosztály külön plafont kapott a fájlbontás után.
 * Ha egy fájl eléri a határt, a következő önálló feladat kerüljön külön fájlba.
 *
 * A listan nem szereplo fajlokra altalanos 800 soros plafon vonatkozik,
 * hogy uj oriasfajl se szulethessen eszrevetlenul.
 */
public class SourceSizeGuardTest {

    /** Fájlnév és a megengedett legnagyobb sorszám. */
    private static final Map<String, Integer> LIMITS = new LinkedHashMap<>();
    static {
        LIMITS.put("GameEngine.java", 1999);
        LIMITS.put("GameActivity.java", 1199);
        LIMITS.put("GameView.java", 1099);
        LIMITS.put("Texts.java", 70);          // mert: 59 (a TextsPart1-3 bontas utan)
    }

    /** A listan nem szereplo fajlok altalanos plafonja. */
    private static final int UNLISTED_LIMIT = 800;

    @Test
    public void guardedFilesStayUnderTheirLimits() throws IOException {
        File dir = sourceDir();
        List<String> violations = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : LIMITS.entrySet()) {
            File file = new File(dir, entry.getKey());
            assertTrue("Hianyzik a mert forrasfajl: " + file.getPath(), file.isFile());
            long lines = Files.lines(file.toPath()).count();
            if (lines > entry.getValue()) {
                violations.add(entry.getKey() + ": " + lines + " sor > limit "
                        + entry.getValue() + " — bonts ki egy egyseget kulon fajlba, "
                        + "vagy indokolt esetben frissitsd a SourceSizeGuardTest limitjet");
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    @Test
    public void noUnlistedFileGrowsPastTheGeneralLimit() throws IOException {
        File dir = sourceDir();
        File[] files = dir.listFiles((d, name) -> name.endsWith(".java"));
        if (files == null) {
            fail("Nem olvashato a forraskonyvtar: " + dir.getPath());
        }
        List<String> violations = new ArrayList<>();
        for (File file : files) {
            if (LIMITS.containsKey(file.getName())) {
                continue;
            }
            long lines = Files.lines(file.toPath()).count();
            if (lines > UNLISTED_LIMIT) {
                violations.add(file.getName() + ": " + lines + " sor > altalanos limit "
                        + UNLISTED_LIMIT + " — vedd fel a SourceSizeGuardTest listajara "
                        + "mert limittel, vagy bontsd szet a fajlt");
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * A forraskonyvtar helye a futtato munkakonyvtartol fugg: Gradle unit
     * tesztben a modulgyoker (native/app), kezi futtataskor lehet a native/
     * vagy a repogyoker is. Az elsonek letezo jeloltet hasznaljuk.
     */
    private static File sourceDir() {
        String relative = "hu/crusoe/standalone";
        String[] candidates = {
                "src/main/java/" + relative,
                "app/src/main/java/" + relative,
                "native/app/src/main/java/" + relative,
        };
        for (String candidate : candidates) {
            File dir = new File(candidate);
            if (dir.isDirectory()) {
                return dir;
            }
        }
        fail("A forraskonyvtar nem talalhato; munkakonyvtar: "
                + new File("").getAbsolutePath());
        return null; // unreachable, fail() always throws
    }
}
