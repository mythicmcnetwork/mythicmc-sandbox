package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.item.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A settings.json from before publishing carries a visibility key; gson ignores it, so every older sandbox starts
 * UNPUBLISHED and must be submitted. Deliberate: nothing is public that a human has not looked at.
 */
public final class HouseSettings {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseSettings.class);
    private static final Gson GSON = new Gson();
    private static final String DEFAULT_ICON = "minecraft:oak_door";
    /** Max visible name length (colour codes don't count, see Text.visibleLength). */
    public static final int MAX_NAME_LENGTH = 32;

    private String name;
    private String icon = DEFAULT_ICON;
    // reviewNote carries a denial's reason; submittedAt orders the staff queue oldest first.
    private String publish = PublishState.UNPUBLISHED.name();
    private String reviewNote = "";
    private long submittedAt;
    private String category = SandboxCategory.OTHER.name();
    // Set by staff (/sandboxreview pick); distinct from featuredUntil, which the owner buys with stars.
    private boolean staffPick;
    // Epoch millis of approval ("New This Week"), deliberately not submittedAt.
    private long publishedAt;
    private int plotTier;
    private int starBank;
    // Epoch millis the featured slot in /browse runs until (0 = never).
    private long featuredUntil;
    // Null until /setspawn; a nested object so an unset spawn is absent from the json rather than 0,0,0.
    private Spawn visitorSpawn;
    // Off: everyone re-enters where they last left (House#arrival). On: always at the spawn point.
    private boolean alwaysSpawnAtSpawn;

    private transient Path file;

    private static final class Spawn {
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
    }

    private HouseSettings() {
    }

    public static HouseSettings load(Path houseDir, int slot) {
        Path file = houseDir.resolve("settings.json");
        HouseSettings settings = new HouseSettings();
        if (Files.exists(file)) {
            try {
                HouseSettings loaded = GSON.fromJson(Files.readString(file), HouseSettings.class);
                if (loaded != null) {
                    settings = loaded;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read settings from {}: {}", file, e.getMessage());
            }
        }
        if (settings.name == null || settings.name.isBlank()) {
            settings.name = Strings.text("house.house-settings.default-name", "slot", slot);
        }
        if (settings.icon == null || settings.icon.isBlank()) {
            settings.icon = DEFAULT_ICON;
        }
        if (settings.publish == null) {
            settings.publish = PublishState.UNPUBLISHED.name();
        }
        if (settings.reviewNote == null) {
            settings.reviewNote = "";
        }
        if (settings.category == null) {
            settings.category = SandboxCategory.OTHER.name();
        }
        settings.file = file;
        return settings;
    }

    public boolean save() {
        if (file == null) {
            return true;
        }
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(this));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write settings to {}: {}", file, e.getMessage());
            return false;
        }
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public Material icon() {
        Material material = Material.fromKey(icon);
        return material != null ? material : Material.fromKey(DEFAULT_ICON);
    }

    public void setIcon(Material material) {
        if (material != null) {
            this.icon = material.key().asString();
        }
    }

    /** Unrecognised fails closed: a corrupt value must never read as public. */
    public PublishState publish() {
        try {
            return PublishState.valueOf(publish);
        } catch (IllegalArgumentException | NullPointerException e) {
            return PublishState.UNPUBLISHED;
        }
    }

    public void setPublish(PublishState value) {
        this.publish = value.name();
    }

    public String reviewNote() {
        return reviewNote == null ? "" : reviewNote;
    }

    public void setReviewNote(String note) {
        this.reviewNote = note == null ? "" : note;
    }

    public long submittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(long millis) {
        this.submittedAt = millis;
    }

    public SandboxCategory category() {
        return SandboxCategory.of(category);
    }

    public void setCategory(SandboxCategory value) {
        this.category = value.name();
    }

    public boolean alwaysSpawnAtSpawn() {
        return alwaysSpawnAtSpawn;
    }

    public void setAlwaysSpawnAtSpawn(boolean value) {
        this.alwaysSpawnAtSpawn = value;
    }

    public boolean staffPick() {
        return staffPick;
    }

    public void setStaffPick(boolean value) {
        this.staffPick = value;
    }

    public long publishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(long millis) {
        this.publishedAt = millis;
    }

    public Pos visitorSpawn() {
        if (visitorSpawn == null) {
            return null;
        }
        return new Pos(visitorSpawn.x, visitorSpawn.y, visitorSpawn.z, visitorSpawn.yaw, visitorSpawn.pitch);
    }

    public void setVisitorSpawn(Pos pos) {
        Spawn spawn = new Spawn();
        spawn.x = pos.x();
        spawn.y = pos.y();
        spawn.z = pos.z();
        spawn.yaw = pos.yaw();
        spawn.pitch = pos.pitch();
        this.visitorSpawn = spawn;
    }

    public int plotTier() {
        return plotTier;
    }

    public void setPlotTier(int tier) {
        this.plotTier = Math.max(0, tier);
    }

    public int starBank() {
        return starBank;
    }

    public void addStarBank(int amount) {
        if (amount > 0) {
            this.starBank += amount;
        }
    }

    public boolean spendStarBank(int amount) {
        if (amount <= 0 || starBank < amount) {
            return false;
        }
        starBank -= amount;
        return true;
    }

    public long featuredUntil() {
        return featuredUntil;
    }

    public boolean isFeatured(long now) {
        return featuredUntil > now;
    }

    public void setFeaturedUntil(long until) {
        this.featuredUntil = Math.max(0, until);
    }
}
