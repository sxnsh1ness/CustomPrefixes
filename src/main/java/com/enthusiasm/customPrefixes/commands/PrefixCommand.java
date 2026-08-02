package com.enthusiasm.customPrefixes.commands;

import com.enthusiasm.customPrefixes.CustomPrefixesPlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class PrefixCommand implements TabExecutor {
    private final CustomPrefixesPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public PrefixCommand(CustomPrefixesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NonNull CommandSender sender, @NonNull Command command, @NonNull String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(mm.deserialize("<red>Использование: /prefix <set|clear> [текст]"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "set" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Только игроки могут изменять свой префикс!");
                    return true;
                }
                if (!player.hasPermission("customprefixes.use")) {
                    player.sendMessage(plugin.getMsg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(mm.deserialize("<red>Использование: /prefix set <префикс>"));
                    return true;
                }

                String rawInput = String.join(" ", List.of(args).subList(1, args.length));
                String processedInput = convertLegacyToMiniMessage(rawInput);

                boolean hasBypass = player.hasPermission("customprefixes.bypass") || player.hasPermission("customprefixes.admin");

                if (!hasBypass) {
                    if (hasForbiddenFormatting(rawInput, processedInput)) {
                        player.sendMessage(plugin.getMsg("format-not-allowed"));
                        return true;
                    }

                    String visibleText = getVisibleText(processedInput);

                    int min = plugin.getConfig().getInt("custom-prefix.min-length", 2);
                    int max = plugin.getConfig().getInt("custom-prefix.max-length", 16);

                    if (visibleText.length() < min) {
                        player.sendMessage(plugin.getMsg("too-short").replaceText(b -> b.matchLiteral("{min}").replacement(String.valueOf(min))));
                        return true;
                    }
                    if (visibleText.length() > max) {
                        player.sendMessage(plugin.getMsg("too-long").replaceText(b -> b.matchLiteral("{max}").replacement(String.valueOf(max))));
                        return true;
                    }

                    if (isBlocked(visibleText)) {
                        player.sendMessage(plugin.getMsg("blocked-word"));
                        return true;
                    }
                }

                String formatTemplate = plugin.getConfig().getString("custom-prefix.format", "<white>[{prefix}<white>] ");
                String finalPrefix = formatTemplate.replace("{prefix}", processedInput);

                int priority = plugin.getConfig().getInt("custom-prefix.priority", 100);
                plugin.getLuckPermsService().setPrefix(player.getUniqueId(), finalPrefix, priority)
                        .thenRun(() -> player.sendMessage(plugin.getMsg("set-success")
                                .replaceText(b -> b.matchLiteral("{prefix}").replacement(mm.deserialize(finalPrefix)))));
            }
            case "clear" -> {
                if (!(sender instanceof Player player)) return true;
                plugin.getLuckPermsService().clearPrefix(player.getUniqueId())
                        .thenRun(() -> player.sendMessage(plugin.getMsg("clear-success")));
            }
            case "setplayer" -> {
                if (!sender.hasPermission("customprefixes.admin")) {
                    sender.sendMessage(plugin.getMsg("no-permission"));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(mm.deserialize("<red>Использование: /prefix setplayer <игрок> <префикс>"));
                    return true;
                }

                String targetName = args[1];
                String rawInput = String.join(" ", List.of(args).subList(2, args.length));
                String processedInput = convertLegacyToMiniMessage(rawInput);

                String formatTemplate = plugin.getConfig().getString("custom-prefix.format", "<white>[{prefix}<white>] ");
                String finalPrefix = formatTemplate.replace("{prefix}", processedInput);
                int priority = plugin.getConfig().getInt("custom-prefix.priority", 100);

                // Поиск UUID по имени (поддерживает оффлайн игроков)
                plugin.getLuckPermsService().getUniqueId(targetName).thenAccept(uuid -> {
                    if (uuid == null) {
                        sender.sendMessage(plugin.getMsg("player-not-found"));
                        return;
                    }

                    plugin.getLuckPermsService().setPrefix(uuid, finalPrefix, priority)
                            .thenRun(() -> sender.sendMessage(plugin.getMsg("admin-set-success")
                                    .replaceText(b -> b.matchLiteral("{player}").replacement(targetName))
                                    .replaceText(b -> b.matchLiteral("{prefix}").replacement(mm.deserialize(finalPrefix)))));
                });
            }
            case "clearplayer" -> {
                if (!sender.hasPermission("customprefixes.admin")) {
                    sender.sendMessage(plugin.getMsg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(mm.deserialize("<red>Использование: /prefix clearplayer <игрок>"));
                    return true;
                }

                String targetName = args[1];

                // Поиск UUID по имени (поддерживает оффлайн игроков)
                plugin.getLuckPermsService().getUniqueId(targetName).thenAccept(uuid -> {
                    if (uuid == null) {
                        sender.sendMessage(plugin.getMsg("player-not-found"));
                        return;
                    }

                    plugin.getLuckPermsService().clearPrefix(uuid)
                            .thenRun(() -> sender.sendMessage(plugin.getMsg("admin-clear-success")
                                    .replaceText(b -> b.matchLiteral("{player}").replacement(targetName))));
                });
            }
            case "reload" -> {
                if (!sender.hasPermission("customprefixes.admin")) {
                    sender.sendMessage(plugin.getMsg("no-permission"));
                    return true;
                }
                plugin.reloadConfig();
                sender.sendMessage(plugin.getMsg("reload-success"));
            }
        }
        return true;
    }

    /**
     * Проверяет наличие запрещенных форматирований (&k, &l, &m, &n, &o)
     */
    private boolean hasForbiddenFormatting(String rawInput, String processedInput) {
        String raw = rawInput.toLowerCase();
        String processed = processedInput.toLowerCase();

        boolean denyObfuscated = plugin.getConfig().getBoolean("custom-prefix.deny-formats.obfuscated", true);
        boolean denyBold = plugin.getConfig().getBoolean("custom-prefix.deny-formats.bold", true);
        boolean denyUnderline = plugin.getConfig().getBoolean("custom-prefix.deny-formats.underline", true);
        boolean denyStrikethrough = plugin.getConfig().getBoolean("custom-prefix.deny-formats.strikethrough", true);
        boolean denyItalic = plugin.getConfig().getBoolean("custom-prefix.deny-formats.italic", false);

        if (denyObfuscated && (raw.contains("&k") || raw.contains("§k") || processed.contains("<obfuscated>") || processed.contains("<magic>") || processed.contains("<k>"))) {
            return true;
        }
        if (denyBold && (raw.contains("&l") || raw.contains("§l") || processed.contains("<bold>") || processed.contains("<b>"))) {
            return true;
        }
        if (denyUnderline && (raw.contains("&n") || raw.contains("§n") || processed.contains("<underlined>") || processed.contains("<u>"))) {
            return true;
        }
        if (denyStrikethrough && (raw.contains("&m") || raw.contains("§m") || processed.contains("<strikethrough>") || processed.contains("<st>"))) {
            return true;
        }
        return denyItalic && (raw.contains("&o") || raw.contains("§o") || processed.contains("<italic>") || processed.contains("<i>"));
    }

    /**
     * Конвертирует legacy & символы и HEX-коды в соответствующие теги MiniMessage
     */
    private String convertLegacyToMiniMessage(String input) {
        if (input == null) return "";

        String result = input.replaceAll("&#([a-fA-F0-9]{6})", "<#$1>");

        return result
                .replace("&0", "<black>")
                .replace("&1", "<dark_blue>")
                .replace("&2", "<dark_green>")
                .replace("&3", "<dark_aqua>")
                .replace("&4", "<dark_red>")
                .replace("&5", "<dark_purple>")
                .replace("&6", "<gold>")
                .replace("&7", "<gray>")
                .replace("&8", "<dark_gray>")
                .replace("&9", "<blue>")
                .replace("&a", "<green>")
                .replace("&b", "<aqua>")
                .replace("&c", "<red>")
                .replace("&d", "<light_purple>")
                .replace("&e", "<yellow>")
                .replace("&f", "<white>")
                .replace("&k", "<obfuscated>")
                .replace("&l", "<bold>")
                .replace("&m", "<strikethrough>")
                .replace("&n", "<underlined>")
                .replace("&o", "<italic>")
                .replace("&r", "<reset>");
    }

    private String getVisibleText(String input) {
        return mm.stripTags(input).trim();
    }

    private boolean isBlocked(String visibleText) {
        String normalized = visibleText.toLowerCase().replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ]", "");

        List<String> blockedWords = plugin.getConfig().getStringList("custom-prefix.blocked-words");
        for (String word : blockedWords) {
            String cleanWord = word.toLowerCase().replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ]", "");
            if (!cleanWord.isEmpty() && normalized.contains(cleanWord)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> sub = new ArrayList<>();
            if (sender.hasPermission("multiprefix.use")) {
                sub.add("set");
                sub.add("clear");
            }
            if (sender.hasPermission("multiprefix.admin")) {
                sub.add("setplayer");
                sub.add("clearplayer");
                sub.add("reload");
            }
            return StringUtil.copyPartialMatches(args[0], sub, new ArrayList<>());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();

            // Подтягивание ников оффлайн и онлайн игроков для команд админа
            if ((sub.equals("setplayer") || sub.equals("clearplayer")) && sender.hasPermission("multiprefix.admin")) {
                List<String> playerNames = Arrays.stream(Bukkit.getOfflinePlayers())
                        .map(OfflinePlayer::getName)
                        .filter(Objects::nonNull)
                        .toList();
                return StringUtil.copyPartialMatches(args[1], playerNames, new ArrayList<>());
            }

            if (sub.equals("set") && sender.hasPermission("multiprefix.use")) {
                List<String> hints = List.of("&a", "&b", "&c", "&e", "&#ff5555", "<red>", "<gradient:#ffaa00:#ff5555>");
                return StringUtil.copyPartialMatches(args[1], hints, new ArrayList<>());
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("setplayer") && sender.hasPermission("multiprefix.admin")) {
            List<String> hints = List.of("&a", "&b", "&c", "&e", "&#ff5555", "<red>", "<gradient:#ffaa00:#ff5555>");
            return StringUtil.copyPartialMatches(args[2], hints, new ArrayList<>());
        }

        return List.of();
    }
}
