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
package dev.puzzle.kernel.patch;

import dev.puzzle.compat.BucketItemFluidCompat;
import dev.puzzle.compat.CommandSourceStackCompat;
import dev.puzzle.compat.EntityTypeGetTagsCompat;
import dev.puzzle.compat.GuiGraphicsDrawStringCompat;
import dev.puzzle.compat.KeyMappingCompat;
import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.transform.PatchTransformer;

import java.util.List;
import java.util.Optional;

/**
 * Declarative registry of patch rules for the current MC line (1.21.1). This is the
 * {@code kernel-patch} side of the forge-block refactor: every entry is a named, versioned rule
 * bound to its transformer and declaring the symbols it injects into vanilla classes.
 *
 * <p>The list is driven by the link auditor's {@code patch-rule} category: a missing vanilla member
 * is either covered by a rule here (reported as {@code patch-rule-covered} with the rule
 * coordinate) or remains an actionable gap.</p>
 */
public final class PatchRules {

    /** Minecraft version line these rule sets target. */
    public static final String MC_VERSION = "1.21.1";
    /** Version of the composed rule set. Bump when a rule's provided members change. */
    public static final String RULESET_VERSION = "1.1.0";

    private static final String KEY_MAPPING = "net/minecraft/client/KeyMapping";
    private static final String INPUT_KEY = "Lcom/mojang/blaze3d/platform/InputConstants$Key;";
    private static final String INPUT_TYPE = "Lcom/mojang/blaze3d/platform/InputConstants$Type;";
    private static final String FORGE_CONFLICT = "Lnet/minecraftforge/client/settings/IKeyConflictContext;";
    private static final String FORGE_MODIFIER = "Lnet/minecraftforge/client/settings/KeyModifier;";
    private static final String NEO_CONFLICT = "Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;";
    private static final String NEO_MODIFIER = "Lnet/neoforged/neoforge/client/settings/KeyModifier;";

    private static volatile PatchRuleSet current;

    private PatchRules() {
    }

    public static PatchRuleSet current() {
        PatchRuleSet set = current;
        if (set == null) {
            synchronized (PatchRules.class) {
                set = current;
                if (set == null) {
                    set = build();
                    current = set;
                }
            }
        }
        return set;
    }

    public static List<ClassTransformer> transformers() {
        return current().transformers();
    }

    public static Optional<PatchRule> ruleProviding(String kind, String owner, String name, String desc) {
        return current().ruleProviding(kind, owner, name, desc);
    }

    public static boolean covers(String kind, String owner, String name, String desc) {
        return current().provides(kind, owner, name, desc);
    }

    private static PatchRule rule(String id, String description, List<ProvidedMember> provides,
                                  java.util.function.Predicate<String> appliesTo,
                                  java.util.function.BiFunction<String, byte[], byte[]> patch) {
        ClassTransformer delegate = new PatchTransformer(id, appliesTo, patch);
        return PatchRule.of(id, RULESET_VERSION, MC_VERSION, description, provides, delegate);
    }

    private static PatchRuleSet build() {
        List<PatchRule> rules = List.of(
                rule("keymapping-forge-api",
                        "Adds Forge/NeoForge KeyMapping constructors and the Forge key-modifier API "
                                + "(hasKeyModifierConflict / setKeyModifierAndCode / setToDefault / ...).",
                        List.of(
                                // Forge context constructors
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + FORGE_CONFLICT + INPUT_TYPE + "ILjava/lang/String;)V"),
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + FORGE_CONFLICT + FORGE_MODIFIER + INPUT_TYPE + "ILjava/lang/String;)V"),
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + FORGE_CONFLICT + FORGE_MODIFIER + INPUT_KEY + "Ljava/lang/String;)V"),
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + FORGE_CONFLICT + INPUT_KEY + "Ljava/lang/String;)V"),
                                // NeoForge context constructors
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + NEO_CONFLICT + INPUT_TYPE + "ILjava/lang/String;)V"),
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + NEO_CONFLICT + NEO_MODIFIER + INPUT_TYPE + "ILjava/lang/String;)V"),
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + NEO_CONFLICT + NEO_MODIFIER + INPUT_KEY + "Ljava/lang/String;)V"),
                                ProvidedMember.constructor(KEY_MAPPING,
                                        "(Ljava/lang/String;" + NEO_CONFLICT + INPUT_KEY + "Ljava/lang/String;)V"),
                                // Forge key-modifier API
                                ProvidedMember.method(KEY_MAPPING, "getKey", "()" + INPUT_KEY),
                                ProvidedMember.method(KEY_MAPPING, "setKeyConflictContext",
                                        "(" + FORGE_CONFLICT + ")V"),
                                ProvidedMember.method(KEY_MAPPING, "getKeyConflictContext", "()" + FORGE_CONFLICT),
                                ProvidedMember.method(KEY_MAPPING, "getKeyModifier", "()" + FORGE_MODIFIER),
                                ProvidedMember.method(KEY_MAPPING, "getDefaultKeyModifier", "()" + FORGE_MODIFIER),
                                ProvidedMember.method(KEY_MAPPING, "setKeyModifierAndCode",
                                        "(" + FORGE_MODIFIER + INPUT_KEY + ")V"),
                                ProvidedMember.method(KEY_MAPPING, "setToDefault", "()V"),
                                ProvidedMember.method(KEY_MAPPING, "hasKeyModifierConflict",
                                        "(Lnet/minecraft/client/KeyMapping;)Z"),
                                ProvidedMember.method(KEY_MAPPING, "isConflictContextAndModifierActive", "()Z"),
                                ProvidedMember.method(KEY_MAPPING, "isActiveAndMatches", "(" + INPUT_KEY + ")Z")),
                        KeyMappingCompat::appliesTo, KeyMappingCompat::patch),

                rule("bucketitem-get-fluid",
                        "Restores Forge's BucketItem.getFluid() (reads the private content field).",
                        List.of(ProvidedMember.method("net/minecraft/world/item/BucketItem", "getFluid",
                                "()Lnet/minecraft/world/level/material/Fluid;")),
                        BucketItemFluidCompat::appliesTo, BucketItemFluidCompat::patch),

                rule("entitytype-get-tags",
                        "Restores Forge's EntityType.getTags() delegating to the built-in registry holder.",
                        List.of(ProvidedMember.method("net/minecraft/world/entity/EntityType", "getTags",
                                "()Ljava/util/stream/Stream;")),
                        EntityTypeGetTagsCompat::appliesTo, EntityTypeGetTagsCompat::patch),

                rule("commandsourcestack-get-unsided-level",
                        "Adds Forge's CommandSourceStack.getUnsidedLevel() returning the server level as Level.",
                        List.of(ProvidedMember.method("net/minecraft/commands/CommandSourceStack", "getUnsidedLevel",
                                "()Lnet/minecraft/world/level/Level;")),
                        CommandSourceStackCompat::appliesTo, CommandSourceStackCompat::patch),

                rule("guigraphics-drawstring-float",
                        "Adds Forge's float-coordinate GuiGraphics.drawString overloads "
                                + "(rounds coordinates and delegates to the int overload).",
                        List.of(
                                ProvidedMember.method("net/minecraft/client/gui/GuiGraphics", "drawString",
                                        "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I"),
                                ProvidedMember.method("net/minecraft/client/gui/GuiGraphics", "drawString",
                                        "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFI)I")),
                        GuiGraphicsDrawStringCompat::appliesTo, GuiGraphicsDrawStringCompat::patch)
        );
        return new PatchRuleSet("puzzle-forge-core", RULESET_VERSION, MC_VERSION, rules);
    }
}
