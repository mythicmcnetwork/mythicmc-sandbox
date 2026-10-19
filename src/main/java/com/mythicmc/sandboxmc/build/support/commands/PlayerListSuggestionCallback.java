package com.mythicmc.sandboxmc.build.support.commands;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.suggestion.Suggestion;
import net.minestom.server.command.builder.suggestion.SuggestionCallback;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PlayerListSuggestionCallback implements SuggestionCallback {
    @Override
    public void apply(@NotNull CommandSender sender, @NotNull CommandContext context, @NotNull Suggestion suggestion) {
        if (!(sender instanceof Player player)) {
            return;
        }
        BuildPlayer buildPlayer = BuildPlayer.of(player);
        String input = suggestion.getInput().toLowerCase();
        buildPlayer.getInstance().getPlayers().stream()
                .map(Player::getUsername)
                .filter(name -> name.toLowerCase().startsWith(input))
                .forEach(name -> suggestion.addEntry(new SuggestionEntry(name)));
    }
}
