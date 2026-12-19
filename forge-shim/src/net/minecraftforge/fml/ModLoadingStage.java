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
package net.minecraftforge.fml;

/**
 * Loading stage of a Forge mod container (mirrors {@code net.minecraftforge.fml.ModLoadingStage}
 * from fmlcore-1.21.1-52.1.21.jar).
 *
 * <p>The Puzzle shim drives a single-threaded loader, so the stage transitions are not actually
 * tracked step by step; {@link ModContainer#getCurrentState()} exposes a best-effort stage. The
 * deferred-work-queue wiring and per-stage parallel dispatch of real Forge are not modelled here.</p>
 */
public enum ModLoadingStage {
    ERROR,
    VALIDATE,
    CONSTRUCT,
    COMMON_SETUP,
    SIDED_SETUP,
    ENQUEUE_IMC,
    PROCESS_IMC,
    COMPLETE,
    DONE
}
