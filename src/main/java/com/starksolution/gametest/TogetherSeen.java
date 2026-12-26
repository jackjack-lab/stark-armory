package com.starksolution.gametest;

import com.starksolution.StarkSolution;
import com.starksolution.client.input.SuitKeys;
import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.suit.SuitCapabilities;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The player's part of tools/check_together.sh: what is seen over the network, with nothing shared with the server. */
final class TogetherSeen {
    private static final Minecraft MC = Minecraft.getInstance();
    static final boolean ON = "together".equals(System.getenv("STARK_GALLERY"));
    private static int most;

    private TogetherSeen() {
    }

    static void connect() {
        String at = "127.0.0.1:25599";
        ConnectScreen.startConnecting(new TitleScreen(), MC, ServerAddress.parseString(at), new ServerData("together", at, false), false);
    }

    private static int waited;
    private static boolean over;

    /** Now and then the connection of the game itself never starts to read: after ten seconds another one is opened. */
    static void waiting() {
        if (over) {
            MC.stop();
            return;
        }

        if (MC.getOverlay() == null && MC.level == null && ++waited % 200 == 0) {
            StarkSolution.LOGGER.info("TOGETHER not in yet, on {}", MC.screen == null ? "-" : MC.screen.getClass().getSimpleName());
            connect();
        }
    }

    private static void ask(int tick, String step) {
        VisualCheck.at(tick, () -> MC.player.connection.sendChat("step:" + step));
    }

    private static AbstractClientPlayer guest() {
        return MC.level.players().stream().filter(player -> player != MC.player).findFirst().orElse(null);
    }

    private static void tell(int tick, String when) {
        VisualCheck.at(tick, () -> {
            AbstractClientPlayer guest = guest();
            int blasts = 0;
            int pieces = 0;
            for (var entity : MC.level.entitiesForRendering()) {
                blasts += entity instanceof com.starksolution.entity.RepulsorBlastEntity ? 1 : 0;
                pieces += entity instanceof SuitPieceEntity ? 1 : 0;
            }

            most = Math.max(most, pieces);
            StarkSolution.LOGGER.info(
                "TOGETHER seen {}: me {} health {} flying {} riding {} screen {}; guest {} health {}; blasts {} pieces {} (most {})",
                when, SuitCapabilities.fullSuit(MC.player), MC.player.getHealth(), MC.player.getAbilities().flying, MC.player.getVehicle(), MC.screen == null ? "-" : MC.screen.getClass().getSimpleName(),
                guest == null ? "missing" : SuitCapabilities.fullSuit(guest), guest == null ? 0 : guest.getHealth(), blasts, pieces, most
            );
        });
    }

    private static void open(int tick, int x, int z, String what) {
        VisualCheck.at(tick, () -> {
            BlockPos pos = new BlockPos(x, -60, z);
            MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        });
        tell(tick + 10, what);
        VisualCheck.at(tick + 11, () -> {
            if (MC.screen != null) {
                MC.screen.onClose();
            }
        });
    }

    static void script() {
        ask(1, "dress");
        tell(40, "dressed");
        VisualCheck.at(41, () -> MC.player.getInventory().selected = 5);
        VisualCheck.shoot(41, "together_dressed");
        VisualCheck.hold(45, SuitKeys.REPULSOR, true);
        VisualCheck.at(75, () -> KeyMapping.click(MC.options.keyAttack.getKey()));
        tell(77, "shooting");
        VisualCheck.shoot(77, "together_shooting");
        VisualCheck.hold(84, SuitKeys.REPULSOR, false);
        ask(90, "hurt");
        ask(92, "shoot");
        VisualCheck.shoot(110, "together_aimed_at");
        ask(116, "fire");
        for (int i = 117; i < 122; i++) {
            tell(i, "guest fires");
        }

        VisualCheck.at(129, () -> {
            MC.player.getAbilities().flying = true;
            MC.player.onUpdateAbilities();
        });
        VisualCheck.hold(125, MC.options.keyJump, true);
        VisualCheck.hold(142, MC.options.keyJump, false);
        tell(150, "flying");
        VisualCheck.at(151, () -> {
            MC.player.getAbilities().flying = false;
            MC.player.onUpdateAbilities();
        });
        tell(180, "landed");
        open(185, -2, 1, "workbench");
        open(200, -2, -1, "repair");
        open(215, 2, 1, "prototypes");
        open(230, 2, -1, "core");
        ask(250, "store");
        VisualCheck.at(256, () -> MC.player.setYRot(-45.0F));
        ask(260, "call");
        for (int i = 264; i < 520; i += 8) {
            tell(i, "called");
        }

        VisualCheck.shoot(275, "together_called");
        ask(522, "where");
        VisualCheck.at(524, () -> MC.player.setYRot(0.0F));
        ask(525, "nano");
        ask(540, "stow");
        VisualCheck.shoot(548, "together_nanites");
        tell(560, "guest stowed");
        ask(565, "mech");
        tell(585, "in the mech");
        VisualCheck.shoot(586, "together_mech");
        ask(590, "leave");
        ask(605, "die");
        tell(615, "dead");
        VisualCheck.at(620, () -> {
            MC.player.respawn();
            MC.setScreen(null);
        });
        ask(640, "where");
        tell(645, "back");
        VisualCheck.at(649, () -> over = true);
        ask(650, "end");
        VisualCheck.at(700, MC::stop);
    }
}
