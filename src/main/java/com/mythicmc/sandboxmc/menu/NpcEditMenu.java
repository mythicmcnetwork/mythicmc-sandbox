package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.behaviour.BehaviourListMenu;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.NpcVariants;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

public final class NpcEditMenu extends ChestMenu {

    private static final String CLEAR_DIALOGUE = "(none)";

    private final Npc npc;

    public NpcEditMenu(Npc npc) {
        super(Strings.text("menu.npc-edit-menu.title"));
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new NpcEditMenu(npc).open(player);
    }

    @Override
    protected void registerButtons() {
        ChestLayouts.INSIDE.distribute(tiles(), this::reg);
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        // Remove sits on the bottom bar, not the tile grid, which grows and shrinks per NPC. Right of Close, slot 50.
        reg(size.bottomCenter() + 1, tile(Material.TNT, "#F55C5C", "remove", null, "remove.cta", this::confirmRemove));
    }

    private List<ChestButton> tiles() {
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        List<ChestButton> tiles = new ArrayList<>();
        tiles.add(toggle(Material.ENDER_EYE, "#54b4f0", "look-at-player", npc::lookAtPlayer, npc::lookAtPlayer));
        // No Hologram tile: holograms are made in the Holograms menu and linked to an NPC from there.
        // One tile for the whole glow: the on/off switch lives in the picker with the colors. Off rather than a color
        // the player cannot see: "Default" would read as a white outline.
        NamedTextColor glow = npc.glowColor();
        String glowValue = !npc.glow() ? t("glow-color.off")
                : glow == null ? t("glow-color.default") : NpcChoiceMenu.glowNamed(glow);
        tiles.add(action(glow == null ? Material.WHITE_DYE : NpcChoiceMenu.glowMaterial(glow), "#56d6d6",
                t("glow-color.name"), lore(t("glow-color.description"), t("glow-color.current", "value", glowValue),
                        "click-to-choose"), p -> NpcChoiceMenu.glow(npc).display(p)));
        tiles.add(toggle(Material.MUSIC_DISC_11, "#b0bec5", "silent", npc::silent, npc::silent));
        tiles.add(toggle(Material.FEATHER, "#80deea", "no-gravity", npc::noGravity, npc::noGravity));
        if (npc.villager()) {
            tiles.add(tile(Material.GRASS_BLOCK, "#9ccc65", "biome", npc.villagerType().key().value(), "click-to-choose",
                    p -> NpcChoiceMenu.biome(npc).display(p)));
            tiles.add(tile(Material.EMERALD, "#48c9b0", "profession", npc.villagerProfession().key().value(),
                    "click-to-choose", p -> NpcChoiceMenu.profession(npc).display(p)));
        }
        if (npc.hasVariants()) {
            NpcVariants.Variant current = npc.currentVariant();
            String trait = NpcVariants.trait(npc.getEntityType());
            tiles.add(action(Material.fromKey(current.material()), "#f2a65a",
                    Character.toUpperCase(trait.charAt(0)) + trait.substring(1),
                    lore(t("variant.description", "trait", trait, "entity", pretty), currentLine(current.label()),
                            "click-to-choose"), p -> NpcChoiceMenu.variant(npc).display(p)));
        }
        if (npc.ageable()) {
            tiles.add(toggle(Material.EGG, "#f7c6e0", "baby", npc::baby, npc::baby));
        }
        if (npc.isPlayer()) {
            String skin = t("skin-label." + npc.skin().mode().name().toLowerCase());
            tiles.add(tile(Material.PLAYER_HEAD, "#f5b971", "skin", skin, "click-to-choose",
                    p -> NpcChoiceMenu.skin(npc).display(p)));
            tiles.add(tile(Material.ARMOR_STAND, "#7fd0ff", "pose", NpcChoiceMenu.poseLabel(npc.pose()), "click-to-choose",
                    p -> NpcChoiceMenu.pose(npc).display(p)));
        }
        Material icon = SpawnableEntities.icon(npc.getEntityType());
        tiles.add(action(icon != null ? icon : Material.VILLAGER_SPAWN_EGG, "#d98aff", t("change-entity.name"),
                lore(t("change-entity.description"), currentLine(pretty), "click-to-open"),
                p -> new NpcTypeMenu(new NpcTypeMenu.Purpose.Change(npc), "").display(p)));
        tiles.add(tile(Material.IRON_CHESTPLATE, "#e0e0e0", "equipment", null, "click-to-open",
                p -> new NpcEquipmentMenu(npc).open(p)));
        tiles.add(action(Material.REPEATER, "#f25fc4", t("behaviour.name"), lore(t("behaviour.description"),
                t("behaviour.count", "count", npc.behaviours().behaviours.size()), "click-to-open"),
                p -> new BehaviourListMenu(npc, 0).open(p)));
        tiles.add(tile(Material.OAK_HANGING_SIGN, "#9b6bff", "dialogue",
                npc.dialogueId() != null ? npc.dialogueId() : t("dialogue.none"), "click-to-choose", this::chooseDialogue));
        tiles.add(locationTile());
        tiles.add(tile(Material.BUNDLE, "#f0c14b", "pickup", null, "pickup.cta", this::pickUp));
        return tiles;
    }

    private static String t(String key, Object... fills) {
        return Strings.text("menu.npc-edit-menu." + key, fills);
    }

    private static String currentLine(String value) {
        return t("current-white", "value", value);
    }

    /** Description, the current value when there is one, then the call to action. */
    private static Lore lore(String description, @Nullable String current, String ctaKey) {
        Lore lore = MenuBar.wrapped(description, "");
        if (current != null) {
            lore.add(current).addEmpty();
        }
        return lore.add(t(ctaKey));
    }

    /** A tile named and described by its {@code key}'s .name and .description strings. */
    private static ChestButton tile(Material material, String hex, String key, @Nullable String current, String ctaKey,
                                    Consumer<Player> handler) {
        return action(material, hex, t(key + ".name"),
                lore(t(key + ".description"), current == null ? null : currentLine(current), ctaKey), handler);
    }

    private static ChestButton action(Material material, String hex, String label, Lore lore, Consumer<Player> handler) {
        return new TileButton(MenuBar.tile(material, "<" + hex + ">" + label, lore), handler);
    }

    /** A switch; flipping it leaves a chat record, since the tile alone shows nothing once the menu closes. */
    private ChestButton toggle(Material material, String hex, String key, BooleanSupplier get, Consumer<Boolean> set) {
        boolean on = get.getAsBoolean();
        Lore lore = MenuBar.wrapped("<gray>" + t(key + ".description"), "",
                t(on ? "toggle.on" : "toggle.off"), "", t("toggle.cta"));
        return new TileButton(MenuBar.tile(material, "<" + hex + ">" + t(key + ".name"), lore, on), player -> {
            Sounds.success(player);
            set.accept(!get.getAsBoolean());
            boolean now = get.getAsBoolean();
            Msg.changed(player, now ? Msg.SUCCESS : Msg.WARN, "menu.npc-edit-menu.feedback.subject",
                    now ? "menu.npc-edit-menu.feedback.toggle-on" : "menu.npc-edit-menu.feedback.toggle-off",
                    "setting", Strings.text(player, "menu.npc-edit-menu." + key + ".name"));
            reopen(player);
        });
    }

    private void chooseDialogue(Player player) {
        House house = SandboxServices.houses().byInstance(npc.getInstance());
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        List<String> options = new ArrayList<>();
        options.add(CLEAR_DIALOGUE);
        options.addAll(SandboxServices.dialogueStore().dialogues(house).keySet());
        new PickerMenu<>(t("dialogue-picker.title"), options, 0,
                id -> CLEAR_DIALOGUE.equals(id) ? t("dialogue-picker.clear-label") : id,
                id -> CLEAR_DIALOGUE.equals(id) ? Material.BARRIER : Material.WRITABLE_BOOK,
                t("dialogue-picker.action"), t("dialogue-picker.back"),
                (p, id) -> {
                    boolean clear = CLEAR_DIALOGUE.equals(id);
                    npc.dialogueId(clear ? null : id);
                    Sounds.success(p);
                    if (clear) {
                        Msg.changed(p, Msg.WARN, "menu.npc-edit-menu.feedback.dialogue-subject",
                                "menu.npc-edit-menu.feedback.dialogue-cleared");
                    } else {
                        Msg.changed(p, Msg.SUCCESS, "menu.npc-edit-menu.feedback.dialogue-subject",
                                "menu.npc-edit-menu.feedback.dialogue-set", "id", MiniText.escape(id));
                    }
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void confirmRemove(Player player) {
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + t("confirm-remove.title"))
                .lore(Strings.lines("menu.npc-edit-menu.confirm-remove.lore"))
                .build();
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        new ConfirmMenu(t("confirm-remove.menu-title"), question, confirmer -> {
            AuditLog.record(confirmer, AuditAction.NPC_DELETED, pretty, t("confirm-remove.audit-detail"),
                    SpawnableEntities.icon(npc.getEntityType()));
            npc.remove();
            confirmer.closeInventory();
            Sounds.success(confirmer);
            Msg.banner(confirmer, Msg.SUCCESS, t("confirm-remove.banner-subject"),
                    t("confirm-remove.banner-detail", "name", pretty));
        }, this::reopen).open(player);
    }

    private ChestButton locationTile() {
        Pos pos = npc.getPosition();
        Lore lore = MenuBar.wrapped(t("location.description"), "",
                t("location.x", "value", round(pos.x())), t("location.y", "value", round(pos.y())),
                t("location.z", "value", round(pos.z())), "",
                t("location.yaw", "value", round(pos.yaw())), t("location.pitch", "value", round(pos.pitch())), "",
                Cta.right(t("location.edit-cta")), Cta.left(t("location.teleport-cta")));
        return new TileButton(MenuBar.tile(Material.COMPASS, t("location.name"), lore),
                player -> {
                    Sounds.success(player);
                    player.closeInventory();
                    player.teleport(npc.getPosition());
                },
                // moveTo, not teleport, so a sitting NPC brings its seat along. A linked hologram follows on its own
                // tick, off the NPC's head anchor, so there is nothing to re-place.
                player -> new LocationMenu(t("location.subject"), npc, npc::moveTo, Capability.NPCS, t("title"),
                        this::reopen).open(player));
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    private void pickUp(Player player) {
        Material icon = SpawnableEntities.icon(npc.getEntityType());
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        EntitySnapshot snapshot = EntitySnapshot.of(npc);
        ItemStack item = EntityPickup.of(npc, icon != null ? icon : Material.ARMOR_STAND,
                t("pickup-item.name", "name", pretty),
                Strings.lines("menu.npc-edit-menu.pickup-item.lore").toArray(String[]::new));

        // Register the pickup so a dropped or lost item never destroys the NPC: it stays listed in /npcs to recover.
        House house = SandboxServices.houses().byInstance(player.getInstance());
        if (house != null) {
            String storageId = UUID.randomUUID().toString();
            house.storedNpcs().add(storageId, snapshot);
            AuditLog.record(house, player, AuditAction.NPC_DELETED, pretty, t("pickup.audit-detail"),
                    player.getPosition(), icon);
            item = EntityPickup.tagStored(item, house.owner(), house.slot(), storageId);
        }

        npc.remove();
        player.getInventory().addItemStack(item);
        player.closeInventory();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, t("pickup.banner-subject"), t("pickup.banner-detail", "name", pretty));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
