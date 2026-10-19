package com.mythicmc.sandboxmc.build.storage.playerdata;

import com.mythicmc.sandboxmc.build.tools.hand.PlayerChangesByHand;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipePlayerStorage;

import java.util.UUID;

public class CreativePlayerStorage {
    public static final float DEFAULT_FLY_SPEED = 0.05f;
    public static final float DEFAULT_WALK_SPEED = 0.1f;

    private final SelectionColors selectionColors;
    private final SnipePlayerStorage snipe = new SnipePlayerStorage();
    private final MessagingStorage messaging = new MessagingStorage();

    private float flySpeed = DEFAULT_FLY_SPEED;
    private float walkSpeed = DEFAULT_WALK_SPEED;
    private int speedEnchant = -1;
    private boolean nightVision = false;
    private int handBufferingTicks = PlayerChangesByHand.DEFAULT_DURATION_TICKS;
    private boolean renderingWorldBorder = false;
    private boolean spawningOnLastLocation = true;
    private double pastingRange = 4.0;

    public CreativePlayerStorage(UUID playerId) {
        this.selectionColors = new SelectionColors(playerId);
    }

    public SelectionColors getSelectionColors() {
        return selectionColors;
    }

    public SnipePlayerStorage getSnipe() {
        return snipe;
    }

    public MessagingStorage getMessaging() {
        return messaging;
    }

    public float getFlySpeed() {
        return flySpeed;
    }

    public void setFlySpeed(float flySpeed) {
        this.flySpeed = flySpeed;
    }

    public float getWalkSpeed() {
        return walkSpeed;
    }

    public void setWalkSpeed(float walkSpeed) {
        this.walkSpeed = walkSpeed;
    }

    public int getSpeedEnchant() {
        return speedEnchant;
    }

    public void setSpeedEnchant(int amplifier) {
        this.speedEnchant = amplifier;
    }

    public boolean hasNightVision() {
        return nightVision;
    }

    public void setNightVision(boolean nightVision) {
        this.nightVision = nightVision;
    }

    public int getHandBufferingTicks() {
        return handBufferingTicks;
    }

    public void setHandBufferingTicks(int ticks) {
        this.handBufferingTicks = ticks;
    }

    public boolean isRenderingWorldBorder() {
        return renderingWorldBorder;
    }

    public void setRenderingWorldBorder(boolean rendering) {
        this.renderingWorldBorder = rendering;
    }

    public boolean isSpawningOnLastLocation() {
        return spawningOnLastLocation;
    }

    public void setSpawningOnLastLocation(boolean spawningOnLastLocation) {
        this.spawningOnLastLocation = spawningOnLastLocation;
    }

    public double getPastingRange() {
        return pastingRange;
    }

    public void setPastingRange(double range) {
        this.pastingRange = range;
    }
}
