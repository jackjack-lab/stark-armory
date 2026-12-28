package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.block.SuitLightBlock;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.SuitLights;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The lights that suits, shots and explosions leave on what is around them. */
@GameTestHolder("starkarmory")
@PrefixGameTestTemplate(false)
public final class LightTests {
    private static boolean lit(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.SUIT_LIGHT.get());
    }

    /** Packs like Photon draw a glow as it is, with no adding of light: any solid black in a glow texture shows as a black square. */
    @GameTest(template = "empty")
    public static void glowTexturesHaveNoSolidBlack(GameTestHelper helper) {
        String[] glows = {"entity/chest_reactor_1_glow", "entity/chest_reactor_2_glow", "entity/chest_reactor_3_glow", "entity/chest_reactor_4_glow",
            "entity/nano_reactor_bleeding_edge_glow", "entity/nano_reactor_mark_50_glow", "entity/nano_reactor_mark_85_glow", "entity/helper_drone_glow", "entity/stabilizer_glow"};
        StringBuilder black = new StringBuilder();
        for (String glow : glows) {
            try (java.io.InputStream in = LightTests.class.getResourceAsStream("/assets/starkarmory/textures/" + glow + ".png")) {
                check(in != null, "missing " + glow);
                java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(in);
                int solid = 0;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int argb = image.getRGB(x, y);
                        int bright = Math.max((argb >> 16) & 255, Math.max((argb >> 8) & 255, argb & 255));
                        solid += (argb >>> 24) >= 128 && bright < 40 ? 1 : 0;
                    }
                }

                if (solid > 0) {
                    black.append(glow).append(' ').append(solid).append("; ");
                }
            } catch (java.io.IOException e) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(glow + ": " + e);
            }
        }

        check(black.isEmpty(), "solid black in " + black);
        helper.succeed();
    }

    /** A light nobody renews goes out by itself, and it never takes the place of a block. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void lightGoesOutAndNeverReplacesBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos air = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos stone = helper.absolutePos(new BlockPos(2, 2, 1));
        level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        check(SuitLights.light(level, air, 12, 3), "no light in the air");
        check(!SuitLights.light(level, stone, 12, 3), "a light took the place of stone");
        check(level.getBlockState(stone).is(Blocks.STONE), "the stone is gone");
        BlockState state = level.getBlockState(air);
        check(lit(level, air) && state.getLightEmission(level, air) == 12, "the light is " + state);
        helper.runAfterDelay(15, () -> {
            check(level.getBlockState(air).isAir(), "still lit: " + level.getBlockState(air));
            helper.succeed();
        });
    }

    /** As long as it is asked for again it stays, then it goes out. */
    @GameTest(template = "empty", timeoutTicks = 80)
    public static void renewedLightStays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 3, 1));
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        int[] age = {0};
        helper.onEachTick(() -> {
            age[0]++;
            if (age[0] <= 25) {
                SuitLights.light(level, pos, 9, 3);
            }

            if (age[0] == 25) {
                check(lit(level, pos), "gone while it was still asked for");
            } else if (age[0] == 45) {
                check(level.getBlockState(pos).isAir(), "still lit: " + level.getBlockState(pos));
                helper.succeed();
            }
        });
    }

    /** Water is never touched: with shaders a block in the water shows as a dark hole. Over the water the air above is lit. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void lightNeverGoesIntoWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 2));
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        check(!SuitLights.light(level, pos, 12, 3), "a light went into the water");
        check(level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource(), "the water changed: " + level.getBlockState(pos));
        check(SuitLights.near(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), 12, 3), "nothing lit over the water");
        check(lit(level, pos.above()) && level.getBlockState(pos).is(Blocks.WATER), "not the air above the water");
        helper.succeed();
    }

    /** A suit in flight lights what is under it; once it stops flying, the light goes out. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void flyingSuitLightsBelow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestSuits.duelist(helper, "mark_3", 3.0);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        AbilityTests.run(helper, player, age -> {
            player.setDeltaMovement(Vec3.ZERO);
            if (age == 15) {
                check(near(level, player), "nothing lit around a suit in flight");
                player.getAbilities().flying = false;
                player.getAbilities().mayfly = false;
                player.onUpdateAbilities();
            } else if (age == 40) {
                // In the dark the reactor still lights what is in front of the chest, more faintly: only the light of the flight goes out.
                check(BlockPos.betweenClosedStream(player.blockPosition().offset(-2, -2, -2), player.blockPosition().offset(2, 3, 2))
                    .noneMatch(pos -> lit(level, pos) && level.getBlockState(pos).getValue(com.starksolution.block.SuitLightBlock.LEVEL) >= com.starksolution.suit.SuitLights.FLIGHT), "still lit after the flight");
                AbilityTests.done(helper, player);
            }
        });
    }

    private static boolean near(ServerLevel level, ServerPlayer player) {
        return BlockPos.betweenClosedStream(player.blockPosition().offset(-2, -2, -2), player.blockPosition().offset(2, 3, 2)).anyMatch(pos -> lit(level, pos));
    }

    /** The glass of a case shows what stands in front of it mirrored, where the eye sees it, cut at the edges; nothing from behind. */
    @GameTest(template = "empty")
    public static void theCaseGlassMirrorsWhatStandsInFront(GameTestHelper helper) {
        net.minecraft.world.phys.Vec3 eye = new net.minecraft.world.phys.Vec3(0.0, 1.0, 2.0);
        com.starksolution.block.GlassMirror glass = new com.starksolution.block.GlassMirror(net.minecraft.world.phys.Vec3.ZERO,
            new net.minecraft.world.phys.Vec3(1.0, 0.0, 0.0), new net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0), new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0),
            -1.0, 1.0, 0.0, 2.0, eye);
        helper.assertTrue(glass.seen(), "The eye is in front of the glass");
        double[] face = glass.onGlass(new net.minecraft.world.phys.Vec3(0.0, 1.0, 1.0));
        helper.assertTrue(face != null && Math.abs(face[0]) < 1.0E-9 && Math.abs(face[1] - 1.0) < 1.0E-9, "Straight ahead at eye height: " + java.util.Arrays.toString(face));
        double[] aside = glass.onGlass(new net.minecraft.world.phys.Vec3(0.5, 1.0, 2.0));
        helper.assertTrue(aside != null && Math.abs(aside[0] - 0.25) < 1.0E-9, "Half way to a point beside the eye: " + java.util.Arrays.toString(aside));
        helper.assertTrue(glass.onGlass(new net.minecraft.world.phys.Vec3(0.0, 1.0, -0.5)) == null, "Nothing behind the glass is mirrored");
        // Drawn nearer than the glass on the same line to the eye: the same place on the screen.
        net.minecraft.world.phys.Vec3 nearer = glass.towardEye(0.5, 1.0, 0.5);
        helper.assertTrue(Math.abs(nearer.z - 0.5) < 1.0E-9 && Math.abs(nearer.x - 0.375) < 1.0E-9 && Math.abs(nearer.y - 1.0) < 1.0E-9, "On the line to the eye: " + nearer);
        // A square half out on the left, carrying a value from 0 to 1 across it: cut where the glass ends, the value half way.
        java.util.List<double[]> cut = glass.clip(java.util.List.of(new double[]{-2.0, 0.5, 0.0}, new double[]{0.0, 0.5, 1.0}, new double[]{0.0, 1.5, 1.0}, new double[]{-2.0, 1.5, 0.0}));
        double left = cut.stream().mapToDouble(c -> c[0]).min().orElse(9.0);
        double carried = cut.stream().filter(c -> Math.abs(c[0] + 1.0) < 1.0E-9).mapToDouble(c -> c[2]).average().orElse(9.0);
        helper.assertTrue(cut.size() == 4 && Math.abs(left + 1.0) < 1.0E-9 && Math.abs(carried - 0.5) < 1.0E-9, "Cut at the edge: " + cut.size() + " corners, left " + left + ", value " + carried);
        helper.assertTrue(glass.clip(java.util.List.of(new double[]{3.0, 0.5}, new double[]{4.0, 0.5}, new double[]{4.0, 1.5})).isEmpty(), "Wholly beside the glass: nothing");
        // One's front faces the glass and is seen in it; one's back is not.
        net.minecraft.world.phys.Vec3 chest = new net.minecraft.world.phys.Vec3(0.0, 1.0, 1.0);
        helper.assertTrue(glass.facesEye(chest, new net.minecraft.world.phys.Vec3(0.0, 0.0, -1.0)), "The front is seen");
        helper.assertFalse(glass.facesEye(chest, new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0)), "The back is not");
        helper.assertFalse(new com.starksolution.block.GlassMirror(net.minecraft.world.phys.Vec3.ZERO, new net.minecraft.world.phys.Vec3(1.0, 0.0, 0.0),
            new net.minecraft.world.phys.Vec3(0.0, 1.0, 0.0), new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0), -1.0, 1.0, 0.0, 2.0, new net.minecraft.world.phys.Vec3(0.0, 1.0, -2.0)).seen(),
            "From inside the case there is no reflection");
        helper.succeed();
    }

    /** With shaders the helmet is the same metal as the rest of its suit: not a paler plastic over a metal body. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyHelmetShinesLikeItsSuit(GameTestHelper helper) throws java.io.IOException {
        java.nio.file.Path assets = net.minecraftforge.fml.ModList.get().getModFileById("starkarmory").getFile().findResource("assets", "starkarmory");
        java.util.List<java.nio.file.Path> models;
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(assets.resolve("geo/armor"))) {
            models = files.filter(path -> path.getFileName().toString().endsWith(".geo.json")).sorted().toList();
        }
        java.util.List<String> pale = new java.util.ArrayList<>();
        int seen = 0;
        for (java.nio.file.Path model : models) {
            String id = model.getFileName().toString().replace(".geo.json", "");
            java.nio.file.Path colours = assets.resolve("textures/armor/" + id + ".png");
            java.nio.file.Path shine = assets.resolve("textures/armor/" + id + "_s.png");
            if (!java.nio.file.Files.exists(colours) || !java.nio.file.Files.exists(shine)) {
                continue;
            }
            seen++;
            // Metal pixels and all pixels: of the helmet, of the rest.
            int[] counts = metal(model, colours, shine);
            double helmet = counts[0] / Math.max(1.0, counts[1]);
            double rest = counts[2] / Math.max(1.0, counts[3]);
            // A helmet painted all over may be less metal than its suit (the green of the Mark 26), but never none at all.
            if (rest > 0.3 && helmet < 0.1) {
                pale.add(id + " " + Math.round(helmet * 100) + "% against " + Math.round(rest * 100) + "%");
            }
        }
        check(seen >= 62, "only " + seen + " suits have their shine");
        check(pale.isEmpty(), "Helmets with no metal on a suit of metal: " + pale);
        helper.succeed();
    }

    private static int[] metal(java.nio.file.Path model, java.nio.file.Path colours, java.nio.file.Path shine) throws java.io.IOException {
        java.awt.image.BufferedImage colour;
        java.awt.image.BufferedImage specular;
        try (java.io.InputStream in = java.nio.file.Files.newInputStream(colours)) {
            colour = javax.imageio.ImageIO.read(in);
        }
        try (java.io.InputStream in = java.nio.file.Files.newInputStream(shine)) {
            specular = javax.imageio.ImageIO.read(in);
        }
        com.google.gson.JsonObject geometry;
        try (java.io.Reader in = java.nio.file.Files.newBufferedReader(model)) {
            geometry = com.google.gson.JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        }
        float scale = colour.getWidth() / geometry.getAsJsonObject("description").get("texture_width").getAsFloat();
        int[] counts = new int[4];
        for (com.google.gson.JsonElement b : geometry.getAsJsonArray("bones")) {
            com.google.gson.JsonObject bone = b.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!bone.has("cubes")) {
                continue;
            }
            int at = name.equals("helmet") || name.equals("faceplate") ? 0 : 2;
            for (com.google.gson.JsonElement c : bone.getAsJsonArray("cubes")) {
                com.google.gson.JsonElement uv = c.getAsJsonObject().get("uv");
                if (!uv.isJsonObject()) {
                    continue;
                }
                for (var face : uv.getAsJsonObject().entrySet()) {
                    com.google.gson.JsonArray from = face.getValue().getAsJsonObject().getAsJsonArray("uv");
                    com.google.gson.JsonArray size = face.getValue().getAsJsonObject().getAsJsonArray("uv_size");
                    float u = from.get(0).getAsFloat() * scale;
                    float v = from.get(1).getAsFloat() * scale;
                    float w = size.get(0).getAsFloat() * scale;
                    float h = size.get(1).getAsFloat() * scale;
                    for (int y = Math.max(0, Math.round(Math.min(v, v + h))); y < Math.min(colour.getHeight(), Math.round(Math.max(v, v + h))); y++) {
                        for (int x = Math.max(0, Math.round(Math.min(u, u + w))); x < Math.min(colour.getWidth(), Math.round(Math.max(u, u + w))); x++) {
                            int s = specular.getRGB(x, y);
                            // Seen, and not a light: the eyes are no metal.
                            if ((colour.getRGB(x, y) >>> 24) < 128 || (s >>> 24) < 255) {
                                continue;
                            }
                            counts[at + 1]++;
                            if ((s >> 8 & 0xFF) >= 230) {
                                counts[at]++;
                            }
                        }
                    }
                }
            }
        }
        return counts;
    }
}
