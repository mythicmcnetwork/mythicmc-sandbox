package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.function.BiPredicate;
import java.util.function.Consumer;

/** Manage one particle preset: edit in the studio, preview, rename, duplicate, delete. */
public final class ParticlePresetMenu extends ChestMenu {
    private static final String K = "particle.particle-preset-menu.";
    private static final Sound DELETED = Sound.sound(SoundEvent.ENTITY_DRAGON_FIREBALL_EXPLODE, Sound.Source.PLAYER, 0.9f, 0.35f);

    private final PresetLibrary library;
    private final String name;
    private final Consumer<Player> back;

    public ParticlePresetMenu(PresetLibrary library, String name, Consumer<Player> back) {
        super(Strings.text(K + "title", "name", name), ChestSize.FOUR);
        this.library = library;
        this.name = name;
        this.back = back;
    }

    @Override
    protected void registerButtons() {
        ParticleSpec spec = ParticlePresetsMenu.specOf(library, name);
        reg(11, ClickTile.of(ParticleIcons.iconFor(spec.particle), K + "edit",
                p -> ParticleStudioMenu.openEditPreset(p, library, name, back)));
        reg(12, ClickTile.of(Material.FIREWORK_ROCKET, K + "preview",
                p -> ParticleEmitter.preview(p, ParticlePresetsMenu.specOf(library, name), () -> reopen(p))));
        reg(13, ClickTile.of(Material.NAME_TAG, K + "rename", p -> promptCopy(p, "rename", true, library::rename)));
        reg(14, ClickTile.of(Material.BOOK, K + "duplicate", p -> promptCopy(p, "duplicate", false, library::duplicate)));
        reg(15, ClickTile.of(Material.TNT, K + "delete", this::confirmDelete));
        reg(size.bottomCenter(), ClickTile.back(Strings.text(K + "back-label"), back));
    }

    /** Rename or duplicate to a typed name; on success the new preset's screen opens. */
    private void promptCopy(Player player, String key, boolean rejectSame, BiPredicate<String, String> op) {
        SignUX.display(player, SignUX.inputLines(Strings.text(K + key + ".sign-prompt")), inputs -> {
            String target = inputs[0].trim();
            if (target.isEmpty() || (rejectSame && target.equals(name))) {
                fail(player);
                reopen(player);
            } else if (op.test(name, target)) {
                BuildPlayer bp = BuildPlayer.of(player);
                bp.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
                bp.sendPit(NamedTextColor.GREEN, Strings.text(K + key + ".success-title"),
                        MiniText.mm(Strings.text(K + key + ".success-message", "name", target)));
                new ParticlePresetMenu(library, target, back).display(player);
            } else {
                fail(player);
                BuildPlayer.of(player).sendPit(NamedTextColor.RED, Strings.text(K + "error-title"),
                        MiniText.mm(Strings.text(K + key + ".error-message", "name", target)));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = MenuStack.of(Material.TNT, MiniText.mm(Strings.text(K + "delete.confirm-name", "name", name)),
                new Lore().wrap(Strings.text(K + "delete.confirm-lore")));
        new ParticleConfirm(Strings.text(K + "delete.confirm-title"), question, p -> {
            library.delete(name);
            p.playSound(DELETED);
            BuildPlayer.of(p).sendPit(NamedTextColor.RED, Strings.text(K + "delete.deleted-title"),
                    MiniText.mm(Strings.text(K + "delete.deleted-message", "name", name)));
            back.accept(p);
        }, this::reopen).display(player);
    }

    private void reopen(Player player) {
        new ParticlePresetMenu(library, name, back).display(player);
    }

    private static void fail(Player player) {
        BuildPlayer.of(player).playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
