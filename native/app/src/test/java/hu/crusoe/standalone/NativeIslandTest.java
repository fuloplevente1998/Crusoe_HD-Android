package hu.crusoe.standalone;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The steps of the native engine: Vulkan, then OpenGL, then the page. */
public class NativeIslandTest {
    @Test public void anEndWithoutFarewellMovesOnByOneStep(){
        assertEquals(0,NativeIsland.next(0,false,false));
        assertEquals(1,NativeIsland.next(0,false,true));
        assertEquals(2,NativeIsland.next(1,false,true));
    }
    @Test public void aNewBuildGetsAnotherChance(){assertEquals(0,NativeIsland.next(2,true,true));}
}
