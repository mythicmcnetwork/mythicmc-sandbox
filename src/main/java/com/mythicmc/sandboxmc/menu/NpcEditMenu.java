package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.NpcSkin;
import com.mythicmc.sandboxmc.npc.NpcVariants;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class NpcEditMenu extends ChestMenu {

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
        ChestLayouts.INSIDE.distribute(buildTiles(), this::reg);
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
        reg(size.bottomCenter() + 1, removeTile());
    }

    private List<ChestButton> buildTiles() {
        List<ChestButton> tiles = new ArrayList<>();

        tiles.add(toggle(Material.ENDER_EYE, "#54b4f0", Strings.text("menu.npc-edit-menu.look-at-player.name"),
                Strings.text("menu.npc-edit-menu.look-at-player.description"), npc.lookAtPlayer(),
                player -> {
                    npc.lookAtPlayer(!npc.lookAtPlayer());
                    toggled(player, "menu.npc-edit-menu.look-at-player.name", npc.lookAtPlayer());
                    reopen(player);
                }));

        // No Hologram tile: holograms are made in the Holograms menu and linked to an NPC from there.

        // One tile for the whole glow: the on/off switch lives in the picker with the colors.
        NamedTextColor glow = npc.glowColor();
        tiles.add(action(glow == null ? Material.WHITE_DYE : GlowColorMenu.material(glow), "#56d6d6",
                Strings.text("menu.npc-edit-menu.glow-color.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.glow-color.description"));
                    lore.addEmpty();
                    // Off rather than a color the player cannot see: "Default" would read as a white outline.
                    lore.add(Strings.text("menu.npc-edit-menu.glow-color.current", "value", !npc.glow()
                            ? Strings.text("menu.npc-edit-menu.glow-color.off")
                            : glow == null ? Strings.text("menu.npc-edit-menu.glow-color.default")
                            : GlowColorMenu.named(glow)));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                },
                player -> { new GlowColorMenu(npc).open(player); }));

        tiles.add(toggle(Material.MUSIC_DISC_11, "#b0bec5", Strings.text("menu.npc-edit-menu.silent.name"),
                Strings.text("menu.npc-edit-menu.silent.description"), npc.silent(),
                player -> {
                    npc.silent(!npc.silent());
                    toggled(player, "menu.npc-edit-menu.silent.name", npc.silent());
                    reopen(player);
                }));

        tiles.add(toggle(Material.FEATHER, "#80deea", Strings.text("menu.npc-edit-menu.no-gravity.name"),
                Strings.text("menu.npc-edit-menu.no-gravity.description"), npc.noGravity(),
                player -> {
                    npc.noGravity(!npc.noGravity());
                    toggled(player, "menu.npc-edit-menu.no-gravity.name", npc.noGravity());
                    reopen(player);
                }));

        if (npc.villager()) {
            tiles.add(action(Material.GRASS_BLOCK, "#9ccc65", Strings.text("menu.npc-edit-menu.biome.name"),
                    lore -> {
                        lore.wrap(Strings.text("menu.npc-edit-menu.biome.description"));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.current-white",
                                "value", npc.villagerType().key().value()));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                    },
                    player -> { new VillagerBiomeMenu(npc).open(player); }));

            tiles.add(action(Material.EMERALD, "#48c9b0", Strings.text("menu.npc-edit-menu.profession.name"),
                    lore -> {
                        lore.wrap(Strings.text("menu.npc-edit-menu.profession.description"));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.current-white",
                                "value", npc.villagerProfession().key().value()));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                    },
                    player -> { new VillagerProfessionMenu(npc).open(player); }));
        }

        if (npc.hasVariants()) {
            NpcVariants.Variant current = npc.currentVariant();
            String trait = NpcVariants.trait(npc.getEntityType());
            tiles.add(action(Material.fromKey(current.material()), "#f2a65a", capitalize(trait),
                    lore -> {
                        lore.wrap(Strings.text("menu.npc-edit-menu.variant.description",
                                "trait", trait, "entity", SpawnableEntities.prettyName(npc.getEntityType())));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.current-white", "value", current.label()));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                    },
                    player -> { new NpcVariantMenu(npc, 0).open(player); }));
        }

        if (npc.ageable()) {
            tiles.add(toggle(Material.EGG, "#f7c6e0", Strings.text("menu.npc-edit-menu.baby.name"),
                    Strings.text("menu.npc-edit-menu.baby.description"), npc.baby(),
                    player -> {
                        npc.baby(!npc.baby());
                        toggled(player, "menu.npc-edit-menu.baby.name", npc.baby());
                        reopen(player);
                    }));
        }

        if (npc.isPlayer()) {
            tiles.add(action(Material.PLAYER_HEAD, "#f5b971", Strings.text("menu.npc-edit-menu.skin.name"),
                    lore -> {
                        lore.wrap(Strings.text("menu.npc-edit-menu.skin.description"));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.current-white", "value", skinLabel(npc.skin())));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                    },
                    player -> { new NpcSkinMenu(npc).open(player); }));

            tiles.add(action(Material.ARMOR_STAND, "#7fd0ff", Strings.text("menu.npc-edit-menu.pose.name"),
                    lore -> {
                        lore.wrap(Strings.text("menu.npc-edit-menu.pose.description"));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.current-white",
                                "value", PosePickerMenu.label(npc.pose())));
                        lore.addEmpty();
                        lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                    },
                    player -> { new PosePickerMenu(npc).open(player); }));
        }

        Material currentIcon = SpawnableEntities.icon(npc.getEntityType());
        tiles.add(action(currentIcon != null ? currentIcon : Material.VILLAGER_SPAWN_EGG, "#d98aff",
                Strings.text("menu.npc-edit-menu.change-entity.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.change-entity.description"));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.current-white",
                            "value", SpawnableEntities.prettyName(npc.getEntityType())));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.click-to-open"));
                },
                player -> { new ChangeNpcTypeMenu(npc, 0, "").open(player); }));

        tiles.add(action(Material.IRON_CHESTPLATE, "#e0e0e0", Strings.text("menu.npc-edit-menu.equipment.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.equipment.description"));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.click-to-open"));
                },
                player -> { new NpcEquipmentMenu(npc).open(player); }));

        tiles.add(action(Material.REPEATER, "#f25fc4", Strings.text("menu.npc-edit-menu.behaviour.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.behaviour.description"));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.behaviour.count",
                            "count", npc.behaviours().behaviours.size()));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.click-to-open"));
                },
                player -> {
                    new com.mythicmc.sandboxmc.engine.behaviour.BehaviourListMenu(npc, 0).open(player);
                }));

        tiles.add(action(Material.OAK_HANGING_SIGN, "#9b6bff", Strings.text("menu.npc-edit-menu.dialogue.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.dialogue.description"));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.current-white", "value", npc.dialogueId() != null
                            ? npc.dialogueId() : Strings.text("menu.npc-edit-menu.dialogue.none")));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.click-to-choose"));
                },
                this::chooseDialogue));

        tiles.add(locationTile());

        tiles.add(action(Material.BUNDLE, "#f0c14b", Strings.text("menu.npc-edit-menu.pickup.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.pickup.description"));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.pickup.cta"));
                },
                this::pickUp));

        return tiles;
    }

    /** Remove sits on the bottom bar, not the tile grid, which grows and shrinks per NPC. Right of Close, slot 50. */
    private ChestButton removeTile() {
        return action(Material.TNT, "#F55C5C", Strings.text("menu.npc-edit-menu.remove.name"),
                lore -> {
                    lore.wrap(Strings.text("menu.npc-edit-menu.remove.description"));
                    lore.addEmpty();
                    lore.add(Strings.text("menu.npc-edit-menu.remove.cta"));
                },
                this::confirmRemove);
    }

    private static final String CLEAR_DIALOGUE = "(none)";

    private void chooseDialogue(Player player) {
        House house = SandboxServices.houses().byInstance(npc.getInstance());
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        List<String> options = new ArrayList<>();
        options.add(CLEAR_DIALOGUE);
        options.addAll(SandboxServices.dialogueStore().dialogues(house).keySet());
        new PickerMenu<>(Strings.text("menu.npc-edit-menu.dialogue-picker.title"), options, 0,
                id -> CLEAR_DIALOGUE.equals(id) ? Strings.text("menu.npc-edit-menu.dialogue-picker.clear-label") : id,
                id -> Material.fromKey(CLEAR_DIALOGUE.equals(id) ? "minecraft:barrier" : "minecraft:writable_book"),
                Strings.text("menu.npc-edit-menu.dialogue-picker.action"),
                Strings.text("menu.npc-edit-menu.dialogue-picker.back"),
                (p, id) -> {
                    npc.dialogueId(CLEAR_DIALOGUE.equals(id) ? null : id);
                    Sounds.success(p);
                    if (CLEAR_DIALOGUE.equals(id)) {
                        Msg.changed(p, Msg.WARN, "menu.npc-edit-menu.feedback.dialogue-subject",
                                "menu.npc-edit-menu.feedback.dialogue-cleared");
                    } else {
                        Msg.changed(p, Msg.SUCCESS, "menu.npc-edit-menu.feedback.dialogue-subject",
                                "menu.npc-edit-menu.feedback.dialogue-set", "id", MiniText.escape(id));
                    }
                    new NpcEditMenu(npc).open(p);
                },
                this::reopen).open(player);
    }

    private void confirmRemove(Player player) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:tnt"))
                .name(Style.DESTRUCTIVE + Strings.text("menu.npc-edit-menu.confirm-remove.title"))
                .lore(Strings.lines("menu.npc-edit-menu.confirm-remove.lore"))
                .build();
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        new ConfirmMenu(Strings.text("menu.npc-edit-menu.confirm-remove.menu-title"), question,
                confirmer -> {
                    AuditLog.record(confirmer, AuditAction.NPC_DELETED,
                            pretty, Strings.text("menu.npc-edit-menu.confirm-remove.audit-detail"),
                            SpawnableEntities.icon(npc.getEntityType()));
                    npc.remove();
                    confirmer.closeInventory();
                    Sounds.success(confirmer);
                    Msg.banner(confirmer, Msg.SUCCESS, Strings.text("menu.npc-edit-menu.confirm-remove.banner-subject"),
                            Strings.text("menu.npc-edit-menu.confirm-remove.banner-detail", "name", pretty));
                },
                this::reopen).open(player);
    }

    private ChestButton locationTile() {
        Pos pos = npc.getPosition();
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.npc-edit-menu.location.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-edit-menu.location.x", "value", round(pos.x())));
        lore.add(Strings.text("menu.npc-edit-menu.location.y", "value", round(pos.y())));
        lore.add(Strings.text("menu.npc-edit-menu.location.z", "value", round(pos.z())));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-edit-menu.location.yaw", "value", round(pos.yaw())));
        lore.add(Strings.text("menu.npc-edit-menu.location.pitch", "value", round(pos.pitch())));
        lore.addEmpty();
        lore.add(Cta.right(Strings.text("menu.npc-edit-menu.location.edit-cta")));
        lore.add(Cta.left(Strings.text("menu.npc-edit-menu.location.teleport-cta")));
        ItemStack item = MenuStack.of(Material.COMPASS, MiniText.mm(Strings.text("menu.npc-edit-menu.location.name")), lore);
        return new TileButton(item,
                player -> {
                    Sounds.success(player);
                    player.closeInventory();
                    player.teleport(npc.getPosition());
                },
                player -> new LocationMenu(Strings.text("menu.npc-edit-menu.location.subject"), npc, this::moveTo,
                        Capability.NPCS, Strings.text("menu.npc-edit-menu.title"),
                        this::reopen).open(player));
    }

    /** A linked hologram follows on its own tick, off the NPC's head anchor, so there is nothing to re-place. */
    private void moveTo(Pos target) {
        // moveTo, not teleport, so a sitting NPC brings its seat along.
        npc.moveTo(target);
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    private void pickUp(Player player) {
        Material icon = SpawnableEntities.icon(npc.getEntityType());
        if (icon == null) {
            icon = Material.fromKey("minecraft:armor_stand");
        }
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        EntitySnapshot snapshot = EntitySnapshot.of(npc);
        ItemStack item = EntityPickup.of(npc, icon,
                Strings.text("menu.npc-edit-menu.pickup-item.name", "name", pretty),
                Strings.lines("menu.npc-edit-menu.pickup-item.lore").toArray(String[]::new));

        // Register the pickup so a dropped or lost item never destroys the NPC: it stays listed in /npcs to recover.
        House house = SandboxServices.houses().byInstance(player.getInstance());
        if (house != null) {
            String storageId = java.util.UUID.randomUUID().toString();
            house.storedNpcs().add(storageId, snapshot);
            AuditLog.record(house, player, AuditAction.NPC_DELETED, pretty,
                    Strings.text("menu.npc-edit-menu.pickup.audit-detail"),
                    player.getPosition(), SpawnableEntities.icon(npc.getEntityType()));
            item = EntityPickup.tagStored(item, house.owner(), house.slot(), storageId);
        }

        npc.remove();
        player.getInventory().addItemStack(item);
        player.closeInventory();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.npc-edit-menu.pickup.banner-subject"),
                Strings.text("menu.npc-edit-menu.pickup.banner-detail", "name", pretty));
    }

    private static String skinLabel(NpcSkin skin) {
        return switch (skin.mode()) {
            case DEFAULT -> Strings.text("menu.npc-edit-menu.skin-label.default");
            case MIRROR -> Strings.text("menu.npc-edit-menu.skin-label.mirror");
            case CUSTOM -> Strings.text("menu.npc-edit-menu.skin-label.custom");
        };
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private ChestButton toggle(Material material, String hex, String label, String description,
                               boolean on, Consumer<Player> handler) {
        Lore lore = new Lore();
        lore.wrap("<gray>" + description);
        lore.addEmpty();
        lore.add(on ? Strings.text("menu.npc-edit-menu.toggle.on") : Strings.text("menu.npc-edit-menu.toggle.off"));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-edit-menu.toggle.cta"));
        ItemBuilder2 builder = MenuStack.of(material).hideFlags().name(MiniText.mm("<" + hex + ">" + label)).lore(lore);
        if (on) {
            builder.glowing();
        }
        ItemStack item = builder.build();
        return new TileButton(item, player -> { Sounds.success(player); handler.accept(player); });
    }

    /** The chat record of a switch flipped on the edit menu; the tile alone shows nothing once the menu closes. */
    private static void toggled(Player player, String labelKey, boolean on) {
        Msg.changed(player, on ? Msg.SUCCESS : Msg.WARN, "menu.npc-edit-menu.feedback.subject",
                on ? "menu.npc-edit-menu.feedback.toggle-on" : "menu.npc-edit-menu.feedback.toggle-off",
                "setting", Strings.text(player, labelKey));
    }

    private ChestButton action(Material material, String hex, String label, Consumer<Lore> loreBuilder, Consumer<Player> handler) {
        Lore lore = new Lore();
        loreBuilder.accept(lore);
        ItemStack item = MenuStack.of(material, MiniText.mm("<" + hex + ">" + label), lore);
        return new TileButton(item, handler);
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.npc-edit-menu.close.name")), new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
