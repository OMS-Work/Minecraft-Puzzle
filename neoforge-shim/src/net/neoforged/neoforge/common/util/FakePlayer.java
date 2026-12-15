/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Lightweight fake player used by automation mods. */
public class FakePlayer extends ServerPlayer {

    public FakePlayer(ServerLevel level, GameProfile profile) {
        super(level.getServer(), level, profile, ClientInformation.createDefault());
    }

    public static FakePlayer get(ServerLevel level) {
        return get(level, new GameProfile(UUID.randomUUID(), "FakePlayer"));
    }

    public static FakePlayer get(ServerLevel level, GameProfile profile) {
        return new FakePlayer(level, profile);
    }
}
