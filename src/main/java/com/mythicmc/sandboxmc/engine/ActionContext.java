package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.moderation.TextFilter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Immutable: with* return copies, so one context can be re-targeted per recipient. */
public final class ActionContext {

    private static final Logger LOGGER = LoggerFactory.getLogger(ActionContext.class);

    private final Engine engine;
    private final Player player;       // nullable
    private final Instance instance;   // nullable
    private final House house;         // nullable
    private final Map<String, Object> data;
    // Shared by reference across all copies so nested, delayed and call_function runs draw one budget.
    private final RunBudget budget;
    // Set by foreach_player when re-aimed at another player; see mayAffectTargetPersistentState().
    private final boolean foreachTarget;
    private final BooleanSupplier visitScope;
    private final boolean deferred;

    public ActionContext(Engine engine, Player player, Instance instance, House house) {
        this(engine, player, instance, house, new HashMap<>(), new RunBudget(), false, engine.visitScope(player, instance), false);
    }

    private ActionContext(Engine engine, Player player, Instance instance, House house,
                          Map<String, Object> data, RunBudget budget, boolean foreachTarget,
                          BooleanSupplier visitScope, boolean deferred) {
        this.engine = engine;
        this.player = player;
        this.instance = instance;
        this.house = house;
        this.data = data;
        this.budget = budget;
        this.foreachTarget = foreachTarget;
        this.visitScope = visitScope;
        this.deferred = deferred;
    }

    public RunBudget budget() {
        return budget;
    }

    public Engine engine() {
        return engine;
    }

    public Player player() {
        return player;
    }

    public Instance instance() {
        return instance;
    }

    public House house() {
        return house;
    }

    public StatService stats() {
        return engine.stats();
    }

    public FunctionResolver functions() {
        return engine.functions();
    }

    public DialogueService dialogue() {
        return engine.dialogue();
    }

    public GuiService gui() {
        return engine.gui();
    }

    public ParticleService particles() {
        return engine.particles();
    }

    public BoardService board() {
        return engine.board();
    }

    public CinematicService cinematics() {
        return engine.cinematics();
    }

    public RoleQuery roles() {
        return engine.roles();
    }

    public RegionQuery regions() {
        return engine.regions();
    }

    public Object data(String key) {
        return data.get(key);
    }

    // Local variables: fire-scoped, set by set_var, read as %var_name%. Stored as strings in the data bag,
    // and copied (not shared back) across a call_function boundary.

    private static final String VAR_PREFIX = "var:";
    private static final Pattern VAR_TOKEN = Pattern.compile("%var_([A-Za-z0-9_]+)%");

    public void setVar(String name, String value) {
        if (name == null || name.isBlank()) {
            return;
        }
        if (value == null) {
            data.remove(VAR_PREFIX + name);
        } else {
            // Guard before storing so a doubling concat loop can't OOM.
            data.put(VAR_PREFIX + name, budget.guardString(value));
        }
    }

    public String getVar(String name) {
        Object v = data.get(VAR_PREFIX + name);
        return v == null ? "" : v.toString();
    }

    /**
     * Expands only %var_x%. Board lines are drawn later, when fire-scoped vars would read empty, while
     * %online% and %stat_x% must stay live.
     */
    public String expandVars(String raw) {
        if (raw.indexOf("%var_") < 0) {
            return raw;
        }
        Matcher m = VAR_TOKEN.matcher(raw);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(out, Matcher.quoteReplacement(getVar(m.group(1))));
        }
        m.appendTail(out);
        return out.toString();
    }

    public ActionContext withPlayer(Player newPlayer) {
        BooleanSupplier targetScope = engine.visitScope(newPlayer, instance);
        return new ActionContext(engine, newPlayer, instance, house, new HashMap<>(data), budget, foreachTarget,
                () -> visitScope.getAsBoolean() && targetScope.getAsBoolean(), deferred);
    }

    public ActionContext withForeachTarget(Player target) {
        BooleanSupplier targetScope = engine.visitScope(target, instance);
        return new ActionContext(engine, target, instance, house, new HashMap<>(data), budget, true,
                () -> visitScope.getAsBoolean() && targetScope.getAsBoolean(), deferred);
    }

    public ActionContext withData(String key, Object value) {
        Map<String, Object> copy = new HashMap<>(data);
        copy.put(key, value);
        return new ActionContext(engine, player, instance, house, copy, budget, foreachTarget, visitScope, deferred);
    }

    public ActionContext deferred() {
        return new ActionContext(engine, player, instance, house, data, budget, foreachTarget, visitScope, true);
    }

    boolean canRun() {
        return (house == null || house.dataActive()) && (!deferred || visitScope.getAsBoolean());
    }

    /**
     * False when foreach_player re-aimed the fire at a bystander who is not owner/trusted, so a script
     * can't wipe their persistent inventory or game mode. Never true for foreach targets in a shared
     * world.
     */
    public boolean mayAffectTargetPersistentState() {
        if (!foreachTarget) {
            return true;
        }
        if (player == null || house == null) {
            return false;
        }
        return house.owner().equals(player.getUuid()) || house.members().isMember(player.getUuid());
    }

    public String resolve(String raw) {
        if (raw == null) {
            return "";
        }
        String out = expandVars(raw);
        out = stats().resolve(this, out);
        out = player != null ? Placeholders.setPlaceholders(player, out) : Placeholders.setPlaceholders(out);
        // Cap so many %var% copies can't blow up memory.
        return budget.guardString(out);
    }

    /** Null when the TextFilter blocks it; checks the final text and the raw template. */
    public Component render(String raw) {
        Component out = Text.color(resolve(raw));
        return blocked(raw, out) ? null : out;
    }

    public String resolveShown(String raw) {
        String text = resolve(raw);
        return blocked(raw, Text.color(text)) ? null : text;
    }

    public String expandVarsShown(String raw) {
        String text = expandVars(raw);
        return blocked(raw, Text.color(text)) ? null : text;
    }

    private boolean blocked(String raw, Component out) {
        if (!TextFilter.blocks(raw) && !TextFilter.blocks(PlainTextComponentSerializer.plainText().serialize(out))) {
            return false;
        }
        LOGGER.info("Blocked script text in house {}#{} (player {})", house == null ? "none" : house.owner(),
                house == null ? 0 : house.slot(), player == null ? "none" : player.getUsername());
        return true;
    }
}
