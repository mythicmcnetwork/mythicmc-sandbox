package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/**
 * Every audit row names one of these. Keep each dbKey stable once shipped.
 */
public enum AuditAction {
    SETTING_RENAME("setting.rename", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.setting-rename.phrase"), Material.NAME_TAG),
    SETTING_ICON("setting.icon", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.setting-icon.phrase"), Material.ITEM_FRAME),
    SETTING_PUBLISH("setting.publish", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.setting-publish.phrase"), Material.OAK_DOOR),
    SETTING_CATEGORY("setting.category", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.setting-category.phrase"), Material.BOOKSHELF),
    PUBLISH_REVIEWED("publish.reviewed", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.publish-reviewed.phrase"), Material.ENDER_EYE),
    SETTING_SPAWN("setting.spawn", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.setting-spawn.phrase"), Material.RESPAWN_ANCHOR),
    // Settings, not Logic: the board is edited from the Settings menu.
    SCOREBOARD_EDITED("scoreboard.edited", AuditCategory.SETTINGS,
            Strings.text("audit.audit-action.scoreboard-edited.phrase"), Material.OAK_SIGN),

    MEMBER_ADDED("member.added", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.member-added.phrase"), Material.PLAYER_HEAD),
    MEMBER_REMOVED("member.removed", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.member-removed.phrase"), Material.SKELETON_SKULL),
    MEMBER_ROLE_SET("member.role", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.member-role-set.phrase"), Material.DIAMOND),
    /** No longer written; kept so old rows render. */
    MEMBER_GRANTED("member.granted", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.member-granted.phrase"), Material.DIAMOND),
    /** No longer written; kept so old rows render. */
    MEMBER_REVOKED("member.revoked", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.member-revoked.phrase"), Material.COAL),
    INVITE_SENT("invite.sent", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.invite-sent.phrase"), Material.PAPER),
    INVITE_REVOKED("invite.revoked", AuditCategory.MEMBERS,
            Strings.text("audit.audit-action.invite-revoked.phrase"), Material.FLINT),

    BUILD_EDIT("build.edit", AuditCategory.BUILD,
            Strings.text("audit.audit-action.build-edit.phrase"), Material.DIAMOND_PICKAXE),
    BLOCK_EDIT("block.edit", AuditCategory.BUILD,
            Strings.text("audit.audit-action.block-edit.phrase"), Material.GRASS_BLOCK),
    /** No longer written (the Axiom bridge is gone); kept so old rows render. */
    AXIOM_EDIT("axiom.edit", AuditCategory.BUILD,
            Strings.text("audit.audit-action.axiom-edit.phrase"), Material.BRUSH),
    BUILD_UNDO("build.undo", AuditCategory.BUILD,
            Strings.text("audit.audit-action.build-undo.phrase"), Material.LEVER),
    BUILD_REDO("build.redo", AuditCategory.BUILD,
            Strings.text("audit.audit-action.build-redo.phrase"), Material.LEVER),

    NPC_CREATED("npc.created", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.npc-created.phrase"), Material.PLAYER_HEAD),
    NPC_DELETED("npc.deleted", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.npc-deleted.phrase"), Material.SKELETON_SKULL),
    HOLOGRAM_CREATED("hologram.created", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.hologram-created.phrase"), Material.END_ROD),
    HOLOGRAM_DELETED("hologram.deleted", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.hologram-deleted.phrase"), Material.STICK),
    ITEM_CREATED("item.created", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.item-created.phrase"), Material.CHEST),
    ITEM_DELETED("item.deleted", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.item-deleted.phrase"), Material.HOPPER),
    GUI_CREATED("gui.created", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.gui-created.phrase"), Material.CRAFTING_TABLE),
    GUI_DELETED("gui.deleted", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.gui-deleted.phrase"), Material.HOPPER),
    COMPONENT_CREATED("component.created", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.component-created.phrase"), Material.STONE_BUTTON),
    COMPONENT_DELETED("component.deleted", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.component-deleted.phrase"), Material.HOPPER),
    CONTAINER_EDITED("container.edited", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.container-edited.phrase"), Material.BARREL),
    AXIOM_ENTITY_SPAWNED("axiom.entity.spawned", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.axiom-entity-spawned.phrase"), Material.ARMOR_STAND),
    AXIOM_ENTITY_REMOVED("axiom.entity.removed", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.axiom-entity-removed.phrase"), Material.HOPPER),
    AXIOM_ENTITY_EDITED("axiom.entity.edited", AuditCategory.CONTENT,
            Strings.text("audit.audit-action.axiom-entity-edited.phrase"), Material.ARMOR_STAND),

    FUNCTION_SAVED("function.saved", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.function-saved.phrase"), Material.BOOK),
    FUNCTION_DELETED("function.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.function-deleted.phrase"), Material.HOPPER),
    DIALOGUE_SAVED("dialogue.saved", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.dialogue-saved.phrase"), Material.OAK_SIGN),
    DIALOGUE_DELETED("dialogue.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.dialogue-deleted.phrase"), Material.HOPPER),
    CINEMATIC_SAVED("cinematic.saved", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.cinematic-saved.phrase"), Material.FILLED_MAP),
    CINEMATIC_DELETED("cinematic.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.cinematic-deleted.phrase"), Material.HOPPER),
    SCHEDULE_SAVED("schedule.saved", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.schedule-saved.phrase"), Material.CLOCK),
    SCHEDULE_DELETED("schedule.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.schedule-deleted.phrase"), Material.HOPPER),
    REGION_CREATED("region.created", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.region-created.phrase"), Material.LIGHT_BLUE_STAINED_GLASS),
    REGION_DELETED("region.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.region-deleted.phrase"), Material.HOPPER),
    TRIGGER_SAVED("trigger.saved", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.trigger-saved.phrase"), Material.TRIPWIRE_HOOK),
    TRIGGER_DELETED("trigger.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.trigger-deleted.phrase"), Material.HOPPER),
    COMMAND_SAVED("customcommand.saved", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.command-saved.phrase"), Material.COMMAND_BLOCK),
    COMMAND_DELETED("customcommand.deleted", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.command-deleted.phrase"), Material.HOPPER),
    GAMERULE_CHANGED("gamerule.changed", AuditCategory.LOGIC,
            Strings.text("audit.audit-action.gamerule-changed.phrase"), Material.CLOCK),

    HOUSE_UPGRADED("house.upgraded", AuditCategory.WORLD,
            Strings.text("audit.audit-action.house-upgraded.phrase"), Material.NETHER_STAR),
    // Outlives the sandbox: the tail is keyed by owner and slot, so it is readable after the plot is
    // archived.
    SANDBOX_DELETED("sandbox.deleted", AuditCategory.WORLD,
            Strings.text("audit.audit-action.sandbox-deleted.phrase"), Material.TNT),

    ADMIN_MODE_ON("admin.on", AuditCategory.STAFF,
            Strings.text("audit.audit-action.admin-mode-on.phrase"), Material.NETHERITE_SWORD),
    ADMIN_MODE_OFF("admin.off", AuditCategory.STAFF,
            Strings.text("audit.audit-action.admin-mode-off.phrase"), Material.IRON_SWORD),

    // Vanish, gamemode and give are NOT staff actions (owners do them routinely); the row's staff flag
    // marks the ones an admin took in someone else's sandbox.
    VANISH_TOGGLED("session.vanish", AuditCategory.COMMAND,
            Strings.text("audit.audit-action.vanish-toggled.phrase"), Material.POTION),
    GAMEMODE_CHANGED("session.gamemode", AuditCategory.COMMAND,
            Strings.text("audit.audit-action.gamemode-changed.phrase"), Material.GOLDEN_APPLE),
    ITEM_SPAWNED("session.give", AuditCategory.COMMAND,
            Strings.text("audit.audit-action.item-spawned.phrase"), Material.CHEST),
    COMMAND_RUN("command.run", AuditCategory.COMMAND,
            Strings.text("audit.audit-action.command-run.phrase"), Material.PAPER),
    COMMAND_REFUSED("command.refused", AuditCategory.COMMAND,
            Strings.text("audit.audit-action.command-refused.phrase"), Material.BARRIER),

    /** A row written by a version of the server that knew an action this one does not. */
    UNKNOWN("unknown", AuditCategory.COMMAND, Strings.text("audit.audit-action.unknown.phrase"), Material.PAPER);

    private final String dbKey;
    private final AuditCategory category;
    private final String phrase;
    private final Material icon;

    AuditAction(String dbKey, AuditCategory category, String phrase, Material icon) {
        this.dbKey = dbKey;
        this.category = category;
        this.phrase = phrase;
        this.icon = icon;
    }

    /** Never change one that has shipped. */
    public String dbKey() {
        return dbKey;
    }

    public AuditCategory category() {
        return category;
    }

    public String phrase() {
        return phrase;
    }

    public Material icon() {
        return icon;
    }

    /**
     * Whether the action's position is the thing that changed, not just where the actor stood. Regions
     * are deliberately absent: they log the menu position, not the drawn region. A new action is not a
     * destination until it is named here and its write site passes a real position.
     */
    public boolean locatable() {
        return switch (this) {
            case BUILD_EDIT, BLOCK_EDIT, AXIOM_EDIT, BUILD_UNDO, BUILD_REDO,
                 NPC_CREATED, NPC_DELETED, HOLOGRAM_CREATED, HOLOGRAM_DELETED, CONTAINER_EDITED,
                 AXIOM_ENTITY_SPAWNED, AXIOM_ENTITY_REMOVED, AXIOM_ENTITY_EDITED,
                 TRIGGER_SAVED, TRIGGER_DELETED,
                 SETTING_SPAWN -> true;
            default -> false;
        };
    }

    public static final AuditAction[] VALUES = values();
    private static final EnumQuery<String, AuditAction> BY_DB_KEY = new EnumQuery<>(VALUES, a -> a.dbKey);

    public static AuditAction byDbKey(String key) {
        return BY_DB_KEY.get(key, UNKNOWN);
    }
}
