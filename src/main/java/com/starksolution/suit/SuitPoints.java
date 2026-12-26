package com.starksolution.suit;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.starksolution.StarkSolution;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.SuitArmorItem;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Where each model shoots and thrusts from, in model units (x+ = left, front = -z). Written by tools/suitkit.py next to
 * the geometry; part of the jar and not of the datapack, because it has to match the model on both sides.
 */
public record SuitPoints(Vec3 hand, Vec3 core, List<Vec3> boots, List<Vec3> back) {
    /** Model unit in blocks, with the scale Minecraft draws players at. */
    public static final double UNIT = 0.9375 / 16.0;
    private static final SuitPoints STANDARD = new SuitPoints(
        new Vec3(6.0, 11.0, 0.0), new Vec3(0.0, 20.0, -5.0), List.of(new Vec3(2.1, -0.5, 0.0), new Vec3(-2.1, -0.5, 0.0)), List.of()
    );
    private static final Map<String, SuitPoints> ALL = load();

    public static SuitPoints of(@Nullable SuitDefinition suit) {
        return suit == null ? STANDARD : ALL.getOrDefault(suit.id(), STANDARD);
    }

    public static SuitPoints of(LivingEntity entity) {
        return of(entity instanceof SuitShellEntity shell ? shell.suit() : SuitCapabilities.mounted(entity).suit());
    }

    private static Map<String, SuitPoints> load() {
        Map<String, SuitPoints> all = new HashMap<>();
        try (InputStream in = SuitPoints.class.getResourceAsStream("/data/starkarmory/suit_points.json")) {
            if (in == null) {
                StarkSolution.LOGGER.error("suit_points.json is missing");
                return all;
            }

            JsonObject table = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : table.entrySet()) {
                JsonObject suit = entry.getValue().getAsJsonObject();
                List<Vec3> boots = new ArrayList<>();
                List<Vec3> back = new ArrayList<>();
                for (JsonElement element : suit.getAsJsonArray("thrust")) {
                    Vec3 at = point(element.getAsJsonObject().getAsJsonArray("at"));
                    List<Vec3> group = element.getAsJsonObject().get("part").getAsString().equals("boot") ? boots : back;
                    group.add(at);
                    if (at.x != 0.0) {
                        group.add(new Vec3(-at.x, at.y, at.z));
                    }
                }

                all.put(entry.getKey(), new SuitPoints(point(suit.getAsJsonArray("hand")), point(suit.getAsJsonArray("core")), List.copyOf(boots), List.copyOf(back)));
            }
        } catch (IOException | RuntimeException e) {
            StarkSolution.LOGGER.error("Cannot read suit_points.json", e);
        }

        return all;
    }

    private static Vec3 point(JsonArray values) {
        return new Vec3(values.get(0).getAsDouble(), values.get(1).getAsDouble(), values.get(2).getAsDouble());
    }
}
