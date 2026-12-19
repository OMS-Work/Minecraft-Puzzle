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
package dev.puzzle.kernel.patch.eventbridge;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.patch.PatchRule;
import dev.puzzle.kernel.patch.PatchRuleSet;
import dev.puzzle.kernel.patch.PatchRules;
import dev.puzzle.kernel.transform.PatchTransformer;

import java.util.ArrayList;
import java.util.List;

/**
 * Declarative registry of event-bridge rules (LONGTAIL_PLAN §2.3). Each rule wires one vanilla
 * injection point to one static bridge method; a new event family adds one rule here plus one
 * conformance probe, no hand-written compat class.
 *
 * <p>Rules are wrapped in {@link PatchRule}s so they share the existing {@link PatchRuleSet}
 * attribution pipeline ({@code patch:<id>@<version>}), coverage queries, and manifest reports.
 * These rules do not synthesize members, so their {@code provides} lists are empty; the covered
 * symbols are the bridge methods the rules call into.</p>
 */
public final class EventBridgeRules {

    /** Version line these rules target (shared with {@link PatchRules}). */
    public static final String MC_VERSION = PatchRules.MC_VERSION;
    /** Bump when a rule's injection point, argument mapping, or cancel action changes. */
    public static final String RULESET_VERSION = "1.0.0";

    private static final String FORGE_EVENTS = "net/minecraftforge/impl/ForgeEvents";
    private static final String FORGE_CLIENT_EVENTS = "net/minecraftforge/impl/ForgeClientEvents";
    private static final String RESULT = "net/minecraft/world/InteractionResult";
    private static final String RESULT_DESC = "Lnet/minecraft/world/InteractionResult;";

    private static volatile PatchRuleSet current;
    private static volatile List<EventBridgeRule> rules;

    private EventBridgeRules() {
    }

    public static PatchRuleSet current() {
        PatchRuleSet set = current;
        if (set == null) {
            synchronized (EventBridgeRules.class) {
                set = current;
                if (set == null) {
                    set = build();
                    current = set;
                }
            }
        }
        return set;
    }

    public static List<EventBridgeRule> rules() {
        if (rules == null) {
            current();
        }
        return rules;
    }

    public static List<ClassTransformer> transformers() {
        return current().transformers();
    }

    private static PatchRuleSet build() {
        List<EventBridgeRule> bridgeRules = List.of(
                // Forge PlayerXpEvent.PickupXp — non-cancellable HEAD post.
                EventBridgeRule.post("forge-xp-pickup", RULESET_VERSION, MC_VERSION,
                        "Posts Forge PlayerXpEvent.PickupXp from ExperienceOrb#playerTouch.",
                        List.of("net.minecraft.world.entity.ExperienceOrb"),
                        "playerTouch", "(Lnet/minecraft/world/entity/player/Player;)V",
                        FORGE_EVENTS, "playerPickupXp",
                        "(Lnet/minecraft/world/entity/ExperienceOrb;"
                                + "Lnet/minecraft/world/entity/player/Player;)V",
                        List.of(ArgMapping.thisRef(), ArgMapping.arg(0))),

                // Forge PlayerInteractEvent.RightClickEmpty — non-cancellable HEAD post.
                EventBridgeRule.post("forge-right-click-empty", RULESET_VERSION, MC_VERSION,
                        "Posts Forge PlayerInteractEvent.RightClickEmpty from Minecraft#startUseItem.",
                        List.of("net.minecraft.client.Minecraft"),
                        "startUseItem", "()V",
                        FORGE_CLIENT_EVENTS, "rightClickEmpty",
                        "(Lnet/minecraft/client/Minecraft;)V",
                        List.of(ArgMapping.thisRef())),

                // Forge PlayerInteractEvent.LeftClickBlock — cancelable, cancel aborts the mining action.
                EventBridgeRule.cancelable("forge-left-click-block", RULESET_VERSION, MC_VERSION,
                        "Posts Forge PlayerInteractEvent.LeftClickBlock from ServerPlayerGameMode#handleBlockBreakAction;",
                        List.of("net.minecraft.server.level.ServerPlayerGameMode"),
                        "handleBlockBreakAction",
                        "(Lnet/minecraft/core/BlockPos;"
                                + "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;"
                                + "Lnet/minecraft/core/Direction;II)V",
                        FORGE_EVENTS, "leftClickBlock",
                        "(Lnet/minecraft/server/level/ServerPlayerGameMode;"
                                + "Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;"
                                + "Lnet/minecraft/core/Direction;"
                                + "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;)Z",
                        List.of(ArgMapping.thisRef(),
                                ArgMapping.field("player", "Lnet/minecraft/server/level/ServerPlayer;"),
                                ArgMapping.arg(0), ArgMapping.arg(2), ArgMapping.arg(1)),
                        CancelAction.returnVoid()),

                // Forge PlayerInteractEvent.EntityInteract — cancelable, cancel returns FAIL.
                EventBridgeRule.cancelable("forge-entity-interact", RULESET_VERSION, MC_VERSION,
                        "Posts Forge PlayerInteractEvent.EntityInteract from Player#interactOn.",
                        List.of("net.minecraft.world.entity.player.Player"),
                        "interactOn",
                        "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;)"
                                + "Lnet/minecraft/world/InteractionResult;",
                        FORGE_EVENTS, "entityInteract",
                        "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;"
                                + "Lnet/minecraft/world/InteractionHand;)Z",
                        List.of(ArgMapping.thisRef(), ArgMapping.arg(0), ArgMapping.arg(1)),
                        CancelAction.returnStaticField(RESULT, "FAIL", RESULT_DESC)),

                // Forge PlayerInteractEvent.EntityInteractSpecific — cancelable, cancel returns FAIL.
                EventBridgeRule.cancelable("forge-entity-interact-specific", RULESET_VERSION, MC_VERSION,
                        "Posts Forge PlayerInteractEvent.EntityInteractSpecific from Entity#/ArmorStand#interactAt.",
                        List.of("net.minecraft.world.entity.Entity",
                                "net.minecraft.world.entity.decoration.ArmorStand"),
                        "interactAt",
                        "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/Vec3;"
                                + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
                        FORGE_EVENTS, "entityInteractSpecific",
                        "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/player/Player;"
                                + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/InteractionHand;)Z",
                        List.of(ArgMapping.thisRef(), ArgMapping.arg(0), ArgMapping.arg(1), ArgMapping.arg(2)),
                        CancelAction.returnStaticField(RESULT, "FAIL", RESULT_DESC))
        );

        List<PatchRule> wrapped = new ArrayList<>(bridgeRules.size());
        for (EventBridgeRule rule : bridgeRules) {
            EventBridgeEngine engine = new EventBridgeEngine(rule);
            ClassTransformer delegate = new PatchTransformer(rule.id(), engine::appliesTo, engine::transform);
            wrapped.add(PatchRule.of(rule.id(), rule.version(), rule.mcVersion(),
                    rule.description(), List.of(), delegate));
        }
        rules = List.copyOf(bridgeRules);
        return new PatchRuleSet("puzzle-event-bridge", RULESET_VERSION, MC_VERSION, wrapped);
    }
}
