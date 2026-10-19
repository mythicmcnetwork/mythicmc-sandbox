package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class BlueprintItemMenu extends ChestMenu {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    private final BlueprintsMenu parent;
    private final BlueprintMeta meta;

    public BlueprintItemMenu(BlueprintsMenu parent, BlueprintMeta meta) {
        super(Strings.text("build.menu.blueprints.blueprint-item-menu.title"), ChestSize.FOUR);
        this.parent = parent;
        this.meta = meta;
    }

    public BlueprintsMenu getParent() {
        return parent;
    }

    public BlueprintMeta getMeta() {
        return meta;
    }

    public void reopen(BuildPlayer player) {
        BlueprintMeta fresh = SandboxServices.blueprints().get(player.getUuid(), meta.id());
        if (fresh == null) {
            parent.reload().display(player.getPlayer());
            return;
        }
        new BlueprintItemMenu(parent, fresh).display(player.getPlayer());
    }

    public static String authorLabel(BlueprintMeta meta, UUID viewer) {
        if (viewer != null && viewer.toString().equals(meta.authorUuid())) {
            return Strings.text("build.menu.blueprints.blueprint-item-menu.author-you");
        }
        return MiniText.escape(meta.authorName());
    }

    @Override
    protected void registerButtons() {
        reg(11, new PasteBlueprintButton(this));
        reg(13, new ShareBlueprintButton(this));
        reg(14, new RenameBlueprintButton(this));
        reg(15, new DeleteBlueprintButton(this));
        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<#8FE3FF>" + MiniText.escape(meta.name()));

        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.blueprints.blueprint-item-menu.lore.size", "dx", meta.dx(), "dy", meta.dy(), "dz", meta.dz()));
        lore.add(Strings.text("build.menu.blueprints.blueprint-item-menu.lore.blocks", "count", meta.blockCount()));
        lore.add(Strings.text("build.menu.blueprints.blueprint-item-menu.lore.by", "author", authorLabel(meta, player.getUuid())));
        lore.add(Strings.text("build.menu.blueprints.blueprint-item-menu.lore.saved", "date", DATE.format(Instant.ofEpochMilli(meta.createdMillis()))));
        if (meta.shareCode() != null) {
            lore.add(Strings.text("build.menu.blueprints.blueprint-item-menu.lore.code", "code", meta.shareCode()));
        }
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.blueprint-item-menu.lore.cta"));

        return MenuStack.of(Material.FILLED_MAP, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
