/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.concurrent.atomic.AtomicBoolean;

/** Blockbench / newer datapack model exports use Euler-angle rotation objects ({@code {"x":90,"y":0,"z":0}}) while 1.21.1's {@code BlockElement.Deserializer} only accepts the legacy single-axis form… */
public final class ModelRotationCompat {

    private static final String TARGET = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer";
    private static final AtomicBoolean reported = new AtomicBoolean();

    private ModelRotationCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static void normalize(JsonObject json) {
        if (json == null || !json.has("rotation")) {
            return;
        }
        JsonElement element = json.get("rotation");
        if (element == null || !element.isJsonObject()) {
            return;
        }
        JsonObject rotation = element.getAsJsonObject();
        if (rotation.has("axis") || !(rotation.has("x") || rotation.has("y") || rotation.has("z"))) {
            return;
        }
        float x = number(rotation, "x");
        float y = number(rotation, "y");
        float z = number(rotation, "z");
        String axis;
        float angle;
        if (x != 0.0f && Math.abs(x) >= Math.abs(y) && Math.abs(x) >= Math.abs(z)) {
            axis = "x";
            angle = x;
        } else if (y != 0.0f && Math.abs(y) >= Math.abs(z)) {
            axis = "y";
            angle = y;
        } else if (z != 0.0f) {
            axis = "z";
            angle = z;
        } else {
            return;
        }
        rotation.remove("x");
        rotation.remove("y");
        rotation.remove("z");
        rotation.addProperty("axis", axis);
        rotation.addProperty("angle", angle);
        if (reported.compareAndSet(false, true)) {
            System.out.println("[Puzzle] compat: normalized modern model rotation format");
        }
    }

    private static float number(JsonObject object, String key) {
        try {
            return object.has(key) ? object.get(key).getAsFloat() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("getRotation".equals(method.name)
                    && "(Lcom/google/gson/JsonObject;)Lnet/minecraft/client/renderer/block/model/BlockElementRotation;"
                    .equals(method.desc)) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/ModelRotationCompat", "normalize", "(Lcom/google/gson/JsonObject;)V", false));
                method.instructions.insert(hook);
                changed = true;
            } else if ("getAngle".equals(method.name)
                    && "(Lcom/google/gson/JsonObject;)F".equals(method.desc)) {
                // Newer model formats allow arbitrary single-axis angles (e.g. 90 degrees); vanilla 1.21.1 restricts them to +/-22.5/45. Read the angle without that whitelist.
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                InsnList body = new InsnList();
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new org.objectweb.asm.tree.LdcInsnNode("angle"));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/util/GsonHelper", "getAsFloat",
                        "(Lcom/google/gson/JsonObject;Ljava/lang/String;)F", false));
                body.add(new org.objectweb.asm.tree.InsnNode(Opcodes.FRETURN));
                method.instructions.add(body);
                method.maxStack = 2;
                method.maxLocals = 2;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: modern model rotation parser hooked");
        return writer.toByteArray();
    }
}
