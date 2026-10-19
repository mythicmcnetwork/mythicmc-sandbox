package com.mythicmc.sandboxmc.build.menu.preferences.common.snipeshape;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.snipe.shape.SnipeShape;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;


public class SnipeShapeButton extends CycleButton<SnipeShape> {
    public SnipeShapeButton(int slot, CreativeTool<?, ? extends SnipeShapePref> tool, BuildPlayer player) {
        super(new Cycle<>(SnipeShape.LIST_WITHOUT_NONE), slot);
        withIcon(Material.MELON);
        withTitle(MiniText.mm(Strings.text("build.menu.preferences.common.snipeshape.snipe-shape-button.title")));
        withDescription(MiniText.wrap(Strings.text("build.menu.preferences.common.snipeshape.snipe-shape-button.description")));
        withOnClick((p, shape) -> tool.editPlayerBound(BuildPlayer.of(p), pref -> pref.setSnipeShape(shape)));

        SnipeShape snipeShape = tool.getPlayerBound(player).getSnipeShape();
        cycle.select(snipeShape);
    }
}
