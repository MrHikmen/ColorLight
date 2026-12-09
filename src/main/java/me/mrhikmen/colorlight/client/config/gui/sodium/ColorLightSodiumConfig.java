package me.mrhikmen.colorlight.client.config.gui.sodium;

import me.mrhikmen.colorlight.client.ColorLightClient;
import me.mrhikmen.colorlight.client.compat.lambdynlights.ColorLightLambDynLightsCompat;
import me.mrhikmen.colorlight.client.compat.lod.voxy.ColorLightVoxyCompat;
import me.mrhikmen.colorlight.client.compat.lod.dh.ColorLightDistantHorizonsCompat;
import me.mrhikmen.colorlight.client.config.BlockSettings;
import me.mrhikmen.colorlight.client.config.ColorLightConfig;
import me.mrhikmen.colorlight.client.config.Translatable;
import me.mrhikmen.colorlight.client.config.gui.screen.ColorLightBlockConfigScreen;
import me.mrhikmen.colorlight.client.config.gui.screen.PropagationPickerScreen;
import me.mrhikmen.colorlight.client.core.light.LightTuning;
import me.mrhikmen.colorlight.client.core.light.propagation.PropagationMethodRegistry;
import me.mrhikmen.colorlight.client.ColorLightApply;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPointForge;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionPageBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@ConfigEntryPointForge("colorlight")
public class ColorLightSodiumConfig implements ConfigEntryPoint {

    private final ColorLightConfig config = ColorLightClient.config;

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        config.load();
        boolean ldl = ColorLightLambDynLightsCompat.isPresent();
        boolean voxy = ColorLightVoxyCompat.isPresent();
        boolean distantHorizons = ColorLightDistantHorizonsCompat.isPresent();
        boolean create = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("create");
        boolean illuminated = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("illuminated");
        var modOptions = builder.registerOwnModOptions()
                .setNonTintedIcon(Identifier.parse("colorlight:icon.png"))
                .setColorTheme(builder.createColorTheme().setBaseThemeRGB(0x73efff));

        modOptions.addPage(this.GeneralPage(builder));
        modOptions.addPage(this.BlockPage(builder));
        if (ldl || voxy || distantHorizons || create) {
            modOptions.addPage(this.CompatibilityPage(builder, ldl, voxy, distantHorizons, create, illuminated));
        }
        modOptions.addPage(this.DebugPage(builder));
    }
    private OptionPageBuilder GeneralPage(ConfigBuilder builder) {
        OptionPageBuilder page = builder.createOptionPage().setName(Translatable.GENERAL)
                .addOptionGroup(builder.createOptionGroup()
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:enable"))
                                .setName(Translatable.ENABLE)
                                .setTooltip(Translatable.ENABLE_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.ENABLE = value, () -> config.ENABLE)
                                .setDefaultValue(config.ENABLE)
                        )
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:textures_pack"))
                                .setName(Translatable.TEXTURES)
                                .setTooltip(Translatable.TEXTURES_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(ColorLightResourcePack::setEnabled, ColorLightResourcePack::isEnabled)
                                .setDefaultValue(config.RPEnable)
                        )
                )
                .addOptionGroup(builder.createOptionGroup()
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:light_range"))
                                .setName(Translatable.LIGHT_RANGE)
                                .setTooltip(Translatable.LIGHT_RANGE_Tooltip)
                                .setRange(1, 32, 1)
                                .setValueFormatter(value -> Translatable.BLOCKS_Value(value))
                                .setStorageHandler(this::save)
                                .setImpact(OptionImpact.HIGH)
                                .setBinding(value -> config.lightRangeBlocks = value, () -> config.lightRangeBlocks)
                                .setDefaultValue(config.lightRangeBlocks)
                        )
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:smooth_lighting"))
                                .setName(Translatable.SMOOTH_LIGHTING)
                                .setTooltip(Translatable.SMOOTH_LIGHTING_Tooltip)
                                .setStorageHandler(this::save)
                                .setImpact(OptionImpact.MEDIUM)
                                .setBinding(value -> config.SMOOTH_LIGHTING = value, () -> config.SMOOTH_LIGHTING)
                                .setDefaultValue(config.SMOOTH_LIGHTING)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:tint_gamma"))
                                .setName(Translatable.TINT_GAMMA)
                                .setTooltip(Translatable.TINT_GAMMA_Tooltip)
                                .setRange(0, 200, 5)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setBinding(
                                        value -> config.TINT_GAMMA = value / 100f,
                                        () -> Math.round(config.TINT_GAMMA * 100f)
                                )
                                .setDefaultValue(Math.round(config.TINT_GAMMA * 100f))
                        )
                        .addOption(builder.createExternalButtonOption(Identifier.parse("colorlight:propagation_mode"))
                                .setName(Translatable.PROPAGATION_MODE)
                                .setTooltip(Translatable.PROPAGATION_MODE_Tooltip)
                                .setScreenConsumer(parentScreen -> Minecraft.getInstance().setScreenAndShow(new PropagationPickerScreen(
                                        parentScreen, Translatable.PROPAGATION_MODE,
                                        () -> config.PROPAGATION_MODE, value -> config.PROPAGATION_MODE = value,
                                        this::applyImmediately, method -> true, PropagationMethodRegistry.GRID)))
                        )
                )
                .addOptionGroup(builder.createOptionGroup()
                        .setName(Translatable.GPU_EXPERIMENTS)
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:gpu_pipeline"))
                                .setName(Translatable.GPU_PIPELINE)
                                .setTooltip(Translatable.GPU_PIPELINE_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.GPU_PIPELINE = value, () -> config.GPU_PIPELINE)
                                .setDefaultValue(config.GPU_PIPELINE)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:gpu_light_sections"))
                                .setName(Translatable.GPU_LIGHT_SECTIONS)
                                .setTooltip(Translatable.GPU_LIGHT_SECTIONS_Tooltip)
                                .setRange(64, 4096, 64)
                                .setValueFormatter(value -> Translatable.SECTIONS_Value(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.GPU_LIGHT_SECTIONS = value, () -> config.GPU_LIGHT_SECTIONS)
                                .setDefaultValue(config.GPU_LIGHT_SECTIONS)
                        )
                )
                .addOptionGroup(builder.createOptionGroup()
                        .setName(Translatable.WEIGHT)
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:brightness_weight"))
                                .setName(Translatable.BRIGHTNESS_WEIGHT)
                                .setTooltip(Translatable.BRIGHTNESS_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.BRIGHTNESS_WEIGHT = value, () -> config.BRIGHTNESS_WEIGHT)
                                .setDefaultValue(config.BRIGHTNESS_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:local_weight"))
                                .setName(Translatable.LOCAL_WEIGHT)
                                .setTooltip(Translatable.LOCAL_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.LOCAL_WEIGHT = value, () -> config.LOCAL_WEIGHT)
                                .setDefaultValue(config.LOCAL_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:region_weight"))
                                .setName(Translatable.REGION_WEIGHT)
                                .setTooltip(Translatable.REGION_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.REGION_WEIGHT = value, () -> config.REGION_WEIGHT)
                                .setDefaultValue(config.REGION_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:alpha_weight"))
                                .setName(Translatable.ALPHA_WEIGHT)
                                .setTooltip(Translatable.ALPHA_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.ALPHA_WEIGHT = value, () -> config.ALPHA_WEIGHT)
                                .setDefaultValue(config.ALPHA_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:anomaly_weight"))
                                .setName(Translatable.ANOMALY_WEIGHT)
                                .setTooltip(Translatable.ANOMALY_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.ANOMALY_WEIGHT = value, () -> config.ANOMALY_WEIGHT)
                                .setDefaultValue(config.ANOMALY_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:saturation_weight"))
                                .setName(Translatable.SATURATION_WEIGHT)
                                .setTooltip(Translatable.SATURATION_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.SATURATION_WEIGHT = value, () -> config.SATURATION_WEIGHT)
                                .setDefaultValue(config.SATURATION_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:glowcolorscore_weight"))
                                .setName(Translatable.GLOWCOLORSCORE_WEIGHT)
                                .setTooltip(Translatable.GLOWCOLORSCORE_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.GLOWCOLORSCORE_WEIGHT = value, () -> config.GLOWCOLORSCORE_WEIGHT)
                                .setDefaultValue(config.GLOWCOLORSCORE_WEIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:whitepenalty_weight"))
                                .setName(Translatable.WHITEPENALTY_WEIGHT)
                                .setTooltip(Translatable.WHITEPENALTY_WEIGHT_Tooltip)
                                .setRange(0, 100, 1)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setFlags(OptionFlag.REQUIRES_ASSET_RELOAD)
                                .setBinding(value -> config.WHITEPENALTY_WEIGHT = value, () -> config.WHITEPENALTY_WEIGHT)
                                .setDefaultValue(config.WHITEPENALTY_WEIGHT)
                        )
                );
        return page;
    }
    private OptionPageBuilder DebugPage(ConfigBuilder builder) {
        Identifier overlayId = Identifier.parse("colorlight:white_overlay");
        int cpu = LightTuning.cpuThreads();
        return builder.createOptionPage().setName(Translatable.DEBUG)
                .addOptionGroup(builder.createOptionGroup()
                        .setName(Translatable.DEBUG_WHITE)
                        .addOption(builder.createBooleanOption(overlayId)
                                .setName(Translatable.DEBUG_WHITE_OVERLAY)
                                .setTooltip(Translatable.DEBUG_WHITE_OVERLAY_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.WHITE_OVERLAY = value, () -> config.WHITE_OVERLAY)
                                .setDefaultValue(true)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:white_spread"))
                                .setName(Translatable.DEBUG_WHITE_SPREAD)
                                .setTooltip(Translatable.DEBUG_WHITE_SPREAD_Tooltip)
                                .setRange(0, 60, 1)
                                .setValueFormatter(value -> Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.WHITE_SPREAD = value, () -> config.WHITE_SPREAD)
                                .setDefaultValue(20)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:white_cover_percent"))
                                .setName(Translatable.DEBUG_WHITE_COVER)
                                .setTooltip(Translatable.DEBUG_WHITE_COVER_Tooltip)
                                .setEnabledProvider(state -> state.readBooleanOption(overlayId), overlayId)
                                .setRange(10, 100, 5)
                                .setValueFormatter(value -> Translatable.WEIGHT_Value(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.WHITE_COVER_PERCENT = value, () -> config.WHITE_COVER_PERCENT)
                                .setDefaultValue(50)
                        )
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:white_evicts"))
                                .setName(Translatable.DEBUG_WHITE_EVICTS)
                                .setTooltip(Translatable.DEBUG_WHITE_EVICTS_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.WHITE_EVICTS = value, () -> config.WHITE_EVICTS)
                                .setDefaultValue(false)
                        )
                )
                .addOptionGroup(builder.createOptionGroup()
                        .setName(Translatable.DEBUG_ENGINE)
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:flood_threads"))
                                .setName(Translatable.DEBUG_FLOOD_THREADS)
                                .setTooltip(Translatable.DEBUG_FLOOD_THREADS_Tooltip)
                                .setRange(0, Math.max(1, cpu), 1)
                                .setValueFormatter(value -> value == 0 ? Translatable.DEBUG_Auto(LightTuning.autoFloodThreads()) : Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.FLOOD_THREADS = value, () -> Math.min(config.FLOOD_THREADS, Math.max(1, cpu)))
                                .setDefaultValue(0)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:scan_threads"))
                                .setName(Translatable.DEBUG_SCAN_THREADS)
                                .setTooltip(Translatable.DEBUG_SCAN_THREADS_Tooltip)
                                .setRange(0, Math.max(1, cpu), 1)
                                .setValueFormatter(value -> value == 0 ? Translatable.DEBUG_Auto(LightTuning.autoScanThreads()) : Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.SCAN_THREADS = value, () -> Math.min(config.SCAN_THREADS, Math.max(1, cpu)))
                                .setDefaultValue(0)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:flood_band_height"))
                                .setName(Translatable.DEBUG_FLOOD_BAND)
                                .setTooltip(Translatable.DEBUG_FLOOD_BAND_Tooltip)
                                .setRange(0, 256, 16)
                                .setValueFormatter(value -> value == 0 ? Translatable.DEBUG_OFF : Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.FLOOD_BAND_HEIGHT = value, () -> config.FLOOD_BAND_HEIGHT)
                                .setDefaultValue(64)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:flood_group_sources"))
                                .setName(Translatable.DEBUG_FLOOD_GROUP)
                                .setTooltip(Translatable.DEBUG_FLOOD_GROUP_Tooltip)
                                .setRange(64, 8192, 64)
                                .setValueFormatter(value -> Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.FLOOD_GROUP_SOURCES = value, () -> config.FLOOD_GROUP_SOURCES)
                                .setDefaultValue(1024)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:flood_max_seeds"))
                                .setName(Translatable.DEBUG_FLOOD_MAX_SEEDS)
                                .setTooltip(Translatable.DEBUG_FLOOD_MAX_SEEDS_Tooltip)
                                .setRange(256, 32768, 256)
                                .setValueFormatter(value -> Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.FLOOD_MAX_SEEDS = value, () -> config.FLOOD_MAX_SEEDS)
                                .setDefaultValue(8192)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:flood_parallel_min_seeds"))
                                .setName(Translatable.DEBUG_FLOOD_PARALLEL_MIN)
                                .setTooltip(Translatable.DEBUG_FLOOD_PARALLEL_MIN_Tooltip)
                                .setRange(16, 4096, 16)
                                .setValueFormatter(value -> Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.FLOOD_PARALLEL_MIN_SEEDS = value, () -> config.FLOOD_PARALLEL_MIN_SEEDS)
                                .setDefaultValue(128)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:source_flush_size"))
                                .setName(Translatable.DEBUG_FLUSH)
                                .setTooltip(Translatable.DEBUG_FLUSH_Tooltip)
                                .setRange(16, 4096, 16)
                                .setValueFormatter(value -> Translatable.DEBUG_Plain(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.SOURCE_FLUSH_SIZE = value, () -> config.SOURCE_FLUSH_SIZE)
                                .setDefaultValue(512)
                        )
                );
    }
    private OptionPageBuilder BlockPage(ConfigBuilder builder) {
        OptionPageBuilder page = builder.createOptionPage().setName(Translatable.BLOCK);
        java.util.Set<String> namespaces = new java.util.HashSet<>();
        for (BlockSettings entry : ColorLightClient.config.blocks) {
            Identifier block = entry.getBlock();
            String namespace = block.getNamespace();
            if (!namespaces.add(namespace)) continue;
            OptionGroupBuilder group = builder.createOptionGroup().setName(Component.literal(
                    FabricLoader.getInstance().getModContainer(namespace).map(mod -> mod.getMetadata().getName()).orElse(namespace))
            );
            int count = 0;
            for (BlockSettings e : ColorLightClient.config.blocks) {
                Identifier b = e.getBlock();
                if (!namespace.equals(b.getNamespace())) continue;
                Component id = Component.translatable(b.toLanguageKey("block"));
                if (id.getString().contains("."))
                    id = Component.translatable(b.toLanguageKey("item"));
                if (id.getString().contains("."))
                    continue;
                group.addOption(builder.createExternalButtonOption(Identifier.parse("colorlight:block_" + b.getPath()))
                        .setName(id)
                        .setTooltip(Translatable.BLOCK_Tooltip)
                        .setScreenConsumer(parent -> Minecraft.getInstance().setScreenAndShow(new ColorLightBlockConfigScreen(parent, liveEntry(e), this::save, this::applyImmediately)))
                );
                count++;
            }
            if (count > 0) page.addOptionGroup(group);
        }
        return page;
    }
    private static BlockSettings liveEntry(BlockSettings built) {
        for (BlockSettings e : ColorLightClient.config.blocks) {
            if (e.block.equals(built.block))
                return e;
        }
        return built;
    }
    private OptionPageBuilder CompatibilityPage(ConfigBuilder builder, boolean ldl, boolean voxy, boolean distantHorizons, boolean create, boolean illuminated) {
        Identifier entityEnabledId = Identifier.parse("colorlight:entity_tracking_enabled");
        Identifier entityFollowId = Identifier.parse("colorlight:entity_follow_render_distance");
        ColorLightClient.LOGGER.info("[ColorLight] Mods supported by ColorLight: ldl - {}, voxy - {}, distanthorizons - {}, create - {}.", ldl, voxy, distantHorizons, create);
        OptionPageBuilder page = builder.createOptionPage().setName(Translatable.COMPATIBILITY);
        if (ldl) {
            page.addOptionGroup(builder.createOptionGroup()
                    .setName(Translatable.ENTITY_TRACKING)
                    .addOption(builder.createBooleanOption(entityEnabledId)
                            .setName(Translatable.ENTITY_TRACKING_ENABLED)
                            .setTooltip(Translatable.ENTITY_TRACKING_ENABLED_Tooltip)
                            .setImpact(OptionImpact.MEDIUM)
                            .setStorageHandler(this::save)
                            .setBinding(value -> config.ENTITY_TRACKING_ENABLED = value, () -> config.ENTITY_TRACKING_ENABLED)
                            .setDefaultValue(config.ENTITY_TRACKING_ENABLED)
                    )
                    .addOption(builder.createBooleanOption(entityFollowId)
                            .setName(Translatable.ENTITY_FOLLOW_RENDER_DISTANCE)
                            .setTooltip(Translatable.ENTITY_FOLLOW_RENDER_DISTANCE_Tooltip)
                            .setEnabledProvider(state -> state.readBooleanOption(entityEnabledId), entityEnabledId)
                            .setStorageHandler(this::save)
                            .setBinding(value -> config.ENTITY_CHECK_FOLLOW_RENDER_DISTANCE = value, () -> config.ENTITY_CHECK_FOLLOW_RENDER_DISTANCE)
                            .setDefaultValue(config.ENTITY_CHECK_FOLLOW_RENDER_DISTANCE)
                    )
                    .addOption(builder.createExternalButtonOption(Identifier.parse("colorlight:dynamic_propagation"))
                                .setName(Translatable.DYNAMIC_PROPAGATION)
                                .setTooltip(Translatable.DYNAMIC_PROPAGATION_Tooltip)
                                .setScreenConsumer(parentScreen -> Minecraft.getInstance().setScreenAndShow(new PropagationPickerScreen(
                                        parentScreen, Translatable.DYNAMIC_PROPAGATION,
                                        () -> config.DYNAMIC_PROPAGATION, value -> config.DYNAMIC_PROPAGATION = value,
                                        this::applyImmediately, method -> method.createTable(255f / 15f) != null, PropagationMethodRegistry.SMOOTH)))
                        )
                    .addOption(builder.createBooleanOption(Identifier.parse("colorlight:disable_ldl_on_gpu"))
                            .setName(Translatable.DISABLE_LDL_ON_GPU)
                            .setTooltip(Translatable.DISABLE_LDL_ON_GPU_Tooltip)
                            .setImpact(OptionImpact.HIGH)
                            .setStorageHandler(this::save)
                            .setBinding(value -> config.DISABLE_LDL_ON_GPU = value, () -> config.DISABLE_LDL_ON_GPU)
                            .setDefaultValue(config.DISABLE_LDL_ON_GPU)
                    )
                    .addOption(builder.createIntegerOption(Identifier.parse("colorlight:entity_check_radius_chunks"))
                            .setName(Translatable.ENTITY_CHECK_RADIUS_CHUNKS)
                            .setTooltip(Translatable.ENTITY_CHECK_RADIUS_CHUNKS_Tooltip)
                            .setImpact(OptionImpact.MEDIUM)
                            .setEnabledProvider(state -> state.readBooleanOption(entityEnabledId) && !state.readBooleanOption(entityFollowId), entityEnabledId, entityFollowId)
                            .setRange(2, 32, 1)
                            .setValueFormatter(value -> Translatable.CHUNKS_Value(value))
                            .setStorageHandler(this::save)
                            .setBinding(value -> config.ENTITY_CHECK_RADIUS_CHUNKS = value, () -> config.ENTITY_CHECK_RADIUS_CHUNKS)
                            .setDefaultValue(config.ENTITY_CHECK_RADIUS_CHUNKS)
                    )
            );
        }
        if (illuminated){
            page.addOptionGroup(builder.createOptionGroup()
                    .setName(Translatable.Illuminated)
                    .addOption(builder.createIntegerOption(Identifier.parse("colorlight:flashlight_range_percent"))
                            .setName(Translatable.FLASHLIGHT_RANGE)
                            .setTooltip(Translatable.FLASHLIGHT_RANGE_Tooltip)
                            .setImpact(OptionImpact.MEDIUM)
                            .setRange(25, 400, 5)
                            .setValueFormatter(value -> Component.literal(value + "%"))
                            .setStorageHandler(this::save)
                            .setBinding(value -> config.FLASHLIGHT_RANGE_PERCENT = value, () -> config.FLASHLIGHT_RANGE_PERCENT)
                            .setDefaultValue(config.FLASHLIGHT_RANGE_PERCENT)
                    )
            );
        }
        if (create) {
            page.addOptionGroup(builder.createOptionGroup()
                    .setName(Translatable.CREATE)
                    .addOption(builder.createBooleanOption(Identifier.parse("colorlight:create_contraption_light"))
                            .setName(Translatable.CREATE_CONTRAPTION_LIGHT)
                            .setTooltip(Translatable.CREATE_CONTRAPTION_LIGHT_Tooltip)
                            .setImpact(OptionImpact.LOW)
                            .setStorageHandler(this::save)
                            .setBinding(value -> config.CREATE_CONTRAPTION_LIGHT = value, () -> config.CREATE_CONTRAPTION_LIGHT)
                            .setDefaultValue(config.CREATE_CONTRAPTION_LIGHT)
                    )
                    .addOption(builder.createExternalButtonOption(Identifier.parse("colorlight:create_propagation"))
                            .setName(Translatable.SABLE_PROPAGATION)
                            .setTooltip(Translatable.SABLE_PROPAGATION_Tooltip)
                            .setScreenConsumer(parentScreen -> Minecraft.getInstance().setScreenAndShow(new PropagationPickerScreen(
                                    parentScreen, Translatable.SABLE_PROPAGATION,
                                    () -> (config.SABLE_PROPAGATION == null || config.SABLE_PROPAGATION.isBlank()) ? config.DYNAMIC_PROPAGATION : config.SABLE_PROPAGATION,
                                    value -> config.SABLE_PROPAGATION = value,
                                    this::applyImmediately, method -> method.createTable(255f / 15f) != null, PropagationMethodRegistry.SMOOTH)))
                    )
            );
        }
        if (voxy || distantHorizons) {
            var group = builder.createOptionGroup()
                    .setName(Translatable.LOD_IMPORT);
            if (voxy) {
                group.addOption(builder.createExternalButtonOption(Identifier.parse("colorlight:lod_import_voxy"))
                        .setName(Translatable.LOD_IMPORT_VOXY)
                        .setTooltip(Translatable.LOD_IMPORT_VOXY_Tooltip)
                        .setScreenConsumer(parentScreen -> Minecraft.getInstance().setScreenAndShow(
                                new me.mrhikmen.colorlight.client.config.gui.screen.LodImportScreen(parentScreen,
                                        Translatable.LOD_IMPORT_VOXY, me.mrhikmen.colorlight.client.compat.lod.voxy.LodLight.IMPORT))));
            }
            if (distantHorizons) {
                group.addOption(builder.createExternalButtonOption(Identifier.parse("colorlight:lod_import_dh"))
                        .setName(Translatable.LOD_IMPORT_DH)
                        .setTooltip(Translatable.LOD_IMPORT_DH_Tooltip)
                        .setScreenConsumer(parentScreen -> Minecraft.getInstance().setScreenAndShow(
                                new me.mrhikmen.colorlight.client.config.gui.screen.LodImportScreen(parentScreen,
                                        Translatable.LOD_IMPORT_DH, me.mrhikmen.colorlight.client.compat.lod.dh.DhLodLight.IMPORT))));
            }
            page.addOptionGroup(group);
        }
        if (voxy) {
            page.addOptionGroup(builder.createOptionGroup()
                    .setName(Translatable.VOXY)
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:voxy_light"))
                                .setName(Translatable.VOXY_LIGHT)
                                .setTooltip(Translatable.VOXY_LIGHT_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.VOXY_LIGHT = value, () -> config.VOXY_LIGHT)
                                .setDefaultValue(config.VOXY_LIGHT)
                        )
                        .addOption(builder.createIntegerOption(Identifier.parse("colorlight:voxy_light_memory"))
                                .setName(Translatable.VOXY_LIGHT_MEMORY)
                                .setTooltip(Translatable.VOXY_LIGHT_MEMORY_Tooltip)
                                .setRange(32, 512, 16)
                                .setValueFormatter(value -> Translatable.VOXY_LIGHT_MEMORY_Value(value))
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.VOXY_LIGHT_MEMORY_MB = value, () -> config.VOXY_LIGHT_MEMORY_MB)
                                .setDefaultValue(config.VOXY_LIGHT_MEMORY_MB)
                        )
            );
        }
        if (distantHorizons) {
            page.addOptionGroup(builder.createOptionGroup()
                    .setName(Translatable.DISTANTHORIZONS)
                        .addOption(builder.createBooleanOption(Identifier.parse("colorlight:dh_light"))
                                .setName(Translatable.DH_LIGHT)
                                .setTooltip(Translatable.DH_LIGHT_Tooltip)
                                .setStorageHandler(this::save)
                                .setBinding(value -> config.DH_LIGHT = value, () -> config.DH_LIGHT)
                                .setDefaultValue(config.DH_LIGHT)
                        )
            );
        }
        return page;
    }
    private static final long SAVE_DEBOUNCE_MS = 150L;
    private static final java.util.concurrent.ScheduledExecutorService SAVE_DEBOUNCER = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(
            runnable -> {
                Thread thread = new Thread(runnable, "ColorLight Config Save Debouncer");
                thread.setDaemon(true);
                return thread;
            });
    private java.util.concurrent.ScheduledFuture<?> pendingSave;
    private void save() {
        if (pendingSave != null) {
            pendingSave.cancel(false);
        }
        pendingSave = SAVE_DEBOUNCER.schedule(() -> Minecraft.getInstance().execute(this::applySaveNow), SAVE_DEBOUNCE_MS, java.util.concurrent.TimeUnit.MILLISECONDS
        );
    }
    private void applyImmediately() {
        if (pendingSave != null) {
            pendingSave.cancel(false);
            pendingSave = null;
        }
        this.applySaveNow();
    }
    private void applySaveNow() {
        ColorLightApply.everything(true);
    }
}
