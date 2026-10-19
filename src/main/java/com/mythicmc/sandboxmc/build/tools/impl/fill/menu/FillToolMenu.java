package com.mythicmc.sandboxmc.build.tools.impl.fill.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.event.inventory.InventoryPreClickEvent;

public class FillToolMenu extends CreativeToolMenu<FillTool> {
    private final FillSelectMaterialButton selectMaterial;
    private static final int FILL_SELECT_SLOT = 21;

    public FillToolMenu(FillTool tool, ItemRef itemRef) {
        super(tool, itemRef);

        this.selectMaterial = new FillSelectMaterialButton(FILL_SELECT_SLOT, this);

        setBreadcrumbs(tool.getType().getMaterial(), tool.getType().getDisplayName(), Strings.text("build.tools.impl.fill.menu.fill-tool-menu.breadcrumb-action"));
    }

    public FillTool getTool() {
        return tool;
    }

    public ItemRef getItemRef() {
        return itemRef;
    }

    @Override
    protected void registerButtons() {
        reg(FILL_SELECT_SLOT, selectMaterial);
        reg(23, new FillSelectAirButton(this));

    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        selectMaterial.clickPlayerInventory(event);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
