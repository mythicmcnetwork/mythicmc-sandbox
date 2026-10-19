package com.mythicmc.sandboxmc.build.tools.impl.laser;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.text.Strings;


public class LaserSidebar implements ToolSidebar<LaserToolSettings, LaserTool.Preferences> {
    @Override
    public Lore generate(BuildPlayer player, LaserToolSettings settings, LaserTool.Preferences preferences) {
        Lore lore = new Lore();

        lore.add(MiniText.mm("<white>" + String.valueOf(LaserTool.ICON) + " " + String.valueOf(CreativeToolType.LASER.getDisplayName())));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.laser.laser-sidebar.mode", "mode", String.valueOf(settings.getMode().label()))));

        if (settings.getRadius() == 0) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.laser.laser-sidebar.radius.single")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.laser.laser-sidebar.radius.many", "radius", String.valueOf(settings.getRadius()))));
        }

        return lore;
    }
}
