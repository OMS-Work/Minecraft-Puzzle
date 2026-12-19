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
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.util.LinkedHashMap;
import java.util.Map;

/** NeoForge mixins graft extension interfaces onto vanilla classes. */
public final class CapabilityExtensionCompat {

    private static final String ENTITY_EXT = "net/neoforged/neoforge/common/extensions/IEntityExtension";
    private static final String ITEM_EXT = "net/neoforged/neoforge/common/extensions/IItemStackExtension";
    private static final String LEVEL_EXT = "net/neoforged/neoforge/common/extensions/ILevelExtension";
    private static final String LISTENER_EXT = "net/neoforged/neoforge/common/extensions/ICommonPacketListener";
    private static final String RENDERER_EXT = "net/neoforged/neoforge/client/extensions/IBlockEntityRendererExtension";

    private static final Map<String, String[]> TARGETS = new LinkedHashMap<>();

    static {
        TARGETS.put("net/minecraft/world/entity/Entity", new String[]{ENTITY_EXT});
        TARGETS.put("net/minecraft/world/item/ItemStack", new String[]{ITEM_EXT});
        TARGETS.put("net/minecraft/world/level/Level", new String[]{LEVEL_EXT});
        TARGETS.put("net/minecraft/server/network/ServerCommonPacketListenerImpl", new String[]{LISTENER_EXT});
        TARGETS.put("net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl", new String[]{LISTENER_EXT});
        TARGETS.put("net/minecraft/client/renderer/blockentity/BlockEntityRenderer", new String[]{RENDERER_EXT});
    }

    private CapabilityExtensionCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGETS.containsKey(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internal = name.replace('.', '/');
        String[] extensions = TARGETS.get(internal);
        if (extensions == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (String ext : extensions) {
            if (node.interfaces == null) {
                node.interfaces = new java.util.ArrayList<>();
            }
            if (!node.interfaces.contains(ext)) {
                node.interfaces.add(ext);
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        // No new code is added, only interfaces with default methods, so no frames are required.
        org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: extension interface added to " + internal);
        return writer.toByteArray();
    }
}
