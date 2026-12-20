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
package dev.puzzle.kernel;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Classifies a class's bytecode as client-only for the dedicated server, without loading any
 * referenced type.
 *
 * <p>A type is treated as a client-only signal when it belongs to the vanilla
 * {@code net.minecraft.client.**} package and is absent on this side. Two signals are recorded:</p>
 * <ul>
 *   <li><b>Chain</b> — the superclass/interface chain reaches an absent vanilla client type, so the
 *       class cannot link here (e.g. a mod screen subclassing {@code Screen} via a library
 *       superclass).</li>
 *   <li><b>Member reference</b> — a field/method descriptor or throws list names an absent vanilla
 *       client type. This flags entrypoint classes that only touch client types inside a lambda or
 *       handler they would register on the client.</li>
 * </ul>
 *
 * <p>The guard is pure ASM: ancestor bytes are supplied by a {@code bytesOf} lookup and presence
 * by a {@code present} probe, so the kernel never triggers recursive class loading while analysing
 * a transform thread.</p>
 */
public final class ClientOnlyClassGuard {

    private ClientOnlyClassGuard() {
    }

    /** Outcome of the classification for one class. */
    public record Analysis(boolean clientOnly, String reason, List<String> absentClientRoots) {
    }

    /**
     * True when the internal (slash-form) name belongs to a vanilla client-only package. Such types
     * are not packaged into a dedicated server runtime; the dedicated-server game jar strips them.
     */
    public static boolean isClientOnlyType(String internalName) {
        return internalName != null && internalName.startsWith("net/minecraft/client/");
    }

    /**
     * Classifies {@code internalName} from its raw bytes.
     *
     * @param internalName slash-form binary name of the class being analysed
     * @param bytes        raw class bytes (already read, never loaded)
     * @param bytesOf     ancestor bytes lookup by internal name; returns {@code null} when absent
     * @param present      reports whether a type is loadable on this side; a {@code null} probe is
     *                     treated as "present" and records no member-reference root
     */
    public static Analysis analyze(String internalName, byte[] bytes,
                                   Function<String, byte[]> bytesOf,
                                   Predicate<String> present) {
        ClassNode node = parse(bytes);
        if (node == null) {
            return new Analysis(false, "unreadable class", List.of());
        }
        List<String> roots = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        visited.add(internalName);
        collectChainRoots(node.superName, node.interfaces, bytesOf, present, visited, roots);
        for (String ref : referencedClientTypes(node)) {
            if ((present == null || !present.test(ref)) && !roots.contains(ref)) {
                roots.add(ref);
            }
        }
        String reason = roots.isEmpty()
                ? ""
                : "reaches absent client type(s): " + String.join(", ", roots);
        return new Analysis(!roots.isEmpty(), reason, List.copyOf(roots));
    }

    /**
     * Walks the cause chain of a construction failure and identifies whether it is a client-only
     * entrypoint failure on the dedicated server: a linkage/reflective error reaching an absent
     * vanilla {@code net.minecraft.client.**} type. Returns a short human-readable reason, or
     * {@code null} when the failure cannot be attributed to a client-only type.
     */
    public static String clientOnlyFailureReason(Throwable failure) {
        Throwable current = failure;
        while (current != null) {
            String named = clientOnlyTypeName(current);
            if (named != null) {
                return "client-only type " + named;
            }
            current = current.getCause();
        }
        return null;
    }

    /** Returns the vanilla client-only type named by a throwable, or {@code null} otherwise. */
    private static String clientOnlyTypeName(Throwable throwable) {
        String className = throwable.getClass().getName();
        if (className != null && className.startsWith("net.minecraft.client.")) {
            return className.replace('.', '/');
        }
        String message = throwable.getMessage();
        if (message != null) {
            for (String token : message.split("[^A-Za-z0-9/._$]")) {
                if (token.replace('/', '.').startsWith("net.minecraft.client.")) {
                    return token;
                }
            }
        }
        return null;
    }

    /** Walks the superclass/interface chain through ancestor bytes, collecting absent client roots. */
    private static void collectChainRoots(String superName, List<String> interfaces,
                                         Function<String, byte[]> bytesOf, Predicate<String> present,
                                         Set<String> visited, List<String> roots) {
        List<String> queue = new ArrayList<>();
        if (superName != null) {
            queue.add(superName);
        }
        if (interfaces != null) {
            queue.addAll(interfaces);
        }
        while (!queue.isEmpty()) {
            String name = queue.remove(0);
            if (name == null || !visited.add(name)) {
                continue;
            }
            if (isClientOnlyType(name)) {
                if (present == null || !present.test(name)) {
                    roots.add(name);
                }
                continue;
            }
            byte[] ancestor = bytesOf == null ? null : bytesOf.apply(name);
            if (ancestor == null) {
                continue;
            }
            ClassNode ancestorNode = parse(ancestor);
            if (ancestorNode == null) {
                continue;
            }
            if (ancestorNode.superName != null) {
                queue.add(ancestorNode.superName);
            }
            if (ancestorNode.interfaces != null) {
                queue.addAll(ancestorNode.interfaces);
            }
        }
    }

    /** Client-only types referenced by field descriptors, method descriptors or throws lists. */
    private static List<String> referencedClientTypes(ClassNode node) {
        Set<String> refs = new HashSet<>();
        for (FieldNode field : node.fields) {
            collectDescriptor(field.desc, refs);
        }
        for (MethodNode method : node.methods) {
            collectDescriptor(method.desc, refs);
            if (method.exceptions != null) {
                for (String exception : method.exceptions) {
                    if (isClientOnlyType(exception)) {
                        refs.add(exception);
                    }
                }
            }
        }
        return new ArrayList<>(refs);
    }

    /** Extracts {@code L<internal>;} type references from a field/method descriptor. */
    private static void collectDescriptor(String descriptor, Set<String> refs) {
        if (descriptor == null) {
            return;
        }
        int i = 0;
        while (i < descriptor.length()) {
            char token = descriptor.charAt(i);
            if (token == 'L') {
                int end = descriptor.indexOf(';', i);
                if (end < 0) {
                    break;
                }
                String internal = descriptor.substring(i + 1, end);
                if (isClientOnlyType(internal)) {
                    refs.add(internal);
                }
                i = end + 1;
            } else {
                i++;
            }
        }
    }

    private static ClassNode parse(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            return node;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
