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
 * A limitek a 2026-12-21-en, a main agan mert sorszamok +5%-a, 10-re
 * felfele kerekitve (a legkisebb rahagyas is legalabb 50 sor). A cel nem
 * a mostani allapot megbuktatasa, hanem hogy uj kod ne a monolitokba
 * keruljon: aki a limitet eleri, bontson ki egy egyseget kulon fajlba,
 * es csak indokolt esetben, a mert ertek frissitesevel emelje a limitet.
 *
 * A listan nem szereplo fajlokra altalanos 800 soros plafon vonatkozik,
 * hogy uj oriasfajl se szulethessen eszrevetlenul.
 */
public class SourceSizeGuardTest {

    /** Fajlnev -> megengedett legnagyobb sorszam (2026-12-21-en mert ertek). */
    private static final Map<String, Integer> LIMITS = new LinkedHashMap<>();
    static {
        LIMITS.put("GameEngine.java", 2670);   // mert: 2538 (a BuildingGround kiszervezes utan)
        LIMITS.put("GameActivity.java", 1560); // mert: 1479 (a CameraSettings kiszervezes utan)
        LIMITS.put("GameView.java", 1390);     // mert: 1319 (a MapImages kiszervezes utan)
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
