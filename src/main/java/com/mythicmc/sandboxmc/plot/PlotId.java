package com.mythicmc.sandboxmc.plot;

import java.util.UUID;

/**
 * Identity of one containment scope: a sandbox, a shared world, or the space outside both. Two scopes are equal when their {@link #key()} matches.
 * A house is keyed by owner and slot, not instance: houses are evicted when empty and recreated with a fresh InstanceContainer, so an instance key would give an empty inventory after idle.
 */
public record PlotId(Kind kind, UUID owner, int slot, String world) {

    public enum Kind {
        HOUSE,
        WORLD,
        OUTSIDE
    }

    public static final PlotId OUTSIDE = new PlotId(Kind.OUTSIDE, null, -1, null);

    public static PlotId house(UUID owner, int slot) {
        return new PlotId(Kind.HOUSE, owner, slot, null);
    }

    public static PlotId world(String world) {
        return new PlotId(Kind.WORLD, null, -1, world);
    }

    public boolean isPlot() {
        return kind != Kind.OUTSIDE;
    }

    /**
     * Stable filesystem-safe storage key per plot; must not change shape without migrating what is on disk.
     */
    public String key() {
        return switch (kind) {
            case HOUSE -> "house/" + owner + "/" + slot;
            case WORLD -> "world/" + world;
            case OUTSIDE -> "outside";
        };
    }

    @Override
    public String toString() {
        return key();
    }
}
