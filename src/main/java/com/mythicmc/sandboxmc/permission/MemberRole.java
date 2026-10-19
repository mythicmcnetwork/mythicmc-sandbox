package com.mythicmc.sandboxmc.permission;

import net.minestom.server.item.Material;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import com.mythicmc.sandboxmc.text.Strings;

/**
 * A named trust level for a sandbox member, carrying the {@link Capability capabilities} it grants. The roles are a strict ladder (each grants everything below it plus its own additions) and {@link #rank()} is the rung, so a comparison answers "at least Decorator".
 * {@link #fromLegacy} maps the old per-capability grants in saved members.json onto the lowest rung covering them.
 */
public enum MemberRole {

    /**
     * In name only: may walk in and nothing more. Where a new member starts, so adding somebody never grants power.
     */
    GUEST(Strings.text("permission.member-role.guest.label"), "#9AA0A6", Material.LEATHER_BOOTS,
            Strings.text("permission.member-role.guest.blurb"),
            EnumSet.noneOf(Capability.class)),

    /** Hands-on building: place and break, fly around, open the menu, switch their own gamemode. */
    BUILDER(Strings.text("permission.member-role.builder.label"), "#7BE05D", Material.GRASS_BLOCK,
            Strings.text("permission.member-role.builder.blurb"),
            EnumSet.of(Capability.BUILD, Capability.OPEN_MENU, Capability.FLIGHT,
                    Capability.CHANGE_GAMEMODE)),

    /** Builder plus the heavy tools and everything cosmetic: build tools, decorations, containers. */
    DECORATOR(Strings.text("permission.member-role.decorator.label"), "#5BC8E8", Material.LANTERN,
            Strings.text("permission.member-role.decorator.blurb"),
            EnumSet.of(Capability.BUILD, Capability.OPEN_MENU, Capability.FLIGHT,
                    Capability.CHANGE_GAMEMODE, Capability.WORLDEDIT, Capability.DECOR,
                    Capability.CONTAINERS)),

    /** Decorator plus the things that make a sandbox playable: NPCs and the whole scripting suite. */
    CREATOR(Strings.text("permission.member-role.creator.label"), "#C9A7FF", Material.REPEATER,
            Strings.text("permission.member-role.creator.blurb"),
            EnumSet.of(Capability.BUILD, Capability.OPEN_MENU, Capability.FLIGHT,
                    Capability.CHANGE_GAMEMODE, Capability.WORLDEDIT, Capability.DECOR,
                    Capability.CONTAINERS, Capability.NPCS, Capability.SCRIPTING)),

    /**
     * Every delegable function, world rules included; only the member list and the sandbox itself stay with the owner.
     */
    MANAGER(Strings.text("permission.member-role.manager.label"), "#FFBD26", Material.NETHER_STAR,
            Strings.text("permission.member-role.manager.blurb"),
            EnumSet.copyOf(Capability.grantableValues()));

    public static final MemberRole DEFAULT = GUEST;

    private final String label;
    private final String color;
    private final Material material;
    private final String blurb;
    private final Set<Capability> capabilities;

    MemberRole(String label, String color, Material material, String blurb,
               Set<Capability> capabilities) {
        this.label = label;
        this.color = color;
        this.material = material;
        this.blurb = blurb;
        this.capabilities = Collections.unmodifiableSet(capabilities);
    }

    public String label() {
        return label;
    }

    public String color() {
        return color;
    }

    public Material material() {
        return material;
    }

    public String blurb() {
        return blurb;
    }

    public Set<Capability> capabilities() {
        return capabilities;
    }

    public boolean includes(Capability capability) {
        return capability != null && capabilities.contains(capability);
    }

    public int rank() {
        return ordinal();
    }

    public static List<MemberRole> ladder() {
        return List.of(values());
    }

    public static MemberRole parse(String name) {
        if (name == null) {
            return DEFAULT;
        }
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return DEFAULT;
        }
    }

    /**
     * The lowest rung covering everything a member held under the old per-capability model, so an upgrade never takes access away.
     */
    public static MemberRole fromLegacy(Set<Capability> granted) {
        if (granted == null || granted.isEmpty()) {
            return GUEST;
        }
        for (MemberRole role : values()) {
            if (role.capabilities.containsAll(granted)) {
                return role;
            }
        }
        return MANAGER;
    }
}
