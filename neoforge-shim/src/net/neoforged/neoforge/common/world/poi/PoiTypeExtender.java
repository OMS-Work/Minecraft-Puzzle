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
package net.neoforged.neoforge.common.world.poi;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModLoader;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;

/** Fires {@link ExtendPoiTypesEvent} and merges the requested block states into {@code PoiTypes.TYPE_BY_STATE} and each {@link PoiType}'s mutable matching-state set. */
public final class PoiTypeExtender {

    private static volatile Field typeByStateField;

    private PoiTypeExtender() {
    }

    public static void extendPoiTypes() {
        ModLoader.postEvent(new ExtendPoiTypesEvent(PoiTypeExtender::register));
    }

    @SuppressWarnings("unchecked")
    private static void register(ResourceKey<PoiType> typeKey, Set<BlockState> states) {
        if (typeKey == null || states == null || states.isEmpty()) {
            return;
        }
        try {
            Holder<PoiType> type = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolder(typeKey).orElse(null);
            if (type == null) {
                System.out.println("[Puzzle] ExtendPoiTypesEvent: unknown POI type " + typeKey.location());
                return;
            }
            Field field = typeByStateField;
            if (field == null) {
                field = PoiTypes.class.getDeclaredField("TYPE_BY_STATE");
                field.setAccessible(true);
                typeByStateField = field;
            }
            Map<BlockState, Holder<PoiType>> stateMap = (Map<BlockState, Holder<PoiType>>) field.get(null);
            Set<BlockState> matchingStates = type.value().matchingStates();
            int added = 0;
            for (BlockState state : states) {
                Holder<PoiType> previous = stateMap.get(state);
                if (previous != null && previous != type) {
                    System.out.println("[Puzzle] ExtendPoiTypesEvent: " + state + " already belongs to "
                            + previous.unwrapKey().map(key -> key.location().toString()).orElse("another POI type"));
                    continue;
                }
                stateMap.put(state, type);
                try {
                    matchingStates.add(state);
                    added++;
                } catch (UnsupportedOperationException immutable) {
                    System.out.println("[Puzzle] ExtendPoiTypesEvent: matchingStates for "
                            + typeKey.location() + " is immutable");
                    break;
                }
            }
            if (added > 0) {
                System.out.println("[Puzzle] ExtendPoiTypesEvent: added " + added + " state(s) to "
                        + typeKey.location());
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] ExtendPoiTypesEvent failed for " + typeKey.location() + ": " + failure);
        }
    }
}
