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

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Tier A probe: resource pack / data pack loading plus the Forge config spec wiring.
 *
 * <p>Resource side: the probe bundles a {@code SERVER_DATA} pack entry under the real
 * {@code data/<namespace>/<path>} layout used by Minecraft data packs. After the mod jar is on the
 * loader classpath the entry is read back through the probe's own classloader resource stream
 * (the same path the entry occupies inside the mod jar); the content id and byte length are
 * printed so the conformance harness can assert the pack entry survived packaging. The vanilla
 * {@code ReloadableServerResources} / pack-reload listener bridge is not wired in this lane yet;
 * when it lands this read-back should go through the {@code ResourceManager} after a server reload.</p>
 *
 * <p>Config side: a {@link ForgeConfigSpec} is registered as a {@code COMMON} config. Before
 * {@code FMLCommonSetupEvent} the Forge config registry loads {@code config/probe-resource-common.toml}
 * through NightConfig, corrects/validates it, attaches it to the spec and saves it back to disk;
 * the common-setup listener then reads the live values, performs one in-memory write + save, and
 * re-reads the value to prove the TOML round-trip.</p>
 */
@Mod("probe-resource")
public final class ProbeResource {

    /** Bundled SERVER_DATA pack entry path inside the probe jar (data/<namespace>/<path>). */
    public static final String DATA_PACK_PATH = "data/probe-resource/probe.json";

    private static final Pattern ID_FIELD = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");

    private final ForgeConfigSpec spec;
    private final ForgeConfigSpec.BooleanValue enabled;
    private final ForgeConfigSpec.IntValue ticksPerSecond;

    public ProbeResource() {
        PackType type = PackType.SERVER_DATA;
        ResourceLocation probeLocation = probeLocation();

        // Read the bundled data-pack entry back from the probe jar's data path.
        String bundled = readBundledData();
        String probeId = probeIdFrom(bundled);
        System.out.println("[probe-resource] loaded probe=" + probeId
                + " bytes=" + bundled.length() + " path=" + DATA_PACK_PATH
                + " packType=" + type + " location=" + probeLocation);

        // Register a COMMON config spec; the registry loads the TOML before common setup.
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        this.enabled = builder.comment("Probe resource toggle.").define("enabled", true);
        this.ticksPerSecond = builder.defineInRange("ticksPerSecond", 20, 1, 100);
        this.spec = builder.build();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, this.spec,
                "probe-resource-common.toml");

        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);
        System.out.println("[probe-resource] constructed");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        boolean enabledValue = enabled.getAsBoolean();
        int ticksValue = ticksPerSecond.getAsInt();
        System.out.println("[probe-resource] config enabled=" + enabledValue
                + " ticksPerSecond=" + ticksValue);

        // Round-trip: write a value through the spec, save it to the TOML, then re-read.
        int nextValue = Math.min(100, ticksValue + 1);
        ticksPerSecond.set(nextValue);
        spec.save();
        enabled.clearCache();
        ticksPerSecond.clearCache();
        int rereadValue = ticksPerSecond.getAsInt();
        System.out.println("[probe-resource] config roundtrip ticksPerSecond=" + rereadValue);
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

    /** Extracts the {@code "id"} field from the bundled JSON; {@code MISSING} when absent/unreadable. */
    private static String probeIdFrom(String bundled) {
        if (bundled.isEmpty()) {
            return "MISSING";
        }
        Matcher matcher = ID_FIELD.matcher(bundled);
        return matcher.find() ? matcher.group(1) : "MISSING";
    }

    /** Probe resource location this pack expects to load from its own bundled data. */
    public static ResourceLocation probeLocation() {
        return ResourceLocation.fromNamespaceAndPath("probe-resource", "probe.json");
    }
}
