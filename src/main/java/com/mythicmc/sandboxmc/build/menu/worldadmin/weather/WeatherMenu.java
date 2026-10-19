package com.mythicmc.sandboxmc.build.menu.worldadmin.weather;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.world.WeatherCommand;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.Weather;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.PotionContents;
import net.minestom.server.potion.PotionType;

import java.text.NumberFormat;


public class WeatherMenu extends ChestMenu {
    public static final String ICON = "\uD83C\uDF26"; // 🌦

    private final ChestMenu parent;

    public WeatherMenu(ChestMenu parent) {
        super(Strings.text("build.menu.worldadmin.weather.weather-menu.title"), ChestSize.FOUR);
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        reg(11, new ToggleRainButton());
        reg(13, new RainLevelButton());
        reg(15, new ThunderLevelButton());

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Instance instance = player.getInstance();
        long time = instance.getTime() % 24_000;
        boolean night = time > 12_000;

        String iconColor = night ? "aqua" : "yellow";

        Component name = MiniText.mm(Strings.text("build.menu.worldadmin.weather.weather-menu.icon-name",
                "color", iconColor, "icon", ICON));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(WeatherCommand.LABEL)));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.worldadmin.weather.weather-menu.description"));
        lore.addEmpty();

        Weather weather = instance.getWeather();
        if (weather.rainLevel() == 0) {
            lore.add(night ? MiniText.mm(Strings.text("build.menu.worldadmin.weather.weather-menu.moonlit"))
                    : MiniText.mm(Strings.text("build.menu.worldadmin.weather.weather-menu.sunny")));
        } else {
            NumberFormat fmt = NumberFmt.TWO_DECIMAL;
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.weather.weather-menu.rainy",
                    "level", fmt.format(weather.rainLevel()))));
            if (weather.thunderLevel() > 0) {
                lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.weather.weather-menu.thunder",
                        "level", fmt.format(weather.thunderLevel()))));
            }
        }

        lore.addEmpty();
        lore.add(Strings.text("build.menu.worldadmin.weather.weather-menu.click-edit"));

        Material icon;
        if (weather.rainLevel() == 0) {
            icon = Material.TIPPED_ARROW;
        } else {
            icon = night ? Material.CHORUS_FRUIT : Material.SUNFLOWER;
        }

        return MenuStack.of(icon)
                .name(name)
                .lore(lore)
                .set(DataComponents.POTION_CONTENTS, new PotionContents(PotionType.SWIFTNESS))
                .build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
