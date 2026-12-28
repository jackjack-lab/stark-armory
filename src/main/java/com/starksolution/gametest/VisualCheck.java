package com.starksolution.gametest;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityManager;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.recall.AssemblyDelivery;
import com.starksolution.recall.DeliveryManager;
import com.starksolution.recall.NanoStowDelivery;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitDefinition;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Development only: plays a few scenes in a real client, takes screenshots and quits. See tools/check_visual.sh. */
@EventBusSubscriber(modid = "starkarmory", value = Dist.CLIENT)
public final class VisualCheck {
    private static final boolean ON = Boolean.getBoolean("starkarmory.visual");
    private static final Minecraft MC = Minecraft.getInstance();
    private static final TreeMap<Integer, Runnable> SCRIPT = new TreeMap<>();
    private static final boolean SHOW = String.valueOf(System.getenv("STARK_GALLERY")).startsWith("show");
    /** STARK_STAY=1: when the scene is over the game stays open and is left to whoever sits in front of it. */
    private static final boolean STAY = System.getenv("STARK_STAY") != null;
    private static boolean free;
    private static boolean opened;
    private static int clock = -60;
    private static String shot;
    private static int last;

    static int clock() {
        return clock;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (!ON || event.phase != Phase.END) {
            return;
        }

        if (TogetherSeen.ON && opened && MC.player == null) {
            TogetherSeen.waiting();
        }

        if (!opened && MC.screen instanceof TitleScreen && !(TogetherSeen.ON && MC.getOverlay() != null)) {
            opened = true;
            if (TogetherSeen.ON) {
                TogetherSeen.connect();
                return;
            }

            if (SHOW) {
                show();
                return;
            }

            boolean land = String.valueOf(System.getenv("STARK_GALLERY")).startsWith("land");
            LevelSettings settings = new LevelSettings(
                "visual", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT
            );
            MC.createWorldOpenFlows()
                .createFreshLevel(
                    "visual",
                    settings,
                    new WorldOptions(land ? 2026L : 1L, land, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(land ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions()
                );
        } else if (free) {
            return;
        } else if (MC.player != null && MC.level != null && (MC.getSingleplayerServer() != null || TogetherSeen.ON)) {
            if (SCRIPT.isEmpty()) {
                script();
            }

            if (!(TogetherSeen.ON || "note28".equals(System.getenv("STARK_GALLERY")) || "repairfour".equals(System.getenv("STARK_GALLERY")) || MC.screen instanceof net.minecraftforge.client.gui.ModListScreen || MC.screen instanceof net.minecraft.client.gui.screens.advancements.AdvancementsScreen || MC.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen || MC.screen instanceof com.starksolution.client.screen.CarouselScreen || MC.screen instanceof com.starksolution.client.screen.PickScreen)) {
                MC.setScreen(null);
            }

            Runnable step = SCRIPT.get(++clock);
            if (step != null) {
                step.run();
            }

            if (clock > last + 10) {
                if (STAY) {
                    free = true;
                } else {
                    MC.stop();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderTick(RenderTickEvent event) {
        if (ON && event.phase == Phase.END && move != null && MC.level != null) {
            lookForFire(event.renderTickTime);
        }

        if (ON && event.phase == Phase.END && shot != null && MC.level != null) {
            Screenshot.grab(MC.gameDirectory, shot + ".png", MC.getMainRenderTarget(), message -> {
            });
            shot = null;
        }
    }

    /** The films have a world of their own, with mountains, that stays. */
    private static void show() {
        if (MC.getLevelSource().levelExists("show")) {
            MC.createWorldOpenFlows().loadLevel(new TitleScreen(), "show");
        } else {
            MC.createWorldOpenFlows().createFreshLevel(
                "show", new LevelSettings("show", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(2026L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions()
            );
        }
    }

    static void at(int tick, Runnable action) {
        SCRIPT.merge(tick, action, (a, b) -> () -> {
            a.run();
            b.run();
        });
        last = Math.max(last, tick);
    }

    static void shoot(int tick, String name) {
        // The advancements must not cover what is looked at.
        at(tick, () -> MC.getToasts().clear());
        at(tick, () -> shot = name);
    }

    /** One picture, at the first tick between from and to when the condition holds. */
    static void shootWhen(int from, int to, String name, java.util.function.BooleanSupplier when) {
        boolean[] taken = {false};
        for (int tick = from; tick <= to; tick++) {
            at(tick, () -> {
                if (!taken[0] && when.getAsBoolean()) {
                    taken[0] = true;
                    MC.getToasts().clear();
                    shot = name;
                }
            });
        }
    }

    static void server(int tick, Consumer<ServerPlayer> action) {
        at(tick, () -> MC.getSingleplayerServer().execute(() -> action.accept(MC.getSingleplayerServer().getPlayerList().getPlayers().get(0))));
    }

    static void view(int tick, CameraType camera, float pitch) {
        at(tick, () -> {
            MC.options.setCameraType(camera);
            MC.player.setXRot(pitch);
        });
    }

    static void ability(int tick, String id, boolean down) {
        server(tick, p -> AbilityManager.onInput(p, new net.minecraft.resources.ResourceLocation("starkarmory", id), down, AbilityContext.NO_TARGETS));
    }

    static void strip(ServerPlayer player) {
        net.minecraft.world.entity.Entity mech = player.getVehicle();
        if (mech != null) {
            player.stopRiding();
            mech.discard();
        }

        for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static void dress(int tick) {
        server(tick, p -> {
            strip(p);
            SuitDefinition suit = TestSuits.suit("mark_50");
            com.starksolution.suit.NanoReactors.reactor(p).install(3, 100000);
            com.starksolution.suit.NanoReactors.install(p, new ItemStack(com.starksolution.registry.ModItems.nanoReactor(suit)));
            com.starksolution.recall.RecallService.callLast(p);
        });
    }

    /** Every suit asked for, front, back and in flight pose: STARK_GALLERY="mark_3 mark_24". */
    private static void gallery(String[] suits) {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
        });
        int t = 20;
        for (String id : suits) {
            server(t, p -> {
                strip(p);
                TestSuits.wear(p, TestSuits.suit(id), SuitPiece.BODY.toArray(new SuitPiece[0]));
            });
            view(t, CameraType.THIRD_PERSON_FRONT, 8.0F);
            shoot(t + 7, id + "_front");
            view(t + 8, CameraType.THIRD_PERSON_BACK, 8.0F);
            shoot(t + 10, id + "_back");
            view(t + 11, CameraType.FIRST_PERSON, 0.0F);
            shoot(t + 13, id + "_hand");
            t += 14;
        }
    }

    /** The suit tab from top to bottom: STARK_GALLERY=creative. */
    private static void creative() {
        at(20, () -> {
            net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(
                net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class, null,
                com.starksolution.registry.ModCreativeTabs.SUITS.get(), "f_98507_"
            );
            MC.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(MC.player, MC.player.connection.enabledFeatures(), false));
        });
        shoot(30, "creative_top");
        at(32, () -> {
            for (int i = 0; i < 100; i++) {
                MC.screen.mouseScrolled(0, 0, -1);
            }
        });
        shoot(38, "creative_bottom");
    }

    /** The aiming arm standing, running, crouching and flying, from the eyes and from outside: STARK_GALLERY=aim. */
    /** Aiming while flying: the fire of the hands goes out and comes back, and the suit slows down. STARK_GALLERY=aimfly. */
    private static void aimFly() {
        server(1, p -> p.getInventory().clearContent());
        put(5, "mark_3");
        server(8, p -> p.teleportTo(p.getX(), p.getY() + 60.0, p.getZ()));
        at(12, () -> {
            MC.player.getAbilities().flying = true;
            MC.player.onUpdateAbilities();
            MC.options.keyUp.setDown(true);
        });
        view(13, CameraType.THIRD_PERSON_BACK, 0.0F);
        speed(68, "flying");
        shoot(70, "1_flying");
        at(72, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(true));
        shoot(80, "2_aiming");
        at(90, () -> net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey()));
        shoot(92, "3_shot");
        view(100, CameraType.THIRD_PERSON_FRONT, 0.0F);
        shoot(104, "4_aiming_front");
        view(110, CameraType.FIRST_PERSON, 0.0F);
        shoot(116, "5_aiming_first");
        speed(190, "aiming");
        view(191, CameraType.THIRD_PERSON_BACK, 0.0F);
        at(194, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(false));
        shoot(206, "6_flying_again");
        speed(270, "flying again");
    }

    private static void speed(int tick, String when) {
        at(tick, () -> org.slf4j.LoggerFactory.getLogger("aimfly").info("SPEED {}: {} blocks/s", when,
            Math.round(20.0 * MC.player.position().distanceTo(new net.minecraft.world.phys.Vec3(MC.player.xo, MC.player.yo, MC.player.zo)) * 10.0) / 10.0));
    }

    /** The light of the palms and the unibeam, from the eyes and from outside: with any pack, never black, always seen. STARK_GALLERY=glow. */
    private static void glow() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
        });
        put(5, "mark_42");
        view(6, CameraType.FIRST_PERSON, 0.0F);
        at(30, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(true));
        shoot(55, "glow_1_palms");
        at(58, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(false));
        view(62, CameraType.THIRD_PERSON_BACK, 0.0F);
        // Facing south, seen from the side and a little ahead: the palms, then the whole length of the beam.
        at(64, () -> {
            MC.player.setYRot(0.0F);
            MC.player.setYHeadRot(0.0F);
            MC.player.setYBodyRot(0.0F);
        });
        Showreel.cam(66, 100, Showreel.ME, new Vec3(2.4, 1.6, 3.2), new Vec3(2.4, 1.6, 3.2), Showreel.ME, new Vec3(0, 1.3, 0.4), new Vec3(0, 1.3, 0.4), 60, 60);
        Showreel.cam(110, 180, Showreel.ME, new Vec3(6.0, 1.9, 4.0), new Vec3(6.0, 1.9, 4.0), Showreel.ME, new Vec3(0, 1.3, 7.0), new Vec3(0, 1.3, 7.0), 70, 70);
        at(70, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(true));
        shoot(95, "glow_2_palms_outside");
        at(98, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(false));
        // The unibeam charges while held and fires when let go, for fourteen ticks.
        ability(120, "unibeam", true);
        ability(165, "unibeam", false);
        shoot(170, "glow_3_unibeam");
    }

    /** Both palms, with the real keys: raised, charged, a shot from each, seen from every side, then something in the hand. STARK_GALLERY=hands. */
    private static void hands() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
        });
        put(5, "mark_3");
        view(6, CameraType.FIRST_PERSON, 0.0F);
        at(30, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(true));
        shoot(33, "1_raising");
        shoot(55, "2_full");
        int t = 60;
        for (CameraType camera : new CameraType[]{CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
            view(t, camera, 0.0F);
            String name = (3 + camera.ordinal()) + "_" + camera.name().toLowerCase(java.util.Locale.ROOT);
            for (int i = 0; i < 2; i++) {
                at(t + 20 + 8 * i, () -> net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey()));
                for (int k = 1; k <= 3; k++) {
                    shoot(t + 20 + 8 * i + k, name + "_shot" + (i + 1) + "_" + k);
                }
            }

            t += 45;
        }

        view(t, CameraType.FIRST_PERSON, 0.0F);
        server(t + 5, p -> p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.TORCH)));
        shoot(t + 16, "6_torch_in_hand");
        at(t + 20, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(false));
    }

    private static void aim() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
        });
        put(5, "mark_3");
        view(6, CameraType.FIRST_PERSON, 0.0F);
        ability(30, "repulsor", true);
        shoot(32, "stand_first_raising");
        int t = 40;
        for (String how : new String[]{"stand", "run", "crouch", "fly", "dive"}) {
            at(t, () -> {
                MC.options.keyUp.setDown(!how.equals("stand") && !how.equals("crouch"));
                MC.options.keyShift.setDown(how.equals("crouch"));
            });
            if (how.equals("fly")) {
                server(t, p -> p.teleportTo(p.getX(), p.getY() + 60.0, p.getZ()));
                at(t + 3, () -> {
                    MC.player.getAbilities().flying = true;
                    MC.player.onUpdateAbilities();
                });
            }

            float pitch = how.equals("dive") ? 35.0F : 0.0F;
            view(t + 4, CameraType.FIRST_PERSON, pitch);
            for (int i = 0; i < 3; i++) {
                shoot(t + 24 + i, how + "_first_" + i);
            }

            view(t + 28, CameraType.THIRD_PERSON_BACK, pitch);
            shoot(t + 31, how + "_back");
            view(t + 32, CameraType.THIRD_PERSON_FRONT, pitch);
            shoot(t + 35, how + "_front");
            server(t + 36, AbilityManager::fireAimed);
            shoot(t + 38, how + "_shot");
            t += 42;
        }
    }

    /** Take-off, straight flight, hard turns, view changes, landing: the log says how many engine sounds were started. STARK_GALLERY=sound. */
    private static void sound() {
        put(5, "mark_3");
        view(6, CameraType.THIRD_PERSON_BACK, 0.0F);
        count(25, "before take-off");
        server(30, p -> p.teleportTo(p.getX(), p.getY() + 60.0, p.getZ()));
        at(33, () -> {
            MC.player.getAbilities().flying = true;
            MC.player.onUpdateAbilities();
            MC.options.keyUp.setDown(true);
        });
        count(70, "straight flight");
        for (int t = 71; t < 170; t++) {
            int side = t / 25 % 2 == 0 ? 1 : -1;
            at(t, () -> MC.player.setYRot(MC.player.getYRot() + 14.0F * side));
        }

        count(170, "after 100 ticks of turns");
        for (int i = 0; i < 6; i++) {
            view(172 + 8 * i, i % 2 == 0 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK, 0.0F);
        }

        count(222, "after 6 view changes");
        at(223, () -> {
            MC.options.keyUp.setDown(false);
            MC.player.getAbilities().flying = false;
            MC.player.onUpdateAbilities();
        });
        server(224, p -> p.teleportTo(p.getX(), -60.0, p.getZ()));
        count(300, "landed");
    }

    private static void count(int tick, String when) {
        at(tick, () -> com.starksolution.StarkSolution.LOGGER.info(
            "ENGINE {}: state {}, layers {}, started in all {}", when, com.starksolution.client.flight.FlightVisuals.state(MC.player),
            com.starksolution.client.flight.FlightSoundController.layers(), com.starksolution.client.flight.FlightSoundController.started()
        ));
    }

    /** Every suit in its case, five at a time from the front and one row from the side; the log has the measures. STARK_GALLERY=hall. */
    private static void hall() {
        java.util.List<SuitDefinition> slim = com.starksolution.suit.ModSuits.all().stream().filter(suit -> !suit.mech()).toList();
        java.util.List<SuitDefinition> mechs = com.starksolution.suit.ModSuits.all().stream().filter(SuitDefinition::mech).toList();
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            for (int i = 0; i < slim.size(); i++) {
                // Rows of five, one behind the other, far enough apart for the camera.
                net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(i % 5, -60, 100 + i / 5 * 8);
                var state = com.starksolution.registry.ModBlocks.HALL_OF_ARMOR.get().defaultBlockState();
                level.setBlock(pos, state, 2);
                level.setBlock(pos.above(), state.setValue(com.starksolution.block.HallOfArmorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
                fill(level, pos, slim.get(i));
            }

            for (int i = 0; i < mechs.size(); i++) {
                net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(40 + 4 * i, -60, 100);
                com.starksolution.registry.ModBlocks.MECH_CASE.get().build(level, pos, net.minecraft.core.Direction.NORTH);
                fill(level, pos, mechs.get(i));
            }
        });
        at(3, () -> {
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        });
        int t = 30;
        for (int row = 0; row * 5 < slim.size(); row++) {
            stand(t, 2.5, 100 + row * 8 - 2.9, 0.0F);
            shoot(t + 14, String.format("hall_%02d", row));
            t += 16;
        }

        stand(t, -1.6, 97.8, -48.0F);
        shoot(t + 14, "hall_side");
        stand(t + 16, 46.5, 92.5, 0.0F);
        shoot(t + 40, "hall_mechs");
        stand(t + 42, 36.0, 95.0, -45.0F);
        shoot(t + 56, "hall_mechs_side");
        at(t + 57, () -> com.starksolution.suit.ModSuits.all().forEach(suit -> {
            var room = suit.mech() ? com.starksolution.client.render.block.SuitFit.Room.BIG : com.starksolution.client.render.block.SuitFit.Room.SLIM;
            var fit = com.starksolution.client.render.block.SuitFit.of(suit, room);
            com.starksolution.StarkSolution.LOGGER.info("CASE {} {} scale {} arms {} size {} shown {}", fit.fits(room) ? "ok" : "OUT", suit.id(), fit.scale(), fit.armShift(), fit.size(), fit.shown());
        }));
    }

    /** Bench, repeaters, glasses, drone, glove and grenade. STARK_GALLERY=gadgets. */
    static void hold(int tick, net.minecraft.client.KeyMapping key, boolean down) {
        at(tick, () -> key.setDown(down));
    }

    /** Nanites from close by, the bow blade, and the fire from outside. STARK_GALLERY=nanolook. */
    private static void nanolook() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 0.5, 0.0F, 0.0F);
        });
        at(4, () -> MC.options.hideGui = true);
        around(6, 35.0F, 1.4, 2.3);
        dress(10);
        for (int t : new int[]{5, 11, 14, 17, 21, 27}) {
            shoot(10 + t, "nl_form_" + t);
        }

        ability(60, "nano_blades", true);
        shoot(63, "nl_blade_growing");
        shoot(75, "nl_blade");
        around(76, -60.0F, 1.4, 2.6);
        shoot(79, "nl_blade_side");
        at(80, () -> MC.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND));
        shoot(83, "nl_blade_swing");
        at(86, () -> MC.setCameraEntity(MC.player));
        view(87, CameraType.FIRST_PERSON, 0.0F);
        at(87, () -> MC.options.hideGui = false);
        server(87, p -> p.getInventory().clearContent());
        server(88, p -> TestSuits.wear(p, TestSuits.suit("mark_50"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0])));
        ability(89, "nano_blades", true);
        shoot(100, "nl_blade_inside");
        ability(101, "nano_blades", true);
        view(104, CameraType.THIRD_PERSON_FRONT, 0.0F);
        ability(108, "nano_shield", true);
        shoot(111, "nl_shield_growing");
        ability(120, "nano_shield", true);
        ability(130, "nano_cannon", true);
        shoot(133, "nl_cannon_growing");
        String[] ids = {"mark_50", "mark_2"};
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            int t = 160 + i * 150;
            server(t, p -> {
                TestSuits.wear(p, TestSuits.suit(id), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
                StarkPlayerData.get(p).orElseThrow().reactor().setEnergy(Integer.MAX_VALUE);
                p.serverLevel().setDayTime(12700L);
                p.teleportTo(p.serverLevel(), 0.5, 100.0, 0.5, 0.0F, 0.0F);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            });
            at(t + 3, () -> MC.options.hideGui = true);
            view(t + 4, CameraType.THIRD_PERSON_FRONT, 0.0F);
            shoot(t + 24, "nl_hover_" + id);
            view(t + 25, CameraType.THIRD_PERSON_BACK, 20.0F);
            hold(t + 26, MC.options.keyUp, true);
            shoot(t + 48, "nl_fly_" + id);
            at(t + 49, () -> MC.player.turn(400.0, 0.0));
            shoot(t + 53, "nl_turn_" + id);
            hold(t + 56, MC.options.keySprint, true);
            shoot(t + 130, "nl_boost_" + id);
            at(t + 131, () -> MC.player.turn(400.0, 0.0));
            shoot(t + 135, "nl_boost_turn_" + id);
            hold(t + 136, MC.options.keySprint, false);
            hold(t + 136, MC.options.keyUp, false);
        }
    }

    /** Everything nanites can build, from behind, from the front and from inside. */
    private static void shapes() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.serverLevel().setDayTime(4000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 0.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_85"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            for (int i = 0; i < 3; i++) {
                var cow = net.minecraft.world.entity.EntityType.COW.create(p.serverLevel());
                cow.setNoAi(true);
                cow.moveTo(-4.5 + 5.0 * i, -60.0, -9.5);
                cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(900.0);
                cow.setHealth(900.0F);
                p.serverLevel().addFreshEntity(cow);
            }
        });
        view(10, CameraType.THIRD_PERSON_FRONT, 5.0F);
        ability(20, "nano_shield", true);
        ability(20, "nano_conductor", true);
        shoot(24, "shapes_growing");
        shoot(40, "shapes_shield");
        server(41, p -> p.getItemBySlot(EquipmentSlot.CHEST).getOrCreateTagElement("NanoShield").putFloat("Taken", 34.0F));
        server(41, p -> p.getItemBySlot(EquipmentSlot.CHEST).getOrCreateTagElement("NanoShield").putLong("At", p.level().getGameTime() + 100L));
        shoot(48, "shapes_cracked");
        view(50, CameraType.FIRST_PERSON, 0.0F);
        shoot(56, "shapes_inside");
        ability(58, "nano_shield", true);
        view(60, CameraType.THIRD_PERSON_FRONT, 5.0F);
        ability(62, "nano_rams", true);
        shoot(70, "shapes_rams");
        ability(90, "nano_clamp", true);
        server(92, p -> com.starksolution.network.ModNetwork.sendToTrackingAndSelf(p, new com.starksolution.network.ActionPosePacket(p.getId(), com.starksolution.ability.ActionPose.CLAMP, 40, false)));
        shoot(98, "shapes_clamp_open");
        shoot(112, "shapes_clamp");
        ability(140, "nano_drones", true);
        shoot(155, "shapes_drones");
        view(157, CameraType.THIRD_PERSON_BACK, 15.0F);
        server(160, p -> {
            int[] ids = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class, p.getBoundingBox().inflate(30.0)).stream().mapToInt(net.minecraft.world.entity.Entity::getId).toArray();
            TestSuits.use(p, "nano_panels", ids);
        });
        shoot(172, "shapes_panels");
        shoot(178, "shapes_beams");
        ability(190, "nano_drones", true);
        server(380, p -> TestSuits.use(p, "nano_panels"));
        shoot(398, "shapes_focus");
        ability(400, "nano_thruster", true);
        server(402, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -40.0, 0.5, 0.0F, 0.0F);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        hold(404, MC.options.keyUp, true);
        view(404, CameraType.THIRD_PERSON_BACK, 20.0F);
        shoot(425, "shapes_rocket");
        hold(428, MC.options.keyUp, false);
        at(440, () -> {
            var suit = TestSuits.suit("mark_85");
            MC.setScreen(new com.starksolution.client.screen.AbilityWheelScreen(suit, com.starksolution.ability.ModAbilities.nanoForms(suit), com.starksolution.ability.ModAbilities.NANO_PANELS.get(), com.starksolution.client.input.SuitKeys.NANO_WHEEL));
            shot = "shapes_wheel";
        });
    }

    /** The table on each of its pages, the screens and a self-destruct. */
    /** An outpost at night: quiet, with lights and folded turrets, then on the alert. */
    private static void guards() {
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            level.setDayTime(18000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
            p.connection.teleport(217.0, -47.0, 15.0, 135.0F, 25.0F);
        });
        view(4, CameraType.FIRST_PERSON, 5.0F);
        server(40, p -> {
            var kind = com.starksolution.acheron.base.BaseKind.OUTPOST;
            com.starksolution.acheron.base.AcheronBases.build(new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(200, -61, 0), null, p.serverLevel().random, kind), kind, 20);
        });
        shoot(90, "guards_quiet");
        server(92, p -> p.connection.teleport(206.5, -50.5, 15.5, -150.0F, 12.0F));
        shoot(112, "guards_turret_folded");
        server(114, p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100000, 4, false, false));
            p.connection.teleport(200.5, -60.0, 9.0, 180.0F, 0.0F);
        });
        for (int i = 0; i < 4; i++) {
            shoot(150 + 25 * i, "guards_fight_" + i);
        }

        server(250, p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.connection.teleport(206.5, -50.5, 15.5, -150.0F, 12.0F);
        });
        shoot(262, "guards_turret_up");
    }

    /** The troops of 2.5 from both sides, their ranks, a marksman at work, and the scenes of the bosses. */
    private static void troops() {
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
            var kinds = com.starksolution.acheron.AcheronKind.values();
            for (int i = 7; i < kinds.length; i++) {
                for (int back = 0; back < 2; back++) {
                    var mob = com.starksolution.registry.ModEntities.acheron(kinds[i]).create(level);
                    mob.setNoAi(true);
                    mob.moveTo((i - 10.5) * 2.4, -60.0, -4.0 - back * 9.0, back * 180.0F, 0.0F);
                    mob.setYHeadRot(back * 180.0F);
                    mob.setYBodyRot(back * 180.0F);
                    level.addFreshEntity(mob);
                }
            }

            for (int i = 0; i < 3; i++) {
                var mob = com.starksolution.registry.ModEntities.acheron(com.starksolution.acheron.AcheronKind.SOLDIER).create(level);
                mob.setNoAi(true);
                mob.rank(i);
                mob.moveTo(30.0 + i * 1.6, -60.0, -4.0, 0.0F, 0.0F);
                level.addFreshEntity(mob);
            }

            p.connection.teleport(0.0, -59.8, 4.0, 180.0F, 2.0F);
        });
        view(4, CameraType.FIRST_PERSON, 5.0F);
        shoot(24, "troops_row");
        server(25, p -> p.connection.teleport(0.0, -59.8, -21.0, 0.0F, 2.0F));
        shoot(44, "troops_back");
        server(45, p -> p.connection.teleport(31.6, -60.0, 0.0, 180.0F, 2.0F));
        shoot(64, "troops_ranks");
        server(65, p -> {
            p.connection.teleport(504.0, -58.0, 8.0, 150.0F, 10.0F);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100000, 4, false, false));
        });
        server(85, p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.connection.teleport(500.5, -60.0, 8.0, 180.0F, 0.0F);
            var mob = com.starksolution.registry.ModEntities.acheron(com.starksolution.acheron.AcheronKind.SNIPER).create(p.serverLevel());
            mob.moveTo(504.5, -60.0, -8.0, 0.0F, 0.0F);
            p.serverLevel().addFreshEntity(mob);
        });
        for (int i = 0; i < 2; i++) {
            shoot(125 + 12 * i, "troops_line_" + i);
        }

        String[] bosses = {"castellan", "smelter", "flock", "auditor"};
        for (int i = 0; i < 4; i++) {
            int start = 160 + i * 190;
            var kind = com.starksolution.acheron.AcheronKind.valueOf(bosses[i].toUpperCase(java.util.Locale.ROOT));
            int bossX = 1000 + i * 120;
            com.starksolution.acheron.AcheronBoss[] boss = new com.starksolution.acheron.AcheronBoss[1];
            server(start, p -> {
                p.serverLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(com.starksolution.acheron.AcheronMob.class), mob -> mob.getX() > 400.0).forEach(net.minecraft.world.entity.Entity::discard);
                p.connection.teleport(bossX + 0.5, -60.0, 10.0, 180.0F, 0.0F);
            });
            server(start + 20, p -> {
                boss[0] = (com.starksolution.acheron.AcheronBoss)com.starksolution.registry.ModEntities.acheron(kind).create(p.serverLevel());
                boss[0].setPos(bossX + 0.5, -60.0 + (boss[0].isNoGravity() ? 4.0 : 0.0), 0.0);
                boss[0].wake(new net.minecraft.core.BlockPos(bossX, -60, 0), null, 1);
                p.serverLevel().addFreshEntity(boss[0]);
            });
            server(start + 82, p -> boss[0].setHealth(boss[0].getMaxHealth() * 0.3F));
            server(start + 155, p -> boss[0].hurt(p.serverLevel().damageSources().fellOutOfWorld(), 100000.0F));
            int[] when = {40, 80, 150, 178};
            String[] what = {"entrance", "ready", "phase", "end"};
            for (int shot = 0; shot < 4; shot++) {
                at(start + when[shot] - 1, () -> MC.level.entitiesForRendering().forEach(entity -> {
                    if (entity instanceof com.starksolution.acheron.AcheronBoss) {
                        MC.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, entity.position().add(0.0, 1.5, 0.0));
                    }
                }));
                shoot(start + when[shot], "troops_" + bosses[i] + "_" + what[shot]);
            }
        }
    }

    /** The Consortium: everybody in a row, the three bases, the bosses at work. */
    private static void acheron() {
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            var kinds = com.starksolution.acheron.AcheronKind.values();
            for (int i = 0; i < kinds.length; i++) {
                for (int back = 0; back < 2; back++) {
                    var mob = com.starksolution.registry.ModEntities.acheron(kinds[i]).create(level);
                    mob.setNoAi(true);
                    mob.moveTo(-9.0 + i * 3.0, -60.0 + (kinds[i] == com.starksolution.acheron.AcheronKind.SCOUT ? 1.0 : 0.0), -4.0 - back * 9.0, back * 180.0F, 0.0F);
                    mob.setYHeadRot(back * 180.0F);
                    mob.setYBodyRot(back * 180.0F);
                    level.addFreshEntity(mob);
                }
            }

            p.connection.teleport(-3.0, -59.5, 3.0, 180.0F, 5.0F);
        });
        view(4, CameraType.FIRST_PERSON, 5.0F);
        shoot(20, "acheron_row_a");
        server(21, p -> p.connection.teleport(4.5, -59.5, 1.5, 180.0F, 0.0F));
        shoot(38, "acheron_row_b");
        server(39, p -> p.connection.teleport(0.0, -59.0, -20.0, 0.0F, 5.0F));
        shoot(56, "acheron_back");
        String[] names = {"outpost", "factory", "platform"};
        int[][] eyes = {{18, -45, 26, 145, 28}, {13, -49, 15, 140, 22}, {26, -8, 34, 142, 24}};
        for (int i = 0; i < 3; i++) {
            var kind = com.starksolution.acheron.base.BaseKind.values()[i];
            int x = 200 * (i + 1);
            int floor = i == 0 ? -61 : i == 1 ? -58 : -30;
            int[] eye = eyes[i];
            int start = 60 + i * 80;
            server(start, p -> p.connection.teleport(x + eye[0], eye[1], eye[2], eye[3], eye[4]));
            server(start + 40, p -> com.starksolution.acheron.base.AcheronBases.build(
                new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(x, floor, 0), null, p.serverLevel().random, kind), kind, 20));
            shoot(start + 72, "acheron_" + names[i]);
        }

        server(302, p -> p.connection.teleport(400.0, -53.0, 14.0, 180.0F, 12.0F));
        shoot(345, "acheron_factory_console");
        server(347, p -> p.connection.teleport(200.0, -58.0, 0.0, 180.0F, 8.0F));
        shoot(390, "acheron_outpost_console");
        // The bosses need somebody to fight.
        String[] bosses = {"smelter", "flock", "auditor"};
        for (int i = 0; i < 3; i++) {
            int start = 395 + i * 200;
            var kind = com.starksolution.acheron.AcheronKind.valueOf(bosses[i].toUpperCase(java.util.Locale.ROOT));
            int bossX = 1000 + i * 120;
            server(start, p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100000, 4, false, false));
                p.connection.teleport(bossX + 0.5, -60.0, 12.0, 180.0F, 0.0F);
            });
            server(start + 15, p -> {
                var boss = (com.starksolution.acheron.AcheronBoss)com.starksolution.registry.ModEntities.acheron(kind).create(p.serverLevel());
                boss.setPos(bossX + 0.5, -60.0 + (boss.isNoGravity() ? 4.0 : 0.0), 0.0);
                boss.wake(new net.minecraft.core.BlockPos(bossX, -60, 0), null, 1);
                p.serverLevel().addFreshEntity(boss);
                boss.setHealth(boss.getMaxHealth() * 0.3F);
                if (boss instanceof com.starksolution.acheron.AcheronAuditor auditor) {
                    auditor.file(p, com.starksolution.ability.ModAbilities.UNIBEAM.get());
                }
            });
            for (int shot = 0; shot < 5; shot++) {
                at(start + 69 + shot * 28, () -> MC.level.entitiesForRendering().forEach(entity -> {
                    if (entity instanceof com.starksolution.acheron.AcheronBoss) {
                        MC.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, entity.position().add(0.0, 1.5, 0.0));
                    }
                }));
                shoot(start + 70 + shot * 28, "acheron_" + bosses[i] + "_" + shot);
            }

            server(start + 196, p -> p.serverLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(com.starksolution.acheron.AcheronMob.class), mob -> mob.getX() > 900.0).forEach(net.minecraft.world.entity.Entity::discard));
        }

    }

    /** The glasses alone, under a visor, on the other side, on the face, and their orders. */
    private static void glasses() {
        String[] suits = {"mark_7", "mark_42", "war_machine_mk1", "mark_50", "mark_17", "mark_5", "mark_3", "mark_85", "mark_1", "mark_39"};
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 300.5, 0.0F, 4.0F);
            com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> {
                java.util.Arrays.fill(d.trials(), 3);
                d.reactor().install(4, 1000000);
            });
            var data = com.starksolution.armory.ArmorySavedData.get(p.server);
            for (int i = 0; i < suits.length; i++) {
                var suit = TestSuits.suit(suits[i]);
                var record = data.create(UUID.randomUUID(), p.getUUID(), suit);
                var pieces = TestSuits.items(suit);
                com.starksolution.suit.SuitIntegrity.set(pieces.get(1), com.starksolution.suit.SuitIntegrity.max(pieces.get(1)) * (10 - i) / 10);
                record.setHall(p.level().dimension(), new net.minecraft.core.BlockPos(40 * i, -60, 260), pieces);
                data.changed(record);
            }

            var pair = new ItemStack(com.starksolution.gadget.Gadget.SCAN_GLASSES.item());
            com.starksolution.gadget.Glasses.wear(p, pair);
        });
        view(4, CameraType.THIRD_PERSON_FRONT, 0.0F);
        shoot(30, "glasses_face_off");
        server(31, com.starksolution.gadget.Glasses::toggle);
        shoot(50, "glasses_face_on");
        view(51, CameraType.FIRST_PERSON, 4.0F);
        shoot(60, "glasses_hud");
        at(61, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(62, () -> com.starksolution.client.glasses.GlassesConsole.scroll(5));
        shoot(70, "glasses_scrolled");
        // Under a suit there is nothing, and the key only says why; a nanotech without its helmet lets them be.
        server(76, p -> TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0])));
        server(100, com.starksolution.gadget.Glasses::toggle);
        shoot(104, "glasses_suit");
        server(106, p -> {
            strip(p);
            TestSuits.wear(p, TestSuits.suit("mark_50"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            com.starksolution.item.SuitArmorItem.setFaceplateOpen(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD), true);
            com.starksolution.gadget.Glasses.toggle(p);
        });
        shoot(124, "glasses_nano");
        at(125, () -> com.starksolution.config.ClientConfig.SUIT_LIST_LEFT.set(true));
        server(126, VisualCheck::strip);
        shoot(140, "glasses_left");
        at(141, () -> {
            com.starksolution.config.ClientConfig.SUIT_LIST_LEFT.set(false);
            com.starksolution.client.glasses.GlassesConsole.confirm();
            com.starksolution.client.glasses.GlassesConsole.confirm();
            com.starksolution.client.glasses.GlassesConsole.scroll(2);
        });
        shoot(152, "glasses_actions");
        // The third line is "follow me".
        at(154, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(170, () -> com.mojang.logging.LogUtils.getLogger().info("GLASSES menu {} suit {}", com.starksolution.client.glasses.GlassesConsole.menu().level(), com.starksolution.client.glasses.GlassesConsole.selected().state()));
        at(172, () -> com.starksolution.client.glasses.GlassesConsole.scroll(4));
        shoot(182, "glasses_end");
        at(186, () -> {
            MC.setScreen(new com.starksolution.client.screen.OptionsScreen(null));
            shot = "glasses_options";
        });
        at(190, () -> {
            var icon = MC.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(com.starksolution.StarkSolution.id("slot/empty_glasses_slot"));
            com.mojang.logging.LogUtils.getLogger().info("slot icon: {}", icon.contents().name());
        });
    }

    private static void factory() {
        int deep = 36;
        int y = -58;
        at(1, () -> MC.options.hideGui = true);
        for (int i = 0; i < 2; i++) {
            int x = 200 * i;
            int now = i;
            server(5 + i * 5, p -> {
                p.setGameMode(GameType.SPECTATOR);
                p.serverLevel().setDayTime(3000L);
                // The land it lies under.
                net.minecraft.core.BlockPos.betweenClosed(x - 45, y + deep, -12, x + 45, y + deep, 70).forEach(pos -> p.serverLevel().setBlock(pos, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2 | 16));
                com.starksolution.acheron.base.BasePlan.fresh(now * 991L + 6L, now == 0 ? com.starksolution.acheron.base.BaseLook.PLAIN : com.starksolution.acheron.base.BaseLook.SAND)
                    .build(new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(x, y, 0), null, p.serverLevel().random, com.starksolution.acheron.base.BaseKind.FACTORY), com.starksolution.acheron.base.BaseKind.FACTORY, deep);
                p.teleportTo(p.serverLevel(), 32.5, y + deep + 24, 74.5, 143.0F, 22.0F);
            });
        }

        Object[][] eyes = {
            {"yard", 0, 32.5, 60.0, 74.5, 143.0F, 22.0F}, {"yard_sand", 1, -34.5, 60.0, 72.5, 217.0F, 22.0F}, {"yard_near", 0, 9.5, 40.0, 45.5, 160.0F, 0.0F},
            {"ramp", 0, 4.5, 20.0, 37.5, 135.0F, 25.0F}, {"hall", 0, 0.5, 13.0, 15.5, 180.0F, 25.0F}, {"hall_floor", 1, 5.5, 2.7, 16.0, 160.0F, -8.0F},
            {"assembly", 0, -29.0, 4.0, 13.5, 180.0F, 12.0F}, {"laboratory", 0, 36.5, 3.5, -4.5, 110.0F, 8.0F}, {"storage", 0, 20.5, 3.5, 5.0, 290.0F, 5.0F},
            {"control", 0, 6.5, 9.0, -20.5, 145.0F, 15.0F}, {"control_window", 0, 0.5, 8.3, -24.5, 0.0F, 15.0F}, {"vault", 0, 0.5, 2.7, -19.0, 180.0F, 5.0F}
        };
        for (int i = 0; i < eyes.length; i++) {
            Object[] eye = eyes[i];
            int t = i < 2 ? 40 + i * 110 : 160 + i * 25;
            server(t, p -> p.teleportTo(p.serverLevel(), 200 * (int)eye[1] + (double)eye[2], y + (double)eye[3] - 1.6, (double)eye[4], (float)eye[5], (float)eye[6]));
            shoot(i < 2 ? t + 90 : t + 22, "f_" + eye[0]);
        }
    }

    /** The three islands in the sky, the station in its sea, the vault, the trophies. */
    /** Inside a whole suit the key of the glasses opens their list; Elsewhere calls them all here, then sends them all home. STARK_GALLERY=suitlist. */
    private static void suitList() {
        String[] away = {"mark_7", "mark_17", "mark_5"};
        UUID[] ids = new UUID[away.length];
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SURVIVAL);
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            var data = com.starksolution.armory.ArmorySavedData.get(p.server);
            var worn = data.create(UUID.randomUUID(), p.getUUID(), TestSuits.suit("mark_42"));
            var items = TestSuits.items(TestSuits.suit("mark_42"));
            for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                ItemStack stack = items.get(com.starksolution.block.entity.SuitRack.index(slot));
                com.starksolution.armory.SuitIds.stamp(stack, worn.id());
                p.setItemSlot(slot, stack);
            }

            worn.setWorn(p.getUUID(), p.level().dimension(), p.blockPosition());
            for (int i = 0; i < away.length; i++) {
                var pos = p.blockPosition().offset(6 + i * 2, 0, 8);
                p.serverLevel().setBlock(pos, com.starksolution.registry.ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
                var hall = (com.starksolution.block.entity.HallOfArmorBlockEntity)p.serverLevel().getBlockEntity(pos);
                data.hallOwner(net.minecraft.core.GlobalPos.of(p.level().dimension(), pos), p.getUUID(), false);
                var record = data.create(UUID.randomUUID(), p.getUUID(), TestSuits.suit(away[i]));
                var pieces = TestSuits.items(TestSuits.suit(away[i]));
                for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                    ItemStack stack = pieces.get(com.starksolution.block.entity.SuitRack.index(slot));
                    com.starksolution.armory.SuitIds.stamp(stack, record.id());
                    hall.rack().set(slot, stack);
                }

                record.setHall(p.level().dimension(), pos, hall.rack().stacks());
                ids[i] = record.id();
                data.changed(record);
            }
        });
        // Out of their cases and standing where they are: Elsewhere.
        server(30, p -> com.starksolution.StarkSolution.LOGGER.info("SUITLIST follow {}", com.starksolution.assistant.AssistantOrders.give(p, com.starksolution.assistant.AssistantOrders.Order.FOLLOW, java.util.List.of(ids), null)));
        server(90, p -> com.starksolution.StarkSolution.LOGGER.info("SUITLIST stay {}", com.starksolution.assistant.AssistantOrders.give(p, com.starksolution.assistant.AssistantOrders.Order.STAY, java.util.List.of(ids), null)));
        server(100, p -> p.teleportTo(p.serverLevel(), p.getX() - 30.0, p.getY(), p.getZ(), 90.0F, 0.0F));
        view(102, CameraType.FIRST_PERSON, 0.0F);
        at(110, () -> com.starksolution.client.glasses.GlassesConsole.tap(MC.player));
        shoot(125, "suitlist_1_places");
        at(130, () -> {
            var menu = com.starksolution.client.glasses.GlassesConsole.menu();
            for (int i = 0; i < menu.size() && !(menu.group() != null && menu.group().place() != null && menu.group().place().kind() == com.starksolution.armory.SuitPlace.Kind.ELSEWHERE); i++) {
                menu.scroll(1);
            }

            com.starksolution.client.glasses.GlassesConsole.confirm();
            com.starksolution.client.glasses.GlassesConsole.scroll(menu.group().suits().size() - menu.at());
            com.starksolution.StarkSolution.LOGGER.info("SUITLIST marked {} everyone {} of {}", menu.marked(), menu.everyone().size(), menu.group().suits().size());
        });
        shoot(145, "suitlist_2_call_all");
        at(150, com.starksolution.client.glasses.GlassesConsole::confirm);
        server(330, p -> {
            for (UUID id : ids) {
                var record = com.starksolution.armory.ArmorySavedData.get(p.server).get(id);
                var shell = record.holder() == null ? null : p.serverLevel().getEntity(record.holder());
                com.starksolution.StarkSolution.LOGGER.info("SUITLIST called {} {} at {}", record.suitId(), record.state(), shell == null ? -1.0 : shell.distanceTo(p));
            }
        });
        view(332, CameraType.THIRD_PERSON_BACK, 10.0F);
        shoot(335, "suitlist_3_came");
        view(338, CameraType.FIRST_PERSON, 0.0F);
        at(340, () -> {
            var menu = com.starksolution.client.glasses.GlassesConsole.menu();
            menu.close();
            for (int i = 0; i < menu.size() && !(menu.group() != null && menu.group().place() != null && menu.group().place().kind() == com.starksolution.armory.SuitPlace.Kind.ELSEWHERE); i++) {
                menu.scroll(1);
            }

            com.starksolution.client.glasses.GlassesConsole.confirm();
            com.starksolution.client.glasses.GlassesConsole.scroll(menu.group().suits().size() + 1 - menu.at());
            com.starksolution.StarkSolution.LOGGER.info("SUITLIST marked {}", menu.marked());
        });
        shoot(355, "suitlist_4_home_all");
        at(360, com.starksolution.client.glasses.GlassesConsole::confirm);
        server(362, p -> {
            var data = com.starksolution.armory.ArmorySavedData.get(p.server);
            var records = java.util.Arrays.stream(ids).map(data::get).toList();
            com.starksolution.StarkSolution.LOGGER.info("SUITLIST homes {} {}", records.stream().map(r -> r.state() + " " + r.home()).toList(), com.starksolution.armory.HomePlaces.of(p, records));
        });
        shoot(364, "suitlist_4b_after");
        server(620, p -> {
            for (UUID id : ids) {
                var record = com.starksolution.armory.ArmorySavedData.get(p.server).get(id);
                com.starksolution.StarkSolution.LOGGER.info("SUITLIST home {} {}", record.suitId(), record.state());
            }
        });
        for (int t = 365; t <= 600; t += 40) {
            int tick = t;
            server(t, p -> java.util.Arrays.stream(ids).map(com.starksolution.armory.ArmorySavedData.get(p.server)::get).forEach(r -> {
                var shell = r.holder() == null ? null : p.serverLevel().getEntity(r.holder());
                com.starksolution.StarkSolution.LOGGER.info("SUITLIST at {} {} {} home {} shell {} {}", tick, r.suitId(), r.state(), r.home() == null ? null : r.home().pos(), shell == null ? null : shell.blockPosition(), shell instanceof com.starksolution.entity.SuitShellEntity s ? s.mode() : null);
            }));
        }

        at(625, () -> com.starksolution.client.glasses.GlassesConsole.tap(MC.player));
        shoot(640, "suitlist_5_closed");
    }

    /** House Party from an own carousel filled by hand, a suit on, all from the chat; every suit must stay one. STARK_GALLERY=partyhome. */
    private static void partyHome() {
        String[] legion = {"mark_19", "mark_24", "mark_35", "mark_36", "mark_39", "mark_41"};
        UUID[] ids = new UUID[legion.length];
        java.util.List<net.minecraft.core.BlockPos> seats = new java.util.ArrayList<>();
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SURVIVAL);
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            var data = com.starksolution.armory.ArmorySavedData.get(p.server);
            var origin = p.blockPosition().offset(-3, 0, 6);
            com.starksolution.carousel.CarouselAssembly.build(p.serverLevel(), new com.starksolution.carousel.CarouselShape(origin, 7, 7, 4, net.minecraft.core.Direction.NORTH), p.getUUID());
            var carousel = com.starksolution.carousel.CarouselAssembly.at(p.serverLevel(), origin.offset(3, 0, 3));
            seats.addAll(carousel.seatBlocks());
            for (int i = 0; i < legion.length; i++) {
                var pieces = TestSuits.items(TestSuits.suit(legion[i]));
                var record = data.create(UUID.randomUUID(), p.getUUID(), TestSuits.suit(legion[i]));
                for (ItemStack stack : pieces) {
                    com.starksolution.armory.SuitIds.stamp(stack, record.id());
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                    carousel.use(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                }

                ids[i] = record.id();
            }

            var worn = data.create(UUID.randomUUID(), p.getUUID(), TestSuits.suit("mark_47"));
            var items = TestSuits.items(TestSuits.suit("mark_47"));
            for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                ItemStack stack = items.get(com.starksolution.block.entity.SuitRack.index(slot));
                com.starksolution.armory.SuitIds.stamp(stack, worn.id());
                p.setItemSlot(slot, stack);
            }

            worn.setWorn(p.getUUID(), p.level().dimension(), p.blockPosition());
        });
        view(5, CameraType.THIRD_PERSON_BACK, 10.0F);
        java.util.function.Consumer<String> log = text -> com.starksolution.StarkSolution.LOGGER.info("PARTYHOME {}", text);
        java.util.function.BiConsumer<Integer, ServerPlayer> report = (tick, p) -> {
            var data = com.starksolution.armory.ArmorySavedData.get(p.server);
            StringBuilder text = new StringBuilder("at " + tick + " seats");
            for (var seat : seats) {
                var hall = p.serverLevel().getBlockEntity(seat) instanceof com.starksolution.block.entity.HallOfArmorBlockEntity h ? h : null;
                UUID in = hall == null ? null : com.starksolution.armory.SuitIds.any(hall.rack().stacks());
                text.append(' ').append(hall == null ? "X" : in == null ? "-" : data.get(in) == null ? "?" : data.get(in).suitId());
            }

            for (UUID id : ids) {
                var r = data.get(id);
                var shell = r.holder() == null ? null : p.serverLevel().getEntity(r.holder());
                long copies = data.depositOf(p.getUUID()).stream().filter(e -> id.equals(e.record())).count();
                text.append(" | ").append(r.suitId()).append(' ').append(r.state()).append(" home ").append(r.home() == null ? "none" : seats.indexOf(r.home().pos()))
                    .append(" shell ").append(shell instanceof com.starksolution.entity.SuitShellEntity s ? s.mode() : "-").append(" dep ").append(copies);
            }

            text.append(" | shells ").append(p.serverLevel().getEntitiesOfClass(com.starksolution.entity.SuitShellEntity.class, p.getBoundingBox().inflate(300.0)).size());
            log.accept(text.toString());
        };
        for (int t = 20; t <= 1400; t += 40) {
            int tick = t;
            server(t, p -> report.accept(tick, p));
        }

        at(40, () -> MC.player.connection.sendChat("jarvis house party"));
        shoot(80, "partyhome_1_out");
        // Far enough for the carousel and some of the Legion to be left in chunks that are not loaded, as in a flight in creative.
        int far = Integer.parseInt(System.getenv().getOrDefault("STARK_PARTY_FAR", "40"));
        server(150, p -> p.setGameMode(GameType.CREATIVE));
        server(200, p -> p.teleportTo(p.serverLevel(), p.getX() + far / 2.0, p.getY() + 20.0, p.getZ(), 0.0F, 0.0F));
        server(260, p -> p.teleportTo(p.serverLevel(), p.getX() + far / 2.0, p.getY(), p.getZ(), 0.0F, 0.0F));
        shoot(300, "partyhome_2_follow");
        at(400, () -> MC.player.connection.sendChat("jarvis send them all home"));
        shoot(420, "partyhome_3_home");
        server(600, p -> p.teleportTo(p.serverLevel(), p.getX() - far, p.getY() - 20.0, p.getZ(), 0.0F, 0.0F));
        shoot(1000, "partyhome_4_back");
    }

    /** The fire under a floating base, by day and at dusk, from below and from the side: with any pack it is fire, never a solid cone. STARK_GALLERY=engines. */
    private static void engines() {
        int up = 40;
        at(1, () -> MC.options.hideGui = true);
        server(5, p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.serverLevel().setDayTime(5000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            p.teleportTo(p.serverLevel(), 30.5, up - 32, 52.5, 150.0F, -28.0F);
            com.starksolution.acheron.base.BasePlan.fresh(11L, com.starksolution.acheron.base.BaseLook.PLAIN)
                .build(new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(0, up, 0), null, p.serverLevel().random, com.starksolution.acheron.base.BaseKind.PLATFORM), com.starksolution.acheron.base.BaseKind.PLATFORM, 0);
        });
        server(40, p -> {
            net.minecraft.core.BlockPos engine = net.minecraft.core.BlockPos.betweenClosedStream(-60, up - 30, -60, 60, up, 60)
                .filter(pos -> p.serverLevel().getBlockState(pos).is(com.starksolution.registry.ModBlocks.ACHERON_ENGINE.get()))
                .findFirst().map(net.minecraft.core.BlockPos::immutable).orElse(net.minecraft.core.BlockPos.ZERO);
            com.starksolution.StarkSolution.LOGGER.info("ENGINES first at {}", engine);
            p.teleportTo(p.serverLevel(), engine.getX() + 9.5, engine.getY() - 9.0, engine.getZ() + 9.5, 135.0F, -12.0F);
        });
        shoot(130, "engine_side");
        server(140, p -> p.teleportTo(p.serverLevel(), 30.5, up - 32, 52.5, 150.0F, -28.0F));
        shoot(170, "engine_below");
        server(180, p -> p.serverLevel().setDayTime(12600L));
        shoot(210, "engine_dusk");
    }

    private static void islands() {
        int up = 10;
        int deep = -48;
        at(1, () -> MC.options.hideGui = true);
        server(5, p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.serverLevel().setDayTime(3000L);
            p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            p.teleportTo(p.serverLevel(), 60.5, up + 14, 66.5, 145.0F, 14.0F);
            com.starksolution.acheron.base.BasePlan.fresh(11L, com.starksolution.acheron.base.BaseLook.PLAIN)
                .build(new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(0, up, 0), null, p.serverLevel().random, com.starksolution.acheron.base.BaseKind.PLATFORM), com.starksolution.acheron.base.BaseKind.PLATFORM, 0);
        });
        server(8, p -> {
            net.minecraft.core.BlockPos.betweenClosed(355, deep - 11, -45, 445, deep + 24, 65).forEach(pos -> p.serverLevel().setBlock(pos, (pos.getY() < deep - 1 ? net.minecraft.world.level.block.Blocks.SAND : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState(), 2 | 16));
            com.starksolution.acheron.base.BasePlan.fresh(12L, com.starksolution.acheron.base.BaseLook.SEA)
                .build(new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(400, deep, 0), null, p.serverLevel().random, com.starksolution.acheron.base.BaseKind.STATION), com.starksolution.acheron.base.BaseKind.STATION, 0);
            int i = 0;
            for (String boss : new String[]{"SMELTER", "CASTELLAN", "FLOCK", "AUDITOR"}) {
                var at = new net.minecraft.core.BlockPos(-3 + i++ * 2, up + 1, 1);
                p.serverLevel().setBlockAndUpdate(at, com.starksolution.registry.ModBlocks.trophy(com.starksolution.acheron.AcheronKind.valueOf(boss)).defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH));
            }
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 100000, 0, false, false));
        });
        Object[][] eyes = {
            {"above", 60.5, up + 14.0, 66.5, 145.0F, 14.0F}, {"below", 30.5, up - 32.0, 52.5, 150.0F, -28.0F}, {"deck", 0.5, up + 5.0, 18.5, 180.0F, 5.0F},
            {"cabin", 13.5, up + 15.0, -4.5, 180.0F, 5.0F}, {"tower", 13.5, up + 2.0, -5.5, 120.0F, -10.0F}, {"laboratory", -40.5, up + 3.0, 5.5, 115.0F, 20.0F},
            {"dock", 52.5, up + 6.0, 12.5, 150.0F, 15.0F}, {"trophies", 0.5, up + 1.6, 5.5, 180.0F, 12.0F}, {"vault", 4.5, up + 2.2, -11.0, 180.0F, 0.0F},
            {"gate", 401.5, deep + 3.0, 44.5, 175.0F, 0.0F}, {"station", 419.5, deep + 13.0, 32.5, 145.0F, 28.0F}, {"hall", 400.5, deep + 3.0, 11.5, 180.0F, -12.0F},
            {"flooded", 377.5, deep + 4.0, 7.5, 135.0F, 15.0F}, {"quarters", 422.5, deep + 2.6, 0.5, 270.0F, 0.0F}
        };
        for (int i = 0; i < eyes.length; i++) {
            Object[] eye = eyes[i];
            int t = i == 0 ? 20 : i < 9 ? 120 + i * 30 : 330 + i * 40;
            server(t, p -> p.teleportTo(p.serverLevel(), (double)eye[1], (double)eye[2], (double)eye[3], (float)eye[4], (float)eye[5]));
            shoot(i == 0 ? 130 : t + (i < 9 ? 24 : i == 9 ? 38 : 34), "i_" + eye[0]);
        }

        // The glasses: outlines through the wall, the state of the base, the weak point of whoever is looked at.
        server(900, p -> {
            p.removeAllEffects();
            p.setGameMode(GameType.CREATIVE);
            com.starksolution.gadget.Glasses.wear(p, new ItemStack(com.starksolution.gadget.Gadget.SCAN_GLASSES.item()));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), -0.5, up + 2.0, -1.5, 180.0F, 5.0F);
            com.starksolution.gadget.Glasses.toggle(p);
        });
        at(930, () -> {
            MC.options.hideGui = false;
            MC.level.entitiesForRendering().forEach(entity -> {
                if (entity instanceof com.starksolution.acheron.AcheronMob mob && mob.kind() == com.starksolution.acheron.AcheronKind.CAPTAIN) {
                    MC.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, entity.getEyePosition());
                }
            });
        });
        shoot(938, "i_glasses");
    }

    /** The floors of an outpost, cell by cell, read from what stands there: for the drawing of its plan. */
    private static void plan() {
        server(5, p -> {
            var level = p.serverLevel();
            var kind = com.starksolution.acheron.base.BaseKind.OUTPOST;
            var center = new net.minecraft.core.BlockPos(0, -48, 0);
            var b = new com.starksolution.acheron.base.BaseBuilder(level, center, null, level.random, kind);
            com.starksolution.acheron.base.BasePlan.fresh(5L, com.starksolution.acheron.base.BaseLook.PLAIN).build(b, kind, 0);
            int east = b.marks().get("GUARDROOM").getX() > center.getX() ? 1 : -1;
            StringBuilder out = new StringBuilder();
            b.marks().forEach((name, at) -> out.append("mark ").append(name).append(' ').append((at.getX() - center.getX()) * east).append(' ').append(at.getY() - center.getY()).append(' ').append(at.getZ() - center.getZ()).append('\n'));
            for (int y : new int[]{-5, 1, 6, 12}) {
                for (int z = -27; z <= 27; z++) {
                    out.append("row ").append(y).append(' ').append(z).append(' ');
                    for (int x = -27; x <= 27; x++) {
                        var pos = center.offset(x * east, y, z);
                        out.append(cell(level, pos));
                    }

                    out.append('\n');
                }
            }

            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of("plan.txt"), out);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
        shoot(30, "plan");
    }

    /** The other three bases for tools/DrawFloors.java: every cell of the floors that matter, and the names of the rooms. */
    private static void plans() {
        server(5, p -> {
            var level = p.serverLevel();
            Object[][] all = {
                {com.starksolution.acheron.base.BaseKind.FACTORY, new int[]{1, 6}, -40, -31, 40, 48}, {com.starksolution.acheron.base.BaseKind.PLATFORM, new int[]{1, 14}, -61, -24, 61, 24},
                {com.starksolution.acheron.base.BaseKind.STATION, new int[]{1}, -40, -21, 40, 43}
            };
            for (int i = 0; i < all.length; i++) {
                var kind = (com.starksolution.acheron.base.BaseKind)all[i][0];
                var center = new net.minecraft.core.BlockPos(300 * i, -20, 0);
                var b = new com.starksolution.acheron.base.BaseBuilder(level, center, null, level.random, kind);
                if (i == 2) {
                    net.minecraft.core.BlockPos.betweenClosed(center.offset(-42, -2, -23), center.offset(42, 20, 45)).forEach(pos -> level.setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2 | 16));
                }

                com.starksolution.acheron.base.BasePlan.fresh(12L, i == 2 ? com.starksolution.acheron.base.BaseLook.SEA : com.starksolution.acheron.base.BaseLook.PLAIN).build(b, kind, 36);
                String east = i == 0 ? "ASSEMBLY" : i == 1 ? "LABORATORY" : "PUMPS";
                int turn = b.marks().containsKey(east) && b.marks().get(east).getX() > center.getX() ? -1 : 1;
                StringBuilder out = new StringBuilder("size " + all[i][2] + " " + all[i][3] + " " + all[i][4] + " " + all[i][5] + "\n");
                b.marks().forEach((name, at) -> out.append("mark ").append(name).append(' ').append((at.getX() - center.getX()) * turn).append(' ').append(at.getY() - center.getY()).append(' ').append(at.getZ() - center.getZ()).append('\n'));
                for (int y : (int[])all[i][1]) {
                    for (int z = (int)all[i][3]; z <= (int)all[i][5]; z++) {
                        out.append("row ").append(y).append(' ').append(z).append(' ');
                        for (int x = (int)all[i][2]; x <= (int)all[i][4]; x++) {
                            var pos = center.offset(x * turn, y, z);
                            var state = level.getBlockState(pos);
                            char c = cell(level, pos);
                            out.append(state.getBlock() instanceof com.starksolution.block.AcheronVaultDoorBlock ? 'V' : state.getBlock() instanceof com.starksolution.block.AcheronMembraneBlock ? 'M' : "f# ".indexOf(c) < 0 && c != '.' ? c : c != '#' && c != 'f' && !level.getFluidState(pos).isEmpty() ? 'w' : c == ' ' && !level.canSeeSky(pos) ? '.' : c);
                        }

                        out.append('\n');
                    }
                }

                try {
                    java.nio.file.Files.writeString(java.nio.file.Path.of("plan_" + kind.id() + ".txt"), out);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }
        });
        shoot(30, "plan");
    }

    private static char cell(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        var feet = level.getBlockState(pos);
        var head = level.getBlockState(pos.above());
        var lintel = level.getBlockState(pos.above(2));
        var glass = com.starksolution.registry.ModBlocks.ACHERON_GLASS.get();
        if (feet.is(com.starksolution.registry.ModBlocks.ACHERON_DOOR.get())) {
            return 'D';
        }

        if (feet.is(com.starksolution.registry.ModBlocks.ACHERON_LASER.get())) {
            return 'L';
        }

        if (feet.is(com.starksolution.registry.ModBlocks.ACHERON_CONSOLE.get())) {
            return 'K';
        }

        if (feet.is(net.minecraft.world.level.block.Blocks.IRON_BARS)) {
            return 'I';
        }

        if (feet.getBlock() instanceof net.minecraft.world.level.block.ChestBlock) {
            return 'C';
        }

        if (feet.getBlock() instanceof net.minecraft.world.level.block.BedBlock) {
            return 'B';
        }

        boolean full = feet.isCollisionShapeFullBlock(level, pos);
        if (full && !head.getCollisionShape(level, pos.above()).isEmpty()) {
            return head.is(glass) || lintel.is(glass) ? 'G' : '#';
        }

        if (!feet.getCollisionShape(level, pos).isEmpty()) {
            return 'f';
        }

        return level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty() ? ' ' : '.';
    }

    /** Outposts where the world itself put them. */
    private static void land(boolean outpost) {
        at(1, () -> MC.options.hideGui = true);
        for (int i = 0; i < 2; i++) {
            int n = i + 1;
            net.minecraft.core.BlockPos[] found = new net.minecraft.core.BlockPos[1];
            server(5 + i * 400, p -> {
                p.setGameMode(GameType.SPECTATOR);
                p.serverLevel().setDayTime(3000L);
                var registry = p.serverLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, com.starksolution.StarkSolution.id(outpost ? "acheron_outpost" : "acheron_factory"));
                var from = new net.minecraft.core.BlockPos(new int[]{0, 6000, -6000}[n], 64, new int[]{0, 3000, 5000}[n]);
                var hit = p.serverLevel().getChunkSource().getGenerator().findNearestMapStructure(p.serverLevel(), net.minecraft.core.HolderSet.direct(registry.getHolderOrThrow(key)), from, 100, false);
                var start = p.serverLevel().getChunk(hit.getFirst()).getStartForStructure(registry.getOrThrow(key));
                var box = start.getBoundingBox();
                found[0] = outpost ? new net.minecraft.core.BlockPos(box.minX() + 25, box.minY() + 8, box.minZ() + 25) : new net.minecraft.core.BlockPos(box.minX() + 40, box.maxY() - 27, box.minZ() + 60);
                com.mojang.logging.LogUtils.getLogger().info("LAND {} at {} in {}", n, found[0], p.serverLevel().getBiome(found[0]).unwrapKey());
                p.teleportTo(p.serverLevel(), found[0].getX() + 44.5, found[0].getY() + 30, found[0].getZ() + 56.5, 142.0F, 27.0F);
            });
            server(370 + i * 400, p -> {
                // What really stands there, whatever the picture had time to draw.
                int solid = 0;
                int hanging = 0;
                for (int x = -25; x <= 25; x++) {
                    for (int z = -25; z <= 25; z++) {
                        var foot = found[0].offset(x, 0, z);
                        solid += p.serverLevel().getBlockState(foot).isAir() ? 0 : 1;
                        if (!p.serverLevel().getBlockState(foot).isAir() && p.serverLevel().getBlockState(foot.below(3)).isAir()) {
                            hanging++;
                            int deep = 3;
                            while (deep < 40 && p.serverLevel().getBlockState(foot.below(deep)).isAir()) {
                                deep++;
                            }

                            if (hanging % 8 == 1) {
                                com.mojang.logging.LogUtils.getLogger().info("LAND {} hangs at {} {} {}, ground {} below, 1 below {}", n, x, z, p.serverLevel().getBlockState(foot), deep, p.serverLevel().getBlockState(foot.below()));
                            }
                        }
                    }
                }

                com.mojang.logging.LogUtils.getLogger().info("LAND {} camera {} mode {} riding {}", n, p.position().subtract(found[0].getX(), found[0].getY(), found[0].getZ()), p.gameMode.getGameModeForPlayer(), p.getCamera());
                p.teleportTo(p.serverLevel(), found[0].getX() + 44.5, found[0].getY() + 30, found[0].getZ() + 56.5, 142.0F, 27.0F);
                com.mojang.logging.LogUtils.getLogger().info("LAND {} solid {} hanging {} chunks drawn {}", n, solid, hanging, MC.levelRenderer.countRenderedChunks());
            });
            shoot(395 + i * 400, "land_" + n);
        }
    }

    /** The four looks of the outpost from above, then one from the inside. */
    private static void outposts() {
        var looks = com.starksolution.acheron.base.BaseLook.values();
        int y = -52;
        at(1, () -> MC.options.hideGui = true);
        for (int i = 0; i < looks.length; i++) {
            int now = i;
            int x = 200 * i;
            int t = 5 + i * 80;
            server(t, p -> {
                p.setGameMode(GameType.SPECTATOR);
                p.serverLevel().setDayTime(3000L);
                p.teleportTo(p.serverLevel(), x + 34.5, y + 26, 45.5, 143.0F, 32.0F);
            });
            server(t + 12, p -> com.starksolution.acheron.base.BasePlan.fresh(now * 991L + 5L, looks[now]).build(
                new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(x, y, 0), null, p.serverLevel().random, com.starksolution.acheron.base.BaseKind.OUTPOST), com.starksolution.acheron.base.BaseKind.OUTPOST, 0));
            shoot(t + 75, "outpost_" + looks[now].name().toLowerCase(java.util.Locale.ROOT));
        }

        server(326, p -> {
            for (var pattern : com.starksolution.acheron.base.WallPattern.values()) {
                int n = pattern.ordinal();
                var b = new com.starksolution.acheron.base.BaseBuilder(p.serverLevel(), new net.minecraft.core.BlockPos(n % 3 * 27, -60 + n / 3 * 12, 700), null, p.serverLevel().random, com.starksolution.acheron.base.BaseKind.OUTPOST);
                var palette = com.starksolution.acheron.base.BasePalette.of(looks[n % 4]);
                b.dress(palette);
                pattern.raise(b, palette, 0, 0, 24, 0, 0, 9, net.minecraft.core.Direction.SOUTH, true, true);
            }

            p.teleportTo(p.serverLevel(), 44.0, -48.0, 733.0, 170.0F, 6.0F);
        });
        shoot(372, "walls");
        Object[][] inside = {
            {"gate", 0.5, 1.0, 40.5, 180.0F, 0.0F}, {"yard", 0.5, 2.5, 19.5, 180.0F, 5.0F}, {"hall", 0.5, 2.0, -8.0, 180.0F, -5.0F}, {"cells", 6.5, -4.0, -11.5, 90.0F, 5.0F},
            {"room", -5.5, 2.0, -15.5, 90.0F, 15.0F}, {"hangar", 2.5, 2.0, 3.5, 90.0F, 0.0F}, {"pad", 2.5, 4.0, 10.5, 235.0F, 15.0F}, {"walk", -20.5, 6.5, 12.5, 180.0F, 5.0F}
        };
        for (int i = 0; i < inside.length; i++) {
            Object[] eye = inside[i];
            int t = 380 + i * 14;
            server(t, p -> p.teleportTo(p.serverLevel(), (double)eye[1], y + (double)eye[2] - 0.6, (double)eye[3], (float)eye[4], (float)eye[5]));
            shoot(t + 12, "in_" + eye[0]);
        }
    }

    /** Rings under whoever stands over the water, a trail behind whoever flies low over it. */
    private static void wash() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(3000L);
            net.minecraft.core.BlockPos.betweenClosed(-14, -61, 290, 14, -61, 640).forEach(pos -> p.serverLevel().setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2));
            p.teleportTo(p.serverLevel(), 0.5, -58.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        view(12, CameraType.THIRD_PERSON_BACK, 32.0F);
        shoot(60, "wash_hover");
        view(61, CameraType.FIRST_PERSON, 55.0F);
        shoot(75, "wash_hover_inside");
        view(76, CameraType.THIRD_PERSON_FRONT, 0.0F);
        hold(77, MC.options.keyUp, true);
        at(100, () -> MC.player.setXRot(0.0F));
        shoot(110, "wash_fly");
        hold(111, MC.options.keySprint, true);
        view(112, CameraType.THIRD_PERSON_BACK, 0.0F);
        for (int t = 180; t <= 200; t += 10) {
            int now = t;
            at(t, () -> com.mojang.logging.LogUtils.getLogger().info("WASH {} speed {} over {} particles {}", now, String.format(java.util.Locale.ROOT, "%.2f", MC.player.position().distanceTo(new net.minecraft.world.phys.Vec3(MC.player.xo, MC.player.yo, MC.player.zo))), com.starksolution.flight.Wash.water(MC.level, MC.player), MC.particleEngine.countParticles()));
        }

        shoot(181, "wash_boost");
        at(182, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shoot(190, "wash_boost_front");
        // From the shore, while it goes by.
        at(200, () -> {
            var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(MC.level);
            stand.moveTo(17.0, -58.5, MC.player.getZ() + 48.0, 65.0F, 0.0F);
            stand.setYHeadRot(65.0F);
            stand.yHeadRotO = 65.0F;
            stand.setInvisible(true);
            stand.setNoGravity(true);
            MC.level.putNonPlayerEntity(987654, stand);
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            MC.setCameraEntity(stand);
        });
        for (int t = 210; t <= 218; t += 2) {
            shoot(t, "wash_shore_" + t);
        }
    }

    private static void says(String what, boolean right) {
        com.mojang.logging.LogUtils.getLogger().info("GLASSES KEYS {}: {}", right ? "ok" : "WRONG", what);
    }

    private static boolean middle(int modifiers) {
        return net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.client.event.InputEvent.MouseButton.Pre(2, 1, modifiers));
    }

    /** CTRL and the wheel pressed open the marked line; one key hides what they say of a block, and only that. */
    private static void glassesKeys() {
        var look = com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(73);
        java.util.function.Supplier<java.util.List<net.minecraft.network.chat.Component>> note = () -> com.starksolution.client.hud.ClientGadgets.describe(MC, MC.player, 1.0F);
        server(1, p -> {
            strip(p);
            var data = com.starksolution.armory.ArmorySavedData.get(p.server);
            for (String id : new String[]{"mark_7", "mark_42"}) {
                var suit = TestSuits.suit(id);
                var record = data.create(UUID.randomUUID(), p.getUUID(), suit);
                record.setHall(p.level().dimension(), new net.minecraft.core.BlockPos(0, -60, 260), TestSuits.items(suit));
                data.changed(record);
            }

            com.starksolution.gadget.Glasses.wear(p, new ItemStack(com.starksolution.gadget.Gadget.SCAN_GLASSES.item()));
        });
        view(4, CameraType.FIRST_PERSON, 60.0F);
        at(10, () -> says("with the glasses off the button is the game's", !middle(2)));
        server(11, com.starksolution.gadget.Glasses::toggle);
        at(40, () -> {
            says("starts among the places", com.starksolution.client.glasses.GlassesConsole.menu().level() == com.starksolution.gadget.SuitMenu.Level.PLACES);
            says("without CTRL the button is the game's", !middle(0));
            says("without CTRL nothing opens", com.starksolution.client.glasses.GlassesConsole.menu().level() == com.starksolution.gadget.SuitMenu.Level.PLACES);
            says("with CTRL it is taken", middle(2));
            says("with CTRL it opens the place", com.starksolution.client.glasses.GlassesConsole.menu().level() == com.starksolution.gadget.SuitMenu.Level.SUITS);
            says("the block is described", !note.get().isEmpty());
        });
        shoot(50, "glasses_note_on");
        at(52, () -> net.minecraft.client.KeyMapping.click(look));
        at(56, () -> says("the key hides the block", note.get().isEmpty()));
        shoot(60, "glasses_note_off");
        server(62, p -> {
            var cow = net.minecraft.world.entity.EntityType.COW.create(p.serverLevel());
            cow.setNoAi(true);
            cow.setPos(p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, p.getYRot()).scale(3.0)));
            p.serverLevel().addFreshEntity(cow);
        });
        view(63, CameraType.FIRST_PERSON, 15.0F);
        at(80, () -> says("a creature is still described", !note.get().isEmpty()));
        view(81, CameraType.FIRST_PERSON, 85.0F);
        at(84, () -> net.minecraft.client.KeyMapping.click(look));
        at(88, () -> says("the key shows it again", !note.get().isEmpty()));
        // The same key, with a visor on, is for the frames around the enemies; the missiles still find them.
        server(90, p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true);
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            var zombie = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
            zombie.setNoAi(true);
            zombie.setPos(p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, p.getYRot()).scale(6.0)));
            p.serverLevel().addFreshEntity(zombie);
        });
        view(91, CameraType.FIRST_PERSON, 5.0F);
        at(120, () -> says("the visor frames the enemy", com.starksolution.client.hud.TargetTracker.shown().stream().anyMatch(e -> e.getType() == net.minecraft.world.entity.EntityType.HUSK)));
        shoot(122, "radar_on");
        at(124, () -> net.minecraft.client.KeyMapping.click(look));
        at(128, () -> {
            says("the key takes the frames away", com.starksolution.client.hud.TargetTracker.shown().isEmpty());
            says("the missiles still have their target", com.starksolution.client.hud.TargetTracker.targets().stream().anyMatch(e -> e.getType() == net.minecraft.world.entity.EntityType.HUSK));
            says("no outline either", com.starksolution.client.hud.TargetTracker.targets().stream().noneMatch(com.starksolution.client.ability.SuitSenses::highlighted));
            says("the block of the glasses is another matter", com.starksolution.config.ClientConfig.BLOCK_NOTE.get());
        });
        shoot(130, "radar_off");
        at(132, () -> net.minecraft.client.KeyMapping.click(look));
        at(136, () -> says("the key puts the frames back", com.starksolution.client.hud.TargetTracker.shown().stream().anyMatch(e -> e.getType() == net.minecraft.world.entity.EntityType.HUSK)));
    }

    /** A visor knows of a base what the glasses know, and the key of the radar hides whoever is behind the walls. Then the beam, on foot and in the air. */
    private static void visorBase() {
        var look = com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(73);
        java.util.function.Supplier<java.util.List<com.starksolution.acheron.AcheronMob>> troops = () -> MC.level.getEntitiesOfClass(com.starksolution.acheron.AcheronMob.class, MC.player.getBoundingBox().inflate(40.0));
        server(1, p -> {
            strip(p);
            p.server.setDifficulty(Difficulty.NORMAL, true);
            p.serverLevel().setDayTime(6000L);
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            var ahead = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, p.getYRot());
            var side = ahead.yRot((float)Math.PI / 2.0F);
            for (int i = -4; i <= 4; i++) {
                for (int h = 0; h < 4; h++) {
                    p.serverLevel().setBlockAndUpdate(net.minecraft.core.BlockPos.containing(p.position().add(ahead.scale(8.0)).add(side.scale(i)).add(0.0, h, 0.0)), net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }

            for (int i = -1; i <= 1; i++) {
                var troop = com.starksolution.registry.ModEntities.ACHERON_SOLDIER.get().create(p.serverLevel());
                troop.setNoAi(true);
                troop.setPos(p.position().add(ahead.scale(11.0)).add(side.scale(i * 2.0)));
                p.serverLevel().addFreshEntity(troop);
            }
        });
        view(4, CameraType.FIRST_PERSON, 0.0F);
        at(40, () -> {
            says("there are troops behind the wall", troops.get().size() == 3);
            says("the visor sees them through the wall", troops.get().stream().allMatch(com.starksolution.client.hud.TroopMarks::marked));
            says("their outline shows", troops.get().stream().allMatch(com.starksolution.client.ability.SuitSenses::highlighted));
        });
        shoot(42, "visor_base_on");
        at(44, () -> net.minecraft.client.KeyMapping.click(look));
        at(48, () -> says("the key of the radar hides them", troops.get().stream().noneMatch(com.starksolution.client.hud.TroopMarks::marked)));
        shoot(50, "visor_base_off");
        at(52, () -> net.minecraft.client.KeyMapping.click(look));
        view(54, CameraType.THIRD_PERSON_BACK, 0.0F);
        at(58, () -> says("from outside nothing shows", troops.get().stream().noneMatch(com.starksolution.client.hud.TroopMarks::marked)));
        view(60, CameraType.FIRST_PERSON, 0.0F);
        server(61, p -> {
            var troop = com.starksolution.registry.ModEntities.ACHERON_SOLDIER.get().create(p.serverLevel());
            troop.setNoAi(true);
            troop.setPos(p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, p.getYRot()).scale(4.0)));
            p.serverLevel().addFreshEntity(troop);
        });
        at(74, () -> says("the visor tells where to strike", com.starksolution.client.hud.TargetTracker.shown().stream().anyMatch(e -> com.starksolution.client.hud.TargetTracker.weakness(e) != null)));
        shoot(75, "visor_base_weak");
        at(80, () -> com.starksolution.client.input.SuitKeys.UNIBEAM.setDown(true));
        at(130, () -> com.starksolution.client.input.SuitKeys.UNIBEAM.setDown(false));
        shoot(136, "beam_ground_first");
        view(230, CameraType.THIRD_PERSON_BACK, 0.0F);
        at(320, () -> com.starksolution.client.input.SuitKeys.UNIBEAM.setDown(true));
        at(370, () -> com.starksolution.client.input.SuitKeys.UNIBEAM.setDown(false));
        shoot(376, "beam_ground_third");
    }

    private static void assistant() {
        net.minecraft.core.BlockPos main = new net.minecraft.core.BlockPos(0, -60, 0);
        String[] suits = {"mark_7", "mark_42", "war_machine_mk1", "mark_50", "mark_17", "mark_5", "mark_3", "mark_85", "mark_1"};
        UUID[] ids = new UUID[suits.length];
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            com.starksolution.registry.ModBlocks.HOLO_TABLE.get().build(level, main, net.minecraft.core.Direction.SOUTH);
            for (int i = 0; i < 3; i++) {
                level.setBlockAndUpdate(new net.minecraft.core.BlockPos(-6 - i, -60, -4), com.starksolution.registry.ModBlocks.ARC_REACTOR.get().defaultBlockState());
            }

            level.setBlockAndUpdate(new net.minecraft.core.BlockPos(7, -60, -5), com.starksolution.registry.ModBlocks.ARC_REACTOR.get().defaultBlockState());
            for (int i = 0; i < 12; i++) {
                for (int h = 0; h < 6 - i / 2; h++) {
                    level.setBlockAndUpdate(new net.minecraft.core.BlockPos(-20 + i, -60 + h, -18 + i % 5), net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                    level.setBlockAndUpdate(new net.minecraft.core.BlockPos(12 + i % 6, -60 + h, -14 + i), net.minecraft.world.level.block.Blocks.RED_TERRACOTTA.defaultBlockState());
                }
            }

            com.starksolution.armory.ArmorySavedData data = com.starksolution.armory.ArmorySavedData.get(p.server);
            for (int i = 0; i < suits.length; i++) {
                var suit = TestSuits.suit(suits[i]);
                ids[i] = UUID.randomUUID();
                var record = data.create(ids[i], p.getUUID(), suit);
                var items = TestSuits.items(suit);
                com.starksolution.energy.SuitEnergy.set(items.get(1), com.starksolution.energy.SuitEnergy.capacity(items.get(1)) * (i + 1) / 9);
                record.setHall(level.dimension(), new net.minecraft.core.BlockPos(-24 + i * 6, -60, 12 - i * 4), items);
                if (i == 6) {
                    record.setDestroyed(level.dimension(), record.pos(), java.util.List.of());
                } else if (i == 4) {
                    record.setLoose(level.dimension(), record.pos());
                    record.lend(p.getUUID());
                }

                data.changed(record);
            }
        });
        at(3, () -> {
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        });
        server(10, p -> p.teleportTo(p.serverLevel(), 1.9, -59.9, 4.0, 164.0F, 10.0F));
        shoot(60, "assistant_table_suits");
        for (int page = 1; page < 3; page++) {
            int shown = page;
            server(40 + page * 25, p -> ((com.starksolution.block.entity.HoloTableBlockEntity)p.serverLevel().getBlockEntity(main)).show(shown));
            shoot(62 + page * 25, "assistant_table_" + new String[]{"", "map", "energy"}[page]);
        }

        server(140, p -> ((com.starksolution.block.entity.HoloTableBlockEntity)p.serverLevel().getBlockEntity(main)).show(0));
        for (int page = 0; page < 5; page++) {
            int shown = page;
            at(150 + page * 12, () -> {
                var screen = new com.starksolution.client.screen.AssistantScreen(shown == 4 ? null : main);
                MC.setScreen(screen);
                if (shown < 4) {
                    screen.turnTo(shown);
                }

                screen.choose(ids[2]);
                screen.choose(ids[shown == 4 ? 3 : 0]);
                shot = "assistant_screen_" + shown;
            });
        }

        server(215, p -> {
            ServerLevel level = p.serverLevel();
            var shell = com.starksolution.entity.SuitShellEntity.create(level, TestSuits.suit("mark_7"), TestSuits.items(TestSuits.suit("mark_7")), new Vec3(4.5, -60.0, 1.0), 0.0F, null, p.getUUID());
            level.addFreshEntity(shell);
            shell.selfDestruct(0);
        });
        shoot(262, "assistant_countdown");
        shoot(278, "assistant_boom");
    }

    private static com.starksolution.block.entity.CarouselBlockEntity carousel(ServerLevel level, int x, int wide, int deep, int height) {
        var shape = new com.starksolution.carousel.CarouselShape(new net.minecraft.core.BlockPos(x, -60, -deep), wide, deep, height, net.minecraft.core.Direction.SOUTH);
        com.starksolution.carousel.CarouselAssembly.build(level, shape, null);
        var made = com.starksolution.carousel.CarouselAssembly.at(level, shape.origin());
        String[] suits = {"mark_3", "mark_42", "war_machine_mk1", "mark_25", "mark_17", "mark_5", "mark_7", "iron_patriot"};
        for (int i = 0; i < made.seats(); i++) {
            fill(level, made.seatPos(i), TestSuits.suit(suits[i % suits.length]));
        }

        return made;
    }

    private static void turn(int tick, int x, int deep, int by) {
        server(tick, p -> com.starksolution.carousel.CarouselAssembly.at(p.serverLevel(), new net.minecraft.core.BlockPos(x, -60, -deep)).turn(by));
    }

    /** Loose blocks, then one of each kind: a row, a round one, a track, two floors with the lift, two floors of a row. */
    private static void carousel() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            carousel(level, -10, 3, 1, 3);
            carousel(level, -5, 3, 3, 3);
            carousel(level, 0, 7, 7, 4);
            carousel(level, 10, 9, 4, 3);
            carousel(level, 22, 5, 5, 6);
            carousel(level, 30, 5, 2, 6);
            for (int i = 0; i < 12; i++) {
                level.setBlockAndUpdate(new net.minecraft.core.BlockPos(-16 + i % 4, -60, -3 + i / 4), com.starksolution.registry.ModBlocks.CAROUSEL_MODULE.get().defaultBlockState());
            }

            for (int i = 0; i < 3; i++) {
                level.setBlockAndUpdate(new net.minecraft.core.BlockPos(-16 + (i & 1) * 3, i == 2 ? -58 : -59, -1), com.starksolution.registry.ModBlocks.CAROUSEL_POST.get().defaultBlockState()
                    .setValue(com.starksolution.block.CarouselPostBlock.FOOT, i < 2));
            }
        });
        at(3, () -> {
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        });
        at(20, () -> com.starksolution.suit.ModSuits.all().stream().filter(suit -> !suit.mech()).forEach(suit -> {
            var fit = com.starksolution.client.render.block.SuitFit.of(suit, com.starksolution.client.render.block.SuitFit.Room.OPEN);
            var shown = fit.shown();
            boolean fits = java.util.Arrays.stream(com.starksolution.carousel.CarouselPlan.SUITS).anyMatch(room -> shown.x / 16.0F <= room[0] && shown.z / 16.0F <= room[1]);
            if (fit.scale() != 0.9375F || !fits || shown.y / 16.0F > com.starksolution.carousel.CarouselPlan.TALL) {
                com.starksolution.StarkSolution.LOGGER.warn("CAROUSEL too large: {} {} {}", suit.id(), fit.scale(), shown);
            }
        }));
        server(10, p -> p.teleportTo(p.serverLevel(), -8.0, -59.0, 5.5, 180.0F, 8.0F));
        shoot(40, "carousel_small");
        server(41, p -> p.teleportTo(p.serverLevel(), 3.5, -59.0, 6.0, 180.0F, 6.0F));
        turn(52, 0, 7, 1);
        shoot(62, "carousel_round");
        server(63, p -> p.teleportTo(p.serverLevel(), 17.5, -56.0, 4.5, 155.0F, 30.0F));
        turn(74, 10, 4, 1);
        shoot(90, "carousel_track");
        server(91, p -> p.teleportTo(p.serverLevel(), 28.5, -57.0, -10.5, 40.0F, 10.0F));
        turn(102, 22, 5, 1);
        shoot(122, "carousel_lift");
        server(123, p -> p.teleportTo(p.serverLevel(), 29.0, -57.6, 7.0, 180.0F, 8.0F));
        turn(150, 30, 2, 1);
        shoot(158, "carousel_floors");
        shoot(180, "carousel_floors_up");
        server(182, p -> p.teleportTo(p.serverLevel(), 24.5, -57.0, -9.5, 0.0F, 10.0F));
        turn(200, 22, 5, 1);
        shoot(216, "carousel_shaft");
        at(222, () -> {
            com.starksolution.client.screen.CarouselScreen.open(new net.minecraft.core.BlockPos(22, -60, -5));
            shot = "carousel_screen";
        });
    }

    /** The menu of the glasses: places, suits, actions, a suit taken off the list and put back. STARK_GALLERY=menu. */
    private static void menu() {
        String[] names = {"mark_7", "mark_17", "mark_24", "mark_42", "mark_35", "mark_22"};
        server(1, p -> {
            strip(p);
            ServerLevel level = p.serverLevel();
            StarkPlayerData.get(p).orElseThrow().setImplant(true);
            com.starksolution.gadget.Glasses.wear(p, new ItemStack(com.starksolution.gadget.Gadget.SCAN_GLASSES.item()));
            com.starksolution.gadget.Glasses.toggle(p);
            int[] next = {0};
            int[][] carousels = {{7, 7, 6}, {3, 3, 3}, {5, 5, 3}};
            for (int i = 0; i < carousels.length; i++) {
                var shape = new com.starksolution.carousel.CarouselShape(new net.minecraft.core.BlockPos(-20 + 12 * i, -60, -20), carousels[i][0], carousels[i][1], carousels[i][2], net.minecraft.core.Direction.SOUTH);
                com.starksolution.carousel.CarouselAssembly.build(level, shape, p.getUUID());
                if (i != 1) {
                    com.starksolution.carousel.CarouselAssembly.at(level, shape.origin()).rename(level, i == 0 ? "Garage" : "Base sul mare di sotto");
                }

                shape.seatBlocks().forEach(seat -> SuitPlaceTests.put(level, seat, p.getUUID(), names[next[0]++ % names.length]));
            }

            SuitPlaceTests.inCase(level, new net.minecraft.core.BlockPos(0, -60, 8), p.getUUID(), "mark_3");
            SuitPlaceTests.inCase(level, new net.minecraft.core.BlockPos(2, -60, 8), p.getUUID(), "mark_4");
        });
        at(20, () -> {
            if (com.starksolution.client.armory.ClientArmory.suits().isEmpty()) {
                // The server is behind: once more at the next tick.
                clock--;
                return;
            }
        });
        server(22, p -> {
            p.getInventory().clearContent();
            p.teleportTo(p.serverLevel(), -9.0, -60.0, -9.0, 139.0F, -4.0F);
        });
        at(29, () -> MC.gui.getChat().clearMessages(true));
        at(41, () -> MC.gui.getChat().clearMessages(true));
        at(51, () -> MC.gui.getChat().clearMessages(true));
        shoot(30, "menu_places");
        at(32, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(33, () -> com.starksolution.client.glasses.GlassesConsole.scroll(1));
        shoot(42, "menu_suits");
        at(44, com.starksolution.client.glasses.GlassesConsole::confirm);
        shoot(52, "menu_actions");
        // Before the last one: off the list.
        at(54, () -> com.starksolution.client.glasses.GlassesConsole.scroll(-2));
        at(55, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(75, () -> com.starksolution.client.glasses.GlassesConsole.menu().close());
        at(76, () -> com.starksolution.client.glasses.GlassesConsole.scroll(-2));
        shoot(84, "menu_hidden");
        at(86, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(87, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(88, () -> com.starksolution.client.glasses.GlassesConsole.scroll(-2));
        shoot(96, "menu_show");
        at(97, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(115, () -> com.starksolution.client.glasses.GlassesConsole.menu().close());
        at(116, () -> com.starksolution.client.glasses.GlassesConsole.scroll(com.starksolution.client.glasses.GlassesConsole.menu().size() - 1 - com.starksolution.client.glasses.GlassesConsole.menu().at()));
        at(117, com.starksolution.client.glasses.GlassesConsole::confirm);
        shoot(126, "menu_party");
        at(127, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(130, () -> com.starksolution.client.glasses.GlassesConsole.scroll(1));
        at(131, com.starksolution.client.glasses.GlassesConsole::confirm);
        at(132, () -> {
            com.starksolution.StarkSolution.LOGGER.info("MENU calls {}", com.starksolution.client.glasses.GlassesConsole.selected().suitId());
            com.starksolution.client.glasses.GlassesConsole.confirm();
            com.starksolution.client.glasses.GlassesConsole.confirm();
        });
        server(142, p -> p.teleportTo(p.serverLevel(), -8.0, -60.0, -16.0, 90.0F, 0.0F));
        at(150, () -> com.starksolution.client.screen.CarouselScreen.open(new net.minecraft.core.BlockPos(-8, -60, -20)));
        shoot(156, "menu_unnamed");
        at(162, () -> {
            MC.screen.mouseClicked(MC.screen.width / 2.0 - 100.0, MC.screen.height / 2.0 - 79.0, 0);
            "Torre".chars().forEach(letter -> MC.screen.charTyped((char)letter, 0));
        });
        shoot(166, "menu_naming");
        at(172, () -> MC.setScreen(null));
        at(185, () -> com.starksolution.StarkSolution.LOGGER.info("NAMES {}", com.starksolution.client.armory.ClientArmory.suits().stream().map(entry -> entry.place().name().getString()).distinct().toList()));
        // Back, with a question: the second line of the answers is a place that is not its own.
        UUID[] sent = new UUID[1];
        server(188, p -> {
            sent[0] = com.starksolution.armory.ArmorySavedData.get(p.server).owned(p.getUUID()).stream().filter(suit -> suit.state() == com.starksolution.armory.ArmoryState.HALL).findFirst().orElseThrow().id();
            SuitPlaceTests.inCase(p.serverLevel(), new net.minecraft.core.BlockPos(4, -60, 8), p.getUUID(), "mark_6");
            var free = com.starksolution.armory.ArmorySavedData.get(p.server).owned(p.getUUID()).stream().filter(suit -> suit.suitId().equals("mark_6")).findFirst().orElseThrow();
            com.starksolution.assistant.AssistantOrders.give(p, com.starksolution.assistant.AssistantOrders.Order.CALL, java.util.List.of(free.id()), null);
            com.starksolution.assistant.AssistantOrders.give(p, com.starksolution.assistant.AssistantOrders.Order.HOME, java.util.List.of(sent[0]), null);
        });
        shoot(200, "menu_home");
        // As in the glasses: the wheel to the next place, then Enter.
        at(204, () -> {
            MC.screen.mouseScrolled(0.0, 0.0, -1.0);
            MC.screen.keyPressed(257, 0, 0);
        });
        server(214, p -> {
            var suit = com.starksolution.armory.ArmorySavedData.get(p.server).get(sent[0]);
            com.starksolution.StarkSolution.LOGGER.info("HOME {} now {} home {}", suit.suitId(), suit.state(), suit.home());
        });
        at(141, () -> com.starksolution.StarkSolution.LOGGER.info("MENU {} called {}", com.starksolution.client.glasses.GlassesConsole.menu().level(), com.starksolution.client.armory.ClientArmory.suits().stream().filter(entry -> entry.state() != com.starksolution.armory.ArmoryState.HALL).map(entry -> entry.suitId() + " " + entry.state()).toList()));
    }

    /** The pages of the manual about the carousel, in both languages. STARK_GALLERY=guide. */
    private static void everything() {
        String before = MC.getLanguageManager().getSelected();
        at(20, () -> EverythingSeen.texts("en_us"));
        at(24, () -> EverythingSeen.pages("en_us"));
        at(28, () -> EverythingSeen.texts("it_it"));
        at(32, () -> EverythingSeen.pages("it_it"));
        at(36, EverythingSeen::looks);
        at(40, EverythingSeen::report);
        String[] pages = {"things/arc_reactor", "things/recall_implant", "wearing/effects", "start/welcome"};
        for (int i = 0; i < pages.length; i++) {
            String page = pages[i];
            at(44 + i * 8, () -> {
                com.starksolution.client.guide.GuideScreen.open(page, 0);
                shot = "everything_" + page.replace('/', '_');
            });
        }

        at(80, () -> EverythingSeen.language(before));
    }

    private static void guide() {
        String before = MC.getLanguageManager().getSelected();
        for (int language = 0; language < 2; language++) {
            String name = language == 0 ? "it_it" : "en_us";
            for (int page = 0; page < 5; page++) {
                int number = page;
                at(20 + language * 60 + page * 10, () -> {
                    MC.getLanguageManager().setSelected(name);
                    com.starksolution.client.guide.GuideScreen.open("energy/carousel", number);
                    shot = "guide_" + name + "_" + number;
                });
            }
        }

        at(140, () -> MC.getLanguageManager().setSelected(before));
    }

    /** The arms at work, a walk over a row and the crude frame. */
    private static void platform() {
        net.minecraft.core.BlockPos middle = new net.minecraft.core.BlockPos(0, -61, 0);
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            var block = com.starksolution.registry.ModBlocks.DRESSING_PLATFORM.get();
            block.build(level, middle, net.minecraft.core.Direction.SOUTH);
            var be = (com.starksolution.block.entity.DressingPlatformBlockEntity)level.getBlockEntity(middle);
            be.energy().set(40000);
            NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_3"));
            be.receive(items);
            for (int i = 0; i < 4; i++) {
                block.build(level, middle.offset(3 * i, 0, 20), net.minecraft.core.Direction.SOUTH);
            }

            level.setBlock(new net.minecraft.core.BlockPos(0, -60, 40), com.starksolution.registry.ModBlocks.CRUDE_FRAME.get().defaultBlockState().setValue(com.starksolution.block.MachineBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
            var frame = (com.starksolution.block.entity.CrudeFrameBlockEntity)level.getBlockEntity(new net.minecraft.core.BlockPos(0, -60, 40));
            NonNullList<ItemStack> first = TestSuits.items(TestSuits.suit("mark_1"));
            for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                frame.rack().set(slot, first.get(com.starksolution.block.entity.SuitRack.index(slot)));
            }

            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(level, 0.5, -60.0, 4.5, 180.0F, 40.0F);
        });
        at(2, () -> MC.options.hideGui = true);
        view(20, CameraType.FIRST_PERSON, 40.0F);
        shoot(24, "platform_rest");
        server(25, p -> p.teleportTo(p.serverLevel(), 0.5, -60.0, 0.5, 0.0F, 20.0F));
        view(26, CameraType.THIRD_PERSON_FRONT, 22.0F);
        for (int t = 40; t <= 196; t += 12) {
            shoot(t, String.format("dress_%03d", t));
        }

        shoot(212, "dress_done");
        server(215, p -> p.teleportTo(p.serverLevel(), 0.5, -60.0, 6.5, 0.0F, 20.0F));
        server(218, p -> p.teleportTo(p.serverLevel(), 0.5, -60.0, 0.5, 40.0F, 20.0F));
        for (int t = 250; t <= 360; t += 12) {
            shoot(t, String.format("undress_%03d", t));
        }

        server(370, p -> {
            TestSuits.wear(p, TestSuits.suit("mark_4"), SuitPiece.BODY.toArray(new SuitPiece[0]));
            p.teleportTo(p.serverLevel(), -3.5, -60.0, 20.5, -90.0F, 20.0F);
        });
        hold(380, MC.options.keyUp, true);
        for (int t = 392; t <= 446; t += 6) {
            shoot(t, String.format("walk_%03d", t));
        }

        hold(450, MC.options.keyUp, false);
        server(452, p -> {
            strip(p);
            p.teleportTo(p.serverLevel(), 1.8, -60.0, 43.4, 150.0F, 10.0F);
        });
        view(455, CameraType.FIRST_PERSON, 10.0F);
        shoot(462, "frame_full");
        server(464, p -> p.teleportTo(p.serverLevel(), 0.5, -59.87, 40.5, 0.0F, 15.0F));
        view(465, CameraType.THIRD_PERSON_FRONT, 15.0F);
        for (int t = 466; t < 640; t += 2) {
            server(t, p -> ((com.starksolution.block.entity.CrudeFrameBlockEntity)p.serverLevel().getBlockEntity(new net.minecraft.core.BlockPos(0, -60, 40))).use(p, net.minecraft.world.InteractionHand.MAIN_HAND));
        }

        shoot(560, "frame_half");
        shoot(638, "frame_more");
    }

    /** The count, the launch and the fins of every suit that has them. */
    private static void boost() {
        String[] ids = {"mark_7", "mark_22", "mark_30", "mark_39", "mark_40", "mark_42", "mark_43", "mark_45", "mark_46", "mark_47", "mark_49", "mark_50", "mark_85"};
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(3000L);
            p.teleportTo(p.serverLevel(), 0.5, 0.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
        });
        server(8, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        view(12, CameraType.FIRST_PERSON, 0.0F);
        hold(14, MC.options.keySprint, true);
        shoot(50, "boost_count");
        shoot(77, "boost_launch");
        shoot(100, "boost_inside");
        view(102, CameraType.THIRD_PERSON_BACK, 35.0F);
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            server(105 + i * 14, p -> {
                TestSuits.wear(p, TestSuits.suit(id), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
                p.teleportTo(p.serverLevel(), p.getX(), 200.0, p.getZ(), 0.0F, 35.0F);
            });
            shoot(117 + i * 14, "boost_" + id);
        }

        hold(292, MC.options.keySprint, false);
        // On the ground, only to look at the fins from behind.
        server(300, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), p.getX(), -60.0, p.getZ(), 0.0F, 8.0F);
        });
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            server(305 + i * 10, p -> TestSuits.wear(p, TestSuits.suit(id), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0])));
            at(306 + i * 10, () -> com.starksolution.client.flight.FlightVisuals.boost(
                new com.starksolution.network.BoostPacket(MC.player.getId(), com.starksolution.flight.BoostPhase.ON, true, 60)));
            shoot(313 + i * 10, "fins_" + id);
        }

        // The jets, hovering and flying past.
        server(440, p -> {
            p.teleportTo(p.serverLevel(), p.getX(), -52.0, p.getZ(), 0.0F, 0.0F);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        at(442, () -> com.starksolution.client.flight.FlightVisuals.boost(
            new com.starksolution.network.BoostPacket(MC.player.getId(), com.starksolution.flight.BoostPhase.OFF, false, 60)));
        shoot(455, "jet_hover");
        hold(456, MC.options.keyUp, true);
        shoot(480, "jet_fly");
        hold(481, MC.options.keySprint, true);
        shoot(560, "jet_boost");
        at(561, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shoot(566, "jet_boost_front");
    }

    /** Turns, a barrel roll, upside down, from inside and outside. */
    private static void flight() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(3000L);
            p.teleportTo(p.serverLevel(), 0.5, -30.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
        });
        server(8, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        view(12, CameraType.THIRD_PERSON_BACK, 0.0F);
        hold(14, MC.options.keyUp, true);
        for (int t = 40; t < 56; t++) {
            at(t, () -> MC.player.turn(50.0, 0.0));
        }

        shoot(54, "flight_turn");
        at(55, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
        for (int t = 56; t < 66; t++) {
            at(t, () -> MC.player.turn(50.0, 0.0));
        }

        shoot(65, "flight_turn_inside");
        at(66, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        hold(80, MC.options.keyRight, true);
        hold(82, MC.options.keyRight, false);
        hold(84, MC.options.keyRight, true);
        hold(86, MC.options.keyRight, false);
        for (int t : new int[]{87, 89, 91, 93, 96}) {
            shoot(t, "flight_roll_" + t);
        }

        at(110, () -> com.starksolution.client.flight.FreeFlight.toggle(MC.player));
        for (int t = 111; t < 131; t++) {
            at(t, () -> MC.player.turn(0.0, -60.0));
        }

        shoot(121, "flight_up");
        shoot(131, "flight_inverted");
        at(132, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
        shoot(138, "flight_inverted_inside");
        for (int t = 140; t < 150; t++) {
            at(t, () -> MC.player.turn(40.0, 0.0));
        }

        shoot(150, "flight_bank_inside");
        at(151, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        shoot(154, "flight_bank");
        hold(155, MC.options.keyUp, false);
        // The airbrake: too slow for free flight, the suit comes upright by itself.
        hold(156, MC.options.keyDown, true);
        for (int t = 158; t < 230; t += 4) {
            at(t, () -> com.starksolution.StarkSolution.LOGGER.info(
                "FLIGHT {} free {} bank {} speed {}", com.starksolution.client.flight.LocalFlightController.cruising(),
                com.starksolution.client.flight.FreeFlight.active(), com.starksolution.client.flight.FreeFlight.bank(), MC.player.getDeltaMovement().length() * 20.0
            ));
        }

        shoot(180, "flight_exit");
        hold(200, MC.options.keyDown, false);
        shoot(229, "flight_level");
    }

    /** The helmet of nanites, half way, turned around, from inside. */
    private static void helmet() {
        int t = 1;
        for (String id : new String[]{"mark_50", "mark_85", "mark_46"}) {
            put(t, id);
            view(t + 1, CameraType.THIRD_PERSON_FRONT, 0.0F);
            at(t + 20, () -> MC.options.fov().set(40));
            server(t + 24, p -> com.starksolution.suit.SuitActions.handle(p, com.starksolution.network.KeyAction.FACEPLATE));
            shoot(t + 28, "helmet_" + id + "_1");
            shoot(t + 32, "helmet_" + id + "_2");
            shoot(t + 44, "helmet_" + id + "_open");
            server(t + 46, p -> com.starksolution.suit.SuitActions.handle(p, com.starksolution.network.KeyAction.FACEPLATE));
            shoot(t + 53, "helmet_" + id + "_3");
            t += 66;
        }

        put(t, "mark_85");
        view(t + 1, CameraType.FIRST_PERSON, 0.0F);
        at(t + 2, () -> MC.options.fov().set(70));
        server(t + 24, p -> com.starksolution.suit.SuitActions.handle(p, com.starksolution.network.KeyAction.FACEPLATE));
        shoot(t + 30, "helmet_hud_1");
        server(t + 31, p -> com.starksolution.suit.SuitActions.handle(p, com.starksolution.network.KeyAction.FACEPLATE));
        shoot(t + 34, "helmet_hud_back");
        shoot(t + 48, "helmet_hud_shut");
    }

    /** Looks at the player from around: 0 is from the front, 90 from the side. */
    private static void around(int tick, float angle, double height, double distance) {
        at(tick, () -> {
            var eye = new net.minecraft.world.entity.decoration.ArmorStand(MC.level, 0.0, 0.0, 0.0);
            net.minecraft.world.phys.Vec3 out = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, MC.player.yBodyRot + angle).scale(distance);
            net.minecraft.world.phys.Vec3 at = MC.player.position().add(out).add(0.0, height, 0.0);
            eye.moveTo(at.x, at.y - eye.getEyeHeight(), at.z, MC.player.yBodyRot + angle + 180.0F, (float)Math.toDegrees(Math.atan2(height - 1.15, distance)));
            eye.yHeadRot = eye.yHeadRotO = eye.getYRot();
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            MC.setCameraEntity(eye);
        });
    }

    private static void skin(int tick, boolean slim, boolean jacket) {
        at(tick, () -> {
            MC.options.toggleModelPart(net.minecraft.world.entity.player.PlayerModelPart.JACKET, jacket);
            try {
                var info = MC.getConnection().getPlayerInfo(MC.player.getUUID());
                var model = info.getClass().getDeclaredField("skinModel");
                model.setAccessible(true);
                model.set(info, slim ? "slim" : "default");
                var textures = info.getClass().getDeclaredField("textureLocations");
                textures.setAccessible(true);
                ((Map<Object, Object>)textures.get(info)).put(
                    com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN, new net.minecraft.resources.ResourceLocation("textures/entity/player/" + (slim ? "slim/kai" : "wide/kai") + ".png")
                );
            } catch (ReflectiveOperationException e) {
                com.starksolution.StarkSolution.LOGGER.warn("skin", e);
            }
        });
    }

    /** The reactor in the chest: alone on every kind of body, on its way to the armor, under a chestplate, in the inventory. */
    private static void chest() {
        server(1, p -> {
            strip(p);
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 0.5, 0.0F, 0.0F);
            com.starksolution.suit.NanoReactors.reactor(p).install(3, 1000000);
        });
        at(2, () -> {
            MC.options.fov().set(30);
            MC.options.hideGui = true;
        });
        int t = 10;
        for (boolean slim : new boolean[]{false, true}) {
            for (boolean jacket : new boolean[]{false, true}) {
                skin(t, slim, jacket);
                String name = "chest_" + (slim ? "slim" : "wide") + (jacket ? "_jacket" : "");
                around(t + 4, 0.0F, 1.2, 1.9);
                shoot(t + 6, name + "_front");
                around(t + 8, 62.0F, 1.15, 1.9);
                shoot(t + 10, name + "_side");
                around(t + 12, 45.0F, 0.6, 1.9);
                shoot(t + 14, name + "_below");
                t += 18;
            }
        }
        String[] kinds = {"1", "2", "4", "mark_50", "mark_85", "bleeding_edge"};
        for (String kind : kinds) {
            server(t, p -> {
                com.starksolution.suit.NanoReactors.reactor(p).install(kind.length() == 1 ? Integer.parseInt(kind) : 3, 10000000);
                if (kind.length() > 1) {
                    com.starksolution.suit.NanoReactors.install(p, new ItemStack(com.starksolution.registry.ModItems.nanoReactor(TestSuits.suit(kind))));
                    p.getInventory().clearContent();
                }
            });
            around(t + 6, 40.0F, 1.25, 1.9);
            shoot(t + 8, "chest_kind_" + kind);
            t += 12;
        }
        server(t, p -> p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE)));
        shoot(t + 6, "chest_plate");
        at(t + 8, () -> {
            MC.setCameraEntity(MC.player);
            MC.options.hideGui = false;
        });
        server(t + 9, p -> {
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
        });
        at(t + 14, () -> {
            MC.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(MC.player));
            shot = "chest_inventory";
        });
        at(t + 20, () -> MC.player.closeContainer());
        t += 24;
        around(t, 55.0F, 1.2, 2.6);
        server(t + 2, com.starksolution.recall.RecallService::callLast);
        for (int i = 0; i < 6; i++) {
            shoot(t + 3 + i * 2, "chest_form_" + i);
        }
        shoot(t + 45, "chest_formed");
        server(t + 47, com.starksolution.recall.RecallService::callLast);
        for (int i = 0; i < 6; i++) {
            shoot(t + 53 + i * 4, "chest_melt_" + i);
        }
        shoot(t + 82, "chest_stowed");
        at(t + 84, () -> {
            MC.setCameraEntity(MC.player);
            MC.options.fov().set(70);
        });
    }

    /** Four pieces on the ground: they meet, close and leave; then the boots alone reach the rest of the suit. */
    private static void gather() {
        java.util.UUID id = java.util.UUID.randomUUID();
        net.minecraft.core.NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_4"));
        items.forEach(stack -> com.starksolution.armory.SuitIds.stamp(stack, id));
        server(1, p -> {
            strip(p);
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 0.5, 0.0F, 0.0F);
            com.starksolution.armory.ArmorySavedData.get(p.server).create(id, p.getUUID(), TestSuits.suit("mark_4"));
            for (int i = 0; i < 4; i++) {
                var item = new net.minecraft.world.entity.item.ItemEntity(p.level(), -2.0 + i * 1.6, -60.0, 6.0 + i % 2, items.get(i).copy());
                item.setNeverPickUp();
                p.level().addFreshEntity(item);
            }
        });
        view(2, CameraType.FIRST_PERSON, -8.0F);
        shoot(60, "gather_ground");
        for (int i = 0; i < 9; i++) {
            shoot(108 + i * 7, "gather_" + i);
        }
        server(260, p -> {
            for (int i = 0; i < 3; i++) {
                p.setItemSlot(com.starksolution.block.entity.SuitRack.SLOTS[i], items.get(i).copy());
            }
            p.serverLevel().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(p.level(), 3.0, -60.0, 5.0, items.get(3).copy()));
        });
        view(262, CameraType.THIRD_PERSON_FRONT, 5.0F);
        shoot(300, "gather_wearer");
        shoot(420, "gather_joined");
    }

    private static void gadgets() {
        net.minecraft.core.BlockPos base = new net.minecraft.core.BlockPos(0, -60, 200);
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 200.5, 0.0F, 14.0F);
            com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> java.util.Arrays.fill(d.trials(), 3));
            p.serverLevel().setBlockAndUpdate(base.offset(-2, 0, 4), com.starksolution.registry.ModBlocks.ARC_REACTOR.get().defaultBlockState());
            p.serverLevel().setBlockAndUpdate(base.offset(0, 0, 4), com.starksolution.registry.ModBlocks.PROTOTYPE_BENCH.get().defaultBlockState());
            p.serverLevel().setBlockAndUpdate(base.offset(2, 0, 4), com.starksolution.registry.ModBlocks.ENERGY_REPEATER.get().defaultBlockState());
            p.serverLevel().setBlockAndUpdate(base.offset(40, 0, 0), com.starksolution.registry.ModBlocks.ENERGY_REPEATER.get().defaultBlockState());
            for (com.starksolution.gadget.Gadget gadget : com.starksolution.gadget.Gadget.values()) {
                p.getInventory().add(gadget.result());
            }

            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(com.starksolution.gadget.Gadget.SCAN_GLASSES.item()));
            com.starksolution.entity.HelperDroneEntity.launch(p, 40000, false);
        });
        shoot(50, "gadgets_blocks");
        at(52, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shoot(62, "gadgets_worn");
        at(64, () -> {
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            com.starksolution.client.screen.PrototypeBenchScreen.open(base.offset(0, 0, 4));
        });
        shoot(64, "gadgets_bench");
        at(76, () -> MC.setScreen(null));
        server(77, p -> {
            p.serverLevel().setDayTime(18000L);
            Gadgets.shoot(p);
        });
        shoot(80, "gadgets_glove");
        server(82, p -> p.teleportTo(p.serverLevel(), 0.5, -60.0, 230.5, 0.0F, 25.0F));
        shoot(125, "gadgets_drone_light");
        server(127, p -> {
            com.starksolution.entity.PulseGrenadeEntity grenade = new com.starksolution.entity.PulseGrenadeEntity(p.level(), p);
            grenade.shootFromRotation(p, 40.0F, 0.0F, 0.0F, 0.8F, 0.0F);
            p.level().addFreshEntity(grenade);
        });
        shoot(137, "gadgets_pulse");
        shoot(150, "gadgets_drone_off");
    }

    private static final class Gadgets {
        static void shoot(net.minecraft.server.level.ServerPlayer p) {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.starksolution.gadget.Gadget.PULSE_GLOVE.item()));
            com.starksolution.gadget.Gadget.PULSE_GLOVE.item().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    /** Reactor blocks alone and merged, one level per row. STARK_GALLERY=blocks. */
    private static void reactorBlocks() {
        int[][] sizes = {{1, 1, 1}, {3, 1, 1}, {1, 3, 1}, {2, 2, 2}, {4, 2, 1}, {3, 3, 3}, {5, 5, 5}};
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.SPECTATOR);
            p.serverLevel().setDayTime(6000L);
            int z = 300;
            for (com.starksolution.block.ReactorTier tier : com.starksolution.block.ReactorTier.values()) {
                int x = 0;
                for (int[] size : sizes) {
                    for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(x, -60, z, x + size[0] - 1, -61 + size[1], z + size[2] - 1)) {
                        p.serverLevel()
                            .setBlockAndUpdate(pos, com.starksolution.registry.ModBlocks.ARC_REACTOR.get().defaultBlockState().setValue(com.starksolution.block.ArcReactorBlock.TIER, tier));
                    }

                    x += size[0] + 2;
                }

                z += 14;
            }
        });
        for (int row = 0; row < 4; row++) {
            int z = 300 + row * 14;
            server(3 + row * 40, p -> p.teleportTo(p.serverLevel(), 13.0, -54.0, z - 9.0, 0.0F, 18.0F));
            shoot(38 + row * 40, "blocks_" + (row + 1));
        }

        server(164, p -> {
            p.serverLevel().setDayTime(18000L);
            p.teleportTo(p.serverLevel(), 36.0, -50.0, 292.0, 45.0F, 25.0F);
        });
        shoot(200, "blocks_night");
        server(202, p -> p.serverLevel().destroyBlock(new net.minecraft.core.BlockPos(26, -56, 300), true));
        shoot(222, "blocks_broken");
    }

    /** Boost, then the key for backwards with the boost key still down. STARK_GALLERY=brake. */
    private static void brake() {
        com.starksolution.recall.SuitPiece[][] sets = {
            com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]),
            {com.starksolution.recall.SuitPiece.LEFT_BOOT, com.starksolution.recall.SuitPiece.RIGHT_BOOT}
        };
        for (int i = 0; i < sets.length; i++) {
            int start = 1 + i * 170;
            com.starksolution.recall.SuitPiece[] set = sets[i];
            server(start, p -> {
                p.getInventory().clearContent();
                p.serverLevel().setDayTime(3000L);
                p.teleportTo(p.serverLevel(), 0.5, -50.0, 300.5, 0.0F, 0.0F);
                TestSuits.wear(p, TestSuits.suit("mark_7"), set);
                StarkPlayerData.get(p).orElseThrow().reactor().install(4, 1000000);
            });
            server(start + 7, p -> {
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            });
            view(start + 11, CameraType.THIRD_PERSON_BACK, 0.0F);
            at(start + 12, () -> MC.player.setYRot(0.0F));
            hold(start + 13, MC.options.keySprint, true);
            hold(start + 13, MC.options.keyUp, true);
            int stop = start + 110;
            at(stop, () -> MC.options.keyUp.setDown(false));
            hold(stop, MC.options.keyDown, true);
            for (int t = stop - 2; t < stop + 40; t++) {
                at(t, () -> com.starksolution.StarkSolution.LOGGER.info(
                    "BRAKE {} speed {} {}", clock, String.format("%.1f", MC.player.getDeltaMovement().length() * 20.0), com.starksolution.client.flight.FlightVisuals.state(MC.player)));
            }

            shoot(stop + 5, "brake_" + (i + 1) + "_a");
            at(stop + 6, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            shoot(stop + 10, "brake_" + (i + 1) + "_b");
            at(stop + 11, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
            shoot(stop + 13, "brake_" + (i + 1) + "_c");
            at(stop + 14, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            hold(stop + 36, MC.options.keyDown, false);
            hold(stop + 36, MC.options.keySprint, false);
        }
    }

    /** The real controls in a boost: right round with the key held, then soft and tight turns. STARK_GALLERY=turn. */
    private static void turn() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(3000L);
            p.teleportTo(p.serverLevel(), 0.5, 0.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            StarkPlayerData.get(p).orElseThrow().reactor().install(4, 1000000);
        });
        server(8, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        view(12, CameraType.THIRD_PERSON_BACK, 0.0F);
        hold(14, MC.options.keySprint, true);
        for (int t = 120; t < 124; t++) {
            at(t, () -> MC.player.turn(300.0, 0.0));
        }

        for (int t = 116; t < 175; t++) {
            at(t, () -> {
                com.starksolution.client.flight.FlightVisuals.Entry entry = com.starksolution.client.flight.FlightVisuals.get(MC.player);
                com.starksolution.StarkSolution.LOGGER.info(
                    "TURN {} ahead {} speed {} {} {}", clock, String.format("%.1f", MC.player.getDeltaMovement().dot(MC.player.getLookAngle()) * 20.0),
                    String.format("%.1f", MC.player.getDeltaMovement().length() * 20.0), entry.boost(), entry.state()
                );
            });
        }

        shoot(126, "turn_round");
        shoot(134, "turn_push");
        shoot(170, "turn_off");
        at(178, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
        turning(180, 205, 16.0, "turn_soft");
        turning(225, 250, 60.0, "turn_tight");
        shoot(290, "turn_level");
        hold(292, MC.options.keySprint, false);
        hold(293, MC.options.keyUp, true);
        turning(330, 355, 16.0, "cruise_soft");
        turning(375, 400, 60.0, "cruise_tight");
        hold(402, MC.options.keyUp, false);
        turning(470, 490, 60.0, "hover_turn");
        for (int t = 180; t < 490; t += 3) {
            at(t, () -> {
                com.starksolution.client.flight.FlightVisuals.Entry entry = com.starksolution.client.flight.FlightVisuals.get(MC.player);
                com.starksolution.StarkSolution.LOGGER.info("BANK {} {} {}", clock, entry.state(), Math.round(entry.roll(1.0F)));
            });
        }
    }

    private static void turning(int from, int to, double mouse, String name) {
        for (int t = from; t < to; t++) {
            at(t, () -> MC.player.turn(mouse, 0.0));
        }

        shoot(to - 5, name + "_inside");
        at(to - 4, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        shoot(to - 1, name + "_outside");
        at(to + 2, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static String move;
    /** For each movement: frames, frames with fire of the pilot on the screen, most of it in one frame. */
    private static final java.util.Map<String, int[]> SEEN = new java.util.LinkedHashMap<>();

    /** Counts the particles of the mod inside the picture, exactly where this frame draws them. */
    private static void lookForFire(float partialTick) {
        net.minecraft.client.Camera camera = MC.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        // With the lean of the turns, and as wide as the view of a boost.
        Vec3 ahead = new Vec3(camera.rotation().transform(new org.joml.Vector3f(0.0F, 0.0F, 1.0F)));
        Vec3 up = new Vec3(camera.rotation().transform(new org.joml.Vector3f(0.0F, 1.0F, 0.0F)));
        Vec3 left = new Vec3(camera.rotation().transform(new org.joml.Vector3f(1.0F, 0.0F, 0.0F)));
        double high = Math.tan(Math.toRadians(MC.options.fov().get() * 1.25 / 2.0));
        double wide = high * MC.getWindow().getWidth() / MC.getWindow().getHeight();
        int[] seen = SEEN.computeIfAbsent(move, name -> new int[3]);
        int count = 0;
        try {
            java.lang.reflect.Field all = net.minecraft.client.particle.ParticleEngine.class.getDeclaredField("particles");
            all.setAccessible(true);
            for (Object queue : ((java.util.Map<?, ?>)all.get(MC.particleEngine)).values()) {
                for (Object one : (Iterable<?>)queue) {
                    if (!(one instanceof com.starksolution.client.particle.ThrusterFlame flame)) {
                        continue;
                    }

                    for (Vec3 slice : flame.drawn()) {
                        Vec3 point = slice.subtract(eye);
                        double deep = point.dot(ahead);
                        if (deep > 0.05 && deep < 60.0 && Math.abs(point.dot(up)) < deep * high + 0.1 && Math.abs(point.dot(left)) < deep * wide + 0.1) {
                            count++;
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }

        seen[0]++;
        seen[1] += count > 0 ? 1 : 0;
        seen[2] = Math.max(seen[2], count);
        if (count > 0) {
            STATES.computeIfAbsent(move, name -> new java.util.TreeMap<>()).merge(com.starksolution.client.flight.FlightVisuals.state(MC.player).name(), 1, Integer::sum);
        }
    }

    /** In which state of the flight the fire was seen. */
    private static final Map<String, Map<String, Integer>> STATES = new java.util.HashMap<>();
    private static int moveStart;

    private static void move(int ticks, String name, Runnable start) {
        at(moveStart, () -> {
            move = name;
            start.run();
        });
        moveStart += ticks;
    }

    private static void keys(boolean ahead, boolean back, boolean sprint) {
        MC.options.keyUp.setDown(ahead);
        MC.options.keyDown.setDown(back);
        MC.options.keySprint.setDown(sprint);
    }

    private static void look(double yaw, double pitch) {
        MC.player.turn(yaw / 0.15, (pitch - MC.player.getXRot()) / 0.15);
    }

    /** Every key of the mod against every other key of the game: what is on the same key, and whether the game calls it a conflict. STARK_GALLERY=keys. */
    private static void keyTable() {
        at(5, () -> {
            com.starksolution.StarkSolution.LOGGER.info("KEYS unibeam now on {}", com.starksolution.client.input.SuitKeys.UNIBEAM.saveString());
            for (net.minecraft.client.KeyMapping mine : MC.options.keyMappings) {
                if (!mine.getCategory().equals(com.starksolution.client.input.SuitKeys.CATEGORY)) {
                    continue;
                }

                java.util.List<String> same = new java.util.ArrayList<>();
                for (net.minecraft.client.KeyMapping other : MC.options.keyMappings) {
                    if (other != mine && other.getDefaultKey().equals(mine.getDefaultKey())) {
                        same.add(other.getName() + (mine.getKeyModifier() != other.getKeyModifier() ? " (other modifier)" : mine.getKeyConflictContext().conflicts(other.getKeyConflictContext()) ? " (CONFLICT)" : " (shared)"));
                    }
                }

                com.starksolution.StarkSolution.LOGGER.info("KEYS {} default {}{} with {}", mine.getName(), mine.getKeyModifier().name().equals("NONE") ? "" : mine.getKeyModifier() + "+", mine.getDefaultKey().getName(), same);
            }
        });
    }

    /** Every mech with the real mouse: digs through a wall, opens nothing by accident, hits a zombie. Logs what happens to the machine. STARK_GALLERY=mech. */
    private static void mechHands() {
        int t = 5;
        for (SuitDefinition suit : com.starksolution.suit.ModSuits.all().stream().filter(SuitDefinition::mech).toList()) {
            net.minecraft.core.BlockPos wall = new net.minecraft.core.BlockPos(0, -58, 203);
            server(t, p -> {
                strip(p);
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                p.serverLevel().setDayTime(6000L);
                p.teleportTo(p.serverLevel(), 0.5, -60.0, 200.5, 0.0F, 0.0F);
                for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(wall.offset(-2, -2, 0), wall.offset(2, 2, 0))) {
                    p.serverLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                }

                // Behind the stone something that keeps the arms busy.
                for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(wall.offset(-2, -2, 1), wall.offset(2, 2, 1))) {
                    p.serverLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState());
                }

                com.starksolution.entity.MechEntity mech = com.starksolution.entity.MechEntity.create(
                    p.serverLevel(), suit, TestSuits.items(suit), p.position(), 0.0F, null, p.getUUID());
                com.starksolution.energy.SuitEnergy.receive(mech.reactor(), 1000000, false);
                p.serverLevel().addFreshEntity(mech);
                mech.enter(p);
            });
            view(t + 10, CameraType.FIRST_PERSON, 0.0F);
            at(t + 15, () -> com.starksolution.StarkSolution.LOGGER.info("MECH {} aims at {}", suit.id(), MC.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit ? hit.getEntity() : MC.hitResult.getType()));
            at(t + 16, () -> {
                net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey());
                MC.options.keyAttack.setDown(true);
            });
            if (suit.id().equals("mark_38")) {
                at(t + 26, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
                for (int i = 0; i < 6; i++) {
                    shoot(t + 30 + i * 3, "mech_digs_" + i);
                }

                at(t + 50, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
            }

            hold(t + 60, MC.options.keyAttack, false);
            server(t + 62, p -> {
                com.starksolution.entity.MechEntity mech = (com.starksolution.entity.MechEntity)p.getVehicle();
                com.starksolution.StarkSolution.LOGGER.info("MECH {} after 44 ticks of digging: health {} of {}, wall open {}, cobblestone {}", suit.id(), mech.getHealth(), mech.getMaxHealth(),
                    p.serverLevel().isEmptyBlock(wall), p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mech.getBoundingBox().inflate(6.0)).size() + p.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE));
            });
            if (suit.id().equals("iron_monger")) {
                ability(t + 66, "ground_slam", true);
                view(t + 70, CameraType.THIRD_PERSON_BACK, 45.0F);
                shoot(t + 78, "mech_crater");
                t += 20;
            }

            t += 70;
        }
    }

    private static void mechWhere(int tick, String what) {
        at(tick, () -> {
            net.minecraft.world.entity.Entity mech = MC.player.getVehicle();
            com.starksolution.StarkSolution.LOGGER.info("MECHVIEW {} client {}: feet {} ground {} gravity {} speed {} camera {} of height {}", what, mech == null ? "none" : mech.getClass().getSimpleName(),
                mech == null ? MC.player.getY() : mech.getY(), mech != null && mech.onGround(), mech != null && !mech.isNoGravity(), mech == null ? null : mech.getDeltaMovement(),
                MC.gameRenderer.getMainCamera().getPosition(), mech == null ? 0 : mech.getBbHeight());
        });
        server(tick, p -> {
            if (p.getVehicle() instanceof com.starksolution.entity.MechEntity mech) {
                com.starksolution.StarkSolution.LOGGER.info("MECHVIEW {} server: feet {} ground {} gravity {} mode {} flying {}", what, mech.getY(), mech.onGround(), !mech.isNoGravity(), mech.mode(), mech.flying());
            }
        });
    }

    /** Where a mech stands and what its pilot sees: on foot, after a flight, after a landing by pod. STARK_GALLERY=mechview. */
    private static void use(int tick, net.minecraft.core.BlockPos pos) {
        server(tick, p -> {
            p.teleportTo(p.serverLevel(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 3.5, 180.0F, 20.0F);
            var state = p.level().getBlockState(pos);
            state.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
        });
    }

    /** What version 2.8 adds: the screens, the pulse, the scan and the heavy blows. STARK_GALLERY=note28. */
    /** The station with a whole suit in it, mending all four pieces together. */
    private static void repairFour() {
        net.minecraft.core.BlockPos station = new net.minecraft.core.BlockPos(10, -60, 0);
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.setBlock(station, com.starksolution.registry.ModBlocks.REPAIR_STATION.get().defaultBlockState(), 3);
            var be = (com.starksolution.block.entity.RepairStationBlockEntity)level.getBlockEntity(station);
            var pieces = TestSuits.items(TestSuits.suit("mark_7"));
            int[] fifths = {1, 3, 2, 4};
            for (int i = 0; i < 4; i++) {
                ItemStack piece = pieces.get(i).copy();
                com.starksolution.suit.SuitIntegrity.set(piece, com.starksolution.suit.SuitIntegrity.max(piece) * fifths[i] / 5);
                be.items().setStackInSlot(i, piece);
            }

            be.items().setStackInSlot(com.starksolution.block.entity.RepairStationBlockEntity.MATERIAL, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 40));
            be.receiveWireless(100000);
        });
        use(30, station);
        shoot(70, "repair_four");
        at(72, () -> MC.player.closeContainer());
    }

    private static void note28() {
        net.minecraft.core.BlockPos bench = new net.minecraft.core.BlockPos(0, -60, 0);
        net.minecraft.core.BlockPos station = new net.minecraft.core.BlockPos(10, -60, 0);
        net.minecraft.core.BlockPos platform = new net.minecraft.core.BlockPos(20, -61, 0);
        server(1, p -> {
            p.getInventory().clearContent();
            strip(p);
            p.setGameMode(GameType.SURVIVAL);
            ServerLevel level = p.serverLevel();
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            level.setDayTime(6000L);
            level.setBlock(bench, com.starksolution.registry.ModBlocks.STARK_WORKBENCH.get().defaultBlockState(), 3);
            level.setBlock(station, com.starksolution.registry.ModBlocks.REPAIR_STATION.get().defaultBlockState(), 3);
            com.starksolution.research.ResearchProjects.all().forEach(project -> com.starksolution.research.Research.unlock(p.server, p.getUUID(), project));
            var project = com.starksolution.research.ResearchProjects.all().stream().filter(each -> !each.fabrications().isEmpty()).findFirst().orElseThrow();
            project.fabrications().get(0).cost().get().forEach(cost -> {
                ItemStack stack = cost.display(0L);
                stack.setCount(cost.count());
                p.getInventory().add(stack);
            });
            ItemStack broken = TestSuits.items(TestSuits.suit("mark_7")).get(1);
            com.starksolution.suit.SuitIntegrity.set(broken, com.starksolution.suit.SuitIntegrity.max(broken) / 5);
            ((com.starksolution.block.entity.RepairStationBlockEntity)level.getBlockEntity(station)).items().setStackInSlot(0, broken);
            var block = com.starksolution.registry.ModBlocks.DRESSING_PLATFORM.get();
            block.build(level, platform, net.minecraft.core.Direction.SOUTH);
            var be = (com.starksolution.block.entity.DressingPlatformBlockEntity)level.getBlockEntity(platform);
            be.energy().set(40000);
            be.receive(TestSuits.items(TestSuits.suit("mark_3")));
        });
        use(30, bench);
        shoot(45, "n_0_bench");
        at(47, () -> MC.player.closeContainer());
        use(50, station);
        shoot(62, "n_1_station");
        at(64, () -> MC.player.closeContainer());
        server(65, p -> p.getInventory().clearContent());
        use(66, platform);
        shoot(80, "n_2_platform");
        at(82, () -> MC.setScreen(null));
        at(84, () -> MC.setScreen(new com.starksolution.client.screen.AssistantScreen(null)));
        shoot(88, "n_3_tablet");
        at(90, () -> MC.setScreen(new com.starksolution.client.screen.OptionsScreen(null)));
        shoot(94, "n_4_options");
        at(96, () -> MC.setScreen(null));
        // The pulse, from the side and from the front.
        server(98, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            TestSuits.wear(p, TestSuits.suit("mark_47"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 60.5, 0.0F, 0.0F);
        });
        view(112, CameraType.THIRD_PERSON_FRONT, 0.0F);
        ability(120, "twin_pulse", true);
        shoot(131, "n_9_pulse");
        // The scan, with walls in between.
        server(150, p -> {
            ServerLevel level = p.serverLevel();
            p.teleportTo(level, 0.5, -60.0, 100.5, 0.0F, 0.0F);
            for (int x = -6; x <= 6; x++) {
                for (int y = 0; y < 4; y++) {
                    level.setBlockAndUpdate(new net.minecraft.core.BlockPos(x, -60 + y, 112), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                }
            }

            net.minecraft.world.entity.EntityType<?>[] kinds = {net.minecraft.world.entity.EntityType.ZOMBIE, net.minecraft.world.entity.EntityType.COW, net.minecraft.world.entity.EntityType.SKELETON, net.minecraft.world.entity.EntityType.SHEEP};
            for (int i = 0; i < kinds.length; i++) {
                var mob = (net.minecraft.world.entity.Mob)kinds[i].create(level);
                mob.setNoAi(true);
                mob.moveTo(-4.5 + i * 3.0, -60.0, 115.5, 180.0F, 0.0F);
                level.addFreshEntity(mob);
            }
        });
        view(152, CameraType.THIRD_PERSON_BACK, 8.0F);
        at(160, () -> MC.player.connection.sendChat("Jarvis, scansiona la zona"));
        shoot(166, "n_5_scan_wave");
        shoot(186, "n_6_scan_found");
        // A heavy blow of the smelter on a floor of stone.
        server(200, p -> {
            ServerLevel level = p.serverLevel();
            strip(p);
            for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(-14, -61, 146, 14, -61, 174)) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            }

            p.setInvulnerable(true);
            p.teleportTo(level, 0.5, -60.0, 150.5, 0.0F, 0.0F);
            var boss = (com.starksolution.acheron.AcheronBoss)com.starksolution.registry.ModEntities.acheron(com.starksolution.acheron.AcheronKind.SMELTER).create(level);
            boss.moveTo(0.5, -60.0, 168.5, 180.0F, 0.0F);
            boss.guard(new net.minecraft.core.BlockPos(0, -60, 168));
            level.addFreshEntity(boss);
        });
        server(270, p -> p.serverLevel().getEntitiesOfClass(com.starksolution.acheron.AcheronBoss.class, p.getBoundingBox().inflate(60.0)).forEach(boss -> {
            var cow = net.minecraft.world.entity.EntityType.COW.create(p.serverLevel());
            cow.setNoAi(true);
            cow.setInvulnerable(true);
            cow.moveTo(0.5, -60.0, 159.5, 0.0F, 0.0F);
            p.serverLevel().addFreshEntity(cow);
            boss.heavy(p.serverLevel(), cow);
        }));
        view(272, CameraType.FIRST_PERSON, 8.0F);
        shoot(286, "n_7_heavy_falls");
        shoot(320, "n_8_heavy_hole");
        at(324, () -> MC.setScreen(new com.starksolution.client.screen.DepositScreen(java.util.List.of(
            new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_3", 4, 620, 400, true, net.minecraft.network.chat.Component.empty(), 7300),
            new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_6", 4, 1000, 1000, true, net.minecraft.network.chat.Component.empty()),
            new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_7", 1, 0, 0, false, net.minecraft.network.chat.Component.translatable("screen.starkarmory.deposit.held", "Rhodey"))
        ), 900, 2100)));
        shoot(328, "n_a_deposit");
    }

    private static void mechView() {
        server(1, p -> {
            strip(p);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 240.5, 0.0F, 0.0F);
            SuitDefinition suit = TestSuits.suit(System.getenv().getOrDefault("STARK_MECH", "mark_44"));
            com.starksolution.entity.MechEntity mech = com.starksolution.entity.MechEntity.create(p.serverLevel(), suit, TestSuits.items(suit), p.position().add(0.0, 0.0, 4.0), 180.0F, null, p.getUUID());
            com.starksolution.energy.SuitEnergy.receive(mech.reactor(), 1000000, false);
            p.serverLevel().addFreshEntity(mech);
        });
        view(3, CameraType.FIRST_PERSON, 0.0F);
        shoot(24, "mv_0_before");
        server(26, p -> p.serverLevel().getEntitiesOfClass(com.starksolution.entity.MechEntity.class, p.getBoundingBox().inflate(9.0)).forEach(mech -> mech.enter(p)));
        mechWhere(40, "in");
        for (int t : new int[]{41, 70, 90, 134, 190}) {
            // Whoever sits inside never lifts the picture of the machine off its own feet.
            at(t, () -> says("the machine is drawn where it stands", MC.player.getVehicle() instanceof com.starksolution.entity.MechEntity mech && mech.aroundPilot(1.0F).length() < 0.01));
        }

        shoot(42, "mv_1_first");
        view(44, CameraType.FIRST_PERSON, 60.0F);
        shoot(50, "mv_2_down");
        view(52, CameraType.FIRST_PERSON, -40.0F);
        shoot(58, "mv_3_up");
        view(60, CameraType.THIRD_PERSON_BACK, 10.0F);
        shoot(66, "mv_4_back");
        view(68, CameraType.THIRD_PERSON_FRONT, 0.0F);
        shoot(74, "mv_5_front");
        hold(76, MC.options.keyUp, true);
        shoot(90, "mv_6_walk");
        mechWhere(90, "walking");
        hold(92, MC.options.keyUp, false);
        ability(96, "mech_flight", true);
        view(98, CameraType.THIRD_PERSON_BACK, -30.0F);
        hold(100, MC.options.keyUp, true);
        hold(130, MC.options.keyUp, false);
        mechWhere(134, "flying");
        shoot(136, "mv_7_flying");
        ability(140, "mech_flight", true);
        mechWhere(150, "switched off");
        mechWhere(190, "down again");
        shoot(192, "mv_8_down");
        ability(200, "mech_flight", true);
        view(202, CameraType.THIRD_PERSON_BACK, -30.0F);
        hold(204, MC.options.keyUp, true);
        hold(224, MC.options.keyUp, false);
        server(230, net.minecraft.server.level.ServerPlayer::stopRiding);
        server(236, p -> p.serverLevel().getEntitiesOfClass(com.starksolution.entity.MechEntity.class, p.getBoundingBox().inflate(40.0)).forEach(mech ->
            com.starksolution.StarkSolution.LOGGER.info("MECHVIEW left alone: {} ground {} gravity {}", mech.getY(), mech.onGround(), !mech.isNoGravity())));
        server(280, p -> p.serverLevel().getEntitiesOfClass(com.starksolution.entity.MechEntity.class, p.getBoundingBox().inflate(40.0)).forEach(mech -> {
            com.starksolution.StarkSolution.LOGGER.info("MECHVIEW left alone later: {} ground {} gravity {}", mech.getY(), mech.onGround(), !mech.isNoGravity());
            mech.enter(p);
        }));
        mechWhere(300, "in again");
        shoot(302, "mv_9_again");
    }

    /** Which movements put the fire of the pilot in front of the eyes. STARK_GALLERY=flames. */
    private static void flames() {
        moveStart = 30;
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(3000L);
            p.teleportTo(p.serverLevel(), 0.5, 60.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_50"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            StarkPlayerData.get(p).orElseThrow().reactor().setEnergy(Integer.MAX_VALUE);
        });
        server(8, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        view(12, CameraType.FIRST_PERSON, 0.0F);
        flames(false);
        flames(true);
        at(moveStart, () -> {
            move = null;
            SEEN.forEach((name, seen) -> com.starksolution.StarkSolution.LOGGER.info(
                "FIRE SEEN {}: {} of {} frames, up to {} particles {}", name, seen[1], seen[0], seen[2], STATES.getOrDefault(name, Map.of())));
        });
    }

    private static void flames(boolean rocket) {
        String kind = rocket ? "mega" : "normal";
        move(30, "hover level", () -> keys(false, false, false));
        move(25, "hover looking down (fire wanted)", () -> look(0.0, 80.0));
        move(30, "hover backwards", () -> {
            look(0.0, 0.0);
            keys(false, true, false);
        });
        move(20, "stop", () -> keys(false, false, false));
        if (rocket) {
            ability(moveStart - 10, "nano_thruster", true);
        }

        move(25, kind + " hover to flight", () -> keys(true, false, false));
        move(40, kind + " straight", () -> { });
        move(25, kind + " 90 degrees", () -> look(90.0, 0.0));
        move(45, kind + " 180 degrees", () -> look(180.0, 0.0));
        move(30, kind + " climb", () -> look(0.0, -50.0));
        move(25, kind + " straight up", () -> look(0.0, -88.0));
        move(25, kind + " dive", () -> look(0.0, 35.0));
        move(20, kind + " level", () -> look(0.0, 0.0));
        for (int t = moveStart; t < moveStart + 30; t++) {
            at(t, () -> MC.player.turn(40.0, 0.0));
        }

        move(30, kind + " long curve", () -> { });
        if (!rocket) {
            move(66, "boost charge", () -> keys(true, false, true));
            move(30, "boost straight", () -> { });
            move(25, "boost 90 degrees", () -> look(90.0, 0.0));
            move(45, "boost 180 degrees", () -> look(180.0, 0.0));
            move(25, "boost climb", () -> look(0.0, -50.0));
            move(25, "boost dive", () -> look(0.0, 30.0));
            move(20, "boost level", () -> look(0.0, 0.0));
        }

        at(moveStart + 4, () -> shot = "flames_brake_" + kind);
        move(14, "S, emergency brake (fire wanted)", () -> keys(false, true, false));
        move(20, "end", () -> keys(false, false, false));
    }

    /** Flying with some of the pieces: fire only where there is a nozzle. STARK_GALLERY=partial. */
    private static void partial() {
        com.starksolution.recall.SuitPiece[][] sets = {
            {com.starksolution.recall.SuitPiece.LEFT_BOOT, com.starksolution.recall.SuitPiece.RIGHT_BOOT},
            {com.starksolution.recall.SuitPiece.LEFT_BOOT, com.starksolution.recall.SuitPiece.RIGHT_BOOT, com.starksolution.recall.SuitPiece.LEFT_LEG, com.starksolution.recall.SuitPiece.RIGHT_LEG},
            {com.starksolution.recall.SuitPiece.LEFT_BOOT, com.starksolution.recall.SuitPiece.RIGHT_BOOT, com.starksolution.recall.SuitPiece.CHEST, com.starksolution.recall.SuitPiece.LEFT_ARM},
            com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0])
        };
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(13500L);
            p.teleportTo(p.serverLevel(), 0.5, -30.0, 300.5, 0.0F, 0.0F);
        });
        for (int i = 0; i < sets.length; i++) {
            int start = 4 + i * 80;
            com.starksolution.recall.SuitPiece[] set = sets[i];
            server(start, p -> {
                TestSuits.wear(p, TestSuits.suit("mark_7"), set);
                StarkPlayerData.get(p).orElseThrow().reactor().install(4, 1000000);
            });
            server(start + 6, p -> {
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            });
            view(start + 10, CameraType.THIRD_PERSON_BACK, 0.0F);
            shoot(start + 34, "partial_" + (i + 1) + "_hover");
            hold(start + 35, MC.options.keyUp, true);
            shoot(start + 62, "partial_" + (i + 1) + "_fly");
            at(start + 63, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
            shoot(start + 70, "partial_" + (i + 1) + "_inside");
            hold(start + 71, MC.options.keyUp, false);
        }
    }

    /** A reactor built by hand, block after block: no face left over from the smaller shapes. STARK_GALLERY=fuse. */
    private static void fuse() {
        java.util.List<net.minecraft.core.BlockPos> cube = new com.starksolution.energy.ReactorShapes.Cuboid(new net.minecraft.core.BlockPos(0, -60, 300), 2, 2, 2).blocks();
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 3.6, -60.0, 296.6, 38.0F, 14.0F);
        });
        for (int i = 0; i < 8; i++) {
            int block = i;
            server(10 + i * 16, p -> {
                net.minecraft.core.BlockPos pos = cube.get(block);
                p.serverLevel().setBlockAndUpdate(pos, com.starksolution.registry.ModBlocks.ARC_REACTOR.get().defaultBlockState());
                ((com.starksolution.block.entity.ArcReactorBlockEntity)p.serverLevel().getBlockEntity(pos)).placedBy(p);
            });
            shoot((i == 7 ? 16 : 24) + i * 16, "fuse_" + (i + 1));
        }

        shoot(160, "fuse_done");
        server(162, p -> p.serverLevel().destroyBlock(cube.get(5), false));
        shoot(180, "fuse_broken");
    }

    /** The four chest reactors on the body, then a suit that goes dark and restarts, then the empty reactor. STARK_GALLERY=reactor. */
    private static void reactor() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.SURVIVAL);
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -60.0, 100.5, 0.0F, 0.0F);
        });
        at(3, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        for (int level = 1; level <= 4; level++) {
            int l = level;
            server(level * 12, p -> com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> d.reactor().install(l, com.starksolution.energy.ChestReactor.capacity(l, 0) / 2)));
            shoot(level * 12 + 10, "reactor_" + level);
        }

        server(60, p -> {
            TestSuits.wear(p, TestSuits.suit("mark_7"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> d.reactor().install(1, 90000));
        });
        shoot(80, "reactor_suit_on");
        server(82, p -> com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> d.reactor().setEnergy(2500)));
        shoot(112, "reactor_suit_off");
        at(113, () -> MC.options.setCameraType(CameraType.FIRST_PERSON));
        shoot(118, "reactor_visor_off");
        server(120, p -> com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> d.reactor().setEnergy(15000)));
        shoot(140, "reactor_boot");
        shoot(175, "reactor_visor_on");
        server(177, p -> {
            for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                p.setItemSlot(slot, ItemStack.EMPTY);
            }
        });
        for (int i = 0; i < 80; i++) {
            server(180 + i, p -> com.starksolution.data.StarkPlayerData.get(p).ifPresent(d -> d.reactor().setEnergy(0)));
        }

        shoot(258, "reactor_empty");
    }

    /** Each suit in its case and, beside it, the same suit standing free: same head, same body? STARK_GALLERY=heads. */
    private static void heads() {
        String[] ids = {"mark_1", "mark_3", "mark_7", "mark_25", "mark_42", "mark_50", "war_machine_mk1", "mark_85"};
        server(1, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.SPECTATOR);
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            for (int i = 0; i < ids.length; i++) {
                net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(i * 12, -60, 100);
                var state = com.starksolution.registry.ModBlocks.HALL_OF_ARMOR.get().defaultBlockState();
                level.setBlock(pos, state, 2);
                level.setBlock(pos.above(), state.setValue(com.starksolution.block.HallOfArmorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
                SuitDefinition suit = TestSuits.suit(ids[i]);
                fill(level, pos, suit);
                level.addFreshEntity(com.starksolution.entity.SuitShellEntity.create(
                    level, suit, TestSuits.items(suit), new net.minecraft.world.phys.Vec3(i * 12 + 2.0, -60.0, 100.5), 180.0F, null, p.getUUID()
                ));
            }
        });
        at(3, () -> {
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        });
        for (int i = 0; i < ids.length; i++) {
            stand(30 + i * 20, i * 12 + 1.25, 97.6, 0.0F);
            shoot(48 + i * 20, "heads_" + ids[i]);
        }
    }

    static void fill(ServerLevel level, net.minecraft.core.BlockPos pos, SuitDefinition suit) {
        var hall = (com.starksolution.block.entity.HallOfArmorBlockEntity)level.getBlockEntity(pos);
        NonNullList<ItemStack> items = TestSuits.items(suit);
        for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            hall.rack().set(slot, items.get(com.starksolution.block.entity.SuitRack.index(slot)));
        }
    }

    private static void stand(int tick, double x, double z, float yaw) {
        server(tick, p -> p.teleportTo(p.serverLevel(), x, -60.6, z, yaw, 0.0F));
    }

    /** The advancements, half of them had, and the first line about the glasses. STARK_GALLERY=progress. */
    private static void progress() {
        server(5, p -> {
            for (String id : new String[]{"root", "titanium", "crude_workbench", "palladium", "reactor", "first_suit", "stark_workbench", "flight"}) {
                var advancement = p.server.getAdvancements().getAdvancement(com.starksolution.StarkSolution.id("armory/" + id));
                p.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria().forEach(c -> p.getAdvancements().award(advancement, c));
            }

            com.starksolution.gadget.Glasses.wear(p, com.starksolution.gadget.Gadget.SCAN_GLASSES.result());
            com.starksolution.gadget.Glasses.toggle(p);
        });
        shoot(560, "progress_lesson");
        at(565, () -> {
            MC.gui.getChat().clearMessages(true);
            var list = MC.player.connection.getAdvancements();
            MC.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(list));
            list.setSelectedTab(list.getAdvancements().get(com.starksolution.StarkSolution.id("armory/root")), true);
        });
        shoot(575, "progress_tree");
        at(576, () -> MC.screen.mouseDragged(MC.screen.width / 2.0, MC.screen.height / 2.0, 0, -230.0, 0.0));
        shoot(582, "progress_tree_2");
        at(583, () -> MC.screen.mouseDragged(MC.screen.width / 2.0, MC.screen.height / 2.0, 0, -230.0, 0.0));
        shoot(590, "progress_tree_3");
    }

    /** A deep pool: hovering, going up, forward and in a boost under water, seen from inside and outside. STARK_GALLERY=swim. */
    private static void swim() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            // The flat world ends at -64: the pool stands on the grass, with glass walls.
            net.minecraft.core.BlockPos.betweenClosed(-13, -60, 289, 13, -44, 441).forEach(pos -> {
                boolean wall = Math.abs(pos.getX()) == 13 || pos.getZ() == 289 || pos.getZ() == 441;
                p.serverLevel().setBlock(pos, (wall ? net.minecraft.world.level.block.Blocks.GLASS : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState(), 2 | 16);
            });
            p.teleportTo(p.serverLevel(), 0.5, -55.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_3"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        for (int t = 30; t <= 280; t += 10) {
            int now = t;
            at(t, () -> com.mojang.logging.LogUtils.getLogger().info("SWIM {} y {} speed {} flying {} inWater {} particles {}", now,
                String.format(java.util.Locale.ROOT, "%.2f", MC.player.getY()),
                String.format(java.util.Locale.ROOT, "%.2f", MC.player.position().distanceTo(new net.minecraft.world.phys.Vec3(MC.player.xo, MC.player.yo, MC.player.zo))),
                MC.player.getAbilities().flying, MC.player.isInWater(), MC.particleEngine.countParticles()));
        }

        view(12, CameraType.THIRD_PERSON_BACK, 20.0F);
        shoot(40, "1_hover_back");
        view(41, CameraType.THIRD_PERSON_FRONT, 0.0F);
        shoot(50, "2_hover_front");
        view(51, CameraType.FIRST_PERSON, 60.0F);
        shoot(60, "3_hover_feet");
        view(61, CameraType.THIRD_PERSON_BACK, 0.0F);
        hold(62, MC.options.keyJump, true);
        shoot(75, "4_up_back");
        hold(80, MC.options.keyJump, false);
        hold(81, MC.options.keyUp, true);
        shoot(105, "5_forward_back");
        view(106, CameraType.FIRST_PERSON, 0.0F);
        shoot(115, "6_forward_first");
        hold(116, MC.options.keySprint, true);
        view(117, CameraType.THIRD_PERSON_BACK, 0.0F);
        shoot(140, "7_boost_back");
        view(141, CameraType.THIRD_PERSON_FRONT, 0.0F);
        shoot(150, "8_boost_front");
        view(151, CameraType.FIRST_PERSON, 0.0F);
        shoot(160, "9_boost_first");
        hold(161, MC.options.keySprint, false);
        hold(161, MC.options.keyUp, false);
        // Up through the surface and out.
        hold(170, MC.options.keyJump, true);
        view(171, CameraType.THIRD_PERSON_BACK, 10.0F);
        shoot(215, "10_rising_back");
        shoot(250, "11_out_back");
        hold(260, MC.options.keyJump, false);
        shoot(280, "12_out_hover");
    }

    /** Repulsor shots under water: what the water looks like around them, and whether any water is gone. STARK_GALLERY=swimshot. */
    private static void swimShot() {
        server(1, p -> {
            p.getInventory().clearContent();
            p.serverLevel().setDayTime(6000L);
            p.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            net.minecraft.core.BlockPos.betweenClosed(-13, -60, 289, 13, -44, 341).forEach(pos -> {
                boolean wall = Math.abs(pos.getX()) == 13 || pos.getZ() == 289 || pos.getZ() == 341;
                p.serverLevel().setBlock(pos, (wall ? net.minecraft.world.level.block.Blocks.GLASS : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState(), 2 | 16);
            });
            p.teleportTo(p.serverLevel(), 0.5, -55.0, 295.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_3"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
        });
        for (int t : new int[]{20, 200}) {
            server(t, p -> {
                int[] count = {0};
                net.minecraft.core.BlockPos.betweenClosed(-12, -60, 290, 12, -44, 340).forEach(pos -> {
                    if (p.serverLevel().getFluidState(pos).isSource()) {
                        count[0]++;
                    }
                });
                com.mojang.logging.LogUtils.getLogger().info("SWIMSHOT water sources at {}: {}", p.serverLevel().getGameTime(), count[0]);
            });
        }

        view(10, CameraType.FIRST_PERSON, 0.0F);
        shoot(25, "1_before_first");
        at(30, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(true));
        shoot(50, "2_aiming_first");
        int t = 55;
        for (CameraType camera : new CameraType[]{CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_BACK}) {
            view(t, camera, 0.0F);
            String name = (3 + camera.ordinal()) + "_" + camera.name().toLowerCase(java.util.Locale.ROOT);
            for (int i = 0; i < 3; i++) {
                at(t + 15 + 10 * i, () -> net.minecraft.client.KeyMapping.click(MC.options.keyAttack.getKey()));
                shoot(t + 17 + 10 * i, name + "_shot" + (i + 1) + "_a");
                shoot(t + 21 + 10 * i, name + "_shot" + (i + 1) + "_b");
            }

            t += 55;
        }

        at(t, () -> com.starksolution.client.input.SuitKeys.REPULSOR.setDown(false));
        view(t + 2, CameraType.FIRST_PERSON, 0.0F);
        shoot(t + 30, "9_after_first");
    }

    /** The effects of 3.4 at night: take-off, dust, marks and light on the ground, water, a blast, rain, frost, a dive. STARK_GALLERY=fx. */
    private static void effects() {
        server(1, p -> {
            p.getInventory().clearContent();
            net.minecraft.server.level.ServerLevel level = p.serverLevel();
            level.setDayTime(18000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.getServer());
            level.setWeatherParameters(6000, 0, false, false);
            // Stone to burn, and a pool beyond it.
            net.minecraft.core.BlockPos.betweenClosed(-12, -61, 296, 12, -61, 345).forEach(pos -> level.setBlock(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2 | 16));
            net.minecraft.core.BlockPos.betweenClosed(-12, -63, 346, 12, -61, 420).forEach(pos -> level.setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2 | 16));
            p.teleportTo(level, 0.5, -60.0, 300.5, 0.0F, 0.0F);
            TestSuits.wear(p, TestSuits.suit("mark_42"), com.starksolution.recall.SuitPiece.BODY.toArray(new com.starksolution.recall.SuitPiece[0]));
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        });
        java.util.function.Consumer<String> lights = name -> com.mojang.logging.LogUtils.getLogger().info("FX {} lights near the suit: {}", name,
            net.minecraft.core.BlockPos.betweenClosedStream(MC.player.blockPosition().offset(-3, -3, -3), MC.player.blockPosition().offset(3, 3, 3))
                .filter(pos -> MC.level.getBlockState(pos).is(com.starksolution.registry.ModBlocks.SUIT_LIGHT.get())).count());
        view(10, CameraType.THIRD_PERSON_FRONT, 15.0F);
        server(20, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.setDeltaMovement(0.0, 0.25, 0.0);
            p.hurtMarked = true;
        });
        shoot(22, "01_takeoff");
        at(24, () -> lights.accept("takeoff"));
        view(30, CameraType.THIRD_PERSON_BACK, 25.0F);
        shoot(50, "02_hover_back");
        view(51, CameraType.THIRD_PERSON_FRONT, 20.0F);
        shoot(60, "03_hover_front");
        at(61, () -> lights.accept("hover"));
        view(62, CameraType.THIRD_PERSON_BACK, 20.0F);
        hold(63, MC.options.keyUp, true);
        shoot(80, "04_low_forward");
        hold(81, MC.options.keySprint, true);
        shoot(95, "05_boost");
        hold(100, MC.options.keySprint, false);
        hold(100, MC.options.keyUp, false);
        server(105, p -> p.teleportTo(p.serverLevel(), 0.5, -58.6, 372.5, 0.0F, 0.0F));
        view(106, CameraType.THIRD_PERSON_BACK, 25.0F);
        shoot(130, "06_water_hover");
        // Level, or forward would take it under the water.
        view(131, CameraType.THIRD_PERSON_BACK, -4.0F);
        hold(131, MC.options.keyUp, true);
        hold(140, MC.options.keySprint, true);
        shoot(152, "07_water_boost");
        view(153, CameraType.FIRST_PERSON, 50.0F);
        shoot(158, "08_water_boost_first");
        hold(159, MC.options.keySprint, false);
        hold(159, MC.options.keyUp, false);
        server(162, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -59.0, 310.5, 0.0F, 0.0F);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        });
        view(163, CameraType.THIRD_PERSON_FRONT, 15.0F);
        shoot(178, "09_landed_steam");
        server(185, p -> com.starksolution.ability.AbilityExplosions.detonate(p, p, new net.minecraft.world.phys.Vec3(0.5, -59.0, 322.5), 3.0F, 0.0F));
        view(184, CameraType.THIRD_PERSON_BACK, 10.0F);
        shoot(187, "10_blast");
        shoot(210, "11_blast_smoke");
        server(215, p -> {
            p.serverLevel().setWeatherParameters(0, 6000, true, false);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), 0.5, -57.0, 305.5, 0.0F, 0.0F);
        });
        view(216, CameraType.FIRST_PERSON, 0.0F);
        shoot(300, "12_rain_visor");
        view(301, CameraType.THIRD_PERSON_FRONT, 10.0F);
        shoot(310, "13_rain_steam");
        server(315, p -> {
            p.serverLevel().setWeatherParameters(6000, 0, false, false);
            p.teleportTo(p.serverLevel(), 0.5, 300.0, 305.5, 0.0F, 0.0F);
        });
        view(316, CameraType.FIRST_PERSON, 0.0F);
        shoot(470, "14_frost");
        server(475, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -54.0, 380.5, 0.0F, 30.0F);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.setDeltaMovement(0.0, -1.2, 0.0);
            p.hurtMarked = true;
        });
        view(476, CameraType.THIRD_PERSON_BACK, 30.0F);
        shoot(481, "15_splash");
        server(490, p -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        hold(492, MC.options.keyUp, true);
        shoot(505, "16_underwater_bubbles");
        hold(506, MC.options.keyUp, false);
        hold(507, MC.options.keyJump, true);
        view(508, CameraType.FIRST_PERSON, 0.0F);
        at(509, () -> com.mojang.logging.LogUtils.getLogger().info("FX dive y {} inWater {}", MC.player.getY(), MC.player.isInWater()));
        hold(535, MC.options.keyJump, false);
        shoot(538, "17_out_visor");
        view(545, CameraType.THIRD_PERSON_FRONT, 10.0F);
        shoot(552, "18_drips");
    }

    private static void script() {
        String wanted = System.getenv("STARK_GALLERY");
        if ("demo".equals(wanted)) {
            Demo.script();
            return;
        }

        if ("plume".equals(wanted)) {
            Demo.plume();
            return;
        }

        if ("jets".equals(wanted)) {
            Demo.jets();
            return;
        }

        if ("fx".equals(wanted)) {
            effects();
            return;
        }

        if (TogetherSeen.ON) {
            TogetherSeen.script();
            return;
        }

        if (SHOW) {
            Showreel.script(wanted);
            return;
        }

        if ("aimfly".equals(wanted)) {
            aimFly();
            return;
        }

        if ("swimshot".equals(wanted)) {
            swimShot();
            return;
        }

        if ("swim".equals(wanted)) {
            swim();
            return;
        }

        if ("hands".equals(wanted)) {
            hands();
            return;
        }

        if ("glow".equals(wanted)) {
            glow();
            return;
        }

        if ("doors".equals(wanted)) {
            Showreel.doors();
            return;
        }

        if ("walkin".equals(wanted)) {
            Showreel.walkIn();
            return;
        }

        if ("nanolook".equals(wanted)) {
            nanolook();
            return;
        }

        if ("modlist".equals(wanted)) {
            at(60, () -> MC.setScreen(new net.minecraftforge.client.gui.ModListScreen(null)));
            at(70, () -> {
                if (!(MC.screen instanceof net.minecraftforge.client.gui.ModListScreen screen)) {
                    return;
                }

                screen.children().stream().filter(net.minecraftforge.client.gui.widget.ModListWidget.class::isInstance).map(net.minecraftforge.client.gui.widget.ModListWidget.class::cast)
                    .flatMap(list -> list.children().stream()).filter(entry -> entry.getInfo().getModId().equals("starkarmory")).findFirst().ifPresent(screen::setSelected);
            });
            shoot(85, "modlist");
            return;
        }

        if ("repairfour".equals(wanted)) {
            repairFour();
            return;
        }

        if ("note28".equals(wanted)) {
            note28();
            return;
        }

        if ("mechview".equals(wanted)) {
            mechView();
            return;
        }

        if ("mech".equals(wanted)) {
            mechHands();
            return;
        }

        if ("keys".equals(wanted)) {
            keyTable();
            return;
        }

        if ("flames".equals(wanted)) {
            flames();
            return;
        }

        if ("aim".equals(wanted)) {
            aim();
            return;
        }

        if ("hall".equals(wanted)) {
            hall();
            return;
        }

        if ("shapes".equals(wanted)) {
            shapes();
            return;
        }

        if ("guards".equals(wanted)) {
            guards();
            return;
        }

        if ("troops".equals(wanted)) {
            troops();
            return;
        }

        if ("acheron".equals(wanted)) {
            acheron();
            return;
        }

        if ("factory".equals(wanted)) {
            factory();
            return;
        }

        if ("plans".equals(wanted)) {
            plans();
            return;
        }

        if ("islands".equals(wanted)) {
            islands();
            return;
        }

        if ("engines".equals(wanted)) {
            engines();
            return;
        }

        if ("partyhome".equals(wanted)) {
            partyHome();
            return;
        }

        if ("suitlist".equals(wanted)) {
            suitList();
            return;
        }

        if ("plan".equals(wanted)) {
            plan();
            return;
        }

        if ("land".equals(wanted) || "land_factory".equals(wanted)) {
            land("land".equals(wanted));
            return;
        }

        if ("outposts".equals(wanted)) {
            outposts();
            return;
        }

        if ("wash".equals(wanted)) {
            wash();
            return;
        }

        if ("visor_base".equals(wanted)) {
            visorBase();
            return;
        }

        if ("glasses_keys".equals(wanted)) {
            glassesKeys();
            return;
        }

        if ("glasses".equals(wanted)) {
            glasses();
            return;
        }

        if ("assistant".equals(wanted)) {
            assistant();
            return;
        }

        if ("progress".equals(wanted)) {
            progress();
            return;
        }

        if ("menu".equals(wanted)) {
            menu();
            return;
        }

        if ("everything".equals(wanted)) {
            everything();
            return;
        }

        if ("guide".equals(wanted)) {
            guide();
            return;
        }

        if ("carousel".equals(wanted)) {
            carousel();
            return;
        }

        if ("row".equals(wanted)) {
            platformRow();
            return;
        }

        if ("platform".equals(wanted)) {
            platform();
            return;
        }

        if ("boost".equals(wanted)) {
            boost();
            return;
        }

        if ("brake".equals(wanted)) {
            brake();
            return;
        }

        if ("options".equals(wanted)) {
            at(10, () -> MC.setScreen(new net.minecraft.client.gui.screens.OptionsScreen(null, MC.options)));
            shoot(10, "options_game");
            at(18, () -> MC.setScreen(new com.starksolution.client.screen.OptionsScreen(null)));
            shoot(18, "options_mod");
            at(26, () -> MC.setScreen(null));
            return;
        }

        if ("turn".equals(wanted)) {
            turn();
            return;
        }

        if ("partial".equals(wanted)) {
            partial();
            return;
        }

        if ("fuse".equals(wanted)) {
            fuse();
            return;
        }

        if ("flight".equals(wanted)) {
            flight();
            return;
        }

        if ("gather".equals(wanted)) {
            gather();
            return;
        }
        if ("chest".equals(wanted)) {
            chest();
            return;
        }
        if ("helmet".equals(wanted)) {
            helmet();
            return;
        }

        if ("gadgets".equals(wanted)) {
            gadgets();
            return;
        }

        if ("blocks".equals(wanted)) {
            reactorBlocks();
            return;
        }

        if ("reactor".equals(wanted)) {
            reactor();
            return;
        }

        if ("heads".equals(wanted)) {
            heads();
            return;
        }

        if ("chat".equals(wanted)) {
            // Through the real chat, from the client to the server and back.
            at(5, () -> MC.options.hideGui = false);
            server(10, p -> {
                net.minecraft.core.BlockPos pos = p.blockPosition().offset(3, 0, 6);
                p.serverLevel().setBlock(pos, com.starksolution.registry.ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
                var hall = (com.starksolution.block.entity.HallOfArmorBlockEntity)p.level().getBlockEntity(pos);
                var data = com.starksolution.armory.ArmorySavedData.get(p.server);
                data.hallOwner(net.minecraft.core.GlobalPos.of(p.level().dimension(), pos), p.getUUID(), false);
                var record = data.create(UUID.randomUUID(), p.getUUID(), com.starksolution.suit.ModSuits.MARK_42);
                var items = TestSuits.items(com.starksolution.suit.ModSuits.MARK_42);
                for (var slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                    ItemStack stack = items.get(com.starksolution.block.entity.SuitRack.index(slot));
                    com.starksolution.armory.SuitIds.stamp(stack, record.id());
                    hall.rack().set(slot, stack);
                }

                record.setHall(p.level().dimension(), pos, hall.rack().stacks());
            });
            at(30, () -> MC.player.connection.sendChat("Ciao a tutti"));
            at(35, () -> MC.player.connection.sendChat("Jarvis, stato"));
            at(40, () -> MC.player.connection.sendChat("Jarvis, chiamami l'armatura mark 42"));
            at(45, () -> MC.player.connection.sendChat("jarvis house party"));
            shoot(60, "chat_answer");
            at(130, () -> MC.player.connection.sendChat("jarvis aiuto"));
            shoot(140, "chat_help");
            return;
        }

        if ("deposit".equals(wanted)) {
            at(20, () -> MC.setScreen(new com.starksolution.client.screen.DepositScreen(java.util.List.of(
                new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_3", 4, 620, 400, true, net.minecraft.network.chat.Component.empty(), 7300),
                new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_6", 4, 1000, 1000, true, net.minecraft.network.chat.Component.empty()),
                new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_42", 2, 0, 900, false, net.minecraft.network.chat.Component.empty()),
                new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_4", 2, 0, 0, false, net.minecraft.network.chat.Component.translatable("screen.starkarmory.deposit.at", 120, 64, -340)),
                new com.starksolution.armory.SuitDeposit.Line(UUID.randomUUID(), "mark_7", 1, 0, 0, false, net.minecraft.network.chat.Component.translatable("screen.starkarmory.deposit.held", "Rhodey"))
            ), 900, 2100)));
            shoot(20, "deposit");
            return;
        }

        if ("sound".equals(wanted)) {
            sound();
            return;
        }

        if ("creative".equals(wanted)) {
            creative();
            return;
        }

        if (wanted != null && !wanted.isBlank()) {
            gallery(wanted.trim().split("[ ,]+"));
            return;
        }

        server(1, p -> {
            p.getInventory().clearContent();
            ServerLevel level = p.serverLevel();
            level.setDayTime(6000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        });
        // 1. Dressing, seen from the front.
        view(5, CameraType.THIRD_PERSON_FRONT, 5.0F);
        dress(10);
        for (int t : new int[]{7, 12, 17, 23, 29, 33, 45}) {
            shoot(10 + t, String.format("1_dress_%02d", t));
        }

        // 2. The same on one's own arm.
        view(60, CameraType.FIRST_PERSON, 0.0F);
        dress(65);
        for (int t : new int[]{12, 15, 18, 21, 24}) {
            shoot(65 + t, "2_first_person_" + t);
        }

        shoot(65 + 45, "2_first_person_done");
        // 3. Aiming, first and third person, then the shot.
        ability(115, "repulsor", true);
        shoot(120, "3_aim_start");
        shoot(142, "3_aim_charged");
        server(143, AbilityManager::fireAimed);
        shoot(145, "3_aim_recoil");
        view(146, CameraType.THIRD_PERSON_FRONT, -8.0F);
        shoot(172, "3_aim_front");
        ability(174, "repulsor", false);
        // 4. Weapons out of the hand.
        ability(185, "nano_blades", true);
        shoot(188, "4_blade_growing");
        shoot(198, "4_blade");
        ability(210, "nano_shield", true);
        shoot(222, "4_shield");
        ability(225, "nano_blades", true);
        ability(226, "nano_shield", true);
        ability(240, "nano_cannon", true);
        shoot(245, "4_cannon_growing");
        shoot(252, "4_cannon");
        // 5. Undressing.
        view(270, CameraType.THIRD_PERSON_FRONT, 5.0F);
        server(275, p -> {
            NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
            for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
                items.set(com.starksolution.block.entity.SuitRack.index(slot), p.getItemBySlot(slot));
            }

            DeliveryManager.start(new NanoStowDelivery(p.serverLevel(), UUID.randomUUID(), p, items));
        });
        for (int t : new int[]{5, 9, 13, 17, 21}) {
            shoot(275 + t, String.format("5_undress_%02d", t));
        }

        // 6. The Legion: on the ground, aiming, in flight.
        view(310, CameraType.THIRD_PERSON_FRONT, 12.0F);
        server(311, p -> {
            strip(p);
            TestSuits.wear(p, TestSuits.suit("mark_3"), SuitPiece.BODY.toArray(new SuitPiece[0]));
            String[] suits = {"mark_7", "mark_17", "mark_21", "mark_33", "mark_42", "mark_45", "mark_22", "mark_16",
                "mark_30", "mark_36", "mark_39", "mark_41", "mark_49", "iron_patriot", "space_armor", "thorbuster"};
            for (int i = 0; i < suits.length; i++) {
                SuitDefinition suit = TestSuits.suit(suits[i]);
                Vec3 at = p.position().add(i % 8 * 2 - 7, 6.0, -6.0 - i / 8 * 3);
                SuitShellEntity shell = SuitShellEntity.create(p.serverLevel(), suit, TestSuits.items(suit), at, 0.0F, null, p.getUUID());
                p.serverLevel().addFreshEntity(shell);
                shell.follow(i);
            }
        });
        shoot(325, "6_legion_landing");
        shoot(390, "6_legion_ground");
        ability(392, "repulsor", true);
        shoot(425, "6_legion_aims");
        ability(428, "repulsor", false);
        at(440, () -> MC.options.keyUp.setDown(true));
        shoot(452, "6_legion_walks");
        server(453, p -> p.teleportTo(p.getX(), p.getY() + 25.0, p.getZ()));
        at(457, () -> {
            MC.player.getAbilities().flying = true;
            MC.player.onUpdateAbilities();
        });
        view(481, CameraType.THIRD_PERSON_BACK, 10.0F);
        shoot(500, "6_legion_flies");
        for (int t = 501; t < 520; t++) {
            at(t, () -> MC.player.setYRot(MC.player.getYRot() + 4.0F));
        }

        shoot(514, "6_legion_turns");
        at(520, () -> MC.options.keyUp.setDown(false));
        view(521, CameraType.THIRD_PERSON_FRONT, 5.0F);
        shoot(550, "6_legion_hovers");
        // 7. A called suit: open in front, then shutting around the pilot.
        server(552, p -> {
            p.serverLevel().getEntitiesOfClass(SuitShellEntity.class, p.getBoundingBox().inflate(120.0)).forEach(SuitShellEntity::discard);
            strip(p);
            p.teleportTo(p.getX(), p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()), p.getZ());
        });
        at(556, () -> {
            MC.player.getAbilities().flying = false;
            MC.player.setYRot(0.0F);
        });
        view(557, CameraType.FIRST_PERSON, 8.0F);
        String[] called = {"mark_7", "mark_3", "mark_17"};
        server(565, p -> {
            for (int i = 0; i < called.length; i++) {
                Vec3 at = p.position().add(i == 0 ? 0.0 : i * 4.0 - 6.0, 0.0, 3.2);
                SuitDefinition suit = TestSuits.suit(called[i]);
                SuitShellEntity shell = SuitShellEntity.create(p.serverLevel(), suit, TestSuits.items(suit), at, 0.0F, null, p.getUUID());
                p.serverLevel().addFreshEntity(shell);
            }
        });
        shoot(580, "7_called_shut");
        server(582, p -> p.serverLevel().getEntitiesOfClass(SuitShellEntity.class, p.getBoundingBox().inflate(12.0)).forEach(s -> s.openFor(p)));
        shoot(594, "7_called_opening");
        shoot(606, "7_called_open");
        view(607, CameraType.THIRD_PERSON_BACK, 5.0F);
        server(610, p -> p.teleportTo(p.getX(), p.getY(), p.getZ() + 3.2));
        shoot(614, "7_called_closing");
        shoot(618, "7_called_closing_2");
        shoot(640, "7_called_on");
        // 8. The last ten: hammer and nanites, helmet, drones, both hands, a mech without an arm, a suit piloted from afar.
        put(645, "mark_50");
        view(646, CameraType.THIRD_PERSON_FRONT, 5.0F);
        ability(655, "nano_hammer", true);
        shoot(660, "8_hammer");
        shoot(664, "8_hammer_swing");
        view(668, CameraType.FIRST_PERSON, 5.0F);
        shoot(672, "8_nanites_hud");
        put(676, "mark_46");
        view(677, CameraType.THIRD_PERSON_FRONT, 5.0F);
        server(684, p -> com.starksolution.suit.SuitActions.handle(p, com.starksolution.network.KeyAction.FACEPLATE));
        shoot(690, "8_helmet_moving");
        shoot(702, "8_helmet_open");
        put(705, "mark_49");
        view(706, CameraType.THIRD_PERSON_BACK, 5.0F);
        ability(712, "drone_cannon", true);
        shoot(726, "8_drones");
        shoot(738, "8_drones_joined");
        put(750, "mark_47");
        view(751, CameraType.THIRD_PERSON_FRONT, 5.0F);
        ability(757, "twin_pulse", true);
        shoot(764, "8_twin_pulse");
        server(775, p -> {
            strip(p);
            com.starksolution.entity.MechEntity mech = com.starksolution.entity.MechEntity.create(
                p.serverLevel(), TestSuits.suit("mark_48"), TestSuits.items(TestSuits.suit("mark_48")), p.position(), 0.0F, null, p.getUUID()
            );
            p.serverLevel().addFreshEntity(mech);
            mech.enter(p);
        });
        view(776, CameraType.THIRD_PERSON_BACK, 5.0F);
        ability(790, "arm_rocket", true);
        shoot(794, "8_arm_leaves");
        shoot(804, "8_arm_away");
        ability(850, "mech_flight", true);
        at(852, () -> {
            MC.player.setXRot(-35.0F);
            MC.options.keyUp.setDown(true);
        });
        shoot(880, "8_mech_flies");
        at(881, () -> MC.options.keyUp.setDown(false));
        shoot(900, "8_mech_hovers");
        server(905, p -> {
            strip(p);
            p.teleportTo(p.getX(), p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()), p.getZ());
        });
        at(906, () -> MC.player.setXRot(10.0F));
        // A tower tells the far place from this one: 1200 blocks away, well out of the loaded world.
        server(915, p -> {
            SuitDefinition suit = TestSuits.suit("mark_47");
            Vec3 far = p.position().add(1200.0, 3.0, 0.0);
            net.minecraft.core.BlockPos base = net.minecraft.core.BlockPos.containing(far).south(10);
            p.serverLevel().getChunk(base);
            for (int i = -3; i < 8; i++) {
                p.serverLevel().setBlockAndUpdate(base.above(i), net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState());
            }

            UUID id = UUID.randomUUID();
            NonNullList<ItemStack> items = TestSuits.items(suit);
            SuitShellEntity shell = SuitShellEntity.create(p.serverLevel(), suit, items, far, 0.0F, id, p.getUUID());
            p.serverLevel().getChunk(net.minecraft.core.BlockPos.containing(far));
            p.serverLevel().addFreshEntity(shell);
            com.starksolution.armory.ArmorySavedData.get(p.server).create(id, p.getUUID(), suit)
                .setShell(shell.getUUID(), p.serverLevel().dimension(), shell.blockPosition(), items);
            com.starksolution.protocol.RemotePilot.start(p, id);
        });
        shoot(990, "8_remote_far");
        at(991, () -> MC.options.keyUp.setDown(true));
        shoot(1010, "8_remote_moves");
        at(1011, () -> MC.options.keyUp.setDown(false));
        server(1012, p -> com.starksolution.StarkSolution.LOGGER.info("REMOTE piloting={} body={} eyes={}",
            com.starksolution.protocol.RemotePilot.isPiloting(p), p.position(), com.starksolution.protocol.RemotePilot.eyes(p).position()));
        server(1014, p -> com.starksolution.protocol.RemotePilot.stop(p, true));
        shoot(1050, "8_remote_back");
        server(1099, p -> com.starksolution.StarkSolution.LOGGER.info("REMOTE back at {}", p.position()));
        shoot(1100, "8_remote_home");
    }

    private static void put(int tick, String id) {
        server(tick, p -> {
            strip(p);
            TestSuits.wear(p, TestSuits.suit(id), SuitPiece.BODY.toArray(new SuitPiece[0]));
        });
    }

    /** Five platforms along X and two along Z, a walk with the arms behind, a change of suits, a landing, the panels. */
    private static void platformRow() {
        net.minecraft.core.BlockPos first = new net.minecraft.core.BlockPos(0, -61, 0);
        server(1, p -> {
            net.minecraft.server.level.ServerLevel level = p.serverLevel();
            for (int i = 0; i < 7; i++) {
                net.minecraft.core.BlockPos middle = i < 5 ? first.offset(3 * i, 0, 0) : first.offset(6, 0, 6 + 3 * (i - 5));
                com.starksolution.registry.ModBlocks.DRESSING_PLATFORM.get().build(level, middle, net.minecraft.core.Direction.from2DDataValue(i));
                rowModule(p, middle).energy().set(com.starksolution.block.entity.DressingPlatformBlockEntity.CAPACITY);
            }

            rowSuit(p, first, "mark_3");
            rowModule(p, first).rename("Officina");
            rowModule(p, first.offset(6, 0, 6)).rename("Tetto");
            rowModule(p, first).setOwner(p.getUUID());
            rowModule(p, first.offset(6, 0, 6)).setOwner(p.getUUID());
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(level, 6.5, -51.0, 9.5, 180.0F, 62.0F);
        });
        at(2, () -> MC.options.hideGui = true);
        view(20, CameraType.FIRST_PERSON, 62.0F);
        shoot(26, "row_rest");
        server(28, p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), 0.0, -60.0, 0.5, -90.0F, 20.0F);
        });
        view(29, CameraType.THIRD_PERSON_BACK, 25.0F);
        // Walked with the keys, up and down: the platform follows, it does not lead.
        hold(32, MC.options.keyUp, true);
        for (int turn = 0; turn < 4; turn++) {
            float yaw = turn % 2 == 0 ? 90.0F : -90.0F;
            at(82 + turn * 46, () -> MC.player.setYRot(yaw));
        }

        for (int t = 32; t <= 246; t += 6) {
            int tick = t;
            server(t, p -> {
                var row = rowModule(p, first);
                com.mojang.logging.LogUtils.getLogger().info("ROW WALK tick {} x {} arms {} working {} at {} pieces {}", tick, String.format("%.2f", p.getX()), String.format("%.2f", row.carriage().x),
                    row.working(), row.elapsed(0.0F), Integer.toBinaryString(com.starksolution.dressing.Fitter.on(p, TestSuits.suit("mark_3"))));
            });
        }

        hold(248, MC.options.keyUp, false);
        for (int t = 40; t <= 61; t += 7) {
            shoot(t, String.format("row_walk_%03d", t));
        }

        server(252, p -> {
            rowSuit(p, first.offset(3, 0, 0), "mark_6");
            p.teleportTo(p.serverLevel(), 6.5, -60.0, 0.5, 0.0F, 20.0F);
            rowModule(p, first).wish(p, first.offset(3, 0, 0));
        });
        view(254, CameraType.THIRD_PERSON_FRONT, 15.0F);
        for (int t = 290; t <= 420; t += 26) {
            shoot(t, String.format("row_swap_%03d", t));
        }

        server(450, p -> {
            p.teleportTo(p.serverLevel(), 6.5, -59.0, 13.5, 180.0F, 25.0F);
            NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_7"));
            rowModule(p, first.offset(6, 0, 6)).receive(items);
        });
        view(451, CameraType.FIRST_PERSON, 25.0F);
        for (int t = 462; t <= 492; t += 10) {
            shoot(t, String.format("row_land_%03d", t));
        }

        at(500, () -> MC.options.hideGui = false);
        // The level answers only on its own thread.
        Object[] seen = new Object[2];
        server(495, p -> {
            seen[0] = com.starksolution.network.PlatformInfoPacket.of(rowModule(p, first), p);
            seen[1] = new com.starksolution.network.PlatformChoicePacket(java.util.List.of(), com.starksolution.dressing.PlatformBook.get(p.server).placesFor(p));
        });
        at(503, () -> {
            com.starksolution.client.screen.PlatformScreen.show((com.starksolution.network.PlatformInfoPacket)seen[0]);
            shot = "row_panel";
        });
        at(512, () -> {
            MC.setScreen(com.starksolution.client.screen.PickScreen.platforms((com.starksolution.network.PlatformChoicePacket)seen[1]));
            shot = "row_pick";
        });
        at(520, () -> {
            MC.setScreen(null);
            com.starksolution.client.screen.AssistantScreen.open(null);
            shot = "row_tablet";
        });
    }

    private static com.starksolution.block.entity.DressingPlatformBlockEntity rowModule(ServerPlayer p, net.minecraft.core.BlockPos middle) {
        return (com.starksolution.block.entity.DressingPlatformBlockEntity)p.serverLevel().getBlockEntity(middle);
    }

    private static void rowSuit(ServerPlayer p, net.minecraft.core.BlockPos middle, String suit) {
        NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit(suit));
        for (EquipmentSlot slot : com.starksolution.block.entity.SuitRack.SLOTS) {
            rowModule(p, middle).rack().set(slot, items.get(com.starksolution.block.entity.SuitRack.index(slot)));
        }
    }
}
