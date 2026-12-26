package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import java.io.File;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The painted pictures: all are there and whole, and none keeps the magenta of its sheet. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PaintedTest {
    @Test public void everyPictureIsCleanAndUsed()throws Exception {
        Painted.open(RuntimeEnvironment.getApplication());
        StringBuilder code=new StringBuilder();
        for(String name:new String[]{"DiscoveryArt","FindPanel","FridayArt","SeaArt","HomesteadArt","Painted"})
            code.append(new String(Files.readAllBytes(new File("src/main/java/hu/crusoe/standalone/"+name+".java").toPath()),"UTF-8"));
        Set<String> named=new HashSet<>();Matcher m=Pattern.compile("\"([a-z-]+)\"").matcher(code);while(m.find())named.add(m.group(1));
        File[] files=new File("src/main/assets/art/painted").listFiles();assertNotNull(files);int medals=0;
        for(File file:files){
            String name=file.getName().replace(".webp","");
            if(name.startsWith("scene-")){assertTrue(name,named.contains(name.substring(6)));continue;}
            if(name.startsWith("medal-"))medals++;else assertTrue(name+" is not used",named.contains(name));
            Bitmap b=Painted.get(name);int solid=0,pink=0;
            for(int y=0;y<b.getHeight();y+=2)for(int x=0;x<b.getWidth();x+=2){
                int c=b.getPixel(x,y);if(c>>>24<128)continue;solid++;
                int red=c>>16&255,green=c>>8&255,blue=c&255;if(Math.min(red,blue)-green>60)pink++;
            }
            assertTrue(name+" is empty",solid>500);assertTrue(name+" "+pink+" of "+solid,pink*200<solid);
        }
        assertEquals(20,medals);
    }
}
