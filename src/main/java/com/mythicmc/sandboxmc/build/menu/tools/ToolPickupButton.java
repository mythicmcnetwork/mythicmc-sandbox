package com.mythicmc.sandboxmc.build.menu.tools;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.ToolCommand;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


public class ToolPickupButton implements ChestButton {
    private final CreativeTool tool;

    public ToolPickupButton(CreativeTool<?, ?> tool) {
        this.tool = tool;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        BuildPlayer cp = BuildPlayer.of(player);
        tool.giveToPlayer(cp);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        CreativeToolType toolType = tool.getType();
        Component name = MiniText.mm(String.valueOf(toolType.getDisplayName()));

        List<Component> lore = new ArrayList<>();
        lore.add(renderCommand(toolType));
        lore.add(toolType.getCategory().getLoreLine());
        lore.add(Component.empty());
        tool.writeUsage(lore, tool.createDefaultItemBound(), tool.getPlayerBound(player));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.menu.tools.tool-pickup-button.lore.click")));

        return new ItemBuilder2(toolType.getMaterial())
                .hideFlags()
                .name(name)
                .lore(lore)
                .build();
    }

    private Component renderCommand(CreativeToolType toolType) {
        return MiniText.mm("<dark_gray>/" + String.valueOf(ToolCommand.SHORTHAND) + " " + String.valueOf(toolType.getDbKey()));
    }
}
