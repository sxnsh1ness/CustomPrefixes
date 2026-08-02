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

        // Быстрое получение кэшированных данных игрока из LuckPerms
        User user = LuckPermsProvider.get().getUserManager().getUser(player.getUniqueId());
        if (user == null) return "";

        String prefix = user.getCachedData().getMetaData().getPrefix();
        if (prefix == null) prefix = "";

        return switch (params.toLowerCase()) {
            // Возвращает префикс в формате MiniMessage (например: <white>[<red>VIP<white>] )
            case "prefix" -> prefix;

            // Возвращает префикс с конвертацией в классические § цвета (для старых скорбордов/табов)
            case "prefix_legacy" -> plugin.toLegacyColors(prefix);

            // Возвращает префикс без цвета и тегов (например: [VIP] )
            case "prefix_plain" -> plugin.getMiniMessage().stripTags(prefix).trim();

            default -> null;
        };
    }
}
