package com.mythicmc.sandboxmc.build.menu.worldadmin.time;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateButton;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.world.TimeCommand;
import com.mythicmc.sandboxmc.build.menu.worldadmin.time.preset.PresetTime;
import com.mythicmc.sandboxmc.build.menu.worldadmin.time.preset.PresetTimeButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class WorldTimeMenu extends ChestMenu implements AutoUpdateMenu, AutoUpdateButton {
    public static final String ICON = "⏰";

    private final ChestMenu parent;

    private long renderedTime = 0;

    public WorldTimeMenu(ChestMenu parent) {
        super(Strings.text("build.menu.worldadmin.time.world-time-menu.title"));
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        reg(11, new PresetTimeButton(PresetTime.MORNING, Material.CARROT));
        reg(12, new PresetTimeButton(PresetTime.DAY, Material.SUNFLOWER));
        reg(13, new PresetTimeButton(PresetTime.EVENING, Material.MAGMA_CREAM));
        reg(14, new PresetTimeButton(PresetTime.NIGHT, Material.CHORUS_FRUIT));
        reg(15, new CustomTimeButton());

        reg(30, new CurrentTimeButton());
        reg(32, TimeRateButton::new);

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm("<green>" + String.valueOf(ICON) + Strings.text("build.menu.worldadmin.time.world-time-menu.button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(TimeCommand.LABEL)));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.worldadmin.time.world-time-menu.lore.body"));
        lore.addEmpty();

        this.renderedTime = player.getInstance().getTime();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.world-time-menu.lore.current", "time", renderedTime % 24_000)));

        double timeRate = player.getInstance().getWorldStorage().getTime().getTimeRate();
        if (timeRate == 0) {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.world-time-menu.lore.rate-frozen")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.world-time-menu.lore.rate-value", "rate", NumberFmt.TWO_DECIMAL.format(timeRate * 20))));
        }

        lore.addEmpty();

        lore.add(Strings.text("build.menu.worldadmin.time.world-time-menu.lore.click"));

        return MenuStack.of(Material.CLOCK, name, lore);
    }

    @Override
    public boolean shouldReloadMenu() {
        return false;
    }

    @Override
    public boolean shouldRerender(Player player) {
        return player.getInstance().getTime() != renderedTime;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
