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
package dev.puzzle.kernel.transform;

import dev.puzzle.kernel.ClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.function.Function;

/** Replaces abstract methods left in concrete classes by a call to the matching interface default method. */
public final class AbstractDefaultMethodCompat implements ClassTransformer {
    public static volatile Function<String, byte[]> classBytes;

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "kernel:abstract-default-method";
    }

    @Override
    public boolean appliesTo(String name) {
        return true;
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        ClassReader reader;
        try {
            reader = new ClassReader(bytes);
        } catch (RuntimeException e) {
            return bytes;
        }
        int access = reader.getAccess();
        if ((access & Opcodes.ACC_INTERFACE) != 0 || (access & Opcodes.ACC_ABSTRACT) != 0) {
            return bytes;
        }
        String[] ifaces = reader.getInterfaces();
        if (ifaces.length == 0) {
            return bytes;
        }
        boolean[] hasAbstract = {false};
        String[] pendingName = {null};
        String[] pendingDesc = {null};
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int mAccess, String mName, String mDesc, String sig, String[] ex) {
                if ((mAccess & Opcodes.ACC_ABSTRACT) != 0 && (mAccess & Opcodes.ACC_STATIC) == 0) {
                    hasAbstract[0] = true;
                    if (pendingName[0] == null) {
                        pendingName[0] = mName;
                        pendingDesc[0] = mDesc;
                    }
                }
                return null;
            }
        }, ClassReader.SKIP_CODE);
        if (!hasAbstract[0]) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int mAccess, String mName, String mDesc, String sig, String[] ex) {
                MethodVisitor mv = super.visitMethod(mAccess, mName, mDesc, sig, ex);
                if ((mAccess & Opcodes.ACC_ABSTRACT) == 0 || (mAccess & Opcodes.ACC_STATIC) != 0) {
                    return mv;
                }
                String owner = findDefault(ifaces, mName, mDesc, 0);
                if (owner == null) {
                    if (name.endsWith("ProgressScreen") && System.getProperty("puzzle.debug.mixin") != null) {
                        System.out.println("[Puzzle] abstract-default unresolved: " + name + "#" + mName
                                + " ifaces=" + java.util.Arrays.toString(ifaces));
                    }
                    return mv;
                }
                changed[0] = true;
                MethodVisitor body = new MethodVisitor(Opcodes.ASM9, mv) {};
                body.visitCode();
                body.visitVarInsn(Opcodes.ALOAD, 0);
                int slot = 1;
                for (Type t : Type.getArgumentTypes(mDesc)) {
                    body.visitVarInsn(t.getOpcode(Opcodes.ILOAD), slot);
                    slot += t.getSize();
                }
                body.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, mName, mDesc, true);
                body.visitInsn(Type.getReturnType(mDesc).getOpcode(Opcodes.IRETURN));
                body.visitMaxs(0, 0);
                body.visitEnd();
                return null;
            }
        }, 0);
        return changed[0] ? writer.toByteArray() : bytes;
    }

    private static String findDefault(String[] ifaces, String name, String desc, int depth) {
        if (depth > 4) {
            return null;
        }
        Function<String, byte[]> read = classBytes;
        if (read == null) {
            return null;
        }
        for (String itf : ifaces) {
            byte[] data;
            try {
                data = read.apply(itf.replace('/', '.'));
            } catch (RuntimeException e) {
                data = null;
            }
            if (data == null) {
                continue;
            }
            ClassReader reader = new ClassReader(data);
            boolean[] found = {false};
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) {
                    if (n.equals(name) && d.equals(desc) && (a & Opcodes.ACC_ABSTRACT) == 0) {
                        found[0] = true;
                    }
                    return null;
                }
            }, ClassReader.SKIP_CODE);
            if (found[0]) {
                return itf;
            }
            String nested = findDefault(reader.getInterfaces(), name, desc, depth + 1);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }
}
