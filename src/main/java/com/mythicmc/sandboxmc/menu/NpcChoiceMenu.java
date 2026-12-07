package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayout;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.NpcSkin;
import com.mythicmc.sandboxmc.npc.NpcVariants;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.skin.CustomSkin;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.VillagerType;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

/** A one-of-N choice for an NPC: villager biome, profession, variant, pose, glow colour or skin. */
final class NpcChoiceMenu extends ChestMenu {

    /** {@code glow} marks the current choice in menus that show it that way. */
    record Option(Material icon, String nameMM, Lore lore, boolean glow, Consumer<Player> choose) {
    }

    private static final String BACK_YELLOW = "menu.npc-skin-menu.back.name";
    private static final String BACK_TITLE = "menu.pose-picker-menu.back.name";

    // Only the humanoid poses a player NPC renders; the rest of EntityPose belongs to specific mobs and looks broken.
    private static final List<EntityPose> POSES = List.of(EntityPose.STANDING, EntityPose.SNEAKING,
            EntityPose.SITTING, EntityPose.SLEEPING, EntityPose.SWIMMING, EntityPose.FALL_FLYING);

    private static final List<NamedTextColor> GLOW_COLORS = List.of(
            NamedTextColor.BLACK, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN,
            NamedTextColor.DARK_AQUA, NamedTextColor.DARK_RED, NamedTextColor.DARK_PURPLE,
            NamedTextColor.GOLD, NamedTextColor.GRAY, NamedTextColor.DARK_GRAY,
            NamedTextColor.BLUE, NamedTextColor.GREEN, NamedTextColor.AQUA,
            NamedTextColor.RED, NamedTextColor.LIGHT_PURPLE, NamedTextColor.YELLOW,
            NamedTextColor.WHITE);

    private record Biome(VillagerType type, Material icon, String color) {
    }

    private static final List<Biome> BIOMES = List.of(
            new Biome(VillagerType.DESERT, Material.SAND, "#e6d8a8"),
            new Biome(VillagerType.JUNGLE, Material.JUNGLE_SAPLING, "#3fa34d"),
            new Biome(VillagerType.PLAINS, Material.GRASS_BLOCK, "#9ccc65"),
            new Biome(VillagerType.SAVANNA, Material.ACACIA_SAPLING, "#c98a3a"),
            new Biome(VillagerType.SNOW, Material.SNOW_BLOCK, "#bfe6ff"),
            new Biome(VillagerType.SWAMP, Material.LILY_PAD, "#6b8e23"),
            new Biome(VillagerType.TAIGA, Material.SPRUCE_SAPLING, "#5a7d63"));

    private record Job(VillagerProfession profession, Material icon, String color) {
    }

    private static final List<Job> JOBS = List.of(
            new Job(VillagerProfession.NONE, Material.LIGHT_GRAY_DYE, "#bdbdbd"),
            new Job(VillagerProfession.ARMORER, Material.BLAST_FURNACE, "#9aa0a6"),
            new Job(VillagerProfession.BUTCHER, Material.SMOKER, "#c0504d"),
            new Job(VillagerProfession.CARTOGRAPHER, Material.CARTOGRAPHY_TABLE, "#e8d8a0"),
            new Job(VillagerProfession.CLERIC, Material.BREWING_STAND, "#b07fd4"),
            new Job(VillagerProfession.FARMER, Material.COMPOSTER, "#7cb342"),
            new Job(VillagerProfession.FISHERMAN, Material.BARREL, "#4aa3df"),
            new Job(VillagerProfession.FLETCHER, Material.FLETCHING_TABLE, "#c8a165"),
            new Job(VillagerProfession.LEATHERWORKER, Material.CAULDRON, "#8b5a2b"),
            new Job(VillagerProfession.LIBRARIAN, Material.LECTERN, "#e0c97f"),
            new Job(VillagerProfession.MASON, Material.STONECUTTER, "#9e9e9e"),
            new Job(VillagerProfession.NITWIT, Material.POISONOUS_POTATO, "#7a8b3a"),
            new Job(VillagerProfession.SHEPHERD, Material.LOOM, "#e6e6e6"),
            new Job(VillagerProfession.TOOLSMITH, Material.SMITHING_TABLE, "#b0855b"),
            new Job(VillagerProfession.WEAPONSMITH, Material.GRINDSTONE, "#8a8a8a"));

    /** Five a row, centred, from the second row down. */
    private static final ChestLayout JOB_LAYOUT = new ChestLayout(IntStream.range(0, JOBS.size())
            .map(i -> (1 + i / 5) * 9 + 2 + i % 5).toArray());

    private final Npc npc;
    private final ChestLayout layout;
    private final List<Option> options;
    private final String backKey;
    private final @Nullable TileButton extra;

    private NpcChoiceMenu(String title, ChestSize size, Npc npc, ChestLayout layout, List<Option> options,
                          String backKey, @Nullable TileButton extra) {
        super(title, size);
        this.npc = npc;
        this.layout = layout;
        this.options = options;
        this.backKey = backKey;
        this.extra = extra;
    }

    @Override
    protected void registerButtons() {
        layout.distribute(options, (slot, option) -> reg(slot, new TileButton(
                MenuBar.tile(option.icon(), option.nameMM(), option.lore(), option.glow()), option.choose())));
        reg(size.bottomCenter() - 1, new TileButton(MenuBar.arrow(Strings.text(backKey)), p -> new NpcEditMenu(npc).open(p)));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        if (extra != null) {
            reg(size.bottomCenter() + 1, extra);
        }
    }

    /** Sound, chat record, then back to the NPC editor: how the villager and variant pickers finish. */
    private static Consumer<Player> chosen(Npc npc, Runnable apply, String subjectKey, String detailKey, Object... fills) {
        return player -> {
            apply.run();
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, subjectKey, detailKey, fills);
            new NpcEditMenu(npc).open(player);
        };
    }

    private static Lore pickLore(boolean current, String selectedKey, String ctaKey) {
        return MenuBar.lines(Strings.text(current ? selectedKey : ctaKey));
    }

    static NpcChoiceMenu biome(Npc npc) {
        List<Option> options = BIOMES.stream().map(b -> new Option(b.icon(), b.color() + b.type().key().value(),
                pickLore(npc.villagerType() == b.type(), "menu.villager-biome-menu.tile.selected",
                        "menu.villager-biome-menu.tile.click"), false,
                chosen(npc, () -> npc.villagerType(b.type()), "menu.villager-biome-menu.feedback.subject",
                        "menu.villager-biome-menu.feedback.set", "biome", b.type().key().value()))).toList();
        return new NpcChoiceMenu(Strings.text("menu.villager-biome-menu.title"), ChestSize.FOUR, npc,
                new ChestLayout(10, 11, 12, 13, 14, 15, 16), options, BACK_YELLOW, null);
    }

    static NpcChoiceMenu profession(Npc npc) {
        List<Option> options = JOBS.stream().map(j -> new Option(j.icon(), j.color() + j.profession().key().value(),
                pickLore(npc.villagerProfession().key().equals(j.profession().key()),
                        "menu.villager-profession-menu.tile.selected", "menu.villager-profession-menu.tile.click"), false,
                chosen(npc, () -> npc.villagerProfession(j.profession()), "menu.villager-profession-menu.feedback.subject",
                        "menu.villager-profession-menu.feedback.set", "profession", j.profession().key().value()))).toList();
        return new NpcChoiceMenu(Strings.text("menu.villager-profession-menu.title"), ChestSize.SIX, npc, JOB_LAYOUT,
                options, BACK_YELLOW, null);
    }

    static NpcChoiceMenu variant(Npc npc) {
        String current = npc.variantId() != null ? npc.variantId() : NpcVariants.defaultId(npc.getEntityType());
        String trait = NpcVariants.trait(npc.getEntityType());
        List<Option> options = NpcVariants.forType(npc.getEntityType()).stream().map(v -> new Option(
                Material.fromKey(v.material()), v.color() + v.label(),
                pickLore(v.id().equals(current), "menu.npc-variant-menu.selected", "menu.npc-variant-menu.select-cta"), false,
                chosen(npc, () -> npc.variant(v.id()), "menu.npc-variant-menu.feedback.subject",
                        "menu.npc-variant-menu.feedback.set", "trait", trait, "variant", v.label()))).toList();
        return new NpcChoiceMenu(SpawnableEntities.prettyName(npc.getEntityType()) + " " + trait, ChestSize.SIX, npc,
                ChestLayouts.INSIDE, options, BACK_YELLOW, null);
    }

    static NpcChoiceMenu pose(Npc npc) {
        List<Option> options = POSES.stream().map(pose -> new Option(poseIcon(pose), "<title>" + poseLabel(pose),
                MenuBar.lines(Strings.text("menu.pose-picker-menu.id-label", "id", pose.name().toLowerCase()), "",
                        Strings.text(pose == npc.pose() ? "menu.pose-picker-menu.current" : "menu.pose-picker-menu.select-cta")),
                pose == npc.pose(), player -> {
            npc.pose(pose);
            Sounds.confirm(player);
            Msg.changed(player, Msg.SUCCESS, "menu.pose-picker-menu.feedback.subject",
                    "menu.pose-picker-menu.feedback.set", "pose", poseLabel(pose));
            pose(npc).display(player);
        })).toList();
        return new NpcChoiceMenu(Strings.text("menu.pose-picker-menu.title"), ChestSize.SIX, npc, ChestLayouts.INSIDE,
                options, BACK_TITLE, null);
    }

    static NpcChoiceMenu glow(Npc npc) {
        List<Option> options = GLOW_COLORS.stream().map(color -> new Option(glowMaterial(color), glowNamed(color),
                pickLore(color.equals(npc.glowColor()), "menu.glow-color-menu.swatch.current",
                        "menu.glow-color-menu.swatch.click-to-select"), color.equals(npc.glowColor()), player -> {
            npc.glowColor(color);
            npc.glow(true);
            Sounds.confirm(player);
            Msg.changed(player, Msg.SUCCESS, "menu.glow-color-menu.feedback.subject",
                    "menu.glow-color-menu.feedback.color", "color", glowNamed(color));
            glow(npc).display(player);
        })).toList();
        TileButton toggle = new TileButton(MenuBar.tile(Material.GLOW_INK_SAC, Strings.text("menu.glow-color-menu.glowing.title"),
                MenuBar.wrapped(Strings.text("menu.glow-color-menu.glowing.desc"), "",
                        Strings.text(npc.glow() ? "menu.glow-color-menu.glowing.state-on" : "menu.glow-color-menu.glowing.state-off"),
                        "", Strings.text("menu.glow-color-menu.click-to-toggle")), npc.glow()), player -> {
            npc.glow(!npc.glow());
            Sounds.success(player);
            Msg.changed(player, npc.glow() ? Msg.SUCCESS : Msg.WARN, "menu.glow-color-menu.feedback.subject",
                    npc.glow() ? "menu.glow-color-menu.feedback.on" : "menu.glow-color-menu.feedback.off");
            glow(npc).display(player);
        });
        return new NpcChoiceMenu(Strings.text("menu.glow-color-menu.title"), ChestSize.SIX, npc, ChestLayouts.INSIDE,
                options, BACK_TITLE, toggle);
    }

    static NpcChoiceMenu skin(Npc npc) {
        NpcSkin.Mode mode = npc.skin().mode();
        List<Option> options = List.of(
                skinOption(Material.PLAYER_HEAD, "#9ccc65", "default-skin", false, mode == NpcSkin.Mode.DEFAULT,
                        p -> selectSkin(p, npc, NpcSkin.defaultSkin(), "menu.npc-skin-menu.feedback.default")),
                skinOption(Material.GLASS, "#54b4f0", "mirror-skin", true, mode == NpcSkin.Mode.MIRROR,
                        p -> selectSkin(p, npc, NpcSkin.mirror(), "menu.npc-skin-menu.feedback.mirror")),
                skinOption(Material.PAPER, "#f5b971", "custom-skin", true, mode == NpcSkin.Mode.CUSTOM,
                        p -> promptCustomSkin(p, npc)));
        return new NpcChoiceMenu(Strings.text("menu.npc-skin-menu.title"), ChestSize.FOUR, npc,
                new ChestLayout(11, 13, 15), options, BACK_YELLOW, null);
    }

    private static Option skinOption(Material icon, String color, String key, boolean secondLine, boolean selected,
                                     Consumer<Player> choose) {
        // MiniMessage needs the hex in a tag: a bare "#9ccc65" is literal text, not a colour.
        Lore lore = new Lore().wrap("<gray>" + Strings.text("menu.npc-skin-menu." + key + ".line1"));
        if (secondLine) {
            lore.wrap("<gray>" + Strings.text("menu.npc-skin-menu." + key + ".line2"));
        }
        lore.addEmpty().add(Strings.text(selected ? "menu.npc-skin-menu.selected" : "menu.npc-skin-menu.select-cta"));
        return new Option(icon, "<" + color + ">" + Strings.text("menu.npc-skin-menu." + key + ".name"), lore, selected, choose);
    }

    /** A skin change respawns the NPC; the menu carries on with the replacement. */
    private static Npc applySkin(Npc npc, NpcSkin skin) {
        npc.skin(skin);
        return npc.respawn();
    }

    private static void selectSkin(Player player, Npc npc, NpcSkin skin, String detailKey) {
        Npc fresh = applySkin(npc, skin);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.npc-skin-menu.feedback.subject", detailKey);
        skin(fresh).display(player);
    }

    private static void promptCustomSkin(Player player, Npc npc) {
        ChatInput.open(player, Strings.text("menu.npc-skin-menu.custom-url.prompt"), url -> {
            if (url == null || url.isBlank()) {
                skin(npc).display(player);
                return;
            }
            String link = url.trim();
            Msg.info(player, Strings.text("menu.npc-skin-menu.custom-url.fetching"));
            // Signed skin from a name/UUID/URL is fetched off the tick; hop back to the tick to apply.
            CustomSkin.fromInput(link, skin -> MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                Npc current = npc;
                if (skin == null) {
                    Sounds.fail(player);
                    Msg.oops(player, Strings.text("menu.npc-skin-menu.custom-url.failed"));
                } else {
                    current = applySkin(npc, NpcSkin.custom(link, skin.textures(), skin.signature()));
                    Sounds.confirm(player);
                    Msg.changed(player, Msg.SUCCESS, "menu.npc-skin-menu.feedback.subject",
                            "menu.npc-skin-menu.feedback.custom", "source", MiniText.escape(link));
                }
                skin(current).display(player);
            }));
        });
    }

    /** Still names poses the picker no longer offers: an NPC saved with one keeps it. */
    static String poseLabel(EntityPose pose) {
        return switch (pose) {
            case SNEAKING -> Strings.text("menu.pose-picker-menu.label.crouching");
            case FALL_FLYING -> Strings.text("menu.pose-picker-menu.label.flying");
            default -> titleCase(pose.name().replace('_', ' '));
        };
    }

    private static Material poseIcon(EntityPose pose) {
        return switch (pose) {
            case SNEAKING -> Material.LEATHER_BOOTS;
            case SITTING -> Material.OAK_STAIRS;
            case SLEEPING -> Material.RED_BED;
            case SWIMMING -> Material.WATER_BUCKET;
            case FALL_FLYING -> Material.ELYTRA;
            default -> Material.ARMOR_STAND;
        };
    }

    /**
     * The colour's name in its own hue as MiniMessage. Black text on the near-black tooltip is invisible, so black's
     * label alone uses dark grey; the outline stays true black.
     */
    static String glowNamed(NamedTextColor color) {
        String hex = NamedTextColor.BLACK.equals(color) ? "#5C5C5C" : String.format("#%06X", color.value());
        return "<" + hex + ">" + titleCase(NamedTextColor.NAMES.key(color).replace('_', ' '));
    }

    /** Near-duplicate hues share a wool; the swatch name, coloured in the exact hue, tells them apart. */
    static Material glowMaterial(NamedTextColor color) {
        String key = NamedTextColor.NAMES.key(color);
        String wool = switch (key) {
            case "dark_blue" -> "blue";
            case "dark_green" -> "green";
            case "dark_aqua", "aqua" -> "cyan";
            case "dark_red" -> "red";
            case "dark_purple" -> "purple";
            case "gold" -> "orange";
            case "gray" -> "light_gray";
            case "dark_gray" -> "gray";
            case "blue" -> "light_blue";
            case "green" -> "lime";
            case "light_purple" -> "magenta";
            default -> key;
        };
        return Material.fromKey("minecraft:" + wool + "_wool");
    }

    private static String titleCase(String text) {
        StringBuilder out = new StringBuilder();
        for (String word : text.toLowerCase().split(" ")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return out.toString();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
