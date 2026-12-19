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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge allows namespaced {@link net.minecraft.world.level.block.state.properties.WoodType} names. */
public final class SheetsCompat {

    private static final String SHEETS = "net.minecraft.client.renderer.Sheets";
    private static final String MODEL_LAYERS = "net.minecraft.client.model.geom.ModelLayers";
    private static final String WITH_DEFAULT_OWNER = "net/minecraft/resources/ResourceLocation";
    private static final String WITH_DEFAULT_NAME = "withDefaultNamespace";
    private static final String CREATE_LOCATION_DESC =
            "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/client/model/geom/ModelLayerLocation;";
    private static final String BRIDGE = "net/neoforged/neoforge/client/SheetsBridge";

    private SheetsCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return SHEETS.equals(dotted) || MODEL_LAYERS.equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        if (!SHEETS.equals(dotted) && !MODEL_LAYERS.equals(dotted)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (SHEETS.equals(dotted)) {
                String bridgeName = switch (method.name) {
                    case "createSignMaterial" -> "signTexture";
                    case "createHangingSignMaterial" -> "hangingSignTexture";
                    default -> null;
                };
                if (bridgeName == null) {
                    continue;
                }
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKESTATIC
                            && WITH_DEFAULT_OWNER.equals(call.owner)
                            && WITH_DEFAULT_NAME.equals(call.name)
                            && "(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;".equals(call.desc)) {
                        call.owner = BRIDGE;
                        call.name = bridgeName;
                        changed = true;
                    }
                }
            } else {
                String bridgeName = switch (method.name) {
                    case "createSignModelName" -> "signModelLocation";
                    case "createHangingSignModelName" -> "hangingSignModelLocation";
                    default -> null;
                };
                if (bridgeName == null) {
                    continue;
                }
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKESTATIC
                            && call.name.equals("createLocation")
                            && CREATE_LOCATION_DESC.equals(call.desc)) {
                        call.owner = BRIDGE;
                        call.name = bridgeName;
                        changed = true;
                    }
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: namespaced wood types handled in " + dotted);
        return writer.toByteArray();
    }
}
