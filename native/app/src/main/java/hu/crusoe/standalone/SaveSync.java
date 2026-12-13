package hu.crusoe.standalone;

import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import java.io.*;
import java.text.DateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Syncs a player-selected document through Android's storage provider (for example Drive). */
final class SaveSync {
    static final int OPEN_BACKUP = 451;
    static final int CREATE_BACKUP = 452;
    private static final DateTimeFormatter BACKUP_NAME =
        DateTimeFormatter.ofPattern("'Crusoe_'uuuu-MM-dd_HH-mm-ss'.crusoe'", Locale.ROOT);
    private static final int ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION
        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    private static final String DOCUMENT = "backupDocument";
    private static final String LAST_SYNC = "lastSyncAt";

    private final GameActivity activity;
    private final SharedPreferences preferences;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    SaveSync(GameActivity activity, SharedPreferences preferences) {
        this.activity = activity;
        this.preferences = preferences;
    }

    private Uri document() {
        String raw = preferences.getString(DOCUMENT, "");
        return raw.isEmpty() ? null : Uri.parse(raw);
    }

    String status() {
        if (document() == null) return "Válassz fájlt a készülékről vagy a Google Drive-ról.";
        long lastSync = preferences.getLong(LAST_SYNC, 0);
        return lastSync == 0 ? "Fájl kiválasztva. Még nem volt szinkron."
            : "Utolsó sikeres szinkron: " + formatDate(lastSync);
    }

    boolean connected() {
        return document() != null;
    }

    void pickDocument(boolean create) {
        Intent intent = new Intent(create ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(create ? "application/octet-stream" : "*/*");
        intent.addFlags(ACCESS | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (create) intent.putExtra(Intent.EXTRA_TITLE, LocalDateTime.now().format(BACKUP_NAME));
        try {
            activity.startActivityForResult(intent, create ? CREATE_BACKUP : OPEN_BACKUP);
        } catch (android.content.ActivityNotFoundException e) {
            activity.message("A fájlválasztó nem érhető el ezen az eszközön.");
        }
    }

    void acceptDocument(Intent result) {
        Uri chosen = result == null ? null : result.getData();
        if (chosen == null) return;
        try {
            int grants = result.getFlags() & ACCESS;
            if ((grants & Intent.FLAG_GRANT_READ_URI_PERMISSION) == 0) throw new SecurityException();
            activity.getContentResolver().takePersistableUriPermission(chosen, grants);
            Uri previous = document();
            if (!chosen.equals(previous)) {
                preferences.edit().putString(DOCUMENT, chosen.toString()).remove(LAST_SYNC).apply();
                release(previous);
            }
            synchronize();
        } catch (SecurityException e) {
            activity.message("A mentésfájlhoz nem kaptunk tartós hozzáférést.");
            activity.settings();
        }
    }

    void disconnect() {
        Uri previous = document();
        preferences.edit().remove(DOCUMENT).remove(LAST_SYNC).apply();
        release(previous);
    }

    private void release(Uri uri) {
        if (uri == null) return;
        ContentResolver resolver = activity.getContentResolver();
        for (android.content.UriPermission permission : resolver.getPersistedUriPermissions()) {
            if (!uri.equals(permission.getUri())) continue;
            int flags = permission.isReadPermission() ? Intent.FLAG_GRANT_READ_URI_PERMISSION : 0;
            if (permission.isWritePermission()) flags |= Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            try {
                resolver.releasePersistableUriPermission(uri, flags);
            } catch (SecurityException ignored) {
                // A provider can revoke a grant before it is released.
            }
            return;
        }
    }

    void synchronize() {
        Uri uri = document();
        if (uri == null) return;
        run("Mentések ellenőrzése…", () -> {
            SaveBackup.recoverPendingHarvest(activity.getFilesDir(), activity.data);
            SaveBackup.Snapshot remote;
            boolean remoteDamaged;
            try {
                remote = read(uri);
                remoteDamaged = false;
            } catch (IOException e) {
                // A truncated or corrupt document must not block sync
                // forever: offer overwriting it with the valid local save.
                remote = null;
                remoteDamaged = true;
            }
            SaveBackup.Snapshot local;
            boolean localDamaged;
            try {
                local = activity.localBackup();
                localDamaged = false;
            } catch (IOException e) {
                local = null;
                localDamaged = true;
            }
            SaveBackup.Snapshot candidate = local;
            boolean damaged = localDamaged;
            boolean remoteBroken = remoteDamaged;
            SaveBackup.Snapshot remoteCandidate = remote;
            return () -> offerSync(uri, candidate, remoteCandidate, damaged, remoteBroken);
        });
    }

    private void offerSync(Uri uri, SaveBackup.Snapshot local, SaveBackup.Snapshot remote,
            boolean damaged, boolean remoteDamaged) {
        if (remoteDamaged) {
            if (local == null) {
                activity.message("A mentésfájl sérült. Ezen az eszközön nincs érvényes mentés. Nem módosítottam semmit.");
                activity.settings();
            } else if (!canWrite(uri)) {
                activity.message("A mentésfájl sérült, de csak olvasható, ezért nem tudom felülírni a helyi mentéssel.");
                activity.settings();
            } else {
                activity.choice("Sérült mentésfájl",
                    "A mentésfájl sérült vagy olvashatatlan.\nEzen az eszközön: "
                        + formatDate(local.savedAt())
                        + "\nFelülírod a mentésfájlt a helyi mentéssel?",
                    "Helyi feltöltése", () -> upload(uri, local, null, true),
                    activity::settings, null, null);
            }
        } else if (local == null && remote == null) {
            activity.message(damaged
                ? "A helyi mentés sérült, és a mentésfájl üres. Nem módosítottam semmit."
                : "Még nincs szinkronizálható mentés.");
            activity.settings();
        } else if (local != null && local.sameSaves(remote)) {
            completed("A két mentés megegyezik.");
        } else if (remote == null) {
            if (canWrite(uri)) upload(uri, local, null, false);
            else {
                activity.message("A kiválasztott mentésfájl csak olvasható.");
                activity.settings();
            }
        } else {
            String localDescription = local != null ? formatDate(local.savedAt())
                : damaged ? "Sérült vagy olvashatatlan" : "Még nincs";
            boolean canUpload = local != null && canWrite(uri);
            activity.choice("Melyik mentést tartod meg?",
                "Ezen az eszközön: " + localDescription + "\nA mentésfájlban: " + formatDate(remote.savedAt()),
                "Visszaállítás", () -> restore(remote), activity::settings,
                canUpload ? "Helyi feltöltése" : null, () -> upload(uri, local, remote, false));
        }
    }

    private boolean canWrite(Uri uri) {
        return activity.getContentResolver().getPersistedUriPermissions().stream()
            .anyMatch(permission -> uri.equals(permission.getUri()) && permission.isWritePermission());
    }

    private SaveBackup.Snapshot read(Uri uri) throws IOException {
        try (InputStream input = activity.getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IOException("Backup is unavailable");
            return SaveBackup.readFrom(input, activity.data);
        }
    }

    private void upload(Uri uri, SaveBackup.Snapshot local, SaveBackup.Snapshot expected,
            boolean overwriteDamaged) {
        run("Mentés feltöltése…", () -> {
            SaveBackup.Snapshot current;
            boolean currentDamaged;
            try {
                current = read(uri);
                currentDamaged = false;
            } catch (IOException e) {
                current = null;
                currentDamaged = true;
            }
            boolean changed = overwriteDamaged
                ? !currentDamaged && current != null && !local.sameSaves(current)
                : currentDamaged
                    || (expected == null ? current != null : !expected.sameSaves(current));
            if (changed) {
                return () -> {
                    activity.message("A távoli mentés közben megváltozott. Ellenőrizd újra a szinkront.");
                    activity.settings();
                };
            }
            try (OutputStream output = activity.getContentResolver().openOutputStream(uri, "wt")) {
                if (output == null) throw new IOException("Backup cannot be written");
                local.writeTo(output);
            }
            if (!local.sameSaves(read(uri))) throw new IOException("Uploaded backup could not be verified");
            return () -> completed("A mentést feltöltöttem.");
        });
    }

    private void restore(SaveBackup.Snapshot remote) {
        run("Mentés visszaállítása…", () -> {
            File directory = SaveBackup.restore(activity.getFilesDir(), remote, activity.data);
            return () -> {
                activity.useSaveDirectory(directory);
                activity.gameView.invalidate();
                completed("A mentést visszaállítottam. A főmenüben folytathatod.");
            };
        });
    }

    private static String formatDate(long time) {
        return time == 0 ? "Ismeretlen időpont" : DateFormat.getDateTimeInstance().format(new Date(time));
    }

    private void completed(String message) {
        preferences.edit().putLong(LAST_SYNC, System.currentTimeMillis()).apply();
        activity.message(message);
        activity.settings();
    }

    private interface Operation {
        Runnable execute() throws IOException;
    }

    private void run(String title, Operation operation) {
        GamePanels.Panel progress = activity.progress(title);
        worker.execute(() -> {
            Runnable completion;
            try {
                completion = operation.execute();
            } catch (IOException | SecurityException | IllegalArgumentException e) {
                completion = () -> {
                    activity.message("A szinkron nem sikerült. Ellenőrizd a mentésfájlt, a hozzáférést és az internetkapcsolatot.");
                    activity.settings();
                };
            }
            Runnable result = completion;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                progress.dismiss();
                result.run();
            });
        });
    }

    void close() {
        worker.shutdownNow();
    }
}
