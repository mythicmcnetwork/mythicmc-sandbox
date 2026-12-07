package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import net.minestom.server.item.Material;

import java.util.List;

public final class OpenDialogueAction extends Action {

    public OpenDialogueAction() {
        super("open_dialogue", "open-dialogue-action.display-name", Material.OAK_HANGING_SIGN,
                () -> List.of(ParamSpec.dialogue("dialogue", label("open-dialogue-action.param.dialogue"))),
                player((ctx, player, p) -> {
                    String id = Params.str(p, "dialogue", "").trim();
                    if (!id.isEmpty()) {
                        ctx.dialogue().open(player, ctx.house(), id, ctx);
                    }
                }));
    }
}
