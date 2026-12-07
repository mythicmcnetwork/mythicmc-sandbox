package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.core.text.RichText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;
import java.util.function.Consumer;

final class HologramEditMenu extends ChestMenu {

    private static final String K = "menu.hologram-edit-menu.";

    private final Hologram hologram;
    private final String backLabel;
    private final Consumer<Player> back;

    HologramEditMenu(Hologram hologram, String backLabel, Consumer<Player> back) {
        super(Strings.text(K + "title"), sizeFor(hologram));
        this.hologram = hologram;
        this.backLabel = backLabel;
        this.back = back;
    }

    void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new HologramEditMenu(hologram, backLabel, back).open(player);
    }

    private static ChestSize sizeFor(Hologram hologram) {
        int tiles = Math.min(hologram.size(), Hologram.MAX_LINES) + 1;
        return tiles <= 7 ? ChestSize.FOUR : tiles <= 14 ? ChestSize.FIVE : ChestSize.SIX;
    }

    /** The i-th tile of the 7-wide grid that starts at the second row. */
    private static int slot(int i) {
        return 10 + i / 7 * 9 + i % 7;
    }

    @Override
    protected void registerButtons() {
        List<String> lines = hologram.lines();
        reg(4, new StaticButton(previewTile(lines)));
        for (int i = 0; i < lines.size(); i++) {
            reg(slot(i), lineButton(i, lines.get(i)));
        }
        // A full hologram keeps the add tile and says so, instead of making it vanish.
        String count = Strings.text(K + "lines-count", "count", lines.size(), "max", Hologram.MAX_LINES);
        reg(slot(lines.size()), hologram.isFull()
                ? TileButton.any(MenuBar.tile(Material.WRITABLE_BOOK, Strings.text(K + "full.title"),
                        MenuBar.wrapped(Strings.text(K + "full.desc"), "", count, "",
                                Cta.blocked(Strings.text(K + "full.reason")))), this::refuseAdd)
                : TileButton.any(MenuBar.tile(Material.WRITABLE_BOOK, Strings.text(K + "add.title"),
                        MenuBar.wrapped(Strings.text(K + "add.desc"), "", count, "",
                                Cta.click(Strings.text(K + "add.action")))), this::promptAdd));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(backLabel), back));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
        // Wired here so an NPC's label and a placed hologram get the same settings.
        reg(size.bottomCenter() + 1, TileButton.any(MenuBar.tile(Material.ITEM_FRAME, Strings.text(K + "appearance.title"),
                        MenuBar.wrapped(Strings.text(K + "appearance.desc"), "",
                                Cta.click(Strings.text(K + "appearance.open-action")))),
                player -> new HologramStyleMenu(hologram, Strings.text(K + "title"), this::reopen).open(player)));
        reg(size.bottomCenter() + 2, new StaticButton(MenuBar.tile(Material.BOOK, Strings.text(K + "formatting.title"),
                MenuBar.wrapped(Strings.text(K + "formatting.intro"), "")
                        .add(MenuBar.block(K + "formatting.legend", ""))
                        .wrap(Strings.text(K + "formatting.gradient-note")))));
    }

    /** The whole hologram in reading order (top to bottom); the line tiles run left to right. */
    private static ItemStack previewTile(List<String> lines) {
        Lore lore = new Lore();
        if (lines.isEmpty()) {
            lore.add(Strings.text(K + "preview.empty"));
        }
        lines.forEach(line -> lore.add(render(line, "preview.empty-line")));
        lore.addEmpty().add(Strings.text(K + "lines-count", "count", lines.size(), "max", Hologram.MAX_LINES));
        return MenuBar.tile(Material.NAME_TAG, Strings.text(K + "preview.title"), lore);
    }

    private static Component render(String line, String blankKey) {
        return line == null || line.isBlank() ? MiniText.mm(Strings.text(K + blankKey)) : RichText.render(line);
    }

    private void promptAdd(Player player) {
        ChatInput.open(player, Strings.text(K + "prompt.new-line"), text -> {
            if (text == null) {
                Sounds.click(player);
                reopen(player);
                return;
            }
            // The hologram can fill up while the prompt is open and addLine ignores overflow silently, so compare.
            int before = hologram.size();
            hologram.addLine(text);
            if (hologram.size() == before) {
                refuseAdd(player);
            } else {
                fx(player, "blip", hologram.size(), RichText.render(text),
                        SoundEvent.BLOCK_AMETHYST_BLOCK_CHIME, linePitch(hologram.size() - 1));
            }
            reopen(player);
        });
    }

    private void refuseAdd(Player player) {
        note(player, SoundEvent.ENTITY_BEE_HURT, Pitch.rng(0.7, 0.15));
        Msg.fail(player, Strings.text(K + "refuse-full", "max", Hologram.MAX_LINES));
    }

    private TileButton lineButton(int index, String text) {
        boolean blank = text == null || text.isBlank();
        ItemStack item = MenuStack.of(Material.PAPER, render(text, "line.empty-name"), MenuBar.lines(
                        Strings.text(K + "line.desc", "n", index + 1, "total", hologram.size()), "",
                        Cta.right(Strings.text(K + "line.remove-action")),
                        Cta.left(Strings.text(K + "line.retype-action"))))
                .withAmount(index + 1);
        return new TileButton(item,
                player -> {
                    note(player, SoundEvent.BLOCK_AMETHYST_BLOCK_HIT, linePitch(index));
                    ChatInput.open(player, Strings.text(K + "prompt.retype-line"), blank ? "" : text, edited -> {
                        if (edited == null) {
                            Sounds.click(player);
                            reopen(player);
                            return;
                        }
                        hologram.setLine(index, edited);
                        fx(player, "scribble", index + 1, RichText.render(edited),
                                SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.rng(1.0, 0.1));
                        reopen(player);
                    });
                },
                player -> {
                    ItemStack question = new ItemBuilder(Material.PAPER)
                            .name(Style.DESTRUCTIVE + Strings.text(K + "confirm.title"))
                            .lore(blank ? Strings.text(K + "confirm.empty-line") : text, "", Strings.text(K + "confirm.desc"))
                            .build();
                    new ConfirmMenu(Strings.text(K + "confirm.prompt"), question, confirmer -> {
                        hologram.removeLine(index);
                        fx(confirmer, "plink", index + 1, Component.empty(),
                                SoundEvent.BLOCK_AMETHYST_BLOCK_BREAK, linePitch(index));
                        reopen(confirmer);
                    }, this::reopen).open(player);
                });
    }

    /** The {@code kind} chat line ({@code kind.subject}, {@code kind.text} numbered {@code n}, then {@code tail}) and its sound. */
    private static void fx(Player player, String kind, int n, Component tail, SoundEvent sound, Pitch pitch) {
        note(player, sound, pitch);
        player.sendMessage(Msg.pit(Msg.SUCCESS, Strings.text(K + kind + ".subject"), "")
                .append(MiniText.mm(Strings.text(K + kind + ".text", "n", n))).append(tail));
    }

    private static void note(Player player, SoundEvent sound, Pitch pitch) {
        player.playSound(Sound.sound(sound, Sound.Source.MASTER, 0.7f, pitch.compute()));
    }

    private static Pitch linePitch(int index) {
        return Pitch.range(index + 1, 1, Hologram.MAX_LINES).addRand(0.05);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
