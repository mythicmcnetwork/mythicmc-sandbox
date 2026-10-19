package com.mythicmc.sandboxmc.build.menu.patterns.tinker;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ConfirmPaddingButton;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayout;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.*;


public class TinkerBlockMenu extends ChestMenu {
    private final ChestMenu parent;
    private final Block block;
    private final Block defaultBlock;

    private CreativeConsumer<Block> onEdit = null;
    private CreativeConsumer<Block> onComplete = null;

    private static final Map<Block, List<PropertyOptions>> OPTIONS_BY_BLOCK = new HashMap<>();

    private final Map<String, Cycle<PropertyOption>> cycleByProperty = new LinkedHashMap<>();

    public TinkerBlockMenu(ChestMenu parent, Block block) {
        super(Strings.text("build.menu.patterns.tinker.tinker-block-menu.title"));
        this.parent = parent;
        this.block = block;
        this.defaultBlock = block.defaultState();
        setBreadcrumbs(parent, Strings.text("build.menu.patterns.tinker.tinker-block-menu.breadcrumb-title", "block", BlockFmt.getName(block)),
                Strings.text("build.menu.patterns.tinker.tinker-block-menu.breadcrumb-subtitle"));
    }

    public TinkerBlockMenu withOnEdit(CreativeConsumer<Block> onEdit) {
        this.onEdit = onEdit;
        return this;
    }


    public TinkerBlockMenu withOnComplete(CreativeConsumer<Block> onComplete) {
        this.onComplete = onComplete;
        return this;
    }

    @Override
    protected void registerButtons() {
        List<PropertyOptions> options = getOptionsForBlock(defaultBlock);

        Map<String, Collection<String>> properties = TinkeredBlock.propertyOptions(defaultBlock);
        cycleByProperty.clear();
        properties.forEach((key, values) -> {
            Cycle<PropertyOption> cycle = createCycle(key, values);
            PropertyOption selected = getOptionForBlock(key, block);
            cycle.select(selected);
            cycleByProperty.put(key, cycle);
        });

        int confirmSlot = size.bottomCenter();

        ChestLayout layout = spaceOut8(properties.size());
        layout.distribute(options, (slot, prop) -> {
            Cycle<PropertyOption> cycle = cycleByProperty.get(prop.key());
            CycleButton<PropertyOption> button = new CycleButton<>(cycle, slot)
                    .withTitle(MiniText.mm(Strings.text("build.menu.patterns.tinker.tinker-block-menu.property-title", "key", prop.key())))
                    .withDescription(new Lore().add(MiniText.mm(Strings.text("build.menu.patterns.tinker.tinker-block-menu.property-of", "block", BlockFmt.getName(block)))).asList())
                    .withOnClick((p, opt) -> {
                        ChestMenuInv.rerenderButton(confirmSlot, p);
                        ChestMenuInv.rerenderButton(confirmSlot + 2, p);
                        if (onEdit != null) {
                            onEdit.accept(BuildPlayer.of(p), generateTinkeredBlock());
                        }
                    })
                    .withIcon(PropertyIcons.get(block, prop.key()));
            reg(slot, button);
        });

        reg(confirmSlot - 2, new GoBackButton(parent));
        if (parent != null) {
            reg().breadcrumbs();
        }

        if (onComplete == null) {
            reg(confirmSlot, new PickupTinkerBlockButton(this));
        } else {
            reg(confirmSlot - 1, new ConfirmPaddingButton());
            reg(confirmSlot + 1, new ConfirmPaddingButton());
            reg(confirmSlot, new ChestButton() {
                @Override
                public void clickButton(Player p, ButtonClick click) {
                    BuildPlayer player = BuildPlayer.of(p);
                    Block tinkered = generateTinkeredBlock();
                    onComplete.accept(player, tinkered);
                }

                @Override
                public ItemStack renderButton(Player player) {
                    Component name = MiniText.mm(Strings.text("build.menu.patterns.tinker.tinker-block-menu.confirm-title"));

                    Lore lore = new Lore();
                    lore.add(MiniText.mm(Strings.text("build.menu.patterns.tinker.tinker-block-menu.confirm-for", "block", BlockFmt.getName(block))));
                    lore.addEmpty();

                    cycleByProperty.forEach((property, cycle) -> {
                        lore.add(MiniText.mm("<title>" + String.valueOf(property) + ": <white>" + String.valueOf(cycle.getSelected().label())));
                    });
                    lore.addEmpty();
                    lore.add(Strings.text("build.menu.patterns.tinker.tinker-block-menu.lore.cta"));

                    Material icon = block.registry().material();
                    if (icon == null) {
                        icon = Material.GREEN_TERRACOTTA;
                    }
                    return MenuStack.of(icon, name, lore);
                }
            });
            reg(confirmSlot + 2, new PickupTinkerBlockButton(this));
        }
    }

    private static ChestLayout spaceOut8(int amount) {
        return switch (amount) {
            case 1 -> new ChestLayout(13);
            case 2 -> new ChestLayout(12, 14);
            case 3 -> new ChestLayout(11, 13, 15);
            case 4 -> new ChestLayout(10, 12, 14, 16);
            case 5 -> new ChestLayout(10, 12, 14, 16, 31);
            case 6 -> new ChestLayout(10, 12, 14, 16, 30, 32);
            case 7 -> new ChestLayout(10, 12, 14, 16, 29, 31, 33);
            default -> new ChestLayout(10, 12, 14, 16, 28, 30, 32, 34);
        };
    }

    public Block generateTinkeredBlock() {
        Map<String, String> properties = new HashMap<>(cycleByProperty.size());
        cycleByProperty.forEach((key, cycle) -> properties.put(key, cycle.getSelected().value));
        return block.withProperties(properties);
    }

    private static List<PropertyOptions> getOptionsForBlock(Block block) {
        return OPTIONS_BY_BLOCK.computeIfAbsent(block, b -> {
            Map<String, Collection<String>> fromRegistry = TinkeredBlock.propertyOptions(b);
            List<PropertyOptions> list = new ArrayList<>(fromRegistry.size());
            fromRegistry.forEach((key, values) -> list.add(new PropertyOptions(key, new ArrayList<>(values))));
            return list;
        });
    }

    private Cycle<PropertyOption> createCycle(String key, Collection<String> values) {
        List<PropertyOption> options = values.stream()
                .map(PropertyOption::new)
                .sorted(Comparator.comparingInt(opt -> {
                    String defaultValue = defaultBlock.getProperty(key);
                    return opt.value.equals(defaultValue) ? -1 : 1;
                }))
                .toList();
        return new Cycle<>(options);
    }

    record PropertyOption(String value) implements CycleLabelable {
        public String label() {
            return value;
        }
    }

    private PropertyOption getOptionForBlock(String key, Block block) {
        String value = block.getProperty(key);
        return new PropertyOption(value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
