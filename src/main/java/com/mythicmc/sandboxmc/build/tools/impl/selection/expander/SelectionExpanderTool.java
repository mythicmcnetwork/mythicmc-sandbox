package com.mythicmc.sandboxmc.build.tools.impl.selection.expander;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.builtin.SelectionChange;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.build.support.CounterOfIdenticalEvents;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.PlayerTickCooldownMap;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.build.support.physics.Ray;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.commands.ExpanderItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.menu.SelectionExpanderMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class SelectionExpanderTool extends CreativeTool<SelectionExpanderTool.Settings, SelectionExpanderTool.Preferences> implements TwoCuboidSelection.SelectionHighlighter {
    public static Color GLOW_COLOR = new Color(65, 105, 225);
    public static final PlayerTickCooldownMap HOVER_SOUND_COOLDOWN = new PlayerTickCooldownMap(5);

    private final CounterOfIdenticalEvents counter = new CounterOfIdenticalEvents(3, TimeUnit.SECONDS);

    public SelectionExpanderTool() {
        super(CreativeToolType.SELECTION_EXPANDER, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    public Color getSelectionHighlightColor() {
        return GLOW_COLOR;
    }

    @Override
    public SoundEvent getHighlightSound() {
        return SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL;
    }

    @Override
    public Vec raycastFaceToHighlight(BuildPlayer player, BoundingBox boundingBox) {
        Preferences pref = getPlayerBound(player);
        boolean sneaking = player.isSneaking();

        Ray ray = player.getEyeRay();

        Vec face = sneaking && !pref.isOppositeOnSneak()
                ? Collisions.raycastBoxGetFaceNormalFar(ray, boundingBox)
                : Collisions.raycastBoxGetFaceNormal(ray, boundingBox);
        if (face == null) {
            return null;
        }

        if (sneaking && pref.isOppositeOnSneak()) {
            return face.mul(-1);
        }

        return face;
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        CuboidSelection selection = player.getSelection();
        if (!(selection instanceof TwoCuboidSelection completeSelection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        if (completeSelection.mask() != null) {
            player.sendMessage(MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.irregular-selection")));
            return;
        }
        CreativeInstance instance = player.getInstance();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        Settings settings = getItemBound(click.getItem());

        BoundingBox cuboid = completeSelection.getCuboid();
        Vec faceNormalVec = raycastFaceToHighlight(player, cuboid);
        if (faceNormalVec == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.selection.expander.selection-expander-tool.no-face.title"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.no-face.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 1.0);
            return;
        }
        CardinalDirection faceNormalDir = CardinalDirection.fromVec(faceNormalVec);

        Vec pos1 = completeSelection.getPos1();
        Vec pos2 = completeSelection.getPos2();
        CornersOrder order = new CornersOrder(new Corners(pos1, pos2));

        Vec min = pos1.min(pos2);
        Vec max = pos1.max(pos2);

        boolean expand = click.side() == ToolClickSide.RIGHT;
        if (player.isSneaking()) expand = !expand;

        Vec push = faceNormalVec.mul(expand ? 1 : -1).mul(settings.getDistance());

        if (faceNormalDir.positive()) {
            max = max.add(push);
        } else {
            min = min.add(push);
        }

        Vec diff = max.sub(min);
        if (diff.x() < 0 || diff.y() < 0 || diff.z() < 0) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.selection.expander.selection-expander-tool.too-small.title"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.too-small.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 1.4);
            return;
        }

        Corners adjusted = order.apply(min, max);
        if (instance.isOutOfBounds(adjusted.pos1) || instance.isOutOfBounds(adjusted.pos2)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        player.setSelection(completeSelection.adjust(adjusted.pos1, adjusted.pos2));

        HOVER_SOUND_COOLDOWN.get(player.getPlayer()).cooldown();

        SentMessage sentMsg;

        CardinalDirection pushDir = CardinalDirection.fromVec(push);
        if (expand) {
            int events = counter.count(player.getUuid(), "expand");
            Component msg = events == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.expand.one", "dir", pushDir.name()))
                    : MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.expand.many", "dir", pushDir.name(), "count", events));
            sentMsg = player.msg().send(MsgCat.TOOL, NamedTextColor.BLUE, Strings.text("build.tools.impl.selection.expander.selection-expander-tool.expand.title"), msg,
                    SoundEvent.BLOCK_SCULK_SENSOR_CLICKING, 1.4);
        } else {
            int events = counter.count(player.getUuid(), "reduce");
            Component msg = events == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.reduce.one", "dir", pushDir.name()))
                    : MiniText.mm(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.reduce.many", "dir", pushDir.name(), "count", events));
            sentMsg = player.msg().send(MsgCat.TOOL, NamedTextColor.AQUA, Strings.text("build.tools.impl.selection.expander.selection-expander-tool.reduce.title"), msg,
                    SoundEvent.BLOCK_SCULK_SENSOR_CLICKING, 1.96);
        }

        player.addToHistory(toolType, Strings.text("build.tools.impl.selection.expander.selection-expander-tool.history"), sentMsg, new SelectionChange(before, player));
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.selection.expander.selection-expander-tool.usage.contract")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.usage.contract-desc")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.selection.expander.selection-expander-tool.usage.expand")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.selection.expander.selection-expander-tool.usage.expand-desc")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(InputFmt.SNEAK + Strings.text("build.tools.impl.selection.expander.selection-expander-tool.usage.sneak")));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new SelectionExpanderMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new ExpanderItemCommand(this)
        );
    }

    private record Corners(Vec pos1, Vec pos2) {
    }

    private record CornersOrder(boolean x, boolean y, boolean z) {
        public CornersOrder(Corners corners) {
            this(
                    corners.pos1.x() < corners.pos2.x(),
                    corners.pos1.y() < corners.pos2.y(),
                    corners.pos1.z() < corners.pos2.z());
        }

        public Corners apply(Vec pos1, Vec pos2) {
            Vec min = pos1.min(pos2);
            Vec max = pos1.max(pos2);

            Vec corner1 = new Vec(
                    x ? min.x() : max.x(),
                    y ? min.y() : max.y(),
                    z ? min.z() : max.z());
            Vec corner2 = new Vec(
                    x ? max.x() : min.x(),
                    y ? max.y() : min.y(),
                    z ? max.z() : min.z());

            return new Corners(corner1, corner2);
        }
    }

    public static final class Settings {
        private int distance = 1;

        public int getDistance() {
            return distance;
        }

        public void setDistance(int distance) {
            this.distance = distance;
        }
    }

    public static final class Preferences {
        private boolean oppositeOnSneak = false;

        public boolean isOppositeOnSneak() {
            return oppositeOnSneak;
        }

        public void setOppositeOnSneak(boolean oppositeOnSneak) {
            this.oppositeOnSneak = oppositeOnSneak;
        }
    }
}
