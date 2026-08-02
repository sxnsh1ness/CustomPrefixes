package com.enthusiasm;

import com.enthusiasm.commands.PrefixCommand;
import com.enthusiasm.expansions.PrefixExpansion;
import com.enthusiasm.hooks.LuckPermsService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class CustomPrefixesPlugin extends JavaPlugin {

    private LuckPermsService luckPermsService;
    private final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        luckPermsService = new LuckPermsService();
        Objects.requireNonNull(getCommand("prefix")).setExecutor(new PrefixCommand(this));
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PrefixExpansion(this).register();
            getLogger().info("Интеграция с PlaceholderAPI успешно зарегистрирована!");
        }
    }

    public Component getMsg(String key) {
        String prefix = getConfig().getString("messages.prefix", "");
        String msg = getConfig().getString("messages." + key, "");
        return mm.deserialize(prefix + msg);
    }

    /**
     * Конвертирует строку MiniMessage в классические § цветные коды для устаревших плагинов ТАБа/Скорборда
     */
    public String toLegacyColors(String miniMessageText) {
        if (miniMessageText == null || miniMessageText.isEmpty()) return "";
        return LegacyComponentSerializer.legacySection().serialize(mm.deserialize(miniMessageText));
    }

    public MiniMessage getMiniMessage() {
        return mm;
    }

    public LuckPermsService getLuckPermsService() {
        return luckPermsService;
    }
}
