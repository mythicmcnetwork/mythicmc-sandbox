package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.house.PublicListing;
import com.mythicmc.sandboxmc.house.SandboxCategory;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Six mains because the rail is one column of a six-row chest. A small category may sit under more than one main (PVP
 * is under GAMES and BUILDS).
 */
public enum BrowseTab {

    FEATURED(Strings.text("menu.browse-tab.featured.display"), "★", Material.NETHER_STAR, "#fcca56",
            Strings.text("menu.browse-tab.featured.blurb"),
            EnumSet.noneOf(SandboxCategory.class),
            Comparator.comparingInt(PublicListing::stars).reversed()),

    STAFF_PICKS(Strings.text("menu.browse-tab.staff-picks.display"), "✦", Material.AMETHYST_SHARD, "#c792ea",
            Strings.text("menu.browse-tab.staff-picks.blurb"),
            EnumSet.noneOf(SandboxCategory.class),
            Comparator.comparingLong(PublicListing::publishedAt).reversed()),

    NEW_THIS_WEEK(Strings.text("menu.browse-tab.new-this-week.display"), "❮", Material.CLOCK, "#4FD6A0",
            Strings.text("menu.browse-tab.new-this-week.blurb"),
            EnumSet.noneOf(SandboxCategory.class),
            Comparator.comparingLong(PublicListing::publishedAt).reversed()),

    GAMES(Strings.text("menu.browse-tab.games.display"), "⚑", Material.TARGET, "#F2A65A",
            Strings.text("menu.browse-tab.games.blurb"),
            EnumSet.of(SandboxCategory.MINIGAME, SandboxCategory.PVP, SandboxCategory.PARKOUR),
            Comparator.comparingInt(PublicListing::visits).reversed()),

    BUILDS(Strings.text("menu.browse-tab.builds.display"), "⌂", Material.BRICKS, "#54C5EA",
            Strings.text("menu.browse-tab.builds.blurb"),
            EnumSet.of(SandboxCategory.BUILD, SandboxCategory.ART, SandboxCategory.PVP),
            Comparator.comparingInt(PublicListing::stars).reversed()),

    HANGOUTS(Strings.text("menu.browse-tab.hangouts.display"), "☻", Material.CAMPFIRE, "#9B8BFD",
            Strings.text("menu.browse-tab.hangouts.blurb"),
            EnumSet.of(SandboxCategory.SOCIAL, SandboxCategory.ROLEPLAY, SandboxCategory.SHOP),
            Comparator.comparingInt(PublicListing::visits).reversed());

    public static final long WEEK_MS = 7L * 24 * 60 * 60 * 1000;

    private final String display;
    private final String symbol;
    private final Material icon;
    private final String color;
    private final String blurb;
    private final Set<SandboxCategory> holds;
    private final Comparator<PublicListing> order;

    BrowseTab(String display, String symbol, Material icon, String color, String blurb,
              Set<SandboxCategory> holds, Comparator<PublicListing> order) {
        this.display = display;
        this.symbol = symbol;
        this.icon = icon;
        this.color = color;
        this.blurb = blurb;
        this.holds = holds;
        this.order = order;
    }

    public String display() {
        return display;
    }

    public String symbol() {
        return symbol;
    }

    public Material icon() {
        return icon;
    }

    public String color() {
        return color;
    }

    public String blurb() {
        return blurb;
    }

    public Set<SandboxCategory> holds() {
        return holds;
    }

    public List<PublicListing> select(List<PublicListing> all, long now) {
        List<PublicListing> out = new ArrayList<>();
        for (PublicListing listing : all) {
            if (matches(listing, now)) {
                out.add(listing);
            }
        }
        out.sort(order.thenComparing(Comparator.comparingInt(PublicListing::visits).reversed())
                .thenComparing(PublicListing::name));
        return out;
    }

    private boolean matches(PublicListing listing, long now) {
        return switch (this) {
            case FEATURED -> listing.featured();
            case STAFF_PICKS -> listing.staffPick();
            case NEW_THIS_WEEK -> listing.publishedAt() > now - WEEK_MS;
            default -> holds.contains(listing.category());
        };
    }

    public static List<PublicListing> everything(List<PublicListing> all) {
        List<PublicListing> out = new ArrayList<>(all);
        out.sort(Comparator.comparing(PublicListing::featured).reversed()
                .thenComparing(Comparator.comparingInt(PublicListing::stars).reversed())
                .thenComparing(Comparator.comparingInt(PublicListing::visits).reversed())
                .thenComparing(PublicListing::name));
        return out;
    }

    public String emptyLine() {
        return switch (this) {
            case FEATURED -> Strings.text("menu.browse-tab.empty-line.featured");
            case STAFF_PICKS -> Strings.text("menu.browse-tab.empty-line.staff-picks");
            case NEW_THIS_WEEK -> Strings.text("menu.browse-tab.empty-line.new-this-week");
            default -> Strings.text("menu.browse-tab.empty-line.default", "display", display);
        };
    }
}
