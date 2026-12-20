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
 *
 * Self-test for P4 stage G (Forge family config specs, ADR-0009 §2.2 遗留 2):
 *   A. ForgeConfigSpec build / register / load: defaults correct and read back, TOML saved on disk.
 *   B. Side isolation: on the dedicated server the CLIENT spec is skipped; COMMON + SERVER load.
 *   C. Reload path: reloadRegistered() re-reads an active SERVER config and reports a skipped
 *      CLIENT config as not reloadable; round-trip write/save/clear-cache/read-back survives.
 *   D. ModConfigEvent.Loading / Reloading surface: getConfig() exposes type / modId / fileName.
 *   E. ModConfig.Type extension names map to the real Forge TOML file suffixes.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java
 */
import dev.puzzle.platform.forge.family.config.ConfigSyncMessage;
import dev.puzzle.platform.forge.family.config.ConfigSyncService;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.impl.ForgeConfigRegistry;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class PlatformForgeFamilyConfigSelfTest {

    private static final String MOD_ID = "selftest-config";

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("[platform-forge-family-config] P4 stage G self-test");

        Path gameDir = Files.createTempDirectory("puzzle-config-selftest");
        System.setProperty("puzzle.gameDir", gameDir.toString());
        System.setProperty("puzzle.side", "server");

        ForgeConfigSpec commonSpec = buildCommonSpec();
        ForgeConfigSpec.BooleanValue commonEnabled = commonSpec.values().stream()
                .filter(v -> v.getPath().contains("enabled"))
                .map(v -> (ForgeConfigSpec.BooleanValue) v)
                .findFirst().orElseThrow();
        ForgeConfigSpec.IntValue commonTicks = commonSpec.values().stream()
                .filter(v -> v.getPath().contains("ticksPerSecond"))
                .map(v -> (ForgeConfigSpec.IntValue) v)
                .findFirst().orElseThrow();

        ForgeConfigSpec clientSpec = buildClientSpec();
        ForgeConfigSpec.DoubleValue clientVolume = clientSpec.values().stream()
                .filter(v -> v.getPath().contains("clientVolume"))
                .map(v -> (ForgeConfigSpec.DoubleValue) v)
                .findFirst().orElseThrow();

        ForgeConfigSpec serverSpec = buildServerSpec();
        ForgeConfigSpec.IntValue serverMax = serverSpec.values().stream()
                .filter(v -> v.getPath().contains("maxProbes"))
                .map(v -> (ForgeConfigSpec.IntValue) v)
                .findFirst().orElseThrow();

        ForgeConfigRegistry.register(MOD_ID, ModConfig.Type.COMMON, commonSpec, "selftest-common.toml");
        ForgeConfigRegistry.register(MOD_ID, ModConfig.Type.CLIENT, clientSpec, "selftest-client.toml");
        ForgeConfigRegistry.register(MOD_ID, ModConfig.Type.SERVER, serverSpec, "selftest-server.toml");
        ForgeConfigRegistry.loadAll();

        verifyLoadedSpecs(commonEnabled, commonTicks, clientVolume, serverMax, gameDir);
        verifySideIsolationAndReload(serverMax, serverSpec);
        verifyConfigSync(serverMax);
        verifyConfigEventSurface();
        verifyTypeExtensions();

        System.out.println("[platform-forge-family-config] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static ForgeConfigSpec buildCommonSpec() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Selftest common toggle.").define("enabled", true);
        builder.defineInRange("ticksPerSecond", 20, 1, 100);
        return builder.build();
    }

    private static ForgeConfigSpec buildClientSpec() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.define("showOverlay", true);
        builder.defineInRange("clientVolume", 0.5D, 0.0D, 1.0D);
        return builder.build();
    }

    private static ForgeConfigSpec buildServerSpec() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.defineInRange("maxProbes", 4, 1, 64);
        builder.define("announceJoin", true);
        return builder.build();
    }

    private static void verifyLoadedSpecs(ForgeConfigSpec.BooleanValue commonEnabled,
            ForgeConfigSpec.IntValue commonTicks, ForgeConfigSpec.DoubleValue clientVolume,
            ForgeConfigSpec.IntValue serverMax, Path gameDir) {
        List<String> loaded = ForgeConfigRegistry.loadedConfigs(MOD_ID);
        check("loaded COMMON spec", loaded.contains("COMMON:selftest-common.toml"));
        check("loaded SERVER spec", loaded.contains("SERVER:selftest-server.toml"));
        check("CLIENT spec skipped on dedicated server", !loaded.contains("CLIENT:selftest-client.toml"));

        check("common default enabled=true", commonEnabled.getAsBoolean());
        check("common default ticksPerSecond=20", commonTicks.getAsInt() == 20);
        check("server default maxProbes=4", serverMax.getAsInt() == 4);
        // The CLIENT spec is skipped on the server side; its values fall back to declared defaults.
        check("client skipped value falls back to default volume", clientVolume.getAsDouble() == 0.5D);

        Path serverToml = gameDir.resolve("config").resolve("selftest-server.toml");
        check("server TOML persisted on disk", Files.isRegularFile(serverToml));
        Path commonToml = gameDir.resolve("config").resolve("selftest-common.toml");
        check("common TOML persisted on disk", Files.isRegularFile(commonToml));
    }

    private static void verifySideIsolationAndReload(ForgeConfigSpec.IntValue serverMax,
            ForgeConfigSpec serverSpec) {
        check("reload active SERVER config", ForgeConfigRegistry.reloadRegistered(MOD_ID, ModConfig.Type.SERVER));
        check("reload skipped CLIENT config reports not reloadable",
                !ForgeConfigRegistry.reloadRegistered(MOD_ID, ModConfig.Type.CLIENT));

        // Round-trip: write through the spec, save, clear cache, re-read from the persisted TOML.
        serverMax.set(7);
        serverSpec.save();
        serverMax.clearCache();
        check("round-trip maxProbes=7 after save/read-back", serverMax.getAsInt() == 7);

        // A second reload must keep the persisted value.
        check("second SERVER reload keeps persisted value",
                ForgeConfigRegistry.reloadRegistered(MOD_ID, ModConfig.Type.SERVER)
                        && serverMax.getAsInt() == 7);
    }

    private static void verifyConfigEventSurface() {
        ModConfig config = new ModConfig(ModConfig.Type.SERVER, MOD_ID, "selftest-server.toml");
        ModConfigEvent.Loading loading = new ModConfigEvent.Loading(config);
        ModConfigEvent.Reloading reloading = new ModConfigEvent.Reloading(config);

        check("Loading exposes its ModConfig", loading.getConfig() == config);
        check("Reloading exposes its ModConfig", reloading.getConfig() == config);
        check("event config type=SERVER", loading.getConfig().getType() == ModConfig.Type.SERVER);
        check("event config modId", MOD_ID.equals(loading.getConfig().getModId()));
        check("event config fileName", "selftest-server.toml".equals(loading.getConfig().getFileName()));
    }

    private static void verifyConfigSync(ForgeConfigSpec.IntValue serverMax) {
        // Server side exports its active SERVER snapshot. The prior section persisted maxProbes=7.
        List<ConfigSyncMessage> messages = ForgeConfigRegistry.exportServerSyncMessages();
        check("sync exports one active SERVER config", messages.size() == 1);
        ConfigSyncMessage message = messages.get(0);
        check("sync message modId", MOD_ID.equals(message.modId()));
        check("sync message type=SERVER", "SERVER".equals(message.type()));
        check("sync message fileName", "selftest-server.toml".equals(message.fileName()));
        check("sync snapshot carries maxProbes=7", "7".equals(message.snapshot().get("maxProbes")));
        check("sync snapshot carries announceJoin=true",
                "true".equals(message.snapshot().get("announceJoin")));

        // Broadcast over the family S2C channel: the loopback drain delivers to the registered
        // applicator, which applies the snapshot to the local spec.
        int sentBefore = ConfigSyncService.sentCount();
        int appliedBefore = ConfigSyncService.appliedCount();
        ConfigSyncService.broadcastServerSync(messages);
        check("sync message sent over channel", ConfigSyncService.sentCount() == sentBefore + 1);
        check("sync message applied via applicator",
                ConfigSyncService.appliedCount() == appliedBefore + 1);
        check("applied snapshot keeps maxProbes=7", serverMax.getAsInt() == 7);

        // A second application announces the Reloading branch rather than Loading.
        boolean second = ForgeConfigRegistry.applySyncMessage(message);
        check("re-applying a synced snapshot succeeds", second);

        // An unknown mod/type/file is a no-op apply.
        ConfigSyncMessage unknown = new ConfigSyncMessage("missing-mod", "SERVER", "nope.toml",
                ConfigSyncMessage.newSnapshot());
        check("unknown sync message is a no-op", !ForgeConfigRegistry.applySyncMessage(unknown));
    }

    private static void verifyTypeExtensions() {
        check("COMMON extension=common", "common".equals(ModConfig.Type.COMMON.extension()));
        check("CLIENT extension=client", "client".equals(ModConfig.Type.CLIENT.extension()));
        check("SERVER extension=server", "server".equals(ModConfig.Type.SERVER.extension()));
        check("STARTUP extension=startup", "startup".equals(ModConfig.Type.STARTUP.extension()));
    }
}
