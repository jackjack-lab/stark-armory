package com.starksolution.client.hud;

import com.starksolution.energy.SuitEnergy;
import com.starksolution.recall.SuitPiece;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitIntegrity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/** Body outline piece by piece: mounted (integrity color), on its way (blinking), missing (faint). */
public final class PieceHud {
    private static final int MISSING = HudWidgets.argb(0xFFFFFF, 40);
    private static int incoming;

    private PieceHud() {
    }

    public static void setIncoming(int mask) {
        incoming = mask;
    }

    public static void draw(GuiGraphics graphics, int x, int y, Player player) {
        SuitCapabilities caps = SuitCapabilities.mounted(player);

        for (SuitPiece piece : SuitPiece.BODY) {
            int color = color(player, caps, piece);
            switch (piece) {
                case HELMET -> graphics.fill(x + 5, y, x + 11, y + 6, color);
                case CHEST -> graphics.fill(x + 4, y + 7, x + 12, y + 17, color);
                case RIGHT_ARM -> graphics.fill(x, y + 7, x + 3, y + 17, color);
                case LEFT_ARM -> graphics.fill(x + 13, y + 7, x + 16, y + 17, color);
                case RIGHT_LEG -> graphics.fill(x + 4, y + 18, x + 7, y + 26, color);
                case LEFT_LEG -> graphics.fill(x + 9, y + 18, x + 12, y + 26, color);
                case RIGHT_BOOT -> graphics.fill(x + 4, y + 27, x + 7, y + 30, color);
                case LEFT_BOOT -> graphics.fill(x + 9, y + 27, x + 12, y + 30, color);
                default -> {
                }
            }
        }
    }

    private static int color(Player player, SuitCapabilities caps, SuitPiece piece) {
        if (caps.has(piece)) {
            return HudWidgets.ratioColor(SuitIntegrity.ratio(player.getItemBySlot(piece.slots()[0])));
        } else if ((incoming & piece.bit()) != 0) {
            return HudWidgets.argb(0x4FD8FF, player.tickCount / 4 % 2 == 0 ? 208 : 96);
        } else {
            return MISSING;
        }
    }

    /** Without a helmet there is no visor: only the outline and the energy next to the hotbar. */
    public static void minimal(GuiGraphics graphics, Minecraft mc, Player player, int width, int height) {
        SuitCapabilities caps = SuitCapabilities.mounted(player);
        if (!mc.options.hideGui && !player.isSpectator() && !caps.helmet() && SuitAccess.drivenMech(player) == null && (caps.any() || incoming != 0)) {
            int x = width / 2 + 124;
            int y = height - 34;
            draw(graphics, x, y, player);
            if (caps.any()) {
                float ratio = SuitEnergy.sourceRatio(player);
                int color = HudWidgets.levelColor(ratio, 0xFFFFFF);
                HudText.draw(graphics, mc.font, SuitHudOverlay.source(player, ratio), x + 20, y + 21, HudWidgets.argb(color, 200), true);
                if (SuitEnergy.source(player) == SuitEnergy.Source.REACTOR && HudWidgets.selfCharging(player)) {
                    HudWidgets.selfCharge(graphics, x + 20, y + 11, color, ratio, player.tickCount);
                }
            }
        }
    }
}
