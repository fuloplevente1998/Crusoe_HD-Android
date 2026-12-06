package hu.crusoe.standalone;

import android.util.AtomicFile;
import java.io.*;
import java.nio.file.Files;
import java.util.Arrays;

/** Portable backup and atomic publication of the two local saves. */
final class SaveBackup {
    static final String PRIMARY = "island-v1.save";
    static final String CHECKPOINT = "island-checkpoint-v1.save";
    static final String PENDING_HARVEST = "pending-harvest.save";
    private static final int MAGIC = 0x43534231;
    private static final int MAX_SAVE_BYTES = 100000;

    record Snapshot(long savedAt, byte[] primary, byte[] checkpoint) {
        boolean sameSaves(Snapshot other) {
            return other != null && Arrays.equals(primary, other.primary)
                && Arrays.equals(checkpoint, other.checkpoint);
        }

        void writeTo(OutputStream output) throws IOException {
            DataOutputStream out = new DataOutputStream(output);
            out.writeInt(MAGIC);
            out.writeLong(savedAt);
            writeSave(out, primary);
            writeSave(out, checkpoint);
        }
    }

    private static void writeSave(DataOutputStream out, byte[] save) throws IOException {
        out.writeInt(save == null ? 0 : save.length);
        if (save != null) out.write(save);
    }

    private static byte[] readSave(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length == 0) return null;
        if (length < 0 || length > MAX_SAVE_BYTES) throw new IOException("Invalid save length");
        byte[] save = new byte[length];
        in.readFully(save);
        return save;
    }

    static Snapshot readFrom(InputStream input, GameData data) throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(input));
        int first = in.read();
        if (first < 0) return null; // Newly created document.
        if (first != (MAGIC >>> 24) || in.readUnsignedByte() != ((MAGIC >>> 16) & 255)
                || in.readUnsignedShort() != (MAGIC & 65535)) throw new IOException("Invalid backup format");
        long savedAt = in.readLong();
        Snapshot snapshot = new Snapshot(savedAt, readSave(in), readSave(in));
        if (in.read() != -1) throw new IOException("Unexpected backup data");
        validate(snapshot, data);
        return snapshot;
    }

    private static byte[] readLocalSave(File file) throws IOException {
        if (!file.isFile()) return null;
        if (file.length() > MAX_SAVE_BYTES) throw new IOException("Invalid save length");
        return Files.readAllBytes(file.toPath());
    }

    static Snapshot readLocal(File directory, GameData data) throws IOException {
        File main = new File(directory, PRIMARY);
        File living = new File(directory, CHECKPOINT);
        byte[] primary = readLocalSave(main), checkpoint = readLocalSave(living);
        if (primary == null && checkpoint == null) return null;
        Snapshot snapshot = new Snapshot(Math.max(main.lastModified(), living.lastModified()),
            primary == null ? checkpoint : primary, checkpoint);
        validate(snapshot, data);
        return snapshot;
    }

    private static void validate(Snapshot snapshot, GameData data) throws IOException {
        if (snapshot.savedAt() < 0 || snapshot.primary() == null) throw new IOException("Missing primary save");
        GameEngine reader = new GameEngine(data);
        reader.load(snapshot.primary());
        if (snapshot.checkpoint() != null) {
            reader.load(snapshot.checkpoint());
            if (reader.isDead()) throw new IOException("Checkpoint is not alive");
        }
    }

    private static AtomicFile pointer(File root) {
        return new AtomicFile(new File(root, "active-save-slot"));
    }

    static File activeDirectory(File root) throws IOException {
        try {
            byte[] slot = pointer(root).readFully();
            if (slot.length != 1 || (slot[0] != 0 && slot[0] != 1)) throw new IOException("Invalid save slot");
            return new File(root, "save-slot-" + slot[0]);
        } catch (FileNotFoundException e) {
            return root; // Existing installations used the files directory directly.
        }
    }

    static synchronized File restore(File root, Snapshot snapshot, GameData data) throws IOException {
        requireNoPendingHarvest(root);
        validate(snapshot, data);
        return commit(root, activeDirectory(root), snapshot);
    }

    static synchronized File saveGame(File root, GameEngine engine) throws IOException {
        requireNoPendingHarvest(root);
        File current = activeDirectory(root);
        return commit(root, current, capture(current, engine));
    }

    static synchronized File saveHarvestResult(File root, GameEngine engine) throws IOException {
        File current = activeDirectory(root);
        Snapshot result = capture(current, engine);
        Snapshot pending = readPendingHarvest(root, engine.data);
        if (pending == null) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            result.writeTo(bytes);
            writeAtomically(harvestJournal(root), bytes.toByteArray());
            pending = readPendingHarvest(root, engine.data);
        }
        if (!result.sameSaves(pending)) throw new IOException("Pending minigame result differs");
        return publishPendingHarvest(root, current, pending);
    }

    static synchronized File recoverPendingHarvest(File root, GameData data) throws IOException {
        File current = activeDirectory(root);
        Snapshot pending = readPendingHarvest(root, data);
        return pending == null ? current : publishPendingHarvest(root, current, pending);
    }

    private static File publishPendingHarvest(File root, File current, Snapshot pending) throws IOException {
        // A restart between changing the slot and deleting the journal sees the same payload.
        if (!matches(new File(current, PRIMARY), pending.primary())
                || !matches(new File(current, CHECKPOINT), pending.checkpoint())) {
            current = commit(root, current, pending);
        }
        Files.deleteIfExists(harvestJournal(root).getBaseFile().toPath());
        return current;
    }

    private static boolean matches(File file, byte[] bytes) throws IOException {
        if (bytes == null) return !file.exists();
        return file.length() == bytes.length && Arrays.equals(readLocalSave(file), bytes);
    }

    private static AtomicFile harvestJournal(File root) {
        return new AtomicFile(new File(root, PENDING_HARVEST));
    }

    private static void requireNoPendingHarvest(File root) throws IOException {
        if (harvestJournal(root).getBaseFile().exists()) throw new IOException("Minigame result still pending");
    }

    private static Snapshot readPendingHarvest(File root, GameData data) throws IOException {
        AtomicFile journal = harvestJournal(root);
        File file = journal.getBaseFile();
        if (!file.exists()) return null;
        // Read errors may be temporary. Quarantine only bytes that were read and failed validation.
        if (file.length() <= 2L * MAX_SAVE_BYTES + 20) {
            byte[] bytes = journal.readFully();
            try {
                Snapshot snapshot = readFrom(new ByteArrayInputStream(bytes), data);
                if (snapshot != null) return snapshot;
            } catch (IOException invalid) {
                // The portable snapshot parser has rejected the on-disk contents.
            }
        }
        File rejected = File.createTempFile("invalid-harvest-", ".save", root);
        Files.move(file.toPath(), rejected.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        throw new IOException("Invalid pending minigame result");
    }

    private static Snapshot capture(File current, GameEngine engine) throws IOException {
        byte[] primary = engine.encodeSave();
        byte[] checkpoint = engine.isDead()
            ? readLivingCheckpoint(new File(current, CHECKPOINT), engine.data)
            : primary;
        return new Snapshot(System.currentTimeMillis(), primary, checkpoint);
    }

    private static byte[] readLivingCheckpoint(File file, GameData data) throws IOException {
        if (file.length() > MAX_SAVE_BYTES) return null;
        byte[] bytes = readLocalSave(file);
        if (bytes == null) return null;
        GameEngine reader = new GameEngine(data);
        try {
            reader.load(bytes);
        } catch (IOException e) {
            return null;
        }
        return reader.isDead() ? null : bytes;
    }

    private static File commit(File root, File current, Snapshot snapshot) throws IOException {
        int nextSlot = current.getName().equals("save-slot-0") ? 1 : 0;
        File next = new File(root, "save-slot-" + nextSlot);
        if (!next.isDirectory() && !next.mkdir()) throw new IOException("Could not stage backup");

        writeLocalSave(new File(next, PRIMARY), snapshot.primary(), snapshot.savedAt());
        File checkpoint = new File(next, CHECKPOINT);
        if (snapshot.checkpoint() == null) Files.deleteIfExists(checkpoint.toPath());
        else writeLocalSave(checkpoint, snapshot.checkpoint(), snapshot.savedAt());

        writeAtomically(pointer(root), new byte[]{(byte)nextSlot});
        if (!activeDirectory(root).equals(next)) throw new IOException("Could not activate backup");
        return next;
    }

    private static void writeAtomically(AtomicFile target, byte[] bytes) throws IOException {
        FileOutputStream out = target.startWrite();
        try {
            out.write(bytes);
            out.getFD().sync();
        } catch (IOException e) {
            target.failWrite(out);
            throw e;
        }
        target.finishWrite(out);
    }

    private static void writeLocalSave(File file, byte[] save, long savedAt) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(save);
            out.getFD().sync();
        }
        file.setLastModified(savedAt);
    }
}
