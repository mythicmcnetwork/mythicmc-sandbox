package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * resolve expands the stat placeholders (%stat_x%, %gstat_x%) and runs before the general placeholder pass.
 */
public interface StatService {

    double get(UUID player, House house, String key, double def);

    double getGlobal(House house, String key, double def);

    void set(UUID player, House house, String key, double value);

    void setGlobal(House house, String key, double value);

    void add(UUID player, House house, String key, double delta);

    void addGlobal(House house, String key, double delta);

    // Scope-aware: in a house these read that house's stats, in a shared world the world's own scope.

    void setStat(ActionContext ctx, String key, double value);

    void addStat(ActionContext ctx, String key, double delta);

    double getStat(ActionContext ctx, String key, double def);

    void setGlobalStat(ActionContext ctx, String key, double value);

    void addGlobalStat(ActionContext ctx, String key, double delta);

    double getGlobalStat(ActionContext ctx, String key, double def);

    String resolve(ActionContext ctx, String text);

    Set<String> keys(House house);

    List<Map.Entry<UUID, Double>> topPlayers(House house, String key, int n);

    Map<UUID, Double> leaderboard(House house, String key);

    void deleteKey(House house, String key);

    void ensureRegistered(String key);

    static StatService noop() {
        return new StatService() {
            @Override public double get(UUID player, House house, String key, double def) { return def; }
            @Override public double getGlobal(House house, String key, double def) { return def; }
            @Override public void set(UUID player, House house, String key, double value) { }
            @Override public void setGlobal(House house, String key, double value) { }
            @Override public void add(UUID player, House house, String key, double delta) { }
            @Override public void addGlobal(House house, String key, double delta) { }
            @Override public void setStat(ActionContext ctx, String key, double value) { }
            @Override public void addStat(ActionContext ctx, String key, double delta) { }
            @Override public double getStat(ActionContext ctx, String key, double def) { return def; }
            @Override public void setGlobalStat(ActionContext ctx, String key, double value) { }
            @Override public void addGlobalStat(ActionContext ctx, String key, double delta) { }
            @Override public double getGlobalStat(ActionContext ctx, String key, double def) { return def; }
            @Override public String resolve(ActionContext ctx, String text) { return text; }
            @Override public Set<String> keys(House house) { return Set.of(); }
            @Override public List<Map.Entry<UUID, Double>> topPlayers(House house, String key, int n) { return List.of(); }
            @Override public Map<UUID, Double> leaderboard(House house, String key) { return Map.of(); }
            @Override public void deleteKey(House house, String key) { }
            @Override public void ensureRegistered(String key) { }
        };
    }
}
