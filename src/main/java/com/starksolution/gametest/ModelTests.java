package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Every suit is its own design: no shared geometry, no texture that is another one with new colours. The helmet is left out. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class ModelTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everySuitHasItsOwnDesign(GameTestHelper helper) throws IOException {
        Path assets = ModList.get().getModFileById("starkarmory").getFile().findResource("assets", "starkarmory");
        Map<String, String> shapes = new HashMap<>();
        Map<String, String> drawings = new HashMap<>();
        List<Path> suits;
        try (Stream<Path> files = Files.list(assets.resolve("geo/armor"))) {
            suits = files.filter(ModelTests::isSuit).sorted().toList();
        }
        int seen = 0;
        for (Path file : suits) {
            String id = file.getFileName().toString().replace(".geo.json", "");
            Path texture = assets.resolve("textures/armor/" + id + ".png");
            if (!Files.exists(texture)) {
                continue;
            }
            seen++;
            List<String> shape = new ArrayList<>();
            List<String> drawing = new ArrayList<>();
            read(file, texture, shape, drawing);
            shape.sort(null);
            drawing.sort(null);
            String twin = shapes.put(shape.toString(), id);
            check(twin == null, id + " has the geometry of " + twin);
            twin = drawings.put(drawing.toString(), id);
            check(twin == null, id + " has the texture of " + twin + " with other colours");
        }
        check(seen >= 62, "only " + seen + " suits have a model and a texture");
        helper.succeed();
    }

    private static boolean isSuit(Path path) {
        return path.getFileName().toString().endsWith(".geo.json");
    }

    private static void read(Path file, Path texture, List<String> shape, List<String> drawing) throws IOException {
        BufferedImage image;
        try (InputStream in = Files.newInputStream(texture)) {
            image = ImageIO.read(in);
        }
        JsonObject geometry;
        try (InputStreamReader in = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            geometry = JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        }
        float scale = image.getWidth() / geometry.getAsJsonObject("description").get("texture_width").getAsFloat();
        for (JsonElement b : geometry.getAsJsonArray("bones")) {
            JsonObject bone = b.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!bone.has("cubes") || name.equals("helmet") || name.equals("faceplate")) {
                continue;
            }
            for (JsonElement c : bone.getAsJsonArray("cubes")) {
                JsonObject cube = c.getAsJsonObject();
                shape.add(name + cube.get("origin") + cube.get("size") + cube.get("rotation"));
                if (cube.get("uv").isJsonObject()) {
                    cube.getAsJsonObject("uv").entrySet().forEach(face -> drawing.add(drawingOf(image, face.getValue().getAsJsonObject(), scale)));
                }
            }
        }
    }

    /** The face with its colours replaced by the order in which they appear. */
    private static String drawingOf(BufferedImage image, JsonObject face, float scale) {
        JsonArray uv = face.getAsJsonArray("uv");
        JsonArray size = face.getAsJsonArray("uv_size");
        float u = uv.get(0).getAsFloat() * scale;
        float v = uv.get(1).getAsFloat() * scale;
        float w = size.get(0).getAsFloat() * scale;
        float h = size.get(1).getAsFloat() * scale;
        int x0 = Math.round(Math.min(u, u + w));
        int y0 = Math.round(Math.min(v, v + h));
        int x1 = Math.min(image.getWidth(), Math.round(Math.max(u, u + w)));
        int y1 = Math.min(image.getHeight(), Math.round(Math.max(v, v + h)));
        Map<Integer, Integer> order = new HashMap<>();
        StringBuilder out = new StringBuilder().append(x1 - x0).append('x').append(y1 - y0).append(':');
        for (int y = Math.max(0, y0); y < y1; y++) {
            for (int x = Math.max(0, x0); x < x1; x++) {
                int color = image.getRGB(x, y);
                Integer known = order.putIfAbsent(color, order.size());
                out.append(known == null ? order.size() - 1 : known).append(',');
            }
        }
        return out.toString();
    }
}
