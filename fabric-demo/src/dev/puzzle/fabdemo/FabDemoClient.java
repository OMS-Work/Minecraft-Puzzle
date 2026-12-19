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
package dev.puzzle.fabdemo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class FabDemoClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DemoPayload.TYPE, (payload, context) -> {
            if (payload instanceof DemoPayload demo) {
                System.out.println("[FabDemo] received payload: " + demo.text()
                        + " mainThread=" + Thread.currentThread().getName());
                // Reply C2S so the full C2S -> S2C round trip is exercised over the live connection.
                ClientPlayNetworking.send(new DemoPayload("client-hello"));
            } else {
                System.out.println("[FabDemo] received payload of unexpected type: " + payload.getClass().getName());
            }
        });
        System.out.println("[FabDemo] client receiver registered");
    }
}
