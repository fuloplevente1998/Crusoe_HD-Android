package hu.crusoe.standalone;

import android.util.AtomicFile;
import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** The local death transaction is bound to the last sleep save and stays out of Drive exports. */
final class RecoveryJournal {
    private static AtomicFile journal(File directory, boolean continuation){
        return new AtomicFile(new File(directory,continuation?"death-reef.save":"death-island.save"));
    }

    private static byte[] key(File base)throws IOException{
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            if(base.isFile())digest.update(Files.readAllBytes(base.toPath()));
            return digest.digest();
        }catch(NoSuchAlgorithmException e){throw new IOException(e);}
    }

    static boolean exists(File directory,boolean continuation){
        return journal(directory,continuation).getBaseFile().isFile();
    }

    static boolean load(File directory,boolean continuation,File base,GameEngine game)throws IOException{
        byte[] record;
        try{record=journal(directory,continuation).readFully();}
        catch(FileNotFoundException e){return false;}
        byte[] expected=key(base);
        if(record.length<=expected.length)throw new IOException("Incomplete recovery journal");
        if(!Arrays.equals(expected,Arrays.copyOf(record,expected.length)))return false;
        game.load(Arrays.copyOfRange(record,expected.length,record.length));
        return true;
    }

    static void write(File directory,boolean continuation,File base,byte[] save)throws IOException{
        byte[] marker=key(base);
        AtomicFile target=journal(directory,continuation);
        FileOutputStream out=target.startWrite();
        try{
            out.write(marker);
            out.write(save);
            target.finishWrite(out);
        }catch(IOException e){target.failWrite(out);throw e;}
    }

    static void clear(File directory,boolean continuation){journal(directory,continuation).delete();}

    static void discardPreviousContinuation(File directory){
        SaveBackup.deleteContinuation(directory);
        clear(directory,true);
    }

    private RecoveryJournal() {}
}
