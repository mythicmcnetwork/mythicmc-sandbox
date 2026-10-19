package com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.work.CubeGenSettings;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class CubeSidesButton implements ChestButton {
    private final CubeToolMenu menu;

    public CubeSidesButton(CubeToolMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (click.isRightClick()) {
            menu.getTool().editItemBound(player, menu.getItemRef(), settings -> {
                settings.setCuboidButtons(true);
            });
            player.playSound(SoundEvent.ENTITY_AXOLOTL_ATTACK, 1.5);
            menu.reload().display(player.getPlayer());
        } else {
            new SignUXNumberInput().bounds(1, CubeGenSettings.MAX_SIZE).display(p, Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.sign-title"), size -> {
                menu.getTool().editItemBound(player, menu.getItemRef(), settings -> {
                    settings.setSize(size.intValue());

                    player.msg().send(MsgCat.TOOL,
                            NamedTextColor.GREEN, Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.subject"),
                            MiniText.mm(Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.updated", "size", NumberFmt.NO_DECIMAL.format(size.longValue()))),
                            SoundEvent.BLOCK_BAMBOO_WOOD_PRESSURE_PLATE_CLICK_ON, 0.7);
                    player.closeInventory();
                });
            });
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.lore"));
        lore.addEmpty();

        CubeToolSettings itemBound = menu.getItemBound();
        int size = itemBound.getWidth();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.size", "size", NumberFmt.NO_DECIMAL.format((long) size))));
        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.rcta-cuboid"));
        lore.add(Strings.text("build.tools.impl.shape.cube.menu.cube-sides-button.lcta-edit"));

        return MenuStack.of(Material.PUFFERFISH, name, lore);
    }
}
