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

import dev.puzzle.kernel.ClientOnlyClassGuard;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Self-test for the kernel client-only class guard: classification of chain-reached and
 * member-referenced absent vanilla client types, side-sensitive presence probe, and malformed-byte
 * tolerance. Runs as a single-file source program:
 *
 * <pre>java -cp build/classes tools/kernel_selftest/ClientOnlyClassGuardSelfTest.java</pre>
 */
public final class ClientOnlyClassGuardSelfTest {

    private static int checks;
    private static int failures;

    public static void main(String[] args) {
        System.out.println("[selftest] client-only-guard classification");

        // Plain server-side class: Object superclass, server-only method descriptor.
        byte[] serverClass = classBytes("demo/ServerClass", node ->
                node.methods.add(method("tick", "()V")));

        // Directly extends an absent vanilla client root.
        byte[] extendsScreen = classBytes("demo/ExtendsScreen", node ->
                node.superName = "net/minecraft/client/gui/screens/Screen");

        // References an absent Screen only through a method descriptor.
        byte[] refScreen = classBytes("demo/RefScreen", node ->
                node.methods.add(method("open", "(Lnet/minecraft/client/gui/screens/Screen;)V")));

        // Chain: ModScreen -> BOptionScreen (mod superclass) -> Screen (absent client root).
        byte[] bOptionScreen = classBytes("demo/BOptionScreen", node ->
                node.superName = "net/minecraft/client/gui/screens/Screen");
        byte[] modScreen = classBytes("demo/ModScreen", node ->
                node.superName = "demo/BOptionScreen");

        Map<String, byte[]> registry = new HashMap<>();
        registry.put("demo/BOptionScreen", bOptionScreen);
        Function<String, byte[]> bytesOf = registry::get;
        // Dedicated-server probe: a type is present only when its bytes are registered; Screen is absent.
        Predicate<String> absent = registry::containsKey;
        // Client-side probe: every vanilla client type is present on this side.
        Predicate<String> present = name -> true;

        ClientOnlyClassGuard.Analysis server =
                ClientOnlyClassGuard.analyze("demo/ServerClass", serverClass, bytesOf, absent);
        check(!server.clientOnly(), "plain server class is not client-only");

        ClientOnlyClassGuard.Analysis extendsA =
                ClientOnlyClassGuard.analyze("demo/ExtendsScreen", extendsScreen, bytesOf, absent);
        check(extendsA.clientOnly(), "class extending absent Screen is client-only");
        check(extendsA.absentClientRoots().contains("net/minecraft/client/gui/screens/Screen"),
                "chain root names Screen");

        ClientOnlyClassGuard.Analysis refA =
                ClientOnlyClassGuard.analyze("demo/RefScreen", refScreen, bytesOf, absent);
        check(refA.clientOnly(), "class referencing absent Screen in a descriptor is client-only");
        check(refA.absentClientRoots().contains("net/minecraft/client/gui/screens/Screen"),
                "reference root names Screen");

        ClientOnlyClassGuard.Analysis chainA =
                ClientOnlyClassGuard.analyze("demo/ModScreen", modScreen, bytesOf, absent);
        check(chainA.clientOnly(), "chain reaches absent Screen through mod superclass");

        ClientOnlyClassGuard.Analysis clientSide =
                ClientOnlyClassGuard.analyze("demo/ExtendsScreen", extendsScreen, bytesOf, present);
        check(!clientSide.clientOnly(), "client side keeps present Screen classes");

        check(ClientOnlyClassGuard.isClientOnlyType("net/minecraft/client/gui/screens/Screen"),
                "Screen is a client-only type");
        check(!ClientOnlyClassGuard.isClientOnlyType("net/minecraft/server/MinecraftServer"),
                "server class is not client-only");
        check(!ClientOnlyClassGuard.isClientOnlyType("java/lang/Object"),
                "Object is not client-only");

        ClientOnlyClassGuard.Analysis malformed =
                ClientOnlyClassGuard.analyze("demo/Broken", new byte[]{1, 2, 3}, bytesOf, absent);
        check(!malformed.clientOnly(), "malformed bytes are not flagged client-only");

        // Failure-chain classification: a client-only linkage error is recognised; a plain NPE is not.
        Throwable ncdfeScreen = new NoClassDefFoundError("net/minecraft/client/gui/screens/Screen");
        Throwable cnfeScreen = new ClassNotFoundException("net.minecraft.client.gui.screens.Screen");
        Throwable wrapped = new java.lang.reflect.InvocationTargetException(cnfeScreen);
        check(ClientOnlyClassGuard.clientOnlyFailureReason(ncdfeScreen) != null,
                "NCDFE for a client type is a client-only failure");
        check(ClientOnlyClassGuard.clientOnlyFailureReason(wrapped) != null,
                "InvocationTargetException wrapping a client CNFE is a client-only failure");
        check(ClientOnlyClassGuard.clientOnlyFailureReason(
                new NullPointerException("getClient() is null")) == null,
                "plain NPE is not classified as client-only");

        System.out.println("[selftest] client-only-guard checks=" + checks + " failures=" + failures);
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            failures++;
            System.out.println("[selftest] FAIL: " + label);
        }
    }

    private static MethodNode method(String name, String desc) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 0;
        return method;
    }

    private static byte[] classBytes(String name, java.util.function.Consumer<ClassNode> mutator) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V21;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = "java/lang/Object";
        mutator.accept(node);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}
