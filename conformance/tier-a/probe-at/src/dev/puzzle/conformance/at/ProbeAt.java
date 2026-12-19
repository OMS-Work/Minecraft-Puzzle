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
package dev.puzzle.conformance.at;

import java.lang.reflect.Field;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: Access Transformer relaxed private members.
 *
 * <p>Real Forge/NeoForge AT widens selected private fields/methods to public at load time so mod
 * code can touch them directly. In this lane the AT table is {@code neoforge.accesstransformer.cfg}
 * under {@code src/main/resources}. Until the AT bridge rewrites access flags on the loaded
 * classes, this skeleton reads the widened member reflectively; the direct-access form the loader
 * must ultimately support is recorded in probe.json.</p>
 */
@Mod("probe-at")
public final class ProbeAt {

    public ProbeAt() {
        System.out.println("[probe-at] constructed");
    }

    /**
     * Reflectively read a private field that an AT entry is expected to widen.
     *
     * @param target    vanilla object instance
     * @param fieldName AT-widened field name
     */
    public static Object readWidenedField(Object target, String fieldName) throws ReflectiveOperationException {
        Class<?> clazz = target.getClass();
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    /** Example probe: read the private factory field of an entity type's Holder reference. */
    public static Object probeEntityTypeFactory(EntityType<?> type) throws ReflectiveOperationException {
        return readWidenedField(type, "factory");
    }
}
