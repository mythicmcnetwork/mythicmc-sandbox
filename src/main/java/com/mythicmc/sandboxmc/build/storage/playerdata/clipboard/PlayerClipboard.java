package com.mythicmc.sandboxmc.build.storage.playerdata.clipboard;

import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PlayerClipboard {
    public static final int CLIPBOARD_ENTRIES = 5;

    private final List<WorldClip> clips = new ArrayList<>(Collections.nCopies(CLIPBOARD_ENTRIES, null));
    private final Map<UUID, WorldClip> clipsByEntry = new HashMap<>();

    private BlocksJob copyJob = null;

    // returns -1 if none found
    public int getFirstUnusedIndex() {
        return clips.indexOf(null);
    }

    public int getClipIndex(WorldClip clip) {
        if (clip == null) return -1;
        return clips.indexOf(clip);
    }

    @Nullable
    public WorldClip getClip(int index) {
        if (index < 0 || index >= clips.size()) return null;
        return clips.get(index);
    }

    @Nullable
    public WorldClip getClip(UUID id) {
        return clipsByEntry.get(id);
    }

    public void setClip(int index, @NotNull WorldClip clip) {
        clips.set(index, clip);
        clipsByEntry.put(clip.id(), clip);
    }

    public void remove(WorldClip entry) {
        WorldClip removed = clipsByEntry.remove(entry.id());
        if (removed == null) return;
        int index = clips.indexOf(removed);
        if (index >= 0) {
            clips.set(index, null);
        }
    }

    @Nullable
    public BlocksJob getCopyJob() {
        if (copyJob == null || copyJob.isEnded()) {
            return null;
        }
        return copyJob;
    }

}
