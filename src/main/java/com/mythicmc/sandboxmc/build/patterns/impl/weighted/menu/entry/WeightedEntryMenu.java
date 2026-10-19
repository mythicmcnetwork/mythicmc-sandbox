package com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.entry;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.WeightedPatternMenu;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.build.support.weighted.EntryInWeightedTable;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.ItemStack;


public class WeightedEntryMenu extends ChestMenu {
    private final WeightedPatternMenu parent;

    private WeightedPattern parentPattern;
    private WeightedEntry<CreativePattern> entry;

    public WeightedEntryMenu(WeightedPatternMenu parent, WeightedEntry<CreativePattern> entry) {
        super(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-menu.title"), ChestSize.FOUR);
        this.parent = parent;
        this.parentPattern = parent.getPattern();
        this.entry = entry;

        setBreadcrumbs(parent, Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-menu.title"),
                Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-menu.breadcrumb"));
    }

    public WeightedPatternMenu getParent() {
        return parent;
    }

    public WeightedPattern getParentPattern() {
        return parent.getPattern();
    }

    public WeightedEntry<CreativePattern> getEntry() {
        return entry;
    }

    public void updateEntryAndDisplay(BuildPlayer player, WeightedEntry<CreativePattern> entry) {
        parentPattern.remove(this.entry.type());
        this.entry = entry;
        parentPattern.put(entry);
        parent.update(player, parentPattern);
        reload().display(player.getPlayer());
    }

    public CreativePattern getPattern() {
        return entry.type();
    }

    public long getTotalWeight() {
        return parentPattern.getTotalWeight();
    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        event.setCancelled(true);

        BuildPlayer player = BuildPlayer.of(event.getPlayer());
        CreativePattern pattern = PatternSelectionMenu.grabPatternFromInventoryClick(event, parentPattern);

        if (pattern != null) {
            entry.withType(pattern);
            updateEntryAndDisplay(player, entry.withType(pattern));
        }
    }

    @Override
    protected void registerButtons() {
        reg().breadcrumbs();

        reg(11, new WeightedEntrySelectPatternButton(this));

        reg(15, new EditWeightButton(this));

        reg(size.bottomCenter(), new GoBackButton(parent).withReloadOnClick(true));

        reg(size.bottomCenter() + 1, new DeleteWeightedEntryButton(this, entry));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();

        CreativePattern pattern = entry.type();
        int weight = entry.weight();

        Component name = MiniText.mm("<title>" + String.valueOf(pattern.labelMM()));
        lore.add(MiniText.mm("<dark_gray>" + String.valueOf(pattern.getTypeName())));
        lore.addEmpty();

        if (!(pattern instanceof SingleBlockPattern)) {
            lore.add(pattern.lore());
            lore.addEmpty();
        }

        if (weight > 0) {
            lore.add(EntryInWeightedTable.weightLore(weight, getTotalWeight()));
            lore.addEmpty();
        }

        lore.add(Strings.text("build.patterns.impl.weighted.menu.entry.weighted-entry-menu.cta"));

        return pattern.icon().name(name).lore(lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
