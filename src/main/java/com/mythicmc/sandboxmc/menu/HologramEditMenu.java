package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.RichText;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;
import java.util.function.Consumer;

public final class HologramEditMenu extends ChestMenu {

    private static final int[] SLOTS = contentSlots();

    private static final int PREVIEW_SLOT = 4;

    private static final float FX_VOLUME = 0.7f;

    private final Hologram hologram;
    private final String backLabel;
    private final Consumer<Player> back;

    public HologramEditMenu(Hologram hologram, String backLabel, Consumer<Player> back) {
        super(Strings.text("menu.hologram-edit-menu.title"), sizeFor(hologram));
        this.hologram = hologram;
        this.backLabel = backLabel;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new HologramEditMenu(hologram, backLabel, back).open(player);
    }

    private static ChestSize sizeFor(Hologram hologram) {
        int tiles = Math.min(hologram.size(), Hologram.MAX_LINES) + 1;
        if (tiles <= 7) {
            return ChestSize.FOUR;
        }
        return tiles <= 14 ? ChestSize.FIVE : ChestSize.SIX;
    }

    @Override
    protected void registerButtons() {
        reg(PREVIEW_SLOT, new StaticButton(previewTile()));

        List<String> lines = hologram.lines();
        for (int i = 0; i < lines.size(); i++) {
            reg(SLOTS[i], lineButton(i, lines.get(i)));
        }

        // A full hologram keeps the add tile and says so, instead of making it vanish.
        reg(SLOTS[lines.size()], hologram.isFull()
                ? new DecorTileButton(fullTile(), this::refuseAdd)
                : new DecorTileButton(addTile(lines.size()), this::promptAdd));

        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(backLabel),
                back::accept));

        reg(size.bottomCenter(), new DecorTileButton(
                MenuBar.close(),
                Player::closeInventory));

        // Wired here so an NPC's label and a placed hologram get the same settings.
        Lore styleLore = new Lore();
        styleLore.wrap(Strings.text("menu.hologram-edit-menu.appearance.desc"));
        styleLore.addEmpty();
        styleLore.add(Cta.click(Strings.text("menu.hologram-edit-menu.appearance.open-action")));
        reg(size.bottomCenter() + 1, new DecorTileButton(
                MenuStack.of(Material.ITEM_FRAME, MiniText.mm(Strings.text("menu.hologram-edit-menu.appearance.title")), styleLore),
                player -> new HologramStyleMenu(hologram, Capability.DECOR, Strings.text("menu.hologram-edit-menu.title"),
                        this::reopen).open(player)));

        reg(size.bottomCenter() + 2, new StaticButton(formattingTile()));
    }

    private static ItemStack formattingTile() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.hologram-edit-menu.formatting.intro"));
        lore.addEmpty();
        List<String> legend = Strings.lines("menu.hologram-edit-menu.formatting.legend");
        for (String line : legend) {
            lore.add(line);
        }
        lore.addEmpty();
        lore.wrap(Strings.text("menu.hologram-edit-menu.formatting.gradient-note"));
        return MenuStack.of(Material.BOOK, MiniText.mm(Strings.text("menu.hologram-edit-menu.formatting.title")), lore);
    }

    /** The whole hologram in reading order (top to bottom); the line tiles run left to right. */
    private ItemStack previewTile() {
        List<String> lines = hologram.lines();
        Lore lore = new Lore();
        if (lines.isEmpty()) {
            lore.add(Strings.text("menu.hologram-edit-menu.preview.empty"));
        } else {
            for (String line : lines) {
                lore.add(line == null || line.isBlank()
                        ? MiniText.mm(Strings.text("menu.hologram-edit-menu.preview.empty-line"))
                        : RichText.render(line));
            }
        }
        lore.addEmpty();
        lore.add(Strings.text("menu.hologram-edit-menu.lines-count",
                "count", lines.size(), "max", Hologram.MAX_LINES));
        return MenuStack.of(Material.NAME_TAG, MiniText.mm(Strings.text("menu.hologram-edit-menu.preview.title")), lore);
    }

    private ItemStack addTile(int count) {
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.hologram-edit-menu.add.desc"));
        lore.addEmpty();
        lore.add(Strings.text("menu.hologram-edit-menu.lines-count",
                "count", count, "max", Hologram.MAX_LINES));
        lore.addEmpty();
        lore.add(Cta.click(Strings.text("menu.hologram-edit-menu.add.action")));
        return MenuStack.of(Material.WRITABLE_BOOK, MiniText.mm(Strings.text("menu.hologram-edit-menu.add.title")), lore);
    }

    private ItemStack fullTile() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.hologram-edit-menu.full.desc"));
        lore.addEmpty();
        lore.add(Strings.text("menu.hologram-edit-menu.lines-count",
                "count", Hologram.MAX_LINES, "max", Hologram.MAX_LINES));
        lore.addEmpty();
        lore.add(Cta.blocked(Strings.text("menu.hologram-edit-menu.full.reason")));
        return MenuStack.of(Material.WRITABLE_BOOK, MiniText.mm(Strings.text("menu.hologram-edit-menu.full.title")), lore);
    }

    private void promptAdd(Player player) {
        ChatInput.open(player, Strings.text("menu.hologram-edit-menu.prompt.new-line"), text -> {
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
                fx(player, Msg.SUCCESS, Strings.text("menu.hologram-edit-menu.blip.subject"),
                        MiniText.mm(Strings.text("menu.hologram-edit-menu.blip.text", "n", hologram.size()))
                                .append(RichText.render(text)),
                        SoundEvent.BLOCK_AMETHYST_BLOCK_CHIME, linePitch(hologram.size() - 1));
            }
            reopen(player);
        });
    }

    private void refuseAdd(Player player) {
        note(player, SoundEvent.ENTITY_BEE_HURT, Pitch.rng(0.7, 0.15));
        Msg.fail(player, Strings.text("menu.hologram-edit-menu.refuse-full", "max", Hologram.MAX_LINES));
    }

    private ChestButton lineButton(int index, String text) {
        boolean blank = text == null || text.isBlank();
        Component name = blank ? MiniText.mm(Strings.text("menu.hologram-edit-menu.line.empty-name")) : RichText.render(text);

        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-edit-menu.line.desc", "n", index + 1, "total", hologram.size()))
                .addEmpty()
                .add(Cta.right(Strings.text("menu.hologram-edit-menu.line.remove-action")))
                .add(Cta.left(Strings.text("menu.hologram-edit-menu.line.retype-action")));

        ItemStack item = MenuStack.of(Material.PAPER, name, lore).withAmount(index + 1);
        return new DecorTileButton(item,
                player -> {
                    note(player, SoundEvent.BLOCK_AMETHYST_BLOCK_HIT, linePitch(index));
                    ChatInput.open(player, Strings.text("menu.hologram-edit-menu.prompt.retype-line"), blank ? "" : text, edited -> {
                        if (edited == null) {
                            Sounds.click(player);
                            reopen(player);
                            return;
                        }
                        hologram.setLine(index, edited);
                        fx(player, Msg.SUCCESS, Strings.text("menu.hologram-edit-menu.scribble.subject"),
                                MiniText.mm(Strings.text("menu.hologram-edit-menu.scribble.text", "n", index + 1))
                                        .append(RichText.render(edited)),
                                SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.rng(1.0, 0.1));
                        reopen(player);
                    });
                },
                player -> {
                    ItemStack question = new ItemBuilder(Material.fromKey("minecraft:paper"))
                            .name(Style.DESTRUCTIVE + Strings.text("menu.hologram-edit-menu.confirm.title"))
                            .lore(blank ? Strings.text("menu.hologram-edit-menu.confirm.empty-line") : text,
                                    "",
                                    Strings.text("menu.hologram-edit-menu.confirm.desc"))
                            .build();
                    new ConfirmMenu(Strings.text("menu.hologram-edit-menu.confirm.prompt"), question,
                            confirmer -> {
                                hologram.removeLine(index);
                                fx(confirmer, Msg.SUCCESS, Strings.text("menu.hologram-edit-menu.plink.subject"),
                                        MiniText.mm(Strings.text("menu.hologram-edit-menu.plink.text", "n", index + 1)),
                                        SoundEvent.BLOCK_AMETHYST_BLOCK_BREAK, linePitch(index));
                                reopen(confirmer);
                            },
                            this::reopen).open(player);
                });
    }

    private static void fx(Player player, TextColor color, String subject, Component details,
                           SoundEvent sound, Pitch pitch) {
        note(player, sound, pitch);
        player.sendMessage(Msg.pit(color, subject, "").append(details));
    }

    private static void note(Player player, SoundEvent sound, Pitch pitch) {
        player.playSound(Sound.sound(sound, Sound.Source.MASTER, FX_VOLUME, pitch.compute()));
    }

    private static Pitch linePitch(int index) {
        return Pitch.range(index + 1, 1, Hologram.MAX_LINES).addRand(0.05);
    }

    private static int[] contentSlots() {
        int[] slots = new int[21];
        int k = 0;
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 7; col++) {
                slots[k++] = row * 9 + col;
            }
        }
        return slots;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
