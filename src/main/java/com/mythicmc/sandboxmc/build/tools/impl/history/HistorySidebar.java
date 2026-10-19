package com.mythicmc.sandboxmc.build.tools.impl.history;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.history.ChangeRecord;
import com.mythicmc.sandboxmc.build.history.History;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.support.TimeFmt;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool.*;

public class HistorySidebar implements ToolSidebar<Settings, Preferences> {
    @Override
    public Lore generate(BuildPlayer player, Settings settings, Preferences preferences) {
        Lore lore = new Lore();
        History history = player.getHistory();

        List<ChangeRecord> future = history.getFuture();
        int futureLimit = 3;
        if (!future.isEmpty()) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.history.history-sidebar.future")));
            lore.add(renderRecords(future, futureLimit));
            lore.addEmpty();
        }

        lore.add(MiniText.mm(Strings.text("build.tools.impl.history.history-sidebar.past")));
        List<ChangeRecord> past = history.getPast().reversed();
        int pastLimit = 9 - Math.min(futureLimit, future.size());
        lore.add(renderRecords(past, pastLimit));

        return lore;
    }

    private Lore renderRecords(List<ChangeRecord> records, int limit) {
        Lore lore = new Lore();
        if (records.isEmpty()) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.history.history-sidebar.empty")));
        } else {
            List<String> timeFmts = records.stream().limit(limit).map(r -> TimeFmt.singleLetterAgo(r.endTimestamp())).toList();
            boolean pad = timeFmts.stream().anyMatch(fmt -> fmt.length() > 2);
            for (int i = 0; i < Math.min(records.size(), limit); ++i) {
                ChangeRecord change = records.get(i);
                String timeFmt = TimeFmt.singleLetterAgo(change.endTimestamp());
                if (pad && timeFmt.length() == 2) {
                    timeFmt = "..." + timeFmt;
                }
                String changeFmt = change.meta().changeTitleMM();
                lore.add(MiniText.mm(Strings.text("build.tools.impl.history.history-sidebar.record", "time", String.valueOf(timeFmt), "change", String.valueOf(changeFmt))));
            }
        }
        return lore;
    }
}
