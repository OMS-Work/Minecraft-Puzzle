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
