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

import dev.puzzle.kernel.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Multiloader libraries (GlichCore and friends) ship their common helper classes as stubs whose static methods are literally {@code throw new UnsupportedOperationException()}; the loader specific… */
public final class MixinStubCompat implements ClassTransformer {

    private static final Set<String> ROOTS = Set.of("glitchcore/", "glitchcore.");
    private static final Map<String, Set<String>> IMPL_METHODS = new ConcurrentHashMap<>();
    private static final Map<String, String> RESOLVED = new ConcurrentHashMap<>();

    @Override
    public boolean appliesTo(String name) {
        return staticAppliesTo(name);
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        return patch(name, bytes);
    }

    public static boolean staticAppliesTo(String name) {
        for (String root : ROOTS) {
            if (name.startsWith(root)) {
                return true;
            }
        }
        return false;
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internal = name.replace('.', '/');
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.SKIP_FRAMES);

        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ((method.access & Opcodes.ACC_STATIC) == 0 || method.instructions == null) {
                continue;
            }
            if (!isThrowStub(method)) {
                continue;
            }
            String impl = resolveImpl(internal);
            if (impl == null || !implMethods(impl).contains(method.name + method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            int slot = 0;
            for (org.objectweb.asm.Type arg : org.objectweb.asm.Type.getArgumentTypes(method.desc)) {
                method.instructions.add(new VarInsnNode(arg.getOpcode(Opcodes.ILOAD), slot));
                slot += arg.getSize();
            }
            method.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(
                    Opcodes.INVOKESTATIC, impl, method.name, method.desc, false));
            org.objectweb.asm.Type ret = org.objectweb.asm.Type.getReturnType(method.desc);
            method.instructions.add(new org.objectweb.asm.tree.InsnNode(ret.getOpcode(Opcodes.IRETURN)));
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }
        });
        return writer.toByteArray();
    }

    private static boolean isThrowStub(MethodNode method) {
        boolean newUoe = false;
        boolean initUoe = false;
        boolean athrow = false;
        int real = 0;
        for (AbstractInsnNode insn : method.instructions) {
            int op = insn.getOpcode();
            if (op < 0) {
                continue;
            }
            switch (op) {
                case Opcodes.NEW -> {
                    if (insn instanceof TypeInsnNode t
                            && "java/lang/UnsupportedOperationException".equals(t.desc)) {
                        newUoe = true;
                    } else {
                        real++;
                    }
                }
                case Opcodes.INVOKESPECIAL -> {
                    if (insn instanceof org.objectweb.asm.tree.MethodInsnNode m
                            && "<init>".equals(m.name)
                            && "java/lang/UnsupportedOperationException".equals(m.owner)) {
                        initUoe = true;
                    } else {
                        real++;
                    }
                }
                case Opcodes.ATHROW -> athrow = true;
                case Opcodes.DUP -> {
                }
                default -> real++;
            }
        }
        return real == 0 && newUoe && initUoe && athrow;
    }

    private static String resolveImpl(String name) {
        return RESOLVED.computeIfAbsent(name, key -> {
            int slash = key.lastIndexOf('/');
            String pkg = slash < 0 ? "" : key.substring(0, slash);
            String simple = key.substring(slash + 1);
            int dollar = simple.indexOf('$');
            if (dollar >= 0) {
                return null;
            }
            int firstSlash = key.indexOf('/');
            String root = firstSlash < 0 ? "" : key.substring(0, firstSlash);
            String[] candidates = {
                    pkg + "/neoforge/mixin/impl/Mixin" + simple,
                    pkg + "/mixin/impl/Mixin" + simple,
                    root + "/neoforge/mixin/impl/Mixin" + simple,
                    root + "/mixin/impl/Mixin" + simple,
                    root + "/mixins/impl/Mixin" + simple,
            };
            for (String candidate : candidates) {
                if (resourceExists(candidate)) {
                    return candidate;
                }
            }
            return null;
        });
    }

    private static boolean resourceExists(String path) {
        ClassLoader loader = contextLoader();
        return loader != null && loader.getResource(path + ".class") != null;
    }

    private static Set<String> implMethods(String impl) {
        return IMPL_METHODS.computeIfAbsent(impl, key -> {
            Set<String> found = new HashSet<>();
            ClassLoader loader = contextLoader();
            if (loader == null) {
                return found;
            }
            try (InputStream in = loader.getResourceAsStream(key + ".class")) {
                if (in == null) {
                    return found;
                }
                ClassNode node = new ClassNode();
                new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_CODE);
                for (MethodNode method : node.methods) {
                    if ((method.access & Opcodes.ACC_STATIC) != 0) {
                        found.add(method.name + method.desc);
                    }
                }
            } catch (Exception ignored) {
                // A missing or unreadable implementation just leaves the stub in place.
            }
            return found;
        });
    }

    private static ClassLoader contextLoader() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        return loader != null ? loader : MixinStubCompat.class.getClassLoader();
    }
}
