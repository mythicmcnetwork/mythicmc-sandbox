package com.mythicmc.sandboxmc.plot;

import com.mythicmc.sandboxmc.particle.ParticleEmitter;
import com.mythicmc.sandboxmc.particle.ParticleManager;
import com.mythicmc.sandboxmc.particle.ParticleSpec;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.potion.Potion;

import java.util.List;
import java.util.UUID;

/**
 * A player and the one plot they stand in: the handle every plot-affecting operation goes through.
 * It carries the plot's instance, so emissions, sounds, spawns and teleports land in this plot and can't name another.
 * A view, not a handle: valid only while the player stays put. Resolve one where needed and drop it; never cache it.
 */
public final class PlotContext {

    private final Player player;
    private final Instance instance;
    private final PlotId plot;

    PlotContext(Player player, Instance instance, PlotId plot) {
        this.player = player;
        this.instance = instance;
        this.plot = plot;
    }

    public PlotId plot() {
        return plot;
    }

    public Instance instance() {
        return instance;
    }

    public UUID playerId() {
        return player.getUuid();
    }

    public String username() {
        return player.getUsername();
    }

    public Pos position() {
        return player.getPosition();
    }

    /**
     * The player, for calls with no scoped form yet (messaging, menus, permission checks). Reaching through it to a world, inventory or effect is what the build scan catches.
     */
    public Player player() {
        return player;
    }

    public boolean holds(Entity entity) {
        return entity != null && entity.getInstance() == instance;
    }

    /**
     * This player's inventory in this plot: {@link PlotBoundary} swaps the backing items on every crossing, so the live inventory is safe to hand out.
     */
    public PlayerInventory inventory() {
        return player.getInventory();
    }

    /** False when the inventory had no room for the whole stack. */
    public boolean give(ItemStack item) {
        if (item == null || item.isAir()) {
            return true;
        }
        return player.getInventory().addItemStack(item);
    }

    /** Emit at {@code at} to everyone in this plot who opted into others' particles. */
    public void emit(Pos at, ParticleSpec spec, long tick) {
        List<Player> viewers = ParticleManager.viewersNear(instance, at);
        if (!viewers.isEmpty()) {
            ParticleEmitter.emit(viewers, at, spec, tick);
        }
    }

    public void playSound(Sound sound, Pos at) {
        instance.playSound(sound, at);
    }

    public void spawn(Entity entity, Pos at) {
        if (entity != null) {
            entity.setInstance(instance, at);
        }
    }

    /** Apply a potion effect. {@link PlotBoundary} strips it again the moment they leave the plot. */
    public void applyEffect(Potion potion) {
        if (potion != null) {
            player.addEffect(potion);
        }
    }

    public void clearEffects() {
        player.clearEffects();
    }

    /** Set the gamemode this plot wants. The boundary restores the next plot's on the way out. */
    public void gameMode(GameMode mode) {
        if (mode != null) {
            player.setGameMode(mode);
        }
    }

    public List<Player> viewers() {
        return List.copyOf(instance.getPlayers());
    }
}
