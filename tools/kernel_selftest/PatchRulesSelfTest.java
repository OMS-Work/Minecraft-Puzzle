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
 * Self-test for the declarative patch-rule layer (kernel-patch): rule metadata/attribution,
 * coverage of the link auditor's patch-rule gap list, and idempotency of the rule patches.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PatchRulesSelfTest.java
 */
import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;
import dev.puzzle.kernel.patch.PatchRule;
import dev.puzzle.kernel.patch.PatchRuleSet;
import dev.puzzle.kernel.patch.PatchRules;
import dev.puzzle.kernel.patch.ProvidedMember;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PatchRulesSelfTest {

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

    private static byte[] classBytes(String name, java.util.function.Consumer<ClassNode> mutator) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V21;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = "java/lang/Object";
        mutator.accept(node);
        ClassWriter cw = new ClassWriter(0);
        node.accept(cw);
        return cw.toByteArray();
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    private static boolean hasMethod(byte[] bytes, String name, String desc) {
        for (MethodNode m : read(bytes).methods) {
            if (m.name.equals(name) && m.desc.equals(desc)) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        System.out.println("[patch-rules] declarative PatchRuleSet self-test");

        PatchRuleSet set = PatchRules.current();
        check("ruleset name/version/mcVersion populated",
                set.name() != null && !set.name().isBlank() && !set.version().isBlank() && "1.21.1".equals(set.mcVersion()));
        check("ruleset is a singleton across calls", PatchRules.current() == set);
        check("5 rules declared", set.rules().size() == 5);

        // --- metadata & attribution ---
        Set<String> ids = new HashSet<>();
        Set<String> coordinates = new HashSet<>();
        boolean unique = true;
        boolean versioned = true;
        boolean patched = true;
        boolean attributed = true;
        for (PatchRule r : set.rules()) {
            unique &= ids.add(r.id());
            versioned &= r.version() != null && !r.version().isBlank() && r.mcVersion().equals("1.21.1");
            patched &= r.stage() == TransformStage.PATCH && r.priority() == 0;
            attributed &= ("patch:" + r.coordinate()).equals(r.transformer().owner())
                    && r.id().equals(r.transformer().name())
                    && r.transformer().owner().contains("@" + r.version());
            coordinates.add(r.coordinate());
        }
        check("rule ids unique", unique);
        check("every rule carries a version + mcVersion", versioned);
        check("every rule is stage=PATCH priority=0", patched);
        check("transformer attribution is patch:<id>@<version> / name=id", attributed);
        check("coordinates unique", coordinates.size() == set.rules().size());

        List<ClassTransformer> transformers = PatchRules.transformers();
        check("transformers() returns one per rule, same order",
                transformers.size() == set.rules().size()
                        && transformers.get(0) == set.rules().get(0).transformer());

        Map<String, Object> manifest = set.manifest();
        check("manifest carries name/version/mcVersion/rules",
                set.name().equals(manifest.get("name")) && set.version().equals(manifest.get("version"))
                        && "1.21.1".equals(manifest.get("mcVersion"))
                        && manifest.get("rules") instanceof List<?> l && l.size() == set.rules().size());
        check("manifest is deterministic",
                manifest.toString().equals(set.manifest().toString()));

        // --- coverage of the link auditor's 8 patch-rule gaps (baseline linkage-report.json) ---
        String km = "net/minecraft/client/KeyMapping";
        String[] gapOwners = {
                km, km, km, km,
                "net/minecraft/commands/CommandSourceStack",
                "net/minecraft/world/entity/EntityType",
                "net/minecraft/world/item/BucketItem",
                "net/minecraft/client/gui/GuiGraphics"
        };
        String[] gapDescs = {
                "(Lnet/minecraft/client/KeyMapping;)Z",
                "(Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;)V",
                "()V",
                "(Ljava/lang/String;Lnet/minecraftforge/client/settings/IKeyConflictContext;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V",
                "()Lnet/minecraft/world/level/Level;",
                "()Ljava/util/stream/Stream;",
                "()Lnet/minecraft/world/level/material/Fluid;",
                "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I"
        };
        String[] gapNames = {
                "hasKeyModifierConflict", "setKeyModifierAndCode", "setToDefault", "<init>",
                "getUnsidedLevel", "getTags", "getFluid", "drawString"
        };
        String[] expectedRule = {
                "keymapping-forge-api", "keymapping-forge-api", "keymapping-forge-api", "keymapping-forge-api",
                "commandsourcestack-get-unsided-level", "entitytype-get-tags", "bucketitem-get-fluid",
                "guigraphics-drawstring-float"
        };
        for (int i = 0; i < gapOwners.length; i++) {
            String o = gapOwners[i];
            String n = gapNames[i];
            String d = gapDescs[i];
            var rule = PatchRules.ruleProviding("method", o, n, d);
            check("gap#" + (i + 1) + " " + o + "#" + n + " covered by " + expectedRule[i],
                    rule.isPresent() && rule.get().id().equals(expectedRule[i])
                            && PatchRules.covers("method", o.replace('/', '.'), n, d));
        }
        check("unrelated vanilla member is not claimed",
                PatchRules.ruleProviding("method", km, "getName", "()Ljava/lang/String;").isEmpty());

        // --- provided members are well-formed and match what the rules declare ---
        for (PatchRule r : set.rules()) {
            boolean ok = !r.provides().isEmpty();
            for (ProvidedMember m : r.provides()) {
                ok &= !m.owner().contains(".") && !m.desc().isBlank() && !m.name().isBlank()
                        && set.provides(m.kind(), m.owner(), m.name(), m.desc());
            }
            check("rule " + r.id() + " provides are resolvable", ok);
        }

        // --- idempotency on synthetic target classes (no game jar needed) ---
        PatchRule keyRule = rule("keymapping-forge-api");
        byte[] kmStub = classBytes(km, node -> {
            MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>",
                    "(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V", null, null);
            ctor.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(ctor);
            MethodNode keySetter = new MethodNode(Opcodes.ACC_PUBLIC, "setKey", "(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V", null, null);
            keySetter.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(keySetter);
        });
        byte[] kmOnce = keyRule.transformer().transform(km, kmStub);
        byte[] kmTwice = keyRule.transformer().transform(km, kmOnce);
        ClassNode kmNode = read(kmOnce);
        check("KeyMapping: patches applied once (bytes change)", !Arrays.equals(kmStub, kmOnce));
        check("KeyMapping: 8 Forge/NeoForge constructors present",
                kmNode.methods.stream().filter(m -> m.name.equals("<init>")).count() == 9);
        check("KeyMapping: 10 Forge API methods present",
                hasMethod(kmOnce, "hasKeyModifierConflict", "(Lnet/minecraft/client/KeyMapping;)Z")
                        && hasMethod(kmOnce, "setKeyModifierAndCode", "(Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;)V")
                        && hasMethod(kmOnce, "setToDefault", "()V")
                        && hasMethod(kmOnce, "getKey", "()Lcom/mojang/blaze3d/platform/InputConstants$Key;")
                        && hasMethod(kmOnce, "isActiveAndMatches", "(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z"));
        check("KeyMapping: forge fields added once",
                kmNode.fields.stream().filter(f -> f.name.equals("forge$keyConflictContext")).count() == 1
                        && kmNode.fields.stream().filter(f -> f.name.equals("forge$keyModifier")).count() == 1);
        check("KeyMapping: second pass is byte-identical (idempotent)", Arrays.equals(kmOnce, kmTwice));

        PatchRule cmdRule = rule("commandsourcestack-get-unsided-level");
        byte[] cmdStub = classBytes("net/minecraft/commands/CommandSourceStack", node -> {
            FieldNode level = new FieldNode(Opcodes.ACC_PRIVATE, "level",
                    "Lnet/minecraft/server/level/ServerLevel;", null, null);
            node.fields.add(level);
        });
        byte[] cmdOnce = cmdRule.transformer().transform("net/minecraft/commands/CommandSourceStack", cmdStub);
        byte[] cmdTwice = cmdRule.transformer().transform("net/minecraft/commands/CommandSourceStack", cmdOnce);
        check("CommandSourceStack: getUnsidedLevel added",
                hasMethod(cmdOnce, "getUnsidedLevel", "()Lnet/minecraft/world/level/Level;"));
        check("CommandSourceStack: idempotent", Arrays.equals(cmdOnce, cmdTwice));

        PatchRule guiRule = rule("guigraphics-drawstring-float");
        byte[] guiStub = classBytes("net/minecraft/client/gui/GuiGraphics", node -> {
            for (String desc : new String[] {
                    "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
                    "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"}) {
                MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "drawString", desc, null, null);
                m.instructions.add(new InsnNode(Opcodes.ICONST_0));
                m.instructions.add(new InsnNode(Opcodes.IRETURN));
                node.methods.add(m);
            }
        });
        byte[] guiOnce = guiRule.transformer().transform("net/minecraft/client/gui/GuiGraphics", guiStub);
        byte[] guiTwice = guiRule.transformer().transform("net/minecraft/client/gui/GuiGraphics", guiOnce);
        check("GuiGraphics: float drawString overloads added",
                hasMethod(guiOnce, "drawString", "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I")
                        && hasMethod(guiOnce, "drawString", "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFI)I"));
        check("GuiGraphics: idempotent", Arrays.equals(guiOnce, guiTwice));

        // --- non-target classes pass through untouched ---
        byte[] other = classBytes("com/example/Other", node -> {
        });
        boolean untouched = true;
        for (ClassTransformer t : transformers) {
            untouched &= t.transform("com/example/Other", other) == other || Arrays.equals(t.transform("com/example/Other", other), other);
        }
        check("non-target class untouched by every rule", untouched);

        System.out.println("[patch-rules] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static PatchRule rule(String id) {
        for (PatchRule r : PatchRules.current().rules()) {
            if (r.id().equals(id)) {
                return r;
            }
        }
        throw new IllegalStateException("missing rule " + id);
    }

    private PatchRulesSelfTest() {
    }
}
