package com.mythicmc.sandboxmc.build.tools.impl.selection.regular;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.builtin.SelectionChange;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.NoCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.OneCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.storage.playerdata.SelectionColors;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.coordinates.BoxCorner;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.build.support.physics.Ray;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.TickingTool;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.click.impl.BlockToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.commands.DeselectCommand;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.commands.PosCommand;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.commands.WandCommand;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class SelectionTool extends CreativeTool<SelectionTool.Settings, SelectionTool.Preferences> implements TickingTool {
    public SelectionTool() {
        super(CreativeToolType.SELECTION, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        if (click.side() == ToolClickSide.LEFT && handleClickCorner(player)) {
            return;
        } else if (click.side() == ToolClickSide.LEFT && click instanceof BlockToolClick blockClick) {
            handleClickBlock(player, blockClick.blockPosition().asVec().apply(Vec.Operator.FLOOR));
        } else if (click.side() == ToolClickSide.RIGHT) {
            handleRightClick(player);
        }
    }

    private void handleClickBlock(BuildPlayer player, Vec blockPos) {
        CreativeInstance instance = player.getInstance();
        Preferences playerData = getPlayerBound(player);

        CuboidSelection selection = player.getSelection();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();
        TextColor color1 = TextColor.color(selectionColors.getOneSelection().asRGB());
        TextColor color2 = TextColor.color(selectionColors.getFullSelection().asRGB());

        // Exhaustive over the sealed CuboidSelection so a new state breaks the build here.
        switch (selection) {
            case NoCuboidSelection noSelection -> {
                if (instance.isOutOfBounds(blockPos)) {
                    player.sendOutOfBoundsMessage();
                    return;
                }
                player.setSelection(noSelection.selectFirst(blockPos));

                SentMessage msg = player.msg().send(MsgCat.TOOL,
                        color1, Strings.text("build.tools.impl.selection.regular.selection-tool.select-subject"),
                        MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.pos1-at", "color", color1.asHexString(), "point", PointFmt.fmt10k(blockPos))),
                        SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1);
                player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"), msg, new SelectionChange(before, player));
            }
            case OneCuboidSelection oneSelection -> {
                if (instance.isOutOfBounds(blockPos)) {
                    player.sendOutOfBoundsMessage();
                    return;
                }
                player.setSelection(oneSelection.selectSecond(blockPos));

                SentMessage msg = player.msg().send(MsgCat.TOOL,
                        color2, Strings.text("build.tools.impl.selection.regular.selection-tool.select-subject"),
                        MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.pos2-at", "color", color2.asHexString(), "point", PointFmt.fmt10k(blockPos))),
                        SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1.5);
                player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"), msg, new SelectionChange(before, player));
            }
            case TwoCuboidSelection twoSelection -> {
                if (playerData.isAutoDeselect()) {
                    player.setSelection(twoSelection.straightToNoSelection());
                    player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"), MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.auto-deselected")),
                            new CoolSound(SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL), new SelectionChange(before, player));
                    handleClickBlock(player, blockPos);
                }
            }
        }
    }

    // returns true if cancel remaining execution
    private boolean handleClickCorner(BuildPlayer player) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            return false;
        }

        if (selection.mask() != null) return false;
        BoxCorner hoveredCorner = computeHoveredCorner(player);
        if (hoveredCorner == null) {
            return false;
        }

        SelectionCuboidStorage selectionBefore = player.getSelection().toStorage();

        BoundingBox renderedCuboid = selection.getCuboid();
        BoundingBox blocksCuboid = renderedCuboid.contract(1, 1, 1).withOffset(renderedCuboid.relativeStart());
        Vec hoveredPos = hoveredCorner.onBox(blocksCuboid);

        BoxCorner opposite = hoveredCorner.opposite();
        Vec pos1 = opposite.onBox(blocksCuboid);
        OneCuboidSelection selectionAfter = selection.backToOneSelection(pos1);
        player.setSelection(selectionAfter);

        TextColor textColor = TextColor.color(selectionAfter.getHighlightColor().asRGB());
        SentMessage msg = player.msg().send(MsgCat.TOOL,
                textColor, Strings.text("build.tools.impl.selection.regular.selection-tool.resizing-subject"),
                MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.corner-grabbed", "point", PointFmt.fmt10k(hoveredPos))),
                SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1.0);

        player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"), msg, new SelectionChange(selectionBefore, player));

        return true;
    }

    private void handleRightClick(BuildPlayer player) {
        deselect(player);
    }

    public void deselect(BuildPlayer player) {
        CuboidSelection selection = player.getSelection();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        if (selection instanceof OneCuboidSelection || selection instanceof TwoCuboidSelection) {
            player.sendMessage(MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.deselect")));
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 0.5, 1.0);

            selection.remove();
            player.setSelection(new NoCuboidSelection(player));

            player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.deselect")), new CoolSound(SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 0.5),
                    new SelectionChange(before, player));
        }
    }

    public void setPos1(BuildPlayer player) {
        Vec pos = player.getPosition().asVec().apply(Vec.Operator.FLOOR);

        CreativeInstance instance = player.getInstance();
        if (instance.isOutOfBounds(pos)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        CuboidSelection selection = player.getSelection();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();
        TextColor color1 = TextColor.color(selectionColors.getOneSelection().asRGB());

        player.setSelection(switch (selection) {
            case NoCuboidSelection noSelection -> noSelection.selectFirst(pos);
            case OneCuboidSelection oneSelection -> oneSelection.selectFirst(pos);
            case TwoCuboidSelection twoSelection -> twoSelection.selectFirst(pos);
        });

        SentMessage msg = player.msg().send(MsgCat.TOOL,
                color1, Strings.text("build.tools.impl.selection.regular.selection-tool.select-subject"),
                MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.pos1-on-you", "color", color1.asHexString(), "point", PointFmt.fmt10k(pos))),
                SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1);
        player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"), msg, new SelectionChange(before, player));

        updateCornerGrabs(player);
    }

    public void setPos2(BuildPlayer player) {
        Vec pos = player.getPosition().asVec().apply(Vec.Operator.FLOOR);

        CreativeInstance instance = player.getInstance();
        if (instance.isOutOfBounds(pos)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        CuboidSelection selection = player.getSelection();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();
        TextColor color1 = TextColor.color(selectionColors.getOneSelection().asRGB());
        TextColor color2 = TextColor.color(selectionColors.getFullSelection().asRGB());

        if (selection instanceof NoCuboidSelection noSelection) {
            Vec firstPos = player.getPosition().asVec().apply(Vec.Operator.FLOOR);
            player.setSelection(noSelection.selectFirst(firstPos));
            player.msg().send(MsgCat.TOOL,
                    color2, Strings.text("build.tools.impl.selection.regular.selection-tool.auto-select-subject"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.pos1-on-you", "color", color1.asHexString(), "point", PointFmt.fmt10k(pos))));
            selection = player.getSelection();
        }

        switch (selection) {
            case OneCuboidSelection oneSelection -> player.setSelection(oneSelection.selectSecond(pos));
            case TwoCuboidSelection twoSelection -> player.setSelection(twoSelection.selectSecond(pos));
            // Unreachable: the auto-select above promotes No selection to One.
            case NoCuboidSelection _ -> { }
        }

        SentMessage msg = player.msg().send(MsgCat.TOOL,
                color2, Strings.text("build.tools.impl.selection.regular.selection-tool.select-subject"),
                MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.pos2-on-you", "color", color2.asHexString(), "point", PointFmt.fmt10k(pos))),
                SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1.5);
        player.addToHistory(toolType, Strings.text("build.tools.impl.selection.regular.selection-tool.history"), msg, new SelectionChange(before, player));

        updateCornerGrabs(player);
    }

    @Override
    public void tickHolding(BuildPlayer player, ItemStack inHand) {
        player.getSelection().tick();
        updateCornerGrabs(player);
    }

    @Override
    public void tickWithoutHolding(BuildPlayer player) {
        player.getSelection().tick();
        updateCornerGrabs(player);
    }

    private static final String CORNER_GRAB_KEY = "tool:selection";

    // Sole owner of the corner-grab preview lifecycle, once per tick. Tools tick in ServerTickMonitorEvent while
    // entities tick in a separate phase, so a self-removing preview blinked forever. It stays alive over a
    // finished box, is hidden (not respawned) when no corner is aimed at, and despawns on put-away or when
    // the selection stops being a two-corner box.
    private void updateCornerGrabs(BuildPlayer player) {
        CuboidSelection selection = player.getSelection();
        if (!player.isHoldingTool(CreativeToolType.SELECTION) || !(selection instanceof TwoCuboidSelection sel)) {
            player.despawnAttached(CORNER_GRAB_KEY);
            return;
        }

        BoundingBox cuboid = sel.getCuboid();
        BoxCorner corner = computeHoveredCorner(player);
        Vec spawnPos = corner != null ? corner.onBox(cuboid) : cuboid.relativeStart();

        player.attachIfAbsent(CORNER_GRAB_KEY, () -> {
            CornerGrabPreview cornerGrab = new CornerGrabPreview(player, cuboid);
            cornerGrab.setInstance(player.getInstance(), spawnPos);
            return cornerGrab;
        });

        if (player.getAttached(CORNER_GRAB_KEY) instanceof CornerGrabPreview preview) {
            if (corner == null) {
                preview.hide();
            } else {
                preview.showAt(corner.onBox(cuboid));
            }
        }
    }

    @Nullable
    public BoxCorner computeHoveredCorner(BuildPlayer player) {
        CuboidSelection selection = player.getSelection();
        if (!(selection instanceof TwoCuboidSelection sel)) {
            return null;
        }

        if (sel.mask() != null) return null;
        Preferences playerBound = getPlayerBound(player);
        if (!playerBound.isUsingResizeAnchors()) {
            return null;
        }

        Ray ray = player.getEyeRay();
        BoundingBox cuboid = sel.getCuboid();

        double volume = BoundingBoxUtils.blocksVolume(cuboid);
        double radius = Math.cbrt(volume) * 0.25;

        return Arrays.stream(BoxCorner.VALUES).map(corner -> {
                    Vec point = corner.onBox(cuboid);
                    Point collision = Collisions.raycastSphereGetPoint(ray, point, radius);
                    return new CornerAndPoint(corner, collision);
                }).filter(cp -> cp.collision != null)
                .min(Comparator.comparingDouble(cp -> cp.collision.distanceSquared(ray.origin())))
                .map(cp -> cp.corner).orElse(null);
    }

    private record CornerAndPoint(BoxCorner corner, @Nullable Point collision) {}

    @Override
    public boolean usesQSnipe(BuildPlayer player) {
        return true;
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new PosCommand(this, "pos1", true),
                new PosCommand(this, "pos2", false),
                new DeselectCommand(this),
                new WandCommand(this)
        );
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new SelectionToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.usage.left-click")));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.selection.regular.selection-tool.usage.right-click")));
    }

    public static final class Settings {
    }

    public static final class Preferences {
        private boolean autoDeselect;
        private boolean usingResizeAnchors = true;

        public boolean isAutoDeselect() {
            return autoDeselect;
        }

        public void setAutoDeselect(boolean autoDeselect) {
            this.autoDeselect = autoDeselect;
        }

        public boolean isUsingResizeAnchors() {
            return usingResizeAnchors;
        }

        public void setUsingResizeAnchors(boolean usingResizeAnchors) {
            this.usingResizeAnchors = usingResizeAnchors;
        }
    }
}
