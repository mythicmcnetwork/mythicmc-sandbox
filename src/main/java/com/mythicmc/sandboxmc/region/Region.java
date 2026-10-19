package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.engine.Behaviour;
import net.minestom.server.coordinate.Point;

/**
 * One named volume in a house: a union of {@link RegionBox}es plus the {@link RegionProperty} values it overrides
 * and its own engine {@link Behaviour}s. Overlaps resolve by {@link #priority}, higher wins. Plain mutable fields for
 * Gson. {@link #live} holds values a script set at runtime: they win over the saved ones and are never written.
 */
public final class Region {

    /** A live value that forces Default, as opposed to removing the live value to fall back to the saved one. */
    public static final String LIVE_DEFAULT = "default";

    public String name;
    public List<RegionBox> boxes = new ArrayList<>();
    public int priority = 0;
    public Map<String, String> properties = new ConcurrentHashMap<>();
    public List<Behaviour> behaviours = new ArrayList<>();

    public transient Map<String, String> live = new ConcurrentHashMap<>();

    // Pre-properties saves, folded into properties by afterLoad() and never written again.
    Map<String, String> flags;
    String gamemode;
    String pvpStyle;
    String enterMessage;
    String leaveMessage;

    public Region() {
    }

    public Region(String name) {
        this.name = name;
    }

    /** Converts the old tri-state flags and one-off fields into properties; idempotent. */
    void afterLoad() {
        Map<String, String> merged = new ConcurrentHashMap<>();
        if (flags != null) {
            flags.forEach((flag, state) -> {
                RegionProperty property = RegionProperty.byId("FLY".equals(flag) ? "flight" : flag);
                if (property != null && state != null && !"UNSET".equals(state)) {
                    merged.put(property.id(), "ALLOW".equals(state) ? RegionProperty.ON : RegionProperty.OFF);
                }
            });
        }
        legacy(merged, RegionProperty.GAMEMODE, gamemode == null ? null : gamemode.toLowerCase(Locale.ROOT));
        legacy(merged, RegionProperty.COMBAT_STYLE, pvpStyle);
        legacy(merged, RegionProperty.ENTER_MESSAGE, enterMessage);
        legacy(merged, RegionProperty.LEAVE_MESSAGE, leaveMessage);
        if (properties != null) {
            properties.forEach((id, value) -> {
                if (id != null && value != null) {
                    merged.put(id, value);
                }
            });
        }
        properties = merged;
        live = new ConcurrentHashMap<>();
        if (boxes == null) {
            boxes = new ArrayList<>();
        }
        if (behaviours == null) {
            behaviours = new ArrayList<>();
        }
        flags = null;
        gamemode = pvpStyle = enterMessage = leaveMessage = null;
    }

    private static void legacy(Map<String, String> into, RegionProperty property, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        try {
            into.put(property.id(), property.normalize(value));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("region migration: " + e.getMessage(), e);
        }
    }

    public boolean contains(Point p) {
        for (RegionBox box : boxes) {
            if (box.contains(p)) {
                return true;
            }
        }
        return false;
    }

    /** The value in force: a script's live value, else the saved one; null means Default. */
    public String value(RegionProperty property) {
        String override = live.get(property.id());
        if (override != null) {
            return LIVE_DEFAULT.equals(override) ? null : override;
        }
        return properties.get(property.id());
    }

    public String saved(RegionProperty property) {
        return properties.get(property.id());
    }

    /** The raw live entry ({@link #LIVE_DEFAULT} included), or null when no script has touched it. */
    public String liveValue(RegionProperty property) {
        return live.get(property.id());
    }

    /** Saves a canonical value from {@link RegionProperty#normalize}, or clears it to Default with null. */
    public void set(RegionProperty property, String value) {
        if (value == null) {
            properties.remove(property.id());
        } else {
            properties.put(property.id(), value);
        }
    }

    /** A script's runtime value; null drops it so the saved value applies again. */
    public void setLive(RegionProperty property, String value) {
        if (value == null) {
            live.remove(property.id());
        } else {
            live.put(property.id(), value);
        }
    }

    public boolean active() {
        return !RegionProperty.OFF.equals(value(RegionProperty.ACTIVE));
    }

    public long countIn(PropertyCategory category) {
        return RegionProperty.in(category).stream().filter(p -> properties.containsKey(p.id())).count();
    }
}
