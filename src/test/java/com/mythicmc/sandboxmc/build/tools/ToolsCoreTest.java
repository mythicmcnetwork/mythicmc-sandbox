package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.build.tools.generics.NotImplementedTool;
import com.mythicmc.sandboxmc.build.tools.impl.blend.BlendTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;
import com.mythicmc.sandboxmc.build.tools.impl.layer.LayerTool;
import com.mythicmc.sandboxmc.build.tools.impl.laser.LaserTool;
import com.mythicmc.sandboxmc.build.tools.impl.move.MoveTool;
import com.mythicmc.sandboxmc.build.tools.impl.replace.ReplaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.SelectionPusherTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeTool;
import com.mythicmc.sandboxmc.build.tools.impl.stack.StackTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.CylinderTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.PyramidTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.SphereTool;
import com.mythicmc.sandboxmc.build.tools.security.ToolSignature;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolsCoreTest {
    @BeforeAll
    static void init() {
        MinecraftServer.init();
    }

    @Test
    void toolItemsCarryTypeAndSignature() {
        NotImplementedTool tool = new NotImplementedTool(CreativeToolType.FILL);

        ItemStack item = tool.renderItem(null, (Void) null);

        assertEquals("fill", item.getTag(CreativeTool.TOOL_TYPE_TAG));
        assertTrue(ToolSignature.isValid(item).isValid());
    }

    @Test
    void magicSelectionIsRegisteredAndSigned() {
        // Preview work on Sandbox (always on for Build), so build it directly rather than through the gate.
        assertEquals(com.mythicmc.sandboxmc.util.Preview.enabled(), CreativeToolType.MAGIC_SELECTION.canInstantiate());
        var tool = new com.mythicmc.sandboxmc.build.tools.impl.selection.magic.MagicSelectionTool();
        var item = tool.renderItem(tool.createDefaultItemBound(), tool.createDefaultPlayerBound());
        assertEquals("magicselect", item.getTag(CreativeTool.TOOL_TYPE_TAG));
        assertTrue(ToolSignature.isValid(item).isValid());
        // Rule based only: the item carries no selection method or other settings.
        assertNull(item.getTag(CreativeTool.TOOL_DATA));
        assertNull(tool.getItemBound(item));
        assertEquals("magicselect", tool.createCommands().getFirst().getName());
        assertEquals(CreativeToolCategory.SELECTION, tool.getType().getCategory());
    }

    @Test
    void selectionToolInstantiatesRealTool() {
        assertTrue(CreativeToolType.SELECTION.instantiate() instanceof SelectionTool);
    }

    @Test
    void spikeToolInstantiatesRealTool() {
        assertTrue(CreativeToolType.SPIKE.instantiate() instanceof SpikeTool);
    }

    @Test
    void fillToolInstantiatesRealTool() {
        assertTrue(CreativeToolType.FILL.instantiate() instanceof FillTool);
    }

    @Test
    void replaceToolInstantiatesRealTool() {
        assertTrue(CreativeToolType.REPLACE.instantiate() instanceof ReplaceTool);
    }

    @Test
    void copyPasteToolInstantiatesRealTool() {
        assertTrue(CreativeToolType.COPY_PASTE.instantiate() instanceof CopyPasteTool);
    }

    @Test
    void moveToolInstantiatesRealTool() {
        assertTrue(CreativeToolType.MOVE.instantiate() instanceof MoveTool);
    }

    @Test
    void selectionAdjustmentToolsInstantiateRealTools() {
        assertTrue(CreativeToolType.SELECTION_PUSHER.instantiate() instanceof SelectionPusherTool);
        assertTrue(CreativeToolType.SELECTION_EXPANDER.instantiate() instanceof SelectionExpanderTool);
    }

    @Test
    void stackAndLayerToolsInstantiateRealTools() {
        assertTrue(CreativeToolType.STACK.instantiate() instanceof StackTool);
        assertTrue(CreativeToolType.LAYER.instantiate() instanceof LayerTool);
    }

    @Test
    void shapeToolsInstantiateRealTools() {
        assertTrue(CreativeToolType.CUBE.instantiate() instanceof CubeTool);
        assertTrue(CreativeToolType.CYLINDER.instantiate() instanceof CylinderTool);
        assertTrue(CreativeToolType.PYRAMID.instantiate() instanceof PyramidTool);
        assertTrue(CreativeToolType.SPHERE.instantiate() instanceof SphereTool);
        assertTrue(CreativeToolType.WALLS.instantiate() instanceof com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsTool);
        assertTrue(CreativeToolType.DOME.instantiate() instanceof com.mythicmc.sandboxmc.build.tools.impl.shape.dome.DomeTool);
        assertTrue(CreativeToolType.DISC.instantiate() instanceof com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscTool);
        assertTrue(CreativeToolType.DIAMOND.instantiate() instanceof com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondTool);
        assertTrue(CreativeToolType.TORUS.instantiate() instanceof com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusTool);
        assertTrue(CreativeToolType.HELIX.instantiate() instanceof com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixTool);
    }

    @Test
    void terrainAndLaserToolsInstantiateRealTools() {
        assertTrue(CreativeToolType.BLEND.instantiate() instanceof BlendTool);
        assertTrue(CreativeToolType.EROSION.instantiate() instanceof ErosionTool);
        assertTrue(CreativeToolType.LASER.instantiate() instanceof LaserTool);
    }
}
