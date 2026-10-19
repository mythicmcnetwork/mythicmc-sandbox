package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.action.Actions;
import net.minestom.server.coordinate.Pos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentPresetTest {

    @Test
    void everyPresetOnlyUsesRegisteredActions() {
        Engine engine = new Engine();
        Actions.registerAll(engine);
        for (ComponentPreset preset : ComponentPreset.values()) {
            GuiComponent c = preset.build(preset.idBase(), "shop", new Pos(1, 2, 3));
            assertEquals(preset.idBase(), c.id);
            assertFalse(c.name.isBlank(), preset + " needs a non-blank name");
            for (ActionInstance action : c.onPass()) {
                assertNotNull(engine.action(action.typeId), preset + " uses unknown action " + action.typeId);
            }
        }
    }

    @Test
    void linkOpensChosenGui() {
        GuiComponent c = ComponentPreset.LINK.build("link_shop", "shop", null);
        assertEquals(List.of("open_gui"), c.onPass().stream().map(a -> a.typeId).toList());
        assertEquals("shop", c.onPass().getFirst().params.get("gui").getAsString());
    }

    @Test
    void teleportUsesBuilderPositionAndClosesFirst() {
        GuiComponent c = ComponentPreset.TELEPORT.build("teleport", null, new Pos(10.26, 64, -3.04, 90f, 0f));
        assertEquals(List.of("close_inventory", "teleport"), c.onPass().stream().map(a -> a.typeId).toList());
        assertEquals(10.3, c.onPass().get(1).params.get("x").getAsDouble());
        assertEquals(90.0, c.onPass().get(1).params.get("yaw").getAsDouble());
    }

    @Test
    void displayPresetsDoNothingOnClick() {
        assertTrue(ComponentPreset.INFO.build("info", null, null).onPass().isEmpty());
        assertTrue(ComponentPreset.BACKGROUND.build("background", null, null).onPass().isEmpty());
    }

    @Test
    void slotCopyIsDeep() {
        GuiSlot slot = new GuiSlot("close");
        slot.onPass().add(ComponentPreset.CLOSE.build("close", null, null).onPass().getFirst());
        GuiSlot copy = slot.copy();
        assertEquals("close", copy.componentId);
        assertEquals(1, copy.onPass().size());
        assertNotSame(slot.onPass(), copy.onPass());
        copy.onPass().clear();
        assertEquals(1, slot.onPass().size());
    }
}
