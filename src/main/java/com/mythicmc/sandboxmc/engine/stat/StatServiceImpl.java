package com.mythicmc.sandboxmc.engine.stat;

import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.StatService;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scope is a house (<owner>-<slot>) or a shared world (world-<id>), picked from the ActionContext, so stats
 * work for an NPC in a shared world as in a house. The first touch of a key registers %stat_<key>%,
 * %gstat_<key>%, %stat_rank_<key>% and %stat_top_value_<key>% with Placeholders for scoreboards, tab and
 * holograms.
 */
public final class StatServiceImpl implements StatService {

    // The literal "%g" prefix means a stat pattern never matches inside a gstat token, so pass order
    // doesn't matter.
    private static final Pattern STAT = Pattern.compile("%stat_([a-zA-Z0-9_]+)%");
    private static final Pattern GSTAT = Pattern.compile("%gstat_([a-zA-Z0-9_]+)%");

    /**
     * Leaderboard-entry tokens (%stat_top_<n>_<key>%) per key; the leaderboard hologram preset shows this
     * many rows, keep the two in step.
     */
    public static final int LEADERBOARD_LINES = 10;

    private final StatStore store;
    private final HouseManager houses;
    private final Set<String> registered = ConcurrentHashMap.newKeySet();

    private Function<Instance, String> worldScope = instance -> null;

    public StatServiceImpl(StatStore store, HouseManager houses) {
        this.store = store;
        this.houses = houses;
    }

    public void setWorldStats(Function<Instance, String> resolver) {
        this.worldScope = resolver != null ? resolver : (instance -> null);
    }

    private static String houseScope(House house) {
        return house == null || !house.dataActive() ? null : house.owner() + "-" + house.slot();
    }

    private String scope(ActionContext ctx) {
        if (ctx.house() != null) {
            return houseScope(ctx.house());
        }
        return ctx.instance() == null ? null : worldScope.apply(ctx.instance());
    }

    private String scopeForPlayer(Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house != null) {
            return houseScope(house);
        }
        return player.getInstance() == null ? null : worldScope.apply(player.getInstance());
    }

    // Resolve house validity under the archive/forget monitor: a queued op must not retain a stale scope
    // and recreate deleted data.

    @Override
    public double get(UUID player, House house, String key, double def) {
        synchronized (store) {
            return store.getPlayer(player, houseScope(house), key, def);
        }
    }

    @Override
    public double getGlobal(House house, String key, double def) {
        synchronized (store) {
            return store.getGlobal(houseScope(house), key, def);
        }
    }

    @Override
    public void set(UUID player, House house, String key, double value) {
        synchronized (store) {
            store.setPlayer(player, houseScope(house), key, value);
            ensureRegistered(key);
        }
    }

    @Override
    public void setGlobal(House house, String key, double value) {
        synchronized (store) {
            store.setGlobal(houseScope(house), key, value);
            ensureRegistered(key);
        }
    }

    @Override
    public void add(UUID player, House house, String key, double delta) {
        synchronized (store) {
            set(player, house, key, get(player, house, key, 0) + delta);
        }
    }

    @Override
    public void addGlobal(House house, String key, double delta) {
        synchronized (store) {
            setGlobal(house, key, getGlobal(house, key, 0) + delta);
        }
    }

    @Override
    public void setStat(ActionContext ctx, String key, double value) {
        synchronized (store) {
            if (ctx.player() == null) {
                return;
            }
            store.setPlayer(ctx.player().getUuid(), scope(ctx), key, value);
            ensureRegistered(key);
        }
    }

    @Override
    public void addStat(ActionContext ctx, String key, double delta) {
        synchronized (store) {
            setStat(ctx, key, getStat(ctx, key, 0) + delta);
        }
    }

    @Override
    public double getStat(ActionContext ctx, String key, double def) {
        synchronized (store) {
            return ctx.player() == null ? def : store.getPlayer(ctx.player().getUuid(), scope(ctx), key, def);
        }
    }

    @Override
    public void setGlobalStat(ActionContext ctx, String key, double value) {
        synchronized (store) {
            store.setGlobal(scope(ctx), key, value);
            ensureRegistered(key);
        }
    }

    @Override
    public void addGlobalStat(ActionContext ctx, String key, double delta) {
        synchronized (store) {
            setGlobalStat(ctx, key, getGlobalStat(ctx, key, 0) + delta);
        }
    }

    @Override
    public double getGlobalStat(ActionContext ctx, String key, double def) {
        synchronized (store) {
            return store.getGlobal(scope(ctx), key, def);
        }
    }

    @Override
    public String resolve(ActionContext ctx, String text) {
        synchronized (store) {
            if (text == null || text.indexOf('%') < 0) {
                return text;
            }
            String scope = scope(ctx);
            UUID player = ctx.player() != null ? ctx.player().getUuid() : null;
            String out = replace(GSTAT, text, key -> format(store.getGlobal(scope, key, 0)));
            out = replace(STAT, out, key -> format(player == null ? 0 : store.getPlayer(player, scope, key, 0)));
            return out;
        }
    }

    @Override
    public Set<String> keys(House house) {
        synchronized (store) {
            return store.allKeys(houseScope(house));
        }
    }

    @Override
    public List<Map.Entry<UUID, Double>> topPlayers(House house, String key, int n) {
        synchronized (store) {
            return store.topPlayers(houseScope(house), key, n);
        }
    }

    @Override
    public Map<UUID, Double> leaderboard(House house, String key) {
        synchronized (store) {
            return store.playerValues(houseScope(house), key);
        }
    }

    @Override
    public void deleteKey(House house, String key) {
        synchronized (store) {
            store.deleteKey(houseScope(house), key);
        }
    }

    @Override
    public void ensureRegistered(String key) {
        if (!registered.add(key)) {
            return;
        }
        Placeholders.register("stat_" + key, Strings.text("engine.stat.stat-service-impl.placeholder.stat", "key", key),
                p -> format(store.getPlayer(p.getUuid(), scopeForPlayer(p), key, 0)));
        Placeholders.register("gstat_" + key, Strings.text("engine.stat.stat-service-impl.placeholder.gstat", "key", key),
                p -> format(store.getGlobal(scopeForPlayer(p), key, 0)));
        Placeholders.register("stat_rank_" + key,
                Strings.text("engine.stat.stat-service-impl.placeholder.rank", "key", key), p -> {
            List<Map.Entry<UUID, Double>> ranked = store.topPlayers(scopeForPlayer(p), key, 0);
            for (int i = 0; i < ranked.size(); i++) {
                if (p.getUuid().equals(ranked.get(i).getKey())) {
                    return Integer.toString(i + 1);
                }
            }
            return "-";
        });
        Placeholders.register("stat_top_value_" + key,
                Strings.text("engine.stat.stat-service-impl.placeholder.top-value", "key", key), p -> {
            List<Map.Entry<UUID, Double>> top = store.topPlayers(scopeForPlayer(p), key, 1);
            return top.isEmpty() ? "0" : format(top.get(0).getValue());
        });
        // %stat_top_<n>_<key>% is the whole "#n name value" row, blank when nobody holds that rank (so a
        // fixed-height hologram collapses its tail). n is always numeric, so no clash with
        // %stat_top_value_<key>%. The value is forced white to read apart from the row's colour.
        for (int rank = 1; rank <= LEADERBOARD_LINES; rank++) {
            int n = rank;
            Placeholders.register("stat_top_" + n + "_" + key,
                    Strings.text("engine.stat.stat-service-impl.placeholder.top-n", "n", n, "key", key), p -> {
                List<Map.Entry<UUID, Double>> top = store.topPlayers(scopeForPlayer(p), key, n);
                if (top.size() < n) {
                    return "";
                }
                Map.Entry<UUID, Double> entry = top.get(n - 1);
                return Strings.text("engine.stat.stat-service-impl.leaderboard-row", "rank", n,
                        "name", NameCache.nameNow(entry.getKey()), "value", format(entry.getValue()));
            });
        }
    }

    private static String replace(Pattern pattern, String text, Function<String, String> resolver) {
        Matcher m = pattern.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(resolver.apply(m.group(1))));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String format(double d) {
        if (d == Math.rint(d) && !Double.isInfinite(d)) {
            return Long.toString((long) d);
        }
        return Double.toString(d);
    }
}
