/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
import dev.puzzle.aw.AccessWidener;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** Self-test for ClassTweaker interface injection and inline comment handling. */
public final class ClassTweakerSelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    public static void main(String[] args) {
        System.out.println("[class-tweaker] interface injection self-test");
        AccessWidener.register("""
                classTweaker v2 named
                transitive-inject-interface test/Target test/Injected<Ljava/lang/String;> # trailing comment
                extendable class test/Target
                """);

        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_FINAL, "test/Target", null, "java/lang/Object",
                new String[]{"java/io/Serializable"});
        writer.visitEnd();

        byte[] transformed = AccessWidener.apply("test/Target", writer.toByteArray());
        ClassNode node = new ClassNode();
        new ClassReader(transformed).accept(node, 0);

        check("injected interface added",
                node.interfaces.contains("test/Injected") && node.interfaces.size() == 2);
        check("existing interface preserved", node.interfaces.contains("java/io/Serializable"));
        check("accessible widening still applies",
                (node.access & Opcodes.ACC_PUBLIC) != 0 && (node.access & Opcodes.ACC_FINAL) == 0);

        System.out.println("[class-tweaker] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}