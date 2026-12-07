package com.mythicmc.sandboxmc.stars;

import java.util.function.Consumer;
import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public final class StarsMenu extends ChestMenu {

    private static final String STAR = "#FCCA56";
    private static final String GREEN = "#2EE6A0";
    private static final int[] DONATE_AMOUNTS = {1, 5, 10, 25, 50};

    private final StarService stars;
    private final HouseManager houses;
    private final Player player;

    public static void openFor(Player player) {
        new StarsMenu(SandboxServices.stars(), SandboxServices.houses(), player).open(player);
    }

    public StarsMenu(StarService stars, HouseManager houses, Player player) {
        super(Strings.text(player, "stars.stars-menu.title"), ChestSize.FOUR);
        this.stars = stars;
        this.houses = houses;
        this.player = player;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        int balance = stars.balanceOf(player.getUuid());

        Lore info = new Lore();
        info.add(Strings.text(player, "stars.stars-menu.balance.intro"));
        info.addEmpty();
        info.add(Strings.text(player, "stars.stars-menu.balance.current", "balance", balance));
        info.addEmpty();
        info.add(Strings.text(player, "stars.stars-menu.balance.donate-hint-1"));
        info.add(Strings.text(player, "stars.stars-menu.balance.donate-hint-2"));
        reg(13, new StaticButton(MenuStack.of(Material.NETHER_STAR,
                mm("<" + STAR + ">✦ <title>" + Strings.text(player, "stars.stars-menu.balance.name")), info)));

        House here = houses.byInstance(player.getInstance());
        if (here != null && !here.owner().equals(player.getUuid())) {
            buildDonate(here, balance);
        } else if (here != null) {
            buildUpgrade(here);
            buildFeature(here, balance);
        }

        reg(size.bottomCenter(), new CloseButton());
    }

    private void buildDonate(House here, int balance) {
        String sandbox = here.settings().name();
        int[] affordable = new int[DONATE_AMOUNTS.length];
        int count = 0;
        for (int amount : DONATE_AMOUNTS) {
            if (amount <= balance) {
                affordable[count++] = amount;
            }
        }
        if (count == 0) {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "stars.stars-menu.donate.empty.visiting", "sandbox", sandbox));
            reg(22, new StaticButton(MenuStack.of(Material.GRAY_DYE,
                    mm(Strings.text(player, "stars.stars-menu.donate.empty.name")), lore)));
            return;
        }
        int start = 18 + (9 - count) / 2; // centre the buttons in the action row (slots 18..26)
        for (int i = 0; i < count; i++) {
            int amount = affordable[i];
            Lore lore = new Lore();
            lore.add(Strings.text(player, "stars.stars-menu.donate.amount.description", "amount", amount));
            lore.addEmpty();
            lore.add(Strings.text(player, "stars.stars-menu.donate.amount.cta"));
            ItemStack tile = MenuStack.of(Material.SUNFLOWER,
                    mm("<" + STAR + "><title>" + Strings.text(player, "stars.stars-menu.donate.amount.title", "amount", amount)), lore);
            reg(start + i, anyClick(tile, p -> confirmDonate(p, here, amount, sandbox)));
        }
    }

    private void confirmDonate(Player player, House here, int amount, String sandbox) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "stars.stars-menu.donate.confirm.to", "sandbox", sandbox));
        lore.addEmpty();
        lore.add(Strings.text(player, "stars.stars-menu.donate.confirm.line-1"));
        lore.add(Strings.text(player, "stars.stars-menu.donate.confirm.line-2"));
        ItemStack question = MenuStack.of(Material.SUNFLOWER,
                mm("<" + STAR + "><title>Donate " + amount + " stars"), lore);
        new ConfirmMenu("Donate stars", question, p -> stars.donate(p, here, amount).thenAccept(result -> {
            if (result == StarService.DonateResult.OK) {
                Sounds.confirm(p);
                // Donated stars change the /browse ranking, so refresh its cached snapshot.
                houses.invalidateBrowseCache();
            }
            switch (result) {
                case OK -> Msg.success(p, Strings.text(p, "stars.stars-menu.donate.result.success", "amount", amount, "sandbox", sandbox));
                case NOT_ENOUGH -> Msg.cant(p, Strings.text(p, "stars.stars-menu.donate.result.not-enough"));
                case OWN_SANDBOX -> Msg.cant(p, Strings.text(p, "stars.stars-menu.donate.result.own-sandbox"));
                case INVALID -> Msg.oops(p, Strings.text(p, "stars.stars-menu.donate.result.invalid"));
            }
            new StarsMenu(stars, houses, p).open(p);
        }), p -> new StarsMenu(stars, houses, p).open(p)).open(player);
    }

    private void buildUpgrade(House here) {
        int tier = here.settings().plotTier();
        int size = here.plotSize();
        int bank = here.settings().starBank();

        if (!StarLadder.canUpgrade(tier)) {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "stars.stars-menu.upgrade.maxed.size", "size", size));
            lore.addEmpty();
            lore.add(Strings.text(player, "stars.stars-menu.upgrade.bank", "bank", bank));
            reg(21, new StaticButton(MenuStack.of(Material.GRASS_BLOCK,
                    mm("<" + GREEN + ">" + Strings.text(player, "stars.stars-menu.upgrade.maxed.name")), lore)));
            return;
        }

        int cost = StarLadder.costToUpgrade(tier);
        int nextSize = StarLadder.sizeForTier(tier + 1);
        boolean afford = bank >= cost;
        Lore lore = new Lore();
        lore.add(Strings.text(player, "stars.stars-menu.upgrade.size", "size", size, "next-size", nextSize));
        lore.addEmpty();
        lore.add(Strings.text(player, "stars.stars-menu.upgrade.bank-cost", "color", afford ? STAR : "#F55C5C", "bank", bank, "cost", cost));
        lore.addEmpty();
        lore.add(Strings.text(player, afford ? "stars.stars-menu.upgrade.cta" : "stars.stars-menu.upgrade.needs-stars"));
        ItemStack tile = MenuStack.of(Material.GRASS_BLOCK, mm("<" + GREEN + "><title>" + Strings.text(player, "stars.stars-menu.upgrade.name")), lore);
        reg(21, anyClick(tile, p -> {
            if (here.settings().starBank() < cost) {
                Msg.cant(p, Strings.text(p, "stars.stars-menu.upgrade.not-enough", "cost", cost));
                return;
            }
            confirmUpgrade(p, here, cost, size, nextSize);
        }));
    }

    private void buildFeature(House here, int balance) {
        int cost = StarLadder.FEATURE_COST;
        long now = System.currentTimeMillis();
        boolean featured = here.settings().isFeatured(now);
        boolean afford = balance >= cost;
        Lore lore = new Lore();
        lore.add(Strings.text(player, "stars.stars-menu.feature.description-1"));
        lore.add(Strings.text(player, "stars.stars-menu.feature.description-2"));
        lore.addEmpty();
        if (featured) {
            long dayMs = 24L * 60 * 60 * 1000;
            long daysLeft = Math.max(1, (here.settings().featuredUntil() - now + dayMs - 1) / dayMs);
            lore.add(Strings.text(player, "stars.stars-menu.feature.remaining-days", "days", daysLeft, "plural", daysLeft == 1 ? "" : "s"));
            lore.addEmpty();
        }
        lore.add(Strings.text(player, "stars.stars-menu.feature.cost", "color", afford ? STAR : "#F55C5C", "cost", cost, "plural", cost == 1 ? "" : "s"));
        lore.addEmpty();
        lore.add(Strings.text(player, afford ? "stars.stars-menu.feature.cta" : "stars.stars-menu.feature.needs-stars"));
        ItemStack tile = MenuStack.of(Material.NETHER_STAR,
                mm("<" + STAR + "><title>" + Strings.text(player, featured ? "stars.stars-menu.feature.extend" : "stars.stars-menu.feature.name")), lore);
        reg(23, anyClick(tile, p -> {
            if (stars.balanceOf(p.getUuid()) < cost) {
                Msg.cant(p, Strings.text(p, "stars.stars-menu.feature.not-enough", "cost", cost));
                return;
            }
            confirmFeature(p, here, cost);
        }));
    }

    private void confirmFeature(Player player, House here, int cost) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "stars.stars-menu.feature.confirm.line-1", "sandbox", here.settings().name()));
        lore.add(Strings.text(player, "stars.stars-menu.feature.confirm.line-2"));
        lore.addEmpty();
        lore.add(Strings.text(player, "stars.stars-menu.feature.confirm.cost", "cost", cost, "plural", cost == 1 ? "" : "s"));
        ItemStack question = MenuStack.of(Material.NETHER_STAR,
                mm("<" + STAR + "><title>Feature sandbox"), lore);
        new ConfirmMenu("Feature sandbox", question, p -> stars.feature(p, here).thenAccept(result -> {
            if (result == StarService.FeatureResult.OK) {
                Sounds.confirm(p);
                houses.invalidateBrowseCache();
            }
            switch (result) {
                case OK -> Msg.success(p, "<green>Your sandbox is now featured on <"
                        + STAR + ">/browse<green>.");
                case NOT_ENOUGH -> Msg.cant(p, "<red>You don't have enough stars anymore.");
                case NOT_OWNER -> Msg.cant(p, "<red>Only the owner can feature this sandbox.");
                case FAILED -> Msg.oops(p, "<red>That didn't go through, try again.");
            }
            new StarsMenu(stars, houses, p).open(p);
        }), p -> new StarsMenu(stars, houses, p).open(p)).open(player);
    }

    private void confirmUpgrade(Player player, House here, int cost, int size, int nextSize) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "stars.stars-menu.upgrade.confirm.size", "size", size, "next-size", nextSize));
        lore.addEmpty();
        lore.add("<gray>Spends <" + STAR + ">" + cost + " banked stars<gray>.");
        ItemStack question = MenuStack.of(Material.GRASS_BLOCK, mm("<" + GREEN + "><title>Upgrade plot"), lore);
        new ConfirmMenu("Upgrade plot", question, p -> stars.upgradePlot(p, here).thenAccept(result -> {
            if (result == StarService.UpgradeResult.OK) {
                Sounds.confirm(p);
            }
            switch (result) {
                case OK -> Msg.success(p, "<green>Your plot grew to <" + STAR + ">"
                        + nextSize + "x" + nextSize + "<green>.");
                case NOT_ENOUGH -> Msg.cant(p, "<red>This sandbox doesn't have enough banked stars.");
                case MAXED -> Msg.cant(p, "<red>This plot is already at the top tier.");
                case NOT_OWNER -> Msg.cant(p, "<red>Only the owner can upgrade this sandbox.");
                case CHANGED -> Msg.cant(p, "<red>This plot just changed, take another look.");
                case FAILED -> Msg.oops(p, "<red>That didn't go through, try again.");
            }
            new StarsMenu(stars, houses, p).open(p);
        }), p -> new StarsMenu(stars, houses, p).open(p)).open(player);
    }

    private static Component mm(String text) {
        return com.mythicmc.sandboxmc.core.gui.support.MiniText.mm(text);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("a guest donates their own stars to the sandbox they are visiting");
    }

    /** A tile that runs {@code action} on any click, left or right. */
    private static TileButton anyClick(ItemStack item, Consumer<Player> action) {
        return new TileButton(item, action, action);
    }
}
