package com.mythicmc.sandboxmc.build.tools.impl.selection.pusher;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.builtin.SelectionChange;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.build.support.CounterOfIdenticalEvents;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.commands.PushItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.commands.PushOrPullCommand;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.menu.SelectionPusherMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class SelectionPusherTool extends CreativeTool<SelectionPusherTool.Settings, SelectionPusherTool.Preferences> implements TwoCuboidSelection.SelectionHighlighter {
    private final CounterOfIdenticalEvents counter = new CounterOfIdenticalEvents(3, TimeUnit.SECONDS);

    public SelectionPusherTool() {
        super(CreativeToolType.SELECTION_PUSHER, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    public Color getSelectionHighlightColor() {
        return new Color(255, 189, 27);
    }

    @Override
    public SoundEvent getHighlightSound() {
        return SoundEvent.BLOCK_NOTE_BLOCK_XYLOPHONE;
    }

    @Override
    public @Nullable Vec raycastFaceToHighlight(BuildPlayer player, BoundingBox boundingBox) {
        return Collisions.raycastBoxGetFaceNormal(player.getEyeRay(), boundingBox);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        CuboidSelection selection = player.getSelection();
        if (!(selection instanceof TwoCuboidSelection completeSelection)) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-selection.title"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-selection.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 0.8);
            return;
        }

        BoundingBox cuboid = completeSelection.getCuboid();
        Vec faceNormalVec = raycastFaceToHighlight(player, cuboid);
        if (faceNormalVec == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-face.title"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-face.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 0.8);
            return;
        }

        CardinalDirection faceNormalDir = CardinalDirection.fromVec(faceNormalVec);

        boolean pushing = click.side() == ToolClickSide.LEFT;
        int distance = getItemBound(click.getItem()).blocks;
        Vec push = faceNormalDir.vec().mul(-distance);
        CardinalDirection pushDir = CardinalDirection.fromVec(push);

        pushSelection(player, pushDir, distance, pushing);
    }

    public void pushSelection(BuildPlayer player, CardinalDirection pushDir, int distance, boolean pushing) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-selection.title"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-selection.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 0.8);
            return;
        }

        CreativeInstance instance = player.getInstance();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        Vec oldPos1 = selection.getPos1();
        Vec oldPos2 = selection.getPos2();

        Vec push = pushDir.mul(distance).mul(pushing ? 1 : -1);

        Vec newPos1 = oldPos1.add(push);
        Vec newPos2 = oldPos2.add(push);

        if (instance.isOutOfBounds(newPos1) || instance.isOutOfBounds(newPos2)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        player.setSelection(selection.adjust(newPos1, newPos2));

        SelectionExpanderTool.HOVER_SOUND_COOLDOWN.get(player.getPlayer()).cooldown();

        int events = counter.count(player.getUuid(), new MoveEvent(pushing, distance));
        Component msg;
        if (distance == 1) {
            msg = events == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.moved.one", "dir", pushDir.name()))
                    : MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.moved.many", "dir", pushDir.name(), "count", events));
        } else {
            msg = events == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.moved-distance.one", "distance", distance, "dir", pushDir.name()))
                    : MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.moved-distance.many", "distance", distance, "dir", pushDir.name(), "count", events));
        }

        SentMessage sentMsg;
        if (pushing) {
            sentMsg = player.msg().send(MsgCat.TOOL,
                    NamedTextColor.GOLD, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.push-title"), msg,
                    SoundEvent.BLOCK_SCULK_CHARGE, Pitch.base(1.4).addRand(0.06));
        } else {
            sentMsg = player.msg().send(MsgCat.TOOL,
                    NamedTextColor.YELLOW, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.pull-title"), msg,
                    SoundEvent.BLOCK_SCULK_CHARGE, Pitch.base(1.94).addRand(0.06));
        }

        player.addToHistory(toolType, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.history"), sentMsg, new SelectionChange(before, player));
    }

    public void moveSelection(BuildPlayer player, Point offset) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-selection.title"),
                    MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.no-selection.body")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 0.8);
            return;
        }

        Vec offsetVec = offset.asVec().apply(Vec.Operator.FLOOR);
        CreativeInstance instance = player.getInstance();
        SelectionCuboidStorage before = player.getSelection().toStorage();

        Vec newPos1 = selection.getPos1().add(offset);
        Vec newPos2 = selection.getPos2().add(offset);

        if (instance.isOutOfBounds(newPos1) || instance.isOutOfBounds(newPos2)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        player.setSelection(selection.adjust(newPos1, newPos2));

        SentMessage sentMsg = player.msg().send(MsgCat.TOOL,
                NamedTextColor.GOLD, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.push-title"),
                MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.moved-by", "offset", PointFmt.fmtVec(offsetVec))),
                SoundEvent.BLOCK_SCULK_CHARGE, Pitch.rng(0.6, 0.2));
        player.addToHistory(toolType, Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.history"), sentMsg, new SelectionChange(before, player));
    }

    private record MoveEvent(boolean pushing, int distance) {}

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new SelectionPusherMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new PushOrPullCommand(this, "push", true, "/shift"),
                new PushOrPullCommand(this, "pull", false),
                new PushItemCommand(this)
        );
    }

    @Override
    public Component renderName(Settings settings) {
        if (settings.blocks == 1) {
            return super.renderName(settings);
        } else {
            return MiniText.mm(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.render-name", "count", settings.blocks));
        }
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.usage.push")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.usage.push-desc")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.usage.pull")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.selection.pusher.selection-pusher-tool.usage.pull-desc")));
    }

    public static final class Settings {
        public int blocks = 1;
    }

    public static final class Preferences {
    }
}
