package com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.menu.patterns.BlockSelectionMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;

import java.util.List;

public class GradientStepButton implements ChestButton {
    private static final List<String> COLOR_PROMPT = Strings.lines("build.patterns.impl.gradient.menu.gradient-step-button.color-prompt");

    private final GradientPatternMenu menu;
    private final int step;

    public GradientStepButton(GradientPatternMenu menu, int step) {
        this.menu = menu;
        this.step = step;
    }

    private boolean isEnd() {
        return step == 0 || step == menu.getPattern().lastStep();
    }

    private boolean isStart() {
        return step == 0;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        GradientPattern gradient = menu.getPattern();

        if (isEnd()) {
            if (click.isRightClick()) {
                new BlockSelectionMenu(menu, this::onChooseColorFromBlock).display(p);
            } else {
                SignInput.open(p, COLOR_PROMPT, typed -> onTypedColor(p, typed));
            }
            return;
        }

        if (click.isSneakClick() && gradient.canRemoveBlock()) {
            menu.updateAndDisplay(player, gradient.withOneFewerBlock());
            player.playSound(SoundEvent.BLOCK_BAMBOO_WOOD_BREAK, Pitch.rng(1.3, 0.1), 0.7);
            return;
        }

        if (click.isRightClick() && gradient.isPinned(step)) {
            menu.updateAndDisplay(player, gradient.withUnpinned(step));
            player.playSound(SoundEvent.BLOCK_AMETHYST_BLOCK_CHIME, Pitch.rng(1.3, 0.1), 0.7);
            return;
        }

        new BlockSelectionMenu(menu, this::onChoosePinned).display(p);
    }

    private void onTypedColor(Player p, String typed) {
        BuildPlayer player = BuildPlayer.of(p);

        Integer color = parseHex(typed);
        if (color == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.bzzt-title"),
                    MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.not-hex-color")));
            player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
            menu.reload().display(p);
            return;
        }

        apply(player, color);
    }

    private void onChooseColorFromBlock(BuildPlayer player, Block block) {
        GradientPattern gradient = menu.getPattern();
        menu.updateAndDisplay(player, isStart() ? gradient.withFromBlock(block) : gradient.withToBlock(block));
        player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, Pitch.rng(2.0, 0.1), 0.7);
    }

    private void apply(BuildPlayer player, int color) {
        GradientPattern gradient = menu.getPattern();
        menu.updateAndDisplay(player, isStart() ? gradient.withFromColor(color) : gradient.withToColor(color));
        player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, Pitch.rng(2.0, 0.1), 0.7);
    }

    private void onChoosePinned(BuildPlayer player, Block block) {
        menu.updateAndDisplay(player, menu.getPattern().withPinned(step, block));
        player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, Pitch.rng(2.0, 0.1), 0.7);
    }

    static Integer parseHex(String typed) {
        if (typed == null) {
            return null;
        }
        String cleaned = typed.strip().replace("#", "");
        if (cleaned.length() == 3) {
            StringBuilder expanded = new StringBuilder(6);
            for (char c : cleaned.toCharArray()) {
                expanded.append(c).append(c);
            }
            cleaned = expanded.toString();
        }
        if (cleaned.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(cleaned, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public ItemStack renderButton(Player p) {
        GradientPattern gradient = menu.getPattern();
        Block block = gradient.step(step);
        int color = isStart() ? gradient.getFromColor() : gradient.getToColor();

        Component name = isEnd()
                ? MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.end-name",
                        "hex", GradientPattern.hex(color), "label", gradient.endLabel(isStart())))
                : MiniText.mm("<gray>" + TinkeredBlock.getNameMM(block));

        Lore lore = new Lore();
        if (isEnd()) {
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.end-of-fade")));
            lore.addEmpty();
            lore.add(MiniText.mm(gradient.getEndBlock(isStart()) != null
                    ? Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.put-by-you")
                    : Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.closest-block")));
            lore.addEmpty();
            lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.click-type-color"));
            lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.click-put-block"));
            return new SingleBlockPattern(block).icon().name(name).lore(lore).hideFlags().build();
        }

        GradientPattern.Mix mix = gradient.mixAt(step);
        if (!mix.isPure()) {
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.mix-lore",
                    "lower-percent", percent(1 - mix.upperShare()), "lower-name", TinkeredBlock.getNameMM(mix.lower()),
                    "upper-percent", percent(mix.upperShare()), "upper-name", TinkeredBlock.getNameMM(mix.upper()))));
            lore.addEmpty();
        }

        if (gradient.isPinned(step)) {
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.set-by-you")));
            lore.addEmpty();
            lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.click-pick-another"));
            lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.click-let-fill"));
        } else {
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.filled-from-ends")));
            lore.addEmpty();
            lore.add(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.click-pick-yourself"));
        }
        if (gradient.canRemoveBlock()) {
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.gradient-step-button.sneak-click-fewer")));
        }

        return new SingleBlockPattern(block).icon().name(name).lore(lore).hideFlags().build();
    }

    private static long percent(double share) {
        return Math.round(share * 100);
    }
}
