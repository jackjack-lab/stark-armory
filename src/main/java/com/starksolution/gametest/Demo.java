package com.starksolution.gametest;

import com.starksolution.client.input.SuitKeys;
import com.starksolution.recall.SuitPiece;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Development only: what 3.4 changes, shown live and slowly with a line of text for each part, then the game is left to the player
 * (STARK_GALLERY=demo STARK_STAY=1). The same ground as the "fx" scene: stone, sand, and a long pool, at night.
 */
final class Demo {
    private static final Minecraft MC = Minecraft.getInstance();

    private Demo() {
    }

    private static void say(int tick, String text) {
        VisualCheck.at(tick, () -> {
            MC.gui.getChat().addMessage(Component.literal("\u00a7b[3.4]\u00a7r " + text));
            MC.gui.setOverlayMessage(Component.literal(text), false);
        });
    }

    private static void wear(ServerPlayer p, String suit) {
        p.getInventory().clearContent();
        TestSuits.wear(p, TestSuits.suit(suit), SuitPiece.BODY.toArray(new SuitPiece[0]));
    }

    private static void fly(ServerPlayer p, boolean on) {
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = on;
        p.onUpdateAbilities();
    }

    static void script() {
        VisualCheck.server(1, p -> {
            ServerLevel level = p.serverLevel();
            level.setDayTime(18000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.getServer());
            level.setWeatherParameters(6000, 0, false, false);
            BlockPos.betweenClosed(-14, -61, 290, 14, -61, 329).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2 | 16));
            BlockPos.betweenClosed(-14, -61, 330, 14, -61, 345).forEach(pos -> level.setBlock(pos, Blocks.SAND.defaultBlockState(), 2 | 16));
            BlockPos.betweenClosed(-14, -63, 346, 14, -61, 500).forEach(pos -> level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2 | 16));
            p.teleportTo(level, 0.5, -60.0, 300.5, 0.0F, 0.0F);
            wear(p, "mark_42");
            fly(p, false);
        });
        say(10, "Demo della 3.4 con le shader. Guarda e basta: alla fine i comandi passano a te.");
        VisualCheck.view(10, CameraType.THIRD_PERSON_FRONT, 15.0F);

        // Take-off and hover over stone.
        say(70, "Decollo: lampo sotto i piedi, anello di polvere, luce vera sul terreno.");
        VisualCheck.server(100, p -> {
            fly(p, true);
            p.setDeltaMovement(0.0, 0.25, 0.0);
            p.hurtMarked = true;
        });
        VisualCheck.shoot(103, "demo_01_takeoff");
        say(160, "In volo basso la fiamma illumina la pietra e lascia bruciature che poi svaniscono.");
        VisualCheck.view(180, CameraType.THIRD_PERSON_BACK, 30.0F);
        VisualCheck.shoot(230, "demo_02_hover");

        // Forward, then boost over sand.
        say(250, "Avanti e poi turbo: getto lungo e trasparente come un jet in postbruciatore, con tante celle luminose. Sulla sabbia alza polvere del suo colore.");
        VisualCheck.view(260, CameraType.THIRD_PERSON_BACK, 20.0F);
        VisualCheck.hold(270, MC.options.keyUp, true);
        VisualCheck.hold(300, MC.options.keySprint, true);
        VisualCheck.shoot(318, "demo_03_boost");
        VisualCheck.hold(330, MC.options.keySprint, false);
        VisualCheck.hold(330, MC.options.keyUp, false);

        // Over the water.
        VisualCheck.server(345, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -58.6, 352.5, 0.0F, 0.0F);
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
        });
        say(345, "Sull'acqua: il getto scava spruzzi e vapore, dietro resta una scia di schiuma.");
        VisualCheck.view(346, CameraType.THIRD_PERSON_FRONT, 15.0F);
        // Palms up over the water: the water around stays water.
        VisualCheck.at(352, () -> SuitKeys.REPULSOR.setDown(true));
        VisualCheck.shoot(372, "demo_04a_palms_over_water");
        VisualCheck.at(374, () -> KeyMapping.click(MC.options.keyAttack.getKey()));
        VisualCheck.at(380, () -> SuitKeys.REPULSOR.setDown(false));
        VisualCheck.view(382, CameraType.THIRD_PERSON_BACK, -4.0F);
        VisualCheck.hold(390, MC.options.keyUp, true);
        VisualCheck.hold(420, MC.options.keySprint, true);
        VisualCheck.shoot(440, "demo_04_water_boost");
        VisualCheck.view(450, CameraType.FIRST_PERSON, 50.0F);
        VisualCheck.hold(480, MC.options.keySprint, false);
        VisualCheck.hold(480, MC.options.keyUp, false);

        // Landing.
        VisualCheck.server(500, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -58.0, 306.5, 0.0F, 0.0F);
            p.setDeltaMovement(Vec3.ZERO);
            fly(p, false);
        });
        say(500, "Atterraggio: gli stivali ancora caldi fumano per qualche secondo.");
        VisualCheck.view(501, CameraType.THIRD_PERSON_FRONT, 15.0F);
        VisualCheck.shoot(540, "demo_05_landed");

        // A blast in front.
        say(590, "Esplosione: lampo, fumo, scintille e per un attimo illumina tutto intorno.");
        VisualCheck.view(600, CameraType.THIRD_PERSON_BACK, 10.0F);
        VisualCheck.server(630, p -> com.starksolution.ability.AbilityExplosions.detonate(p, p, new Vec3(0.5, -59.0, 318.5), 3.0F, 0.0F));
        VisualCheck.shoot(632, "demo_06_blast");

        // Palms.
        say(700, "Repulsori: il palmo si accende e illumina mentre carica, ogni colpo fa un lampo.");
        VisualCheck.view(710, CameraType.FIRST_PERSON, 5.0F);
        VisualCheck.at(720, () -> SuitKeys.REPULSOR.setDown(true));
        VisualCheck.shoot(750, "demo_07_palm");
        VisualCheck.at(770, () -> KeyMapping.click(MC.options.keyAttack.getKey()));
        VisualCheck.shoot(772, "demo_08_shot");
        VisualCheck.at(800, () -> KeyMapping.click(MC.options.keyAttack.getKey()));
        VisualCheck.view(830, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.at(870, () -> KeyMapping.click(MC.options.keyAttack.getKey()));
        VisualCheck.at(900, () -> SuitKeys.REPULSOR.setDown(false));

        // Rain.
        VisualCheck.server(920, p -> {
            p.serverLevel().setWeatherParameters(0, 6000, true, false);
            fly(p, true);
            p.teleportTo(p.serverLevel(), 0.5, -57.0, 305.5, 0.0F, 0.0F);
        });
        say(920, "Pioggia: la corazza calda fuma.");
        VisualCheck.view(930, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.shoot(1090, "demo_10_rain_steam");

        // Cold, high up.
        VisualCheck.server(1110, p -> {
            p.serverLevel().setWeatherParameters(6000, 0, false, false);
            p.teleportTo(p.serverLevel(), 0.5, 300.0, 305.5, 0.0F, 0.0F);
        });
        say(1110, "In alta quota fa freddo: la brina copre piano piano la corazza, e scendendo si scioglie.");
        VisualCheck.view(1111, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.shoot(1280, "demo_11_frost");

        // Dive.
        VisualCheck.server(1290, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -54.0, 400.5, 0.0F, 30.0F);
            fly(p, false);
            p.setDeltaMovement(0.0, -1.2, 0.0);
            p.hurtMarked = true;
        });
        say(1290, "Tuffo: schizzo all'entrata.");
        VisualCheck.view(1291, CameraType.THIRD_PERSON_BACK, 30.0F);
        VisualCheck.shoot(1297, "demo_12_splash");
        VisualCheck.server(1310, p -> fly(p, true));
        VisualCheck.hold(1312, MC.options.keyUp, true);
        VisualCheck.shoot(1335, "demo_13_under_water");
        VisualCheck.hold(1340, MC.options.keyUp, false);
        VisualCheck.view(1342, CameraType.FIRST_PERSON, 0.0F);
        VisualCheck.hold(1345, MC.options.keyJump, true);
        VisualCheck.hold(1380, MC.options.keyJump, false);
        say(1382, "Fuori dall'acqua la tuta gocciola e con le shader resta lucida finché è bagnata.");
        VisualCheck.view(1395, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.shoot(1430, "demo_15_drips");

        // Sunset with a nanotech suit, looking west.
        VisualCheck.server(1480, p -> {
            p.serverLevel().setDayTime(12600L);
            wear(p, "mark_85");
            fly(p, true);
            p.teleportTo(p.serverLevel(), 0.5, -57.0, 338.5, -90.0F, 0.0F);
        });
        say(1480, "Tramonto: con le shader le tute contano come armatura di ferro e brillano come metallo. Le luci si vedono di più col buio.");
        VisualCheck.view(1490, CameraType.THIRD_PERSON_FRONT, 5.0F);
        VisualCheck.shoot(1560, "demo_16_sunset_shine");
        VisualCheck.view(1580, CameraType.THIRD_PERSON_BACK, 5.0F);
        VisualCheck.shoot(1640, "demo_17_sunset_back");

        // By day, close: the shine of the plates, and the arms open in hover with nothing of the skin coming out.
        VisualCheck.server(1650, p -> {
            p.serverLevel().setDayTime(6000L);
            wear(p, "mark_42");
            fly(p, true);
            p.teleportTo(p.serverLevel(), 0.5, -57.0, 320.5, 180.0F, 0.0F);
        });
        say(1650, "Di giorno, da vicino: piastre lucide, e con le braccia aperte in hover la pelle non spunta più.");
        VisualCheck.view(1652, CameraType.THIRD_PERSON_FRONT, 0.0F);
        VisualCheck.shoot(1675, "demo_18_day_shine");
        VisualCheck.view(1676, CameraType.THIRD_PERSON_BACK, 20.0F);
        VisualCheck.shoot(1690, "demo_19_day_back");

        say(1700, "Ora tocca a te: sei in creativa con la tuta addosso. /time set night per la notte, /weather rain per la pioggia. Ogni effetto si spegne da Opzioni > Stark Solution > Effetti...");
        VisualCheck.at(1705, () -> {
            for (KeyMapping key : new KeyMapping[]{MC.options.keyUp, MC.options.keySprint, MC.options.keyJump, SuitKeys.REPULSOR}) {
                key.setDown(false);
            }
        });
    }

    /** The jets from the side, in hover and in turbo, by night and by day, then frost high up: STARK_GALLERY=jets. */
    /** The afterburner of one nozzle with a shader pack: held in turbo, seen from the side, from below and three quarters, by night and by day; then in real flight. */
    static void plume() {
        VisualCheck.server(1, p -> {
            ServerLevel level = p.serverLevel();
            level.setDayTime(18000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.getServer());
            level.setWeatherParameters(6000, 0, false, false);
            BlockPos.betweenClosed(-14, -61, 290, 14, -61, 560).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2 | 16));
            level.setBlock(new BlockPos(-3, -60, 301), Blocks.GOLD_BLOCK.defaultBlockState(), 2 | 16);
            p.teleportTo(level, 0.5, -54.0, 300.5, 0.0F, 0.0F);
            wear(p, "mark_42");
            fly(p, true);
        });
        VisualCheck.view(5, CameraType.THIRD_PERSON_BACK, 0.0F);
        VisualCheck.at(20, () -> com.starksolution.client.plume.PlumeTuner.hold("turbo"));
        // The nozzle drawn the new way is on the side of +x while facing +z.
        Showreel.cam(22, 34, Showreel.ME, new Vec3(0.0, -0.4, 3.0), new Vec3(0.0, -0.4, 3.0), Showreel.ME, new Vec3(0.0, -0.8, 0.0), new Vec3(0.0, -0.8, 0.0), 60, 60);
        VisualCheck.shoot(30, "plume_0_front_night");
        Showreel.cam(34, 70, Showreel.ME, new Vec3(2.4, -0.6, 0.2), new Vec3(2.4, -0.6, 0.2), Showreel.ME, new Vec3(0.0, -1.1, 0.0), new Vec3(0.0, -1.1, 0.0), 60, 60);
        VisualCheck.shoot(40, "plume_1_side_night");
        Showreel.cam(70, 110, Showreel.ME, new Vec3(0.6, -4.2, 0.5), new Vec3(0.6, -4.2, 0.5), Showreel.ME, new Vec3(0.15, -0.5, 0.0), new Vec3(0.15, -0.5, 0.0), 60, 60);
        VisualCheck.shoot(85, "plume_2_below_night");
        Showreel.cam(110, 150, Showreel.ME, new Vec3(2.0, -2.2, 1.8), new Vec3(2.0, -2.2, 1.8), Showreel.ME, new Vec3(0.0, -1.0, 0.0), new Vec3(0.0, -1.0, 0.0), 60, 60);
        VisualCheck.shoot(125, "plume_3_quarter_night");
        VisualCheck.server(150, p -> p.serverLevel().setDayTime(6000L));
        Showreel.cam(150, 200, Showreel.ME, new Vec3(2.4, -0.6, 0.2), new Vec3(2.4, -0.6, 0.2), Showreel.ME, new Vec3(0.0, -1.1, 0.0), new Vec3(0.0, -1.1, 0.0), 60, 60);
        VisualCheck.shoot(175, "plume_4_side_day");
        Showreel.cam(200, 217, Showreel.ME, new Vec3(2.0, -2.2, 1.8), new Vec3(2.0, -2.2, 1.8), Showreel.ME, new Vec3(0.0, -1.0, 0.0), new Vec3(0.0, -1.0, 0.0), 60, 60);
        VisualCheck.shoot(215, "plume_5_quarter_day");
        // The plates in the sun, close: how much they shine.
        Showreel.cam(218, 229, Showreel.ME, new Vec3(1.7, 1.5, 1.5), new Vec3(1.7, 1.5, 1.5), Showreel.ME, new Vec3(0.0, 1.0, 0.0), new Vec3(0.0, 1.0, 0.0), 50, 50);
        VisualCheck.shoot(227, "plume_6_shine_day");
        // The other states, held.
        Showreel.cam(230, 300, Showreel.ME, new Vec3(3.0, -0.8, 0.6), new Vec3(3.0, -0.8, 0.6), Showreel.ME, new Vec3(0.0, -1.0, 0.0), new Vec3(0.0, -1.0, 0.0), 60, 60);
        VisualCheck.at(230, () -> com.starksolution.client.plume.PlumeTuner.hold("hover"));
        VisualCheck.shoot(248, "plume_8_hover_day");
        VisualCheck.at(252, () -> com.starksolution.client.plume.PlumeTuner.hold("brake"));
        VisualCheck.shoot(270, "plume_9_brake_day");
        Showreel.cam(300, 330, Showreel.ME, new Vec3(9.0, -2.0, 2.0), new Vec3(9.0, -2.0, 2.0), Showreel.ME, new Vec3(0.0, -2.5, 0.0), new Vec3(0.0, -2.5, 0.0), 65, 65);
        VisualCheck.at(300, () -> com.starksolution.client.plume.PlumeTuner.hold("mega"));
        VisualCheck.shoot(318, "plume_10_mega_day");
        // Real flight, no longer held: turbo at dusk, then off.
        VisualCheck.at(330, () -> com.starksolution.client.plume.PlumeTuner.hold(null));
        VisualCheck.server(330, p -> p.serverLevel().setDayTime(13000L));
        Showreel.cam(330, 520, Showreel.ME, new Vec3(3.2, 0.6, -0.6), new Vec3(3.2, 0.6, -0.6), Showreel.ME, new Vec3(0.0, 0.4, -0.8), new Vec3(0.0, 0.4, -0.8), 60, 60);
        VisualCheck.hold(335, MC.options.keyUp, true);
        VisualCheck.shoot(380, "plume_11_flight_dusk");
        VisualCheck.hold(385, MC.options.keySprint, true);
        VisualCheck.shoot(420, "plume_12_charge_dusk");
        VisualCheck.shoot(470, "plume_13_turbo_dusk");
        // The sound barrier: the ring of vapour just after the boom, then the cone a moment later.
        VisualCheck.shootWhen(400, 520, "plume_boom_1", () -> com.starksolution.client.flight.VapourCone.left() == 15);
        VisualCheck.shootWhen(400, 520, "plume_boom_2", () -> com.starksolution.client.flight.VapourCone.left() == 9);
        Showreel.cam(472, 520, Showreel.ME, new Vec3(0.4, 4.0, -1.6), new Vec3(0.4, 4.0, -1.6), Showreel.ME, new Vec3(0.0, 0.0, -1.4), new Vec3(0.0, 0.0, -1.4), 60, 60);
        VisualCheck.shoot(478, "plume_14_turbo_above");
        VisualCheck.hold(482, MC.options.keySprint, false);
        VisualCheck.hold(482, MC.options.keyUp, false);
        VisualCheck.server(482, p -> fly(p, false));
        VisualCheck.shoot(486, "plume_15_going_off");
        // From inside, braking: the jets come into sight ahead.
        VisualCheck.server(525, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -50.0, 330.5, 0.0F, 20.0F);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            fly(p, true);
        });
        VisualCheck.view(527, CameraType.FIRST_PERSON, 25.0F);
        VisualCheck.at(528, () -> com.starksolution.client.plume.PlumeTuner.hold("brake"));
        VisualCheck.shoot(548, "plume_16_inside_brake");
        // Shaders off and on again while playing: the old flames come back, then the jets.
        VisualCheck.view(552, CameraType.THIRD_PERSON_BACK, 10.0F);
        VisualCheck.at(553, () -> com.starksolution.client.plume.PlumeTuner.hold("turbo"));
        VisualCheck.at(556, () -> shaders(false));
        VisualCheck.shoot(580, "plume_17_shaders_off");
        VisualCheck.at(584, () -> shaders(true));
        VisualCheck.shoot(620, "plume_18_shaders_on_again");
        VisualCheck.at(624, () -> com.starksolution.client.plume.PlumeTuner.hold(null));
    }

    /** Turns the shader pack off or on as the key of Oculus would. */
    private static void shaders(boolean on) {
        try {
            Class.forName("net.irisshaders.iris.Iris").getMethod("toggleShaders", net.minecraft.client.Minecraft.class, boolean.class).invoke(null, MC, on);
        } catch (ReflectiveOperationException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Shaders could not be switched: {}", e.toString());
        }
    }

    static void jets() {
        VisualCheck.server(1, p -> {
            ServerLevel level = p.serverLevel();
            level.setDayTime(18000L);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.getServer());
            level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.getServer());
            level.setWeatherParameters(6000, 0, false, false);
            BlockPos.betweenClosed(-14, -61, 290, 14, -61, 560).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2 | 16));
            // Blocks of gold next to the suit: how a metal of the game itself shines with the same pack.
            level.setBlock(new BlockPos(-1, -57, 301), Blocks.GOLD_BLOCK.defaultBlockState(), 2 | 16);
            level.setBlock(new BlockPos(2, -57, 420), Blocks.GOLD_BLOCK.defaultBlockState(), 2 | 16);
            level.setBlock(new BlockPos(2, -60, 420), Blocks.GOLD_BLOCK.defaultBlockState(), 2 | 16);
            p.teleportTo(level, 0.5, -58.0, 300.5, 0.0F, 0.0F);
            wear(p, "mark_42");
            fly(p, true);
        });
        VisualCheck.view(5, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.shoot(30, "jets_0_hover_plain");
        VisualCheck.view(33, CameraType.THIRD_PERSON_BACK, 0.0F);
        Showreel.cam(35, 400, Showreel.ME, new Vec3(3.2, 1.0, 0.6), new Vec3(3.2, 1.0, 0.6), Showreel.ME, new Vec3(0.0, 0.5, 0.0), new Vec3(0.0, 0.5, 0.0), 55, 55);
        VisualCheck.shoot(42, "jets_1_hover_night");
        VisualCheck.hold(45, MC.options.keyUp, true);
        VisualCheck.shoot(70, "jets_2_forward_night");
        VisualCheck.hold(72, MC.options.keySprint, true);
        VisualCheck.shoot(145, "jets_3_turbo_night");
        VisualCheck.shoot(150, "jets_4_turbo_night");
        VisualCheck.hold(155, MC.options.keySprint, false);
        VisualCheck.hold(155, MC.options.keyUp, false);
        VisualCheck.server(165, p -> {
            p.serverLevel().setDayTime(6000L);
            p.teleportTo(p.serverLevel(), 0.5, -58.0, 300.5, 0.0F, 0.0F);
            p.setDeltaMovement(Vec3.ZERO);
        });
        VisualCheck.hold(180, MC.options.keyUp, true);
        VisualCheck.hold(190, MC.options.keySprint, true);
        VisualCheck.shoot(265, "jets_5_turbo_day");
        VisualCheck.hold(270, MC.options.keySprint, false);
        VisualCheck.hold(270, MC.options.keyUp, false);
        // High up: frost spreads over the plates.
        VisualCheck.server(280, p -> {
            p.teleportTo(p.serverLevel(), 0.5, 300.0, 305.5, 0.0F, 0.0F);
            p.setDeltaMovement(Vec3.ZERO);
        });
        Showreel.cam(400, 800, Showreel.ME, new Vec3(1.2, 1.3, 2.6), new Vec3(1.2, 1.3, 2.6), Showreel.ME, new Vec3(0.0, 1.1, 0.0), new Vec3(0.0, 1.1, 0.0), 55, 55);
        VisualCheck.shoot(330, "jets_6_frost_side");
        VisualCheck.shoot(420, "jets_7_frost_front");
        VisualCheck.shoot(700, "jets_8_frost_full");
        // The same suit with the materials of the shader pack, by day and at sunset.
        VisualCheck.server(720, p -> {
            p.serverLevel().setDayTime(9000L);
            p.teleportTo(p.serverLevel(), 0.5, -58.0, 420.5, 200.0F, 0.0F);
            p.setDeltaMovement(Vec3.ZERO);
        });
        Showreel.cam(800, 1115, Showreel.ME, new Vec3(-1.3, 1.5, -3.4), new Vec3(-1.3, 1.5, -3.4), Showreel.ME, new Vec3(0.0, 1.1, 0.0), new Vec3(0.0, 1.1, 0.0), 50, 50);
        String[] metals = {"trim_iron", "diamond_helmet", "netherite_helmet", "golden_helmet", "iron_helmet"};
        for (int i = 0; i < metals.length; i++) {
            String metal = metals[i];
            VisualCheck.at(840 + i * 20, () -> com.starksolution.client.render.ShaderLook.lookLike(metal));
            VisualCheck.shoot(852 + i * 20, "shine_day_" + i + "_" + metal);
        }
        VisualCheck.server(950, p -> p.serverLevel().setDayTime(12650L));
        for (int i = 0; i < metals.length; i++) {
            String metal = metals[i];
            VisualCheck.at(1000 + i * 20, () -> com.starksolution.client.render.ShaderLook.lookLike(metal));
            VisualCheck.shoot(1012 + i * 20, "shine_dusk_" + i + "_" + metal);
        }
        VisualCheck.at(1110, () -> com.starksolution.client.render.ShaderLook.lookLike("trim_iron"));
        // The plumes at dusk, from below and from the side.
        VisualCheck.server(1120, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -50.0, 420.5, 0.0F, -30.0F);
            p.setDeltaMovement(Vec3.ZERO);
        });
        Showreel.cam(1115, 1400, Showreel.ME, new Vec3(3.2, 0.8, 0.6), new Vec3(3.2, 0.8, 0.6), Showreel.ME, new Vec3(0.0, 0.5, 0.0), new Vec3(0.0, 0.5, 0.0), 60, 60);
        Showreel.cam(1400, 1700, Showreel.ME, new Vec3(2.0, -2.5, 0.5), new Vec3(2.0, -2.5, 0.5), Showreel.ME, new Vec3(0.0, -0.3, 0.0), new Vec3(0.0, -0.3, 0.0), 60, 60);
        VisualCheck.hold(1140, MC.options.keyUp, true);
        VisualCheck.hold(1150, MC.options.keySprint, true);
        VisualCheck.shoot(1240, "plume_dusk_turbo");
        VisualCheck.hold(1245, MC.options.keySprint, false);
        VisualCheck.hold(1245, MC.options.keyUp, false);
        VisualCheck.shoot(1290, "plume_dusk_hover");
        VisualCheck.shoot(1420, "plume_dusk_hover_below");
    }
}
