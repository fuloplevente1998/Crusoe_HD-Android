package hu.crusoe.standalone;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The head line of a measured place comes from the engine that drew it. */
public class PerfReportTest {
    @Test public void theNativeEnginesOwnFiguresAreTaken(){
        String told="\nNatív motor (Vulkan): 29.8 FPS a kijelzőn, 95%: 50.1 ms, leghosszabb 100 ms, akadás (40 ms felett) 107, késett 1.5%";
        assertEquals("29.8 kép/mp, p95 50.1 ms, legrosszabb 100 ms",PerfReport.ownResult(told));
    }
    @Test public void withoutItThereIsNothingToTake(){assertNull(PerfReport.ownResult(""));}
}
