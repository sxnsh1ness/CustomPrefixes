package com.enthusiasm;

import com.enthusiasm.commands.PrefixCommand;
import com.enthusiasm.hooks.LuckPermsService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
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
