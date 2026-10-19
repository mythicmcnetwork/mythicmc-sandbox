package com.mythicmc.sandboxmc.build.tools.impl.waypoint;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.tools.WaypointsCommand;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointColor;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointsStorage;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.changes.AddWaypointChange;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.build.support.physics.Ray;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

import static com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointsTool.Preferences;
import static com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointsTool.Settings;

public class WaypointsTool extends CreativeTool<Settings, Preferences> {
    private static final int WAYPOINTS_LIMIT = 24;

    public WaypointsTool() {
        super(CreativeToolType.WAYPOINTS, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        if (player.isSneaking()) {
            handleSneakClick(player);
        } else if (click.side() == ToolClickSide.LEFT) {
            handleLeftClick(player);
        } else {
            handleRightClick(player);
        }
    }

    private void handleLeftClick(BuildPlayer player) {
        List<WaypointEntity> entities = getWaypointEntities(player.getInstance());
        WaypointEntity clickedWaypointEntity = Collisions.raycastThings(player.getEyeRay(), entities, WaypointEntity::getBoundingBoxForTool);
        if (clickedWaypointEntity == null) {
            return;
        }

        player.playSound(SoundEvent.BLOCK_BEACON_AMBIENT, Pitch.base(1.85).addRand(0.15));

        WaypointStorage clickedWaypoint = clickedWaypointEntity.getStorage();
        clickedWaypoint.openMenu(player);
    }

    private void handleRightClick(BuildPlayer player) {
        CreativeInstance instance = player.getInstance();
        CreativeWorldStorage worldStorage = instance.getWorldStorage();
        WaypointsStorage waypoints = worldStorage.getWaypoints();
        if (waypoints.size() + 1 > WAYPOINTS_LIMIT) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.title.too-much"),
                    MiniText.mm(Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.too-much", "limit", WAYPOINTS_LIMIT)));
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 0.8);
            return;
        }

        Pos position = player.getPosition();
        if (instance.isOutOfBounds(position)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        WaypointColorAndName colorAndName = pickColorAndName(worldStorage);

        WaypointStorage waypointStorage = new WaypointStorage(position, player)
                .withColor(colorAndName.color)
                .withName(colorAndName.name);
        waypoints.add(waypointStorage);
        WaypointEntity.spawn(instance, waypointStorage);

        SentMessage sendMsg = player.broadcast().send(MsgCat.TOOL,
                colorAndName.color().getTextColor(), Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.title.added"),
                MiniText.mm(Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.added",
                        "pos", PointFmt.fmt10k(position), "yaw", NumberFmt.NO_DECIMAL.format(position.yaw()))),
                SoundEvent.BLOCK_BEACON_POWER_SELECT, Pitch.base(1.62).addRand(0.3));

        ItemStack inHand = player.getItemInMainHand();
        player.setItemInMainHand(renderItem(getItemBound(inHand), getPlayerBound(player)));

        Component historyText = MiniText.mm(Strings.text("build.tools.impl.waypoint.waypoints-tool.history.description", "pos", PointFmt.fmt10k(position)));
        String hexColor = colorAndName.color.getTextColor().asHexString();
        player.addToHistory(toolType, ("<" + String.valueOf(hexColor) + ">" + Strings.text("build.tools.impl.waypoint.waypoints-tool.history.title")), historyText, sendMsg.sound(), new AddWaypointChange(waypointStorage));
    }

    private void handleSneakClick(BuildPlayer player) {
        CreativeInstance instance = player.getInstance();
        CreativeWorldStorage worldStorage = instance.getWorldStorage();
        List<WaypointStorage> waypoints = worldStorage.getWaypoints().getList();
        if (waypoints.isEmpty()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.title.none"),
                    MiniText.mm(Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.none")));
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 0.8);
            return;
        }

        Ray ray = player.getEyeRay();
        WaypointStorage waypoint = waypoints.stream().min(Comparator.comparingDouble(wp -> {
            Pos position = wp.getPosition();
            Point pointOnRay = Collisions.pointOnRay(ray, position);
            return pointOnRay.distanceSquared(position);
        })).orElse(waypoints.getFirst());

        Pos waypointPos = waypoint.getPosition();

        Pos eyePos = player.getEyePosition();
        Vec toWaypoint = waypointPos.sub(eyePos).asVec().normalize();
        Vec dir = eyePos.direction();
        if (dir.dot(toWaypoint) < 0.2) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.title.no-direction"),
                    MiniText.mm(Strings.text("build.tools.impl.waypoint.waypoints-tool.msg.no-direction")));
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 0.8);
            return;
        }

        waypoint.teleport(player);
    }

    @Override
    public @Nullable ItemStack renderOverride(Settings settings, Preferences preferences) {
        WaypointColor color = RandUtil.getRandom(WaypointColor.LIST);
        Material material = color.getMaterial();
        return toolBuilder(settings, material).lore(getItemLore(settings, preferences)).build();
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(String.valueOf(InputFmt.LEFT_CLICK_GREEN) + Strings.text("build.tools.impl.waypoint.waypoints-tool.usage.interact.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.waypoint.waypoints-tool.usage.interact.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(String.valueOf(InputFmt.RIGHT_CLICK_GREEN) + Strings.text("build.tools.impl.waypoint.waypoints-tool.usage.new.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.waypoint.waypoints-tool.usage.new.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(String.valueOf(InputFmt.SNEAK_CLICK_GREEN) + Strings.text("build.tools.impl.waypoint.waypoints-tool.usage.teleport.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.waypoint.waypoints-tool.usage.teleport.description")));
    }

    public List<WaypointEntity> getWaypointEntities(CreativeInstance instance) {
        CreativeWorldStorage storage = instance.getWorldStorage();
        return storage.getWaypoints().getList().stream()
                .map(waypointStorage -> (WaypointEntity) instance.getEntityByUuid(waypointStorage.getUuid()))
                .filter(Objects::nonNull).toList();
    }

    private WaypointColorAndName pickColorAndName(CreativeWorldStorage storage) {
        Collection<WaypointStorage> waypoints = storage.getWaypoints().getList();

        Map<WaypointColor, Integer> colorOccurrences = new HashMap<>();
        waypoints.forEach(waypoint -> colorOccurrences.compute(waypoint.getColor(), (_, prev) -> prev == null ? 1 : prev + 1));

        Set<WaypointColor> existingColors = waypoints.stream().map(WaypointStorage::getColor).collect(Collectors.toSet());
        Set<WaypointColor> availableColors = new HashSet<>(WaypointColor.SET);
        availableColors.removeAll(existingColors);
        if (availableColors.isEmpty()) {
            availableColors = WaypointColor.SET;
        }

        List<WaypointColor> possibleColors = new ArrayList<>(availableColors);
        WaypointColor color = RandUtil.getRandom(possibleColors);

        int countWithColor = colorOccurrences.getOrDefault(color, 0);
        String name = countWithColor == 0 ? color.getName() : (String.valueOf(color.getName()) + " #" + String.valueOf(countWithColor + 1));

        return new WaypointColorAndName(color, name);
    }

    record WaypointColorAndName(WaypointColor color, String name) {}



    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        WaypointsCommand.openWaypointsMenu(player);
    }

    public static class Settings {

    }

    public static class Preferences {
        private boolean alwaysShowingWaypoints = false;

        public boolean isAlwaysShowingWaypoints() {
            return alwaysShowingWaypoints;
        }

        public void setAlwaysShowingWaypoints(boolean alwaysShowingWaypoints) {
            this.alwaysShowingWaypoints = alwaysShowingWaypoints;
        }
    }
}
