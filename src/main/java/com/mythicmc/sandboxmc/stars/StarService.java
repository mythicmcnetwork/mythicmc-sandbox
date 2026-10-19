package com.mythicmc.sandboxmc.stars;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Star economy rules: weekly grant, donating to a sandbox, spending banked stars on plot tiers. Numbers live in {@link StarLadder}.
 * Player balances live in {@link StarStore}, a sandbox's bank and tier in its plot settings.
 */
public final class StarService {

    private final StarStore store;
    private com.mythicmc.sandboxmc.backup.BackupHooks backups;

    public StarService(StarStore store) {
        this.store = store;
    }

    /**
     * Set once at startup; left unset, upgrades take no backup first.
     */
    public void backups(com.mythicmc.sandboxmc.backup.BackupHooks hooks) {
        this.backups = hooks;
    }

    public int balanceOf(UUID player) {
        return store.balance(player);
    }

    /**
     * Call only on a first-ever visit, never for the owner in their own plot. Pays the owner's balance online or not; an online owner gets a notice.
     */
    public void rewardVisit(House house, Player visitor) {
        if (house == null || visitor == null || house.owner().equals(visitor.getUuid())) {
            return;
        }
        UUID ownerId = house.owner();
        int reward = StarLadder.VISIT_REWARD;
        if (reward <= 0) {
            return;
        }
        String sandbox = house.settings().name();
        var paid = store.rewardVisit(ownerId, visitor.getUuid(), reward);
        if (paid.isPresent()) {
            notifyVisit(ownerId, visitor.getUsername(), sandbox, reward, paid.getAsInt());
        }
    }

    private static void notifyVisit(UUID ownerId, String visitorName, String sandbox, int reward, int balance) {
        Player owner = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(ownerId);
        if (owner != null) {
            owner.scheduler().scheduleNextTick(() -> {
                Msg.success(owner, "<green><yellow>" + visitorName + "<green> visited <#fcca56>" + sandbox
                        + "<green>! +<#fcca56>" + reward + " Star" + (reward == 1 ? "" : "s")
                        + "<green> (balance: <#fcca56>" + balance + "<green>).");
            });
        }
    }

    public enum FeatureResult { OK, NOT_OWNER, NOT_ENOUGH, FAILED }

    /**
     * Owner only. Buying while featured extends from the current expiry rather than resetting it.
     */
    public CompletableFuture<FeatureResult> feature(Player owner, House house) {
        if (house == null || !house.owner().equals(owner.getUuid())) {
            return CompletableFuture.completedFuture(FeatureResult.NOT_OWNER);
        }
        if (!store.trySpend(owner.getUuid(), StarLadder.FEATURE_COST)) {
            return CompletableFuture.completedFuture(FeatureResult.NOT_ENOUGH);
        }
        // The debit reaches disk before the paid-for change, so a crash between them can lose stars, never mint them.
        store.save();
        long base = Math.max(System.currentTimeMillis(), house.settings().featuredUntil());
        house.settings().setFeaturedUntil(base + StarLadder.FEATURE_DURATION_MS);
        house.settings().save();
        return CompletableFuture.completedFuture(FeatureResult.OK);
    }

    public enum DonateResult { OK, INVALID, OWN_SANDBOX, NOT_ENOUGH }

    /**
     * Move personal stars into a sandbox's bank. You can't donate to your own sandbox.
     */
    public CompletableFuture<DonateResult> donate(Player from, House toHouse, int amount) {
        if (toHouse == null || amount <= 0) {
            return CompletableFuture.completedFuture(DonateResult.INVALID);
        }
        if (toHouse.owner().equals(from.getUuid())) {
            return CompletableFuture.completedFuture(DonateResult.OWN_SANDBOX);
        }
        if (!store.trySpend(from.getUuid(), amount)) {
            return CompletableFuture.completedFuture(DonateResult.NOT_ENOUGH);
        }
        // The debit reaches disk before the credit, so a crash between them can lose stars, never mint them.
        store.save();
        toHouse.settings().addStarBank(amount);
        toHouse.settings().save();
        return CompletableFuture.completedFuture(DonateResult.OK);
    }

    public enum UpgradeResult { OK, NOT_OWNER, MAXED, NOT_ENOUGH, CHANGED, FAILED }

    /**
     * Owner only. Fails changing nothing at the top tier or when the bank can't cover the price.
     */
    public CompletableFuture<UpgradeResult> upgradePlot(Player owner, House house) {
        if (house == null || !house.owner().equals(owner.getUuid())) {
            return CompletableFuture.completedFuture(UpgradeResult.NOT_OWNER);
        }
        int tier = house.settings().plotTier();
        if (!StarLadder.canUpgrade(tier)) {
            return CompletableFuture.completedFuture(UpgradeResult.MAXED);
        }
        int cost = StarLadder.costToUpgrade(tier);
        if (!house.settings().spendStarBank(cost)) {
            return CompletableFuture.completedFuture(UpgradeResult.NOT_ENOUGH);
        }
        // Best-effort snapshot before the resize rewrites the border; it must never be why a paid-for upgrade fails.
        if (backups != null) {
            backups.beforeRiskyChange(house, com.mythicmc.sandboxmc.backup.BackupReason.PLOT_RESIZE);
        }
        int newTier = tier + 1;
        house.settings().setPlotTier(newTier);
        house.settings().save();
        AuditLog.record(house, owner, AuditAction.HOUSE_UPGRADED, "Tier " + newTier,
                StarLadder.sizeForTier(newTier) + " blocks across, cost " + cost + " stars");
        house.applyPlotSize(StarLadder.sizeForTier(newTier));
        return CompletableFuture.completedFuture(UpgradeResult.OK);
    }
}
