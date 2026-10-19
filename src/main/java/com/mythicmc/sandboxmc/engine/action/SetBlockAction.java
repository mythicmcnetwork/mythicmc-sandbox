package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.List;

public final class SetBlockAction implements ActionType {

    @Override
    public String id() {
        return "set_block";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-block-action.name");
    }

    @Override
    public Material icon() {
        return Material.GRASS_BLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.intg("x", Strings.text("engine.action.set-block-action.param.x"), 0)
                        .coord(ParamSpec.Coord.BLOCK_X),
                ParamSpec.intg("y", Strings.text("engine.action.set-block-action.param.y"), 64)
                        .coord(ParamSpec.Coord.BLOCK_Y),
                ParamSpec.intg("z", Strings.text("engine.action.set-block-action.param.z"), 0)
                        .coord(ParamSpec.Coord.BLOCK_Z),
                ParamSpec.material("block", Strings.text("engine.action.set-block-action.param.block"),
                        "minecraft:stone"));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return;
        }
        Block block = Block.fromKey(Params.str(params, "block", "minecraft:stone"));
        if (block == null) {
            return;
        }
        instance.setBlock(
                Params.intg(params, "x", 0),
                Params.intg(params, "y", 64),
                Params.intg(params, "z", 0),
                block);
    }
}
