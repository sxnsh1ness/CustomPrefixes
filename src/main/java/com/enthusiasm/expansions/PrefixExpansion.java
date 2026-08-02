package com.enthusiasm.expansions;

import com.enthusiasm.CustomPrefixesPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PrefixExpansion extends PlaceholderExpansion {
    private final CustomPrefixesPlugin plugin;

    public PrefixExpansion(CustomPrefixesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "customprefixes"; // Плейсхолдеры будут начинаться с %customprefixes_...%
    }

    @Override
    public @NotNull String getAuthor() {
        return "Sxnsh1ne";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true; // Не сбрасывать расширение при выполнении /papi reload
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        User user = LuckPermsProvider.get().getUserManager().getUser(player.getUniqueId());
        if (user == null) return "";

        // Кастомный префикс из MetaNode
        String customPrefix = user.getCachedData().getMetaData().getMetaValue("custom-prefix");
        if (customPrefix == null) customPrefix = "";

        // Префикс группы из LuckPerms
        String groupPrefix = user.getCachedData().getMetaData().getPrefix();
        if (groupPrefix == null) groupPrefix = "";

        return switch (params.toLowerCase()) {
            // Только кастомный префикс
            case "prefix" -> customPrefix;
            case "prefix_legacy" -> plugin.toLegacyColors(customPrefix);
            case "prefix_plain" -> plugin.getMiniMessage().stripTags(customPrefix).trim();

            // Только префикс группы
            case "group_prefix" -> groupPrefix;
            case "group_prefix_legacy" -> plugin.toLegacyColors(groupPrefix);

            // Объединенный префикс (Группа + Кастомный)
            case "combined" -> groupPrefix + customPrefix;
            case "combined_legacy" -> plugin.toLegacyColors(groupPrefix + customPrefix);

            default -> null;
        };
    }
}
