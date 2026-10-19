package com.mythicmc.sandboxmc.build.mode;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.ChangeRecord;
import com.mythicmc.sandboxmc.build.history.History;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.NoCuboidSelection;
import com.mythicmc.sandboxmc.build.storage.playerdata.CreativePlayerStorage;
import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.snipe.PlayerSnipeHandler;
import com.mythicmc.sandboxmc.build.tools.hand.PlayerChangesByHand;
import com.mythicmc.sandboxmc.build.ux.messaging.CreativeBroadcasterWithInitiator;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.WorldBorder;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.potion.Potion;
import net.minestom.server.potion.PotionEffect;
import net.minestom.server.sound.SoundEvent;

import net.minestom.server.instance.Instance;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class BuildPlayer {
    private static final Map<UUID, BuildPlayer> PLAYERS = new ConcurrentHashMap<>();

    private final Player player;
    private CuboidSelection selection;
    private final CreativePlayerStorage creativeStorage;
    private PlayerSnipeHandler snipeHandler;
    private PlayerChangesByHand changesByHand;
    // One history per sandbox instance uuid; changes hold absolute coordinates.
    private static final UUID NO_INSTANCE = new UUID(0L, 0L);
    /**
     * Max sandboxes whose histories a player keeps (LRU); each is capped independently, so an unbounded map
     * would multiply the ceiling.
     */
    private static final int HISTORY_WORLDS = 4;
    private final Map<UUID, History> histories = Collections.synchronizedMap(
            new LinkedHashMap<>(8, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, History> eldest) {
                    return size() > HISTORY_WORLDS;
                }
            });
    private final ToolStorage toolsStorage = new ToolStorage();
    private final com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.PlayerClipboard clipboard =
            new com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.PlayerClipboard();
    private com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.PasteSelection pasteSelection;
    private final ActionBar actionBar = new ActionBar();
    private com.mythicmc.sandboxmc.build.ux.messaging.CreativeMessager messager;
    private final Map<String, Entity> attachedEntities = new ConcurrentHashMap<>();

    public BuildPlayer(Player player) {
        this.player = player;
        this.selection = new NoCuboidSelection(this);
        this.creativeStorage = new CreativePlayerStorage(player.getUuid());
    }

    public static BuildPlayer of(Player player) {
        return PLAYERS.computeIfAbsent(player.getUuid(), _ -> new BuildPlayer(player));
    }

    public static void remove(UUID playerId) {
        BuildPlayer removed = PLAYERS.remove(playerId);
        if (removed != null) {
            removed.despawnAttachedEntities();
        }
    }

    // Spawns and tracks a helper entity per key, at most one alive; respawns it if the tracked one was removed.
    public void attachIfAbsent(String key, Supplier<Entity> spawnedEntitySupplier) {
        Entity existing = attachedEntities.computeIfAbsent(key, k -> spawnedEntitySupplier.get());
        if (existing != null && existing.isRemoved()) {
            attachedEntities.put(key, spawnedEntitySupplier.get());
        }
    }

    // Live entity tracked under a key, or null; lets a tool move an existing preview instead of respawning it.
    @org.jetbrains.annotations.Nullable
    public Entity getAttached(String key) {
        Entity entity = attachedEntities.get(key);
        if (entity != null && entity.isRemoved()) {
            attachedEntities.remove(key);
            return null;
        }
        return entity;
    }

    public void despawnAttached(String key) {
        Entity entity = attachedEntities.remove(key);
        if (entity != null) {
            entity.remove();
        }
    }

    public void despawnAttachedEntities() {
        attachedEntities.values().forEach(entity -> {
            try {
                entity.remove();
            } catch (Throwable ignored) {
                // Best effort cleanup on disconnect.
            }
        });
        attachedEntities.clear();
    }

    public UUID getUuid() {
        return player.getUuid();
    }

    public UUID getAccountId() {
        return player.getUuid();
    }

    public String getUsername() {
        return player.getUsername();
    }

    public Player getPlayer() {
        return player;
    }

    public com.mythicmc.sandboxmc.build.support.InventoryExtras getInventoryExtras() {
        return new com.mythicmc.sandboxmc.build.support.InventoryExtras(player);
    }

    public void scheduleTicks(Runnable runnable, int ticks) {
        net.minestom.server.timer.TaskSchedule delay = ticks == 0
                ? net.minestom.server.timer.TaskSchedule.immediate()
                : net.minestom.server.timer.TaskSchedule.tick(ticks);
        player.scheduler().scheduleTask(runnable, delay, net.minestom.server.timer.TaskSchedule.stop());
    }

    public float getFlyingSpeed() {
        return player.getFlyingSpeed();
    }

    public void setFlyingSpeed(float speed) {
        player.setFlyingSpeed(speed);
    }

    public void setHeldItemSlot(byte slot) {
        player.setHeldItemSlot(slot);
    }

    public double getAttributeValue(net.minestom.server.entity.attribute.Attribute attribute) {
        return player.getAttributeValue(attribute);
    }

    public net.minestom.server.entity.attribute.AttributeInstance getAttribute(net.minestom.server.entity.attribute.Attribute attribute) {
        return player.getAttribute(attribute);
    }

    public void applyWalkSpeedFromStorage() {
        float baseSpeed = creativeStorage.getWalkSpeed();

        int speedAmp = creativeStorage.getSpeedEnchant();
        if (speedAmp >= 0) {
            baseSpeed *= 1 + (0.2f * (speedAmp + 1));
            addEffect(new Potion(PotionEffect.SPEED, (byte) speedAmp, -1));
        } else {
            removeEffect(PotionEffect.SPEED);
        }

        player.getAttribute(net.minestom.server.entity.attribute.Attribute.MOVEMENT_SPEED).setBaseValue(baseSpeed);
    }

    public com.mythicmc.sandboxmc.build.menu.CreativeMainMenu createMainMenu() {
        return new com.mythicmc.sandboxmc.build.menu.CreativeMainMenu(this);
    }

    public CreativeInstance getInstance() {
        return (CreativeInstance) player.getInstance();
    }

    public CreativeInstance getCreativeInstance() {
        return getInstance();
    }

    public com.mythicmc.sandboxmc.build.CreativeMode getCreative() {
        return com.mythicmc.sandboxmc.build.CreativeMode.INSTANCE;
    }

    public String getDisplayMM() {
        return player.getUsername();
    }

    public ActionBar getActionBar() {
        return actionBar;
    }

    public CuboidSelection getSelection() {
        return selection;
    }

    public void setSelection(CuboidSelection selection) {
        this.selection = selection;
    }

    public boolean isHoldingTool(CreativeToolType toolType) {
        return toolType.getDbKey().equals(getItemInMainHand().getTag(com.mythicmc.sandboxmc.build.tools.CreativeTool.TOOL_TYPE_TAG));
    }

    public PlayerSnipeHandler getSnipe() {
        if (snipeHandler == null) {
            snipeHandler = new PlayerSnipeHandler(this);
        }
        return snipeHandler;
    }

    public PlayerChangesByHand getChangesByHand() {
        if (changesByHand == null) {
            changesByHand = new PlayerChangesByHand(this);
        }
        return changesByHand;
    }

    /**
     * Undo history for the sandbox the player stands in; changes hold absolute coordinates, so histories are
     * keyed by instance.
     */
    public History getHistory() {
        return histories.computeIfAbsent(historyKey(), _ -> History.createEmpty());
    }

    /** The instance a history belongs to. {@code NO_INSTANCE} covers a player between worlds. */
    private UUID historyKey() {
        Instance instance = player.getInstance();
        return instance == null ? NO_INSTANCE : instance.getUuid();
    }

    public CreativePlayerStorage getCreativeStorage() {
        return creativeStorage;
    }

    private com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage enderChest;

    public com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage getEnderChest() {
        if (enderChest == null) {
            enderChest = new com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage(this);
        }
        return enderChest;
    }

    public ItemStack getItemInMainHand() {
        return player.getItemInMainHand();
    }

    public void setItemInMainHand(ItemStack item) {
        player.setItemInMainHand(item);
    }

    public boolean isSneaking() {
        return player.isSneaking();
    }

    public String getName() {
        return player.getUsername();
    }

    public void kick(net.kyori.adventure.text.Component reason) {
        player.kick(reason);
    }

    public byte getHeldSlot() {
        return player.getHeldSlot();
    }

    public PlayerInventory getInventory() {
        return player.getInventory();
    }

    public ToolStorage getToolsStorage() {
        return toolsStorage;
    }

    public com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.PlayerClipboard getClipboard() {
        return clipboard;
    }

    // No-op until the tool has a clip to preview.
    public com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.PasteSelection getPasteSelection() {
        if (pasteSelection == null) {
            pasteSelection = new com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.NoPasteSelection(this);
        }
        return pasteSelection;
    }

    public void setPasteSelection(com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.PasteSelection pasteSelection) {
        this.pasteSelection = pasteSelection;
    }

    public double getPastingRange() {
        return creativeStorage.getPastingRange();
    }

    public Pos getPosition() {
        return player.getPosition();
    }

    public void teleport(Pos pos) {
        player.teleport(pos);
    }

    public boolean isFlying() {
        return player.isFlying();
    }

    public boolean isOnline() {
        return player.isOnline();
    }

    public long getAliveTicks() {
        return player.getAliveTicks();
    }

    public void addEffect(Potion potion) {
        player.addEffect(potion);
    }

    public void removeEffect(PotionEffect effect) {
        player.removeEffect(effect);
    }

    public boolean canEditWorld() {
        return canEditWorld(false);
    }

    public boolean canEditWorld(boolean sendMsg) {
        boolean allowed = BuildMode.canEdit(player);
        if (!allowed && sendMsg) {
            sendPit(NamedTextColor.RED, Strings.text("build.mode.build-player.oops-title"),
                    MiniText.mm(Strings.text("build.mode.build-player.cant-edit")));
        }
        return allowed;
    }

    public Vec getPointInFront(double range) {
        Pos position = player.getPosition();
        Vec eye = position.asVec().add(0, player.getEyeHeight(), 0);
        return eye.add(position.direction().mul(range));
    }

    public net.minestom.server.timer.Scheduler scheduler() {
        return player.scheduler();
    }

    public Vec getLookVec() {
        return player.getPosition().direction();
    }

    public com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup computeMaskLookup() {
        java.util.List<com.mythicmc.sandboxmc.build.masks.MaskItem> maskItems = new java.util.ArrayList<>(4);
        for (com.mythicmc.sandboxmc.build.support.ArmorSlot slot : com.mythicmc.sandboxmc.build.support.ArmorSlot.values()) {
            net.minestom.server.item.ItemStack item = slot.get(this);
            com.mythicmc.sandboxmc.build.masks.MaskItem maskItem = com.mythicmc.sandboxmc.build.masks.MaskItem.get(item);
            if (maskItem == null || maskItem.getMasks().isEmpty()) continue;
            maskItems.add(maskItem);
        }

        com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache maskWorkCache =
                com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache.create(this);

        return new com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup(maskItems, maskWorkCache);
    }

    public com.mythicmc.sandboxmc.build.support.CardinalDirection getLookDir() {
        return com.mythicmc.sandboxmc.build.support.CardinalDirection.closestDir(getLookVec());
    }

    public Pos getEyePosition() {
        return player.getPosition().add(0, player.getEyeHeight(), 0);
    }

    public com.mythicmc.sandboxmc.build.support.physics.Ray getEyeRay() {
        return com.mythicmc.sandboxmc.build.support.physics.Ray.fromPos(getEyePosition());
    }

    public void setFlying(boolean flying) {
        player.setFlying(flying);
    }

    public void scheduleNextTick(java.util.function.Consumer<BuildPlayer> action) {
        player.scheduler().scheduleNextTick(() -> action.accept(this));
    }

    public void sendOutOfBoundsMessage() {
        playSound(SoundEvent.BLOCK_NOTE_BLOCK_BIT, Pitch.base(0.5).addRand(0.45));
        sendPit(NamedTextColor.RED, Strings.text("build.mode.build-player.cant-title"),
                com.mythicmc.sandboxmc.core.gui.support.MiniText.mm(Strings.text("build.mode.build-player.out-of-bounds")));
    }

    /**
     * The block cell the player aims at, or null past {@code maxDistance}. Walks the ray voxel by voxel
     * (Amanatides-Woo); fixed-step sampling skipped clipped corners and made the aim flicker between hit and
     * miss.
     */
    @org.jetbrains.annotations.Nullable
    public Point getTargetBlockPosition(int maxDistance) {
        Pos position = player.getPosition();
        Vec eye = position.asVec().add(0, player.getEyeHeight(), 0);
        Vec dir = position.direction();
        CreativeInstance instance = getInstance();

        double[] origin = {eye.x(), eye.y(), eye.z()};
        double[] delta = {dir.x(), dir.y(), dir.z()};
        int[] cell = {eye.blockX(), eye.blockY(), eye.blockZ()};
        int[] step = new int[3];
        // Ray distance to the next cell boundary on each axis, and the distance between two of them.
        double[] nextBoundary = new double[3];
        double[] boundaryStep = new double[3];
        for (int axis = 0; axis < 3; ++axis) {
            if (delta[axis] > 0) {
                step[axis] = 1;
                boundaryStep[axis] = 1 / delta[axis];
                nextBoundary[axis] = (cell[axis] + 1 - origin[axis]) / delta[axis];
            } else if (delta[axis] < 0) {
                step[axis] = -1;
                boundaryStep[axis] = -1 / delta[axis];
                nextBoundary[axis] = (cell[axis] - origin[axis]) / delta[axis];
            } else {
                // Never crosses a boundary on this axis, so it can never be the nearest one.
                boundaryStep[axis] = Double.POSITIVE_INFINITY;
                nextBoundary[axis] = Double.POSITIVE_INFINITY;
            }
        }

        int minY = instance.getCachedDimensionType().minY();
        int maxY = minY + instance.getCachedDimensionType().height();
        for (double travelled = 0; travelled <= maxDistance; ) {
            // Outside the build height there is nothing to hit, and asking a chunk for it can throw.
            if (cell[1] >= minY && cell[1] < maxY) {
                if (!instance.isChunkLoaded(cell[0] >> 4, cell[2] >> 4)) {
                    return null;
                }
                Block block = instance.getBlock(cell[0], cell[1], cell[2], Block.Getter.Condition.NONE);
                if (!block.isAir()) {
                    return new BlockVec(cell[0], cell[1], cell[2]);
                }
            }

            int nearest = nextBoundary[0] < nextBoundary[1]
                    ? (nextBoundary[0] < nextBoundary[2] ? 0 : 2)
                    : (nextBoundary[1] < nextBoundary[2] ? 1 : 2);
            if (Double.isInfinite(nextBoundary[nearest])) {
                return null;
            }
            travelled = nextBoundary[nearest];
            cell[nearest] += step[nearest];
            nextBoundary[nearest] += boundaryStep[nearest];
        }
        return null;
    }

    public BlockVec getTargetBlockPositionOrMax(int maxRange) {
        Point target = getTargetBlockPosition(maxRange);
        if (target != null) {
            return target.asBlockVec();
        }
        return getPointInFront(maxRange).asBlockVec();
    }

    public void addToHistory(ChangeMeta meta, Change change) {
        ChangeRecord changeRecord = ChangeRecord.instant(this, meta, change);
        getHistory().add(changeRecord);

        BuildAudit.edit(this, meta);
    }

    public void addToHistory(CreativeToolType tool, String changeTitleMM, Component text, CoolSound sound, Change change) {
        ChangeMeta meta = new ChangeMeta(tool, changeTitleMM, text, sound.soundEvent(), sound.pitch().compute());
        addToHistory(meta, change);
    }

    public void addToHistory(CreativeToolType tool, String changeTitleMM, SentMessage msg, Change change) {
        addToHistory(tool, changeTitleMM, msg.details(), msg.sound(), change);
    }

    public CreativeBroadcasterWithInitiator broadcast() {
        return new CreativeBroadcasterWithInitiator(this, getInstance().broadcast());
    }

    public void sendWorldBorder(WorldBorder border) {
        player.sendPacket(border.createInitializePacket(border.diameter(), 0));
    }

    public void sendWorldBorder(Point center, double diameter) {
        WorldBorder border = WorldBorder.DEFAULT_BORDER
                .withDiameter(diameter)
                .withCenter(center.x(), center.z());
        sendWorldBorder(border);
    }

    public void sendMessage(Component component) {
        player.sendMessage(component);
        playSound(SoundEvent.UI_BUTTON_CLICK, Pitch.base(1.4).addRand(0.25), 0.35);
    }

    public void sendPit(NamedTextColor color, String title, Component message) {
        sendPit((net.kyori.adventure.text.format.TextColor) color, title, message);
    }

    public void sendPit(net.kyori.adventure.text.format.TextColor color, String title, Component message) {
        player.sendMessage(com.mythicmc.sandboxmc.build.ux.messaging.CreativeMessager
                .createPitPrefixed(null, color, title, message));
    }

    public void sendPitError(Component message) {
        sendPit(NamedTextColor.RED, Strings.text("build.mode.build-player.error-title"), message);
    }

    public com.mythicmc.sandboxmc.build.ux.messaging.CreativeMessager msg() {
        if (messager == null) {
            messager = new com.mythicmc.sandboxmc.build.ux.messaging.CreativeMessager(this);
        }
        return messager;
    }

    public void closeInventory() {
        player.closeInventory();
    }

    public void playSound(net.kyori.adventure.sound.Sound sound, net.minestom.server.coordinate.Point point) {
        player.playSound(sound, point.x(), point.y(), point.z());
    }

    public void playSound(SoundEvent sound, Pitch pitch, double volume) {
        player.playSound(Sound.sound(sound, Sound.Source.PLAYER, (float) volume, pitch.compute()));
    }

    public void playSound(SoundEvent sound, double volume) {
        player.playSound(Sound.sound(sound, Sound.Source.PLAYER, (float) volume, 1.0f));
    }

    public void playSound(SoundEvent sound, Pitch pitch) {
        player.playSound(Sound.sound(sound, Sound.Source.PLAYER, 1.0f, pitch.compute()));
    }

    public void playSound(SoundEvent sound, float pitch, double volume) {
        player.playSound(Sound.sound(sound, Sound.Source.PLAYER, (float) volume, pitch));
    }

    public void playSound(SoundEvent sound, double pitch, double volume) {
        player.playSound(Sound.sound(sound, Sound.Source.PLAYER, (float) volume, (float) pitch));
    }

    public final class ActionBar {
        public void queue(Component c) {
            player.sendActionBar(c);
        }
    }

    public static final class ToolStorage {
        private final Map<CreativeToolType, Object> values = new ConcurrentHashMap<>();

        @SuppressWarnings("unchecked")
        public <T> T get(CreativeToolType type, Class<T> valueClass, Supplier<T> defaultValue) {
            return (T) values.computeIfAbsent(type, _ -> defaultValue.get());
        }

        public void set(CreativeToolType type, Object value) {
            values.put(type, value);
        }
    }
}
