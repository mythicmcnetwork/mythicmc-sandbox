package com.mythicmc.sandboxmc.build.selection;

import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.StorageVec;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public final class TwoCuboidSelection implements CuboidSelection {
    private static final Logger LOG = LoggerFactory.getLogger(TwoCuboidSelection.class);

    private final BuildPlayer player;

    private final Vec pos1;
    private final Vec pos2;

    private final DisplayCuboid selectCuboid;
    private SelectionMask mask;
    private com.mythicmc.sandboxmc.build.selection.rendering.MaskOutline outline;
    private Vec highlightedFace;
    private CreativeTool<?, ?> heldTool;

    public TwoCuboidSelection(BuildPlayer player, Vec pos1, Vec pos2, DisplayCuboid selectCuboid) {
        this.player = player;
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.selectCuboid = selectCuboid;

        if (selectCuboid == null) return;
        selectCuboid.withGlowColor(getHighlightColor());
        BoundingBox boundingBox = getBoundingBox(pos1, pos2);
        selectCuboid.withInterpolation(true).adjust(boundingBox);
    }

    public Vec getPos1() {
        return pos1;
    }

    public Vec getPos2() {
        return pos2;
    }

    public BoundingBox getCuboid() {
        BoundingBox boundingBox = BoundingBoxUtils.fromPoints(pos1, pos2);
        return boundingBox.expand(1, 1, 1).withOffset(boundingBox.relativeStart());
    }

    public SelectionMask mask() { return mask; }
    public boolean contains(net.minestom.server.coordinate.Point point) {
        if (mask != null) return mask.contains(point);
        Vec min = pos1.min(pos2), max = pos1.max(pos2);
        return point.blockX() >= min.blockX() && point.blockX() <= max.blockX()
                && point.blockY() >= min.blockY() && point.blockY() <= max.blockY()
                && point.blockZ() >= min.blockZ() && point.blockZ() <= max.blockZ();
    }
    public com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup restrict(com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup other) {
        return mask == null ? other : mask.intersect(other);
    }

    public interface SelectionHighlighter {
        Color getSelectionHighlightColor();

        SoundEvent getHighlightSound();

        @Nullable
        Vec raycastFaceToHighlight(BuildPlayer player, BoundingBox boundingBox);
    }

    @Override
    public void tick() {
        if (outline != null) { outline.tick(); return; }
        ItemStack inHand = player.getItemInMainHand();
        CreativeTool<?, ?> tool = player.getCreative().getToolsListener().get(inHand);

        Vec faceToHighlight = tool instanceof SelectionHighlighter highlight
                ? highlight.raycastFaceToHighlight(player, getCuboid())
                : null;
        boolean sameFace = Objects.equals(faceToHighlight, highlightedFace);
        boolean sameTool = tool instanceof SelectionHighlighter && Objects.equals(heldTool, tool);
        if (sameFace && sameTool) {
            return;
        }

        selectCuboid.withGlowColor(getHighlightColor());
        if (faceToHighlight == null) {
            soundCd();
        } else {
            SelectionHighlighter highlight = (SelectionHighlighter) tool;
            CardinalDirection face = CardinalDirection.fromVec(faceToHighlight);
            selectCuboid.editFaceEntities(face, meta -> meta.setGlowColorOverride(highlight.getSelectionHighlightColor().asRGB()));
            if (soundCd()) {
                player.playSound(highlight.getHighlightSound(), Pitch.base(1.6).addRand(0.08), 0.4);
            }
        }
        highlightedFace = faceToHighlight;
        heldTool = tool;
    }

    private boolean soundCd() {
        return !SelectionExpanderTool.HOVER_SOUND_COOLDOWN.get(player.getPlayer()).isOnCooldown();
    }

    @Override
    public void remove() {
        if (outline != null) outline.remove();
        if (selectCuboid != null) {
            selectCuboid.remove();
        }
    }

    public TwoCuboidSelection adjust(Vec pos1, Vec pos2) {
        if (mask != null) {
            Vec delta = pos1.sub(this.pos1);
            if (!delta.equals(pos2.sub(this.pos2))) throw new IllegalArgumentException("Irregular selections cannot be resized as boxes");
            TwoCuboidSelection next = spawnMasked(player, mask.translated(delta));
            remove();
            return next;
        }
        BoundingBox boundingBox = getBoundingBox(pos1, pos2);
        selectCuboid.adjust(boundingBox);
        return new TwoCuboidSelection(player, pos1, pos2, selectCuboid);
    }

    public NoCuboidSelection straightToNoSelection() {
        if (mask != null) { remove(); return new NoCuboidSelection(player); }
        return new NoCuboidSelection(player, selectCuboid);
    }

    public OneCuboidSelection backToOneSelection(Vec pos1) {
        if (mask != null) { remove(); return OneCuboidSelection.spawn(player, pos1); }
        return new OneCuboidSelection(player, pos1, selectCuboid);
    }

    public TwoCuboidSelection selectFirst(Vec pos1) {
        if (mask != null) { remove(); return spawn(player, pos1, pos2); }
        return adjust(pos1, pos2);
    }

    public TwoCuboidSelection selectSecond(Vec pos2) {
        if (mask != null) { remove(); return spawn(player, pos1, pos2); }
        return adjust(pos1, pos2);
    }

    public Color getHighlightColor() {
        return player.getCreativeStorage().getSelectionColors().getFullSelection();
    }

    @Override
    public SelectionCuboidStorage toStorage() {
        return new SelectionCuboidStorage(new StorageVec(pos1), new StorageVec(pos2), mask);
    }

    public static TwoCuboidSelection spawnMasked(BuildPlayer player, SelectionMask mask) {
        TwoCuboidSelection selection = new TwoCuboidSelection(player, mask.min(), mask.max(), null);
        selection.mask = mask;
        selection.outline = new com.mythicmc.sandboxmc.build.selection.rendering.MaskOutline(player, mask);
        selection.outline.tick();
        return selection;
    }

    public static TwoCuboidSelection spawn(BuildPlayer player, Vec pos1, Vec pos2) {
        BoundingBox boundingBox = getBoundingBox(pos1, pos2);
        DisplayCuboid cuboid = DisplayCuboid.spawn(player.getInstance(), boundingBox, player.getPlayer());
        return new TwoCuboidSelection(player, pos1, pos2, cuboid);
    }

    private static BoundingBox getBoundingBox(Vec pos1, Vec pos2) {
        Vec corner1 = pos1.min(pos2);
        Vec corner2 = pos1.max(pos2).add(1, 1, 1);
        Vec dimensions = corner2.sub(corner1);
        return new BoundingBox(dimensions.x(), dimensions.y(), dimensions.z(), corner1);
    }
}
