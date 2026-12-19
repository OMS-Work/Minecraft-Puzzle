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
package net.neoforged.neoforge.common.conditions;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** NeoForge data condition. */
public interface ICondition {

    Codec<ICondition> ALWAYS = new ConditionCodec();
    Codec<List<ICondition>> LIST_CODEC = Codec.list(ALWAYS);

    boolean test(IContext context);

    ICondition ALWAYS_TRUE = new ICondition() {
        @Override
        public boolean test(IContext context) {
            return true;
        }
    };

    default MapCodec<ICondition> codec() {
        return MapCodec.unit(ALWAYS_TRUE);
    }

    interface IContext {
        IContext EMPTY = new IContext() {
        };
    }

    /** Decodes NeoForge's typed condition objects; unknown types are rejected instead of passing as true. */
    final class ConditionCodec implements Codec<ICondition> {
        @Override
        public <T> DataResult<Pair<ICondition, T>> decode(DynamicOps<T> ops, T input) {
            return decodeCondition(ops, input).map(condition -> Pair.of(condition, input));
        }

        @Override
        public <T> DataResult<T> encode(ICondition input, DynamicOps<T> ops, T prefix) {
            return DataResult.error(() -> "ICondition encoding is not supported");
        }

        private static <T> DataResult<ICondition> decodeCondition(DynamicOps<T> ops, T input) {
            MapLike<T> map = ops.getMap(input).result().orElse(null);
            if (map == null) {
                return DataResult.error(() -> "NeoForge condition must be a JSON object");
            }
            String rawType = ops.getStringValue(map.get("type")).result().orElse(null);
            if (rawType == null || rawType.isBlank()) {
                return DataResult.error(() -> "NeoForge condition is missing string field 'type'");
            }
            if (rawType.contains(":") && !rawType.startsWith("neoforge:")) {
                return DataResult.error(() -> "Unknown NeoForge condition type: " + rawType);
            }
            final String type = rawType.startsWith("neoforge:") ? rawType.substring("neoforge:".length()) : rawType;
            switch (type) {
                case "true", "always": {
                    return DataResult.success(TrueCondition.INSTANCE);
                }
                case "false": {
                    return DataResult.success(FalseCondition.INSTANCE);
                }
                case "mod_loaded": {
                    String modId = stringField(ops, map, "modid", "modId", "mod_id");
                    if (modId == null || modId.isBlank()) {
                        return DataResult.error(() -> "mod_loaded condition requires 'modid'");
                    }
                    return DataResult.success(new ModLoadedCondition(modId));
                }
                case "item_exists": {
                    String item = stringField(ops, map, "item");
                    ResourceLocation id = item == null ? null : ResourceLocation.tryParse(item);
                    if (id == null) {
                        return DataResult.error(() -> "item_exists condition requires valid 'item' id");
                    }
                    return DataResult.success(new ItemExistsCondition(id));
                }
                case "tag_empty": {
                    String tag = stringField(ops, map, "tag");
                    ResourceLocation id = tag == null ? null : ResourceLocation.tryParse(tag);
                    if (id == null) {
                        return DataResult.error(() -> "tag_empty condition requires valid 'tag' id");
                    }
                    return DataResult.success(new TagEmptyCondition(id));
                }
                case "not": {
                    T raw = map.get("value");
                    if (raw == null) {
                        return DataResult.error(() -> "not condition requires 'value'");
                    }
                    return decodeCondition(ops, raw).map(NotCondition::new);
                }
                case "and", "or": {
                    T raw = map.get("values");
                    if (raw == null) {
                        return DataResult.error(() -> type + " condition requires 'values'");
                    }
                    var stream = ops.getStream(raw).result().orElse(null);
                    if (stream == null) {
                        return DataResult.error(() -> type + " condition 'values' must be an array");
                    }
                    List<ICondition> values = new ArrayList<>();
                    for (T element : stream.toList()) {
                        DataResult<ICondition> parsed = decodeCondition(ops, element);
                        if (parsed.error().isPresent()) {
                            return parsed;
                        }
                        values.add(parsed.result().orElseThrow());
                    }
                    return DataResult.success("and".equals(type)
                            ? new AndCondition(values) : new OrCondition(values));
                }
                default: {
                    return DataResult.error(() -> "Unknown NeoForge condition type: neoforge:" + type);
                }
            }
        }

        private static <T> String stringField(DynamicOps<T> ops, MapLike<T> map, String... names) {
            for (String name : names) {
                T value = map.get(name);
                if (value != null) {
                    String parsed = ops.getStringValue(value).result().orElse(null);
                    if (parsed != null) {
                        return parsed;
                    }
                }
            }
            return null;
        }
    }
}