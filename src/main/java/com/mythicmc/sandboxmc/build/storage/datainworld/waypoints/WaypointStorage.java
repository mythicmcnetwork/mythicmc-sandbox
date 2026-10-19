package com.mythicmc.sandboxmc.build.storage.datainworld.waypoints;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.storage.datainworld.minestom.StoragePos;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.history.builtin.TeleportChange;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointEntity;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.WaypointMenu;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.WaypointsManagementMenu;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.sound.SoundEvent;

import java.util.UUID;

public class WaypointStorage {
    private UUID uuid;

    private StoragePos position;

    private String name = Strings.text("build.storage.datainworld.waypoints.waypoint-storage.default-name");

    private UUID ownerId;
    private String ownerName;

    private long timestamp;

    private long lastUse;
    private long uses;

    private boolean worldSpawn;

    private String color;

    public WaypointStorage() {}

    public WaypointStorage(Pos position, BuildPlayer owner) {
        this(UUID.randomUUID(), position, owner.getUuid(), owner.getUsername());
        this.position = new StoragePos(position);

        this.ownerId = owner.getUuid();
        this.ownerName = owner.getUsername();
    }

    public WaypointStorage(UUID uuid, Pos position, UUID ownerId, String username) {
        this.uuid = uuid;
        this.position = new StoragePos(position);
        this.ownerId = ownerId;
        this.ownerName = username;

        this.timestamp = System.currentTimeMillis();
    }

    public UUID getUuid() {
        return uuid;
    }

    public Pos getPosition() {
        return position.toPos();
    }

    public WaypointStorage withPosition(Pos position) {
        this.position = new StoragePos(position);
        return this;
    }

    public String getName() {
        return name;
    }

    public String getNameMM() {
        String color = getTextColor().asHexString();
        return "<" + color + ">" + name;
    }

    public WaypointStorage withName(String name) {
        this.name = name;
        return this;
    }

    public boolean isWorldSpawn() {
        return worldSpawn;
    }

    public WaypointStorage withWorldSpawn(boolean worldSpawn) {
        this.worldSpawn = worldSpawn;
        return this;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getLastUse() {
        return lastUse;
    }

    public void markUsed() {
        this.lastUse = System.currentTimeMillis();
        this.uses++;
    }

    public WaypointColor getColor() {
        return WaypointColor.BY_DBKEY.get(color, WaypointColor.RED);
    }

    public TextColor getTextColor() {
        return getColor().getTextColor();
    }

    public WaypointStorage withColor(WaypointColor color) {
        this.color = color.getDbKey();
        return this;
    }

    public void openMenu(BuildPlayer player) {
        CreativeMainMenu mainMenu = new CreativeMainMenu(player);
        WaypointsManagementMenu management = new WaypointsManagementMenu(mainMenu, player);
        new WaypointMenu(management, this).display(player.getPlayer());
    }

    public void teleport(BuildPlayer player) {
        Pos posBefore = player.getPosition();
        boolean flyingBefore = player.isFlying();

        player.teleport(getPosition());

        double dist = posBefore.distance(player.getPosition());
        SentMessage msg = player.msg().send(MsgCat.TOOL,
                getTextColor(), Strings.text("build.storage.datainworld.waypoints.waypoint-storage.teleported.title"),
                MiniText.mm(Strings.text("build.storage.datainworld.waypoints.waypoint-storage.teleported.body",
                        "color", getTextColor().asHexString(), "name", name, "dist", NumberFmt.NO_DECIMAL.format(dist))),
                SoundEvent.BLOCK_BEACON_ACTIVATE, Pitch.base(1.7).addRand(0.3));

        markUsed();
        Entity entity = player.getInstance().getEntityByUuid(uuid);
        if (entity instanceof WaypointEntity wpEntity) {
            wpEntity.markUsed(player);
        }

        Component historyText = MiniText.mm(Strings.text("build.storage.datainworld.waypoints.waypoint-storage.history.text", "name", getNameMM()));
        player.addToHistory(CreativeToolType.WAYPOINTS,
                Strings.text("build.storage.datainworld.waypoints.waypoint-storage.history.label", "color", getTextColor().asHexString()),
                historyText, msg.sound(),
                new TeleportChange(posBefore, flyingBefore, player.getPlayer()));

        if (isPowerOfTen(uses) && uses > 1) {
            player.sendPit(NamedTextColor.GREEN, Strings.text("build.storage.datainworld.waypoints.waypoint-storage.congrats.title"),
                    MiniText.mm(Strings.text("build.storage.datainworld.waypoints.waypoint-storage.congrats.body", "ordinal", WordUtilsK.ordinal((int) uses))));
        }
    }

    private boolean isPowerOfTen(long number) {
        if (number <= 0) return false;

        double log10 = Math.log10(number);
        return log10 == (int) log10;
    }
}
