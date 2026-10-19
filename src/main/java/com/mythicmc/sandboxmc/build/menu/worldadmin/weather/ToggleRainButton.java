package com.mythicmc.sandboxmc.build.menu.worldadmin.weather;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.world.WeatherCommand;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;


public class ToggleRainButton extends ToggleButton {
    @Override
    public boolean isEnabled(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        return player.getInstance().getWorldStorage().getWeather().getRainLevel() != 0;
    }

    @Override
    public void setEnabled(Player player, boolean enabled) {
        WeatherCommand.setRaining(BuildPlayer.of(player), enabled);
    }

    @Override
    public void onValueChange(Player player, boolean newValue) {
        ChestMenuInv.rerender(player);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return enabled ? Material.LIGHT_BLUE_DYE : Material.GRAY_DYE;
    }

    @Override
    public String getName() {
        return Strings.text("build.menu.worldadmin.weather.toggle-rain-button.name");
    }

    @Override
    public List<Component> getDescription() {
        return MiniText.wrap(Strings.text("build.menu.worldadmin.weather.toggle-rain-button.description"));
    }
}
