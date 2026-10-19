package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.NpcSkin;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.skin.CustomSkin;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public final class NpcSkinMenu extends ChestMenu {

    private Npc npc;

    public NpcSkinMenu(Npc npc) {
        super(Strings.text("menu.npc-skin-menu.title"), ChestSize.FOUR);
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new NpcSkinMenu(npc).open(player);
    }

    private void applySkin(NpcSkin skin) {
        npc.skin(skin);
        npc = npc.respawn();
    }

    @Override
    protected void registerButtons() {
        NpcSkin.Mode mode = npc.skin().mode();

        reg(11, new TileButton(option(Material.PLAYER_HEAD, "#9ccc65", Strings.text("menu.npc-skin-menu.default-skin.name"),
                        Strings.text("menu.npc-skin-menu.default-skin.line1"), null, mode == NpcSkin.Mode.DEFAULT),
                player -> select(player, NpcSkin.defaultSkin())));

        reg(13, new TileButton(option(Material.GLASS, "#54b4f0", Strings.text("menu.npc-skin-menu.mirror-skin.name"),
                        Strings.text("menu.npc-skin-menu.mirror-skin.line1"),
                        Strings.text("menu.npc-skin-menu.mirror-skin.line2"), mode == NpcSkin.Mode.MIRROR),
                player -> select(player, NpcSkin.mirror())));

        reg(15, new TileButton(option(Material.PAPER, "#f5b971", Strings.text("menu.npc-skin-menu.custom-skin.name"),
                        Strings.text("menu.npc-skin-menu.custom-skin.line1"),
                        Strings.text("menu.npc-skin-menu.custom-skin.line2"), mode == NpcSkin.Mode.CUSTOM),
                this::promptCustomUrl));

        reg(size.bottomCenter() - 1, new TileButton(backTile(),
                player -> { new NpcEditMenu(npc).open(player); }));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private void promptCustomUrl(Player player) {
        ChatInput.open(player, Strings.text("menu.npc-skin-menu.custom-url.prompt"), url -> {
            if (url == null || url.isBlank()) {
                reopen(player);
                return;
            }
            String link = url.trim();
            Msg.info(player, Strings.text("menu.npc-skin-menu.custom-url.fetching"));
            // Signed skin from a name/UUID/URL is fetched off the tick; hop back to the tick to apply.
            CustomSkin.fromInput(link, skin -> MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                if (skin == null) {
                    Sounds.fail(player);
                    Msg.oops(player, Strings.text("menu.npc-skin-menu.custom-url.failed"));
                } else {
                    applySkin(NpcSkin.custom(link, skin.textures(), skin.signature()));
                    Sounds.confirm(player);
                    Msg.changed(player, Msg.SUCCESS, "menu.npc-skin-menu.feedback.subject",
                            "menu.npc-skin-menu.feedback.custom", "source", MiniText.escape(link));
                }
                reopen(player);
            }));
        });
    }

    private void select(Player player, NpcSkin skin) {
        applySkin(skin);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.npc-skin-menu.feedback.subject",
                skin.mode() == NpcSkin.Mode.MIRROR ? "menu.npc-skin-menu.feedback.mirror"
                        : "menu.npc-skin-menu.feedback.default");
        reopen(player);
    }

    private ItemStack option(Material material, String color, String label,
                             String line1, String line2, boolean selected) {
        // MiniMessage needs the hex in a tag: a bare "#9ccc65" is literal text, not a colour.
        Component name = MiniText.mm("<" + color + ">" + label);
        Lore lore = new Lore();
        lore.wrap("<gray>" + line1);
        if (line2 != null) {
            lore.wrap("<gray>" + line2);
        }
        lore.addEmpty();
        lore.add(selected ? Strings.text("menu.npc-skin-menu.selected") : Strings.text("menu.npc-skin-menu.select-cta"));
        var builder = MenuStack.of(material).hideFlags().name(name).lore(lore);
        if (selected) {
            builder.glowing();
        }
        return builder.build();
    }

    private ItemStack backTile() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.npc-skin-menu.back.name")), new Lore());
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.npc-skin-menu.close.name")), new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
