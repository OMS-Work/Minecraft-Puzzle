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
package dev.puzzle.conformance.linkage;

import java.util.Collection;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * References the Forge patch members that are injected onto vanilla classes at load time.
 *
 * <p>The signatures below match the members injected by {@code dev.puzzle.kernel.patch.PatchRules}
 * (rules {@code keymapping-forge-api}, {@code bucketitem-get-fluid}, {@code entitytype-get-tags},
 * {@code commandsourcestack-get-unsided-level}, {@code guigraphics-drawstring-float}). The conformance
 * harness compiles this probe against an offline-patched game jar so the linkage contract can be
 * checked at build time; full runtime verification still requires the complete loader environment.
 * The build driver records unresolved symbols in build-status.json / report.json; this file exists
 * to pin the exact linkage contract the loader must satisfy.</p>
 */
final class PatchedVanillaProbes {

    private PatchedVanillaProbes() {
    }

    /** Forge 52.x: modifier conflict helper + modifier/code setter + default reset. */
    static boolean probeKeyMapping(KeyMapping mapping) {
        mapping.setKeyModifierAndCode(null, mapping.getKey());
        mapping.setToDefault();
        return mapping.hasKeyModifierConflict(mapping);
    }

    /** Forge 52.x: command source exposes its unsided level. */
    static Level probeCommandSource(CommandSourceStack stack) {
        return stack.getUnsidedLevel();
    }

    /** Forge 52.x: entity type exposes its bound tag keys. */
    @SuppressWarnings("unchecked")
    static Collection<TagKey<EntityType<?>>> probeEntityType(EntityType<?> type) {
        return (List<TagKey<EntityType<?>>>) (List<?>) type.getTags().toList();
    }

    /** Forge 52.x: bucket item exposes the fluid it carries. */
    static Fluid probeBucket(BucketItem bucket) {
        return bucket.getFluid();
    }
}
