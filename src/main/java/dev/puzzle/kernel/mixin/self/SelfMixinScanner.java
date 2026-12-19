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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses a compiled mixin class bytecode into a {@link SelfMixinDescriptor} for the native
 * injector.
 *
 * <p>The scanner speaks the vendored sponge-mixin annotation vocabulary (same annotation FQCNs
 * the upstream engine uses) but resolves everything itself through ASM; it does not call into
 * the legacy {@code dev.puzzle.mixin} layer or the upstream transformer. Unsupported annotation
 * families are simply not collected — they are reported as unsupported by the gate harness
 * instead of being silently applied.</p>
 *
 * <p>Recognised annotations: {@code @Mixin}, {@code @Inject}, {@code @Shadow},
 * {@code @Accessor}, {@code @Invoker}. {@code @Redirect}, {@code @ModifyArg},
 * {@code @ModifyVariable}, {@code @ModifyConstant}, {@code @Overwrite} are not parsed here.</p>
 */
public final class SelfMixinScanner {

    private static final String ANN_MIXIN = "org/spongepowered/asm/mixin/Mixin";
    private static final String ANN_SHADOW = "org/spongepowered/asm/mixin/Shadow";
    private static final String ANN_INJECT = "org/spongepowered/asm/mixin/injection/Inject";
    private static final String ANN_ACCESSOR = "org/spongepowered/asm/mixin/gen/Accessor";
    private static final String ANN_INVOKER = "org/spongepowered/asm/mixin/gen/Invoker";

    private SelfMixinScanner() {
    }

    /**
     * Scans the mixin class bytes.
     *
     * @param mixinBytes compiled mixin class bytes
     * @return parsed descriptor
     * @throws IllegalArgumentException when the target class cannot be resolved from {@code @Mixin}
     */
    public static SelfMixinDescriptor scan(byte[] mixinBytes) {
        ClassNode node = new ClassNode();
        new ClassReader(mixinBytes).accept(node, 0);

        String targetBinary = resolveTarget(node);
        List<SelfInjectEntry> injects = new ArrayList<>();
        List<SelfShadowField> shadows = new ArrayList<>();
        List<SelfAccessorEntry> accessors = new ArrayList<>();
        List<SelfInvokerEntry> invokers = new ArrayList<>();

        String mixinInternal = node.name;

        for (MethodNode method : node.methods) {
            AnnotationNode inject = findAnnotation(method.visibleAnnotations,
                    method.invisibleAnnotations, ANN_INJECT);
            if (inject != null) {
                injects.add(parseInject(inject, method, mixinInternal));
                continue;
            }
            AnnotationNode accessor = findAnnotation(method.visibleAnnotations,
                    method.invisibleAnnotations, ANN_ACCESSOR);
            if (accessor != null) {
                accessors.add(parseAccessor(accessor, method));
                continue;
            }
            AnnotationNode invoker = findAnnotation(method.visibleAnnotations,
                    method.invisibleAnnotations, ANN_INVOKER);
            if (invoker != null) {
                invokers.add(parseInvoker(invoker, method));
            }
        }

        for (FieldNode field : node.fields) {
            AnnotationNode shadow = findAnnotation(field.visibleAnnotations,
                    field.invisibleAnnotations, ANN_SHADOW);
            if (shadow != null) {
                shadows.add(new SelfShadowField(field.name, field.desc,
                        (field.access & org.objectweb.asm.Opcodes.ACC_FINAL) != 0));
            }
        }

        return new SelfMixinDescriptor(targetBinary, injects, shadows, accessors, invokers);
    }

    // --- @Mixin target resolution -----------------------------------------------------------

    private static String resolveTarget(ClassNode node) {
        AnnotationNode mixin = findAnnotation(node.visibleAnnotations, node.invisibleAnnotations, ANN_MIXIN);
        if (mixin == null) {
            throw new IllegalArgumentException("mixin class carries no @Mixin annotation");
        }
        Object value = annotationValue(mixin, "value");
        Object targets = annotationValue(mixin, "targets");
        String internalName = firstInternalName(value);
        if (internalName == null) {
            internalName = firstInternalName(targets);
        }
        if (internalName == null) {
            throw new IllegalArgumentException("cannot resolve target class from @Mixin");
        }
        if (internalName.startsWith("L") && internalName.endsWith(";")) {
            internalName = internalName.substring(1, internalName.length() - 1);
        }
        return internalName.replace('/', '.');
    }

    @SuppressWarnings("unchecked")
    private static String firstInternalName(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String s) {
            return s;
        }
        if (value instanceof List<?> list && !list.isEmpty()) {
            Object first = list.get(0);
            return first == null ? null : String.valueOf(first);
        }
        if (value instanceof Type[] types && types.length > 0) {
            return types[0].getInternalName();
        }
        return null;
    }

    // --- @Inject ---------------------------------------------------------------------------

    private static SelfInjectEntry parseInject(AnnotationNode inject, MethodNode method,
                                               String mixinInternal) {
        String methodSelector = firstString(annotationValue(inject, "method"));
        String targetName = null;
        String targetDesc = null;
        if (methodSelector != null) {
            int paren = methodSelector.indexOf('(');
            if (paren >= 0) {
                targetName = methodSelector.substring(0, paren);
                int close = methodSelector.lastIndexOf(')');
                targetDesc = methodSelector.substring(paren, close + 1);
            } else {
                targetName = methodSelector;
            }
        }

        String at = SelfInjectEntry.AT_HEAD;
        String invokeOwner = null;
        String invokeName = null;
        String invokeDesc = null;
        Object atValue = annotationValue(inject, "at");
        if (atValue instanceof AnnotationNode atAnnotation) {
            at = firstString(annotationValue(atAnnotation, "value"), SelfInjectEntry.AT_HEAD);
            String target = firstString(annotationValue(atAnnotation, "target"));
            if (SelfInjectEntry.AT_INVOKE.equals(at) && target != null) {
                String[] parsed = parseInvokeTarget(target);
                invokeOwner = parsed[0];
                invokeName = parsed[1];
                invokeDesc = parsed[2];
            }
        }

        return new SelfInjectEntry(
                targetName, targetDesc, at,
                invokeOwner, invokeName, invokeDesc,
                mixinInternal, method.name, method.desc);
    }

    /**
     * Parses an invocation target like {@code Lnet/minecraft/util/RandomSource;nextFloat()F}
     * into owner, name and descriptor.
     */
    static String[] parseInvokeTarget(String target) {
        if (target.startsWith("L") && target.contains(";")) {
            int semi = target.indexOf(';');
            String owner = target.substring(1, semi);
            String rest = target.substring(semi + 1);
            int paren = rest.indexOf('(');
            String name = rest.substring(0, paren);
            String desc = rest.substring(paren);
            return new String[]{owner, name, desc};
        }
        int paren = target.indexOf('(');
        String name = target.substring(0, paren);
        return new String[]{null, name, target.substring(paren)};
    }

    // --- @Accessor / @Invoker --------------------------------------------------------------

    private static SelfAccessorEntry parseAccessor(AnnotationNode accessor, MethodNode method) {
        String fieldName = firstString(annotationValue(accessor, "value"));
        boolean setter = methodDescIsSetter(method.desc);
        if (fieldName == null || fieldName.isEmpty()) {
            fieldName = deriveMemberName(method.name, setter ? "set" : "get", "is");
        }
        String fieldDesc = null;
        Type[] args = Type.getArgumentTypes(method.desc);
        Type ret = Type.getReturnType(method.desc);
        if (setter) {
            fieldDesc = args.length == 1 ? args[0].getDescriptor() : null;
        } else {
            fieldDesc = ret.getDescriptor();
        }
        return new SelfAccessorEntry(method.name, fieldName, fieldDesc, setter);
    }

    private static SelfInvokerEntry parseInvoker(AnnotationNode invoker, MethodNode method) {
        String targetMethod = firstString(annotationValue(invoker, "value"));
        String targetDesc = null;
        if (targetMethod == null || targetMethod.isEmpty()) {
            targetMethod = deriveMemberName(method.name, "call", "invoke");
        }
        int paren = method.desc.indexOf('(');
        if (paren >= 0) {
            targetDesc = method.desc.substring(paren);
        }
        return new SelfInvokerEntry(method.name, targetMethod, targetDesc);
    }

    private static boolean methodDescIsSetter(String desc) {
        Type[] args = Type.getArgumentTypes(desc);
        Type ret = Type.getReturnType(desc);
        return ret.getDescriptor().equals("V") && args.length == 1;
    }

    private static String deriveMemberName(String methodName, String... prefixes) {
        for (String prefix : prefixes) {
            if (methodName.startsWith(prefix) && methodName.length() > prefix.length()) {
                char first = Character.toLowerCase(methodName.charAt(prefix.length()));
                return first + methodName.substring(prefix.length() + 1);
            }
        }
        return methodName;
    }

    // --- annotation helpers -----------------------------------------------------------------

    private static AnnotationNode findAnnotation(List<AnnotationNode> visible,
                                                  List<AnnotationNode> invisible,
                                                  String internalDesc) {
        if (visible != null) {
            for (AnnotationNode annotation : visible) {
                if (annotation.desc != null && annotation.desc.endsWith(internalDesc + ";")) {
                    return annotation;
                }
            }
        }
        if (invisible != null) {
            for (AnnotationNode annotation : invisible) {
                if (annotation.desc != null && annotation.desc.endsWith(internalDesc + ";")) {
                    return annotation;
                }
            }
        }
        return null;
    }

    private static Object annotationValue(AnnotationNode node, String key) {
        if (node.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < node.values.size(); i += 2) {
            if (key.equals(node.values.get(i))) {
                return node.values.get(i + 1);
            }
        }
        return null;
    }

    private static String firstString(Object value) {
        return firstString(value, null);
    }

    private static String firstString(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof String s) {
            return s.isEmpty() ? fallback : s;
        }
        if (value instanceof List<?> list && !list.isEmpty()) {
            Object first = list.get(0);
            return first == null ? fallback : String.valueOf(first);
        }
        return fallback;
    }
}
