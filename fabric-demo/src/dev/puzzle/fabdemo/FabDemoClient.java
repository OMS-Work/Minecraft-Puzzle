/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.fabdemo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class FabDemoClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DemoPayload.TYPE, (payload, context) -> {
            if (payload instanceof DemoPayload demo) {
                System.out.println("[FabDemo] received payload: " + demo.text());
            } else {
                System.out.println("[FabDemo] received payload of unexpected type: " + payload.getClass().getName());
            }
        });
        System.out.println("[FabDemo] client receiver registered");
    }
}
