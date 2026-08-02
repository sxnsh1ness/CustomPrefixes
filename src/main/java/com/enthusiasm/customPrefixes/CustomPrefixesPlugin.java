package com.enthusiasm.customPrefixes;

import com.enthusiasm.customPrefixes.commands.PrefixCommand;
import com.enthusiasm.customPrefixes.hooks.LuckPermsService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;

public final class CustomPrefixesPlugin extends JavaPlugin {

    private LuckPermsService luckPermsService;
    private final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        luckPermsService = new LuckPermsService();
        getCommand("prefix").setExecutor(new PrefixCommand(this));
    }

    @Override
    public void onDisable() {

    }

    public Component getMsg(String key) {
        String prefix = getConfig().getString("messages.prefix", "");
        String msg = getConfig().getString("messages." + key, "");
        return mm.deserialize(prefix + msg);
    }

    public LuckPermsService getLuckPermsService() {
        return luckPermsService;
    }
}
