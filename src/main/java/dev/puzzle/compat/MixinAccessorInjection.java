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
import org.objectweb.asm.Type;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Adds Mixin accessor/invoker interfaces to their target class (and forwards the members) while the target is being defined. */
public final class MixinAccessorInjection {

    private MixinAccessorInjection() {
    }

    public static boolean appliesTo(String name) {
        // With the Mixin engine enabled, Mixin applies accessor/invoker mixins itself. Pre-injecting the same methods here makes Mixin reject the accessor as an unprotected overwrite.
        return !dev.puzzle.mixin.MixinEngine.engineOn()
                && !MixinAccessorRegistry.bindingsFor(name.replace('.', '/')).isEmpty();
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internal = name.replace('.', '/');
        List<MixinAccessorRegistry.Binding> bindings = MixinAccessorRegistry.bindingsFor(internal);
        if (bindings.isEmpty()) {
            return bytes;
        }
        Map<String, List<MixinAccessorRegistry.Binding>> byInterface = new LinkedHashMap<>();
        for (MixinAccessorRegistry.Binding binding : bindings) {
            byInterface.computeIfAbsent(binding.accessorInterface(), key -> new ArrayList<>()).add(binding);
        }
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        Set<String> present = new LinkedHashSet<>();
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(int version, int access, String className, String signature,
                              String superName, String[] interfaces) {
                Set<String> merged = new LinkedHashSet<>();
                if (interfaces != null) {
                    for (String implemented : interfaces) {
                        merged.add(implemented);
                    }
                }
                merged.addAll(byInterface.keySet());
                super.visit(version, access, className, signature, superName, merged.toArray(new String[0]));
            }

            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                present.add(methodName + descriptor);
                return super.visitMethod(access, methodName, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                for (Map.Entry<String, List<MixinAccessorRegistry.Binding>> entry : byInterface.entrySet()) {
                    for (MixinAccessorRegistry.Binding binding : entry.getValue()) {
                        emit(internal, binding, present);
                    }
                }
                super.visitEnd();
            }

            private void emit(String owner, MixinAccessorRegistry.Binding binding, Set<String> presentNames) {
                if (presentNames.contains(binding.methodName() + binding.descriptor())) {
                    return;
                }
                Type[] arguments = Type.getArgumentTypes(binding.descriptor());
                Type returnType = Type.getReturnType(binding.descriptor());
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, binding.methodName(),
                        binding.descriptor(), null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                if (!binding.invoker() && arguments.length == 0) {
                    method.visitFieldInsn(Opcodes.GETFIELD, owner, binding.memberName(),
                            returnType.getDescriptor());
                } else if (!binding.invoker() && arguments.length == 1) {
                    method.visitVarInsn(arguments[0].getOpcode(Opcodes.ILOAD), 1);
                    method.visitFieldInsn(Opcodes.PUTFIELD, owner, binding.memberName(),
                            arguments[0].getDescriptor());
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                    presentNames.add(binding.methodName() + binding.descriptor());
                    return;
                } else if (binding.invoker()) {
                    int slot = 1;
                    for (Type argument : arguments) {
                        method.visitVarInsn(argument.getOpcode(Opcodes.ILOAD), slot);
                        slot += argument.getSize();
                    }
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, binding.memberName(),
                            binding.descriptor(), false);
                } else {
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                    presentNames.add(binding.methodName() + binding.descriptor());
                    return;
                }
                method.visitInsn(returnType.getOpcode(Opcodes.IRETURN));
                method.visitMaxs(0, 0);
                method.visitEnd();
                presentNames.add(binding.methodName() + binding.descriptor());
            }
        };
        reader.accept(visitor, 0);
        System.out.println("[Puzzle] mixin accessors injected into " + internal.replace('/', '.')
                + " (" + byInterface.size() + " interface(s))");
        return writer.toByteArray();
    }
}
