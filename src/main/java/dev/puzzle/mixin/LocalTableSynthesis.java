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
package dev.puzzle.mixin;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Rebuilds missing LocalVariableTable entries by dataflow analysis. */
public final class LocalTableSynthesis {

    private LocalTableSynthesis() {
    }

    public static boolean isMissingLocal(Throwable failure) {
        return isMissingLocal(failure, 0);
    }

    private static boolean isMissingLocal(Throwable failure, int depth) {
        if (failure == null || depth > 24) {
            return false;
        }
        String message = failure.getMessage();
        if (message != null && message.contains("Unable to find matching local")) {
            return true;
        }
        for (Throwable suppressed : failure.getSuppressed()) {
            if (isMissingLocal(suppressed, depth + 1)) {
                return true;
            }
        }
        return isMissingLocal(failure.getCause(), depth + 1);
    }

    public static byte[] enrich(byte[] bytes) {
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            boolean changed = false;
            for (MethodNode method : node.methods) {
                if (method.instructions == null || method.instructions.size() == 0) {
                    continue;
                }
                try {
                    changed |= enrichMethod(node.name, method);
                } catch (Throwable ignored) {
                    // Analysis is best effort; a method that cannot be analyzed keeps its old table.
                }
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            return writer.toByteArray();
        } catch (Throwable ignored) {
            return bytes;
        }
    }

    private static boolean enrichMethod(String owner, MethodNode method) throws AnalyzerException {
        Analyzer<BasicValue> analyzer = new Analyzer<>(new TypedInterpreter());
        Frame<BasicValue>[] frames = analyzer.analyze(owner, method);
        InsnList instructions = method.instructions;
        int count = instructions.size();
        AbstractInsnNode[] insns = new AbstractInsnNode[count];
        for (int i = 0; i < count; i++) {
            insns[i] = instructions.get(i);
        }
        Map<Integer, List<int[]>> covered = new HashMap<>();
        if (method.localVariables != null) {
            for (LocalVariableNode local : method.localVariables) {
                int start = instructions.indexOf(local.start);
                int end = instructions.indexOf(local.end);
                if (start >= 0 && end > start) {
                    covered.computeIfAbsent(local.index, k -> new ArrayList<>()).add(new int[]{start, end});
                }
            }
        }
        List<int[]> spans = new ArrayList<>(); // {slot, start, end}
        List<String> descs = new ArrayList<>();
        Map<Integer, int[]> open = new HashMap<>();
        Map<Integer, String> openDesc = new HashMap<>();
        for (int i = 0; i < count; i++) {
            AbstractInsnNode insn = insns[i];
            if (insn.getOpcode() < 0) {
                continue;
            }
            Frame<BasicValue> frame = i < frames.length ? frames[i] : null;
            if (frame == null) {
                continue;
            }
            for (int slot = 0; slot < frame.getLocals(); slot++) {
                Type type = localType(frame.getLocal(slot));
                String desc = type == null ? null : type.getDescriptor();
                String current = openDesc.get(slot);
                if (desc == null || coveredBy(covered, slot, i)) {
                    if (current != null) {
                        int[] span = open.remove(slot);
                        spans.add(span);
                        descs.add(current);
                        openDesc.remove(slot);
                    }
                    continue;
                }
                if (current != null && !current.equals(desc)) {
                    int[] span = open.remove(slot);
                    spans.add(span);
                    descs.add(current);
                    openDesc.remove(slot);
                    current = null;
                }
                if (current == null) {
                    open.put(slot, new int[]{slot, i, i + 1});
                    openDesc.put(slot, desc);
                } else {
                    open.get(slot)[2] = i + 1;
                }
            }
        }
        for (Map.Entry<Integer, int[]> entry : open.entrySet()) {
            spans.add(entry.getValue());
            descs.add(openDesc.get(entry.getKey()));
        }
        if (spans.isEmpty()) {
            return false;
        }
        if (method.localVariables == null) {
            method.localVariables = new ArrayList<>();
        }
        for (int k = 0; k < spans.size(); k++) {
            int[] span = spans.get(k);
            int startIdx = firstCodeAtOrAfter(insns, span[1]);
            if (startIdx < 0 || startIdx >= count) {
                continue;
            }
            int endIdx = span[2];
            while (endIdx < count && insns[endIdx].getOpcode() < 0) {
                endIdx++;
            }
            if (endIdx <= startIdx) {
                endIdx = Math.min(count, startIdx + 1);
            }
            LabelNode start = new LabelNode();
            LabelNode end = new LabelNode();
            instructions.insertBefore(insns[startIdx], start);
            if (endIdx >= count) {
                instructions.add(end);
            } else {
                instructions.insertBefore(insns[endIdx], end);
            }
            method.localVariables.add(new LocalVariableNode(
                    "puzzle$local$" + span[0] + "$" + k, descs.get(k), null, start, end, span[0]));
        }
        return true;
    }

    private static int firstCodeAtOrAfter(AbstractInsnNode[] insns, int index) {
        for (int i = index; i < insns.length; i++) {
            if (insns[i].getOpcode() >= 0) {
                return i;
            }
        }
        return -1;
    }

    private static boolean coveredBy(Map<Integer, List<int[]>> covered, int slot, int index) {
        List<int[]> ranges = covered.get(slot);
        if (ranges == null) {
            return false;
        }
        for (int[] range : ranges) {
            if (index >= range[0] && index < range[1]) {
                return true;
            }
        }
        return false;
    }

    private static Type localType(BasicValue value) {
        if (value == null || value == BasicValue.UNINITIALIZED_VALUE) {
            return null;
        }
        Type type = value.getType();
        if (type == null) {
            return null;
        }
        switch (type.getSort()) {
            case Type.VOID:
            case Type.METHOD:
                return null;
            default:
                return type;
        }
    }

    private static final class TypedInterpreter extends BasicInterpreter {

        TypedInterpreter() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            if (type == null) {
                return BasicValue.UNINITIALIZED_VALUE;
            }
            int sort = type.getSort();
            if (sort == Type.OBJECT || sort == Type.ARRAY) {
                return new BasicValue(type);
            }
            return super.newValue(type);
        }

        @Override
        public BasicValue newOperation(AbstractInsnNode insn) throws AnalyzerException {
            switch (insn.getOpcode()) {
                case Opcodes.ACONST_NULL:
                    return BasicValue.REFERENCE_VALUE;
                case Opcodes.LDC: {
                    Object cst = ((LdcInsnNode) insn).cst;
                    if (cst instanceof String) {
                        return newValue(Type.getObjectType("java/lang/String"));
                    }
                    if (cst instanceof Type t) {
                        if (t.getSort() == Type.METHOD) {
                            return newValue(Type.getObjectType("java/lang/invoke/MethodType"));
                        }
                        return newValue(Type.getObjectType("java/lang/Class"));
                    }
                    if (cst instanceof Integer || cst instanceof Float || cst instanceof Long || cst instanceof Double) {
                        return super.newOperation(insn);
                    }
                    return newValue(Type.getObjectType("java/lang/invoke/MethodHandle"));
                }
                case Opcodes.GETSTATIC:
                    return newValue(Type.getType(((FieldInsnNode) insn).desc));
                case Opcodes.NEW:
                    return newValue(Type.getObjectType(((TypeInsnNode) insn).desc));
                default:
                    return super.newOperation(insn);
            }
        }

        @Override
        public BasicValue copyOperation(AbstractInsnNode insn, BasicValue value) {
            return value;
        }

        @Override
        public BasicValue unaryOperation(AbstractInsnNode insn, BasicValue value) throws AnalyzerException {
            switch (insn.getOpcode()) {
                case Opcodes.CHECKCAST:
                    return newValue(Type.getType(((TypeInsnNode) insn).desc));
                case Opcodes.GETFIELD:
                    return newValue(Type.getType(((FieldInsnNode) insn).desc));
                case Opcodes.NEWARRAY: {
                    int operand = ((IntInsnNode) insn).operand;
                    String desc = switch (operand) {
                        case Opcodes.T_BOOLEAN -> "[Z";
                        case Opcodes.T_CHAR -> "[C";
                        case Opcodes.T_FLOAT -> "[F";
                        case Opcodes.T_DOUBLE -> "[D";
                        case Opcodes.T_BYTE -> "[B";
                        case Opcodes.T_SHORT -> "[S";
                        case Opcodes.T_INT -> "[I";
                        case Opcodes.T_LONG -> "[J";
                        default -> "[Ljava/lang/Object;";
                    };
                    return newValue(Type.getType(desc));
                }
                case Opcodes.ANEWARRAY: {
                    String desc = ((TypeInsnNode) insn).desc;
                    Type element = desc.startsWith("[") ? Type.getType(desc) : Type.getObjectType(desc);
                    return newValue(Type.getType("[" + element.getDescriptor()));
                }
                default:
                    return super.unaryOperation(insn, value);
            }
        }

        @Override
        public BasicValue binaryOperation(AbstractInsnNode insn, BasicValue value1, BasicValue value2)
                throws AnalyzerException {
            if (insn.getOpcode() == Opcodes.AALOAD) {
                Type array = value1 == null ? null : value1.getType();
                if (array != null && array.getSort() == Type.ARRAY) {
                    Type element = array.getElementType();
                    if (element.getSort() == Type.OBJECT || element.getSort() == Type.ARRAY) {
                        return newValue(element);
                    }
                }
                return BasicValue.REFERENCE_VALUE;
            }
            return super.binaryOperation(insn, value1, value2);
        }

        @Override
        public BasicValue naryOperation(AbstractInsnNode insn, List<? extends BasicValue> values)
                throws AnalyzerException {
            if (insn instanceof MethodInsnNode method) {
                return newValue(Type.getReturnType(method.desc));
            }
            if (insn instanceof InvokeDynamicInsnNode dynamic) {
                return newValue(Type.getReturnType(dynamic.desc));
            }
            if (insn instanceof MultiANewArrayInsnNode array) {
                return newValue(Type.getType(array.desc));
            }
            return super.naryOperation(insn, values);
        }

        @Override
        public BasicValue merge(BasicValue value1, BasicValue value2) {
            if (value1 == null || value2 == null) {
                return super.merge(value1, value2);
            }
            if (value1.equals(value2)) {
                return value1;
            }
            Type t1 = value1.getType();
            Type t2 = value2.getType();
            if (t1 != null && t2 != null
                    && (t1.getSort() == Type.OBJECT || t1.getSort() == Type.ARRAY)
                    && (t2.getSort() == Type.OBJECT || t2.getSort() == Type.ARRAY)) {
                return BasicValue.REFERENCE_VALUE;
            }
            return super.merge(value1, value2);
        }
    }
}
