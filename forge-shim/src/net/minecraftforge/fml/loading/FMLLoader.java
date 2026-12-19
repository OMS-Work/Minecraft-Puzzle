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
package net.minecraftforge.fml.loading;

import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;

/** Minimal FMLLoader query surface used by mods for environment checks. */
public class FMLLoader {

    public static Dist getDist() {
        return FMLEnvironment.dist;
    }

    public static boolean isProduction() {
        return false;
    }

    public static boolean isSecureJarEnabled() {
        return true;
    }

    public static Path getGamePath() {
        return FMLPaths.GAMEDIR.get();
    }

    public static String getNaming() {
        return FMLEnvironment.naming;
    }

    public static String getLauncherInfo() {
        return "puzzle";
    }

    public static String launcherHandlerName() {
        return "puzzle";
    }
}
