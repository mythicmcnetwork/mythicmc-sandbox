package com.mythicmc.sandboxmc.build.tools.impl.shape.walls.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu.CubeDimensionButton;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work.WallsGenSettings;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.player.ResolvableProfile;
import net.minestom.server.sound.SoundEvent;

public class WallsDimensionButton implements ChestButton {
    private final WallsToolMenu menu;
    private final String label;
    private final Axis axis;

    public WallsDimensionButton(WallsToolMenu menu, String label, Axis axis) {
        this.menu = menu;
        this.label = label;
        this.axis = axis;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        new SignUXNumberInput().bounds(1, WallsGenSettings.MAX_SIZE).display(p, label, size -> {
            menu.getTool().editItemBound(player, menu.getItemRef(), settings -> {
                setDimension(settings, size.intValue());

                player.msg().send(MsgCat.TOOL,
                        NamedTextColor.GREEN, Strings.text("build.tools.impl.shape.walls.menu.walls-dimension-button.msg.title", "label", label),
                        MiniText.mm(Strings.text("build.tools.impl.shape.walls.menu.walls-dimension-button.msg.description",
                                "label", label.toLowerCase(), "size", NumberFmt.NO_DECIMAL.format(size.longValue()))),
                        SoundEvent.BLOCK_BAMBOO_WOOD_TRAPDOOR_OPEN, 0.65);
                player.closeInventory();
            });
        });
    }

    private void setDimension(WallsToolSettings settings, int size) {
        switch (axis) {
            case X -> settings.setWidth(size);
            case Y -> settings.setHeight(size);
            case Z -> settings.setDepth(size);
        }
    }

    private int getDimension(WallsToolSettings settings) {
        return switch (axis) {
            case X -> settings.getWidth();
            case Y -> settings.getHeight();
            case Z -> settings.getDepth();
        };
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.shape.walls.menu.walls-dimension-button.name", "label", label));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.shape.walls.menu.walls-dimension-button.lore.description", "label", label.toLowerCase()));
        lore.addEmpty();

        WallsToolSettings settings = menu.getItemBound();
        int size = getDimension(settings);
        lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.walls.menu.walls-dimension-button.lore.value",
                "label", label, "size", NumberFmt.NO_DECIMAL.format((long) size))));

        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.shape.walls.menu.walls-dimension-button.lore.click"));

        ResolvableProfile icon = CubeDimensionButton.getHead(axis);
        return MenuStack.ofHead(icon).name(name).lore(lore).build();
    }
}
