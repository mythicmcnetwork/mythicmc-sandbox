package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.BooleanSupplier;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;

/**
 * Services are injected via setters and default to no-ops. Maps are read-only after boot, so lookups are
 * lock-free.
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
    private RoleQuery roles = RoleQuery.ownerOnly();
    private RegionQuery regions = RegionQuery.none();
    private Function<Instance, House> houses = instance -> null;

    private final Map<UUID, Visit> visits = new ConcurrentHashMap<>();

    private static final class Visit {
        final Instance instance;
        volatile boolean active = true;
        Visit(Instance instance) { this.instance = instance; }
    }

    /** A departure permanently revokes delayed work, even if the player returns before it is due. */
    public void registerLifecycle(GlobalEventHandler events) {
        // AddEntityToInstanceEvent is cancellable and fires before departure; renew only once spawning
        // completes.
        events.addListener(PlayerSpawnEvent.class, event -> {
            visits.compute(event.getPlayer().getUuid(), (id, previous) -> {
                if (previous != null && previous.active && previous.instance == event.getInstance()) return previous;
                if (previous != null) previous.active = false;
                return new Visit(event.getInstance());
            });
        });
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
            if (previous == null) return new Visit(instance);
            if (previous.instance != instance) {
                previous.active = false;
                return new Visit(instance);
            }
            return previous;
        });
        return () -> visit.active && visit.instance == instance && player.getInstance() == instance;
    }

    public void registerAction(ActionType type) {
        actions.put(type.id(), type);
    }

    public void registerCondition(ConditionType type) {
        conditions.put(type.id(), type);
    }

    public void registerTrigger(TriggerType type) {
        triggers.put(type.id(), type);
    }

    public ActionType action(String id) {
        return actions.get(id);
    }

    public ConditionType condition(String id) {
        return conditions.get(id);
    }

    public TriggerType trigger(String id) {
        return triggers.get(id);
    }

    public Collection<ActionType> actions() {
        return actions.values();
    }

    public Collection<ConditionType> conditions() {
        return conditions.values();
    }

    public Collection<TriggerType> triggers() {
        return triggers.values();
    }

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
            // Caught here so it can never escape into the Minestom tick loop.
            LOGGER.warn("Behaviour stopped: control flow nested too deep");
        } catch (Throwable t) {
            // Last resort: an Error (e.g. OOM) from a pathological behaviour must not take the tick down.
            LOGGER.error("Behaviour crashed and was stopped", t);
        }
    }

    /**
     * Call_function boundary: stop ends only the function, but RunAbort/Throwable propagate to the top-
     * level run so a runaway unwinds once, not per nesting level.
     */
    public void runFunction(List<ActionInstance> list, ActionContext ctx) {
        run0(list, ctx, false);
    }

    /**
     * Runs a control-flow body so a StopSignal propagates to the enclosing block instead of being swallowed
     * here.
     */
    public void runNested(List<ActionInstance> list, ActionContext ctx) {
        run0(list, ctx, true);
    }

    private void run0(List<ActionInstance> list, ActionContext ctx, boolean propagateStop) {
        if (list == null || list.isEmpty()) {
            return;
        }
        // The outermost run0 on this thread times the fire and charges it to the house clock.
        Fire fire = FIRE.get();
        boolean outer = fire.depth == 0;
        if (outer) {
            fire.clock = ctx.house() == null ? null : ctx.house().engineClock();
            fire.start = System.nanoTime();
        }
        fire.depth++;
        try {
            runSteps(list, ctx, propagateStop, fire);
        } finally {
            fire.depth--;
            if (outer && fire.clock != null) {
                fire.clock.charge(fire.start, System.nanoTime());
                fire.clock = null;
            }
        }
    }

    private static final class Fire {
        int depth;
        long start;
        HouseClock clock;
    }

    private static final ThreadLocal<Fire> FIRE = ThreadLocal.withInitial(Fire::new);

    private void runSteps(List<ActionInstance> list, ActionContext ctx, boolean propagateStop, Fire fire) {
        for (ActionInstance instance : list) {
            if (!ctx.canRun()) return;
            // Counted before the try so the RunAbort is not mistaken for a normal action failure below.
            // This bounds nested repeat/foreach, whose product is otherwise uncapped.
            ctx.budget().step();
            if (fire.clock != null && (ctx.budget().steps() & 15) == 0
                    && fire.clock.over(fire.start, System.nanoTime())) {
                if (fire.clock.shouldWarn(System.nanoTime())) {
                    LOGGER.warn("House {}#{} over its engine time {} ticks running; stopping a fire (logged once a minute)",
                            ctx.house().owner(), ctx.house().slot(), HouseClock.STRIKES);
                    Player owner = net.minestom.server.MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(ctx.house().owner());
                    if (owner != null) {
                        com.mythicmc.sandboxmc.text.Msg.cant(owner, com.mythicmc.sandboxmc.text.Strings.text("engine.over-time"));
                    }
                }
                throw new RunAbort("house engine time exceeded " + HouseClock.BUDGET_NANOS / 1_000_000
                        + " ms this tick - stopped a behaviour that would lag the server");
            }
            ActionType type = actions.get(instance.typeId);
            if (type == null) {
                LOGGER.warn("Unknown action type '{}' - skipped", instance.typeId);
                continue;
            }
            try {
                type.execute(ctx, instance.params);
            } catch (StopSignal stop) {
                if (propagateStop) {
                    throw stop;
                }
                return;
            } catch (RunAbort abort) {
                throw abort;      // budget blown: never swallow it as an action failure, unwind to the top
            } catch (Exception e) {
                LOGGER.warn("Action '{}' failed", instance.typeId, e);
            }
        }
    }

    /** An empty list passes; a missing or throwing condition counts as false. */
    public boolean testAll(List<ConditionInstance> list, ActionContext ctx, MatchMode mode) {
        if (list == null || list.isEmpty()) {
            return true;
        }
        boolean anyPassed = false;
        for (ConditionInstance instance : list) {
            ConditionType type = conditions.get(instance.typeId);
            boolean result;
            if (type == null) {
                LOGGER.warn("Unknown condition type '{}' - treated as false", instance.typeId);
                result = false;
            } else {
                try {
                    result = type.test(ctx, instance.params);
                } catch (Exception e) {
                    LOGGER.warn("Condition '{}' failed - treated as false", instance.typeId, e);
                    result = false;
                }
            }
            if (instance.invert) {
                result = !result;
            }
            if (mode == MatchMode.ALL) {
                if (!result) {
                    return false;
                }
            } else if (result) {
                anyPassed = true;
            }
        }
        return mode == MatchMode.ALL || anyPassed;
    }

    public ActionContext context(Player player, Instance instance) {
        House house = instance != null ? houses.apply(instance) : null;
        return new ActionContext(this, player, instance, house);
    }

    public void setStats(StatService s) {
        this.stats = s != null ? s : StatService.noop();
    }

    public StatService stats() {
        return stats;
    }

    public void setFunctions(FunctionResolver f) {
        this.functions = f != null ? f : FunctionResolver.noop();
    }

    public FunctionResolver functions() {
        return functions;
    }

    public void setDialogue(DialogueService d) {
        this.dialogue = d != null ? d : DialogueService.noop();
    }

    public DialogueService dialogue() {
        return dialogue;
    }

    public void setGui(GuiService g) {
        this.gui = g != null ? g : GuiService.noop();
    }

    public GuiService gui() {
        return gui;
    }

    public void setParticles(ParticleService p) {
        this.particles = p != null ? p : ParticleService.noop();
    }

    public ParticleService particles() {
        return particles;
    }

    public void setBoard(BoardService b) {
        this.board = b != null ? b : BoardService.noop();
    }

    public BoardService board() {
        return board;
    }

    public void setCinematics(CinematicService c) {
        this.cinematics = c != null ? c : CinematicService.noop();
    }

    public CinematicService cinematics() {
        return cinematics;
    }

    public RoleQuery roles() {
        return roles;
    }

    public void setRegions(RegionQuery r) {
        this.regions = r != null ? r : RegionQuery.none();
    }

    public RegionQuery regions() {
        return regions;
    }

    public void setHouses(Function<Instance, House> resolver) {
        this.houses = resolver != null ? resolver : (instance -> null);
    }
}
