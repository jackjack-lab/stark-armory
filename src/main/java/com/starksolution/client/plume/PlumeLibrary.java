package com.starksolution.client.plume;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.starksolution.StarkSolution;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * The values of the jets, one file per state in assets/starkarmory/plumes, read again with F3+T. While tuning, the file
 * the screen saves (the sources of the mod, given by -Dstarkarmory.plumeSource, or config/starkarmory/plumes) wins.
 */
public final class PlumeLibrary implements ResourceManagerReloadListener {
    public static final String HOVER = "hover";
    public static final String FLIGHT = "flight";
    public static final String CHARGE = "charge";
    public static final String TURBO = "turbo";
    public static final String MEGA = "mega";
    public static final String BRAKE = "brake";
    public static final List<String> STATES = List.of(HOVER, FLIGHT, CHARGE, TURBO, MEGA, BRAKE);
    private static final Map<String, PlumeParams> LOADED = new HashMap<>();

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        LOADED.clear();
        for (String state : STATES) {
            PlumeParams values = PlumeParams.turbo();
            Optional<Resource> file = manager.getResource(StarkSolution.id("plumes/" + state + ".json"));
            if (file.isPresent()) {
                try (Reader reader = file.get().openAsReader()) {
                    values.read(JsonParser.parseReader(reader).getAsJsonObject());
                } catch (Exception e) {
                    LogUtils.getLogger().warn("Jet values of {} could not be read: {}", state, e.toString());
                }
            }

            Path tuned = saved(state);
            if (Files.isRegularFile(tuned)) {
                try (Reader reader = Files.newBufferedReader(tuned, StandardCharsets.UTF_8)) {
                    values.read(JsonParser.parseReader(reader).getAsJsonObject());
                } catch (Exception e) {
                    LogUtils.getLogger().warn("Tuned jet values in {} could not be read: {}", tuned, e.toString());
                }
            }

            LOADED.put(state, values);
        }
    }

    public static PlumeParams get(String state) {
        return LOADED.computeIfAbsent(state, name -> PlumeParams.turbo());
    }

    /** Writes the values of that state where they are read from while tuning; gives the file. */
    public static Path save(String state) throws Exception {
        Path out = saved(state);
        Files.createDirectories(out.getParent());
        JsonObject json = get(state).write();
        Files.writeString(out, new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n", StandardCharsets.UTF_8);
        return out;
    }

    private static Path saved(String state) {
        String source = System.getProperty("starkarmory.plumeSource");
        Path folder = source != null && !source.isBlank()
            ? Path.of(source)
            : Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("starkarmory").resolve("plumes");
        return folder.resolve(state + ".json");
    }
}
