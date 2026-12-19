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
