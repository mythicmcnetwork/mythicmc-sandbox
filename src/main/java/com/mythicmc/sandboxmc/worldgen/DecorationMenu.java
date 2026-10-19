package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class DecorationMenu extends Menu {

    private static final int SLOT_INFO      = 11;
    private static final int SLOT_PLACEMENT = 12;
    private static final int SLOT_RENAME    = 13;
    private static final int SLOT_DELETE    = 14;

    private final UUID owner;
    private final Decoration deco;
    private final Consumer<Player> back;

    public DecorationMenu(UUID owner, Decoration deco, Consumer<Player> back) {
        super(4, Style.TITLE + Style.smallCaps(Strings.text("worldgen.decoration-menu.title")));
        this.owner = owner;
        this.deco = deco;
        this.back = back;
        build();
    }

    private void reopen(Player player) {
        new DecorationMenu(owner, deco, back).open(player);
    }

    private void build() {
        DecorationManifest meta = deco.manifest;
        List<String> info = new ArrayList<>();
        info.add(Style.LORE + Strings.text("worldgen.decoration-menu.size", "dx", meta.dx, "dy", meta.dy, "dz", meta.dz));
        info.add(Style.LORE + Strings.text("worldgen.decoration-menu.entities", "count", deco.bundle.entities.size()));
        info.add(Style.LORE + Strings.text("worldgen.decoration-menu.dialogues-functions", "dialogues", deco.bundle.dialogues.size(), "functions", deco.bundle.functions.size()));
        info.add(Style.LORE + Strings.text("worldgen.decoration-menu.by", "author", meta.authorName));
        setItem(SLOT_INFO, new ItemBuilder(Material.fromKey("minecraft:oak_sapling"))
                .name("#7be05d" + Style.smallCaps(meta.name)).lore(info).build());

        setButton(SLOT_PLACEMENT, button("minecraft:filled_map", "#54b4f0", Strings.text("worldgen.decoration-menu.placement"),
                        List.of(Strings.text("worldgen.decoration-menu.placement-desc-1"),
                                Strings.text("worldgen.decoration-menu.placement-desc-2"),
                                Strings.text("worldgen.decoration-menu.placement-desc-3")), Strings.text("worldgen.decoration-menu.edit-tags")),
                p -> { Sounds.click(p); new PlacementMenu(owner, deco, this::reopen).open(p); });

        setButton(SLOT_RENAME, button("minecraft:writable_book", "#ff9e6b", Strings.text("worldgen.decoration-menu.rename"),
                List.of(Strings.text("worldgen.decoration-menu.rename-desc-1"), Strings.text("worldgen.decoration-menu.rename-desc-2")), Strings.text("worldgen.decoration-menu.click-rename")), this::doRename);

        setButton(SLOT_DELETE, button("minecraft:lava_bucket", Style.DESTRUCTIVE, Strings.text("worldgen.decoration-menu.delete"),
                List.of(Strings.text("worldgen.decoration-menu.delete-desc-1"), Strings.text("worldgen.decoration-menu.delete-desc-2")), Strings.text("worldgen.decoration-menu.click-delete")),
                this::doDelete);

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.decoration-menu.back"))).build(),
                p -> { Sounds.click(p); back.accept(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.decoration-menu.close"))).build(), Player::closeInventory);
    }

    private static ItemStack button(String materialKey, String color, String label,
                                    List<String> description, String cta) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(cta));
        return new ItemBuilder(Material.fromKey(materialKey))
                .name(color + Style.smallCaps(label)).lore(lore).build();
    }

    private void doRename(Player player) {
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.decoration-menu.new-name")), ""), name -> {
            String trimmed = name.trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            deco.manifest.name = trimmed;
            SandboxServices.decorations().save(owner, deco);
            Sounds.success(player);
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.decoration-menu.renamed", "name", trimmed)));
            Msg.changed(player, Msg.SUCCESS, "worldgen.decoration-menu.feedback.subject",
                    "worldgen.decoration-menu.feedback.renamed", "name", MiniText.escape(trimmed));
            reopen(player);
        });
    }

    private void doDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.decoration-menu.delete-name")))
                .lore(Style.LORE + Strings.text("worldgen.decoration-menu.deletes-name", "name", Style.smallCaps(deco.manifest.name)),
                        Style.LORE + Strings.text("worldgen.decoration-menu.from-library"))
                .build();
        new ConfirmMenu(Strings.text("worldgen.decoration-menu.delete-name"), question,
                p -> {
                    SandboxServices.decorations().delete(owner, deco.manifest.id);
                    Sounds.success(p);
                    p.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.decoration-menu.deleted")));
                    Msg.changed(p, Msg.WARN, "worldgen.decoration-menu.feedback.subject",
                            "worldgen.decoration-menu.feedback.deleted", "name", MiniText.escape(deco.manifest.name));
                    back.accept(p);
                },
                this::reopen).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
