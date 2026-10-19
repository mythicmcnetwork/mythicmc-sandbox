package com.mythicmc.sandboxmc.schedule;

import net.minestom.server.event.instance.InstanceUnregisterEvent;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Once-a-second tick-thread loop running a house's Schedules with no acting player (context player is
 * null), so it suits house-wide actions. Only houses with someone inside are processed. Each function run
 * is wrapped so one broken function never kills the loop.
 */
public final class HouseScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseScheduler.class);
    private static final int PERIOD_TICKS = 20;

    private static Engine engine;
    private static HouseManager houses;
    private static ScheduleStore store;

    // Seconds since the loop started.
    private static long seconds;
    private static final Map<UUID, Integer> PREV_DAY = new ConcurrentHashMap<>();

    private HouseScheduler() {
    }

    public static void start(Engine e, HouseManager h, ScheduleStore s) {
        engine = e;
        houses = h;
        store = s;
        // An unloaded house (deleted with someone inside) never reaches the empty branch in tick().
        MinecraftServer.getGlobalEventHandler().addListener(InstanceUnregisterEvent.class,
                event -> PREV_DAY.remove(event.getInstance().getUuid()));
        MinecraftServer.getSchedulerManager()
                .buildTask(HouseScheduler::tick)
                .repeat(TaskSchedule.tick(PERIOD_TICKS))
                .schedule();
    }

    private static void tick() {
        if (engine == null) {
            return;
        }
        seconds++;
        for (House house : houses.loadedHouses()) {
            Instance instance = house.instance();
            if (instance == null || instance.getPlayers().isEmpty()) {
                // Nobody home: skip, and drop the day-time baseline so it reseeds on return (also frees the
                // entry of an unloaded house).
                if (instance != null) {
                    PREV_DAY.remove(instance.getUuid());
                }
                continue;
            }
            List<Schedule> schedules = store.get(house);
            if (schedules.isEmpty()) {
                continue;
            }
            int curDay = Math.floorMod(instance.getTime(), 24000);
            Integer prevDay = PREV_DAY.put(instance.getUuid(), curDay);
            for (Schedule schedule : List.copyOf(schedules)) { // copy: the editor may mutate the list
                if (!schedule.enabled || schedule.function == null || schedule.function.isBlank()) {
                    continue;
                }
                boolean due = schedule.isDaily()
                        ? prevDay != null && crossed(prevDay, curDay, schedule.dayTimeSafe())
                        : seconds % schedule.intervalSecondsSafe() == 0;
                if (due) {
                    run(house, schedule);
                }
            }
        }
    }

    /** Handles the midnight wrap. */
    private static boolean crossed(int prev, int cur, int target) {
        if (prev == cur) {
            return false; // time not advancing (e.g. LOCK_TIME): a daily schedule cannot fire
        }
        if (prev < cur) {
            return target > prev && target <= cur;
        }
        return target > prev || target <= cur; // wrapped past 24000
    }

    private static void run(House house, Schedule schedule) {
        try {
            ActionContext ctx = engine.context(null, house.instance());
            engine.functions().run(house, schedule.function, ctx);
        } catch (RuntimeException e) {
            LOGGER.warn("Scheduled function '{}' failed: {}", schedule.function, e.getMessage());
        }
    }
}
