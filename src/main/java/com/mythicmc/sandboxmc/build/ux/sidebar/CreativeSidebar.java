package com.mythicmc.sandboxmc.build.ux.sidebar;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.support.ComponentWrapper;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.CreativeMode;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.NoCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.OneCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.storage.playerdata.SelectionColors;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.WorldClip;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.PastingSelection;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.scoreboard.Board;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.ux.VisualIdentity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.item.ItemStack;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.mythicmc.sandboxmc.build.support.PointFmt.fmt10k;

public class CreativeSidebar {

    private static final int MAX_LINES = 15;

    private final BuildPlayer player;

    public CreativeSidebar(BuildPlayer player) {
        this.player = player;
    }

    public Board.Override render() {
        // Outside a creative instance render nothing, so the Board falls back; renderLines casts to CreativeInstance.
        if (!(player.getPlayer().getInstance() instanceof CreativeInstance)) {
            return null;
        }
        List<Component> lines = renderLines();
        if (lines.size() > MAX_LINES) {
            lines = lines.subList(0, MAX_LINES);
        }
        return new Board.Override(renderTitle(), lines);
    }

    public Component renderTitle() {
        return MiniText.mm(VisualIdentity.BOARD_WORDMARK_MM);
    }

    public List<Component> renderLines() {
        List<Component> lore = new ArrayList<>();

        CreativeInstance instance = player.getInstance();

        lore.add(MiniText.mm("<dark_gray>" + VisualIdentity.BUILD_MODE_LABEL
                + " <" + VisualIdentity.INFRA + ">• <gray>" + instance.getCuteName()));
        lore.add(Component.empty());
        int emptySize = lore.size();

        List<List<Component>> sections = new ArrayList<>();
        Consumer<List<Component>> addSection = section -> {
            if (section.isEmpty()) return;
            sections.add(section);
        };

        ItemStack inHand = player.getItemInMainHand();
        CreativeMode creative = player.getCreative();

        CreativeTool<?, ?> tool = creative.getToolsListener().get(inHand);
        Lore toolSidebar = tool == null ? null : tool.generateSidebar(player, inHand);

        if (toolSidebar != null) {
            addSection.accept(toolSidebar.asList());
        } else {
            addSection.accept(renderSelection());
            addSection.accept(renderPastingSelection().asList());
        }

        for (int i = 0; i < sections.size(); ++i) {
            lore.addAll(sections.get(i));

            boolean lastSection = i == sections.size() - 1;
            if (!lastSection) {
                lore.add(Component.empty());
            }
        }

        if (lore.size() == emptySize) {
            lore.addAll(ComponentWrapper.wrap(
                    MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.no-tool-hint")), 22));
        }

        if (lore.size() <= MAX_LINES - 2) {
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.controls-hint", "infra", VisualIdentity.INFRA)));
        }

        return lore;
    }

    private List<Component> renderSelection() {
        List<Component> lore = new ArrayList<>();

        SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();
        TextColor color1 = TextColor.color(selectionColors.getOneSelection());
        TextColor color2 = TextColor.color(selectionColors.getFullSelection());

        switch (player.getSelection()) {
            case NoCuboidSelection _ -> {
                if (player.isHoldingTool(CreativeToolType.SELECTION)) {
                    lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.selection-title",
                            "sel", VisualIdentity.SELECTION, "icon", MiniText.SELECTION_ICON)));
                    lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.click-a-block", "cta", VisualIdentity.CTA)));
                }
            }
            case OneCuboidSelection s -> {
                lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.selection-title",
                        "sel", VisualIdentity.SELECTION, "icon", MiniText.SELECTION_ICON)));
                lore.add(MiniText.mm("<dark_gray>1 <" + String.valueOf(color1.asHexString()) + ">" + String.valueOf(fmt10k(s.getPos1()))));
                lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.click-another-block", "cta", VisualIdentity.CTA)));
            }
            case TwoCuboidSelection s -> {
                BoundingBox cuboid = s.getCuboid();
                long volume = BoundingBoxUtils.volumeRounded(cuboid);
                String volumeFmt = NumberFormat.getInstance().format(volume);
                String blocksFmt = volumeFmt + (volume == 1
                        ? Strings.text("build.ux.sidebar.creative-sidebar.blocks-count.one")
                        : Strings.text("build.ux.sidebar.creative-sidebar.blocks-count.many"));
                lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.selection-title-with-count",
                        "sel", VisualIdentity.SELECTION, "icon", MiniText.SELECTION_ICON, "blocks", blocksFmt)));
                lore.add(MiniText.mm("<dark_gray>1 <" + String.valueOf(color1.asHexString()) + ">" + String.valueOf(fmt10k(s.getPos1()))));
                lore.add(MiniText.mm("<dark_gray>2 <" + String.valueOf(color2.asHexString()) + ">" + String.valueOf(fmt10k(s.getPos2()))));
                lore.add(MiniText.mm("<dark_gray>↳ <gray>" + (int) cuboid.width() + "×"
                        + (int) cuboid.height() + "×" + (int) cuboid.depth()));
            }
        }

        return lore;
    }

    private Lore renderPastingSelection() {
        Lore lore = new Lore();
        if (!(player.getPasteSelection() instanceof PastingSelection pasting)) {
            return lore;
        }

        WorldClip clip = pasting.getClip();
        int clipIndex = player.getClipboard().getClipIndex(clip);
        if (clip == null || clipIndex < 0) {
            lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.unknown-clip")));
            return lore;
        }

        int secondsLeft = (int) Math.ceil(pasting.getTicksUntilDisappear() / 20.0);

        lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.clipboard-header",
                "infra", VisualIdentity.INFRA, "index", clipIndex + 1, "seconds", secondsLeft)));

        BoundingBox bb = clip.volume().toCuboid();

        long volume = BoundingBoxUtils.volumeRounded(bb);
        String volumeFmt = NumberFmt.NO_DECIMAL.format(volume);
        lore.add(MiniText.mm(Strings.text("build.ux.sidebar.creative-sidebar.clipboard-dims",
                "w", (int) bb.width(), "h", (int) bb.height(), "d", (int) bb.depth(), "volume", volumeFmt)));

        return lore;
    }
}
