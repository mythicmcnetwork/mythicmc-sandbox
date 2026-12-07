package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.Instance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Services are injected via setters at boot and default to no-ops. The type maps are read-only after boot, so
 * lookups are lock-free.
 */
public final class Engine {

    private static final Logger LOGGER = LoggerFactory.getLogger(Engine.class);

    private final Map<String, ActionType> actions = new LinkedHashMap<>();
    private final Map<String, ConditionType> conditions = new LinkedHashMap<>();
    private final Map<String, TriggerType> triggers = new LinkedHashMap<>();

    private StatService stats = StatService.noop();
    private FunctionResolver functions = FunctionResolver.noop();
    private DialogueService dialogue = DialogueService.noop();
    private GuiService gui = GuiService.noop();
    private ParticleService particles = ParticleService.noop();
    private BoardService board = BoardService.noop();
    private CinematicService cinematics = CinematicService.noop();
    private final RoleQuery roles = RoleQuery.ownerOnly();
    private RegionQuery regions = RegionQuery.none();
    private Function<Instance, House> houses = instance -> null;

    private final Map<UUID, Visit> visits = new ConcurrentHashMap<>();

    private static final class Visit {
        final Instance instance;
        volatile boolean active = true;

        Visit(Instance instance) {
            this.instance = instance;
        }
    }

    /** The outermost run on a thread times the fire and charges it to the house clock. */
    private static final class Fire {
        int depth;
        long start;
        HouseClock clock;
    }

    private static final ThreadLocal<Fire> FIRE = ThreadLocal.withInitial(Fire::new);

    /** A departure permanently revokes delayed work, even if the player returns before it is due. */
    public void registerLifecycle(GlobalEventHandler events) {
        // AddEntityToInstanceEvent is cancellable and fires before departure; renew only once spawning completes.
        events.addListener(PlayerSpawnEvent.class, event -> visits.compute(event.getPlayer().getUuid(), (id, previous) -> {
            if (previous != null && previous.active && previous.instance == event.getInstance()) return previous;
            if (previous != null) previous.active = false;
            return new Visit(event.getInstance());
        }));
        events.addListener(RemoveEntityFromInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                Visit visit = visits.computeIfAbsent(player.getUuid(), id -> new Visit(event.getInstance()));
                if (visit.instance == event.getInstance()) visit.active = false;
            }
        });
        events.addListener(PlayerDisconnectEvent.class, event -> {
            Visit visit = visits.remove(event.getPlayer().getUuid());
            if (visit != null) visit.active = false;
        });
    }

    BooleanSupplier visitScope(Player player, Instance instance) {
        if (player == null) return () -> true;
        if (player.getInstance() != instance) return () -> false;
        Visit visit = visits.compute(player.getUuid(), (id, previous) -> {
            if (previous != null && previous.instance == instance) return previous;
            if (previous != null) previous.active = false;
            return new Visit(instance);
        });
        return () -> visit.active && visit.instance == instance && player.getInstance() == instance;
    }

    public void registerAction(ActionType type) { actions.put(type.id(), type); }
    public void registerCondition(ConditionType type) { conditions.put(type.id(), type); }
    public void registerTrigger(TriggerType type) { triggers.put(type.id(), type); }

    public ActionType action(String id) { return actions.get(id); }
    public ConditionType condition(String id) { return conditions.get(id); }
    public TriggerType trigger(String id) { return triggers.get(id); }

    public Collection<ActionType> actions() { return actions.values(); }
    public Collection<ConditionType> conditions() { return conditions.values(); }
    public Collection<TriggerType> triggers() { return triggers.values(); }

    /**
     * Top-level entry for every trigger/dialogue/function/GUI. A failing action is logged and skipped;
     * StopSignal ends the list quietly so it never escapes into Minestom's loop.
     */
    public void run(List<ActionInstance> list, ActionContext ctx) {
        try {
            run0(list, ctx, false);
        } catch (RunAbort abort) {
            LOGGER.warn("Behaviour stopped: {}", abort.getMessage());
        } catch (StackOverflowError e) {
            LOGGER.warn("Behaviour stopped: control flow nested too deep");
        } catch (Throwable t) {
            // Last resort: an Error (e.g. OOM) from a pathological behaviour must not take the tick down.
            LOGGER.error("Behaviour crashed and was stopped", t);
        }
    }

    /** Runs a behaviour's onPass or onFail list, whichever its conditions pick. */
    public void fire(Behaviour behaviour, ActionContext ctx) {
        run(testAll(behaviour.conditions, ctx, behaviour.match) ? behaviour.onPass : behaviour.onFail, ctx);
    }

    /**
     * Call_function boundary: stop ends only the function, but RunAbort/Throwable propagate to the top-
     * level run so a runaway unwinds once, not per nesting level.
     */
    public void runFunction(List<ActionInstance> list, ActionContext ctx) {
        run0(list, ctx, false);
    }

    /** Runs a control-flow body so a StopSignal propagates to the enclosing block instead of ending here. */
    public void runNested(List<ActionInstance> list, ActionContext ctx) {
        run0(list, ctx, true);
    }

    private void run0(List<ActionInstance> list, ActionContext ctx, boolean propagateStop) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Fire fire = FIRE.get();
        boolean outer = fire.depth++ == 0;
        if (outer) {
            fire.clock = ctx.house() == null ? null : ctx.house().engineClock();
            fire.start = System.nanoTime();
        }
        try {
            for (ActionInstance instance : list) {
                if (!ctx.canRun()) return;
                step(instance, ctx, fire);
            }
        } catch (StopSignal stop) {
            if (propagateStop) throw stop;
        } finally {
            fire.depth--;
            if (outer && fire.clock != null) {
                fire.clock.charge(fire.start, System.nanoTime());
                fire.clock = null;
            }
        }
    }

    /** One action. StopSignal and RunAbort pass through; any other failure is logged and the list goes on. */
    private void step(ActionInstance instance, ActionContext ctx, Fire fire) {
        // Bounds nested repeat/foreach, whose product is otherwise uncapped.
        ctx.budget().step();
        if (fire.clock != null && (ctx.budget().steps() & 15) == 0 && fire.clock.over(fire.start, System.nanoTime())) {
            overTime(ctx.house(), fire.clock);
        }
        ActionType type = actions.get(instance.typeId);
        if (type == null) {
            LOGGER.warn("Unknown action type '{}' - skipped", instance.typeId);
            return;
        }
        try {
            type.execute(ctx, instance.params);
        } catch (StopSignal | RunAbort control) {
            throw control;
        } catch (Exception e) {
            LOGGER.warn("Action '{}' failed", instance.typeId, e);
        }
    }

    private static void overTime(House house, HouseClock clock) {
        if (clock.shouldWarn(System.nanoTime())) {
            LOGGER.warn("House {}#{} over its engine time {} ticks running; stopping a fire (logged once a minute)",
                    house.owner(), house.slot(), HouseClock.STRIKES);
            Player owner = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(house.owner());
            if (owner != null) {
                Msg.cant(owner, Strings.text("engine.over-time"));
            }
        }
        throw new RunAbort("house engine time exceeded " + HouseClock.BUDGET_NANOS / 1_000_000
                + " ms this tick - stopped a behaviour that would lag the server");
    }

    /** An empty list passes; a missing or throwing condition counts as false. ANY stops at the first pass. */
    public boolean testAll(List<ConditionInstance> list, ActionContext ctx, MatchMode mode) {
        if (list == null || list.isEmpty()) {
            return true;
        }
        return switch (mode) {
            case ALL -> list.stream().allMatch(c -> test(c, ctx) != c.invert);
            case ANY -> list.stream().anyMatch(c -> test(c, ctx) != c.invert);
        };
    }

    private boolean test(ConditionInstance instance, ActionContext ctx) {
        ConditionType type = conditions.get(instance.typeId);
        if (type == null) {
            LOGGER.warn("Unknown condition type '{}' - treated as false", instance.typeId);
            return false;
        }
        try {
            return type.test(ctx, instance.params);
        } catch (Exception e) {
            LOGGER.warn("Condition '{}' failed - treated as false", instance.typeId, e);
            return false;
        }
    }

    public ActionContext context(Player player, Instance instance) {
        return new ActionContext(this, player, instance, instance != null ? houses.apply(instance) : null);
    }

    public void setStats(StatService s) { this.stats = s; }
    public StatService stats() { return stats; }
    public void setFunctions(FunctionResolver f) { this.functions = f; }
    public FunctionResolver functions() { return functions; }
    public void setDialogue(DialogueService d) { this.dialogue = d; }
    public DialogueService dialogue() { return dialogue; }
    public void setGui(GuiService g) { this.gui = g; }
    public GuiService gui() { return gui; }
    public void setParticles(ParticleService p) { this.particles = p; }
    public ParticleService particles() { return particles; }
    public void setBoard(BoardService b) { this.board = b; }
    public BoardService board() { return board; }
    public void setCinematics(CinematicService c) { this.cinematics = c; }
    public CinematicService cinematics() { return cinematics; }
    public RoleQuery roles() { return roles; }
    public void setRegions(RegionQuery r) { this.regions = r; }
    public RegionQuery regions() { return regions; }
    public void setHouses(Function<Instance, House> resolver) { this.houses = resolver; }
}
