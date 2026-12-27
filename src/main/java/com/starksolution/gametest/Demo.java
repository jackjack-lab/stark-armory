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
        say(250, "Avanti e poi turbo: il getto diventa azzurro, con gli anelli d'urto. Sulla sabbia alza polvere del suo colore.");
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
        VisualCheck.view(346, CameraType.THIRD_PERSON_BACK, -4.0F);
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
        say(920, "Pioggia: le gocce scorrono sul visore e la corazza calda fuma.");
        VisualCheck.view(930, CameraType.FIRST_PERSON, 0.0F);
        VisualCheck.shoot(1020, "demo_09_rain_visor");
        VisualCheck.view(1040, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.shoot(1090, "demo_10_rain_steam");

        // Cold, high up.
        VisualCheck.server(1110, p -> {
            p.serverLevel().setWeatherParameters(6000, 0, false, false);
            p.teleportTo(p.serverLevel(), 0.5, 300.0, 305.5, 0.0F, 0.0F);
        });
        say(1110, "In alta quota fa freddo: la brina copre piano piano i bordi del visore.");
        VisualCheck.view(1111, CameraType.FIRST_PERSON, 0.0F);
        VisualCheck.shoot(1280, "demo_11_frost");

        // Dive.
        VisualCheck.server(1290, p -> {
            p.teleportTo(p.serverLevel(), 0.5, -54.0, 400.5, 0.0F, 30.0F);
            fly(p, false);
            p.setDeltaMovement(0.0, -1.2, 0.0);
            p.hurtMarked = true;
        });
        say(1290, "Tuffo: schizzo all'entrata, poi sott'acqua i propulsori fanno solo bolle.");
        VisualCheck.view(1291, CameraType.THIRD_PERSON_BACK, 30.0F);
        VisualCheck.shoot(1297, "demo_12_splash");
        VisualCheck.server(1310, p -> fly(p, true));
        VisualCheck.hold(1312, MC.options.keyUp, true);
        VisualCheck.shoot(1335, "demo_13_bubbles");
        VisualCheck.hold(1340, MC.options.keyUp, false);
        VisualCheck.view(1342, CameraType.FIRST_PERSON, 0.0F);
        VisualCheck.hold(1345, MC.options.keyJump, true);
        VisualCheck.hold(1380, MC.options.keyJump, false);
        say(1382, "Fuori dall'acqua: il visore si lava, la tuta gocciola e con le shader resta lucida finché è bagnata.");
        VisualCheck.shoot(1386, "demo_14_out_visor");
        VisualCheck.view(1395, CameraType.THIRD_PERSON_FRONT, 10.0F);
        VisualCheck.shoot(1430, "demo_15_drips");

        // Sunset with a nanotech suit, looking west.
        VisualCheck.server(1480, p -> {
            p.serverLevel().setDayTime(12600L);
            wear(p, "mark_85");
            fly(p, true);
            p.teleportTo(p.serverLevel(), 0.5, -57.0, 338.5, -90.0F, 0.0F);
        });
        say(1480, "Tramonto: le piastre di metallo sono lucide (mappe labPBR), la vernice meno. Le luci della tuta si vedono di più col buio.");
        VisualCheck.view(1490, CameraType.THIRD_PERSON_FRONT, 5.0F);
        VisualCheck.shoot(1560, "demo_16_sunset_shine");
        VisualCheck.view(1580, CameraType.THIRD_PERSON_BACK, 5.0F);
        VisualCheck.shoot(1640, "demo_17_sunset_back");

        say(1680, "Ora tocca a te: sei in creativa con la tuta addosso. /time set night per la notte, /weather rain per la pioggia. Ogni effetto si spegne da Opzioni > Stark Solution > Effetti...");
        VisualCheck.at(1690, () -> {
            for (KeyMapping key : new KeyMapping[]{MC.options.keyUp, MC.options.keySprint, MC.options.keyJump, SuitKeys.REPULSOR}) {
                key.setDown(false);
            }
        });
    }
}
