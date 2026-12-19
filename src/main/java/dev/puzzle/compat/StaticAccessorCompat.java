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
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

/** Fabric's Mixin fork supports static accessors/invokers: the stub body of the interface method is rewritten to call the method Mixin injects into the target class. */
public final class StaticAccessorCompat {

    /** Removes {@code @Accessor}/{@code @Invoker} so Mixin stops generating its own accessor. */
    private static void stripAccessorAnnotations(MethodNode method) {
        method.visibleAnnotations = withoutAccessorAnnotations(method.visibleAnnotations);
        method.invisibleAnnotations = withoutAccessorAnnotations(method.invisibleAnnotations);
    }

    private static List<AnnotationNode> withoutAccessorAnnotations(List<AnnotationNode> annotations) {
        if (annotations == null || annotations.isEmpty()) {
            return annotations;
        }
        List<AnnotationNode> kept = new java.util.ArrayList<>(annotations.size());
        for (AnnotationNode annotation : annotations) {
            String desc = annotation.desc;
            if (desc != null && (desc.endsWith("/Accessor;") || desc.endsWith("/Invoker;"))) {
                continue;
            }
            kept.add(annotation);
        }
        return kept;
    }

    private StaticAccessorCompat() {
    }

    public static boolean appliesTo(String name) {
        String internal = name.replace('.', '/');
        return internal.contains("/mixin/") || internal.endsWith("Accessor") || internal.endsWith("Invoker")
                || internal.contains("access");
    }

    public static byte[] patch(String name, byte[] bytes) {
        String internalName = name.replace('.', '/');
        if (!(internalName.contains("/mixin/") || internalName.endsWith("Accessor")
                || internalName.endsWith("Invoker") || internalName.contains("access"))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String target = mixinTarget(node.visibleAnnotations);
        if (target == null) {
            target = mixinTarget(node.invisibleAnnotations);
        }
        if (target == null) {
            return bytes;
        }
        boolean changed = false;
        for (MethodNode method : node.methods) {
            boolean rewritten = false;
            if ((method.access & Opcodes.ACC_STATIC) == 0
                    || method.instructions.size() == 0
                    || !isAccessor(method.visibleAnnotations)
                    && !isAccessor(method.invisibleAnnotations)
                    && !isInvoker(method)) {
                continue;
            }
            String member = accessorName(method);
            method.instructions.clear();
            if (member != null) {
                method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(
                        Type.getObjectType(target)));
                method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(member));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/StaticAccessorBridge", "accessor",
                        "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Object;", false));
                Type returnType = Type.getReturnType(method.desc);
                if (returnType.getSort() == Type.VOID) {
                    method.instructions.add(new InsnNode(Opcodes.POP));
                    method.instructions.add(new InsnNode(Opcodes.RETURN));
                } else if (returnType.getSort() == Type.OBJECT || returnType.getSort() == Type.ARRAY) {
                    method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                            returnType.getInternalName()));
                    method.instructions.add(new InsnNode(Opcodes.ARETURN));
                } else {
                    String box = boxName(returnType);
                    method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, box));
                    method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box,
                            returnType.getClassName() + "Value", "()" + returnType.getDescriptor(), false));
                    method.instructions.add(new InsnNode(returnType.getOpcode(Opcodes.IRETURN)));
                }
            } else if (isInvoker(method)) {
                rewritten = true;
                {
                    Type[] argumentTypes = Type.getArgumentTypes(method.desc);
                    method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(Type.getObjectType(target)));
                    method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(invokerName(method)));
                    method.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(method.desc));
                    method.instructions.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, argumentTypes.length));
                    method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
                    int slot = 0;
                    for (int index = 0; index < argumentTypes.length; index++) {
                        Type type = argumentTypes[index];
                        method.instructions.add(new InsnNode(Opcodes.DUP));
                        method.instructions.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, index));
                        method.instructions.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
                        slot += type.getSize();
                        String box = boxName(type);
                        if (box != null) {
                            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, box, "valueOf",
                                    "(" + type.getDescriptor() + ")L" + box + ";", false));
                        }
                        method.instructions.add(new InsnNode(Opcodes.AASTORE));
                    }
                    method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/compat/StaticAccessorBridge", "invoke",
                            "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;",
                            false));
                    Type returnType = Type.getReturnType(method.desc);
                    if (returnType.getSort() == Type.VOID) {
                        method.instructions.add(new InsnNode(Opcodes.POP));
                        method.instructions.add(new InsnNode(Opcodes.RETURN));
                    } else if (returnType.getSort() == Type.OBJECT || returnType.getSort() == Type.ARRAY) {
                        method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                                returnType.getInternalName()));
                        method.instructions.add(new InsnNode(Opcodes.ARETURN));
                    } else {
                        String box = boxName(returnType);
                        method.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, box));
                        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box,
                                returnType.getClassName() + "Value", "()" + returnType.getDescriptor(), false));
                        method.instructions.add(new InsnNode(returnType.getOpcode(Opcodes.IRETURN)));
                    }
                }
            } else {
                Type[] arguments = Type.getArgumentTypes(method.desc);
                int slot = 0;
                for (Type argument : arguments) {
                    method.instructions.add(new VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
                    slot += argument.getSize();
                }
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, target,
                        method.name, method.desc, false));
                method.instructions.add(new InsnNode(Type.getReturnType(method.desc).getOpcode(Opcodes.IRETURN)));
            }
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            stripAccessorAnnotations(method);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: static accessor redirected to " + target.replace('/', '.')
                + " (" + name.replace('/', '.') + ")");
        return writer.toByteArray();
    }

    private static String accessorName(MethodNode method) {
        for (List<AnnotationNode> annotations : new List[]{method.visibleAnnotations, method.invisibleAnnotations}) {
            if (annotations == null) {
                continue;
            }
            for (AnnotationNode annotation : annotations) {
                if (annotation.desc != null && annotation.desc.endsWith("/Accessor;")) {
                    if (annotation.values != null) {
                        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                            if ("value".equals(String.valueOf(annotation.values.get(i)))) {
                                String value = String.valueOf(annotation.values.get(i + 1));
                                int colon = value.indexOf(':');
                                return colon > 0 ? value.substring(0, colon) : value;
                            }
                        }
                    }
                    return deriveAccessorName(method.name);
                }
            }
        }
        return null;
    }

    private static boolean isInvoker(MethodNode method) {
        for (List<AnnotationNode> annotations : new List[]{method.visibleAnnotations, method.invisibleAnnotations}) {
            if (annotations == null) {
                continue;
            }
            for (AnnotationNode annotation : annotations) {
                if (annotation.desc != null && annotation.desc.endsWith("/Invoker;")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String invokerName(MethodNode method) {
        for (List<AnnotationNode> annotations : new List[]{method.visibleAnnotations, method.invisibleAnnotations}) {
            if (annotations == null) {
                continue;
            }
            for (AnnotationNode annotation : annotations) {
                if (annotation.desc != null && annotation.desc.endsWith("/Invoker;")) {
                    if (annotation.values != null) {
                        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                            if ("value".equals(String.valueOf(annotation.values.get(i)))) {
                                String value = String.valueOf(annotation.values.get(i + 1));
                                int colon = value.indexOf(':');
                                return colon > 0 ? value.substring(0, colon) : value;
                            }
                        }
                    }
                    return deriveInvokerName(method.name);
                }
            }
        }
        return deriveInvokerName(method.name);
    }

    /** Sponge Mixin derives an accessor field from getX/setX/isX when the annotation value is empty. */
    private static String deriveAccessorName(String methodName) {
        String name = methodName;
        int separator = name.lastIndexOf('$');
        if (separator >= 0) {
            name = name.substring(separator + 1);
        }
        for (String prefix : new String[]{"get", "set", "is"}) {
            if (name.startsWith(prefix) && name.length() > prefix.length()
                    && Character.isUpperCase(name.charAt(prefix.length()))) {
                return decapitalize(name.substring(prefix.length()));
            }
        }
        return name;
    }

    /** Sponge Mixin derives an invoker target from invokeX when the annotation value is empty. */
    private static String deriveInvokerName(String methodName) {
        String name = methodName;
        int separator = name.lastIndexOf('$');
        if (separator >= 0) {
            name = name.substring(separator + 1);
        }
        if (name.startsWith("invoke") && name.length() > "invoke".length()
                && Character.isUpperCase(name.charAt("invoke".length()))) {
            return decapitalize(name.substring("invoke".length()));
        }
        return name;
    }

    private static String decapitalize(String name) {
        if (name.isEmpty()) {
            return name;
        }
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    private static String boxName(Type type) {
        return switch (type.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.CHAR -> "java/lang/Character";
            case Type.BYTE -> "java/lang/Byte";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.FLOAT -> "java/lang/Float";
            case Type.LONG -> "java/lang/Long";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
    }

    private static boolean isAccessor(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return false;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc != null
                    && (annotation.desc.endsWith("/Accessor;") || annotation.desc.endsWith("/Invoker;"))) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static String mixinTarget(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc == null || !annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                continue;
            }
            if (annotation.values == null) {
                return null;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                String key = String.valueOf(annotation.values.get(i));
                Object value = annotation.values.get(i + 1);
                if ("value".equals(key) && value instanceof List<?> list && !list.isEmpty()
                        && list.get(0) instanceof Type type) {
                    return type.getInternalName();
                }
            }
        }
        return null;
    }
}
