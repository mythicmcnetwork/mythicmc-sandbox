package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class PlacementMenu extends Menu {

    private static final List<List<Integer>> ROTATION_PRESETS = List.of(
            List.of(0),
            List.of(0, 180),
            List.of(0, 90, 180, 270));
    private static final List<String> ROTATION_LABELS = List.of(Strings.text("worldgen.placement-menu.rotation.one"), Strings.text("worldgen.placement-menu.rotation.two"), Strings.text("worldgen.placement-menu.rotation.all"));

    private final UUID owner;
    private final Decoration deco;
    private final Consumer<Player> back;

    public PlacementMenu(UUID owner, Decoration deco, Consumer<Player> back) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.placement-menu.title")));
        this.owner = owner;
        this.deco = deco;
        this.back = back;
        build();
    }

    private Placement p() {
        return deco.manifest.placement;
    }

    private void save(Player player) {
        SandboxServices.decorations().save(owner, deco);
    }

    private String decoName() {
        return MiniText.escape(deco.manifest.name);
    }

    /** Chat record of a saved placement setting; the menu alone shows nothing once it closes. */
    private void announce(Player player, String settingKey, Object value) {
        Msg.changed(player, Msg.SUCCESS, "worldgen.placement-menu.feedback.subject",
                "worldgen.placement-menu.feedback.set", "name", decoName(),
                "setting", MiniText.escape(Strings.text(player, settingKey)), "value", MiniText.escape(String.valueOf(value)));
    }

    private void reopen(Player player) {
        new PlacementMenu(owner, deco, back).open(player);
    }

    private void build() {
        Placement placement = p();

        setButton(11, tile("minecraft:oak_sapling", "#7be05d", Strings.text("worldgen.placement-menu.biomes"),
                        List.of(Strings.text("worldgen.placement-menu.biomes.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + DecorationsMenu.biomeSummary(placement)),
                        Strings.text("worldgen.placement-menu.biomes.cta")),
                p -> { Sounds.click(p); new BiomeAffinityMenu(owner, deco, this::reopen).open(p); });

        setButton(12, tile("minecraft:gold_nugget", "#fcca56", Strings.text("worldgen.placement-menu.chance"),
                        List.of(Strings.text("worldgen.placement-menu.chance.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + (int) Math.round(placement.chance * 100) + "%"),
                        Strings.text("worldgen.placement-menu.chance.cta")),
                this::editChance);

        setButton(13, tile("minecraft:sunflower", "#c792ea", Strings.text("worldgen.placement-menu.count"),
                        List.of(Strings.text("worldgen.placement-menu.count.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + placement.count),
                        Strings.text("worldgen.placement-menu.value.cta")),
                this::editCount);

        setButton(14, tile("minecraft:iron_bars", "#4ec9b0", Strings.text("worldgen.placement-menu.spacing"),
                        List.of(Strings.text("worldgen.placement-menu.spacing.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + placement.spacing),
                        Strings.text("worldgen.placement-menu.value.cta")),
                this::editSpacing);

        setButton(15, tile("minecraft:ladder", "#54b4f0", Strings.text("worldgen.placement-menu.vertical"),
                        List.of(Strings.text("worldgen.placement-menu.vertical.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + label(placement.vertical.name())),
                        Strings.text("worldgen.placement-menu.change.cta")),
                p -> openVertical(p));

        setButton(20, tile("minecraft:dirt", "#ff9e6b", Strings.text("worldgen.placement-menu.conform"),
                        List.of(Strings.text("worldgen.placement-menu.conform.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + label(placement.conform.name())),
                        Strings.text("worldgen.placement-menu.change.cta")),
                p -> openConform(p));

        setButton(21, tile("minecraft:compass", "#f078d0", Strings.text("worldgen.placement-menu.rotations"),
                        List.of(Strings.text("worldgen.placement-menu.rotations.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + rotationLabel(placement.rotations)),
                        Strings.text("worldgen.placement-menu.rotations.cta")),
                this::cycleRotations);

        setButton(22, tile("minecraft:grass_block", "#b08968", Strings.text("worldgen.placement-menu.ground-filter"),
                        List.of(Strings.text("worldgen.placement-menu.ground-filter.description"),
                                Strings.text("worldgen.placement-menu.current-prefix") + groundSummary(placement),
                                "",
                                Style.LORE + Style.smallCaps(Strings.text("worldgen.placement-menu.right-click")) + Strings.text("worldgen.placement-menu.ground-filter.clear")),
                        Strings.text("worldgen.placement-menu.ground-filter.cta")),
                this::addGround, this::clearGround);

        setButton(23, tile(placement.allowMirror ? "minecraft:lime_dye" : "minecraft:gray_dye",
                        placement.allowMirror ? "#7be05d" : Style.DESTRUCTIVE, Strings.text("worldgen.placement-menu.mirror"),
                        List.of(Strings.text("worldgen.placement-menu.mirror.description"),
                                Strings.text("worldgen.placement-menu.mirror.current") + (placement.allowMirror ? "&aᴏɴ" : "&cᴏꜰꜰ")),
                        Strings.text("worldgen.placement-menu.mirror.cta")),
                this::toggleMirror);

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.placement-menu.back"))).build(),
                p -> { Sounds.click(p); back.accept(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.placement-menu.close"))).build(), Player::closeInventory);
    }

    private void editChance(Player player) {
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.placement-menu.prompt.chance")), ""), in -> {
            Integer pct = parseInt(in);
            if (pct == null) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            p().chance = Math.max(0, Math.min(100, pct)) / 100.0;
            save(player);
            Sounds.success(player);
            announce(player, "worldgen.placement-menu.chance", Math.round(p().chance * 100) + "%");
            reopen(player);
        });
    }

    private void editCount(Player player) {
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.placement-menu.prompt.count")), ""), in -> {
            Integer n = parseInt(in);
            if (n == null || n < 1) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            p().count = Math.min(64, n);
            save(player);
            Sounds.success(player);
            announce(player, "worldgen.placement-menu.count", p().count);
            reopen(player);
        });
    }

    private void editSpacing(Player player) {
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.placement-menu.prompt.spacing")), ""), in -> {
            Integer n = parseInt(in);
            if (n == null || n < 0) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            p().spacing = n;
            save(player);
            Sounds.success(player);
            announce(player, "worldgen.placement-menu.spacing", p().spacing);
            reopen(player);
        });
    }

    private void openVertical(Player player) {
        Sounds.click(player);
        new EnumPickerMenu<>(Strings.text("worldgen.placement-menu.prompt.vertical"), Arrays.asList(Placement.Vertical.values()), 0,
                p().vertical,
                v -> Style.smallCaps(label(v.name())),
                v -> Material.fromKey("minecraft:ladder"),
                (pl, v) -> {
                    p().vertical = v;
                    save(pl);
                    announce(pl, "worldgen.placement-menu.vertical", label(v.name()));
                    reopen(pl);
                },
                this::reopen).open(player);
    }

    private void openConform(Player player) {
        Sounds.click(player);
        new EnumPickerMenu<>(Strings.text("worldgen.placement-menu.prompt.conform"), Arrays.asList(Placement.Conform.values()), 0,
                p().conform,
                c -> Style.smallCaps(label(c.name())),
                c -> Material.fromKey("minecraft:dirt"),
                (pl, c) -> {
                    p().conform = c;
                    save(pl);
                    announce(pl, "worldgen.placement-menu.conform", label(c.name()));
                    reopen(pl);
                },
                this::reopen).open(player);
    }

    private void cycleRotations(Player player) {
        int idx = currentRotationPreset(p().rotations);
        int next = (idx + 1) % ROTATION_PRESETS.size();
        p().rotations = new ArrayList<>(ROTATION_PRESETS.get(next));
        save(player);
        Sounds.click(player);
        announce(player, "worldgen.placement-menu.rotations", rotationLabel(p().rotations));
        reopen(player);
    }

    private void addGround(Player player) {
        Sounds.click(player);
        new MaterialPickerMenu(0, "", (pl, mat) -> {
            String key = mat.key().asString();
            if (!p().placeOn.contains(key)) {
                p().placeOn.add(key);
            }
            save(pl);
            Msg.changed(pl, Msg.SUCCESS, "worldgen.placement-menu.feedback.subject",
                    "worldgen.placement-menu.feedback.ground-added", "name", decoName(), "block", MiniText.escape(key));
            reopen(pl);
        }, this::reopen).open(player);
    }

    private void clearGround(Player player) {
        p().placeOn.clear();
        save(player);
        Sounds.click(player);
        player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(player, "worldgen.placement-menu.ground-cleared")));
        Msg.changed(player, Msg.WARN, "worldgen.placement-menu.feedback.subject",
                "worldgen.placement-menu.feedback.ground-cleared", "name", decoName());
        reopen(player);
    }

    private void toggleMirror(Player player) {
        p().allowMirror = !p().allowMirror;
        save(player);
        Sounds.click(player);
        Msg.changed(player, p().allowMirror ? Msg.SUCCESS : Msg.WARN, "worldgen.placement-menu.feedback.subject",
                p().allowMirror ? "worldgen.placement-menu.feedback.mirror-on" : "worldgen.placement-menu.feedback.mirror-off",
                "name", decoName());
        reopen(player);
    }

    private static ItemStack tile(String materialKey, String color, String label,
                                  List<String> description, String cta) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(cta));
        // A missing icon must never crash the menu open (e.g. minecraft:chain is absent on some versions).
        Material material = Material.fromKey(materialKey);
        if (material == null) {
            material = Material.STONE;
        }
        return new ItemBuilder(material)
                .name(color + Style.smallCaps(label)).lore(lore).build();
    }

    private static String label(String enumName) {
        String key = "worldgen.placement-menu.value." + enumName.toLowerCase().replace('_', '-');
        return Strings.has(key) ? Strings.text(key) : enumName.toLowerCase().replace('_', ' ');
    }

    private static String groundSummary(Placement placement) {
        if (placement.placeOn == null || placement.placeOn.isEmpty()) {
            return Strings.text("worldgen.placement-menu.any");
        }
        List<String> shortNames = new ArrayList<>();
        for (String key : placement.placeOn) {
            int sep = key.indexOf(':');
            shortNames.add(sep >= 0 ? key.substring(sep + 1) : key);
        }
        return String.join(", ", shortNames);
    }

    private static String rotationLabel(List<Integer> rotations) {
        return ROTATION_LABELS.get(currentRotationPreset(rotations));
    }

    private static int currentRotationPreset(List<Integer> rotations) {
        List<Integer> normalized = (rotations == null || rotations.isEmpty()) ? List.of(0) : rotations;
        for (int i = 0; i < ROTATION_PRESETS.size(); i++) {
            if (ROTATION_PRESETS.get(i).size() == normalized.size()
                    && ROTATION_PRESETS.get(i).containsAll(normalized)) {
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
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
