/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
