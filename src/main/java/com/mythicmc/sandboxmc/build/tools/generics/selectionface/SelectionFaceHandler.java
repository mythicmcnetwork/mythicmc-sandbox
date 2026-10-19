package com.mythicmc.sandboxmc.build.tools.generics.selectionface;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;


public class SelectionFaceHandler<ItemBound, Tool extends CreativeTool<ItemBound, ?> & SelectionFaceTool<ItemBound>> {
    private final Tool tool;

    public SelectionFaceHandler(Tool tool) {
        this.tool = tool;
    }

    public void handleUse(BuildPlayer player, ToolClick click) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        BoundingBox originCuboid = selection.getCuboid();

        Vec faceNormalVec = Collisions.raycastBoxGetFaceNormal(player.getEyeRay(), originCuboid);
        if (faceNormalVec == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.generics.selectionface.selection-face-handler.click.title"),
                    MiniText.mm(Strings.text("build.tools.generics.selectionface.selection-face-handler.click.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 0.8);
            return;
        }

        CardinalDirection faceNormalDir = CardinalDirection.fromVec(faceNormalVec);
        ItemBound settings = tool.getItemBound(click.getItem());

        tool.handleClickFace(player, click, settings, selection, faceNormalDir);
    }
}
