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
package net.neoforged.neoforge.event.level;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;
import net.neoforged.bus.api.Event;

/** Lets mods add custom spawners to a server level. */
public class ModifyCustomSpawnersEvent extends Event {

    private final ServerLevel serverLevel;
    private final List<CustomSpawner> customSpawners;

    public ModifyCustomSpawnersEvent(ServerLevel serverLevel, List<CustomSpawner> customSpawners) {
        this.serverLevel = serverLevel;
        this.customSpawners = customSpawners;
    }

    public ServerLevel getLevel() {
        return serverLevel;
    }

    public List<CustomSpawner> getCustomSpawners() {
        return customSpawners;
    }

    public void addCustomSpawner(CustomSpawner spawner) {
        customSpawners.add(spawner);
    }
}
