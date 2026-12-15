/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.server.permission.nodes;

/** Permission node. */
public class PermissionNode<T> {

    public interface PermissionResolver<T> {
        T resolve(Object player, java.util.UUID uuid, Object context);
    }

    private final String nodeName;

    public PermissionNode(String nodeName) {
        this.nodeName = nodeName;
    }

    public PermissionNode(String modId, String nodeName, PermissionType<T> type,
                          PermissionResolver<T> resolver, PermissionDynamicContextKey... contexts) {
        this.nodeName = nodeName;
    }

    public String getNodeName() {
        return nodeName;
    }
}
