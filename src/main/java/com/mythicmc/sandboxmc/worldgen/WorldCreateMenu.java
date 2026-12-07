package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.region.ActionButton;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;

/** Pick a generator, name the world on a sign. Admin mode makes a network world, otherwise it is yours. */
public final class WorldCreateMenu extends ChestMenu {

    private static final int MAX_NAME = 24;

    private final WorldStore worlds;
    private final WorldsMenu parent;
    private final MenuList<GeneratorDef> list;

    public WorldCreateMenu(WorldStore worlds, WorldsMenu parent) {
        super(Strings.text("worldgen.world-create-menu.title"));
        this.worlds = worlds;
        this.parent = parent;
        this.list = new MenuList<GeneratorDef>(this, ChestLayouts.INSIDE,
                gen -> new ActionButton(() -> renderGenerator(gen), (p, click) -> onGeneratorClick(p, gen)))
                .withSearch(gen -> gen.name);
        setTitleFunction(p -> list.titleWithPages(MiniText.mm(Strings.text(p, "worldgen.world-create-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(worlds.generators().all()), this::reg);
        reg(size.bottomCenter(), new GoBackButton(parent).withReloadOnClick(true));
    }

    private ItemStack renderGenerator(GeneratorDef gen) {
        Lore lore = new Lore();
        String descriptionKey = "worldgen.generator." + gen.id + ".description";
        String description = String.join(" ", Strings.has(descriptionKey) ? Strings.lines(descriptionKey) : gen.description);
        if (!description.isBlank()) {
            lore.wrap("<gray>" + MiniText.escape(description));
            lore.addEmpty();
        }
        lore.add(Strings.text("worldgen.world-create-menu.generator.terrain",
                "mode", WorldsMenu.modeName(null, gen.terrain.mode().name())));
        lore.addEmpty();
        lore.add(Strings.text("worldgen.world-create-menu.generator.cta"));
        return MenuStack.of(WorldsMenu.icon(gen), MiniText.mm(Strings.text("worldgen.world-create-menu.generator.name",
                "color", gen.themeColor, "name", WorldsMenu.generatorName(null, gen))), lore);
    }

    private void onGeneratorClick(Player player, GeneratorDef gen) {
        if (parent.atCap(player)) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.at-cap",
                    "max", WorldStore.PER_PLAYER)));
            return;
        }
        Sounds.click(player);
        SignUX.display(player, SignUX.inputLines(Strings.text(player, "worldgen.world-create-menu.sign")), inputs -> {
            String name = inputs[0].trim();
            if (name.isEmpty() || name.length() > MAX_NAME) {
                Sounds.fail(player);
                player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.world-create-menu.error.name",
                        "max", MAX_NAME)));
                reload().display(player);
                return;
            }
            WorldInstance world = worlds.create(name, gen.id, System.nanoTime(),
                    AdminMode.isActive(player) ? null : player.getUuid());
            if (world == null) {
                Sounds.fail(player);
                player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(player, "worldgen.worlds-menu.error.at-cap",
                        "max", WorldStore.PER_PLAYER)));
                parent.open(player);
                return;
            }
            Sounds.success(player);
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(player, "worldgen.world-create-menu.created",
                    "world", MiniText.escape(name))));
            Msg.changed(player, Msg.SUCCESS, "worldgen.world-create-menu.feedback.subject",
                    "worldgen.world-create-menu.feedback.created", "world", MiniText.escape(name));
            new WorldManageMenu(worlds, world.id, parent).open(player);
        });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("every player may create and manage their own worlds");
    }
}
