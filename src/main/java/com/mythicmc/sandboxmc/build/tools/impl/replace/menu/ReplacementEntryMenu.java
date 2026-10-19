package com.mythicmc.sandboxmc.build.tools.impl.replace.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.ConfirmPaddingButton;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.entry.*;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementEntry;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;


public class ReplacementEntryMenu extends ChestMenu {
    private final ReplaceToolMenu parent;
    private final @Nullable ReplacementEntry editing;

    private Block replacing;
    private CreativePattern whatToReplaceWith;
    private boolean replaceOnExactState = false;

    public ReplacementEntryMenu(ReplaceToolMenu parent, @Nullable ReplacementEntry editing) {
        super(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.title"), ChestSize.FOUR);
        this.parent = parent;
        this.editing = editing;

        if (editing != null) {
            this.replacing = editing.replacing();
            this.whatToReplaceWith = editing.whatToReplaceWith();
            this.replaceOnExactState = editing.replaceOnExactState();
        }
    }

    public ReplaceToolMenu getParent() {
        return parent;
    }

    public ReplacementConfig getReplacementConfig() {
        ReplacementConfig replacementConfig = parent.getReplacementConfig().copy();
        if (editing != null) {
            replacementConfig.remove(editing.replacing(), editing.replaceOnExactState());
        }
        return replacementConfig;
    }

    public void setReplacementConfig(BuildPlayer player, ReplacementConfig config) {
        parent.getTool().editItemBound(player, parent.getItemRef(), settings -> {
            settings.setReplacement(config);
        });
    }

    public boolean isEditing() {
        return editing != null;
    }

    public @Nullable ReplacementEntry getEditing() {
        return editing;
    }

    @Nullable
    public Block getReplacing() {
        return replacing;
    }

    public void setReplacing(Block replacing) {
        this.replacing = replacing;
    }

    @Nullable
    public CreativePattern getWhatToReplaceWith() {
        return whatToReplaceWith;
    }

    public void setWhatToReplaceWith(CreativePattern whatToReplaceWith) {
        this.whatToReplaceWith = whatToReplaceWith;
    }

    public boolean isReplaceOnExactState() {
        return replaceOnExactState;
    }

    public void setReplaceOnExactState(boolean replaceOnExactState) {
        this.replaceOnExactState = replaceOnExactState;
    }

    @Override
    protected void registerButtons() {
        reg(11, new ReplacingButton(this));
        reg(12, (Integer slot) -> new ToggleReplaceExactButton(this, slot));

        reg(15, new WhatToReplaceWithButton(this));

        if (editing != null) {
            reg(size.bottomCenter() - 9, new DeleteReplacementEntryButton(this));
        }

        reg(size.bottomCenter() - 2, new GoBackButton(parent));
        reg(size.bottomCenter() - 1, new ConfirmPaddingButton());
        reg(size.bottomCenter(), new ConfirmReplacementEntryButton(this));
        reg(size.bottomCenter() + 1, new ConfirmPaddingButton());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        if (editing == null) {
            Component name = MiniText.mm(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.create.title"));
            lore.wrap(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.create.description"));
            lore.addEmpty();
            lore.add(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.create.click-hint"));
            return MenuStack.of(Material.LIME_CONCRETE, name, lore);
        }

        Component name = MiniText.mm("<title>" + String.valueOf(BlockFmt.getName(editing.replacing())));

        lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.edit.type", "type", String.valueOf(editing.whatToReplaceWith().getTypeName()))));
        lore.addEmpty();

        TinkeredBlock tinkered = new TinkeredBlock(editing.replacing(), editing.replaceOnExactState());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.edit.replacing", "block", String.valueOf(tinkered.getNameMM()))));
        if (editing.replaceOnExactState()) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.edit.exact-match")));
        }
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.edit.with", "pattern", String.valueOf(whatToReplaceWith.labelMM()))));
        if (!(whatToReplaceWith instanceof SingleBlockPattern)) {
            lore.add(editing.whatToReplaceWith().lore());
        }

        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.replace.menu.replacement-entry-menu.edit.click-hint"));

        Material icon = editing.replacing().registry().material();
        if (icon == null) {
            icon = Material.BEDROCK;
        }
        return MenuStack.of(icon, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
