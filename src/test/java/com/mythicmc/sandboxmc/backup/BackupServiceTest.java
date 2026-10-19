package com.mythicmc.sandboxmc.backup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupServiceTest {

    private static final UUID OWNER = UUID.fromString("11111111-2222-3333-4444-555555555555");

    private static Path plot(Path base, String polar, String settings) throws IOException {
        Path dir = base.resolve("plot");
        Files.createDirectories(dir.resolve("custom-items"));
        Files.writeString(dir.resolve("world.polar"), polar);
        Files.writeString(dir.resolve("settings.json"), settings);
        Files.writeString(dir.resolve("custom-items/1.nbt"), "item-one");
        return dir;
    }

    @Test
    void snapshotThenRestoreBringsEveryFileBack(@TempDir Path base) throws Exception {
        BackupService service = new BackupService(base.resolve("backups"));
        Path dir = plot(base, "blocks-v1", "{\"name\":\"Sandbox 1\"}");

        BackupManifest snap = service.snapshot(dir, OWNER, 1, BackupReason.MANUAL, 1000L);
        assertNotNull(snap);
        assertEquals(3, snap.files().size(), "every regular file in the plot is captured, nested ones too");

        Files.writeString(dir.resolve("world.polar"), "blocks-v2-griefed");
        Files.delete(dir.resolve("settings.json"));
        Files.writeString(dir.resolve("guestbook.json"), "[]");

        service.restore(dir, snap, 2000L);

        assertEquals("blocks-v1", Files.readString(dir.resolve("world.polar")), "edited file is rolled back");
        assertTrue(Files.exists(dir.resolve("settings.json")), "deleted file comes back");
        assertEquals("item-one", Files.readString(dir.resolve("custom-items/1.nbt")), "nested file comes back");
        assertFalse(Files.exists(dir.resolve("guestbook.json")),
                "a file added after the snapshot is not left behind: the restore is the snapshot, not a merge");
    }

    @Test
    void restoringSnapshotsWhatItIsAboutToReplace(@TempDir Path base) throws Exception {
        BackupService service = new BackupService(base.resolve("backups"));
        Path dir = plot(base, "original", "{}");
        BackupManifest first = service.snapshot(dir, OWNER, 1, BackupReason.MANUAL, 1000L);

        Files.writeString(dir.resolve("world.polar"), "work-nobody-backed-up");
        service.restore(dir, first, 2000L);

        List<BackupManifest> all = service.list(OWNER, 1);
        BackupManifest pre = all.stream()
                .filter(m -> m.reason() == BackupReason.PRE_RESTORE)
                .findFirst()
                .orElse(null);
        assertNotNull(pre, "a restore must snapshot what it is about to overwrite");

        service.restore(dir, pre, 3000L);
        assertEquals("work-nobody-backed-up", Files.readString(dir.resolve("world.polar")),
                "the pre-restore snapshot is a real recovery point, not a formality");
    }

    @Test
    void unchangedPlotIsSnapshottedWithoutStoringItsBytesTwice(@TempDir Path base) throws Exception {
        Path root = base.resolve("backups");
        BackupService service = new BackupService(root);
        Path dir = plot(base, "some-blocks", "{}");

        BackupManifest first = service.snapshot(dir, OWNER, 1, BackupReason.AUTOSAVE, 1000L);
        long objectsAfterFirst = countObjects(root);
        BackupManifest second = service.snapshot(dir, OWNER, 1, BackupReason.AUTOSAVE, 2000L);

        assertEquals(objectsAfterFirst, countObjects(root),
                "an untouched plot must add no objects, that is what makes frequent snapshots affordable");
        assertEquals(first.files(), second.files(), "and both manifests point at the same content");
        assertEquals(2, service.list(OWNER, 1).size(), "but it is still two distinct recovery points");
    }

    @Test
    void aCorruptStoreIsRefusedRatherThanRestored(@TempDir Path base) throws Exception {
        Path root = base.resolve("backups");
        BackupService service = new BackupService(root);
        Path dir = plot(base, "important-build", "{}");
        BackupManifest snap = service.snapshot(dir, OWNER, 1, BackupReason.MANUAL, 1000L);

        String hash = snap.files().get("world.polar");
        Files.writeString(objectPath(root, hash), "not-what-the-hash-promises");

        assertFalse(service.verify(snap).isEmpty(), "verify must notice the object no longer matches its hash");

        Files.writeString(dir.resolve("world.polar"), "live-state");
        assertThrows(IOException.class, () -> service.restore(dir, snap, 2000L),
                "a restore from a corrupt snapshot must refuse");
        assertEquals("live-state", Files.readString(dir.resolve("world.polar")),
                "and the live plot must be exactly as it was");
    }

    @Test
    void manifestsSurviveAReadBack(@TempDir Path base) throws Exception {
        BackupService service = new BackupService(base.resolve("backups"));
        Path dir = plot(base, "blocks", "{}");
        BackupManifest written = service.snapshot(dir, OWNER, 2, BackupReason.PLOT_RESIZE, 4242L);

        BackupManifest read = service.find(OWNER, 2, written.id());
        assertNotNull(read, "a snapshot must be findable by the id a human would type");
        assertEquals(written.owner(), read.owner());
        assertEquals(written.slot(), read.slot());
        assertEquals(written.reason(), read.reason());
        assertEquals(written.createdAt(), read.createdAt());
        assertEquals(written.files(), read.files());
        assertNull(service.find(OWNER, 2, "9999-manual"), "and an id that does not exist is not invented");
    }

    @Test
    void snapshotOfAPlotThatDoesNotExistIsNotAnError(@TempDir Path base) throws Exception {
        BackupService service = new BackupService(base.resolve("backups"));
        assertNull(service.snapshot(base.resolve("no-such-plot"), OWNER, 1, BackupReason.DAILY, 1000L),
                "the daily sweep walks slots that may never have been created; that is not a failure");
    }

    private static Path objectPath(Path root, String hash) {
        return root.resolve("objects").resolve(hash.substring(0, 2)).resolve(hash);
    }

    private static long countObjects(Path root) throws IOException {
        Path objects = root.resolve("objects");
        if (!Files.exists(objects)) {
            return 0;
        }
        try (var walk = Files.walk(objects)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> !p.getParent().getFileName().toString().equals("tmp"))
                    .count();
        }
    }
}
