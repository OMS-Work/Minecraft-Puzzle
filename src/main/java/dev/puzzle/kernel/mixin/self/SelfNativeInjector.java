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
package dev.puzzle.kernel.mixin.self;

import dev.puzzle.kernel.mixin.IMixinEngine;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Self-owned native Mixin injector behind the kernel SPI.
 *
 * <p>This engine applies registered {@link SelfMixinDescriptor}s directly with ASM: it inserts
 * {@code @Inject} hook calls, verifies {@code @Shadow} members against the target, and emits
 * {@code @Accessor} / {@code @Invoker} generated methods onto the target class. It is the
 * experimental fallback behind {@code -Dpuzzle.mixin.engine=self}; the default production engine
 * remains the vendored upstream Mixin (ADR-0002). No legacy {@code dev.puzzle.mixin} type is
 * referenced at compile time.</p>
 *
 * <p>Failure policy matches the SPI contract: any internal failure degrades to the original
 * bytes; the pipeline never expects a {@link Throwable} to escape a transform call.</p>
 *
 * <p>Supported injection families this round: {@code @Inject} HEAD / RETURN / TAIL / INVOKE,
 * {@code @Shadow} resolution, {@code @Accessor}, {@code @Invoker}. {@code @Redirect},
 * {@code @ModifyArg}, {@code @ModifyVariable}, {@code @ModifyConstant}, {@code @Overwrite} are
 * recorded unsupported by the gate harness; they are not applied here.</p>
 */
public final class SelfNativeInjector implements IMixinEngine {

    /** Probe-only unresolved-members report, reset by each gate stage. */
    private static final Map<String, List<String>> UNRESOLVED = new LinkedHashMap<>();

    @Override
    public String name() {
        return "self-native";
    }

    @Override
    public String version() {
        return "native-0.1";
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return !"false".equalsIgnoreCase(System.getProperty("puzzle.mixins.apply", "true"));
    }

    @Override
    public byte[] generateClass(String name) {
        return null;
    }

    @Override
    public byte[] transformClassBytes(String name, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return bytes;
        }
        List<SelfMixinDescriptor> descriptors = SelfMixinRegistry.forTarget(name);
        if (descriptors.isEmpty()) {
            return bytes;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            boolean changed = false;
            for (SelfMixinDescriptor descriptor : descriptors) {
                changed |= applyDescriptor(node, descriptor);
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        } catch (Throwable ignored) {
            return bytes;
        }
    }

    // --- descriptor application -------------------------------------------------------------

    private boolean applyDescriptor(ClassNode node, SelfMixinDescriptor descriptor) {
        boolean changed = false;
        for (SelfShadowField shadow : descriptor.shadows()) {
            if (findField(node, shadow.name(), shadow.desc()) == null) {
                unresolved(node.name, "shadow:" + shadow.name() + " not found on target");
            }
        }
        for (SelfAccessorEntry accessor : descriptor.accessors()) {
            changed |= applyAccessor(node, accessor);
        }
        for (SelfInvokerEntry invoker : descriptor.invokers()) {
            changed |= applyInvoker(node, invoker);
        }
        for (SelfInjectEntry inject : descriptor.injects()) {
            changed |= applyInject(node, inject);
        }
        return changed;
    }

    // --- accessor / invoker generation ------------------------------------------------------

    private boolean applyAccessor(ClassNode node, SelfAccessorEntry accessor) {
        FieldNode field = findField(node, accessor.fieldName(), accessor.fieldDesc());
        String fieldDesc = accessor.fieldDesc();
        if (field != null) {
            fieldDesc = field.desc;
        } else if (fieldDesc == null) {
            unresolved(node.name, "accessor field:" + accessor.fieldName() + " not found on target");
            return false;
        }
        boolean setter = accessor.setter();
        String methodDesc = setter ? "(" + fieldDesc + ")V" : "()" + fieldDesc;
        if (findMethod(node, accessor.generatedMethodName(), methodDesc) != null) {
            return false;
        }
        MethodNode method = new MethodNode(
                Opcodes.ACC_PUBLIC, accessor.generatedMethodName(), methodDesc, null, null);
        if (setter) {
            // this.value = value;
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(loadArgument(1, fieldDesc));
            method.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name,
                    accessor.fieldName(), fieldDesc));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
        } else {
            // return this.value;
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name,
                    accessor.fieldName(), fieldDesc));
            method.instructions.add(returnInsn(fieldDesc));
        }
        node.methods.add(method);
        return true;
    }

    private boolean applyInvoker(ClassNode node, SelfInvokerEntry invoker) {
        MethodNode target = findMethod(node, invoker.targetMethodName(), invoker.targetMethodDesc());
        if (target == null) {
            unresolved(node.name, "invoker method:" + invoker.targetMethodName() + " not found on target");
            return false;
        }
        String methodDesc = target.desc;
        if (findMethod(node, invoker.generatedMethodName(), methodDesc) != null) {
            return false;
        }
        boolean targetStatic = (target.access & Opcodes.ACC_STATIC) != 0;
        int invokeOpcode;
        if (targetStatic) {
            invokeOpcode = Opcodes.INVOKESTATIC;
        } else if ((target.access & Opcodes.ACC_PRIVATE) != 0) {
            invokeOpcode = Opcodes.INVOKESPECIAL;
        } else {
            invokeOpcode = Opcodes.INVOKEVIRTUAL;
        }
        MethodNode method = new MethodNode(
                Opcodes.ACC_PUBLIC, invoker.generatedMethodName(), methodDesc, null, null);
        Type[] args = Type.getArgumentTypes(methodDesc);
        if (!targetStatic) {
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        }
        int slot = targetStatic ? 0 : 1;
        for (Type arg : args) {
            method.instructions.add(new VarInsnNode(loadOpcode(arg), slot));
            slot += arg.getSize();
        }
        method.instructions.add(new MethodInsnNode(invokeOpcode, node.name,
                invoker.targetMethodName(), target.desc, false));
        method.instructions.add(returnInsn(Type.getReturnType(methodDesc).getDescriptor()));
        node.methods.add(method);
        return true;
    }

    // --- @Inject hook insertion ------------------------------------------------------------

    private boolean applyInject(ClassNode node, SelfInjectEntry inject) {
        MethodNode target = findMethod(node, inject.targetMethodName(), inject.targetMethodDesc());
        if (target == null) {
            unresolved(node.name, "inject method:" + inject.targetMethodName() + " not found on target");
            return false;
        }
        List<AbstractInsnNode> hook = buildHookCall(target, inject);
        return switch (inject.at()) {
            case SelfInjectEntry.AT_HEAD -> {
                AbstractInsnNode anchor = firstInstruction(target);
                for (AbstractInsnNode insn : hook) {
                    target.instructions.insertBefore(anchor, insn);
                }
                yield true;
            }
            case SelfInjectEntry.AT_RETURN -> {
                boolean any = false;
                for (AbstractInsnNode insn : returnInstructions(target)) {
                    for (AbstractInsnNode hookInsn : hook) {
                        target.instructions.insertBefore(insn, hookInsn);
                    }
                    any = true;
                }
                yield any;
            }
            case SelfInjectEntry.AT_TAIL -> {
                AbstractInsnNode last = lastReturnInstruction(target);
                if (last == null) {
                    yield false;
                }
                for (AbstractInsnNode insn : hook) {
                    target.instructions.insertBefore(last, insn);
                }
                yield true;
            }
            case SelfInjectEntry.AT_INVOKE -> {
                boolean any = false;
                for (AbstractInsnNode insn : target.instructions) {
                    if (insn instanceof MethodInsnNode call
                            && matchesInvoke(call, inject)) {
                        for (AbstractInsnNode hookInsn : hook) {
                            target.instructions.insertBefore(insn, hookInsn);
                        }
                        any = true;
                    }
                }
                yield any;
            }
            default -> {
                unresolved(node.name, "unsupported injection point:" + inject.at());
                yield false;
            }
        };
    }

    private static boolean matchesInvoke(MethodInsnNode call, SelfInjectEntry inject) {
        if (invokeDiffers(call.owner, inject.invokeTargetOwner())) {
            return false;
        }
        if (invokeDiffers(call.name, inject.invokeTargetName())) {
            return false;
        }
        return invokeDiffers(call.desc, inject.invokeTargetDesc());
    }

    private static boolean invokeDiffers(String actual, String expected) {
        return expected != null && !expected.equals(actual);
    }

    /** Builds the receiver/argument load sequence plus the static callback INVOKESTATIC. */
    private static List<AbstractInsnNode> buildHookCall(MethodNode target, SelfInjectEntry inject) {
        List<AbstractInsnNode> insns = new ArrayList<>();
        boolean isStatic = (target.access & Opcodes.ACC_STATIC) != 0;
        Type[] targetArgs = Type.getArgumentTypes(target.desc);
        Type[] callbackArgs = Type.getArgumentTypes(inject.callbackDesc());

        int cursor = 0;
        if (!isStatic) {
            insns.add(new VarInsnNode(Opcodes.ALOAD, 0));
            cursor = 1;
        }
        for (int i = 0; i < targetArgs.length; i++) {
            Type arg = targetArgs[i];
            if (callbackArgs.length > i + (isStatic ? 0 : 1)) {
                insns.add(new VarInsnNode(loadOpcode(arg), cursor));
            }
            cursor += arg.getSize();
        }
        insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, inject.callbackOwner(),
                inject.callbackName(), inject.callbackDesc(), false));
        return insns;
    }

    // --- instruction lookup helpers ---------------------------------------------------------

    private static MethodNode findMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && (desc == null || method.desc.equals(desc))) {
                return method;
            }
        }
        return null;
    }

    private static FieldNode findField(ClassNode node, String name, String desc) {
        for (FieldNode field : node.fields) {
            if (field.name.equals(name) && (desc == null || field.desc.equals(desc))) {
                return field;
            }
        }
        return null;
    }

    private static AbstractInsnNode firstInstruction(MethodNode method) {
        return method.instructions.getFirst();
    }

    private static List<AbstractInsnNode> returnInstructions(MethodNode method) {
        List<AbstractInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (isReturn(insn)) {
                out.add(insn);
            }
        }
        return out;
    }

    private static AbstractInsnNode lastReturnInstruction(MethodNode method) {
        AbstractInsnNode last = null;
        for (AbstractInsnNode insn : method.instructions) {
            if (isReturn(insn)) {
                last = insn;
            }
        }
        return last;
    }

    private static boolean isReturn(AbstractInsnNode insn) {
        return insn instanceof InsnNode node && RETURN_OPCODES.contains(node.getOpcode());
    }

    private static final List<Integer> RETURN_OPCODES = List.of(
            Opcodes.RETURN, Opcodes.IRETURN, Opcodes.FRETURN, Opcodes.ARETURN,
            Opcodes.LRETURN, Opcodes.DRETURN);

    // --- bytecode helpers -------------------------------------------------------------------

    private static VarInsnNode loadArgument(int slot, String desc) {
        return new VarInsnNode(loadOpcode(Type.getType(desc)), slot);
    }

    private static int loadOpcode(Type type) {
        return switch (type.getSort()) {
            case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> Opcodes.ILOAD;
            case Type.FLOAT -> Opcodes.FLOAD;
            case Type.LONG -> Opcodes.LLOAD;
            case Type.DOUBLE -> Opcodes.DLOAD;
            default -> Opcodes.ALOAD;
        };
    }

    private static InsnNode returnInsn(String desc) {
        return new InsnNode(switch (desc) {
            case "I", "Z", "B", "C", "S" -> Opcodes.IRETURN;
            case "F" -> Opcodes.FRETURN;
            case "J" -> Opcodes.LRETURN;
            case "D" -> Opcodes.DRETURN;
            default -> Opcodes.ARETURN;
        });
    }

    private static void unresolved(String owner, String message) {
        UNRESOLVED.computeIfAbsent(owner, k -> new ArrayList<>()).add(message);
    }

    /** Probe-only report: unresolved members recorded for a target class. */
    public static Map<String, List<String>> unresolvedReport() {
        return UNRESOLVED;
    }

    /** Probe-only: clears the unresolved report. */
    public static void clearReport() {
        UNRESOLVED.clear();
    }
}
