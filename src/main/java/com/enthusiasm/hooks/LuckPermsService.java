package com.enthusiasm.hooks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.MetaNode;
import net.luckperms.api.node.types.PrefixNode;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class LuckPermsService {
    private final LuckPerms luckPerms;
    private static final String META_KEY = "custom-prefix";

    public LuckPermsService() {
        this.luckPerms = LuckPermsProvider.get();
    }

    public CompletableFuture<UUID> getUniqueId(String username) {
        return luckPerms.getUserManager().lookupUniqueId(username);
    }

    /**
     * Сохраняет кастомный префикс в MetaNode LuckPerms, не затрагивая префикс группы
     */
    public CompletableFuture<Void> setPrefix(UUID uuid, String prefix) {
        return luckPerms.getUserManager().modifyUser(uuid, user -> {
            // Очищаем только старые записи нашего кастомного префикса
            user.data().clear(NodeType.META.predicate(n -> n.getMetaKey().equalsIgnoreCase(META_KEY)));

            if (prefix != null && !prefix.isBlank()) {
                MetaNode node = MetaNode.builder(META_KEY, prefix).build();
                user.data().add(node);
            }
        });
    }

    public CompletableFuture<Void> clearPrefix(UUID uuid) {
        return setPrefix(uuid, null);
    }
}
