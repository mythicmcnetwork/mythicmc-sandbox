package com.mythicmc.sandboxmc.build.masks.impl.proximity.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.ProximityAxis;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.ProximityMask;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.EditMaskMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.MaskToggle;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle.MaskToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class ProximityMaskMenu extends EditMaskMenu<ProximityMask.Data> {
    private static final MaskToggle<ProximityMask.Data> ONLY_EDIT_AIR = new MaskToggle<>(
            Material.MILK_BUCKET, Strings.text("build.masks.impl.proximity.menu.proximity-mask-menu.only-edit-air.name"),
            MiniText.wrap(Strings.text("build.masks.impl.proximity.menu.proximity-mask-menu.only-edit-air.description")),
            ProximityMask.Data::isOnlyEditAir, ProximityMask.Data::setOnlyEditAir);

    public ProximityMaskMenu(EditMaskItemMenu parent, MaskWithData<ProximityMask.Data> mask) {
        super(parent, mask);
    }

    @Override
    protected void registerButtons() {
        super.registerButtons();

        reg(11, new ProximityRangeButton(11, this));

        Cycle<ProximityAxis> axisCycle = new Cycle<>(ProximityAxis.values());
        axisCycle.select(mask.data().getAxis());
        reg(13, new CycleButton<>(axisCycle, 13)
                .withIcon(() -> axisCycle.getSelected().getIcon())
                .withTitle(MiniText.mm(Strings.text("build.masks.impl.proximity.menu.proximity-mask-menu.axis.title")))
                .withDescription(MiniText.wrap(Strings.text("build.masks.impl.proximity.menu.proximity-mask-menu.axis.description")))
                .withOnClick((p, axis) -> {
                    BuildPlayer player = BuildPlayer.of(p);
                    mask.data().setAxis(axis);
                    parent.updateMaskAndDisplay(player, mask);

                    ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.masks.impl.proximity.menu.proximity-mask-menu.axis.message", "axis", axis.label())),
                            SoundEvent.BLOCK_BAMBOO_WOOD_TRAPDOOR_CLOSE, 0.65 + axis.ordinal() * 0.05);
                }));

        reg(15, new MaskToggleButton<>(15, this, ONLY_EDIT_AIR));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
