package me.mrhikmen.colorlight.client;

import me.mrhikmen.colorlight.client.compat.lambdynlights.ColorLightEntityLightTicker;
import me.mrhikmen.colorlight.client.compat.lambdynlights.ColorLightLambDynLightsCompat;
import me.mrhikmen.colorlight.client.config.ColorLightConfig;
import me.mrhikmen.colorlight.client.config.Translatable;
import me.mrhikmen.colorlight.client.core.light.registry.ColorLightBlockRegistry;
import me.mrhikmen.colorlight.client.core.light.scan.ColorLightChunkScanner;
import me.mrhikmen.colorlight.client.core.light.runtime.ColorLightDaylightRefresher;
import me.mrhikmen.colorlight.client.core.light.runtime.ColorLightDirtyFlusher;
import me.mrhikmen.colorlight.client.core.light.engine.ColorLightEngineHolder;
import me.mrhikmen.colorlight.client.core.resourcepack.script.DataRuntime;
import me.mrhikmen.colorlight.client.core.light.command.ColorLightCommand;
//import me.mrhikmen.colorlight.client.core.render.ModelPlugin;
import me.mrhikmen.colorlight.client.core.render.gpu.ColorLightGpu;
import me.mrhikmen.colorlight.client.compat.lod.LodLightHub;
import me.mrhikmen.colorlight.client.compat.lod.voxy.LodLight;
import me.mrhikmen.colorlight.client.compat.lod.dh.DhLodLight;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
//import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ColorLightClient implements ClientModInitializer {

    public static String ModID = "ColorLight";

    public static final Logger LOGGER = LoggerFactory.getLogger(ModID);

    public static ColorLightConfig config = new ColorLightConfig();

    @Override
    public void onInitializeClient() {
        // The propagation methods themselves come from JSON files in resource packs (assets/colorlight/propagation).
        // Until the first resource reload has run them, the two Java fallbacks keep "grid" and "smooth" resolvable.
        DataRuntime.registerFallbacks();

        config.load();

        ColorLightEngineHolder.configure(config.lightRangeBlocks, config.PROPAGATION_MODE, config.DYNAMIC_PROPAGATION);

        ColorLightBlockRegistry.load(config);
        ColorLightDaylightRefresher.register();
        ColorLightDirtyFlusher.register();

        ClientTickEvents.END_CLIENT_TICK.register(ColorLightGpu::tick);
        ClientTickEvents.END_CLIENT_TICK.register(LodLightHub::tick); // before the mods below: they use its store
        ClientTickEvents.END_CLIENT_TICK.register(LodLight::tick);
        ClientTickEvents.END_CLIENT_TICK.register(DhLodLight::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            ColorLightGpu.shutdown();
            LodLight.shutdown();
            DhLodLight.shutdown();
            LodLightHub.shutdown();
        });

//        ModelLoadingPlugin.register(new ModelPlugin());

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ColorLightEngineHolder.set(client.level));
        // Block tags (used by colorlight.tag / "#minecraft:candles" in block scripts) only exist once the server has
        // sent them, which is after the resource reload - so rebuild the block rules when they arrive.
        CommonLifecycleEvents.TAGS_LOADED.register((registries, isClient) -> {
            if (isClient)
                ColorLightBlockRegistry.load(config);
        });

        //When moving to another dimension, new lighting is created.
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, sender) -> {
            ColorLightEngineHolder.set(null); //clearing memory
            ColorLightEngineHolder.set(client.level); //construction of new lighting
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ColorLightEngineHolder.set(null));

        ClientTickEvents.END_CLIENT_TICK.register(client -> ColorLightEngineHolder.tick());

        ColorLightChunkScanner.register();
        ColorLightCommand.register();

        if (ColorLightLambDynLightsCompat.isPresent()) {
            ColorLightEntityLightTicker.register();
            ClientTickEvents.END_CLIENT_TICK.register(client -> ColorLightLambDynLightsCompat.tick());
            ColorLightClient.LOGGER.info("[ColorLight] LambDynamicLights initialized");
        }

        if (FabricLoader.getInstance().isModLoaded("create")) {
            ClientTickEvents.END_CLIENT_TICK.register(me.mrhikmen.colorlight.client.compat.create.CreateContraptionLightLinker::tick);
            ColorLightClient.LOGGER.info("[ColorLight] Create contraption light initialized");
        }

        ColorLightClient.LOGGER.info("[ColorLight] Mod initialized");

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new ReloadListener());

        FabricLoader.getInstance().getModContainer("colorlight").ifPresent(container ->
                ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath("colorlight", "configured_lighting"), container, Translatable.RP, PackActivationType.NORMAL));
    }
}