package com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.SkinCache;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.work.CubeGenSettings;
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


public class CubeDimensionButton implements ChestButton {
    private final CubeToolMenu menu;
    private final String label;
    private final Axis axis;

    public CubeDimensionButton(CubeToolMenu menu, String label, Axis axis) {
        this.menu = menu;
        this.label = label;
        this.axis = axis;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        new SignUXNumberInput().bounds(1, CubeGenSettings.MAX_SIZE).display(p, label, size -> {
            menu.getTool().editItemBound(player, menu.getItemRef(), settings -> {
                setDimension(settings, size.intValue());

                player.msg().send(MsgCat.TOOL,
                        NamedTextColor.GREEN, Strings.text("build.tools.impl.shape.cube.menu.cube-dimension-button.subject", "label", label),
                        MiniText.mm(Strings.text("build.tools.impl.shape.cube.menu.cube-dimension-button.updated", "label", label.toLowerCase(), "size", NumberFmt.NO_DECIMAL.format(size.longValue()))),
                        SoundEvent.BLOCK_BAMBOO_WOOD_TRAPDOOR_OPEN, 0.65);
                player.closeInventory();
            });
        });
    }

    private void setDimension(CubeToolSettings settings, int size) {
        switch (axis) {
            case X -> settings.setWidth(size);
            case Y -> settings.setHeight(size);
            case Z -> settings.setDepth(size);
        }
    }

    private int getDimension(CubeToolSettings settings) {
        return switch (axis) {
            case X -> settings.getWidth();
            case Y -> settings.getHeight();
            case Z -> settings.getDepth();
        };
    }

    public static ResolvableProfile getHead(Axis axis) {
        return switch (axis) {
            case X -> SkinCache.toHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjhjYmRiOTk4ZmI0ZDVlMjg5NjllMjNmNGJiODdjOWRlNWMzMDNmYmViOTBhOTRkOTFkNzQ0NWE2NzNlYTU5ZCJ9fX0=");
            case Y -> SkinCache.toHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODM5MTFjZTY3ZDE1NWVmYTZiZTEyMzNlNDZkMjUxOWJlYTJmYThkNDU1MDIyMzMyYTUwNzM4MDA1NGQwYTI2OSJ9fX0=");
            case Z -> SkinCache.toHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTQ1YTI0YjU0YjdjY2EzYjlmOTliMzM3ZWEwZDExMjliYzYxZmY2YWE4ZGYxNzc4MDY4NmQ4Y2M0OGY1NWYyNCJ9fX0=");
        };
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.shape.cube.menu.cube-dimension-button.title", "label", label));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.shape.cube.menu.cube-dimension-button.lore", "label", label.toLowerCase()));
        lore.addEmpty();

        CubeToolSettings settings = menu.getItemBound();
        int size = getDimension(settings);
        lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.cube.menu.cube-dimension-button.size", "label", label, "size", NumberFmt.NO_DECIMAL.format((long) size))));

        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.shape.cube.menu.cube-dimension-button.cta-edit"));

        ResolvableProfile icon = getHead(axis);
        return MenuStack.ofHead(icon).name(name).lore(lore).build();
    }
}
