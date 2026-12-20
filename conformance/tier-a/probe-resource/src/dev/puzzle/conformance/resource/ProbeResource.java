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
package dev.puzzle.conformance.resource;

import dev.puzzle.platform.forge.family.config.ConfigSyncMessage;
import dev.puzzle.platform.forge.family.config.ConfigSyncService;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.impl.ForgeConfigRegistry;
import net.minecraftforge.impl.ForgeReloadListeners;

/**
 * Tier A probe: resource pack / data pack loading through the real server {@link ResourceManager}
 * plus the Forge {@code AddReloadListenerEvent} reload listener, and the Forge config spec wiring
 * across COMMON / CLIENT / SERVER types.
 *
 * <p>Resource side: the probe bundles a {@code SERVER_DATA} pack entry under the real
 * {@code data/<namespace>/<path>} layout used by Minecraft data packs. A server reload listener is
 * registered through {@link AddReloadListenerEvent}; on every server resource reload (the initial
 * startup reload included) the entry is located by {@link ResourceLocation} through the attached
 * {@link ResourceManager}, and its namespace / path / byte length are printed so the conformance
 * harness can assert the pack entry survived packaging and was served by the real resource path.
 * When the manager lookup misses, the bundled classloader entry is read as a clearly labelled
 * fallback rather than presented as a ResourceManager hit. A client-side reload listener is also
 * registered through {@link RegisterClientReloadListenersEvent}; it is a no-op on the dedicated
 * server.</p>
 *
 * <p>Config side: three {@link ForgeConfigSpec}s are registered — COMMON, CLIENT and SERVER — each
 * persisted to its own {@code config/probe-resource-<type>.toml}. Before {@code FMLCommonSetupEvent}
 * the Forge config registry loads them through NightConfig, corrects/validates them, attaches them
 * to the spec and saves them back to disk; {@code ModConfigEvent.Loading} / {@code Reloading} are
 * announced per type. On the dedicated server the CLIENT spec is skipped by side isolation; the
 * common-setup listener reads the live values, performs one in-memory write + save on the COMMON
 * spec, and triggers one SERVER config reload to prove the {@code Reloading} callback.</p>
 */
@Mod("probe-resource")
public final class ProbeResource {

    /** Bundled SERVER_DATA pack entry path inside the probe jar (data/<namespace>/<path>). */
    public static final String DATA_PACK_PATH = "data/probe-resource/probe.json";

    /** Probe resource location the data-pack entry is served under after reload. */
    public static final ResourceLocation PROBE_LOCATION =
            ResourceLocation.fromNamespaceAndPath("probe-resource", "probe.json");

    private static final Pattern ID_FIELD = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");

    // COMMON spec.
    private final ForgeConfigSpec commonSpec;
    private final ForgeConfigSpec.BooleanValue commonEnabled;
    private final ForgeConfigSpec.IntValue commonTicks;
    // CLIENT spec (skipped on the dedicated server by side isolation).
    private final ForgeConfigSpec clientSpec;
    private final ForgeConfigSpec.BooleanValue clientOverlay;
    private final ForgeConfigSpec.DoubleValue clientVolume;
    // SERVER spec.
    private final ForgeConfigSpec serverSpec;
    private final ForgeConfigSpec.IntValue serverMaxProbes;
    private final ForgeConfigSpec.BooleanValue serverAnnounce;

    /** Number of server reload callbacks observed so far (evidence the listener fired). */
    private final AtomicInteger reloadCallbacks = new AtomicInteger();

    public ProbeResource() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeConfigSpec.Builder commonBuilder = new ForgeConfigSpec.Builder();
        this.commonEnabled = commonBuilder.comment("Probe common toggle.").define("enabled", true);
        this.commonTicks = commonBuilder.defineInRange("ticksPerSecond", 20, 1, 100);
        this.commonSpec = commonBuilder.build();

        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();
        this.clientOverlay = clientBuilder.define("showOverlay", true);
        this.clientVolume = clientBuilder.defineInRange("clientVolume", 0.5D, 0.0D, 1.0D);
        this.clientSpec = clientBuilder.build();

        ForgeConfigSpec.Builder serverBuilder = new ForgeConfigSpec.Builder();
        this.serverMaxProbes = serverBuilder.defineInRange("maxProbes", 4, 1, 64);
        this.serverAnnounce = serverBuilder.define("announceJoin", true);
        this.serverSpec = serverBuilder.build();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, this.commonSpec,
                "probe-resource-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, this.clientSpec,
                "probe-resource-client.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, this.serverSpec,
                "probe-resource-server.toml");

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::onConfigLoading);
        modBus.addListener(this::onConfigReloading);

        // Server data-pack reload listener: AddReloadListenerEvent → dedicated server ResourceManager.
        modBus.addListener((AddReloadListenerEvent event) ->
                event.addListener(PROBE_LOCATION, (ResourceManagerReloadListener) this::onServerReload));
        // Client resource-pack reload listener: client side only; never fires on the dedicated server.
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((ResourceManagerReloadListener) this::onClientReload));
        // After the dedicated-server resource pipeline completes, install the pending listener onto
        // the live server manager and run its reload callback once (programmatic server reload).
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);

        System.out.println("[probe-resource] constructed");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        System.out.println("[probe-resource] config common enabled=" + commonEnabled.getAsBoolean()
                + " ticksPerSecond=" + commonTicks.getAsInt());
        System.out.println("[probe-resource] config client showOverlay=" + clientOverlay.getAsBoolean()
                + " clientVolume=" + clientVolume.getAsDouble());
        System.out.println("[probe-resource] config server maxProbes=" + serverMaxProbes.getAsInt()
                + " announceJoin=" + serverAnnounce.getAsBoolean());

        // Round-trip: write a value through the COMMON spec, save it to the TOML, then re-read.
        int nextValue = Math.min(100, commonTicks.getAsInt() + 1);
        commonTicks.set(nextValue);
        commonSpec.save();
        commonEnabled.clearCache();
        commonTicks.clearCache();
        System.out.println("[probe-resource] config roundtrip ticksPerSecond=" + commonTicks.getAsInt());

        // Demonstrate a SERVER config reload: re-read the server TOML and announce Reloading.
        boolean reloaded = ForgeConfigRegistry.reloadRegistered("probe-resource", ModConfig.Type.SERVER);
        System.out.println("[probe-resource] config server reloadTriggered=" + reloaded
                + " maxProbes=" + serverMaxProbes.getAsInt());

        // SERVER -> CLIENT config sync: export the active SERVER snapshot and round-trip it through
        // the family config-sync channel; the loopback drain delivers it to the registered applicator,
        // which applies the snapshot to the local spec. Real per-player routing over the live MC
        // connection remains a documented follow-up.
        List<ConfigSyncMessage> syncMessages = ForgeConfigRegistry.exportServerSyncMessages();
        System.out.println("[probe-resource] config sync server->client entries=" + syncMessages.size());
        for (ConfigSyncMessage sync : syncMessages) {
            System.out.println("[probe-resource] config sync entry mod=" + sync.modId() + " type=" + sync.type()
                    + " fileName=" + sync.fileName() + " keys=" + sync.snapshot().keySet());
        }
        ConfigSyncService.broadcastServerSync(syncMessages);
        System.out.println("[probe-resource] config sync applied=" + ConfigSyncService.appliedCount());
    }

    /** Server startup bridge: attach the live server manager and run the pending reload listener. */
    private void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        if (server != null) {
            ForgeReloadListeners.installAndInvokePending(server.getResourceManager());
        }
    }

    /** Server-side reload callback: locate the bundled entry through the real ResourceManager. */
    private void onServerReload(ResourceManager manager) {
        int callbacks = reloadCallbacks.incrementAndGet();
        String loaded = readFromManager(manager, PROBE_LOCATION);
        if (!loaded.isEmpty()) {
            System.out.println("[probe-resource] manager reload #" + callbacks
                    + " probe=" + probeIdFrom(loaded) + " bytes=" + loaded.length()
                    + " path=" + DATA_PACK_PATH + " packType=" + PackType.SERVER_DATA
                    + " location=" + PROBE_LOCATION + " source=ResourceManager");
            return;
        }
        // Manager lookup missed: read the bundled classloader entry as a labelled fallback.
        String bundled = readBundledData();
        System.out.println("[probe-resource] manager reload #" + callbacks
                + " probe=" + probeIdFrom(bundled) + " bytes=" + bundled.length()
                + " path=" + DATA_PACK_PATH + " packType=" + PackType.SERVER_DATA
                + " location=" + PROBE_LOCATION + " source=classloader-fallback");
    }

    /** Client-side reload callback (client runs only; recorded for parity with the server listener). */
    private void onClientReload(ResourceManager manager) {
        String loaded = readFromManager(manager, PROBE_LOCATION);
        System.out.println("[probe-resource] client manager reload probe=" + probeIdFrom(loaded)
                + " bytes=" + loaded.length() + " location=" + PROBE_LOCATION + " source=ResourceManager");
    }

    private void onConfigLoading(ModConfigEvent.Loading event) {
        ModConfig config = event.getConfig();
        System.out.println("[probe-resource] config event=Loading type=" + config.getType()
                + " mod=" + config.getModId() + " file=" + config.getFileName());
    }

    private void onConfigReloading(ModConfigEvent.Reloading event) {
        ModConfig config = event.getConfig();
        System.out.println("[probe-resource] config event=Reloading type=" + config.getType()
                + " mod=" + config.getModId() + " file=" + config.getFileName());
    }

    /** Reads the bundled {@link #DATA_PACK_PATH} entry from the probe jar; empty text when missing. */
    private static String readBundledData() {
        try (InputStream in = ProbeResource.class.getResourceAsStream("/" + DATA_PACK_PATH)) {
            if (in == null) {
                return "";
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString(StandardCharsets.UTF_8);
        } catch (Throwable failure) {
            System.out.println("[probe-resource] read bundled data failed: " + failure);
            return "";
        }
    }

    /** Reads the entry served by the {@link ResourceManager} at {@code location}; empty when absent. */
    private static String readFromManager(ResourceManager manager, ResourceLocation location) {
        if (manager == null) {
            return "";
        }
        try {
            Optional<Resource> resource = manager.getResource(location);
            if (resource.isEmpty()) {
                return "";
            }
            try (InputStream in = resource.get().open()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                return out.toString(StandardCharsets.UTF_8);
            }
        } catch (Throwable failure) {
            System.out.println("[probe-resource] manager read failed: " + failure);
            return "";
        }
    }

    /** Extracts the {@code "id"} field from the bundled JSON; {@code MISSING} when absent/unreadable. */
    private static String probeIdFrom(String bundled) {
        if (bundled.isEmpty()) {
            return "MISSING";
        }
        Matcher matcher = ID_FIELD.matcher(bundled);
        return matcher.find() ? matcher.group(1) : "MISSING";
    }
}
