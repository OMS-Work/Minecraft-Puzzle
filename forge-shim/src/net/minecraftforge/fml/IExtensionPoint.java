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

import java.util.function.BiPredicate;
import java.util.function.Supplier;

/** Extension points a mod can register on its container (e.g. display tests). */
public interface IExtensionPoint<T extends Record> {

    record DisplayTest(Supplier<String> suppliedVersion,
                       BiPredicate<String, Boolean> remoteVersionTest)
            implements IExtensionPoint<DisplayTest> {

        public static final String IGNORESERVERONLY = "OHNOES\uD83D\uDE31";

        public DisplayTest(String version, BiPredicate<String, Boolean> remoteVersionTest) {
            this(() -> version, remoteVersionTest);
        }

        public static final Supplier<DisplayTest> IGNORE_SERVER_VERSION =
                () -> new DisplayTest(() -> IGNORESERVERONLY, (remote, isServer) -> true);
        public static final Supplier<DisplayTest> IGNORE_ALL_VERSION =
                () -> new DisplayTest(() -> IGNORESERVERONLY, (remote, isServer) -> true);
    }
}
