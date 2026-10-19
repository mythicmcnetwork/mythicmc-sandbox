package com.mythicmc.sandboxmc.permission;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import com.mythicmc.sandboxmc.text.Strings;

/**
 * A context-aware action a player may attempt. Each constant carries a stable node string (for the rank/group engine) and the {@link Relationship}s allowed by default ({@link #allowedTo}); {@link Relationship#ADMIN} is always allowed and never listed, since {@link Access} short-circuits admins.
 * A {@link #grantable()} capability can be delegated by the owner to individual members; owner-only ({@link #VANISH}) and self-scoped ({@link #CLEAR_INVENTORY}) ones never are. Add a constant for every gated action and check it with {@link Access#can}.
 */
public enum Capability {

    /** Place or break blocks by hand. Owner-only; the guest guard cancels it for everyone else. */
    BUILD("sandbox.build", Strings.text("permission.capability.build.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /** WorldEdit tools: the {@code /wand} and the Build Tools menu (set, replace, walls, copy, undo). */
    WORLDEDIT("sandbox.worldedit", Strings.text("permission.capability.worldedit.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /** Change your own gamemode ({@code /gamemode}, {@code /gm}) in the house you stand in. */
    CHANGE_GAMEMODE("sandbox.gamemode", Strings.text("permission.capability.change-gamemode.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /** Vanish to moderate ({@code /vanish}): only meaningful in a house you own. */
    VANISH("sandbox.vanish", Strings.text("permission.capability.vanish.refusal"),
            EnumSet.of(Relationship.OWNER), false),

    /** Open the sandbox build menu (the pinned hotbar item / {@code /sandboxmenu}). */
    OPEN_MENU("sandbox.menu", Strings.text("permission.capability.open-menu.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /**
     * Fly inside the sandbox; the owner always may, a plain visitor never. Enforced by {@link com.mythicmc.sandboxmc.session.GameRuleService} on entry, not a block guard.
     */
    FLIGHT("sandbox.flight", Strings.text("permission.capability.flight.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /**
     * Configure containers: chest-mode menu and editing real contents. Without it a member uses containers as a guest does.
     */
    CONTAINERS("sandbox.containers", Strings.text("permission.capability.containers.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /** Place, edit and remove NPCs and their behaviours in this sandbox. */
    NPCS("sandbox.npcs", Strings.text("permission.capability.npcs.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /** Decorate: create and edit holograms, ambient particles and placed decorations. */
    DECOR("sandbox.decor", Strings.text("permission.capability.decor.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /**
     * The creator scripting suite: functions, dialogues, custom GUIs, presets, stats, custom items, regions, sound/particle studios.
     */
    SCRIPTING("sandbox.scripting", Strings.text("permission.capability.scripting.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /** Change this sandbox's world rules (the gamerules menu: pvp, time freeze, guest gamemode...). */
    WORLD_SETTINGS("sandbox.world", Strings.text("permission.capability.world-settings.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED), true),

    /**
     * Clear your own inventory ({@code /clear}). Self-scoped, so relationship does not restrict it.
     */
    CLEAR_INVENTORY("sandbox.clear", Strings.text("permission.capability.clear-inventory.refusal"),
            EnumSet.of(Relationship.OWNER, Relationship.TRUSTED, Relationship.VISITOR, Relationship.NONE), false);

    private final String node;
    private final String refusal;
    private final Set<Relationship> allowedTo;
    private final boolean memberGrantable;

    Capability(String node, String refusal, Set<Relationship> allowedTo, boolean memberGrantable) {
        this.node = node;
        this.refusal = refusal;
        this.allowedTo = allowedTo;
        this.memberGrantable = memberGrantable;
    }

    public String node() {
        return node;
    }

    /**
     * What a player hears when refused. Lives here because the gate answers first: {@code SandboxCommands.register} turns it into the command's condition, so an executor-side sentence is unreachable.
     */
    public String refusal() {
        return refusal;
    }

    public boolean allows(Relationship relationship) {
        return allowedTo.contains(relationship);
    }

    public boolean grantable() {
        return memberGrantable;
    }

    public static List<Capability> grantableValues() {
        return Arrays.stream(values()).filter(Capability::grantable).toList();
    }
}
