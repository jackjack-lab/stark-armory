package com.starksolution.gametest;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

/** Development only: pictures and films of the mod, with a camera that flies on its own and a recorder. STARK_GALLERY=show_... */
@EventBusSubscriber(modid = "starkarmory", value = Dist.CLIENT)
public final class Showreel {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int FPS = 30;

    // ---- camera

    /** One movement of the camera. Places and targets change with the frame. */
    private record Move(int from, int to, Function<Float, Vec3> anchor, Vec3 a, Vec3 b, Function<Float, Vec3> target, Vec3 lookA, Vec3 lookB, double fovA, double fovB) {
    }

    private static final List<Move> MOVES = new ArrayList<>();
    private static java.lang.reflect.Method place;
    private static java.lang.reflect.Method turn;
    static final Function<Float, Vec3> WORLD = partial -> Vec3.ZERO;
    static final Function<Float, Vec3> ME = partial -> MC.player.getPosition(partial);

    /** From one tick to another, softly from a to b, looking from lookA to lookB; all of them relative to their anchors. */
    static void cam(int from, int to, Function<Float, Vec3> anchor, Vec3 a, Vec3 b, Function<Float, Vec3> target, Vec3 lookA, Vec3 lookB, double fovA, double fovB) {
        MOVES.add(new Move(from, to, anchor, a, b, target, lookA, lookB, fovA, fovB));
    }

    private static Move current(float now) {
        Move found = null;
        for (Move move : MOVES) {
            if (now >= move.from && now < move.to) {
                found = move;
            }
        }

        return found;
    }

    private static float soft(Move move, float now) {
        float t = Mth.clamp((now - move.from) / (move.to - move.from), 0.0F, 1.0F);
        // Nearly even, only the ends are rounded.
        return Mth.lerp(0.5F, t, t * t * (3.0F - 2.0F * t));
    }

    @SubscribeEvent
    public static void aim(ViewportEvent.ComputeCameraAngles event) {
        float now = VisualCheck.clock() + (float)event.getPartialTick();
        Move move = MOVES.isEmpty() ? null : current(now);
        if (move == null) {
            return;
        }

        float t = soft(move, now);
        float partial = (float)event.getPartialTick();
        Vec3 eye = move.anchor.apply(partial).add(move.a.lerp(move.b, t));
        Vec3 way = move.target.apply(partial).add(move.lookA.lerp(move.lookB, t)).subtract(eye);
        try {
            if (place == null) {
                // Found by what it takes: outside of development it has another name.
                place = java.util.Arrays.stream(Camera.class.getDeclaredMethods())
                    .filter(method -> java.util.Arrays.equals(method.getParameterTypes(), new Class<?>[]{Vec3.class}))
                    .findFirst().orElseThrow();
                place.setAccessible(true);
            }

            if (turn == null) {
                // The angles alone leave the camera's own rotation behind, and every particle faces that one: seen from the side they vanish.
                turn = java.util.Arrays.stream(Camera.class.getDeclaredMethods())
                    .filter(method -> java.util.Arrays.equals(method.getParameterTypes(), new Class<?>[]{float.class, float.class}))
                    .filter(method -> !method.getName().equals("setAnglesInternal"))
                    .findFirst().orElseThrow();
                turn.setAccessible(true);
            }

            float yaw = (float)Math.toDegrees(Math.atan2(-way.x, way.z));
            float pitch = (float)Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance()));
            place.invoke(event.getCamera(), eye);
            turn.invoke(event.getCamera(), yaw, pitch);
            event.setYaw(yaw);
            event.setPitch(pitch);
            event.setRoll(0.0F);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SubscribeEvent
    public static void lens(ViewportEvent.ComputeFov event) {
        Move move = MOVES.isEmpty() || !event.usedConfiguredFov() ? null : current(VisualCheck.clock() + (float)event.getPartialTick());
        if (move != null) {
            event.setFOV(Mth.lerp(soft(move, VisualCheck.clock() + (float)event.getPartialTick()), move.fovA, move.fovB));
        }
    }

    // ---- recorder

    private static String film;
    private static int frames;
    /** While filming, the time of the whole game: every frame is one thirtieth of a second, however long it took to draw. */
    private static volatile long gameTime;
    private static double glfwStart;
    private static long started;
    private static ServerSocket door;
    private static Process encoder;
    private static Thread writer;
    private static ArrayBlockingQueue<ByteBuffer> full;
    private static ArrayBlockingQueue<ByteBuffer> free;
    private static PrintWriter sounds;
    private static final List<SoundInstance> LOOPS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final ByteBuffer END = ByteBuffer.allocate(0);

    static void record(int from, int to, String name) {
        VisualCheck.at(from, () -> start(name));
        VisualCheck.at(to, Showreel::stop);
    }

    private static void start(String name) {
        RenderTarget target = MC.getMainRenderTarget();
        try {
            File out = new File(MC.gameDirectory, "film");
            out.mkdirs();
            door = new ServerSocket(0, 1, InetAddress.getByAddress(new byte[]{127, 0, 0, 1}));
            door.setSoTimeout(8000);
            encoder = new ProcessBuilder(
                "ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", target.width + "x" + target.height, "-r", "" + FPS, "-i", "tcp://127.0.0.1:" + door.getLocalPort(),
                "-vf", "vflip,crop=trunc(iw/2)*2:trunc(ih/2)*2", "-c:v", "libx264", "-preset", "ultrafast", "-crf", "12", "-pix_fmt", "yuv420p", new File(out, name + ".mp4").getPath()
            ).redirectError(new File(out, name + ".log")).start();
            sounds = new PrintWriter(new File(out, name + ".sounds"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }

        full = new ArrayBlockingQueue<>(64);
        free = new ArrayBlockingQueue<>(64);
        for (int i = 0; i < 12; i++) {
            free.add(MemoryUtil.memAlloc(target.width * target.height * 4));
        }

        writer = new Thread(() -> {
            try (Socket socket = door.accept(); OutputStream out = socket.getOutputStream()) {
                byte[] bytes = new byte[target.width * target.height * 4];
                for (ByteBuffer one = full.take(); one != END; one = full.take()) {
                    one.rewind();
                    one.get(bytes);
                    free.put(one);
                    out.write(bytes);
                }
            } catch (IOException | InterruptedException e) {
                com.starksolution.StarkSolution.LOGGER.error("film", e);
            }
        }, "film");
        writer.start();
        LOOPS.clear();
        frames = 0;
        film = name;
        started = System.nanoTime();
        gameTime = Util.getNanos();
        glfwStart = GLFW.glfwGetTime();
        Util.timeSource = () -> gameTime;
    }

    private static void stop() {
        com.starksolution.StarkSolution.LOGGER.info("FILM {} {} frames in {} s", film, frames, (System.nanoTime() - started) / 1000000000L);
        film = null;
        // From here on the clock runs by itself again, from where the film left it.
        long behind = System.nanoTime() - gameTime;
        Util.timeSource = () -> System.nanoTime() - behind;
        try {
            full.put(END);
            writer.join();
            encoder.waitFor();
            door.close();
        } catch (InterruptedException | IOException e) {
            throw new IllegalStateException(e);
        }

        sounds.close();
        free.forEach(MemoryUtil::memFree);
    }

    @SubscribeEvent
    public static void frame(RenderTickEvent event) {
        if (film == null || event.phase != Phase.END) {
            return;
        }

        ByteBuffer buffer;
        try {
            buffer = free.poll(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            return;
        }

        if (buffer == null) {
            throw new IllegalStateException("the encoder has stopped");
        }

        RenderTarget target = MC.getMainRenderTarget();
        buffer.clear();
        target.bindRead();
        GlStateManager._pixelStore(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
        target.unbindRead();
        full.add(buffer);
        frames++;
        gameTime += 1_000_000_000L / FPS;
        GLFW.glfwSetTime(glfwStart + frames / (double)FPS);
    }

    private static double seconds() {
        return frames / (double)FPS;
    }

    @SubscribeEvent
    public static void sound(PlaySoundSourceEvent event) {
        SoundInstance sound = event.getSound();
        if (film == null) {
            return;
        }

        if (sound.isLooping()) {
            LOOPS.add(sound);
        } else {
            log("ONE", sound);
        }
    }

    private static void log(String kind, SoundInstance sound) {
        double far = sound.isRelative() ? 0.0 : MC.gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(sound.getX(), sound.getY(), sound.getZ()));
        sounds.println(String.format(
            Locale.ROOT, "%s %.3f %s %d %.3f %.3f %.1f", kind, seconds(), sound.getSound().getPath(), System.identityHashCode(sound), sound.getVolume(), sound.getPitch(), far));
    }

    @SubscribeEvent
    public static void loops(ClientTickEvent event) {
        if (film != null && event.phase == Phase.END) {
            LOOPS.removeIf(sound -> !MC.getSoundManager().isActive(sound));
            LOOPS.forEach(sound -> log("LOOP", sound));
        }
    }

    // ---- scenes

    private Showreel() {
    }

    static void script(String wanted) {
        VisualCheck.server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            ServerLevel level = p.serverLevel();
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, level.getServer());
            level.setWeatherParameters(1000000, 0, false, false);
        });
        VisualCheck.at(2, () -> MC.options.hideGui = true);
        // What the mod hands to a new player arrives a little after the start.
        VisualCheck.server(140, p -> {
            com.starksolution.StarkSolution.LOGGER.info("SHOW holding {} and {}", p.getMainHandItem(), p.getOffhandItem());
            p.getInventory().items.clear();
            p.getInventory().offhand.clear();
            p.inventoryMenu.broadcastFullState();
        });
        VisualCheck.at(158, () -> com.starksolution.StarkSolution.LOGGER.info("SHOW client holding {} and {}", MC.player.getMainHandItem(), MC.player.getOffhandItem()));
        if ("show_scout".equals(wanted)) {
            scout();
        } else if ("show_set".equals(wanted)) {
            set();
        } else if ("show_lab".equals(wanted)) {
            lab();
        } else if ("show_nano".equals(wanted)) {
            nano();
        } else if ("show_legion".equals(wanted)) {
            legion();
        } else if ("show_party".equals(wanted)) {
            party();
        } else if ("show_fly".equals(wanted)) {
            fly();
        } else if ("show_mech".equals(wanted)) {
            mech();
        } else if ("show_call".equals(wanted)) {
            call();
        } else if ("show_extras".equals(wanted)) {
            extras();
        } else if ("show_case".equals(wanted)) {
            glass();
        } else if ("show_fall".equals(wanted)) {
            fall();
        } else if ("show_coast".equals(wanted)) {
            coast();
        } else if ("show_villa".equals(wanted)) {
            villa();
        } else if ("show_trailer".equals(wanted)) {
            trailer();
        }

        // Far mountains drawn before their light arrived stay black.
        VisualCheck.at(105, () -> MC.levelRenderer.allChanged());
    }

    private static void empty(net.minecraft.server.level.ServerPlayer p) {
        p.getInventory().items.clear();
        p.getInventory().offhand.clear();
        p.inventoryMenu.broadcastFullState();
    }

    /** Hands on the stick: so many degrees a tick, and softly to this pitch. */
    private static void steer(int from, int to, double yaw, float pitch) {
        for (int t = from; t < to; t++) {
            VisualCheck.at(t, () -> MC.player.turn(yaw / 0.15, (pitch - MC.player.getXRot())));
        }
    }

    /** A suit opens from behind and is walked into, then one called with the glasses comes in pieces. */
    private static void call() {
        stand(5, 1, 0, 0, null, 23450L);
        VisualCheck.server(8, p -> {
            VisualCheck.strip(p);
            com.starksolution.data.StarkPlayerData.get(p).orElseThrow().setImplant(true);
            for (int i : new int[]{2, 6, 8, 10, 11, 16}) {
                BlockPos at = HOME.offset(-16, 0, -17 + i * 2);
                SuitPlaceTests.inCase(p.serverLevel(), at, p.getUUID(), WALL[i]);
                for (BlockPos half : new BlockPos[]{at, at.above()}) {
                    p.serverLevel().setBlock(half, p.serverLevel().getBlockState(half).setValue(com.starksolution.block.HallOfArmorBlock.FACING, net.minecraft.core.Direction.EAST), 18);
                }
            }
        });
        VisualCheck.server(150, p -> {
            var suit = TestSuits.suit("mark_7");
            var shell = com.starksolution.entity.SuitShellEntity.create(p.serverLevel(), suit, TestSuits.items(suit), p.position().add(5.0, 0.0, 0.0), -90.0F, null, p.getUUID());
            p.serverLevel().addFreshEntity(shell);
        });
        record(160, 530, "call");
        cam(150, 262, PAD, v(-0.9, 2.1, 2.5), v(-2.9, 1.7, 3.3), PAD, v(-3.9, 1.0, 0), v(-4.2, 1.0, 0), 58, 52);
        VisualCheck.server(172, p -> p.serverLevel().getEntitiesOfClass(com.starksolution.entity.SuitShellEntity.class, p.getBoundingBox().inflate(12.0)).forEach(shell -> shell.openFor(p)));
        VisualCheck.hold(196, MC.options.keyUp, true);
        for (int t = 185; t <= 255; t += 7) {
            VisualCheck.shoot(t, "p_open_" + t);
        }

        VisualCheck.hold(219, MC.options.keyUp, false);
        VisualCheck.at(262, () -> {
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            MC.options.hideGui = false;
            MC.gui.getChat().clearMessages(true);
        });
        VisualCheck.shoot(285, "p_helmet");
        VisualCheck.shoot(300, "p_helmet_2");
        VisualCheck.server(306, p -> {
            VisualCheck.strip(p);
            empty(p);
            p.serverLevel().getEntitiesOfClass(com.starksolution.entity.SuitShellEntity.class, p.getBoundingBox().inflate(30.0)).forEach(net.minecraft.world.entity.Entity::discard);
            p.teleportTo(p.serverLevel(), PAD.apply(0.0F).x + 4.0, HOME.getY(), PAD.apply(0.0F).z + 1.0, 97.0F, -9.0F);
            MC.execute(() -> {
                MC.options.guiScale().set(4);
                MC.resizeDisplay();
            });
            com.starksolution.gadget.Glasses.wear(p, com.starksolution.gadget.Gadget.SCAN_GLASSES.result());
            com.starksolution.gadget.Glasses.toggle(p);
        });
        VisualCheck.at(320, () -> MC.gui.getChat().clearMessages(true));
        VisualCheck.shoot(330, "p_menu_places");
        VisualCheck.at(336, com.starksolution.client.glasses.GlassesConsole::confirm);
        for (int i = 0; i < 6; i++) {
            VisualCheck.at(341 + i * 3, () -> {
                var marked = com.starksolution.client.glasses.GlassesConsole.selected();
                if (marked != null && !"mark_42".equals(marked.suitId())) {
                    com.starksolution.client.glasses.GlassesConsole.scroll(1);
                }
            });
        }

        VisualCheck.shoot(362, "p_menu_suits");
        VisualCheck.at(364, com.starksolution.client.glasses.GlassesConsole::confirm);
        VisualCheck.shoot(374, "p_menu_actions");
        VisualCheck.at(378, com.starksolution.client.glasses.GlassesConsole::confirm);
        VisualCheck.at(384, () -> {
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            MC.options.hideGui = true;
        });
        cam(384, 535, ME, v(2.6, 1.5, 2.2), v(2.9, 1.2, -1.4), ME, v(0, 1.1, 0), v(0, 1.1, 0), 62, 52);
        for (int t = 388; t <= 526; t += 6) {
            VisualCheck.shoot(t, "p_call_" + t);
        }
    }

    /** The glass of both kinds of case on its way up, seen from inside and in front; then a machine out of its pod. */
    static void doors() {
        BlockPos[] at = new BlockPos[1];
        VisualCheck.server(20, p -> {
            VisualCheck.strip(p);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            p.teleportTo(level, p.getX(), p.getY(), p.getZ(), -90.0F, 4.0F);
            at[0] = p.blockPosition();
            for (int i = 0; i < 2; i++) {
                BlockPos hall = at[0].offset(3, 0, -1 + i);
                SuitPlaceTests.inCase(level, hall, p.getUUID(), new String[]{"mark_7", "mark_42"}[i]);
                var lower = level.getBlockState(hall).setValue(com.starksolution.block.HallOfArmorBlock.FACING, net.minecraft.core.Direction.WEST);
                level.setBlock(hall, lower, 18);
                level.setBlock(hall.above(), lower.setValue(com.starksolution.block.HallOfArmorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 18);
            }

            BlockPos big = at[0].offset(6, 0, 4);
            com.starksolution.registry.ModBlocks.MECH_CASE.get().build(level, big, net.minecraft.core.Direction.WEST);
            var items = TestSuits.items(TestSuits.suit("mark_44"));
            for (var slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                ((com.starksolution.block.entity.HallOfArmorBlockEntity)level.getBlockEntity(big)).rack().set(slot, items.get(com.starksolution.block.entity.SuitRack.index(slot)));
            }
        });
        VisualCheck.view(22, CameraType.FIRST_PERSON, 0.0F);
        VisualCheck.server(80, p -> {
            for (BlockPos pos : new BlockPos[]{at[0].offset(3, 0, -1), at[0].offset(3, 0, 0), at[0].offset(6, 0, 4)}) {
                ((com.starksolution.block.entity.HallOfArmorBlockEntity)p.serverLevel().getBlockEntity(pos)).openGlass(40);
            }
        });
        for (int t : new int[]{76, 86, 90, 94, 98, 112}) {
            VisualCheck.shoot(t, "doors_" + t);
        }

        VisualCheck.server(130, p -> {
            p.teleportTo(p.serverLevel(), p.getX() - 30.0, p.getY(), p.getZ(), -90.0F, 0.0F);
            var suit = TestSuits.suit("mark_44");
            com.starksolution.recall.DropPodDelivery.launch(p.serverLevel(), null, p, p.getUUID(), suit, TestSuits.items(suit), p.position().add(9.0, 0.0, 1.5));
        });
        for (int t = 248; t <= 272; t += 2) {
            VisualCheck.shoot(t, "pod_" + t);
        }
    }

    /** Walks into an open suit and does not stop: tick by tick from the side, then once more from the inside. */
    static void walkIn() {
        for (int start : new int[]{40, 160}) {
            VisualCheck.server(start - 15, p -> {
                VisualCheck.strip(p);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), -90.0F, 0.0F);
                var suit = TestSuits.suit("mark_7");
                p.serverLevel().addFreshEntity(com.starksolution.entity.SuitShellEntity.create(p.serverLevel(), suit, TestSuits.items(suit), p.position().add(4.0, 0.0, 0.0), -90.0F, null, p.getUUID()));
            });
            VisualCheck.view(start - 14, start == 40 ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON, 0.0F);
            VisualCheck.server(start, p -> p.serverLevel().getEntitiesOfClass(com.starksolution.entity.SuitShellEntity.class, p.getBoundingBox().inflate(12.0)).forEach(shell -> shell.openFor(p)));
            VisualCheck.hold(start + 26, MC.options.keyUp, true);
            for (int t = start + 46; t <= start + 58; t++) {
                VisualCheck.shoot(t, "walkin_" + t);
            }

            VisualCheck.hold(start + 62, MC.options.keyUp, false);
        }

        cam(26, 104, ME, v(1.0, 1.6, 4.2), v(1.0, 1.6, 4.2), ME, v(-0.3, 1.0, 0), v(-0.3, 1.0, 0), 50, 50);
    }

    private static final java.util.UUID[] CALLED = new java.util.UUID[1];

    private static void register(net.minecraft.server.level.ServerPlayer p, int i) {
        BlockPos at = HOME.offset(-16, 0, -17 + i * 2);
        CALLED[0] = SuitPlaceTests.inCase(p.serverLevel(), at, p.getUUID(), WALL[i]);
        for (BlockPos half : new BlockPos[]{at, at.above()}) {
            p.serverLevel().setBlock(half, p.serverLevel().getBlockState(half).setValue(com.starksolution.block.HallOfArmorBlock.FACING, net.minecraft.core.Direction.EAST), 18);
        }
    }

    /** The glass goes up, the suits leave; they come back, one of them in pieces, and the glass comes down. */
    private static void glass() {
        stand(5, 9.5, 0, 9, null, 23450L);
        java.util.UUID[] ids = new java.util.UUID[3];
        VisualCheck.server(8, p -> {
            VisualCheck.strip(p);
            com.starksolution.data.StarkPlayerData.get(p).orElseThrow().setImplant(true);
            com.starksolution.gadget.Glasses.wear(p, com.starksolution.gadget.Gadget.SCAN_GLASSES.result());
            com.starksolution.gadget.Glasses.toggle(p);
            p.getInventory().add(new net.minecraft.world.item.ItemStack(com.starksolution.registry.ModItems.ARMORY_TABLET.get()));
            for (int i = 0; i < 3; i++) {
                register(p, new int[]{6, 9, 11}[i]);
                ids[i] = CALLED[0];
            }
        });
        record(160, 640, "case");
        cam(150, 300, PAD, v(12.0, 1.5, 4.6), v(11.6, 1.6, 2.6), PAD, v(16, 1.0, 3), v(16, 1.0, 1), 60, 60);
        VisualCheck.server(175, p -> com.starksolution.recall.RecallService.call(p, ids[2], null));
        VisualCheck.server(200, p -> com.starksolution.assistant.AssistantOrders.give(p, com.starksolution.assistant.AssistantOrders.Order.FOLLOW, java.util.List.of(ids[0], ids[1]), null));
        cam(300, 640, PAD, v(12.4, 1.5, 3.0), v(12.0, 1.4, 3.6), PAD, v(16, 1.0, 4.4), v(16, 1.0, 2.6), 60, 60);
        VisualCheck.server(418, p -> com.starksolution.StarkSolution.LOGGER.info("SHOW modes {}", p.serverLevel().getEntitiesOfClass(com.starksolution.entity.SuitShellEntity.class, p.getBoundingBox().inflate(40.0)).stream().map(shell -> shell.mode() + " " + shell.position()).toList()));
        VisualCheck.server(490, com.starksolution.recall.RecallService::sendBack);
        VisualCheck.server(410, p -> {
            p.getInventory().add(new net.minecraft.world.item.ItemStack(com.starksolution.registry.ModItems.ARMORY_TABLET.get()));
            for (int i = 0; i < 2; i++) {
                var home = com.starksolution.armory.ArmorySavedData.get(p.server).get(ids[i]).home();
                com.starksolution.StarkSolution.LOGGER.info("SHOW sent {}", "" + com.starksolution.assistant.AssistantOrders.give(p, com.starksolution.assistant.AssistantOrders.Order.HOME, java.util.List.of(ids[i]), null, home) + " " + com.starksolution.suit.SuitCapabilities.fullSuit(p) + " " + com.starksolution.assistant.Assistant.linked(p));
            }
        });
        for (int t = 172; t <= 636; t += 4) {
            VisualCheck.shoot(t, "p_case_" + t);
        }
    }

    /** A dive without a suit, which comes on the way down; the thrusters cut in the middle of a flight; the suit going back into its case. */
    private static void fall() {
        stand(5, -30, 3, 0, null, 23450L);
        VisualCheck.server(8, p -> {
            VisualCheck.strip(p);
            com.starksolution.data.StarkPlayerData.get(p).orElseThrow().setImplant(true);
            register(p, 11);
        });
        VisualCheck.server(156, p -> {
            p.teleportTo(p.serverLevel(), PAD.apply(0.0F).x + 60.0, 300.0, PAD.apply(0.0F).z, -90.0F, 25.0F);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        });
        record(164, 420, "fall");
        cam(150, 215, ME, v(-2.6, -0.9, 3.0), v(-3.0, 1.6, 2.2), ME, v(0, 0.9, 0), v(0, 0.9, 0), 62, 62);
        VisualCheck.server(180, p -> com.starksolution.recall.RecallService.call(p, CALLED[0], null));
        cam(215, 300, ME, v(-3.4, 1.9, 2.4), v(-4.0, 0.9, 1.6), ME, v(0, 0.9, 0), v(0, 0.8, 0), 62, 58);
        for (int t = 168; t <= 292; t += 6) {
            VisualCheck.shoot(t, "p_fall_" + t);
        }

        VisualCheck.server(180, p -> com.starksolution.StarkSolution.LOGGER.info("SHOW falling at {} {}", p.getY(), com.starksolution.data.StarkPlayerData.get(p).orElseThrow().lastFlightState()));
        VisualCheck.server(240, p -> com.starksolution.StarkSolution.LOGGER.info("SHOW falling at {} {}", p.getY(), com.starksolution.data.StarkPlayerData.get(p).orElseThrow().lastFlightState()));
        VisualCheck.server(300, p -> {
            com.starksolution.StarkSolution.LOGGER.info("SHOW wearing {}", com.starksolution.suit.SuitCapabilities.fullSuit(p));
            p.teleportTo(p.serverLevel(), PAD.apply(0.0F).x - 9.5, HOME.getY(), PAD.apply(0.0F).z + 9.0, 90.0F, 0.0F);
        });
        cam(300, 420, PAD, v(12.2, 1.5, 3.2), v(12.8, 1.3, 6.4), PAD, v(16, 1.0, 5), v(16, 1.0, 5), 55, 50);
        VisualCheck.server(308, com.starksolution.recall.RecallService::sendBack);
        for (int t = 312; t <= 400; t += 8) {
            VisualCheck.shoot(t, "p_home_" + t);
        }

        // Thrusters off at full speed.
        stand(424, -30, 90, 0, "mark_50", 23600L);
        VisualCheck.hold(430, MC.options.keyUp, true);
        VisualCheck.at(480, () -> SPEED[0] = MC.player.position());
        VisualCheck.at(481, () -> com.starksolution.StarkSolution.LOGGER.info("SHOW speed with thrust {}", MC.player.position().subtract(SPEED[0])));
        record(470, 590, "cut");
        cam(424, 600, ME, v(-1.0, 1.3, 4.2), v(-3.4, 1.8, 2.8), ME, v(0, 0.8, 0), v(0, 0.8, 0), 60, 60);
        VisualCheck.server(490, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        });
        VisualCheck.hold(490, MC.options.keyUp, false);
        for (int t = 484; t <= 580; t += 8) {
            VisualCheck.shoot(t, "p_cut_" + t);
        }

        for (int t = 495; t <= 535; t += 20) {
            VisualCheck.at(t, () -> SPEED[0] = MC.player.position());
            VisualCheck.at(t + 1, () -> com.starksolution.StarkSolution.LOGGER.info("SHOW speed in the fall {} {}", MC.player.position().subtract(SPEED[0]), com.starksolution.client.flight.FlightVisuals.state(MC.player)));
        }
    }

    private static final Vec3[] SPEED = new Vec3[1];

    private static void extras() {
        stand(5, -8, 0, -7, null, 23450L);
        BlockPos corner = HOME.offset(1, 0, -3);
        VisualCheck.server(8, p -> {
            VisualCheck.strip(p);
            var shape = new com.starksolution.carousel.CarouselShape(corner, 7, 7, 4, net.minecraft.core.Direction.SOUTH);
            com.starksolution.carousel.CarouselAssembly.build(p.serverLevel(), shape, null);
            var made = com.starksolution.carousel.CarouselAssembly.at(p.serverLevel(), corner);
            String[] suits = {"mark_3", "mark_42", "mark_17", "war_machine_mk1", "mark_7", "mark_24", "mark_39", "mark_5"};
            for (int i = 0; i < made.seats(); i++) {
                VisualCheck.fill(p.serverLevel(), made.seatPos(i), TestSuits.suit(suits[i % suits.length]));
            }

            for (String id : new String[]{"root", "titanium", "crude_workbench", "palladium", "reactor", "first_suit", "stark_workbench", "flight"}) {
                var advancement = p.server.getAdvancements().getAdvancement(com.starksolution.StarkSolution.id("armory/" + id));
                p.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria().forEach(c -> p.getAdvancements().award(advancement, c));
            }
        });
        record(160, 270, "carousel");
        cam(150, 275, PAD, v(-9.5, 2.0, 8.0), v(-12.5, 3.4, 4.0), PAD, v(-4, 1.5, 0), v(-4, 1.6, 0), 60, 60);
        for (int t = 170; t <= 250; t += 40) {
            VisualCheck.server(t, p -> com.starksolution.carousel.CarouselAssembly.at(p.serverLevel(), corner).turn(1));
        }

        for (int t = 165; t <= 265; t += 20) {
            VisualCheck.shoot(t, "p_carousel_" + t);
        }

        VisualCheck.at(280, () -> {
            MC.options.hideGui = false;
            MC.getToasts().clear();
            var list = MC.player.connection.getAdvancements();
            MC.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(list));
            list.setSelectedTab(list.getAdvancements().get(com.starksolution.StarkSolution.id("armory/root")), true);
        });
        VisualCheck.shoot(290, "p_tree");
        VisualCheck.at(291, () -> MC.screen.mouseDragged(MC.screen.width / 2.0, MC.screen.height / 2.0, 0, -200.0, 0.0));
        VisualCheck.shoot(296, "p_tree_2");
    }

    private static final com.starksolution.recall.SuitPiece[] ALL = com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]);

    /** The pilot on the plan of the house, looking at the sea. */
    private static void stand(int tick, double x, double y, double z, String suit, long time) {
        VisualCheck.server(tick, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(time);
            p.getAbilities().flying = y > 0.5;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), PAD.apply(0.0F).x - x, HOME.getY() + y, PAD.apply(0.0F).z + z, -90.0F, 0.0F);
            if (suit != null) {
                TestSuits.wear(p, TestSuits.suit(suit), ALL);
                com.starksolution.data.StarkPlayerData.get(p).orElseThrow().reactor().setEnergy(Integer.MAX_VALUE);
            }
        });
        VisualCheck.view(tick + 1, CameraType.THIRD_PERSON_BACK, 0.0F);
    }

    private static void lab() {
        stand(5, -4, 0, 0, null, 23450L);
        record(160, 480, "lab");
        cam(150, 262, PAD, v(12.6, 1.7, -15), v(12.4, 1.5, 7), PAD, v(16.6, 1.0, -9), v(16.6, 1.0, 13), 62, 62);
        VisualCheck.shoot(196, "p_wall");
        stand(264, 9, 0, 0, null, 23450L);
        cam(262, 372, PAD, v(5.2, 2.3, 3.6), v(5.0, 1.5, -1.5), PAD, v(9, 0.95, 0), v(9, 1.05, 0), 55, 50);
        cam(372, 452, PAD, v(5.4, 1.2, -2.6), v(5.2, 1.6, 1.2), PAD, v(9, 1.1, 0), v(9, 1.25, 0), 50, 46);
        for (int t = 268; t <= 300; t += 4) {
            VisualCheck.shoot(t, "p_platform_" + t);
        }

        VisualCheck.hold(452, MC.options.keyUp, true);
        cam(452, 490, ME, v(-4.2, 0.7, 1.4), v(-3.4, 0.9, 1.0), ME, v(0, 1.15, 0), v(0, 1.2, 0), 55, 55);
        VisualCheck.shoot(468, "p_walk");
        VisualCheck.hold(482, MC.options.keyUp, false);
    }

    private static void zombie(net.minecraft.server.level.ServerPlayer p, double x, double z) {
        var mob = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
        mob.setNoAi(true);
        mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
        mob.moveTo(p.getX() - x, p.getY(), p.getZ() + z, 90.0F, 0.0F);
        mob.setYHeadRot(90.0F);
        mob.setYBodyRot(90.0F);
        p.serverLevel().addFreshEntity(mob);
    }

    private static void nano() {
        stand(5, -4, 0, 0, null, 23450L);
        record(160, 470, "nano");
        cam(150, 232, ME, v(-3.4, 1.3, 1.8), v(-2.7, 1.5, -0.9), ME, v(0, 1.0, 0), v(0, 1.25, 0), 55, 50);
        VisualCheck.server(172, p -> {
            com.starksolution.suit.NanoReactors.reactor(p).install(3, 10000000);
            com.starksolution.suit.NanoReactors.install(p, new net.minecraft.world.item.ItemStack(com.starksolution.registry.ModItems.nanoReactor(TestSuits.suit("mark_50"))));
            empty(p);
            com.starksolution.recall.RecallService.callLast(p);
        });
        for (int t = 180; t <= 220; t += 5) {
            VisualCheck.shoot(t, "p_nano_" + t);
        }

        // The blade, then three who asked for it.
        cam(232, 300, ME, v(-1.9, 1.3, 2.3), v(-1.0, 1.5, 4.0), ME, v(-0.4, 1.0, 0), v(-1.3, 1.0, 0), 55, 55);
        VisualCheck.ability(236, "nano_blades", true);
        VisualCheck.server(246, p -> {
            zombie(p, -2.6, 0.0);
            zombie(p, -2.9, 1.3);
            zombie(p, -2.9, -1.3);
        });
        VisualCheck.shoot(258, "p_blade");
        for (int i = 0; i < 3; i++) {
            int t = 262 + i * 11;
            VisualCheck.at(t - 2, () -> MC.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND));
            VisualCheck.shoot(t, "p_blade_" + i);
            VisualCheck.server(t, p -> p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, p.getBoundingBox().inflate(4.0)).stream()
                .filter(net.minecraft.world.entity.LivingEntity::isAlive).findFirst().ifPresent(mob -> {
                    mob.setNoAi(false);
                    mob.setHealth(1.0F);
                    p.attack(mob);
                    mob.knockback(1.4, p.getX() - mob.getX(), p.getZ() - mob.getZ());
                }));
        }

        VisualCheck.ability(296, "nano_blades", true);
        // Repulsor over the shoulder, then the unibeam from the front.
        VisualCheck.server(300, p -> {
            zombie(p, -10, 0.0);
            zombie(p, -10.5, 1.6);
            zombie(p, -10.5, -1.6);
        });
        cam(300, 362, ME, v(2.2, 1.9, 1.5), v(1.7, 1.8, 1.2), ME, v(-9, 1.0, -0.4), v(-9, 1.0, -0.4), 60, 55);
        VisualCheck.ability(310, "repulsor", true);
        VisualCheck.shoot(336, "p_repulsor_aim");
        VisualCheck.server(340, com.starksolution.ability.AbilityManager::fireAimed);
        for (int t = 341; t <= 347; t += 2) {
            VisualCheck.shoot(t, "p_repulsor_fire_" + t);
        }

        VisualCheck.ability(350, "repulsor", false);
        cam(362, 470, ME, v(-3.2, 1.3, 5.0), v(-5.0, 1.8, 7.2), ME, v(-2.6, 1.1, 0), v(-4.4, 1.0, 0), 62, 62);
        VisualCheck.ability(372, "unibeam", true);
        VisualCheck.server(374, p -> {
            zombie(p, -8, 0.0);
            zombie(p, -9, 1.0);
            zombie(p, -9, -1.0);
        });
        VisualCheck.shoot(410, "p_unibeam_410");
        VisualCheck.ability(418, "unibeam", false);
        for (int t = 420; t <= 432; t += 3) {
            VisualCheck.shoot(t, "p_unibeam_" + t);
        }

        VisualCheck.at(472, () -> { });
    }

    private static final String[] LEGION = {
        "mark_42", "mark_17", "mark_39", "mark_24", "mark_7", "mark_3", "war_machine_mk1", "mark_2", "mark_33", "mark_40", "mark_30", "mark_22", "mark_43", "mark_35", "mark_25", "mark_41", "mark_16", "mark_20"
    };

    private static void party() {
        stand(5, -4, 0, 0, "mark_85", 23450L);
        record(160, 430, "party");
        for (int i = 0; i < LEGION.length; i++) {
            int place = i;
            VisualCheck.server(163 + i * 3, p -> {
                var suit = TestSuits.suit(LEGION[place]);
                Vec3 at = p.position().add(-4.0 + 3.0 * (place % 4), 26.0 + 2.0 * (place % 5), place % 2 == 0 ? 60.0 : -60.0);
                var shell = com.starksolution.entity.SuitShellEntity.create(p.serverLevel(), suit, TestSuits.items(suit), at, 90.0F, null, p.getUUID());
                p.serverLevel().addFreshEntity(shell);
                shell.follow(place);
            });
        }

        cam(150, 285, ME, v(-4.6, 0.8, 2.0), v(-6.8, 1.7, -1.6), ME, v(3, 2.6, 0), v(3, 1.2, 0), 66, 56);
        VisualCheck.server(285, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        VisualCheck.hold(286, MC.options.keyJump, true);
        VisualCheck.hold(300, MC.options.keyJump, false);
        VisualCheck.hold(300, MC.options.keyUp, true);
        cam(285, 345, ME, v(-6.8, 1.0, 3.6), v(-5.4, 0.0, 4.2), ME, v(3, 1.4, 0), v(2.5, 0.8, 0), 60, 60);
        cam(345, 430, ME, v(-5.4, 1.4, 2.6), v(-6.2, 2.0, -2.2), ME, v(4, 0.6, 0), v(4, 0.6, 0), 60, 60);
        for (int t = 180; t <= 420; t += 15) {
            VisualCheck.shoot(t, "p_party_" + t);
        }

        VisualCheck.hold(431, MC.options.keyUp, false);
    }

    /** Everybody, one behind the other, the giants at the back. */
    private static void legion() {
        stand(5, 12, 0, 0, null, 23450L);
        VisualCheck.server(10, p -> {
            VisualCheck.strip(p);
            p.setInvisible(true);
            var all = new java.util.ArrayList<>(com.starksolution.suit.ModSuits.all());
            all.sort(java.util.Comparator.comparing(suit -> suit.mech()));
            for (int i = 0; i < all.size(); i++) {
                var suit = all.get(i);
                int row = i / 11;
                Vec3 at = PAD.apply(0.0F).add(-(-5.0 + row * 1.9), 0.0, (i % 11 - 5) * 1.55 + (row % 2 == 0 ? 0.0 : 0.75));
                p.serverLevel().addFreshEntity(suit.mech()
                    ? com.starksolution.entity.MechEntity.create(p.serverLevel(), suit, TestSuits.items(suit), at.add(-1.5, 0.0, 0.0), -90.0F, null, p.getUUID())
                    : com.starksolution.entity.SuitShellEntity.create(p.serverLevel(), suit, TestSuits.items(suit), at, -90.0F, null, p.getUUID()));
            }
        });
        record(160, 330, "legion");
        cam(150, 250, PAD, v(-7.6, 1.2, 7.5), v(-8.2, 1.5, -6.0), PAD, v(-1, 1.2, 3.5), v(-1, 1.2, -2.0), 58, 58);
        cam(250, 340, PAD, v(-10.5, 2.2, 0), v(-14.5, 6.0, 0), PAD, v(0, 1.0, 0), v(0, 1.0, 0), 60, 60);
        for (int t = 170; t <= 330; t += 16) {
            VisualCheck.shoot(t, "p_legion_" + t);
        }
    }

    private static void fly() {
        stand(5, -8, 2.2, 0, "mark_50", 23600L);
        record(160, 440, "fly");
        cam(150, 215, ME, v(-3.2, 0.2, 2.2), v(-2.8, 0.9, -1.8), ME, v(0, 0.95, 0), v(0, 0.95, 0), 55, 55);
        VisualCheck.shoot(180, "p_hover");
        VisualCheck.shoot(205, "p_hover_2");
        VisualCheck.hold(212, MC.options.keyUp, true);
        cam(215, 265, ME, v(3.6, 1.5, 1.8), v(3.4, 1.1, -1.8), ME, v(-3, 0.7, 0), v(-3, 0.7, 0), 60, 66);
        VisualCheck.hold(240, MC.options.keySprint, true);
        steer(238, 270, 0.0, -9.0F);
        VisualCheck.shoot(236, "p_fly_back");
        VisualCheck.shoot(256, "p_boost_back");
        cam(265, 300, ME, v(-1.2, 0.8, 3.6), v(1.4, 0.7, 3.4), ME, v(0.5, 0.7, 0), v(0.9, 0.7, 0), 55, 55);
        steer(270, 300, 0.0, 0.0F);
        VisualCheck.shoot(276, "p_boost_side");
        VisualCheck.shoot(292, "p_boost_side2");
        steer(300, 345, 2.0, 0.0F);
        cam(300, 350, ME, v(2.5, 1.6, -4.0), v(4.8, 0.9, 1.6), ME, v(0, 0.7, 0), v(0, 0.7, 0), 60, 60);
        VisualCheck.shoot(318, "p_boost_turn");
        VisualCheck.shoot(334, "p_boost_front");
        VisualCheck.shoot(346, "p_boost_front2");
        VisualCheck.at(350, () -> {
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            MC.options.hideGui = false;
            MC.gui.getChat().clearMessages(true);
        });
        steer(345, 385, 0.0, 3.0F);
        steer(385, 415, -3.0, -8.0F);
        for (int t = 362; t <= 434; t += 12) {
            VisualCheck.shoot(t, "p_hud_" + t);
        }

        VisualCheck.at(444, () -> {
            MC.options.keyUp.setDown(false);
            MC.options.keySprint.setDown(false);
        });
    }

    private static void mech() {
        double[] at = {HOME.getX() + 44.5, HOME.getZ() + 8.5};
        VisualCheck.server(5, p -> {
            p.serverLevel().setDayTime(23750L);
            p.teleportTo(p.serverLevel(), at[0], 120.0, at[1], -90.0F, 0.0F);
        });
        VisualCheck.server(120, p -> {
            ServerLevel level = p.serverLevel();
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at[0]), (int)Math.floor(at[1]));
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.setGameMode(GameType.SURVIVAL);
            Vec3 feet = new Vec3(at[0], top, at[1]);
            p.teleportTo(level, feet.x, feet.y, feet.z, -90.0F, 0.0F);
            var mech = com.starksolution.entity.MechEntity.create(level, TestSuits.suit("mark_44"), TestSuits.items(TestSuits.suit("mark_44")), feet, -90.0F, null, p.getUUID());
            com.starksolution.energy.SuitEnergy.receive(mech.reactor(), 1000000, false);
            mech.setInvulnerable(true);
            level.addFreshEntity(mech);
            mech.enter(p);
        });
        VisualCheck.view(126, CameraType.THIRD_PERSON_BACK, 0.0F);
        record(170, 400, "mech");
        VisualCheck.hold(170, MC.options.keyUp, true);
        cam(150, 235, ME, v(-1.0, 1.0, 7.0), v(-5.0, 1.3, 3.4), ME, v(0, 1.6, 0), v(0, 1.7, 0), 58, 58);
        for (int t = 176; t <= 232; t += 4) {
            VisualCheck.shoot(t, "p_walk_" + t);
        }
        VisualCheck.hold(232, MC.options.keyUp, false);
        VisualCheck.server(236, p -> {
            for (int i = 0; i < 7; i++) {
                double angle = Math.toRadians(205.0 + i * 40.0);
                zombie(p, -1.5 + Math.cos(angle) * 4.5, Math.sin(angle) * 4.5);
            }

            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, p.getBoundingBox().inflate(9.0)).forEach(mob -> {
                mob.setPos(mob.getX(), p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mob.getBlockX(), mob.getBlockZ()), mob.getZ());
                mob.setNoAi(false);
            });
        });
        cam(235, 318, ME, v(-5.6, 1.6, 3.6), v(-6.4, 3.4, 2.2), ME, v(0, 1.3, 0), v(0, 0.9, 0), 62, 62);
        VisualCheck.ability(252, "ground_slam", true);
        for (int t = 254; t <= 290; t += 4) {
            VisualCheck.shoot(t, "p_slam_" + t);
        }

        cam(318, 400, ME, v(-3.5, 2.0, 6.0), v(-5.5, 2.4, 5.0), ME, v(-1, 1.6, 0), v(-1, 1.6, 0), 60, 60);
        VisualCheck.server(320, p -> {
            zombie(p, -4.0, 0.0);
            zombie(p, -4.5, 1.4);
        });
        VisualCheck.ability(330, "rapid_punches", true);
        for (int t = 335; t <= 385; t += 10) {
            VisualCheck.shoot(t, "p_punch_" + t);
        }
    }

    /** The house on the cliff: middle of the pad, one block above its floor. East is the sea and the sunrise; the plan below is drawn with the sea on -x and mirrored. */
    static final BlockPos HOME = new BlockPos(-3894, 96, -3456);
    static final Function<Float, Vec3> PAD = partial -> new Vec3(HOME.getX() + 0.5, HOME.getY(), HOME.getZ() + 0.5);
    private static final String[] WALL = {
        "mark_1", "mark_2", "mark_3", "mark_4", "mark_5", "mark_6", "mark_7", "war_machine_mk1", "mark_17", "mark_24", "mark_39", "mark_42", "mark_43", "mark_45", "mark_46", "mark_47", "mark_50", "mark_85"
    };

    private static void put(ServerLevel level, int x, int y, int z, net.minecraft.world.level.block.Block block) {
        level.setBlock(HOME.offset(-x, y, z), block.defaultBlockState(), 2);
    }

    /** Pad outside, lab behind it: cases along the back wall, the dressing platform in the middle, light from the floor and the roof. */
    private static void house(ServerLevel level) {
        var floor = net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE;
        var dark = net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES;
        var white = net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ;
        var light = net.minecraft.world.level.block.Blocks.SEA_LANTERN;
        for (int x = -16; x <= 18; x++) {
            for (int z = -20; z <= 20; z++) {
                double r = Math.hypot(x + 4, z);
                boolean lab = x >= 3;
                if (!lab && r > 15.5) {
                    continue;
                }

                boolean ring = !lab && r > 14.5;
                boolean circle = !lab && r > 5.5 && r < 6.5;
                put(level, x, -1, z, ring ? white : circle ? light : lab ? (Math.floorMod(x, 4) == 3 && Math.floorMod(z, 4) == 0 ? light : floor) : dark);
                put(level, x, -2, z, dark);
                for (int y = 0; y <= 14; y++) {
                    put(level, x, y, z, net.minecraft.world.level.block.Blocks.AIR);
                }

                if (lab) {
                    boolean strip = z % 5 == 0 && x > 4 && x < 17;
                    put(level, x, 6, z, x == 3 ? white : strip ? light : white);
                    put(level, x, 7, z, white);
                    if (x == 18 || Math.abs(z) == 20) {
                        for (int y = 0; y < 6; y++) {
                            put(level, x, y, z, y == 4 ? light : y == 0 ? dark : net.minecraft.world.level.block.Blocks.GRAY_CONCRETE);
                        }
                    }
                }
            }
        }

        for (int side = -1; side <= 1; side += 2) {
            for (int y = 0; y < 6; y++) {
                put(level, 3, y, side * 20, white);
                put(level, 3, y, side * 10, white);
            }
        }

        for (int i = 0; i < WALL.length; i++) {
            BlockPos pos = HOME.offset(-16, 0, -17 + i * 2);
            var state = com.starksolution.registry.ModBlocks.HALL_OF_ARMOR.get().defaultBlockState().setValue(com.starksolution.block.HallOfArmorBlock.FACING, net.minecraft.core.Direction.EAST);
            level.setBlock(pos.below(), light.defaultBlockState(), 2);
            level.setBlock(pos, state, 2);
            level.setBlock(pos.above(), state.setValue(com.starksolution.block.HallOfArmorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
            VisualCheck.fill(level, pos, TestSuits.suit(WALL[i]));
        }

        BlockPos middle = HOME.offset(-9, -1, 0);
        com.starksolution.registry.ModBlocks.DRESSING_PLATFORM.get().build(level, middle, net.minecraft.core.Direction.EAST);
        var platform = (com.starksolution.block.entity.DressingPlatformBlockEntity)level.getBlockEntity(middle);
        platform.energy().set(40000);
        platform.receive(TestSuits.items(TestSuits.suit("mark_3")));
        level.setBlock(HOME.offset(-8, 0, 10), com.starksolution.registry.ModBlocks.STARK_WORKBENCH.get().defaultBlockState(), 3);
        level.setBlock(HOME.offset(-8, 0, -10), com.starksolution.registry.ModBlocks.HOLO_TABLE.get().defaultBlockState(), 3);
        for (BlockPos pos : new com.starksolution.energy.ReactorShapes.Cuboid(HOME.offset(-13, 0, 17), 2, 2, 2).blocks()) {
            level.setBlock(pos, com.starksolution.registry.ModBlocks.ARC_REACTOR.get().defaultBlockState(), 3);
        }
    }

    /** Seen from the plan: mirrored like the house. */
    static Vec3 v(double x, double y, double z) {
        return new Vec3(-x, y, z);
    }

    private static void still(int tick, String name, Vec3 eye, Vec3 look, double fov) {
        cam(tick, tick + 14, PAD, eye, eye, PAD, look, look, fov, fov);
        VisualCheck.shoot(tick + 10, name);
    }

    private static void set() {
        VisualCheck.server(5, p -> {
            p.serverLevel().setDayTime(23450L);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), HOME.getX() + 4.5, HOME.getY() + 1.0, HOME.getZ() + 0.5, -90.0F, 0.0F);
        });
        VisualCheck.view(6, CameraType.THIRD_PERSON_BACK, 0.0F);
        VisualCheck.server(200, p -> house(p.serverLevel()));
        still(330, "set_front", v(-34, 12, 16), v(4, 2, 0), 60);
        still(350, "set_lab", v(2, 3.2, -7), v(16, 1, 5), 70);
        still(370, "set_sunrise", v(8, 3.0, 5), v(-30, 0, -4), 65);
        still(390, "set_wall", v(12.5, 1.7, -14), v(16.5, 1.1, -3), 60);
        still(410, "set_above", v(-60, 45, -45), v(0, 0, 0), 60);
        still(430, "set_platform", v(4, 2.4, 4), v(9, 0.3, 0), 60);
        VisualCheck.at(446, () -> { });
    }

    /** The villa on the cliff, built and seen from around, and its floors written for tools/DrawFloors.java. */
    private static void villa() {
        BlockPos o = Villa.ORIGIN;
        java.util.function.Function<Float, Vec3> home = partial -> new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        raiseVilla(6000L);
        // Seen from the sea, from above, from the terrace, the gallery, the laboratory.
        stillAt(300, home, "villa_sea", new Vec3(-48, 4, 22), new Vec3(4, 0, -2), 60);
        stillAt(320, home, "villa_sea_low", new Vec3(-34, -14, -18), new Vec3(0, -4, 0), 65);
        stillAt(340, home, "villa_above", new Vec3(-30, 40, 34), new Vec3(4, -4, -2), 60);
        stillAt(360, home, "villa_back", new Vec3(42, 14, -30), new Vec3(0, 0, 0), 60);
        stillAt(380, home, "villa_terrace", new Vec3(-10.5, 1.7, 14.5), new Vec3(-2, 0.5, -8), 70);
        stillAt(400, home, "villa_gallery", new Vec3(0.5, 1.7, -12.5), new Vec3(10, 0.8, 0), 70);
        stillAt(420, home, "villa_lab", new Vec3(-3.5, -7.4, 8.5), new Vec3(8, -8.5, -6), 75);
        stillAt(440, home, "villa_bay", new Vec3(-14, -6, 6), new Vec3(2, -7.5, 0), 65);
        stillAt(460, home, "villa_case", new Vec3(6.5, 1.6, -9.5), new Vec3(10.5, 1.0, -9.5), 60);
        stillAt(480, home, "villa_platform", new Vec3(-2.5, -6.6, 3.5), new Vec3(2.5, -7.6, 0.5), 65);
        stillAt(494, home, "villa_mirror_before", new Vec3(7.1, 2.0, 2.8), new Vec3(9.55, 1.1, 2.0), 60);
        // In a suit before the case of War Machine: oneself in the glass, over the shoulder and through one's own eyes.
        VisualCheck.server(506, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            TestSuits.wear(p, TestSuits.suit("mark_42"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            p.teleportTo(p.serverLevel(), o.getX() + 8.9, o.getY(), o.getZ() + 2.5, -90.0F, 0.0F);
        });
        stillAt(512, home, "villa_mirror_back", new Vec3(7.1, 2.0, 2.8), new Vec3(9.55, 1.1, 2.0), 60);
        VisualCheck.view(526, net.minecraft.client.CameraType.FIRST_PERSON, 6.0F);
        VisualCheck.shoot(540, "villa_mirror_self");
        VisualCheck.at(546, () -> Demo.shaders(false));
        VisualCheck.shoot(584, "villa_mirror_plain");
        VisualCheck.at(588, () -> Demo.shaders(true));
        VisualCheck.at(630, () -> { });
    }

    /** The villa built anew at this time of day, by tick 230; the player is left high above it. */
    private static void raiseVilla(long time) {
        BlockPos o = Villa.ORIGIN;
        VisualCheck.server(5, p -> {
            p.serverLevel().setDayTime(time);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), o.getX() + 20.5, o.getY() + 20.0, o.getZ() + 0.5, 90.0F, 30.0F);
        });
        VisualCheck.server(160, p -> {
            long start = System.currentTimeMillis();
            Villa villa = Villa.build(p.serverLevel());
            com.starksolution.StarkSolution.LOGGER.info("VILLA built in {} ms", System.currentTimeMillis() - start);
            // Built again over the villa of the last run: the suits of the old cases fell on the floor.
            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(o).inflate(48)).forEach(net.minecraft.world.entity.Entity::discard);
            // The chunks were already sent: they go again whole, with what is in the cases and on the platform.
            ServerLevel built = p.serverLevel();
            for (int cx = -3; cx <= 3; cx++) {
                for (int cz = -3; cz <= 3; cz++) {
                    var chunk = built.getChunk((o.getX() >> 4) + cx, (o.getZ() >> 4) + cz);
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, built.getLightEngine(), null, null));
                }
            }
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of("plan_villa.txt"), villa.plan());
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }

            p.teleportTo(p.serverLevel(), o.getX() + 30.5, o.getY() + 40.0, o.getZ() + 0.5, 90.0F, 30.0F);
        });
        VisualCheck.at(230, () -> MC.levelRenderer.allChanged());
    }

    /** The film of 3.4 with the shaders: the villa, the gallery, oneself in the glass, then the jets, the sea, the sound barrier, the shots and dusk. */
    private static void trailer() {
        BlockPos o = Villa.ORIGIN;
        java.util.function.Function<Float, Vec3> home = partial -> new Vec3(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        raiseVilla(10800L);
        VisualCheck.server(240, p -> {
            p.getInventory().clearContent();
            TestSuits.wear(p, TestSuits.suit("mark_42"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            openSea(p.serverLevel(), o);
        });
        // While the player is not in the picture the camera stands for their eyes, and they are not drawn.
        VisualCheck.view(250, CameraType.FIRST_PERSON, 0.0F);
        record(300, 1660, "trailer");

        // From the sea to the villa, then from above.
        cam(300, 420, home, new Vec3(-75, 5, 38), new Vec3(-38, 10, 14), home, new Vec3(0, 3, 0), new Vec3(2, 2, -1), 60, 58);
        cam(420, 500, home, new Vec3(-30, 38, 36), new Vec3(-8, 42, 44), home, new Vec3(4, -4, -2), new Vec3(2, -4, -2), 60, 60);
        // Along the cases of the gallery.
        cam(500, 600, home, new Vec3(4.5, 1.8, -12.5), new Vec3(4.5, 1.8, 4.5), home, new Vec3(10, 1.2, -9.5), new Vec3(10, 1.2, 8.0), 60, 60);
        // Before the case of War Machine, oneself in the glass.
        VisualCheck.server(596, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            place(p, o.getX() + 8.9, o.getY(), o.getZ() + 2.15, -90.0F, 6.0F);
        });
        VisualCheck.at(598, () -> MC.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        // Over the right shoulder: one's own reflection in the glass beside the head.
        cam(600, 700, ME, new Vec3(-1.25, 2.0, 1.05), new Vec3(-0.95, 1.95, 0.95), ME, new Vec3(1.1, 1.3, 0.33), new Vec3(1.1, 1.3, 0.33), 58, 50);
        // The laboratory.
        cam(700, 790, home, new Vec3(-4.5, -7.3, 9.5), new Vec3(-1.5, -7.6, 6.0), home, new Vec3(8, -8.5, -6), new Vec3(6, -8.6, -4), 72, 70);

        // Take-off from the terrace in the low sun, then out over the sea.
        VisualCheck.server(786, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            place(p, o.getX() - 9.0, o.getY(), o.getZ() + 6.5, 90.0F, 0.0F);
        });
        VisualCheck.view(790, CameraType.THIRD_PERSON_BACK, 0.0F);
        cam(790, 930, home, new Vec3(-11.3, 0.9, 9.2), new Vec3(-12.0, 2.2, 9.8), ME, new Vec3(0, 1.1, 0), new Vec3(0, 0.7, 0), 62, 64);
        VisualCheck.server(816, p -> {
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.setDeltaMovement(0.0, 0.3, 0.0);
            p.hurtMarked = true;
        });
        VisualCheck.hold(818, MC.options.keyJump, true);
        VisualCheck.hold(846, MC.options.keyJump, false);
        VisualCheck.hold(864, MC.options.keyUp, true);
        VisualCheck.hold(928, MC.options.keyUp, false);

        // Low over the open sea: wake, spray and steam.
        VisualCheck.server(930, p -> overSea(p, 1.4, 0.0F));
        VisualCheck.hold(934, MC.options.keyUp, true);
        cam(932, 1060, aside(932, 1060, new Vec3(-3.6, 1.0, -3.2), new Vec3(-3.2, 0.6, 0.8)), Vec3.ZERO, Vec3.ZERO, aside(932, 1060, new Vec3(0, 0.4, 1.5), new Vec3(0, 0.4, 0.5)), Vec3.ZERO, Vec3.ZERO, 62, 62);
        VisualCheck.hold(1058, MC.options.keyUp, false);

        // Up high on the same way, turbo, and the sound barrier.
        VisualCheck.server(1060, p -> overSea(p, 26.0, 0.0F));
        VisualCheck.hold(1062, MC.options.keyUp, true);
        VisualCheck.hold(1080, MC.options.keySprint, true);
        cam(1062, 1220, aside(1062, 1220, new Vec3(-5.5, 1.2, -1.5), new Vec3(-5.0, 1.5, 2.5)), Vec3.ZERO, Vec3.ZERO, aside(1062, 1220, new Vec3(0, 0.6, 1.0), new Vec3(0, 0.6, 2.0)), Vec3.ZERO, Vec3.ZERO, 64, 66);
        VisualCheck.shootWhen(1080, 1196, "trailer_boom", () -> com.starksolution.client.flight.VapourCone.left() == 12);
        // Let go early: the suit turns round to brake, and has to face ahead again before the next shot.
        VisualCheck.hold(1196, MC.options.keySprint, false);
        VisualCheck.hold(1196, MC.options.keyUp, false);

        // Repulsor and unibeam toward the open sea, then a blast on the water.
        VisualCheck.server(1220, p -> overSea(p, 5.0, 15.0F, 60.0));
        VisualCheck.server(1228, p -> overSea(p, 5.0, 15.0F, 60.0));
        cam(1222, 1340, aside(1222, 1340, new Vec3(2.4, 2.6, -5.0), new Vec3(2.0, 2.4, -4.2)), Vec3.ZERO, Vec3.ZERO, aside(1222, 1340, new Vec3(0, 0.5, 14), new Vec3(0, 0.2, 14)), Vec3.ZERO, Vec3.ZERO, 62, 58);
        VisualCheck.ability(1230, "repulsor", true);
        VisualCheck.server(1256, com.starksolution.ability.AbilityManager::fireAimed);
        VisualCheck.ability(1258, "repulsor", false);
        VisualCheck.ability(1272, "unibeam", true);
        VisualCheck.ability(1306, "unibeam", false);
        VisualCheck.server(1316, p -> {
            double yaw = Math.toRadians(seaYaw);
            com.starksolution.ability.AbilityExplosions.detonate(p, p, p.position().add(-Math.sin(yaw) * 14.0, -5.0, Math.cos(yaw) * 14.0), 3.0F, 0.0F);
        });

        // Dusk: the jets and the lights of the suit beside the villa.
        VisualCheck.server(1340, p -> {
            p.serverLevel().setDayTime(13000L);
            place(p, o.getX() - 15.5, o.getY() + 3.0, o.getZ() + 4.5, 90.0F, 0.0F);
        });
        cam(1342, 1480, ME, new Vec3(3.0, -0.6, -2.6), new Vec3(2.4, -0.9, 2.8), ME, new Vec3(0, 0.7, 0), new Vec3(0, 0.7, 0), 55, 55);

        // Down on the terrace: the boots still steam.
        VisualCheck.server(1480, p -> place(p, o.getX() - 9.0, o.getY() + 3.5, o.getZ() + 6.5, 90.0F, 0.0F));
        cam(1482, 1660, ME, new Vec3(-2.8, 0.9, 2.6), new Vec3(-2.4, 1.1, 2.2), ME, new Vec3(0, 1.0, 0), new Vec3(0, 1.0, 0), 60, 56);
        for (int t = 1478; t <= 1560; t += 20) {
            int when = t;
            VisualCheck.server(t, p -> com.starksolution.StarkSolution.LOGGER.info("TRAILER {} server at {} flying {}", when, p.position(), p.getAbilities().flying));
            VisualCheck.at(t, () -> com.starksolution.StarkSolution.LOGGER.info("TRAILER {} client at {}", when, MC.player.position()));
        }
        VisualCheck.server(1500, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        });
        VisualCheck.at(1680, () -> { });
    }

    /** Where the flights over the sea start, and their heading (yaw): the longest stretch of open water among the chunks already there. */
    private static int seaX;
    private static int seaZ;
    private static volatile float seaYaw;

    private static void openSea(ServerLevel level, BlockPos o) {
        int sea = level.getSeaLevel();
        int best = -1;
        for (int radius = 30; radius <= 60; radius += 15) {
            for (int a = 0; a < 16; a++) {
                double around = Math.PI * 2.0 * a / 16.0;
                int x = o.getX() + (int)Math.round(Math.cos(around) * radius);
                int z = o.getZ() + (int)Math.round(Math.sin(around) * radius);
                for (int h = 0; h < 16; h++) {
                    float yaw = h * 22.5F;
                    double way = Math.toRadians(yaw);
                    int run = 0;
                    while (run < 240) {
                        int sx = x + (int)Math.round(-Math.sin(way) * run);
                        int sz = z + (int)Math.round(Math.cos(way) * run);
                        if (!level.hasChunk(sx >> 4, sz >> 4) || level.getHeight(Heightmap.Types.MOTION_BLOCKING, sx, sz) > sea + 1 || level.getFluidState(new BlockPos(sx, sea - 1, sz)).isEmpty()) {
                            break;
                        }

                        run += 4;
                    }

                    if (run > best) {
                        best = run;
                        seaX = x;
                        seaZ = z;
                        seaYaw = yaw;
                    }
                }
            }
        }

        com.starksolution.StarkSolution.LOGGER.info("TRAILER open sea from {} {} heading {} for {} blocks", seaX, seaZ, seaYaw, best);
    }

    /** At the start of the open sea, flying still, so high above the water, facing the way. */
    private static void overSea(net.minecraft.server.level.ServerPlayer p, double above, float pitch) {
        overSea(p, above, pitch, 0.0);
    }

    /** Over the open sea, this far out along it from where it starts. */
    private static void overSea(net.minecraft.server.level.ServerPlayer p, double above, float pitch, double out) {
        ServerLevel level = p.serverLevel();
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        double yaw = Math.toRadians(seaYaw);
        place(p, seaX + 0.5 - Math.sin(yaw) * out, level.getSeaLevel() + above, seaZ + 0.5 + Math.cos(yaw) * out, seaYaw, pitch);
    }

    /** Here, still, and facing there with head and body, on the server and on the screen. */
    private static void place(net.minecraft.server.level.ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch);
        p.setYHeadRot(yaw);
        p.setYBodyRot(yaw);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        MC.execute(() -> {
            MC.player.setYRot(yaw);
            MC.player.setXRot(pitch);
            MC.player.yRotO = yaw;
            MC.player.setYHeadRot(yaw);
            MC.player.yHeadRotO = yaw;
            MC.player.yBodyRot = yaw;
            MC.player.yBodyRotO = yaw;
        });
    }

    /** Beside the player on the way of the sea flights: x to their right, y up, z ahead; from a to b between the ticks. */
    private static Function<Float, Vec3> aside(int from, int to, Vec3 a, Vec3 b) {
        return partial -> {
            float t = Mth.clamp((VisualCheck.clock() + partial - from) / (to - from), 0.0F, 1.0F);
            Vec3 local = a.lerp(b, t);
            double yaw = Math.toRadians(seaYaw);
            Vec3 ahead = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
            Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
            return ME.apply(partial).add(right.scale(local.x)).add(0.0, local.y, 0.0).add(ahead.scale(local.z));
        };
    }

    private static void stillAt(int tick, java.util.function.Function<Float, Vec3> anchor, String name, Vec3 eye, Vec3 look, double fov) {
        cam(tick, tick + 14, anchor, eye, eye, anchor, look, look, fov, fov);
        VisualCheck.shoot(tick + 10, name);
    }

    /** Coasts with a drop to the sea, written as maps in the log: digits are tens of blocks above the sea, ~ is water. */
    private static void coast() {
        String[] biomes = {"stony_shore", "stony_shore", "windswept_hills", "beach"};
        BlockPos[] from = {new BlockPos(0, 64, 0), new BlockPos(2500, 64, -2500), new BlockPos(0, 64, 0), new BlockPos(-2500, 64, 2500)};
        for (int i = 0; i < biomes.length; i++) {
            String biome = biomes[i];
            BlockPos start = from[i];
            int index = i;
            VisualCheck.server(10 + i * 60, p -> {
                ServerLevel level = p.serverLevel();
                var found = level.findClosestBiome3d(holder -> holder.is(ResourceKey.create(Registries.BIOME, new ResourceLocation(biome))), start, 6000, 32, 64);
                if (found == null) {
                    com.starksolution.StarkSolution.LOGGER.info("COAST {} {} not found", index, biome);
                    return;
                }

                BlockPos at = found.getFirst();
                StringBuilder map = new StringBuilder();
                int sea = level.getSeaLevel();
                for (int dz = -48; dz < 48; dz += 2) {
                    map.append('\n');
                    for (int dx = -48; dx < 48; dx += 2) {
                        int x = at.getX() + dx;
                        int z = at.getZ() + dz;
                        level.getChunk(x >> 4, z >> 4);
                        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                        boolean water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) > top && level.getFluidState(new BlockPos(x, top, z)).isEmpty() && !level.getFluidState(new BlockPos(x, top + 1, z)).isEmpty() || top < sea;
                        map.append(water ? '~' : (char)('0' + Mth.clamp((top - sea) / 10, 0, 9)));
                    }
                }

                com.starksolution.StarkSolution.LOGGER.info("COAST {} {} at {} {} {} (rows north to south, columns west to east, 2 blocks each){}", index, biome, at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ(), map);
            });
        }

        VisualCheck.at(300, () -> { });
    }

    /** Where would it look good? */
    private static void scout() {
        String[] biomes = {"jagged_peaks", "cherry_grove", "stony_shore", "windswept_hills", "meadow", "badlands"};
        for (int i = 0; i < biomes.length; i++) {
            String biome = biomes[i];
            int t = 10 + i * 320;
            VisualCheck.server(t, p -> {
                ServerLevel level = p.serverLevel();
                level.setDayTime(11800L);
                var found = level.findClosestBiome3d(holder -> holder.is(ResourceKey.create(Registries.BIOME, new ResourceLocation(biome))), new BlockPos(0, 100, 0), 6000, 64, 64);
                if (found == null) {
                    com.starksolution.StarkSolution.LOGGER.info("SCOUT {} not found", biome);
                    return;
                }

                BlockPos at = found.getFirst();
                level.getChunk(at);
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
                com.starksolution.StarkSolution.LOGGER.info("SCOUT {} {} {} {}", biome, at.getX(), top, at.getZ());
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(level, at.getX(), top + 25, at.getZ(), 90.0F, 15.0F);
            });
            VisualCheck.view(t + 5, CameraType.FIRST_PERSON, 15.0F);
            VisualCheck.shoot(t + 290, "scout_" + biome + "_west");
            VisualCheck.at(t + 291, () -> MC.player.turn(1200.0, 0.0));
            VisualCheck.shoot(t + 310, "scout_" + biome + "_east");
        }
    }
}
