package com.mythicmc.sandboxmc.build.tools.impl.replace.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.states.ButtonState;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.ReplacementEntryMenu;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementEntry;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class ConfirmReplacementEntryButton implements ChestButton {
    private final ReplacementEntryMenu menu;

    public ConfirmReplacementEntryButton(ReplacementEntryMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        ButtonState state = getState();
        if (!state.isPositive()) {
            state.sendChatMessage(p);
            return;
        }

        ReplacementEntry editing = menu.getEditing();

        Block replacing = menu.getReplacing();
        CreativePattern whatToReplaceWith = menu.getWhatToReplaceWith();
        boolean exact = menu.isReplaceOnExactState();

        ReplacementConfig config = menu.getReplacementConfig();
        if (editing != null) {
            config.remove(editing.replacing(), editing.replaceOnExactState());
        }
        config.put(replacing, whatToReplaceWith, exact);

        menu.setReplacementConfig(player, config);

        menu.getParent().reload().display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.title"));

        Block replacing = menu.getReplacing();
        CreativePattern whatToReplaceWith = menu.getWhatToReplaceWith();
        boolean exact = menu.isReplaceOnExactState();

        Lore lore = new Lore();
        if (replacing == null) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.replacing.not-set")));
        } else {
            TinkeredBlock tinkered = new TinkeredBlock(replacing, exact);
            lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.replacing.set", "block", String.valueOf(tinkered.getNameMM()))));
        }

        if (whatToReplaceWith == null) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.with.not-set")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.with.set", "pattern", String.valueOf(whatToReplaceWith.labelMM()))));
        }

        if (exact) {
            lore.addEmpty();
            lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.exact-match")));
        }

        ButtonState state = getState();

        lore.addEmpty();
        lore.add(state.getCallToAction(player));

        Material icon = replacing == null ? null : replacing.registry().material();
        icon = icon == null ? Material.MAGMA_CREAM : icon;
        if (!state.isPositive()) {
            icon = Material.RED_TERRACOTTA;
        }

        return MenuStack.of(icon, name, lore);
    }

    private ButtonState getState() {
        Block replacing = menu.getReplacing();
        CreativePattern whatToReplaceWith = menu.getWhatToReplaceWith();
        if (replacing == null || whatToReplaceWith == null) {
            return MISSING_FIELDS;
        }

        ReplacementConfig replacementConfig = menu.getReplacementConfig();
        if (replacementConfig.get(replacing) != null) {
            return EXISTING_REPLACING;
        }

        if (replacementConfig.size() + 1 > ReplacementConfig.MAX_ENTRIES) {
            return REACHED_MAX_ENTRIES;
        }

        return menu.isEditing() ? CAN_EDIT : CAN_CREATE;
    }

    private static final ButtonState CAN_CREATE = new ButtonState(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.state.can-create")).withPositive();
    private static final ButtonState CAN_EDIT = new ButtonState(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.state.can-edit")).withPositive();
    private static final ButtonState MISSING_FIELDS = new ButtonState(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.state.missing-fields"));
    private static final ButtonState EXISTING_REPLACING = new ButtonState(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.state.existing-replacing")).withChat(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.state.existing-replacing-chat"));
    private static final ButtonState REACHED_MAX_ENTRIES = new ButtonState(Strings.text("build.tools.impl.replace.menu.entry.confirm-replacement-entry-button.state.reached-max-entries"));

}
