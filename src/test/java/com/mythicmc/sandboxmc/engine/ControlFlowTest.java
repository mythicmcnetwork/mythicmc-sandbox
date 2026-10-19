package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.action.DelayAction;
import com.mythicmc.sandboxmc.engine.action.ForEachPlayerAction;
import com.mythicmc.sandboxmc.engine.action.IfAction;
import com.mythicmc.sandboxmc.engine.action.RepeatAction;
import com.mythicmc.sandboxmc.engine.action.SetVarAction;
import com.mythicmc.sandboxmc.engine.action.StopAction;
import com.mythicmc.sandboxmc.engine.condition.ExpressionCondition;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Control-flow actions through the real {@link Engine}, notably {@code stop} propagating out of a nested block to end the
 * whole behaviour. No server: the context has a null player.
 */
class ControlFlowTest {

    private record LogAction(List<String> log) implements ActionType {
        @Override public String id() { return "log"; }
        @Override public String displayName() { return "Log"; }
        @Override public Material icon() { return Material.STONE; }
        @Override public List<ParamSpec> params() { return List.of(ParamSpec.str("tag", "Tag", "")); }
        @Override public void execute(ActionContext ctx, JsonObject params) {
            log.add(ctx.resolve(params.get("tag").getAsString()));
        }
    }

    private static Engine engine(List<String> log) {
        Engine engine = new Engine();
        engine.registerAction(new LogAction(log));
        engine.registerAction(new IfAction());
        engine.registerAction(new RepeatAction());
        engine.registerAction(new ForEachPlayerAction());
        engine.registerAction(new DelayAction());
        engine.registerAction(new StopAction());
        engine.registerAction(new SetVarAction());
        engine.registerCondition(new ExpressionCondition());
        return engine;
    }

    private static ActionInstance log(String tag) {
        JsonObject p = new JsonObject();
        p.addProperty("tag", tag);
        return new ActionInstance("log", p);
    }

    private static ConditionInstance expr(String e) {
        JsonObject p = new JsonObject();
        p.addProperty("expr", e);
        return new ConditionInstance("expression", p, false);
    }

    private static ActionInstance ifAction(String condExpr, List<ActionInstance> then, List<ActionInstance> els) {
        JsonObject p = new JsonObject();
        NestedList.writeConditions(p, "conditions", List.of(expr(condExpr)));
        NestedList.writeActions(p, "then", then);
        NestedList.writeActions(p, "else", els);
        return new ActionInstance("if", p);
    }

    @Test
    void ifBranchesOnCondition() {
        List<String> log = new ArrayList<>();
        Engine engine = engine(log);
        ActionContext ctx = engine.context(null, null);

        engine.run(List.of(ifAction("1 == 1", List.of(log("then")), List.of(log("else")))), ctx);
        assertEquals(List.of("then"), log);

        log.clear();
        engine.run(List.of(ifAction("1 == 2", List.of(log("then")), List.of(log("else")))), ctx);
        assertEquals(List.of("else"), log);
    }

    @Test
    void repeatRunsBodyWithIndexVariable() {
        List<String> log = new ArrayList<>();
        Engine engine = engine(log);
        ActionContext ctx = engine.context(null, null);

        JsonObject p = new JsonObject();
        p.addProperty("times", "3");
        NestedList.writeActions(p, "body", List.of(log("i=%var_index%")));
        engine.run(List.of(new ActionInstance("repeat", p)), ctx);

        assertEquals(List.of("i=0", "i=1", "i=2"), log);
    }

    @Test
    void setVarFlowsIntoLaterCondition() {
        List<String> log = new ArrayList<>();
        Engine engine = engine(log);
        ActionContext ctx = engine.context(null, null);

        JsonObject setVar = new JsonObject();
        setVar.addProperty("name", "gold");
        setVar.addProperty("value", "3 + 4");
        List<ActionInstance> program = List.of(
                new ActionInstance("set_var", setVar),
                ifAction("%var_gold% >= 5", List.of(log("rich")), List.of(log("poor"))));

        engine.run(program, ctx);
        assertEquals(List.of("rich"), log);
    }

    @Test
    void stopEndsListAndUnwindsNestedBlock() {
        List<String> log = new ArrayList<>();
        Engine engine = engine(log);
        ActionContext ctx = engine.context(null, null);

        // stop inside the then-block must skip the rest of the block AND the trailing top-level log.
        List<ActionInstance> program = List.of(
                ifAction("1 == 1",
                        List.of(log("x"), new ActionInstance("stop", new JsonObject()), log("y")),
                        List.of()),
                log("z"));

        engine.run(program, ctx);
        assertEquals(List.of("x"), log);
    }
}
