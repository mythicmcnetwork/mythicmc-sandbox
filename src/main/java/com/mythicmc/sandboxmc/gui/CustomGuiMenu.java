package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.menu.ChestSizes;
import com.mythicmc.sandboxmc.menu.TileButton;
import net.minestom.server.entity.Player;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Not an editor: no Close/Back chrome. There is no auto refresh; a builder ends the action list with another {@code
 * open_gui} to re-render.
 */
public final class CustomGuiMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final CustomGui gui;
    private final ComponentStore components;

    public CustomGuiMenu(Engine engine, House house, CustomGui gui, ComponentStore components) {
        super(gui.displayTitle(), ChestSizes.ofRows(gui.rows()));
        this.engine = engine;
        this.house = house;
        this.gui = gui;
        this.components = components;
        // Builder-authored legacy &/hex title: render through Text.color, not the MiniMessage template.
        setTitleFunction(p -> Text.color(gui.displayTitle()));
    }

    @Override
    protected void registerButtons() {
        int slots = size.getMaxSlots();
        for (Map.Entry<Integer, GuiSlot> entry : gui.slots().entrySet()) {
            int slot = entry.getKey();
            if (slot < 0 || slot >= slots) {
                continue; // a slot left over from a taller layout the GUI was later shrunk below
            }
            GuiSlot guiSlot = entry.getValue();
            if (guiSlot == null || guiSlot.componentId == null) {
                continue;
            }
            GuiComponent component = components.get(house, guiSlot.componentId);
            if (component == null) {
                continue; // component was deleted from the library; render nothing here
            }
            Consumer<Player> onClick = p -> click(p, guiSlot, component);
            reg(slot, new TileButton(component.toItem(), onClick, onClick));
        }
    }

    private void click(Player player, GuiSlot slot, GuiComponent component) {
        // Pin the house: the GUI belongs to it even if it was opened from elsewhere.
        ActionContext ctx = new ActionContext(engine, player, player.getInstance(), house);
        boolean pass = engine.testAll(slot.effectiveConditions(component), ctx, slot.effectiveMatch(component));
        engine.run(pass ? slot.effectiveOnPass(component) : slot.effectiveOnFail(component), ctx);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("an owner-authored GUI shown TO a guest, the behaviour that opens it is the gate");
    }
}
