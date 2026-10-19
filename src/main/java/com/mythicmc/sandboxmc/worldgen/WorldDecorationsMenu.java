package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class WorldDecorationsMenu extends PaginatedMenu<DecorationManifest> {

    private static final int ROWS = 6;

    private final WorldStore worlds;
    private final String worldId;
    private final UUID owner;
    private final Player viewer;

    public WorldDecorationsMenu(WorldStore worlds, String worldId, Player player, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text(player, "worldgen.world-decorations-menu.title")),
                new ArrayList<>(SandboxServices.decorations().list(player.getUuid())), page);
        this.worlds = worlds;
        this.worldId = worldId;
        this.owner = player.getUuid();
        this.viewer = player;
    }

    @Override
    protected ItemStack render(DecorationManifest meta, int globalIndex) {
        List<String> lore = new ArrayList<>();
        lore.add(Style.LORE + Strings.text(viewer, "worldgen.world-decorations-menu.size-line",
                "x", meta.dx, "y", meta.dy, "z", meta.dz));
        lore.add(Style.LORE + Strings.text(viewer, "worldgen.world-decorations-menu.biomes-line",
                "biomes", DecorationsMenu.biomeSummary(meta.placement)));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text(viewer, "worldgen.world-decorations-menu.add-cta")));
        return new ItemBuilder(Material.fromKey("minecraft:oak_sapling"))
                .name("#7be05d" + Style.smallCaps(meta.name)).lore(lore).build();
    }

    @Override
    protected void onClick(Player player, DecorationManifest meta, int globalIndex) {
        Sounds.click(player);
        WorldInstance.DecorationRef ref = new WorldInstance.DecorationRef(owner.toString(), meta.id);
        if (!worlds.addDecoration(worldId, ref)) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.world-decorations-menu.add-failed")));
            return;
        }
        Sounds.success(player);
        player.sendActionBar(Msg.plain(Msg.SUCCESS,
                Strings.text(player, "worldgen.world-decorations-menu.added", "name", meta.name)));
        WorldInstance target = worlds.get(worldId);
        Msg.changed(player, Msg.SUCCESS, "worldgen.world-decorations-menu.feedback.subject",
                "worldgen.world-decorations-menu.feedback.added", "name", MiniText.escape(meta.name),
                "world", MiniText.escape(target == null ? worldId : WorldsMenu.displayName(target)));
        new WorldManageMenu(worlds, worldId, new WorldsMenu(worlds, player)).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new WorldDecorationsMenu(worlds, worldId, player, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage == 0) {
            setItem(contentSlot(0), new ItemBuilder(Material.fromKey("minecraft:oak_sapling"))
                    .name(Style.SOON + Style.smallCaps(Strings.text(viewer,
                            "worldgen.world-decorations-menu.empty-name")))
                    .lore(Strings.lines(viewer, "worldgen.world-decorations-menu.empty-lore"))
                    .build());
        }
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text(viewer,
                                "worldgen.world-decorations-menu.back"))).build(),
                p -> { Sounds.click(p); new WorldManageMenu(worlds, worldId, new WorldsMenu(worlds, p)).open(p); });
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
