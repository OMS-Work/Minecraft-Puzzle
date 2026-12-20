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
package dev.puzzle.kernel.spi;

/**
 * How a platform's registry semantics work (forge-block refactor plan §3.5, RegistryService):
 *
 * <ul>
 *   <li>{@link #STAGED} — registrations are collected by {@code DeferredRegister}/{@code RegistryObject}
 *       and flushed in batches by registry events, then frozen (Forge / NeoForge).</li>
 *   <li>{@link #EAGER} — registrations happen immediately inside entrypoints while the registration
 *       window is open (Fabric / native Puzzle format).</li>
 * </ul>
 */
public enum RegistryMode {
    STAGED,
    EAGER
}
