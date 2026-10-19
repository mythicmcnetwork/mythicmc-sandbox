package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditMenu;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.cinematic.CinematicsMenu;
import com.mythicmc.sandboxmc.engine.function.FunctionsMenu;
import com.mythicmc.sandboxmc.engine.preset.PresetsMenu;
import com.mythicmc.sandboxmc.gui.GuisMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.npc.dialogue.DialoguesMenu;
import com.mythicmc.sandboxmc.particle.ParticlesMenu;
import com.mythicmc.sandboxmc.region.RegionsMenu;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.sound.TunesMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.util.Preview;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

/**
 * The single index of everything an owner can open: the Manager grid, search and the /content, /logic and /studio
 * suites all read it. Search-only entries are screens a level deeper.
 */
public final class SandboxFeatures {

    public enum Category {
        SANDBOX("Sandbox"), CONTENT("Content"), LOGIC("Logic"), STUDIO("Studio");

        final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public record Feature(Category category, String materialKey, String hex, String icon, String label, @Nullable String cmd,
                          String description, List<String> keywords, boolean onHub, Consumer<Player> opener) {}

    private static final List<Feature> ALL = build();

    private SandboxFeatures() {}

    public static List<Feature> all() {
        return ALL;
    }

    public static List<Feature> hub(Category category) {
        return ALL.stream().filter(f -> f.onHub() && f.category() == category).toList();
    }

    static ItemStack tile(Feature feature) {
        Lore lore = new Lore();
        if (feature.cmd() != null) {
            lore.add("<cmd>" + feature.cmd()).addEmpty();
        }
        lore.wrap("<gray>" + feature.description())
                .addEmpty()
                .add("<cta>Click to open!");
        return MenuStack.of(Material.fromKey(feature.materialKey()),
                name(feature), lore);
    }

    static ItemStack result(Feature feature) {
        Lore lore = new Lore();
        if (feature.cmd() != null) {
            lore.add("<cmd>" + feature.cmd());
        }
        lore.add("<dark_gray>" + feature.category().label)
                .addEmpty()
                .wrap("<gray>" + feature.description())
                .addEmpty()
                .add("<cta>Click to open!");
        return MenuStack.of(Material.fromKey(feature.materialKey()),
                name(feature), lore);
    }

    static Component name(Feature feature) {
        return name(feature.hex(), feature.icon(), feature.label());
    }

    static Component name(String hex, String icon, String label) {
        return MiniText.mm("<" + hex + ">" + icon + " <title>" + MiniText.escape(label));
    }

    private static List<Feature> build() {
        List<Feature> f = new ArrayList<>();

        f.add(hub(Category.SANDBOX, "minecraft:comparator", "#FF9E6B", "\u2699", "Settings", "settings",
                "Your sandbox's own settings.",
                List.of("options", "config", "preferences"), HouseSettingsEditor::open));
        f.add(hub(Category.SANDBOX, "minecraft:diamond", "#9B8BFD", "\uD83D\uDC65", "Members", "members",
                "Everyone who visits, and the role you trust each of them with.",
                List.of("trust", "roles", "ranks", "permissions", "builders", "friends", "guestbook", "invite"),
                MembersEditor::open));
        f.add(hub(Category.SANDBOX, "minecraft:diamond_pickaxe", "#5BC8E8", "\u26CF", "Build Tools", "build",
                "Selection, brushes, masks, patterns and blueprints, all in the Build hotbar.",
                List.of("worldedit", "wand", "brush", "selection", "copy", "paste", "undo", "schematic",
                        "blueprint", "fill", "replace", "creative"),
                SandboxFeatures::openBuildTools));
        f.add(hub(Category.SANDBOX, "minecraft:name_tag", "#FFBD5A", "\uD83D\uDCCA", "Scoreboard", "scoreboard",
                "Edit the sidebar visitors see while they are in your sandbox.",
                List.of("sidebar", "board", "lines", "title", "hud"), ScoreboardEditor::open));
        f.add(hub(Category.SANDBOX, "minecraft:bookshelf", "#8FE3FF", "\uD83D\uDCDC", "Audit Log", null,
                "Every change made here: who did it, what they touched, and when.",
                List.of("history", "log", "changes", "who", "griefing"), AuditMenu::openFor));

        f.add(hub(Category.CONTENT, "minecraft:player_head", "#54b4f0", "\uD83D\uDC64", "NPCs", "npcs",
                "Place and configure interactive NPCs on your plot.",
                List.of("npc", "villager", "characters", "mobs", "entity", "skins"), NpcListMenu::openFor));
        f.add(hub(Category.CONTENT, "minecraft:end_rod", "#8FE3FF", "\uD83C\uDFF7", "Holograms", "holo",
                "Place floating text displays around your sandbox.",
                List.of("hologram", "text", "floating", "display", "label", "sign"), HologramListMenu::openFor));
        f.add(hub(Category.CONTENT, "minecraft:oak_sign", "#5DE2A8", "\uD83D\uDCAC", "Dialogues", "dialogues",
                "Build branching conversations your NPCs can open.",
                List.of("dialogue", "conversation", "talk", "chat", "story", "quest"), DialoguesMenu::openFor));
        f.add(hub(Category.CONTENT, "minecraft:chest", "#E87DE8", "\uD83D\uDDE1", "Items", "item",
                "Build custom items with behaviours players can pick up or use.",
                List.of("item", "custom item", "weapon", "tool", "lore", "enchant"), ItemsMenu::openFor));
        f.add(hub(Category.CONTENT, "minecraft:crafting_table", "#EAD94C", "\uD83D\uDDD4", "Custom GUIs", "guis",
                "Build inventory menus from reusable components, opened by the open_gui action.",
                List.of("gui", "menu", "inventory", "shop", "interface"), GuisMenu::openFor));
        f.add(hub(Category.CONTENT, "minecraft:spyglass", "#F2A65A", "\uD83C\uDFA5", "Cinematics", "cinematics",
                "Build camera paths and play them for visitors.",
                List.of("cinematic", "camera", "cutscene", "path", "intro", "film"), CinematicsMenu::openFor));

        f.add(hub(Category.LOGIC, "minecraft:book", "#EAD94C", "\u0192", "Functions", "functions",
                "Reusable action sequences you run from NPCs, dialogue or events.",
                List.of("function", "script", "actions", "code", "logic", "events", "triggers"),
                FunctionsMenu::openFor));
        f.add(hub(Category.LOGIC, "minecraft:command_block", "#FF7A7A", "\u2328", "Custom Commands", "commands",
                "Bind a /word in this sandbox to your own actions.",
                List.of("command", "slash", "alias", "warp"), p -> run(p, "commands")));
        f.add(hub(Category.LOGIC, "minecraft:bundle", "#B9A3FF", "\uD83D\uDCE6", "Presets", "presets",
                "Bundles of actions you make once and paste into any action list.",
                List.of("preset", "template", "bundle", "reuse", "library"), PresetsMenu::openFor));
        f.add(hub(Category.LOGIC, "minecraft:compass", "#7FD1B9", "\uD83D\uDDFA", "Regions", "regions",
                "Named areas with their own rules, like PvP or building, and enter or leave logic.",
                List.of("area", "zone", "volume", "pvp", "flags", "protect", "enter", "leave"),
                RegionsMenu::openFor));
        f.add(hub(Category.LOGIC, "minecraft:clock", "#D98CFF", "\u2696", "Game Rules", "gamerules",
                "Set the guest gamemode, fall damage, flight and a locked time of day.",
                List.of("gamemode", "rules", "time", "day", "night", "fall damage", "flight", "fly", "weather"),
                GameRulesMenu::openFor));
        f.add(hub(Category.LOGIC, "minecraft:map", "#7BE05D", "\uD83D\uDCC8", "Statistics", "stats",
                "See this sandbox's stats and your own progress.",
                List.of("stat", "stats", "variables", "score", "points", "coins", "counter"),
                StatsEditor::openStats));
        f.add(hub(Category.LOGIC, "minecraft:gold_block", "#fcca56", "\uD83C\uDFC6", "Leaderboards", "leaderboards",
                "Rank players by any stat your engine tracks.",
                List.of("leaderboard", "top", "ranking", "lb", "highscore"), StatsEditor::openLeaderboards));

        f.add(hub(Category.STUDIO, "minecraft:firework_rocket", "#FF7AC0", "\u2728", "Particles", "particles",
                "Design ambient effects and trails you can play from any behaviour.",
                List.of("particle", "effects", "trail", "ambient", "fx", "aura"), ParticlesMenu::openFor));
        f.add(hub(Category.STUDIO, "minecraft:note_block", "#4FD6E0", "\uD83C\uDFB5", "Sound Studio", "sounds",
                "Compose tunes from notes and save them as play_tune presets.",
                List.of("sound", "music", "tune", "song", "notes", "noteblock", "audio"), TunesMenu::openFor));
        // Custom Heads has not shipped to players: behind Preview until it does.
        if (Preview.enabled()) {
            f.add(hub(Category.STUDIO, "minecraft:creeper_head", "#C08BF0", "\uD83C\uDFAD", "Custom Heads", "heads",
                    "Browse thousands of decorative heads for skins and decorations.",
                    List.of("head", "skull", "decoration", "decor"),
                    p -> HeadBrowserMenu.openFor(p, new HouseManageMenu())));
        }

        f.add(deep(Category.SANDBOX, "minecraft:writable_book", "#F2A65A", "\u270F", "Manage Sandbox", "sandbox",
                "Rename it, change its icon, set its category or publish it.",
                List.of("rename", "name", "icon", "category", "publish", "unpublish", "public", "private",
                        "description"),
                SandboxFeatures::openManage));
        f.add(deep(Category.SANDBOX, "minecraft:ender_eye", "#54b4f0", "\uD83D\uDC41", "Visitor Settings", null,
                "Your personal preferences for how you see other players' effects.",
                List.of("visitor", "hide", "effects", "particles", "visibility"), VisitorSettingsMenu::openFor));
        f.add(deep(Category.SANDBOX, "minecraft:leather_boots", "#4FD6A0", "\uD83D\uDC63", "Preview As Visitor", "visitormode",
                "Step into your sandbox as a guest to test it the way visitors see it.",
                List.of("visitor", "guest", "test", "preview", "visitormode"),
                p -> {
                    p.closeInventory();
                    run(p, "visitormode");
                }));
        f.add(deep(Category.SANDBOX, "minecraft:book", "#fcca56", "\uD83D\uDD16", "Placeholders", "placeholders",
                "The %tokens% you can use in your scoreboard and holograms.",
                List.of("placeholder", "tokens", "variables", "papi"), PlaceholderBrowserMenu::openFor));

        return List.copyOf(f);
    }

    private static Feature hub(Category category, String material, String hex, String icon, String label,
                               @Nullable String cmd, String description, List<String> keywords,
                               Consumer<Player> opener) {
        return new Feature(category, material, hex, icon, label, cmd, description, keywords, true, opener);
    }

    private static Feature deep(Category category, String material, String hex, String icon, String label,
                                @Nullable String cmd, String description, List<String> keywords,
                                Consumer<Player> opener) {
        return new Feature(category, material, hex, icon, label, cmd, description, keywords, false, opener);
    }

    /** For screens whose only entry point is their command: the command keeps its own gates and messages. */
    private static void run(Player player, String command) {
        MinecraftServer.getCommandManager().execute(player, command);
    }

    private static void openBuildTools(Player player) {
        BuildMode.openHub(player);
    }

    private static void openManage(Player player) {
        House house = SandboxServices.houses().byInstance(player.getInstance());
        if (house == null || !SandboxServices.canManage(player, house)) {
            Sounds.fail(player);
            Msg.cant(player, "<red>Stand inside one of your sandboxes to manage it.");
            return;
        }
        SandboxManageMenu.openFor(player, house.slot());
    }
}
