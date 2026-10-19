package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayout;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionProxy;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public class ChoosePatternMenu extends ChestMenu {
    private final ChestMenu parent;
    private final CreativeConsumer<CreativePattern> callback;

    private @Nullable CreativePattern existing;

    public ChoosePatternMenu(ChestMenu parent, CreativeConsumer<CreativePattern> callback) {
        super(parent == null
                ? Strings.text("build.menu.patterns.use.choose-pattern-menu.title-root", "icon", PatternSelectionProxy.ICON)
                : Strings.text("build.menu.patterns.use.choose-pattern-menu.title"));
        this.parent = parent;
        this.callback = callback;

        if (parent != null) {
            setBreadcrumbs(parent, Strings.text("build.menu.patterns.use.choose-pattern-menu.title"),
                    Strings.text("build.menu.patterns.use.choose-pattern-menu.breadcrumb-subtitle"));
        }
    }

    public ChoosePatternMenu editing(@Nullable CreativePattern pattern) {
        this.existing = pattern;
        return this;
    }

    @Override
    protected void registerButtons() {
        List<PatternType> types = PatternType.TYPES_EXCEPT_SINGLE;
        ChestLayout layout = ChestLayouts.centeredSecondRowSpaced(types.size());
        layout.distribute(types, (slot, patternType) ->{
            reg(slot + 9, new CreatePatternTypeButton(patternType, callback));
        });

        reg().goBack(parent);
        reg().breadcrumbs();
        if (com.mythicmc.sandboxmc.util.Preview.enabled()) {
            reg(size.bottomCenter() + 1, new OpenSavedGradientsButton(this, callback));
        }
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (click.isRightClick()) {
            if (existing == null || existing instanceof SingleBlockPattern) {
                super.clickButton(player, click);
                return;
            }

            ChestMenu editMenu = existing.getType().createEditMenu(parent, existing, callback);
            if (editMenu != null) {
                editMenu.clickButton(player, click);
                return;
            }
        }

        super.clickButton(player, click);
    }

    @Override
    public ItemStack renderButton(Player player) {
        if (existing == null || existing instanceof SingleBlockPattern) {
            Component name = MiniText.mm(Strings.text("build.menu.patterns.use.choose-pattern-menu.use-title"));

            Lore lore = new Lore();
            lore.wrap(Strings.text("build.menu.patterns.use.choose-pattern-menu.use.description"));
            lore.addEmpty();
            lore.add(Strings.text("build.menu.patterns.use.choose-pattern-menu.use.cta"));

            return MenuStack.of(Material.PINK_GLAZED_TERRACOTTA, name, lore);
        } else {
            Component name = MiniText.mm(Strings.text("build.menu.patterns.use.choose-pattern-menu.edit-title"));

            Lore lore = new Lore();
            lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.choose-pattern-menu.edit.type", "type", existing.getType().getName())));
            lore.add(existing.lore());
            lore.addEmpty();
            if (existing.getType().hasEditMenu()) {
                lore.add(Strings.text("build.menu.patterns.use.choose-pattern-menu.edit.right-click"));
                lore.add(Strings.text("build.menu.patterns.use.choose-pattern-menu.edit.left-click"));
            } else {
                lore.add(Strings.text("build.menu.patterns.use.choose-pattern-menu.edit.cta"));
            }

            return existing.icon().name(name).lore(lore).build();
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
