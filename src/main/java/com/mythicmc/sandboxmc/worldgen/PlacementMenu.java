package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntFunction;

public final class PlacementMenu extends Menu {

    private static final String KEY = "worldgen.placement-menu.";
    private static final String SUBJECT = KEY + "feedback.subject";
    private static final List<List<Integer>> ROTATION_PRESETS = List.of(List.of(0), List.of(0, 180), List.of(0, 90, 180, 270));
    private static final List<String> ROTATION_LABELS = List.of("one", "two", "all");

    private final UUID owner;
    private final Decoration deco;
    private final Placement placement;
    private final Consumer<Player> back;

    public PlacementMenu(UUID owner, Decoration deco, Consumer<Player> back) {
        super(6, Style.TITLE + Style.smallCaps(t("title")));
        this.owner = owner;
        this.deco = deco;
        this.placement = deco.manifest.placement;
        this.back = back;
        Placement p = placement;

        tile(11, Material.OAK_SAPLING, "#7be05d", "biomes", DecorationsMenu.biomeSummary(p), "biomes.cta",
                pl -> { Sounds.click(pl); new BiomeAffinityMenu(owner, deco, this::reopen).open(pl); });
        tile(12, Material.GOLD_NUGGET, "#fcca56", "chance", (int) Math.round(p.chance * 100) + "%", "chance.cta",
                pl -> editNumber(pl, "chance", Integer.MIN_VALUE, n -> {
                    p.chance = Math.max(0, Math.min(100, n)) / 100.0;
                    return Math.round(p.chance * 100) + "%";
                }));
        tile(13, Material.SUNFLOWER, "#c792ea", "count", String.valueOf(p.count), "value.cta",
                pl -> editNumber(pl, "count", 1, n -> p.count = Math.min(64, n)));
        tile(14, Material.IRON_BARS, "#4ec9b0", "spacing", String.valueOf(p.spacing), "value.cta",
                pl -> editNumber(pl, "spacing", 0, n -> p.spacing = n));
        tile(15, Material.LADDER, "#54b4f0", "vertical", label(p.vertical), "change.cta",
                pl -> pick(pl, "vertical", Placement.Vertical.values(), p.vertical, Material.LADDER, v -> p.vertical = v));
        tile(20, Material.DIRT, "#ff9e6b", "conform", label(p.conform), "change.cta",
                pl -> pick(pl, "conform", Placement.Conform.values(), p.conform, Material.DIRT, c -> p.conform = c));
        tile(21, Material.COMPASS, "#f078d0", "rotations", rotationLabel(p.rotations), "rotations.cta",
                this::cycleRotations);

        List<String> ground = List.of(t("ground-filter.description"), t("current-prefix") + groundSummary(p), "",
                Style.LORE + Style.smallCaps(t("right-click")) + t("ground-filter.clear"));
        setButton(22, item(Material.GRASS_BLOCK, "#b08968", t("ground-filter"), ground, t("ground-filter.cta")),
                this::addGround, this::clearGround);
        setButton(23, item(p.allowMirror ? Material.LIME_DYE : Material.GRAY_DYE,
                        p.allowMirror ? "#7be05d" : Style.DESTRUCTIVE, t("mirror"),
                        List.of(t("mirror.description"), t("mirror.current") + (p.allowMirror ? "&aᴏɴ" : "&cᴏꜰꜰ")),
                        t("mirror.cta")),
                this::toggleMirror);

        setBack(GeneratorEditorMenu.backItem(t("back")), pl -> { Sounds.click(pl); back.accept(pl); });
        setClose(new ItemBuilder(Material.BARRIER).name(Style.DESTRUCTIVE + Style.smallCaps(t("close"))).build(),
                Player::closeInventory);
    }

    private static String t(String key) {
        return Strings.text(KEY + key);
    }

    private void reopen(Player player) {
        new PlacementMenu(owner, deco, back).open(player);
    }

    private void save() {
        SandboxServices.decorations().save(owner, deco);
    }

    private String decoName() {
        return MiniText.escape(deco.manifest.name);
    }

    /** Chat record of a saved placement setting; the menu alone shows nothing once it closes. */
    private void announce(Player player, String setting, Object value) {
        Msg.changed(player, Msg.SUCCESS, SUBJECT, KEY + "feedback.set", "name", decoName(),
                "setting", MiniText.escape(Strings.text(player, KEY + setting)),
                "value", MiniText.escape(String.valueOf(value)));
    }

    /** A setting tile: "<setting>" label and "<setting>.description", then what it is set to now. */
    private void tile(int slot, Material icon, String color, String setting, String current, String cta,
                      Consumer<Player> click) {
        setButton(slot, item(icon, color, t(setting), List.of(t(setting + ".description"), t("current-prefix") + current),
                t(cta)), click);
    }

    private static ItemStack item(Material icon, String color, String label, List<String> description, String cta) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(cta));
        return new ItemBuilder(icon).name(color + Style.smallCaps(label)).lore(lore).build();
    }

    /** A typed whole number of at least min; apply stores it and returns what to report. */
    private void editNumber(Player player, String setting, int min, IntFunction<Object> apply) {
        GeneratorEditorMenu.sign(player, "", t("prompt." + setting), in -> {
            Integer n = parseInt(in);
            if (n == null || n < min) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            Object shown = apply.apply(n);
            save();
            Sounds.success(player);
            announce(player, setting, shown);
            reopen(player);
        });
    }

    private <E extends Enum<E>> void pick(Player player, String setting, E[] values, E current, Material icon,
                                          Consumer<E> set) {
        Sounds.click(player);
        new EnumPickerMenu<>(t("prompt." + setting), List.of(values), 0, current, v -> Style.smallCaps(label(v)),
                v -> icon, (pl, v) -> {
                    set.accept(v);
                    save();
                    announce(pl, setting, label(v));
                    reopen(pl);
                }, this::reopen).open(player);
    }

    private void cycleRotations(Player player) {
        int next = (currentRotationPreset(placement.rotations) + 1) % ROTATION_PRESETS.size();
        placement.rotations = new ArrayList<>(ROTATION_PRESETS.get(next));
        save();
        Sounds.click(player);
        announce(player, "rotations", rotationLabel(placement.rotations));
        reopen(player);
    }

    private void addGround(Player player) {
        Sounds.click(player);
        new MaterialPickerMenu(0, "", (pl, mat) -> {
            String key = mat.key().asString();
            if (!placement.placeOn.contains(key)) {
                placement.placeOn.add(key);
            }
            save();
            Msg.changed(pl, Msg.SUCCESS, SUBJECT, KEY + "feedback.ground-added", "name", decoName(),
                    "block", MiniText.escape(key));
            reopen(pl);
        }, this::reopen).open(player);
    }

    private void clearGround(Player player) {
        placement.placeOn.clear();
        save();
        Sounds.click(player);
        player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(player, KEY + "ground-cleared")));
        Msg.changed(player, Msg.WARN, SUBJECT, KEY + "feedback.ground-cleared", "name", decoName());
        reopen(player);
    }

    private void toggleMirror(Player player) {
        placement.allowMirror = !placement.allowMirror;
        save();
        Sounds.click(player);
        Msg.changed(player, placement.allowMirror ? Msg.SUCCESS : Msg.WARN, SUBJECT,
                KEY + (placement.allowMirror ? "feedback.mirror-on" : "feedback.mirror-off"), "name", decoName());
        reopen(player);
    }

    private static String label(Enum<?> value) {
        String name = value.name().toLowerCase(Locale.ROOT);
        String key = KEY + "value." + name.replace('_', '-');
        return Strings.has(key) ? Strings.text(key) : name.replace('_', ' ');
    }

    private static String groundSummary(Placement placement) {
        if (placement.placeOn == null || placement.placeOn.isEmpty()) {
            return t("any");
        }
        return String.join(", ", placement.placeOn.stream().map(key -> key.substring(key.indexOf(':') + 1)).toList());
    }

    private static String rotationLabel(List<Integer> rotations) {
        return t("rotation." + ROTATION_LABELS.get(currentRotationPreset(rotations)));
    }

    private static int currentRotationPreset(List<Integer> rotations) {
        List<Integer> normalized = rotations == null || rotations.isEmpty() ? List.of(0) : rotations;
        for (int i = 0; i < ROTATION_PRESETS.size(); i++) {
            if (ROTATION_PRESETS.get(i).size() == normalized.size() && ROTATION_PRESETS.get(i).containsAll(normalized)) {
                return i;
            }
        }
        return 0;
    }

    private static Integer parseInt(String in) {
        if (in == null) {
            return null;
        }
        try {
            return Integer.parseInt(in.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    protected MenuGate gate() {
        return GeneratorEditorMenu.STAFF;
    }
}
