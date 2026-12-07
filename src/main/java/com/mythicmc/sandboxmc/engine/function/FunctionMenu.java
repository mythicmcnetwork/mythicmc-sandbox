package com.mythicmc.sandboxmc.engine.function;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.BodyMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.schedule.ScheduleStore;
import com.mythicmc.sandboxmc.schedule.SchedulesMenu;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;

public final class FunctionMenu extends BodyMenu {

    private final FunctionStore store;

    public FunctionMenu(Engine engine, FunctionStore store, House house, String name, Consumer<Player> back) {
        super("engine.function.function-menu", ChestSize.FIVE, engine, house, name, back);
        this.store = store;
    }

    @Override
    protected void registerButtons() {
        editButton(12, Material.WRITABLE_BOOK, "#c792ea"); // amethyst - the function theme
        button(13, Material.FIREWORK_ROCKET, TEST, "test", p -> run(p, "test-run"));
        button(14, Material.CLOCK, "#f5a05c", "schedules", this::openSchedules); // amber - on a timer
        registerCommon(21, 22, 23);
    }

    @Override protected List<ActionInstance> body() { return store.get(house, name); }
    @Override protected boolean rename(String to) { return store.rename(house, name, to); }
    @Override protected boolean duplicate(String to) { return store.duplicate(house, name, to); }
    @Override protected BodyMenu named(String to) { return new FunctionMenu(engine, store, house, to, back); }

    @Override
    protected void delete(Player player) {
        store.delete(house, name);
        AuditLog.record(house, player, AuditAction.FUNCTION_DELETED, name, null);
    }

    private void openSchedules(Player player) {
        ScheduleStore schedules = SandboxServices.schedules();
        if (schedules == null) {
            Sounds.fail(player);
            return;
        }
        new SchedulesMenu(engine, house, schedules, name, this::reopen).open(player);
    }
}
