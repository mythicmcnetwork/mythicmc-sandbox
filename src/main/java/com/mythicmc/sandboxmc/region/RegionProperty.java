package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/**
 * Everything a region can override, stored in {@link Region#properties} as id to string value. A missing value means
 * Default: the next lower-priority region decides, else the sandbox. Toggles store "on"/"off" and On always means the
 * thing happens. Ids are persisted and read by scripts (set_region_property), so never rename one.
 */
public enum RegionProperty {
    ACTIVE("active", PropertyCategory.GENERAL, Kind.SWITCH, Material.REDSTONE_TORCH),
    ENTRY("entry", PropertyCategory.GENERAL, Kind.CHOICE, Material.IRON_DOOR, "everyone", "members", "nobody"),
    GAMEMODE("gamemode", PropertyCategory.GENERAL, Kind.CHOICE, Material.DIAMOND_CHESTPLATE,
            "survival", "creative", "adventure", "spectator"),
    ENTER_MESSAGE("enter_message", PropertyCategory.GENERAL, Kind.TEXT, Material.OAK_SIGN),
    LEAVE_MESSAGE("leave_message", PropertyCategory.GENERAL, Kind.TEXT, Material.DARK_OAK_SIGN),

    PVP("pvp", PropertyCategory.COMBAT, Kind.TOGGLE, Material.IRON_SWORD),
    COMBAT_STYLE("combat_style", PropertyCategory.COMBAT, Kind.CHOICE, Material.SHIELD, "modern", "legacy"),

    DAMAGE("damage", PropertyCategory.HEALTH, Kind.TOGGLE, Material.TOTEM_OF_UNDYING),
    DAMAGE_TAKEN("damage_taken", PropertyCategory.HEALTH, Material.GOLDEN_APPLE, 0, 10),
    FALL_DAMAGE("fall_damage", PropertyCategory.HEALTH, Kind.TOGGLE, Material.FEATHER),
    FIRE_DAMAGE("fire_damage", PropertyCategory.HEALTH, Kind.TOGGLE, Material.FLINT_AND_STEEL),
    DROWNING("drowning", PropertyCategory.HEALTH, Kind.TOGGLE, Material.WATER_BUCKET),
    VOID_DAMAGE("void_damage", PropertyCategory.HEALTH, Kind.TOGGLE, Material.ENDER_EYE),

    BLOCK_BREAK("block_break", PropertyCategory.BUILDING, Kind.TOGGLE, Material.DIAMOND_PICKAXE),
    BLOCK_PLACE("block_place", PropertyCategory.BUILDING, Kind.TOGGLE, Material.GRASS_BLOCK),
    INTERACT("interact", PropertyCategory.BUILDING, Kind.TOGGLE, Material.LEVER),
    VISITOR_MINING("visitor_mining", PropertyCategory.BUILDING, Kind.TOGGLE, Material.IRON_PICKAXE),

    ITEM_DROP("item_drop", PropertyCategory.ITEMS, Kind.TOGGLE, Material.DROPPER),
    ITEM_PICKUP("item_pickup", PropertyCategory.ITEMS, Kind.TOGGLE, Material.HOPPER),

    FLIGHT("flight", PropertyCategory.MOVEMENT, Kind.TOGGLE, Material.ELYTRA),
    WALK_SPEED("walk_speed", PropertyCategory.MOVEMENT, Material.SUGAR, 0, 5),
    JUMP_STRENGTH("jump_strength", PropertyCategory.MOVEMENT, Material.RABBIT_FOOT, 0, 5),
    GRAVITY("gravity", PropertyCategory.MOVEMENT, Material.ANVIL, 0, 5),
    SIZE("size", PropertyCategory.MOVEMENT, Material.RED_MUSHROOM, 0.1, 5);

    /** How a value is stored and edited. TOGGLE has a Default; SWITCH is plain on/off with on as its default. */
    public enum Kind { TOGGLE, SWITCH, CHOICE, NUMBER, TEXT }

    public static final String ON = "on";
    public static final String OFF = "off";
    public static final int MAX_TEXT = 256;

    private final String id;
    private final PropertyCategory category;
    private final Kind kind;
    private final Material icon;
    private final List<String> options;
    private final double min;
    private final double max;

    RegionProperty(String id, PropertyCategory category, Kind kind, Material icon, String... options) {
        this(id, category, kind, icon, List.of(options), 0, 0);
    }

    RegionProperty(String id, PropertyCategory category, Material icon, double min, double max) {
        this(id, category, Kind.NUMBER, icon, List.of(), min, max);
    }

    RegionProperty(String id, PropertyCategory category, Kind kind, Material icon, List<String> options,
                   double min, double max) {
        this.id = id;
        this.category = category;
        this.kind = kind;
        this.icon = icon;
        this.options = kind == Kind.TOGGLE || kind == Kind.SWITCH ? List.of(ON, OFF) : options;
        this.min = min;
        this.max = max;
    }

    public String id() {
        return id;
    }

    public PropertyCategory category() {
        return category;
    }

    public Kind kind() {
        return kind;
    }

    public Material icon() {
        return icon;
    }

    /** The stored values a cycle steps through, without Default. Empty for NUMBER and TEXT. */
    public List<String> options() {
        return options;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    private String key() {
        return "region.property." + id.replace('_', '-');
    }

    public String label() {
        return Strings.text(key() + ".label");
    }

    public String description() {
        return Strings.text(key() + ".description");
    }

    /** The menu label of a stored option, e.g. "Members Only" for entry=members. */
    public String optionLabel(String value) {
        return switch (kind) {
            case TOGGLE, SWITCH -> Strings.text(ON.equals(value) ? "region.property-value.on" : "region.property-value.off");
            case CHOICE -> Strings.text(key() + ".option." + value);
            case NUMBER -> Strings.text("region.property-value.number", "value", formatNumber(Double.parseDouble(value)));
            case TEXT -> value;
        };
    }

    public static String formatNumber(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : String.valueOf(Math.round(value * 100) / 100.0);
    }

    /**
     * The canonical stored form of a typed value: "on"/"off" for toggles (yes/no, true/false, allow/deny also read),
     * the option id for choices, a number in range, or the text itself. Throws naming the property on a bad value.
     */
    public String normalize(String raw) {
        String value = raw == null ? "" : raw.trim();
        String lower = value.toLowerCase(Locale.ROOT);
        switch (kind) {
            case TOGGLE, SWITCH -> {
                return switch (lower) {
                    case "on", "true", "yes", "allow", "enabled" -> ON;
                    case "off", "false", "no", "deny", "disabled" -> OFF;
                    default -> throw new IllegalArgumentException(id + " takes on or off, not '" + value + "'");
                };
            }
            case CHOICE -> {
                if (!options.contains(lower)) {
                    throw new IllegalArgumentException(id + " takes one of " + String.join(", ", options)
                            + ", not '" + value + "'");
                }
                return lower;
            }
            case NUMBER -> {
                double number;
                try {
                    number = Double.parseDouble(lower.startsWith("x") ? lower.substring(1) : lower);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(id + " takes a number, not '" + value + "'");
                }
                if (!(number >= min && number <= max)) {
                    throw new IllegalArgumentException(id + " takes a number from " + formatNumber(min) + " to "
                            + formatNumber(max) + ", not '" + value + "'");
                }
                return formatNumber(number);
            }
            case TEXT -> {
                if (value.isEmpty() || value.length() > MAX_TEXT) {
                    throw new IllegalArgumentException(id + " takes 1 to " + MAX_TEXT + " characters of text");
                }
                return value;
            }
        }
        throw new IllegalStateException("unhandled property kind " + kind);
    }

    public static RegionProperty byId(String id) {
        if (id == null) {
            return null;
        }
        String wanted = id.trim().toLowerCase(Locale.ROOT);
        for (RegionProperty property : values()) {
            if (property.id.equals(wanted)) {
                return property;
            }
        }
        return null;
    }

    public static List<RegionProperty> in(PropertyCategory category) {
        return Arrays.stream(values()).filter(p -> p.category == category).toList();
    }

    public static List<String> ids() {
        return Arrays.stream(values()).map(RegionProperty::id).toList();
    }
}
