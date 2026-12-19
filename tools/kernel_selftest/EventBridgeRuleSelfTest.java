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
 *
 * Self-test for the declarative event-bridge layer (kernel-patch.eventbridge): rule
 * metadata/attribution, HEAD bridge injection, boolean-cancel injection, argument mapping,
 * idempotency, ASM validation, and class-load validation.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/EventBridgeRuleSelfTest.java
 */
import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.patch.PatchRule;
import dev.puzzle.kernel.patch.PatchRuleSet;
import dev.puzzle.kernel.patch.eventbridge.EventBridgeRule;
import dev.puzzle.kernel.patch.eventbridge.EventBridgeRules;
import dev.puzzle.kernel.patch.eventbridge.CancelAction;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class EventBridgeRuleSelfTest {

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

    private static byte[] classBytes(String internalName, String methodName, String methodDesc) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V21;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = internalName;
        node.superName = "java/lang/Object";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, methodName, methodDesc, null, null);
        method.maxLocals = 8;
        method.maxStack = 2;
        if (methodDesc.endsWith(")V")) {
            method.instructions.add(new InsnNode(Opcodes.RETURN));
        } else {
            method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
        }
        node.methods.add(method);
        ClassWriter cw = new ClassWriter(0);
        node.accept(cw);
        return cw.toByteArray();
    }

    private static MethodNode findMethod(byte[] bytes, String name, String desc) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode m : node.methods) {
            if (m.name.equals(name) && m.desc.equals(desc)) {
                return m;
            }
        }
        return null;
    }

    private static boolean hasBridgeCall(MethodNode m, String owner, String method, String desc) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : m.instructions) {
            if (insn instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESTATIC
                    && mi.owner.equals(owner) && mi.name.equals(method) && mi.desc.equals(desc)) {
                return true;
            }
        }
        return false;
    }

    private static int countOpcode(MethodNode m, int opcode) {
        int count = 0;
        for (org.objectweb.asm.tree.AbstractInsnNode insn : m.instructions) {
            if (insn.getOpcode() == opcode) {
                count++;
            }
        }
        return count;
    }

    private static boolean hasGetField(MethodNode m, String owner, String field, String desc) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : m.instructions) {
            if (insn instanceof FieldInsnNode fi && fi.getOpcode() == Opcodes.GETFIELD
                    && fi.owner.equals(owner) && fi.name.equals(field) && fi.desc.equals(desc)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasGetStatic(MethodNode m, String owner, String field, String desc) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : m.instructions) {
            if (insn instanceof FieldInsnNode fi && fi.getOpcode() == Opcodes.GETSTATIC
                    && fi.owner.equals(owner) && fi.name.equals(field) && fi.desc.equals(desc)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasVarLoad(MethodNode m, int slot) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn : m.instructions) {
            if (insn instanceof VarInsnNode vi && vi.getOpcode() == Opcodes.ALOAD && vi.var == slot) {
                return true;
            }
        }
        return false;
    }

    /** ASM CheckClassAdapter verify; returns empty string when no structural/stack-frame errors. */
    private static String asmCheck(byte[] bytes) {
        StringWriter sw = new StringWriter();
        try {
            CheckClassAdapterVerify.run(new ClassReader(bytes), new PrintWriter(sw));
        } catch (Exception e) {
            return e.toString();
        }
        return sw.toString().trim();
    }

    /** Define the bytes in a throwaway loader; returns true when verification passes at load time. */
    private static boolean classload(String dottedName, byte[] bytes) {
        try {
            ClassLoader loader = new ClassLoader() {
                @Override
                protected Class<?> findClass(String name) {
                    return defineClass(dottedName, bytes, 0, bytes.length);
                }
            };
            Class<?> defined = loader.loadClass(dottedName);
            return defined != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void main(String[] args) {
        System.out.println("[event-bridge] declarative EventBridgeRule self-test");

        PatchRuleSet set = EventBridgeRules.current();
        List<EventBridgeRule> rules = EventBridgeRules.rules();
        check("ruleset name/version/mcVersion populated",
                set.name() != null && !set.name().isBlank() && !set.version().isBlank()
                        && "1.21.1".equals(set.mcVersion()));
        check("5 rules declared", rules.size() == 5);

        Set<String> ids = new HashSet<>();
        boolean unique = true;
        boolean versioned = true;
        boolean attributed = true;
        for (PatchRule r : set.rules()) {
            unique &= ids.add(r.id());
            versioned &= !r.version().isBlank() && "1.21.1".equals(r.mcVersion());
            attributed &= ("patch:" + r.coordinate()).equals(r.transformer().owner())
                    && r.id().equals(r.transformer().name())
                    && r.transformer().owner().contains("@" + r.version());
        }
        check("rule ids unique", unique);
        check("every rule carries a version + mcVersion", versioned);
        check("transformer attribution is patch:<id>@<version> / name=id", attributed);

        List<ClassTransformer> transformers = set.transformers();
        check("transformers() returns one per rule, same order",
                transformers.size() == rules.size()
                        && transformers.get(0) == set.rules().get(0).transformer());

        // --- per-rule injection behavior on synthetic target classes ---
        for (EventBridgeRule rule : rules) {
            String dotted = rule.targetOwners().get(0);
            String internal = dotted.replace('.', '/');
            byte[] stub = classBytes(internal, rule.targetMethod(), rule.targetDesc());
            ClassTransformer transformer = transformerFor(rule.id());

            byte[] once = transformer.transform(internal, stub);
            byte[] twice = transformer.transform(internal, once);
            MethodNode method = findMethod(once, rule.targetMethod(), rule.targetDesc());

            check(rule.id() + ": bridge call injected",
                    method != null && hasBridgeCall(method, rule.bridgeOwner(), rule.bridgeMethod(), rule.bridgeDesc()));
            check(rule.id() + ": second pass byte-identical (idempotent)", Arrays.equals(once, twice));

            int branches = method == null ? 0 : countOpcode(method, Opcodes.IFEQ);
            if (rule.cancelable()) {
                check(rule.id() + ": cancelable branch present", branches == 1);
                CancelAction cancel = rule.cancel();
                switch (cancel.kind()) {
                    case RETURN_VOID:
                        check(rule.id() + ": cancel -> void RETURN",
                                countOpcode(method, Opcodes.RETURN) >= 1);
                        break;
                    case RETURN_FALSE:
                        check(rule.id() + ": cancel -> false IRETURN",
                                countOpcode(method, Opcodes.IRETURN) >= 1);
                        break;
                    case RETURN_NULL:
                        check(rule.id() + ": cancel -> null ARETURN",
                                countOpcode(method, Opcodes.ARETURN) >= 1);
                        break;
                    case RETURN_STATIC_FIELD:
                        check(rule.id() + ": cancel -> static field ARETURN",
                                hasGetStatic(method, cancel.fieldOwner(), cancel.fieldName(), cancel.fieldDesc())
                                        && countOpcode(method, Opcodes.ARETURN) >= 1);
                        break;
                }
            } else {
                check(rule.id() + ": non-cancelable rule has no cancel branch", branches == 0);
            }

            String asmError = asmCheck(once);
            check(rule.id() + ": transformed bytes pass ASM CheckClassAdapter", asmError.isEmpty());
            if (!asmError.isEmpty()) {
                System.out.println("      asm: " + asmError.replace("\n", "\n      "));
            }
            check(rule.id() + ": transformed bytes verify at class-load", classload(dotted, once));
        }

        // --- argument mapping spot checks ---
        EventBridgeRule leftClick = rule("forge-left-click-block");
        check("left-click: this + player field mapped",
                hasVarLoad(findMethod(leftClickTarget(), leftClick.targetMethod(), leftClick.targetDesc()), 0)
                        && hasGetField(findMethod(leftClickTarget(), leftClick.targetMethod(), leftClick.targetDesc()),
                                "net/minecraft/server/level/ServerPlayerGameMode", "player",
                                "Lnet/minecraft/server/level/ServerPlayer;"));
        check("left-click: args BlockPos(0)/Direction(2)/Action(1) loaded",
                hasVarLoad(findMethod(leftClickTarget(), leftClick.targetMethod(), leftClick.targetDesc()), 1)
                        && hasVarLoad(findMethod(leftClickTarget(), leftClick.targetMethod(), leftClick.targetDesc()), 2)
                        && hasVarLoad(findMethod(leftClickTarget(), leftClick.targetMethod(), leftClick.targetDesc()), 3));

        EventBridgeRule interactOn = rule("forge-entity-interact");
        check("interactOn: this + Entity(0) + Hand(1) loaded",
                hasVarLoad(findMethod(interactOnTarget(), interactOn.targetMethod(), interactOn.targetDesc()), 0)
                        && hasVarLoad(findMethod(interactOnTarget(), interactOn.targetMethod(), interactOn.targetDesc()), 1)
                        && hasVarLoad(findMethod(interactOnTarget(), interactOn.targetMethod(), interactOn.targetDesc()), 2));

        EventBridgeRule interactAt = rule("forge-entity-interact-specific");
        check("interactAt: this + Player(0) + Vec3(1) + Hand(2) loaded",
                hasVarLoad(findMethod(interactAtTarget(), interactAt.targetMethod(), interactAt.targetDesc()), 0)
                        && hasVarLoad(findMethod(interactAtTarget(), interactAt.targetMethod(), interactAt.targetDesc()), 1)
                        && hasVarLoad(findMethod(interactAtTarget(), interactAt.targetMethod(), interactAt.targetDesc()), 2)
                        && hasVarLoad(findMethod(interactAtTarget(), interactAt.targetMethod(), interactAt.targetDesc()), 3));

        // --- non-target classes pass through untouched ---
        byte[] other = classBytes("com/example/Other", "run", "()V");
        boolean untouched = true;
        for (ClassTransformer t : transformers) {
            untouched &= Arrays.equals(t.transform("com/example/Other", other), other);
        }
        check("non-target class untouched by every rule", untouched);

        // --- multi-owner rule covers both declared owners ---
        check("interact-specific rule targets Entity and ArmorStand",
                interactAt.targetOwners().size() == 2
                        && interactAt.targetOwners().contains("net.minecraft.world.entity.Entity")
                        && interactAt.targetOwners().contains("net.minecraft.world.entity.decoration.ArmorStand"));

        System.out.println("[event-bridge] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static byte[] leftClickTarget() {
        EventBridgeRule r = rule("forge-left-click-block");
        String internal = r.targetOwners().get(0).replace('.', '/');
        return ruleTransformer(r).transform(internal, classBytes(internal, r.targetMethod(), r.targetDesc()));
    }

    private static byte[] interactOnTarget() {
        EventBridgeRule r = rule("forge-entity-interact");
        String internal = r.targetOwners().get(0).replace('.', '/');
        return ruleTransformer(r).transform(internal, classBytes(internal, r.targetMethod(), r.targetDesc()));
    }

    private static byte[] interactAtTarget() {
        EventBridgeRule r = rule("forge-entity-interact-specific");
        String internal = r.targetOwners().get(0).replace('.', '/');
        return ruleTransformer(r).transform(internal, classBytes(internal, r.targetMethod(), r.targetDesc()));
    }

    private static EventBridgeRule rule(String id) {
        for (EventBridgeRule r : EventBridgeRules.rules()) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        throw new IllegalStateException("missing rule " + id);
    }

    private static ClassTransformer ruleTransformer(String id) {
        return transformerFor(id);
    }

    private static ClassTransformer ruleTransformer(EventBridgeRule rule) {
        return transformerFor(rule.id());
    }

    private static ClassTransformer transformerFor(String id) {
        for (PatchRule r : EventBridgeRules.current().rules()) {
            if (r.id().equals(id)) {
                return r.transformer();
            }
        }
        throw new IllegalStateException("missing rule " + id);
    }

    /** Thin indirection so the ASM verify entry point stays in this file. */
    private static final class CheckClassAdapterVerify {
        static void run(ClassReader reader, PrintWriter pw) {
            org.objectweb.asm.util.CheckClassAdapter.verify(reader, false, pw);
        }
    }

    private EventBridgeRuleSelfTest() {
    }
}
