package com.sbob.smartlootsort.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sbob.smartlootsort.SmartLootSortMod;
import com.sbob.smartlootsort.SortMode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

/**
 * JSON storage and file exchange for named presets. Such presets are loaded from the mod
 * resources (read-only, listed first) and from {@code config/smartlootsort/presets/*.json}.
 * Exported configs are written to the player's Downloads folder; imported JSON is fully
 * validated before it is turned into a {@link HighlightSettings.Snapshot}; applying the
 * snapshot is atomic.
 */
public final class PresetManager {
    public static final int FORMAT_VERSION = 1;
    public static final int MAX_NAME_LENGTH = 32;
    private static final String BUILT_IN_DIRECTORY = "assets/smartlootsort/presets/";
    /** Read-only presets shipped inside the mod jar, in display order. */
    private static final List<String> BUILT_IN_PRESET_IDS = List.of(
            "vanilla_legendary",
            "rare_blocks",
            "funtime_valuables",
            "holyworld_valuables",
            "pvp_gear");
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
    private static final Pattern ILLEGAL_FILE_CHARS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    private static final Pattern RESERVED_WINDOWS_NAMES =
            Pattern.compile("(?i)^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])$");
    private static final Pattern HEX_COLOR = Pattern.compile("#?[0-9a-fA-F]{6}");

    /**
     * A preset entry shown in the Presets page. User presets point to a JSON file in the
     * config folder; built-in presets have no file and are read from the mod resources.
     */
    public record PresetDescriptor(String name, @Nullable Path path, @Nullable String resource) {
        public boolean builtIn() {
            return this.resource != null;
        }
    }

    public static final class PresetFormatException extends Exception {
        public PresetFormatException(String message) {
            super(message);
        }

        public PresetFormatException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private PresetManager() {
    }

    public static Path presetsDirectory() {
        return FMLPaths.CONFIGDIR.get().resolve("smartlootsort").resolve("presets");
    }

    /**
     * Converts a user-entered preset name into a safe file name (without extension).
     * Illegal path characters are replaced with underscores; empty names are rejected.
     */
    public static String sanitizeName(String rawName) throws PresetFormatException {
        if (rawName == null) {
            throw new PresetFormatException("Preset name is missing");
        }
        String name = rawName.trim();
        if (name.isEmpty()) {
            throw new PresetFormatException("Preset name is empty");
        }
        name = ILLEGAL_FILE_CHARS.matcher(name).replaceAll("_");
        while (name.endsWith(".") || name.endsWith(" ")) {
            name = name.substring(0, name.length() - 1);
        }
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH).trim();
            while (name.endsWith(".") || name.endsWith(" ")) {
                name = name.substring(0, name.length() - 1);
            }
        }
        if (name.isEmpty()) {
            throw new PresetFormatException("Preset name is empty");
        }
        if (RESERVED_WINDOWS_NAMES.matcher(name).matches()) {
            name = "_" + name;
        }
        return name;
    }

    public static List<PresetDescriptor> listPresets() {
        List<PresetDescriptor> presets = new ArrayList<>();
        for (String id : BUILT_IN_PRESET_IDS) {
            presets.add(new PresetDescriptor(id, null, BUILT_IN_DIRECTORY + id + ".json"));
        }

        Path directory = presetsDirectory();
        if (!Files.isDirectory(directory)) {
            return presets;
        }
        List<PresetDescriptor> userPresets = new ArrayList<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        String name = fileName.substring(0, fileName.length() - 5);
                        userPresets.add(new PresetDescriptor(name, path, null));
                    });
        } catch (IOException e) {
            SmartLootSortMod.LOGGER.warn("Could not list presets in {}", directory, e);
            return presets;
        }
        userPresets.sort(Comparator.comparing(PresetDescriptor::name, String.CASE_INSENSITIVE_ORDER));
        presets.addAll(userPresets);
        return presets;
    }

    public static Path savePreset(String rawName, HighlightSettings.Snapshot snapshot)
            throws IOException, PresetFormatException {
        String name = sanitizeName(rawName);
        Path directory = presetsDirectory();
        Files.createDirectories(directory);
        Path target = directory.resolve(name + ".json");
        String json = toJson(snapshot, name);

        // Write a sibling temporary file first and replace the target, so a failed write
        // never leaves a half-written preset on disk.
        Path temp = Files.createTempFile(directory, "preset-", ".tmp");
        try {
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        return target;
    }

    public static HighlightSettings.Snapshot loadPreset(Path file)
            throws IOException, PresetFormatException {
        String json = Files.readString(file, StandardCharsets.UTF_8);
        return fromJson(json);
    }

    /** Loads a built-in preset from the mod resources or a user preset from its JSON file. */
    public static HighlightSettings.Snapshot loadPreset(PresetDescriptor descriptor)
            throws IOException, PresetFormatException {
        if (descriptor.builtIn()) {
            return loadBuiltInPreset(descriptor.resource());
        }
        if (descriptor.path() == null) {
            throw new IOException("Preset has no file: " + descriptor.name());
        }
        return loadPreset(descriptor.path());
    }

    private static HighlightSettings.Snapshot loadBuiltInPreset(@Nullable String resource)
            throws IOException, PresetFormatException {
        if (resource == null) {
            throw new IOException("Built-in preset resource is missing");
        }
        String json;
        InputStream stream = PresetManager.class.getResourceAsStream("/" + resource);
        if (stream == null) {
            ClassLoader loader = PresetManager.class.getClassLoader();
            stream = loader == null ? null : loader.getResourceAsStream(resource);
        }
        if (stream == null) {
            throw new IOException("Built-in preset resource is missing: " + resource);
        }
        try (InputStream in = stream) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        return fromJson(json);
    }

    public static void deletePreset(Path file) throws IOException {
        Files.deleteIfExists(file);
    }

    /** Deletes a user preset; built-in presets are read-only and cannot be removed. */
    public static void deletePreset(PresetDescriptor descriptor) throws IOException {
        if (descriptor.builtIn() || descriptor.path() == null) {
            throw new IOException("Built-in presets cannot be deleted: " + descriptor.name());
        }
        deletePreset(descriptor.path());
    }

    public static Path exportToFile(HighlightSettings.Snapshot snapshot, @Nullable String rawName)
            throws IOException, PresetFormatException {
        boolean named = rawName != null && !rawName.isBlank();
        String base = named ? "smartlootsort-" + sanitizeName(rawName) : "smartlootsort-config";
        String json = toJson(snapshot, named ? rawName.trim() : "export");
        Path directory = exportsDirectory();
        Files.createDirectories(directory);
        for (int attempt = 1; attempt <= 1000; attempt++) {
            String suffix = attempt == 1 ? "" : " (" + attempt + ")";
            Path target = directory.resolve(base + suffix + ".json");
            if (Files.exists(target)) {
                continue;
            }
            Path temp = Files.createTempFile(directory, "smartlootsort-", ".tmp");
            try {
                Files.writeString(temp, json, StandardCharsets.UTF_8);
                try {
                    Files.move(temp, target);
                } catch (FileAlreadyExistsException e) {
                    continue;
                }
            } finally {
                Files.deleteIfExists(temp);
            }
            return target;
        }
        throw new IOException("Could not find a free export file name in " + directory);
    }

    /**
     * Folder used for exported config files: the player's Downloads directory when available,
     * otherwise an {@code exports} folder next to the game.
     */
    public static Path exportsDirectory() {
        String home = System.getProperty("user.home");
        if (home != null && !home.isBlank()) {
            Path downloads = Path.of(home, "Downloads");
            try {
                if (!Files.exists(downloads)) {
                    Files.createDirectories(downloads);
                }
                if (Files.isDirectory(downloads) && Files.isWritable(downloads)) {
                    return downloads;
                }
            } catch (IOException | SecurityException e) {
                SmartLootSortMod.LOGGER.warn("Could not use Downloads folder {}", downloads, e);
            }
        }
        Path fallback = FMLPaths.GAMEDIR.get().resolve("exports");
        try {
            Files.createDirectories(fallback);
        } catch (IOException | SecurityException e) {
            SmartLootSortMod.LOGGER.warn("Could not create export folder {}", fallback, e);
        }
        return fallback;
    }

    /** Root game directory, used as a shortcut in the import file picker. */
    public static Path gameDirectory() {
        return FMLPaths.GAMEDIR.get();
    }

    /**
     * Lists the entries shown in the import file picker: sub-folders first, then {@code *.json}
     * files, both sorted case-insensitively. Hidden entries and other files are skipped.
     */
    public static List<Path> listJsonDirectory(Path directory) throws IOException {
        if (directory == null || !Files.isDirectory(directory)) {
            return List.of();
        }
        List<Path> result = new ArrayList<>();
        try (Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> {
                String fileName = path.getFileName().toString();
                if (fileName.startsWith(".")) {
                    return false;
                }
                return Files.isDirectory(path)
                        || fileName.toLowerCase(Locale.ROOT).endsWith(".json");
            }).limit(2000).forEach(result::add);
        }
        result.sort(Comparator.comparing((Path path) -> !Files.isDirectory(path))
                .thenComparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public static String toJson(HighlightSettings.Snapshot snapshot, @Nullable String name) {
        JsonObject root = new JsonObject();
        root.addProperty("format", FORMAT_VERSION);
        if (name != null && !name.isBlank()) {
            root.addProperty("name", name);
        }
        root.addProperty("mod_enabled", snapshot.modEnabled());
        root.addProperty("highlight_enabled", snapshot.highlightEnabled());
        root.addProperty("particles_enabled", snapshot.particlesEnabled());
        root.addProperty("cursor_trail_enabled", snapshot.cursorTrailEnabled());
        root.addProperty("sounds_enabled", snapshot.soundEnabled());
        root.addProperty("max_effect_distance", snapshot.maxEffectDistance());
        root.addProperty("max_active_items", snapshot.maxActiveItems());
        root.addProperty("max_active_blocks", snapshot.maxActiveBlocks());
        root.addProperty("sort_mode", snapshot.sortMode().name());

        JsonArray lockedSlots = new JsonArray();
        for (Integer slot : snapshot.lockedSlots()) {
            lockedSlots.add(slot);
        }
        root.add("locked_slots", lockedSlots);

        JsonObject areas = new JsonObject();
        for (ParticleArea area : ParticleArea.values()) {
            JsonObject areaJson = new JsonObject();
            areaJson.addProperty("particles",
                    snapshot.areaParticles().getOrDefault(area, Boolean.TRUE));
            if (area.hasSlotHighlight()) {
                areaJson.addProperty("highlight",
                        snapshot.areaHighlights().getOrDefault(area, Boolean.TRUE));
            }
            areaJson.addProperty("count",
                    snapshot.areaParticleCounts().getOrDefault(area, 0));
            areas.add(area.key(), areaJson);
        }
        root.add("areas", areas);

        root.add("items", entriesToJson(snapshot.items()));
        root.add("blocks", entriesToJson(snapshot.blocks()));
        return GSON.toJson(root);
    }

    private static JsonObject entriesToJson(Map<ResourceLocation, HighlightEntry> entries) {
        JsonObject result = new JsonObject();
        List<ResourceLocation> ids = new ArrayList<>(entries.keySet());
        ids.sort(Comparator.comparing(ResourceLocation::toString));
        for (ResourceLocation id : ids) {
            result.add(id.toString(), entryToJson(entries.get(id)));
        }
        return result;
    }

    private static JsonObject entryToJson(HighlightEntry entry) {
        JsonObject json = new JsonObject();
        json.addProperty("rarity", entry.getRarity().name());
        json.addProperty("color", String.format(Locale.ROOT, "#%06X", entry.getColor()));
        json.addProperty("particles", entry.getParticleOverride().name());
        json.addProperty("style", entry.getParticleStyle().name());
        json.addProperty("removed", entry.isRemoved());
        json.addProperty("pattern", entry.getParticlePattern().name());
        json.addProperty("beam", entry.isLootBeam());
        json.addProperty("beam_height", round(entry.getBeamHeight(), 2));
        json.addProperty("sound", entry.isLootSound());
        json.addProperty("sound_type", entry.getLootSoundType().name());
        json.addProperty("sound_pitch", round(entry.getLootSoundPitch(), 3));
        json.addProperty("sort_priority", entry.getSortPriority());
        return json;
    }

    private static double round(float value, int decimals) {
        double factor = Math.pow(10.0, decimals);
        return Math.round(value * factor) / factor;
    }

    /**
     * Parses and validates preset JSON. Unknown top-level fields are ignored for forward
     * compatibility; malformed known fields, invalid enum names and invalid IDs are rejected.
     */
    public static HighlightSettings.Snapshot fromJson(String json) throws PresetFormatException {
        if (json == null || json.isBlank()) {
            throw new PresetFormatException("Preset JSON is empty");
        }
        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(json);
        } catch (JsonParseException | IllegalStateException e) {
            throw new PresetFormatException("Preset JSON is malformed", e);
        }
        if (!parsed.isJsonObject()) {
            throw new PresetFormatException("Preset root must be a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();
        int format = requireInt(root, "format");
        if (format != FORMAT_VERSION) {
            throw new PresetFormatException("Unsupported preset format: " + format);
        }
        if (root.has("name") && !root.get("name").isJsonNull()) {
            optionalString(root, "name");
        }

        HighlightSettings.Snapshot defaults = HighlightSettings.defaultSnapshot();
        boolean modEnabled = optionalBoolean(root, "mod_enabled", defaults.modEnabled());
        boolean highlightEnabled = optionalBoolean(root, "highlight_enabled", defaults.highlightEnabled());
        boolean particlesEnabled = optionalBoolean(root, "particles_enabled", defaults.particlesEnabled());
        boolean cursorTrailEnabled = optionalBoolean(root, "cursor_trail_enabled", defaults.cursorTrailEnabled());
        boolean soundEnabled = optionalBoolean(root, "sounds_enabled", defaults.soundEnabled());
        int maxDistance = HighlightSettings.clampEffectDistance(
                optionalInt(root, "max_effect_distance", defaults.maxEffectDistance()));
        int maxItems = HighlightSettings.clampMaxActiveItems(
                optionalInt(root, "max_active_items", defaults.maxActiveItems()));
        int maxBlocks = HighlightSettings.clampMaxActiveBlocks(
                optionalInt(root, "max_active_blocks", defaults.maxActiveBlocks()));
        SortMode sortMode = optionalEnum(root, "sort_mode", SortMode.class, defaults.sortMode());

        Set<Integer> lockedSlots = new TreeSet<>();
        if (root.has("locked_slots") && !root.get("locked_slots").isJsonNull()) {
            JsonElement lockedElement = root.get("locked_slots");
            if (!lockedElement.isJsonArray()) {
                throw new PresetFormatException("locked_slots must be an array");
            }
            for (JsonElement slotElement : lockedElement.getAsJsonArray()) {
                int slot = arrayInt(slotElement, "locked_slots");
                if (!HighlightSettings.isMainInventorySlot(slot)) {
                    throw new PresetFormatException("Locked slot is outside the main inventory: " + slot);
                }
                lockedSlots.add(slot);
            }
        }

        EnumMap<ParticleArea, Boolean> areaParticles = new EnumMap<>(ParticleArea.class);
        EnumMap<ParticleArea, Boolean> areaHighlights = new EnumMap<>(ParticleArea.class);
        EnumMap<ParticleArea, Integer> areaCounts = new EnumMap<>(ParticleArea.class);
        for (ParticleArea area : ParticleArea.values()) {
            areaParticles.put(area, defaults.areaParticles().getOrDefault(area, Boolean.TRUE));
            areaHighlights.put(area, defaults.areaHighlights().getOrDefault(area, Boolean.TRUE));
            areaCounts.put(area, defaults.areaParticleCounts().getOrDefault(area, 0));
        }
        if (root.has("areas") && !root.get("areas").isJsonNull()) {
            JsonElement areasElement = root.get("areas");
            if (!areasElement.isJsonObject()) {
                throw new PresetFormatException("areas must be an object");
            }
            JsonObject areas = areasElement.getAsJsonObject();
            for (ParticleArea area : ParticleArea.values()) {
                JsonElement areaElement = areas.get(area.key());
                if (areaElement == null || areaElement.isJsonNull()) {
                    continue;
                }
                if (!areaElement.isJsonObject()) {
                    throw new PresetFormatException("areas." + area.key() + " must be an object");
                }
                JsonObject areaJson = areaElement.getAsJsonObject();
                areaParticles.put(area, optionalBoolean(areaJson, "particles", areaParticles.get(area)));
                if (area.hasSlotHighlight()) {
                    areaHighlights.put(area, optionalBoolean(areaJson, "highlight",
                            areaHighlights.get(area)));
                }
                int count = optionalInt(areaJson, "count", areaCounts.get(area));
                areaCounts.put(area, Math.max(0, Math.min(HighlightSettings.MAX_AREA_PARTICLE_COUNT, count)));
            }
        }

        Map<ResourceLocation, HighlightEntry> items = parseEntries(root, "items");
        Map<ResourceLocation, HighlightEntry> blocks = parseEntries(root, "blocks");
        return new HighlightSettings.Snapshot(modEnabled, highlightEnabled, particlesEnabled,
                cursorTrailEnabled, soundEnabled, maxDistance, maxItems, maxBlocks, sortMode,
                lockedSlots, areaParticles, areaHighlights, areaCounts, items, blocks);
    }

    private static Map<ResourceLocation, HighlightEntry> parseEntries(JsonObject root, String field)
            throws PresetFormatException {
        Map<ResourceLocation, HighlightEntry> entries = new LinkedHashMap<>();
        JsonElement element = root.get(field);
        if (element == null || element.isJsonNull()) {
            return entries;
        }
        if (!element.isJsonObject()) {
            throw new PresetFormatException(field + " must be an object");
        }
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
            if (id == null) {
                throw new PresetFormatException("Invalid resource location in " + field + ": "
                        + entry.getKey());
            }
            if (!entry.getValue().isJsonObject()) {
                throw new PresetFormatException(field + "." + entry.getKey() + " must be an object");
            }
            entries.put(id, parseEntry(id, entry.getValue().getAsJsonObject()));
        }
        return entries;
    }

    private static HighlightEntry parseEntry(ResourceLocation id, JsonObject json)
            throws PresetFormatException {
        HighlightRarity rarity = optionalEnum(json, "rarity", HighlightRarity.class, HighlightRarity.COMMON);
        int color = optionalColor(json, "color", rarity.defaultColor());
        ParticleOverride particles = optionalEnum(json, "particles", ParticleOverride.class,
                ParticleOverride.DEFAULT);
        ParticleStyle style = optionalEnum(json, "style", ParticleStyle.class,
                rarity.defaultParticleStyle());
        boolean removed = optionalBoolean(json, "removed", false);
        ParticlePattern pattern = optionalEnum(json, "pattern", ParticlePattern.class,
                rarity.defaultParticlePattern());
        boolean beam = optionalBoolean(json, "beam", rarity.defaultLootBeam());
        float beamHeight = (float) optionalDouble(json, "beam_height", rarity.defaultBeamHeight());
        boolean sound = optionalBoolean(json, "sound", rarity.defaultLootSound());
        LootSoundType soundType = optionalEnum(json, "sound_type", LootSoundType.class,
                rarity.defaultLootSoundType());
        float soundPitch = (float) optionalDouble(json, "sound_pitch", rarity.defaultLootSoundPitch());
        int sortPriority = optionalInt(json, "sort_priority", 0);
        return new HighlightEntry(id, rarity, color, particles, style, removed, pattern,
                beam, beamHeight, sound, soundType, soundPitch, sortPriority);
    }

    private static int requireInt(JsonObject object, String key) throws PresetFormatException {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            throw new PresetFormatException("Missing required field: " + key);
        }
        return arrayInt(element, key);
    }

    private static int arrayInt(JsonElement element, String field) throws PresetFormatException {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new PresetFormatException(field + " must be an integer");
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value) || value != Math.rint(value)
                || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new PresetFormatException(field + " must be an integer");
        }
        return (int) value;
    }

    private static int optionalInt(JsonObject object, String key, int fallback)
            throws PresetFormatException {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        return arrayInt(element, key);
    }

    private static double optionalDouble(JsonObject object, String key, double fallback)
            throws PresetFormatException {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new PresetFormatException(key + " must be a number");
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value)) {
            throw new PresetFormatException(key + " must be a finite number");
        }
        return value;
    }

    private static boolean optionalBoolean(JsonObject object, String key, boolean fallback)
            throws PresetFormatException {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            throw new PresetFormatException(key + " must be a boolean");
        }
        return element.getAsBoolean();
    }

    private static String optionalString(JsonObject object, String key)
            throws PresetFormatException {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new PresetFormatException(key + " must be a string");
        }
        return element.getAsString();
    }

    private static <E extends Enum<E>> E optionalEnum(JsonObject object, String key,
            Class<E> enumType, E fallback) throws PresetFormatException {
        String text = optionalString(object, key);
        if (text == null || text.isBlank()) {
            return fallback;
        }
        for (E value : enumType.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(text.trim())) {
                return value;
            }
        }
        throw new PresetFormatException("Invalid " + key + " value: " + text);
    }

    private static int optionalColor(JsonObject object, String key, int fallback)
            throws PresetFormatException {
        String text = optionalString(object, key);
        if (text == null || text.isBlank()) {
            return fallback;
        }
        String trimmed = text.trim();
        if (!HEX_COLOR.matcher(trimmed).matches()) {
            throw new PresetFormatException("Invalid " + key + " color: " + text);
        }
        String digits = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
        try {
            return Integer.parseInt(digits, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            throw new PresetFormatException("Invalid " + key + " color: " + text, e);
        }
    }
}
