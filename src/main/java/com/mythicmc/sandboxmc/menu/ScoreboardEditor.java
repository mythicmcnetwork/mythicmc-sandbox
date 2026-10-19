package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.house.BoardFunction;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.scoreboard.BoardScript;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

import java.util.List;

/**
 * Only opens on a board {@code BoardScript.read} can draw; once the owner puts real logic in the function it points
 * them at /functions instead of flattening their work.
 */
public final class ScoreboardEditor {

    private static HouseManager houses;

    public static void init(HouseManager houses) {
        ScoreboardEditor.houses = houses;
    }

    public static void open(Player player) {
        if (houses == null) {
            return;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor.not-in-house"));
            return;
        }
        if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor.not-owner"));
            return;
        }
        if (body(house) == null) {
            Msg.cant(player, Strings.text("menu.scoreboard-editor.scripted", "function", BoardFunction.FUNCTION));
            return;
        }
        new ScoreboardEditorMenu(house).open(player);
    }

    /**
     * Seeds the function first, so an owner opening the editor before anyone walked in still gets their existing board.
     */
    static BoardScript.Simple body(House house) {
        FunctionStore functions = SandboxServices.functionStore();
        if (functions == null) {
            return null;
        }
        functions.seedDefault(house, BoardFunction.FUNCTION, () -> BoardFunction.defaultBody(house));
        List<ActionInstance> body = functions.get(house, BoardFunction.FUNCTION);
        return BoardScript.read(body == null ? List.of() : body);
    }

    private ScoreboardEditor() {
    }
}
