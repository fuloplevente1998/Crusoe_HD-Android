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
    static final String CONTINUATION = "story-continuation.save";
    static final String CONTINUATION_CHECKPOINT = "story-continuation-checkpoint.save";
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

    /**
     * Reads one save pair, salvaging whichever half is still valid: a
     * damaged primary falls back to the living checkpoint (promoted to
     * primary), and a damaged or dead checkpoint is dropped instead of
     * condemning a valid primary. Throws only when files exist but
     * neither half can be loaded.
     */
    static Snapshot readLocal(File directory, GameData data) throws IOException {
        return readPair(new File(directory, PRIMARY), new File(directory, CHECKPOINT), data);
    }

    /** The reef continuation pair, with the same salvage rules as the classic pair. */
    static Snapshot readContinuation(File root, GameData data) throws IOException {
        return readPair(new File(root, CONTINUATION),
                new File(root, CONTINUATION_CHECKPOINT), data);
    }

    static void deleteContinuation(File root) {
        new File(root, CONTINUATION).delete();
        new File(root, CONTINUATION_CHECKPOINT).delete();
    }

    static boolean hasContinuation(File root) {
        return new File(root, CONTINUATION).isFile()
                || new File(root, CONTINUATION_CHECKPOINT).isFile();
    }

    /**
     * Publishes the continuation pair through AtomicFile, checkpoint first:
     * an interruption leaves either the previous consistent pair or a newer
     * living checkpoint beside the previous primary, never a torn file.
     * A dead primary keeps the previous living checkpoint untouched.
     */
    static synchronized void saveContinuation(File root, GameEngine engine) throws IOException {
        byte[] primary = engine.encodeSave();
        validate(new Snapshot(System.currentTimeMillis(), primary, null), engine.data);
        if (!engine.isDead()) {
            writeAtomically(new AtomicFile(new File(root, CONTINUATION_CHECKPOINT)), primary);
        }
        writeAtomically(new AtomicFile(new File(root, CONTINUATION)), primary);
    }

    private static Snapshot readPair(File main, File living, GameData data) throws IOException {
        byte[] primary = readQuietly(main), checkpoint = readQuietly(living);
        if (primary == null && checkpoint == null) {
            if (!main.isFile() && !living.isFile()) return null;
            throw new IOException("Local save is unreadable");
        }
        boolean primaryValid = isLoadable(primary, data, false);
        boolean checkpointValid = isLoadable(checkpoint, data, true);
        if (primaryValid) {
            long savedAt = checkpointValid
                ? Math.max(main.lastModified(), living.lastModified()) : main.lastModified();
            return new Snapshot(savedAt, primary, checkpointValid ? checkpoint : null);
        }
        if (checkpointValid) {
            return new Snapshot(living.lastModified(), checkpoint, checkpoint);
        }
        throw new IOException("Local save is damaged");
    }

    private static byte[] readQuietly(File file) {
        try {
            return readLocalSave(file);
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean isLoadable(byte[] save, GameData data, boolean mustBeAlive) {
        if (save == null) return false;
        GameEngine reader = new GameEngine(data);
        try {
            reader.load(save);
        } catch (IOException e) {
            return false;
        }
        return !mustBeAlive || !reader.isDead();
    }

    /**
     * The sync/restore candidate: the active pair when it can be read,
     * otherwise the previous pair still sitting in the other slot (or the
     * legacy files-directory pair), so one damaged pair cannot block
     * recovery while a valid copy exists.
     */
    static Snapshot readRecoverableLocal(File root, GameData data) throws IOException {
        File active = activeDirectory(root);
        try {
            Snapshot snapshot = readLocal(active, data);
            if (snapshot != null) return snapshot;
        } catch (IOException damaged) {
            Snapshot fallback = fallbackSnapshot(root, data);
            if (fallback != null) return fallback;
            throw damaged;
        }
        return fallbackSnapshot(root, data);
    }

    /** A valid pair outside the active directory, or null when none exists. */
    static Snapshot fallbackSnapshot(File root, GameData data) {
        File active;
        try {
            active = activeDirectory(root);
        } catch (IOException e) {
            active = root;
        }
        for (File directory : new File[]{new File(root, "save-slot-0"),
                new File(root, "save-slot-1"), root}) {
            if (directory.equals(active)) continue;
            try {
                Snapshot snapshot = readLocal(directory, data);
                if (snapshot != null) return snapshot;
            } catch (IOException damaged) {
                // Keep looking; another copy may still be valid.
            }
        }
        return null;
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
            if (slot.length == 1 && (slot[0] == 0 || slot[0] == 1)) {
                return new File(root, "save-slot-" + slot[0]);
            }
            // A damaged pointer must not stop the game from starting:
            // fall back to whichever slot still holds a save pair.
            File salvaged = slotWithSave(root);
            return salvaged != null ? salvaged : root;
        } catch (FileNotFoundException e) {
            return root; // Existing installations used the files directory directly.
        }
    }

    private static File slotWithSave(File root) {
        File best = null;
        long bestModified = -1;
        for (int slot = 0; slot <= 1; slot++) {
            File directory = new File(root, "save-slot-" + slot);
            for (String name : new String[]{PRIMARY, CHECKPOINT}) {
                File save = new File(directory, name);
                if (save.isFile() && save.lastModified() > bestModified) {
                    best = directory;
                    bestModified = save.lastModified();
                }
            }
        }
        return best;
    }

    static synchronized File restore(File root, Snapshot snapshot, GameData data) throws IOException {
        requireNoPendingHarvest(root);
        validate(snapshot, data);
        return commit(root, activeDirectory(root), snapshot, data);
    }

    static synchronized File saveGame(File root, GameEngine engine) throws IOException {
        requireNoPendingHarvest(root);
        File current = activeDirectory(root);
        return commit(root, current, capture(current, engine), engine.data);
    }

    static synchronized File saveHarvestResult(File root, GameEngine engine) throws IOException {
        File current = activeDirectory(root);
        Snapshot result = capture(current, engine);
        validate(result, engine.data);
        Snapshot pending = readPendingHarvest(root, engine.data);
        if (pending == null) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            result.writeTo(bytes);
            writeAtomically(harvestJournal(root), bytes.toByteArray());
            pending = readPendingHarvest(root, engine.data);
        }
        if (!result.sameSaves(pending)) throw new IOException("Pending minigame result differs");
        return publishPendingHarvest(root, current, pending, engine.data);
    }

    static synchronized File recoverPendingHarvest(File root, GameData data) throws IOException {
        File current = activeDirectory(root);
        Snapshot pending = readPendingHarvest(root, data);
        return pending == null ? current : publishPendingHarvest(root, current, pending, data);
    }

    private static File publishPendingHarvest(File root, File current, Snapshot pending, GameData data) throws IOException {
        // A restart between changing the slot and deleting the journal sees the same payload.
        if (!matches(new File(current, PRIMARY), pending.primary())
                || !matches(new File(current, CHECKPOINT), pending.checkpoint())) {
            current = commit(root, current, pending, data);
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

    private static File commit(File root, File current, Snapshot snapshot, GameData data) throws IOException {
        // Validate before touching the staged slot, so an unloadable
        // snapshot can never replace the last valid pair.
        validate(snapshot, data);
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
