package com.enthusiasm.customPrefixes.hooks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.PrefixNode;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class LuckPermsService {
    private final LuckPerms luckPerms;

    public LuckPermsService() {
        this.luckPerms = LuckPermsProvider.get();
    }

    /**
     * Поиск UUID игрока по нику (работает для оффлайн игроков)
     */
    public CompletableFuture<UUID> getUniqueId(String username) {
        return luckPerms.getUserManager().lookupUniqueId(username);
    }

    /**
     * Устанавливает префикс игроку (работает как для онлайн, так и для оффлайн игроков)
     */
    public CompletableFuture<Void> setPrefix(UUID uuid, String prefix, int priority) {
        return luckPerms.getUserManager().modifyUser(uuid, user -> {
            user.data().clear(NodeType.PREFIX.predicate());

            if (prefix != null && !prefix.isBlank()) {
                PrefixNode node = PrefixNode.builder(prefix, priority).build();
                user.data().add(node);
            }
        });
    }

    public CompletableFuture<Void> clearPrefix(UUID uuid) {
        return setPrefix(uuid, null, 0);
    }
}
