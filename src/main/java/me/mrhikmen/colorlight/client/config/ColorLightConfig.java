package me.mrhikmen.colorlight.client.config;

import com.google.gson.*;
import me.mrhikmen.colorlight.client.ColorLightClient;
import me.mrhikmen.colorlight.client.core.resourcepack.data.SettingKey;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ColorLight's settings file ({@code config/colorlight.json}).
 * <p>
 * <b>Resource packs can provide defaults</b> ({@code assets/colorlight/settings.json}, see {@link SettingKey}). The rule:
 * <ul>
 *     <li>a setting the player has changed in ColorLight's GUI is theirs - it is remembered in
 *     {@link #userOverrides} and the pack never touches it again;</li>
 *     <li>every other setting that a pack lists takes the pack's value while that pack is active;</li>
 *     <li>pack values are never written into the file as if the player had chosen them: when the pack goes away,
 *     the player's own (or the mod's) values are back.</li>
 * </ul>
 */
public class ColorLightConfig {

    public boolean ENABLE = true;
    public boolean RPEnable = true;

    public int lightRangeBlocks = 15;
    public boolean SMOOTH_LIGHTING = true;
    public float TINT_GAMMA = 0.55f;
    public String PROPAGATION_MODE = "colorlight:grid";
    public String DYNAMIC_PROPAGATION = "colorlight:smooth";

    public boolean GPU_PIPELINE = true;
    public int GPU_LIGHT_SECTIONS = 4096;

    public int BRIGHTNESS_WEIGHT     = 100;
    public int LOCAL_WEIGHT          = 100;
    public int REGION_WEIGHT         = 0;
    public int ALPHA_WEIGHT          = 0;
    public int ANOMALY_WEIGHT        = 100;
    public int SATURATION_WEIGHT     = 100;
    public int GLOWCOLORSCORE_WEIGHT = 100;
    public int WHITEPENALTY_WEIGHT   = 100;

    public boolean ENTITY_TRACKING_ENABLED = true;
    public boolean ENTITY_CHECK_FOLLOW_RENDER_DISTANCE = true;
    /** Turn LambDynamicLights off while the GPU pipeline draws the light (see ColorLightLambDynLightsCompat). */
    public boolean DISABLE_LDL_ON_GPU = true;
    /** Illuminated flashlight reach, in percent of the default (100 = as Illuminated). */
    public int FLASHLIGHT_RANGE_PERCENT = 100;
    public int ENTITY_CHECK_RADIUS_CHUNKS = 12;

    public boolean CREATE_CONTRAPTION_LIGHT = true;
    public boolean SABLE_CROSS_LIGHT = true;
    public int SABLE_LIGHT_RANGE_BLOCKS = 15;
    public boolean SABLE_SUBLEVEL_LIGHT = true;
    public String SABLE_PROPAGATION = "";
    public net.minecraft.resources.Identifier sablePropagationId() {
        String raw = (SABLE_PROPAGATION == null || SABLE_PROPAGATION.isBlank()) ? DYNAMIC_PROPAGATION : SABLE_PROPAGATION;
        return me.mrhikmen.colorlight.client.core.light.propagation.PropagationMethodRegistry.parse(raw);
    }

    public boolean VOXY_LIGHT = true;
    public int VOXY_LIGHT_MEMORY_MB = 96;
    public boolean DH_LIGHT = true;

    public boolean WHITE_OVERLAY = true;
    public int WHITE_SPREAD = 20;
    public int WHITE_COVER_PERCENT = 100;
    public boolean WHITE_EVICTS = false;

    public int FLOOD_THREADS = 0;
    public int SCAN_THREADS = 0;
    public int FLOOD_BAND_HEIGHT = 64;
    public int FLOOD_GROUP_SOURCES = 1024;
    public int FLOOD_MAX_SEEDS = 8192;
    public int FLOOD_PARALLEL_MIN_SEEDS = 128;
    public int SOURCE_FLUSH_SIZE = 512;

    /** Copies the Debug page values into {@link me.mrhikmen.colorlight.client.core.light.LightTuning}. */
    public void applyTuning() {
        me.mrhikmen.colorlight.client.core.light.LightTuning.whiteOverlay = WHITE_OVERLAY;
        me.mrhikmen.colorlight.client.core.light.LightTuning.whiteSpread = me.mrhikmen.colorlight.client.core.light.LightTuning.clamp(WHITE_SPREAD, 0, 60);
        me.mrhikmen.colorlight.client.core.light.LightTuning.whiteCoverPercent = me.mrhikmen.colorlight.client.core.light.LightTuning.clamp(WHITE_COVER_PERCENT, 10, 100);
        me.mrhikmen.colorlight.client.core.light.LightTuning.whiteEvicts = WHITE_EVICTS;
        me.mrhikmen.colorlight.client.core.light.LightTuning.floodThreads = Math.max(0, FLOOD_THREADS);
        me.mrhikmen.colorlight.client.core.light.LightTuning.scanThreads = Math.max(0, SCAN_THREADS);
        me.mrhikmen.colorlight.client.core.light.LightTuning.floodBand = Math.max(0, FLOOD_BAND_HEIGHT);
        me.mrhikmen.colorlight.client.core.light.LightTuning.floodGroup = me.mrhikmen.colorlight.client.core.light.LightTuning.clamp(FLOOD_GROUP_SOURCES, 16, 65536);
        me.mrhikmen.colorlight.client.core.light.LightTuning.floodMaxSeeds = me.mrhikmen.colorlight.client.core.light.LightTuning.clamp(FLOOD_MAX_SEEDS, 64, 65536);
        me.mrhikmen.colorlight.client.core.light.LightTuning.floodParallelMinSeeds = me.mrhikmen.colorlight.client.core.light.LightTuning.clamp(FLOOD_PARALLEL_MIN_SEEDS, 1, 65536);
        me.mrhikmen.colorlight.client.core.light.LightTuning.sourceFlushSize = me.mrhikmen.colorlight.client.core.light.LightTuning.clamp(SOURCE_FLUSH_SIZE, 16, 65536);
    }

    /** JSON keys of the settings the player changed by hand; resource packs leave these alone. */
    public List<String> userOverrides = new ArrayList<>();
    public LinkedList<BlockSettings> blocks = new LinkedList<>();

    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("colorlight.json");
    private static volatile Map<SettingKey, Object> packDefaults = new EnumMap<>(SettingKey.class);
    private final transient Map<SettingKey, Object> appliedFromPack = new EnumMap<>(SettingKey.class);
    private final transient Map<SettingKey, Object> fileValues = new EnumMap<>(SettingKey.class);

    public void load() {
        Gson gson = new Gson();

        if (Files.exists(PATH)) {
            try {
                String json = Files.readString(PATH);
                ColorLightConfig loaded = gson.fromJson(json, ColorLightConfig.class);
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();

                this.ENABLE = loaded.ENABLE;

                mergeBlocks(loaded.blocks);
                this.lightRangeBlocks = loaded.lightRangeBlocks > 0 ? loaded.lightRangeBlocks : this.lightRangeBlocks;
                this.SMOOTH_LIGHTING = loaded.SMOOTH_LIGHTING;
                this.TINT_GAMMA = loaded.TINT_GAMMA >= 0f ? loaded.TINT_GAMMA : this.TINT_GAMMA;
                this.PROPAGATION_MODE = loaded.PROPAGATION_MODE != null ? loaded.PROPAGATION_MODE : this.PROPAGATION_MODE;
                this.DYNAMIC_PROPAGATION = root.has("DYNAMIC_PROPAGATION") && loaded.DYNAMIC_PROPAGATION != null ? loaded.DYNAMIC_PROPAGATION : this.DYNAMIC_PROPAGATION;

                this.GPU_PIPELINE = root.has("GPU_PIPELINE") ? loaded.GPU_PIPELINE : this.GPU_PIPELINE;
                this.GPU_LIGHT_SECTIONS = loaded.GPU_LIGHT_SECTIONS >= 64 ? Math.min(4096, loaded.GPU_LIGHT_SECTIONS) : this.GPU_LIGHT_SECTIONS;

                this.BRIGHTNESS_WEIGHT = loaded.BRIGHTNESS_WEIGHT > -1 ? loaded.BRIGHTNESS_WEIGHT : this.BRIGHTNESS_WEIGHT;
                this.LOCAL_WEIGHT = loaded.LOCAL_WEIGHT > -1 ? loaded.LOCAL_WEIGHT : this.LOCAL_WEIGHT;
                this.REGION_WEIGHT = loaded.REGION_WEIGHT > -1 ? loaded.REGION_WEIGHT : this.REGION_WEIGHT;
                this.ALPHA_WEIGHT = loaded.ALPHA_WEIGHT > -1 ? loaded.ALPHA_WEIGHT : this.ALPHA_WEIGHT;
                this.ANOMALY_WEIGHT = loaded.ANOMALY_WEIGHT > -1 ? loaded.ANOMALY_WEIGHT : this.ANOMALY_WEIGHT;
                this.SATURATION_WEIGHT = loaded.SATURATION_WEIGHT > -1 ? loaded.SATURATION_WEIGHT : this.SATURATION_WEIGHT;
                this.GLOWCOLORSCORE_WEIGHT = loaded.GLOWCOLORSCORE_WEIGHT > -1 ? loaded.GLOWCOLORSCORE_WEIGHT : this.GLOWCOLORSCORE_WEIGHT;
                this.WHITEPENALTY_WEIGHT = loaded.WHITEPENALTY_WEIGHT > -1 ? loaded.WHITEPENALTY_WEIGHT : this.WHITEPENALTY_WEIGHT;

                this.ENTITY_TRACKING_ENABLED = root.has("ENTITY_TRACKING_ENABLED") ? loaded.ENTITY_TRACKING_ENABLED : this.ENTITY_TRACKING_ENABLED;
                this.ENTITY_CHECK_FOLLOW_RENDER_DISTANCE = root.has("ENTITY_CHECK_FOLLOW_RENDER_DISTANCE") ? loaded.ENTITY_CHECK_FOLLOW_RENDER_DISTANCE : this.ENTITY_CHECK_FOLLOW_RENDER_DISTANCE;
                this.ENTITY_CHECK_RADIUS_CHUNKS = loaded.ENTITY_CHECK_RADIUS_CHUNKS > 0 ? loaded.ENTITY_CHECK_RADIUS_CHUNKS : this.ENTITY_CHECK_RADIUS_CHUNKS;
                this.DISABLE_LDL_ON_GPU = root.has("DISABLE_LDL_ON_GPU") ? loaded.DISABLE_LDL_ON_GPU : this.DISABLE_LDL_ON_GPU;
                this.FLASHLIGHT_RANGE_PERCENT = loaded.FLASHLIGHT_RANGE_PERCENT > 0 ? Math.max(25, Math.min(400, loaded.FLASHLIGHT_RANGE_PERCENT)) : this.FLASHLIGHT_RANGE_PERCENT;

                this.CREATE_CONTRAPTION_LIGHT = root.has("CREATE_CONTRAPTION_LIGHT") ? loaded.CREATE_CONTRAPTION_LIGHT : this.CREATE_CONTRAPTION_LIGHT;
                this.SABLE_CROSS_LIGHT = root.has("SABLE_CROSS_LIGHT") ? loaded.SABLE_CROSS_LIGHT : this.SABLE_CROSS_LIGHT;
                this.SABLE_SUBLEVEL_LIGHT = root.has("SABLE_SUBLEVEL_LIGHT") ? loaded.SABLE_SUBLEVEL_LIGHT : this.SABLE_SUBLEVEL_LIGHT;
                this.SABLE_PROPAGATION = loaded.SABLE_PROPAGATION != null ? loaded.SABLE_PROPAGATION : "";
                this.SABLE_LIGHT_RANGE_BLOCKS = loaded.SABLE_LIGHT_RANGE_BLOCKS > 0 ? Math.min(32, loaded.SABLE_LIGHT_RANGE_BLOCKS) : this.SABLE_LIGHT_RANGE_BLOCKS;

                this.VOXY_LIGHT = loaded.VOXY_LIGHT;
                this.VOXY_LIGHT_MEMORY_MB = root.has("VOXY_LIGHT_MEMORY_MB") ? Math.max(32, Math.min(512, loaded.VOXY_LIGHT_MEMORY_MB)) : this.VOXY_LIGHT_MEMORY_MB;
                this.DH_LIGHT = loaded.DH_LIGHT;

                this.WHITE_OVERLAY = root.has("WHITE_OVERLAY") ? loaded.WHITE_OVERLAY : this.WHITE_OVERLAY;
                this.WHITE_SPREAD = root.has("WHITE_SPREAD") ? Math.max(0, Math.min(60, loaded.WHITE_SPREAD)) : this.WHITE_SPREAD;
                this.WHITE_COVER_PERCENT = root.has("WHITE_COVER_PERCENT") ? Math.max(10, Math.min(100, loaded.WHITE_COVER_PERCENT)) : this.WHITE_COVER_PERCENT;
                this.WHITE_EVICTS = root.has("WHITE_EVICTS") ? loaded.WHITE_EVICTS : this.WHITE_EVICTS;
                this.FLOOD_THREADS = root.has("FLOOD_THREADS") ? Math.max(0, loaded.FLOOD_THREADS) : this.FLOOD_THREADS;
                this.SCAN_THREADS = root.has("SCAN_THREADS") ? Math.max(0, loaded.SCAN_THREADS) : this.SCAN_THREADS;
                this.FLOOD_BAND_HEIGHT = root.has("FLOOD_BAND_HEIGHT") ? Math.max(0, loaded.FLOOD_BAND_HEIGHT) : this.FLOOD_BAND_HEIGHT;
                this.FLOOD_GROUP_SOURCES = root.has("FLOOD_GROUP_SOURCES") ? Math.max(16, loaded.FLOOD_GROUP_SOURCES) : this.FLOOD_GROUP_SOURCES;
                this.FLOOD_MAX_SEEDS = root.has("FLOOD_MAX_SEEDS") ? Math.max(64, loaded.FLOOD_MAX_SEEDS) : this.FLOOD_MAX_SEEDS;
                this.FLOOD_PARALLEL_MIN_SEEDS = root.has("FLOOD_PARALLEL_MIN_SEEDS") ? Math.max(1, loaded.FLOOD_PARALLEL_MIN_SEEDS) : this.FLOOD_PARALLEL_MIN_SEEDS;
                this.SOURCE_FLUSH_SIZE = root.has("SOURCE_FLUSH_SIZE") ? Math.max(16, loaded.SOURCE_FLUSH_SIZE) : this.SOURCE_FLUSH_SIZE;

                this.userOverrides = loaded.userOverrides != null ? new ArrayList<>(loaded.userOverrides) : new ArrayList<>();
            } catch (IOException e) {
                ColorLightClient.LOGGER.error("[ColorLight] Failed to read config file {}", PATH, e);
            }
        }

        rememberFileValues();
        applyPackDefaults();
        applyTuning();
    }

    private void mergeBlocks(LinkedList<BlockSettings> fromFile) {
        if (fromFile == null)
            fromFile = new LinkedList<>();
        java.util.Map<String, BlockSettings> existing = new java.util.HashMap<>();
        for (BlockSettings e : blocks)
            existing.putIfAbsent(e.block, e);

        LinkedList<BlockSettings> merged = new LinkedList<>();
        for (BlockSettings loaded : fromFile) {
            BlockSettings keep = existing.get(loaded.block);
            if (keep != null) {
                keep.r = loaded.r;
                keep.g = loaded.g;
                keep.b = loaded.b;
                keep.light = loaded.light;
                keep.enable = loaded.enable;
                keep.edit = loaded.edit;
                keep.propagation = loaded.propagation == null ? "" : loaded.propagation;
                merged.add(keep);
                existing.remove(loaded.block);
            } else {
                merged.add(loaded);
            }
        }
        this.blocks.clear();
        this.blocks.addAll(merged);
    }

    public void setPackDefaults(Map<SettingKey, Object> defaults) {
        packDefaults = new EnumMap<>(SettingKey.class);
        packDefaults.putAll(defaults);
        applyPackDefaults();
    }

    private void applyPackDefaults() {
        for (Map.Entry<SettingKey, Object> e : appliedFromPack.entrySet()) {
            if (!userOverrides.contains(e.getKey().jsonKey) && fileValues.containsKey(e.getKey()))
                write(e.getKey(), fileValues.get(e.getKey()));
        }
        appliedFromPack.clear();

        for (Map.Entry<SettingKey, Object> e : packDefaults.entrySet()) {
            SettingKey key = e.getKey();
            if (userOverrides.contains(key.jsonKey))
                continue;
            write(key, e.getValue());
            appliedFromPack.put(key, e.getValue());
        }
    }

    private void rememberFileValues() {
        fileValues.clear();
        appliedFromPack.clear();
        for (SettingKey key : SettingKey.values())
            fileValues.put(key, read(key));
    }

    public boolean isPackControlled(SettingKey key) {
        return appliedFromPack.containsKey(key);
    }

    public void save() {
        for (Map.Entry<SettingKey, Object> e : appliedFromPack.entrySet()) {
            SettingKey key = e.getKey();
            if (!Objects.equals(read(key), e.getValue()) && !userOverrides.contains(key.jsonKey)) {
                userOverrides.add(key.jsonKey);
                fileValues.put(key, read(key));
            }
        }
        for (SettingKey key : SettingKey.values()) {
            if (userOverrides.contains(key.jsonKey))
                fileValues.put(key, read(key));
        }

        // Write the player's values, not the pack's, for everything the pack still controls.
        Map<SettingKey, Object> current = new EnumMap<>(SettingKey.class);
        for (SettingKey key : appliedFromPack.keySet()) {
            if (userOverrides.contains(key.jsonKey))
                continue;
            current.put(key, read(key));
            write(key, fileValues.get(key));
        }

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try (Writer writer = Files.newBufferedWriter(PATH)) {
            gson.toJson(this, writer);
        } catch (IOException e) {
            ColorLightClient.LOGGER.error("[ColorLight] Failed to write config file {}", PATH, e);
        } finally {
            for (Map.Entry<SettingKey, Object> e : current.entrySet())
                write(e.getKey(), e.getValue());
        }
    }

    private Object read(SettingKey key) {
        try {
            return field(key).get(this);
        } catch (IllegalAccessException | NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    private void write(SettingKey key, Object value) {
        try {
            field(key).set(this, value);
        } catch (IllegalAccessException | NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field(SettingKey key) throws NoSuchFieldException {
        return ColorLightConfig.class.getField(key.field);
    }
}
