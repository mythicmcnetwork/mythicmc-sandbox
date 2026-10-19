package com.mythicmc.sandboxmc.core.gui.listing.cycle;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.PlayerTickCooldownMap;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;


public class CycleButton<T extends CycleLabelable> implements ChestButton {
    private static final Logger LOG = LoggerFactory.getLogger(CycleButton.class);

    protected final Cycle<T> cycle;
    private final Integer slot;

    private Component title;
    private String titleKey = "gui.cycle-choice";
    private List<Component> description = new ArrayList<>();
    private Supplier<ItemBuilder2> icon = () -> MenuStack.of(Material.HOPPER);
    private BiConsumer<Player, T> onClick;
    // How one option's line is drawn, or null for the standard bulleted list below. A menu whose
    // options already carry their own mark and colour supplies its own.
    private BiFunction<T, Boolean, Component> optionLine;

    private static final PlayerTickCooldownMap CLICK_COOLDOWN = new PlayerTickCooldownMap(2);

    public CycleButton(Cycle<T> cycle) {
        this.cycle = cycle;
        this.slot = null;
    }

    public CycleButton(Cycle<T> cycle, int slot) {
        this.cycle = cycle;
        this.slot = slot;
    }

    /**
     * Draw each option yourself, given the option and whether it is the selected one.
     *
     * <p>The default list prefixes every option with a {@code ✦} and carries the selection in that
     * bullet's colour, which is right when the options are plain words. It is wrong when they already
     * have a symbol of their own: the row then reads as two marks competing, and the label cannot use
     * colour to mean anything because the framework is using colour to mean "selected". Opting out
     * here lets such a menu own both. Unset, nothing changes for any existing caller.</p>
     */
    public CycleButton<T> withOptionLine(BiFunction<T, Boolean, Component> optionLine) {
        this.optionLine = optionLine;
        return this;
    }

    public CycleButton<T> withTitle(Component title) {
        this.title = title;
        this.titleKey = null;
        return this;
    }

    public CycleButton<T> withTitleKey(String key) {
        this.titleKey = key;
        this.title = null;
        return this;
    }

    public CycleButton<T> withDescription(List<Component> description) {
        this.description = description;
        return this;
    }

    public CycleButton<T> withDescription(Lore lore) {
        this.description = lore.asList();
        return this;
    }

    public CycleButton<T> withIcon(Material icon) {
        this.icon = () -> MenuStack.of(icon);
        return this;
    }

    public CycleButton<T> withIcon(Supplier<ItemBuilder2> icon) {
        this.icon = icon;
        return this;
    }

    public CycleButton<T> withOnClick(BiConsumer<Player, T> onClick) {
        this.onClick = onClick;
        return this;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (!CLICK_COOLDOWN.get(player).cooldownIfPossible()) {
            return;
        }

        T before = cycle.getSelected();
        T after;
        if (click.isRightClick()) {
            after = cycle.goBackwards();
        } else {
            after = cycle.goForward();
        }
        if (before != after) {
            if (slot == null) {
                ChestMenuInv.rerender(player);
            } else {
                ChestMenuInv.rerenderButton(slot, player);
            }
        }
        try {
            if (onClick == null) {
                player.sendMessage(MiniText.mm(CoreStrings.text(player, "gui.cycle-no-action")));
            } else {
                onClick.accept(player, after);
            }
        } catch (Throwable t) {
            LOG.error("Error in onClick callback of cycle button", t);
            player.closeInventory();
            player.sendMessage(MiniText.mm(CoreStrings.text(player, "gui.cycle-error")));
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        List<Component> lore = new ArrayList<>(description);
        lore.add(Component.empty());

        T selected = cycle.getSelected();
        cycle.asList().forEach(option -> {
            if (optionLine != null) {
                lore.add(optionLine.apply(option, selected == option));
                return;
            }
            String subLabel = option.subLabel();
            if (subLabel == null) {
                if (selected == option) {
                    lore.add(MiniText.mm("<yellow>\u2726 <title>" + String.valueOf(option.label())));
                } else {
                    lore.add(MiniText.mm("<gray>\u2726 " + String.valueOf(option.label())));
                }
            } else {
                if (selected == option) {
                    lore.add(MiniText.mm("<yellow>\u2726 <title>" + String.valueOf(option.label()) + " <dark_gray>- " + String.valueOf(subLabel)));
                } else {
                    lore.add(MiniText.mm("<gray>\u2726 " + String.valueOf(option.label()) + " <dark_gray>- " + String.valueOf(subLabel)));
                }
            }
        });
        lore.add(Component.empty());

        if (selected == cycle.getFirst()) {
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.cycle-cta")));
        } else {
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.cycle-back")));
            lore.add(MiniText.mm(CoreStrings.text(player, "gui.cycle-forward")));
        }

        return icon.get().name(titleKey == null ? title : MiniText.mm(CoreStrings.text(player, titleKey)))
                .lore(lore).build();
    }
}
