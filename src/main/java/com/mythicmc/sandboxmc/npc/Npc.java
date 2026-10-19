package com.mythicmc.sandboxmc.npc;

import com.mythicmc.sandboxmc.engine.NpcBehaviours;
import com.mythicmc.sandboxmc.engine.trigger.BehaviourRuntime;
import com.mythicmc.sandboxmc.npc.nav.NpcNav;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.metadata.other.ArmorStandMeta;
import net.minestom.server.tag.Tag;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.entity.pathfinding.NavigableEntity;
import net.minestom.server.entity.pathfinding.Navigator;
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.VillagerType;
import net.minestom.server.entity.metadata.AgeableMobMeta;
import net.minestom.server.entity.metadata.avatar.PlayerMeta;
import net.minestom.server.entity.metadata.villager.VillagerMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.PlayerInfoRemovePacket;
import net.minestom.server.network.packet.server.play.PlayerInfoUpdatePacket;
import net.minestom.server.scoreboard.Team;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A placed NPC: a LivingEntity of any type carrying the editor state. Floating text is a linked hologram ({@link
 * #headAnchor()}). {@code instanceof Npc} is what makes only NPCs open the editor.
 */
public class Npc extends LivingEntity implements NavigableEntity {

    private boolean lookAtPlayer;
    private boolean glowing;
    private NamedTextColor glowColor;
    private boolean silent;
    private boolean noGravity;
    private boolean baby;
    // Re-asserted each tick: Minestom's updatePose() would reset a still NPC to standing. Not every pose renders on
    // every entity type.
    private EntityPose pose = EntityPose.STANDING;
    // Invisible mount for sitting: a player only shows the sit animation while riding something. Tagged so it is never
    // saved.
    private Entity seat;
    // Ground position captured when sitting begins, before mounting slaves our position to the seat. Rebuilding from
    // getPosition() would climb +SIT_OFFSET_Y on every seat recreation.
    private Pos seatGround;

    /** Marks the sitting seat so house saves never persist it. */
    public static final Tag<Boolean> SEAT_TAG = Tag.Boolean("npc_seat");
    // Lift the seat: a marker armor stand has near-zero mount offset and the body renders below the mount point.
    private static final double SIT_OFFSET_Y = 0.3;
    // Placement spot, captured on the first tick, for rescuing a gravity-on NPC from the void.
    private Pos anchor;
    private int villagerTypeIndex;
    private VillagerProfession villagerProfession = VillagerProfession.NONE;
    // Enum/registry constant name; dropped on retype to a type where NpcVariants.has(...) is false.
    private String variantId;
    private long ticks;
    // Survives respawn and retype, unlike the entity UUID; behaviours key on it.
    private String engineId = java.util.UUID.randomUUID().toString();
    private NpcBehaviours behaviours = new NpcBehaviours();
    // House dialogue id opened on right-click, null for none; read on the event thread.
    private volatile String dialogueId;
    private NpcSkin skin = NpcSkin.defaultSkin();
    // Created on the first movement request so decorative NPCs pay nothing. Runtime only, never persisted.
    private volatile NpcNav nav;
    private static final AtomicLong PROFILE_COUNTER = new AtomicLong();
    // Never shown. Unique per NPC so each player NPC can sit on its own glow-colour team (a name belongs to one team).
    private final String profileName = "NPC-" + PROFILE_COUNTER.incrementAndGet();

    public Npc(EntityType type) {
        super(type);
        if (getEntityMeta() instanceof PlayerMeta meta) {
            // The client hides every skin layer until this metadata byte enables them.
            meta.setDisplayedSkinParts((byte) 0x7F);
        }
        applyGlowTeam();
        // Invulnerable so the PvP node's damage() short-circuits; EntityAttackEvent still fires, so on_attack
        // behaviours work.
        setInvulnerable(true);
    }

    @Override
    public void update(long time) {
        super.update(time);
        long now = ++ticks;
        // Remember the spawn spot on the first tick, then rescue the NPC if it falls past the void floor.
        if (anchor == null) {
            anchor = groundPosition();
        } else if (getPosition().y() < VOID_FLOOR) {
            rescueFromVoid();
        }
        // Re-assert the pose (updatePose() can reset it); sitting is driven by the seat, so it is skipped.
        if (pose != EntityPose.SITTING && getPose() != pose) {
            setPose(pose);
        }
        reconcileSeat();
        // Walk before looking: the node follower sets yaw, so otherwise the head snaps back and forth.
        NpcNav movement = nav;
        if (movement != null) {
            movement.tick();
        }
        if (lookAtPlayer && (movement == null || !movement.moving()) && now % 4 == 0) {
            Player target = nearestPlayer(8.0);
            if (target != null) {
                lookAt(target);
            }
        }
        BehaviourRuntime.tick(this);
    }

    public NpcNav nav() {
        NpcNav current = nav;
        if (current == null) {
            synchronized (this) {
                current = nav;
                if (current == null) {
                    current = new NpcNav(this);
                    nav = current;
                }
            }
        }
        return current;
    }

    public void stopMoving() {
        NpcNav current = nav;
        if (current != null) {
            current.stop();
        }
    }

    @Override
    public Navigator getNavigator() {
        return nav().navigator();
    }

    public String dialogueId() {
        return dialogueId;
    }

    public void dialogueId(String id) {
        this.dialogueId = id;
    }

    public String engineId() {
        return engineId;
    }

    public void engineId(String id) {
        if (id != null && !id.isEmpty()) {
            this.engineId = id;
        }
    }

    public NpcBehaviours behaviours() {
        return behaviours;
    }

    public void behaviours(NpcBehaviours behaviours) {
        this.behaviours = behaviours != null ? behaviours : new NpcBehaviours();
    }

    private Player nearestPlayer(double range) {
        Instance instance = getInstance();
        if (instance == null) {
            return null;
        }
        Player nearest = null;
        double best = range * range;
        for (Player player : instance.getPlayers()) {
            double distance = player.getPosition().distanceSquared(getPosition());
            if (distance <= best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    public boolean lookAtPlayer() {
        return lookAtPlayer;
    }

    public void lookAtPlayer(boolean value) {
        this.lookAtPlayer = value;
    }

    public boolean glow() {
        return glowing;
    }

    public void glow(boolean value) {
        this.glowing = value;
        setGlowing(value);
    }

    public NamedTextColor glowColor() {
        return glowColor;
    }

    /** Set the glow outline colour (null = default white); moves the NPC onto that colour's team. */
    public void glowColor(NamedTextColor color) {
        NpcTeams.forColor(glowColor).removeMember(profileName);
        this.glowColor = color;
        applyGlowTeam();
    }

    private void applyGlowTeam() {
        Team team = NpcTeams.forColor(glowColor);
        // A player entity matches a team by profile name, others by uuid (which setTeam adds).
        team.addMember(profileName);
        setTeam(team);
    }

    public boolean silent() {
        return silent;
    }

    public void silent(boolean value) {
        this.silent = value;
        setSilent(value);
    }

    public boolean noGravity() {
        return noGravity;
    }

    public void noGravity(boolean value) {
        this.noGravity = value;
        setNoGravity(value);
    }

    private static final double VOID_FLOOR = -64.0;

    /**
     * Teleport back to the placement spot and stop the fall; no-gravity is flipped on so it can't fall back in next
     * tick.
     */
    private void rescueFromVoid() {
        teleport(anchor);
        setVelocity(net.minestom.server.coordinate.Vec.ZERO);
        if (!noGravity) {
            noGravity(true);
        }
    }

    /**
     * Deliberate move (location editor). Not a plain teleport: a sitting NPC is slaved to its seat, so the seat is
     * dropped and rebuilt at the new spot. The placement anchor moves too.
     */
    public java.util.concurrent.CompletableFuture<Void> moveTo(Pos target) {
        anchor = target;
        if (seat != null) {
            removeSeat();
            seatGround = null;
        }
        return teleport(target);
    }

    public EntityPose pose() {
        return pose;
    }

    public void pose(EntityPose value) {
        this.pose = value == null ? EntityPose.STANDING : value;
        setPose(this.pose);
        reconcileSeat();
    }

    /**
     * Feet position with the sit-seat lift removed. getPosition() reports the seat spot (ground + SIT_OFFSET_Y), which
     * would climb on every save/load. Use for anything persisted.
     */
    public Pos groundPosition() {
        Pos current = getPosition();
        if (seatGround != null) {
            return new Pos(seatGround.x(), seatGround.y(), seatGround.z(), current.yaw(), current.pitch());
        }
        Entity vehicle = getVehicle();
        if (vehicle != null) {
            // Mounted with no captured ground: read the SEAT's position, since a passenger reports the vehicle's spot
            // plus its height. Same as reconcileSeat.
            Pos seatPos = vehicle.getPosition().sub(0, SIT_OFFSET_Y, 0);
            return new Pos(seatPos.x(), seatPos.y(), seatPos.z(), current.yaw(), current.pitch());
        }
        return current;
    }

    private void reconcileSeat() {
        Instance instance = getInstance();
        boolean shouldSit = pose == EntityPose.SITTING && instance != null;
        if (!shouldSit) {
            if (seat != null) {
                removeSeat();
            }
            seatGround = null;
            return;
        }
        // Capture the ground spot once, before mounting: getVehicle() is null until then.
        if (seatGround == null) {
            // Mounted with no captured ground: read the seat, never our own position (a passenger reports the vehicle's
            // spot plus its height).
            Entity vehicle = getVehicle();
            seatGround = vehicle == null ? getPosition() : vehicle.getPosition().sub(0, SIT_OFFSET_Y, 0);
        }
        if (seat == null || seat.isRemoved()) {
            spawnSeat(instance);
        } else if (!seat.getPassengers().contains(this)) {
            // The seat survived but we were dismounted: climb back on. The Set guard avoids re-sending the mount packet
            // every tick.
            seat.addPassenger(this);
        }
    }

    private void spawnSeat(Instance instance) {
        Entity mount = new Entity(EntityType.ARMOR_STAND);
        mount.setTag(SEAT_TAG, true);
        if (mount.getEntityMeta() instanceof ArmorStandMeta meta) {
            meta.setInvisible(true);
            meta.setMarker(true);          // zero hitbox so the rider sits at the seat
            meta.setHasNoBasePlate(true);
        }
        mount.setNoGravity(true);
        Pos at = seatGround.add(0, SIT_OFFSET_Y, 0);
        seat = mount;
        mount.setInstance(instance, at).thenRun(() -> {
            if (!mount.isRemoved()) {
                mount.addPassenger(this);
            }
        });
    }

    private void removeSeat() {
        Entity mount = seat;
        seat = null;
        if (mount != null) {
            mount.removePassenger(this);
            mount.remove();
        }
    }

    public boolean ageable() {
        return getEntityMeta() instanceof AgeableMobMeta;
    }

    public boolean baby() {
        return baby;
    }

    public void baby(boolean value) {
        this.baby = value;
        if (getEntityMeta() instanceof AgeableMobMeta meta) {
            meta.setBaby(value);
        }
    }

    /**
     * Where a label belongs on this NPC: just above the head. Linked holograms ({@code HologramEntity} keyed on {@link
     * #engineId()}) read this to follow along.
     */
    public Pos headAnchor() {
        // Ground, not getPosition(): a sitting NPC reports its seat's spot plus the seat's height. Player NPC heads are
        // tall, so lift clear of the hat layer.
        return groundPosition().add(0, getBoundingBox().height() - 0.1 + (isPlayer() ? PLAYER_LABEL_LIFT : 0), 0);
    }

    /**
     * Extra label height for a player NPC (its head is a tall block at the top of the box), so a hologram floats clear
     * of the hat layer. See {@link #headAnchor()}.
     */
    private static final double PLAYER_LABEL_LIFT = 0.4;

    @Override
    public void remove() {
        NpcTeams.forColor(glowColor).removeMember(profileName);
        removeSeat();
        super.remove();
    }

    public boolean isPlayer() {
        return getEntityType() == EntityType.PLAYER;
    }

    public NpcSkin skin() {
        return skin;
    }

    /**
     * Sets the skin field only; a spawned player NPC keeps its old skin until {@link #respawn()}, as clients do not re-
     * read a spawned entity's profile.
     */
    public void skin(NpcSkin skin) {
        this.skin = skin == null ? NpcSkin.defaultSkin() : skin;
    }

    /**
     * Recreates this NPC in place as a new entity (new UUID, so the client rebuilds its profile and skin), carrying
     * over state. Callers must use the returned instance.
     */
    public Npc respawn() {
        return retype(getEntityType());
    }

    /**
     * Sends the player-info entry before the spawn packet, as clients need it first. Mirror mode resolves per viewer.
     */
    @Override
    public void updateNewViewer(Player viewer) {
        if (isPlayer()) {
            viewer.sendPacket(addPlayerPacket(viewer));
        }
        super.updateNewViewer(viewer);
    }

    @Override
    public void updateOldViewer(Player viewer) {
        super.updateOldViewer(viewer);
        if (isPlayer()) {
            viewer.sendPacket(new PlayerInfoRemovePacket(getUuid()));
        }
    }

    private PlayerInfoUpdatePacket addPlayerPacket(Player viewer) {
        PlayerInfoUpdatePacket.Entry entry = new PlayerInfoUpdatePacket.Entry(
                getUuid(), profileName, skinProperties(viewer),
                false, 0, GameMode.SURVIVAL, null, null, 0, false);
        return new PlayerInfoUpdatePacket(PlayerInfoUpdatePacket.Action.ADD_PLAYER, entry);
    }

    private List<PlayerInfoUpdatePacket.Property> skinProperties(Player viewer) {
        PlayerSkin source = switch (skin.mode()) {
            case MIRROR -> viewer.getSkin();
            case CUSTOM -> new PlayerSkin(skin.textures(), skin.signature());
            case DEFAULT -> null;
        };
        if (source == null || source.textures() == null) {
            return List.of();
        }
        return source.signature() == null
                ? List.of(new PlayerInfoUpdatePacket.Property("textures", source.textures()))
                : List.of(new PlayerInfoUpdatePacket.Property("textures", source.textures(), source.signature()));
    }

    /**
     * Swaps this NPC for one of another entity type at the same spot, as Minestom can't change a live entity's type.
     * Callers must use the returned instance; type-gated state is dropped if unsupported.
     */
    public Npc retype(EntityType newType) {
        Instance instance = getInstance();
        // Ground, not the seat: the replacement gets a fresh seat, so the old seat's position would lift it 0.3 on
        // every respawn.
        Pos pos = groundPosition();
        Npc replacement = new Npc(newType);

        replacement.lookAtPlayer(lookAtPlayer);
        replacement.glow(glowing);
        replacement.glowColor(glowColor);
        replacement.silent(silent);
        replacement.noGravity(noGravity);
        replacement.anchor = anchor;
        replacement.baby(baby);
        replacement.pose(pose);
        replacement.villagerType(villagerTypeIndex);
        replacement.villagerProfession(villagerProfession);
        replacement.variant(variantId);
        replacement.skin(skin);
        replacement.engineId(engineId);
        replacement.behaviours(behaviours);
        replacement.dialogueId(dialogueId);
        // Movement does not carry over: the navigator is bound to this entity object.
        stopMoving();

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            replacement.setEquipment(slot, getEquipment(slot));
        }

        // A linked hologram keys off engineId, so it re-resolves onto the new entity within its grace window.
        remove();
        if (instance != null) {
            replacement.setInstance(instance, pos);
        }
        return replacement;
    }

    public boolean villager() {
        return getEntityMeta() instanceof VillagerMeta;
    }

    public VillagerType villagerType() {
        return VillagerType.values()[villagerTypeIndex];
    }

    public int villagerTypeIndex() {
        return villagerTypeIndex;
    }

    public VillagerProfession villagerProfession() {
        return villagerProfession;
    }

    public void villagerType(VillagerType type) {
        villagerTypeIndex = type.ordinal();
        applyVillagerData();
    }

    public void villagerType(int index) {
        int count = VillagerType.values().length;
        villagerTypeIndex = ((index % count) + count) % count;
        applyVillagerData();
    }

    public void villagerProfession(VillagerProfession profession) {
        this.villagerProfession = profession == null ? VillagerProfession.NONE : profession;
        applyVillagerData();
    }

    private void applyVillagerData() {
        if (getEntityMeta() instanceof VillagerMeta meta) {
            meta.setVillagerData(VillagerMeta.VillagerData.DEFAULT
                    .withType(villagerType())
                    .withProfession(villagerProfession));
        }
    }

    public boolean hasVariants() {
        return NpcVariants.has(getEntityType());
    }

    public String variantId() {
        return variantId;
    }

    public NpcVariants.Variant currentVariant() {
        String id = variantId != null ? variantId : NpcVariants.defaultId(getEntityType());
        return NpcVariants.find(getEntityType(), id).orElse(null);
    }

    /**
     * Selects a breed by id; an id that is not one of this type's breeds (e.g. after retype) falls back to the default.
     */
    public void variant(String id) {
        this.variantId = NpcVariants.find(getEntityType(), id).map(NpcVariants.Variant::id).orElse(null);
        applyVariant();
    }

    private void applyVariant() {
        if (variantId != null) {
            NpcVariants.find(getEntityType(), variantId).ifPresent(v -> v.apply().accept(getEntityMeta()));
        }
    }
}
