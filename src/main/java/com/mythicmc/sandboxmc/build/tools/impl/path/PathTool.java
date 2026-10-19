package com.mythicmc.sandboxmc.build.tools.impl.path;

import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.support.StorageVec;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.TickingTool;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolJobs;
import com.mythicmc.sandboxmc.build.tools.impl.path.commands.PathItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.path.menu.PathToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.path.work.PathGen;
import com.mythicmc.sandboxmc.build.tools.impl.path.work.PathWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.plot.PlotContext;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PathTool extends CreativeTool<PathTool.Settings, PathTool.Preferences> implements TickingTool {
    public static final TextColor COLOR = TextColor.color(0xE0, 0x8A, 0x4B);
    public static final String ICON = "➿";

    private static final String PREVIEW_KEY = "tool:path";

    public PathTool() {
        super(CreativeToolType.PATH, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        ItemRef itemRef = ItemRef.mainHand(player);
        Settings settings = getItemBound(itemRef);

        if (click.isRightClick()) {
            handleRightClick(player, itemRef, settings);
            return;
        }

        if (player.isSneaking()) {
            undoLastPoint(player, itemRef, settings);
            return;
        }

        addPoint(player, itemRef, settings, click);
    }

    private void addPoint(BuildPlayer player, ItemRef itemRef, Settings settings, ToolClick click) {
        List<StorageVec> points = settings.getPoints();

        if (points.size() >= PathGen.MAX_POINTS) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.path.path-tool.bzzt-title"),
                    MiniText.mm(Strings.text("build.tools.impl.path.path-tool.max-points", "max", PathGen.MAX_POINTS)));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, Pitch.base(0.7));
            return;
        }

        Point target = ToolJobs.target(player, click);
        CreativeInstance instance = player.getInstance();
        if (instance.isOutOfBoundsBlock(target)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        Vec picked = target.asVec().apply(Vec.Operator.FLOOR);

        if (!points.isEmpty() && points.getLast().toVec().equals(picked)) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.path.path-tool.bzzt-title"), MiniText.mm(Strings.text("build.tools.impl.path.path-tool.duplicate-point")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, Pitch.base(0.7));
            return;
        }

        editItemBound(player, itemRef, s -> s.getPoints().add(new StorageVec(picked)));

        int number = points.size() + 1;
        double pitch = Math.min(2.0, 1.0 + number * 0.05);
        player.msg().send(MsgCat.TOOL, COLOR, Strings.text("build.tools.impl.path.path-tool.msg-title"),
                MiniText.mm(Strings.text("build.tools.impl.path.path-tool.point-added.description",
                        "color", COLOR.asHexString(), "number", number, "point", PointFmt.fmt10k(picked))
                        + (number >= 2 ? " " + InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.path.path-tool.point-added.build-hint") : "")),
                SoundEvent.BLOCK_COPPER_PLACE, pitch);
    }

    private void undoLastPoint(BuildPlayer player, ItemRef itemRef, Settings settings) {
        List<StorageVec> points = settings.getPoints();
        if (points.isEmpty()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.path.path-tool.poof-title"), MiniText.mm(Strings.text("build.tools.impl.path.path-tool.no-points-to-drop")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, Pitch.base(0.7));
            return;
        }

        int dropped = points.size();
        editItemBound(player, itemRef, s -> s.getPoints().removeLast());

        if (dropped == 1) {
            player.despawnAttached(PREVIEW_KEY);
        }

        player.msg().send(MsgCat.TOOL, COLOR, Strings.text("build.tools.impl.path.path-tool.msg-title"),
                MiniText.mm(Strings.text("build.tools.impl.path.path-tool.point-dropped", "color", COLOR.asHexString(), "number", dropped)),
                SoundEvent.BLOCK_COPPER_BREAK, 0.8);
    }

    private void handleRightClick(BuildPlayer player, ItemRef itemRef, Settings settings) {
        List<StorageVec> points = settings.getPoints();

        if (points.isEmpty()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.path.path-tool.poof-title"), MiniText.mm(Strings.text("build.tools.impl.path.path-tool.no-points")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, Pitch.base(0.7));
            return;
        }

        if (points.size() == 1) {
            clearPoints(player, itemRef);
            player.msg().send(MsgCat.TOOL, COLOR, Strings.text("build.tools.impl.path.path-tool.msg-title"),
                    MiniText.mm(Strings.text("build.tools.impl.path.path-tool.cleared")),
                    SoundEvent.BLOCK_COPPER_BREAK, 0.8);
            return;
        }

        buildPath(player, itemRef, settings);
    }

    private void buildPath(BuildPlayer player, ItemRef itemRef, Settings settings) {
        CreativeInstance instance = player.getInstance();

        PathGen pathGen = new PathGen(settings.pointsAsPoints(), player.computeMaskLookup(), settings.getPattern(),
                settings.getWidth(), settings.getHeight());

        BlocksJob job = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.path.path-tool.job-title"), toolType, player, new PathWork(instance, pathGen));
        if (job == null) {
            return;
        }

        ChangeMeta changeMeta = createChangeMeta(settings, pathGen);
        player.getHistory().add(OngoingChange.fromJob(job, changeMeta));
        BuildAudit.edit(player, changeMeta);

        clearPoints(player, itemRef);

        job.future().thenAccept(report -> {
            if (report.cancelled()) return;

            announce(player, report.change(), settings);

            if (report.hadOutOfBounds()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.path.path-tool.out-of-bounds-title"), MiniText.mm(Strings.text("build.tools.impl.path.path-tool.out-of-bounds-message")));
            }
        });
    }

    private ChangeMeta createChangeMeta(Settings settings, PathGen pathGen) {
        int length = (int) Math.round(pathGen.totalLength()) + 1;
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.path.path-tool.change-title", "color", COLOR.asHexString()),
                MiniText.mm(Strings.text("build.tools.impl.path.path-tool.change-description",
                        "width", settings.getWidth(), "length", length, "turns", pathGen.segmentCount())),
                SoundEvent.BLOCK_COPPER_PLACE, 1.2);
    }

    private void announce(BuildPlayer player, Change change, Settings settings) {
        int modified = change instanceof ApplyVolumeChange volumeChange ? volumeChange.getAfter().count() : 0;
        String modifiedFmt = NumberFmt.NO_DECIMAL.format(modified);

        player.broadcast().send(MsgCat.TOOL, COLOR, Strings.text("build.tools.impl.path.path-tool.done-title"),
                MiniText.mm(modified == 1
                        ? Strings.text("build.tools.impl.path.path-tool.done.one", "width", settings.getWidth(), "count", modifiedFmt)
                        : Strings.text("build.tools.impl.path.path-tool.done.many", "width", settings.getWidth(), "count", modifiedFmt)));
        player.playSound(SoundEvent.BLOCK_COPPER_PLACE, Pitch.rng(1.2, 0.1));
    }

    private void clearPoints(BuildPlayer player, ItemRef itemRef) {
        editItemBound(player, itemRef, s -> s.getPoints().clear());
        player.despawnAttached(PREVIEW_KEY);
    }

    @Override
    public void tickHolding(BuildPlayer player, ItemStack inHand) {
        updatePreview(player, getItemBound(inHand));
    }

    @Override
    public void tickWithoutHolding(BuildPlayer player) {
        player.despawnAttached(PREVIEW_KEY);
    }

    private void updatePreview(BuildPlayer player, Settings settings) {
        List<Point> points = settings.pointsAsPoints();
        if (points.isEmpty()) {
            player.despawnAttached(PREVIEW_KEY);
            return;
        }

        PlotContext context = Plots.context(player.getPlayer());
        player.attachIfAbsent(PREVIEW_KEY, () -> {
            PathPreview preview = new PathPreview(player);
            preview.spawnInto(context, points.getFirst().add(0.5, 0.5, 0.5).asPos());
            return preview;
        });

        if (player.getAttached(PREVIEW_KEY) instanceof PathPreview preview) {
            preview.update(context, points);
        }
    }

    @Override
    public @Nullable ToolSidebar<Settings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + CreativeToolType.PATH.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.path.path-tool.sidebar.width", "width", settings.getWidth())));
            lore.add(MiniText.mm(settings.getHeight() == 0
                    ? Strings.text("build.tools.impl.path.path-tool.sidebar.height.flat")
                    : Strings.text("build.tools.impl.path.path-tool.sidebar.height.value", "height", settings.getHeight())));

            List<Point> points = settings.pointsAsPoints();
            if (points.isEmpty()) {
                lore.add(MiniText.mm(Strings.text("build.tools.impl.path.path-tool.sidebar.points.none")));
            } else {
                lore.add(MiniText.mm(Strings.text("build.tools.impl.path.path-tool.sidebar.points.count", "count", points.size(), "max", PathGen.MAX_POINTS)));
                if (points.size() >= 2) {
                    int length = (int) Math.round(PathGen.totalLength(points)) + 1;
                    lore.add(MiniText.mm(Strings.text("build.tools.impl.path.path-tool.sidebar.length", "length", length)));
                }
            }

            return lore;
        };
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.path.path-tool.usage.add.label")));
        lore.add(MiniText.mm(InputFmt.SNEAK_LCLICK_GREEN + Strings.text("build.tools.impl.path.path-tool.usage.drop.label")));
        lore.add(MiniText.mm(InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.path.path-tool.usage.build.label")));
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.path.path-tool.usage.description", "max", PathGen.MAX_POINTS)));
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new PathItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new PathToolMenu(this, itemRef).display(player.getPlayer());
    }

    public static final class Settings implements ItemBoundPattern {
        public static final int DEFAULT_WIDTH = 3;
        public static final int DEFAULT_HEIGHT = 0;

        private CreativePattern pattern = defaultPattern();
        private int width = DEFAULT_WIDTH;
        private int height = DEFAULT_HEIGHT;

        private @Nullable List<StorageVec> points;

        @Override
        public CreativePattern getPattern() {
            return pattern;
        }

        @Override
        public void setPattern(CreativePattern pattern) {
            this.pattern = pattern == null ? defaultPattern() : pattern;
        }

        public int getWidth() {
            return width;
        }

        public void setWidth(int width) {
            this.width = width;
        }

        public int getHeight() {
            return height;
        }

        public void setHeight(int height) {
            this.height = height;
        }

        // Gson leaves the field null for tool items written before points existed.
        public List<StorageVec> getPoints() {
            if (points == null) {
                points = new ArrayList<>();
            }
            return points;
        }

        public List<Point> pointsAsPoints() {
            return getPoints().stream().map(vec -> (Point) vec.toVec()).toList();
        }
    }

    public static final class Preferences {
    }

    private static CreativePattern defaultPattern() {
        return new SingleBlockPattern(Block.DIRT_PATH);
    }
}
