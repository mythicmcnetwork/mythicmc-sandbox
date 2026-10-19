package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Both sides are resolved. Numeric comparison if both parse as numbers, else case-insensitive string
 * comparison (ordering operators go lexicographic).
 */
public final class PlaceholderCompareCondition implements ConditionType {

    @Override
    public String id() {
        return "placeholder_compare";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.placeholder-compare-condition.name");
    }

    @Override
    public Material icon() {
        return Material.PAPER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("placeholder",
                        Strings.text("engine.condition.placeholder-compare-condition.param.placeholder"),
                        "%player_name%"),
                ParamSpec.enom("op", Strings.text("engine.condition.placeholder-compare-condition.param.op"),
                        "==", CompareOp.SYMBOLS),
                ParamSpec.str("value",
                        Strings.text("engine.condition.placeholder-compare-condition.param.value"), ""));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        String placeholder = Params.str(params, "placeholder", "");
        if (placeholder.isBlank()) {
            return false;
        }
        String op = Params.str(params, "op", "==");
        String left = ctx.resolve(placeholder).trim();
        String right = ctx.resolve(Params.str(params, "value", "")).trim();

        Double leftNum = parse(left);
        Double rightNum = parse(right);
        if (leftNum != null && rightNum != null) {
            return CompareOp.compare(leftNum, op, rightNum);
        }
        int cmp = left.compareToIgnoreCase(right);
        return switch (op == null ? "==" : op) {
            case ">=" -> cmp >= 0;
            case ">" -> cmp > 0;
            case "<=" -> cmp <= 0;
            case "<" -> cmp < 0;
            case "!=" -> cmp != 0;
            default -> cmp == 0;
        };
    }

    private static Double parse(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
