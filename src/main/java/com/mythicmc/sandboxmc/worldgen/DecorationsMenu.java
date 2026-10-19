package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.region.RegionBox;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.worldedit.WorldEdit;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class DecorationsMenu extends PaginatedMenu<DecorationManifest> {

    private static final int ROWS = 6;
    private static final String NAME = "#7be05d";

    private final UUID viewer;

    public DecorationsMenu(Player player, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.decorations-menu.title")),
                new ArrayList<>(SandboxServices.decorations().list(player.getUuid())), page);
        this.viewer = player.getUuid();
    }

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.DECOR);
        if (house == null) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.decorations-menu.own-sandbox")));
            return;
        }
        new DecorationsMenu(player, 0).open(player);
    }

    private void reopen(Player player) {
        new DecorationsMenu(player, page()).open(player);
    }

    @Override
    protected ItemStack render(DecorationManifest meta, int globalIndex) {
        List<String> lore = new ArrayList<>();
        lore.add(Style.LORE + Strings.text("worldgen.decorations-menu.size", "dx", meta.dx, "dy", meta.dy, "dz", meta.dz));
        lore.add(Style.LORE + Strings.text("worldgen.decorations-menu.biomes", "biomes", biomeSummary(meta.placement)));
        lore.add(Style.LORE + Strings.text("worldgen.decorations-menu.rarity", "rarity", rarityLabel(meta.placement)));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.decorations-menu.manage")));
        return new ItemBuilder(Material.fromKey("minecraft:oak_sapling"))
                .name(NAME + Style.smallCaps(meta.name)).lore(lore).build();
    }

    @Override
    protected void onClick(Player player, DecorationManifest meta, int globalIndex) {
        Decoration deco = SandboxServices.decorations().load(player.getUuid(), meta.id);
        if (deco == null) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.decorations-menu.read-error")));
            reopen(player);
            return;
        }
        Sounds.click(player);
        new DecorationMenu(player.getUuid(), deco, this::reopen).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new DecorationsMenu(player, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage < perPage()) {
            setButton(contentSlot(placedOnThisPage), new ItemBuilder(Material.fromKey("minecraft:lime_dye"))
                            .name("#7be05d" + Style.smallCaps(Strings.text("worldgen.decorations-menu.save-selection")))
                            .lore(Style.LORE + Strings.text("worldgen.decorations-menu.select-corners"),
                                    Style.LORE + Strings.text("worldgen.decorations-menu.save-entities-logic"),
                                    Style.LORE + Strings.text("worldgen.decorations-menu.as-decoration"),
                                    "",
                                    Style.LORE + Strings.text("worldgen.decorations-menu.used", "count", SandboxServices.decorations().count(viewer))
                                            + Style.LORE + " / " + DecorationStore.MAX_DECORATIONS,
                                    "",
                                    Style.CTA + Style.smallCaps(Strings.text("worldgen.decorations-menu.click-save")))
                            .build(),
                    this::promptSave);
        }

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.decorations-menu.back"))).build(),
                p -> { Sounds.click(p); new HouseManageMenu().open(p); });
    }

    private void promptSave(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.DECOR);
        if (house == null) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        if (SandboxServices.decorations().atMax(player.getUuid())) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.decorations-menu.limit-reached", "max", DecorationStore.MAX_DECORATIONS)));
            reopen(player);
            return;
        }
        RegionBox box = WorldEdit.selectionBox(player, house.instance());
        if (box == null) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.decorations-menu.select-corners-error")));
            reopen(player);
            return;
        }
        if (box.volume() > DecorationCapture.MAX_VOLUME) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.decorations-menu.selection-too-large", "max", DecorationCapture.MAX_VOLUME)));
            reopen(player);
            return;
        }
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.decorations-menu.decoration-name")), ""), name -> {
            String trimmed = name.trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            House current = SandboxServices.editableHouse(player, Capability.DECOR);
            RegionBox box2 = current == null ? null : WorldEdit.selectionBox(player, current.instance());
            if (box2 == null || box2.volume() > DecorationCapture.MAX_VOLUME) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            DecorationCapture.Captured captured = DecorationCapture.capture(current, box2,
                    SandboxServices.dialogueStore(), SandboxServices.functionStore());
            Decoration deco = SandboxServices.decorations().create(player.getUuid(), player.getUsername(),
                    trimmed, captured.blocks(), captured.bundle());
            if (deco == null) {
                Sounds.fail(player);
                player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.decorations-menu.save-error")));
                reopen(player);
                return;
            }
            Sounds.success(player);
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.decorations-menu.saved", "name", trimmed, "count", deco.bundle.entities.size())));
            Msg.changed(player, Msg.SUCCESS, "worldgen.decorations-menu.feedback.subject",
                    "worldgen.decorations-menu.feedback.saved", "name", MiniText.escape(trimmed));
            reopen(player);
        });
    }

    static String biomeSummary(Placement placement) {
        if (placement.biomeAffinity == null || placement.biomeAffinity.isEmpty()) {
            return Strings.text("worldgen.decorations-menu.any");
        }
        return String.join(", ", placement.biomeAffinity.keySet());
    }

    static String rarityLabel(Placement placement) {
        int pct = (int) Math.round(placement.chance * 100);
        return pct + "% ×" + placement.count;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
