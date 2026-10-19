package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.key.Key;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Searchable, paginated browser over the whole SoundEvent registry (1000+). A pick writes the key onto the editing
 * {@link TuneStep}, plays it at the note's pitch and volume, and returns. Opens filtered to {@code note_block} since
 * most tunes use instruments.
 */
public final class SoundPicker extends ChestMenu {

    private static final String C_SELECTED = "#7BED9F";
    private static final String C_CUSTOM = "#F0B23D";

    private final String query;
    private final TuneStep step;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void open(Player player, TuneStep step, Consumer<Player> back) {
        new SoundPicker("note_block", step, back).display(player);
    }

    private SoundPicker(String query, TuneStep step, Consumer<Player> back) {
        super(Strings.text("sound.sound-picker.choose-title"));
        this.query = query;
        this.step = step;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(query == null || query.isBlank()
                ? Strings.text(player, "sound.sound-picker.choose-title")
                : Strings.text(player, "sound.sound-picker.search-title", "query", query))));
    }

    private static List<SoundEvent> matching(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<SoundEvent> out = new ArrayList<>();
        for (SoundEvent event : SoundEvent.values()) {
            String key = event.key().asString();
            if (q.isEmpty()
                    || key.toLowerCase(Locale.ROOT).contains(q)
                    || prettyName(key).toLowerCase(Locale.ROOT).contains(q)) {
                out.add(event);
            }
        }
        return out;
    }

    @Override
    protected void registerButtons() {
        pagination.distribute(matching(query), (slot, event) -> soundButton(event), this::reg);

        boolean filtering = query != null && !query.isBlank();
        reg(size.minus(3), searchButton(filtering));
        if (filtering) {
            reg(size.minus(7), showAllButton());
        }
        reg(size.minus(1), customKeyButton());
        reg(size.bottomCenter() - 1, SoundUi.back("Note", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private ChestButton soundButton(SoundEvent event) {
        String key = event.key().asString();
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                boolean current = key.equals(step.sound);
                Lore lore = new Lore().add("<gray>" + key).addEmpty();
                lore.add(current ? "<" + C_SELECTED + ">" + Strings.text(player, "sound.sound-picker.selected")
                        : Cta.click(player, Strings.text(player, "sound.sound-picker.select")));
                ItemBuilder2 builder = MenuStack.of(SoundIcons.iconFor(key)).hideFlags()
                        .name(MiniText.mm("<white>" + prettyName(key))).lore(lore);
                if (current) builder.glowing();
                return builder.build();
            }
            @Override public void clickButton(Player player, ButtonClick click) {
                step.sound = key;
                player.playSound(step.toSound());
                back.accept(player);
            }
        };
    }

    private ChestButton searchButton(boolean filtering) {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                Lore lore = new Lore();
                if (filtering) {
                    lore.add(Strings.text(player, "sound.sound-picker.filtering", "query", query));
                    lore.addEmpty();
                    lore.add(Cta.click(player, Strings.text(player, "sound.sound-picker.change-search")));
                } else {
                    lore.add(Strings.text(player, "sound.sound-picker.find-by-name"));
                    lore.addEmpty();
                    lore.add(Cta.click(player, Strings.text(player, "sound.sound-picker.search-cta")));
                }
                return MenuStack.of(Material.OAK_SIGN, MiniText.mm("<title>" + Strings.text(player, "sound.sound-picker.search")), lore);
            }
            @Override public void clickButton(Player player, ButtonClick click) {
                SignUX.display(player, SignUX.inputLines(Strings.text(player, "sound.sound-picker.search-prompt")),
                        inputs -> new SoundPicker(inputs[0].trim(), step, back).display(player));
            }
        };
    }

    private ChestButton showAllButton() {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                Lore lore = new Lore().wrap(Strings.text(player, "sound.sound-picker.show-all.description"));
                lore.addEmpty();
                lore.add(Cta.click(player, Strings.text(player, "sound.sound-picker.show-all.cta")));
                return MenuStack.of(Material.BOOKSHELF, MiniText.mm("<title>" + Strings.text(player, "sound.sound-picker.show-all.title")), lore);
            }
            @Override public void clickButton(Player player, ButtonClick click) { new SoundPicker("", step, back).display(player); }
        };
    }

    private ChestButton customKeyButton() {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                Lore lore = new Lore().wrap(Strings.text(player, "sound.sound-picker.custom.description"));
                lore.addEmpty();
                lore.add(Cta.click(player, Strings.text(player, "sound.sound-picker.custom.cta")));
                return MenuStack.of(Material.NAME_TAG, MiniText.mm("<" + C_CUSTOM + ">" + Strings.text(player, "sound.sound-picker.custom.title")), lore);
            }
            @Override public void clickButton(Player player, ButtonClick click) { enterCustomKey(player); }
        };
    }

    private void enterCustomKey(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text(player, "sound.sound-picker.custom.prompt"),
                Strings.text(player, "sound.sound-picker.custom.example")), inputs -> {
            String raw = inputs[0] == null ? "" : inputs[0].trim();
            if (raw.isEmpty()) {
                new SoundPicker(query, step, back).display(player);
                return;
            }
            // A bare path means minecraft:, as the client resolves it.
            String normalized = raw.contains(":") ? raw : "minecraft:" + raw;
            try {
                Key.key(normalized); // throws on illegal characters, reject rather than crash at play time
            } catch (RuntimeException e) {
                SoundUi.fail(player);
                SoundUi.pitError(player, Strings.text(player, "sound.sound-picker.custom.invalid", "key", normalized));
                new SoundPicker(query, step, back).display(player);
                return;
            }
            step.sound = normalized;
            player.playSound(step.toSound());
            back.accept(player);
        });
    }

    public static String prettyName(String key) {
        if (key == null) {
            return "";
        }
        int colon = key.indexOf(':');
        String path = colon >= 0 ? key.substring(colon + 1) : key;
        String[] words = path.replace('_', ' ').replace('.', ' ').trim().split(" ");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
