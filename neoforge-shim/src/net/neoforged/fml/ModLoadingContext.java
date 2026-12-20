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
package net.neoforged.fml;

/** Minimal ModLoadingContext used by mods for container lookups. */
public final class ModLoadingContext {

    private static final ModLoadingContext INSTANCE = new ModLoadingContext();
    private static net.neoforged.fml.ModContainer active;

    public static ModLoadingContext get() {
        return INSTANCE;
    }

    public static void setActiveContainer(net.neoforged.fml.ModContainer container) {
        active = container;
    }

    public String getActiveNamespace() {
        return active != null && active.getModId() != null ? active.getModId() : "minecraft";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void registerExtensionPoint(Class<T> type, java.util.function.Supplier<? extends T> supplier) {
        if (active != null && type != null && supplier != null) {
            active.registerExtensionPoint((Class) type, (java.util.function.Supplier) supplier);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> java.util.Optional<T> getCustomExtension(Class<T> type) {
        return active != null ? active.getCustomExtension(type) : java.util.Optional.empty();
    }

    public net.neoforged.fml.ModContainer getActiveContainer() {
        return active != null ? active : new net.neoforged.fml.ModContainer("puzzle");
    }
}
