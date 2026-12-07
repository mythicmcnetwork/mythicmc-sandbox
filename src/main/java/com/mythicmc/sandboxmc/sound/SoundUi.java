package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.ux.messaging.CreativeMessager;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Shared pieces of the Sound Studio menus: tiles, back/close, feedback, and the save-a-tune flow. */
final class SoundUi {

    private SoundUi() {
    }

    /** Where a studio's Apply goes: a tune preset ({@code name} null for a new one) or back to a caller. */
    sealed interface Target {
        record Preset(PresetLibrary library, String name) implements Target {
        }

        record Choose(Consumer<Tune> onChosen) implements Target {
        }
    }

    /** A tile rendered per viewer; a right click runs {@code right} when given, else {@code left}. */
    static ChestButton button(Function<Player, ItemStack> render, Consumer<Player> left, Consumer<Player> right) {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) { return render.apply(player); }
            @Override public void clickButton(Player player, ButtonClick click) {
                (click.isRightClick() && right != null ? right : left).accept(player);
            }
        };
    }

    static ChestButton button(Function<Player, ItemStack> render, Consumer<Player> left) {
        return button(render, left, null);
    }

    /** A picker option: glowing with the {@code selected} line when current, else a click call-to-action. */
    static ItemStack option(Player player, Material icon, String name, Lore lore, boolean current, String selected, String use) {
        lore.add(current ? "<#7BED9F>" + selected : Cta.click(player, use));
        ItemBuilder2 builder = MenuStack.of(icon).hideFlags().name(MiniText.mm(name)).lore(lore);
        return (current ? builder.glowing() : builder).build();
    }

    static ItemStack item(Material material, String color, String title, Lore lore) {
        return MenuStack.of(material, MiniText.mm(color + title), lore);
    }

    /** {@code key} is one of {@code back}, {@code note}, {@code sound-studio}. */
    static ChestButton back(String key, Consumer<Player> onBack) {
        return button(player -> item(Material.ARROW, "<title>🔙 <gray>",
                Strings.text(player, "sound.sound-ui.back." + key), new Lore()), onBack);
    }

    static ChestButton close() {
        return button(player -> item(Material.BARRIER, "<red>", Strings.text(player, "sound.sound-ui.close"), new Lore()),
                Player::closeInventory);
    }

    static void confirm(Player player) {
        player.playSound(Sound.sound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Sound.Source.PLAYER, 1.0f,
                Pitch.base(1.0).addRand(0.1).compute()));
    }

    static void fail(Player player) {
        player.playSound(Sound.sound(SoundEvent.ENTITY_ALLAY_HURT, Sound.Source.PLAYER, 1.0f, 1.8f));
    }

    static void pit(Player player, TextColor color, String subject, String message) {
        player.sendMessage(CreativeMessager.createPitPrefixed(null, color, subject, MiniText.mm(message)));
    }

    static void pitError(Player player, String message) {
        pit(player, NamedTextColor.RED, Strings.text(player, "sound.sound-ui.error-title"), message);
    }

    static String seconds(int ticks) {
        return Math.round(ticks / 2.0) / 10.0 + "s";
    }

    static String trim(double value) {
        return value == Math.rint(value) && !Double.isInfinite(value)
                ? String.valueOf((long) value) : String.valueOf(Math.round(value * 1000.0) / 1000.0);
    }

    static Tune tuneOf(PresetLibrary library, String name) {
        List<ActionInstance> body = library.get(name);
        return body != null && !body.isEmpty() ? TuneActions.fromAction(body.getFirst()) : new Tune();
    }

    static String applyTitle(Player player, String prefix, Target target) {
        return Strings.text(player, prefix + ".apply." + switch (target) {
            case Target.Choose _ -> "use-title";
            case Target.Preset(var _, var name) -> name == null ? "save-title" : "save-changes-title";
        });
    }

    static String applyDescription(Player player, String prefix, Target target) {
        return Strings.text(player, prefix + ".apply." + switch (target) {
            case Target.Choose _ -> "use-description";
            case Target.Preset _ -> "save-description";
        });
    }

    /** Hands {@code tune} to the caller, overwrites the preset, or prompts a name for a new one; keys sit under {@code prefix}. */
    static void apply(Player player, Target target, String prefix, Tune tune, ActionInstance action,
                      Consumer<Player> back, Consumer<Player> retry) {
        switch (target) {
            case Target.Choose(var onChosen) -> {
                confirm(player);
                onChosen.accept(tune);
            }
            case Target.Preset(var library, var name) when name != null -> {
                List<ActionInstance> body = library.get(name);
                if (body != null) {
                    body.clear();
                    body.add(action);
                    library.save();
                }
                confirm(player);
                pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, prefix + ".saved-title"),
                        Strings.text(player, prefix + ".saved", "name", name));
                back.accept(player);
            }
            case Target.Preset(var library, var _) -> saveNew(player, library, prefix, action, back, retry);
        }
    }

    static void saveNew(Player player, PresetLibrary library, String prefix, ActionInstance action,
                        Consumer<Player> done, Consumer<Player> retry) {
        SignUX.display(player, SignUX.inputLines(Strings.text(player, prefix + ".tune-name-prompt")), inputs -> {
            String name = inputs[0].trim();
            boolean taken = !name.isEmpty() && library.exists(name);
            List<ActionInstance> body = name.isEmpty() || taken ? null : library.create(name);
            if (body == null) {
                fail(player);
                if (taken) {
                    pitError(player, Strings.text(player, prefix + ".error.name-exists", "name", name));
                }
                retry.accept(player);
                return;
            }
            body.add(action);
            library.save();
            confirm(player);
            pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, prefix + ".saved-title"),
                    Strings.text(player, prefix + ".saved-to-library", "name", name, "library", library.label()));
            done.accept(player);
        });
    }
}
