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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/**
 * Fabric's resource loader mixin targets a Fabric-Loader-specific Pack constructor that does not
 * exist on vanilla/NeoForge Pack; when the mixin is skipped, Fabric API's auto-enable pass casts
 * every pack to FabricResourcePackProfile and crashes. Graft the interface (default methods)
 * when Fabric API is present so vanilla packs stay ordinary non-hidden packs.
 */
public final class FabricResourcePackProfileCompat {

    private static final String TARGET = "net/minecraft/server/packs/repository/Pack";
    private static final String EXTENSION = "net/fabricmc/fabric/impl/resource/loader/FabricResourcePackProfile";

    private FabricResourcePackProfileCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        try {
            Class.forName(EXTENSION.replace('/', '.'), false, loader);
        } catch (ClassNotFoundException | LinkageError e) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces == null) {
            node.interfaces = new java.util.ArrayList<>();
        }
        if (node.interfaces.contains(EXTENSION)) {
            return bytes;
        }
        node.interfaces.add(EXTENSION);
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Pack implements FabricResourcePackProfile");
        return writer.toByteArray();
    }
}
