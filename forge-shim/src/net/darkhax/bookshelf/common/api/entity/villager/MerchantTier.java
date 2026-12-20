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
package net.darkhax.bookshelf.common.api.entity.villager;

/**
 * Puzzle fallback for the Bookshelf {@code MerchantTier} villager rank enum.
 */
public enum MerchantTier {
    NOVICE(0),
    APPRENTICE(10),
    JOURNEYMAN(20),
    EXPERT(30),
    MASTER(40);

    private final int requiredExp;

    MerchantTier(int requiredExp) {
        this.requiredExp = requiredExp;
    }

    public int getRequiredExp() {
        return this.requiredExp;
    }
}
