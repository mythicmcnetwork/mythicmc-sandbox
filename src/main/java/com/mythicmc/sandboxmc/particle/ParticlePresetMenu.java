package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;

import java.util.List;
import java.util.function.Consumer;

/**
 * Manage screen for one particle preset: edit in the studio, preview, rename, duplicate, delete (delegated to the
 * {@link PresetLibrary}).
 */
public final class ParticlePresetMenu extends ChestMenu {
    private static final int PREVIEW_EMISSIONS = 30;

    private final PresetLibrary library;
    private final String name;
    private final Consumer<Player> back;

    public ParticlePresetMenu(PresetLibrary library, String name, Consumer<Player> back) {
        super(Strings.text("particle.particle-preset-menu.title", "name", name), ChestSize.FOUR);
        this.library = library;
        this.name = name;
        this.back = back;
    }

    @Override
    protected void registerButtons() {
        ParticleSpec spec = ParticlePresetsMenu.specOf(library, name);

        Lore editLore = new Lore();
        editLore.wrap(Strings.text("particle.particle-preset-menu.edit.lore"));
        editLore.addEmpty();
        editLore.add(Strings.text("particle.particle-preset-menu.edit.cta"));
        reg(11, new ClickTile(
                MenuStack.of(ParticleIcons.iconFor(spec.particle), MiniText.mm(Strings.text("particle.particle-preset-menu.edit.name")), editLore),
                p -> ParticleStudioMenu.openEditPreset(p, library, name, back)));

        Lore testLore = new Lore();
        testLore.wrap(Strings.text("particle.particle-preset-menu.preview.lore"));
        testLore.addEmpty();
        testLore.add(Strings.text("particle.particle-preset-menu.preview.cta"));
        reg(12, new ClickTile(
                MenuStack.of(Material.FIREWORK_ROCKET, MiniText.mm(Strings.text("particle.particle-preset-menu.preview.name")), testLore),
                this::preview));

        Lore renameLore = new Lore();
        renameLore.wrap(Strings.text("particle.particle-preset-menu.rename.lore"));
        renameLore.addEmpty();
        renameLore.add(Strings.text("particle.particle-preset-menu.rename.cta"));
        reg(13, new ClickTile(
                MenuStack.of(Material.NAME_TAG, MiniText.mm(Strings.text("particle.particle-preset-menu.rename.name")), renameLore),
                this::promptRename));

        Lore dupLore = new Lore();
        dupLore.wrap(Strings.text("particle.particle-preset-menu.duplicate.lore"));
        dupLore.addEmpty();
        dupLore.add(Strings.text("particle.particle-preset-menu.duplicate.cta"));
        reg(14, new ClickTile(
                MenuStack.of(Material.BOOK, MiniText.mm(Strings.text("particle.particle-preset-menu.duplicate.name")), dupLore),
                this::promptDuplicate));

        Lore deleteLore = new Lore();
        deleteLore.wrap(Strings.text("particle.particle-preset-menu.delete.lore"));
        deleteLore.addEmpty();
        deleteLore.add(Strings.text("particle.particle-preset-menu.delete.cta"));
        reg(15, new ClickTile(
                MenuStack.of(Material.TNT, MiniText.mm(Strings.text("particle.particle-preset-menu.delete.name")), deleteLore),
                this::confirmDelete));

        reg(size.bottomCenter(), ClickTile.back(Strings.text("particle.particle-preset-menu.back-label"), back));
    }

    private void preview(Player player) {
        // Preview straight through the emitter for ~3 seconds; close the inventory so it is visible, then re-open
        // afterwards.
        ParticleSpec snapshot = ParticlePresetsMenu.specOf(library, name);
        player.closeInventory();
        Task[] holder = new Task[1];
        int[] counter = {0};
        holder[0] = MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!player.isOnline() || player.getInstance() == null) {
                holder[0].cancel();
                return;
            }
            if (counter[0] >= PREVIEW_EMISSIONS) {
                holder[0].cancel();
                reopen(player);
                return;
            }
            ParticleEmitter.emit(List.of(player), player.getPosition(), snapshot, counter[0]);
            counter[0]++;
        }).repeat(TaskSchedule.tick(2)).schedule();
    }

    private void promptRename(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("particle.particle-preset-menu.rename.sign-prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty() || trimmed.equals(name)) {
                fail(player);
                reopen(player);
                return;
            }
            if (library.rename(name, trimmed)) {
                success(player, Strings.text("particle.particle-preset-menu.rename.success-title"),
                        MiniText.mm(Strings.text("particle.particle-preset-menu.rename.success-message", "name", trimmed)));
                new ParticlePresetMenu(library, trimmed, back).display(player);
            } else {
                fail(player);
                BuildPlayer.of(player).sendPit(NamedTextColor.RED, Strings.text("particle.particle-preset-menu.error-title"),
                        MiniText.mm(Strings.text("particle.particle-preset-menu.rename.error-message", "name", trimmed)));
                reopen(player);
            }
        });
    }

    private void promptDuplicate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("particle.particle-preset-menu.duplicate.sign-prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                fail(player);
                reopen(player);
                return;
            }
            if (library.duplicate(name, trimmed)) {
                success(player, Strings.text("particle.particle-preset-menu.duplicate.success-title"),
                        MiniText.mm(Strings.text("particle.particle-preset-menu.duplicate.success-message", "name", trimmed)));
                new ParticlePresetMenu(library, trimmed, back).display(player);
            } else {
                fail(player);
                BuildPlayer.of(player).sendPit(NamedTextColor.RED, Strings.text("particle.particle-preset-menu.error-title"),
                        MiniText.mm(Strings.text("particle.particle-preset-menu.duplicate.error-message", "name", trimmed)));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-preset-menu.delete.confirm-lore"));
        ItemStack question = MenuStack.of(Material.TNT,
                MiniText.mm(Strings.text("particle.particle-preset-menu.delete.confirm-name", "name", name)), lore);
        new ParticleConfirm(Strings.text("particle.particle-preset-menu.delete.confirm-title"), question,
                p -> {
                    library.delete(name);
                    p.playSound(net.kyori.adventure.sound.Sound.sound(SoundEvent.ENTITY_DRAGON_FIREBALL_EXPLODE,
                            net.kyori.adventure.sound.Sound.Source.PLAYER, 0.9f, 0.35f));
                    BuildPlayer.of(p).sendPit(NamedTextColor.RED, Strings.text("particle.particle-preset-menu.delete.deleted-title"),
                            MiniText.mm(Strings.text("particle.particle-preset-menu.delete.deleted-message", "name", name)));
                    back.accept(p);
                },
                this::reopen).display(player);
    }

    private void reopen(Player player) {
        new ParticlePresetMenu(library, name, back).display(player);
    }

    private static void success(Player player, String title, net.kyori.adventure.text.Component message) {
        BuildPlayer bp = BuildPlayer.of(player);
        bp.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        bp.sendPit(NamedTextColor.GREEN, title, message);
    }

    private static void fail(Player player) {
        BuildPlayer.of(player).playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
