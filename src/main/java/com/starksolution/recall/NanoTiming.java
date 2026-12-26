package com.starksolution.recall;

import com.starksolution.config.CommonConfig;
import net.minecraft.util.Mth;

/** When the nanotech front crosses each piece. Shares its numbers with tools/gen_nano_masks.py. */
public final class NanoTiming {
    /** The front runs a little past the end so that the raw layer settles everywhere. */
    public static final float FORM_REACH = 1.12F;
    public static final float MELT_REACH = 1.06F;

    private NanoTiming() {
    }

    public static float start(SuitPiece piece) {
        return switch (piece) {
            case CHEST -> 0.0F;
            case LEFT_ARM, RIGHT_ARM, LEFT_GLOVE, RIGHT_GLOVE, LEFT_LEG, RIGHT_LEG -> 0.27F;
            case LEFT_BOOT, RIGHT_BOOT -> 0.63F;
            case HELMET -> 0.77F;
        };
    }

    public static float end(SuitPiece piece) {
        return switch (piece) {
            case CHEST -> 0.40F;
            case LEFT_ARM, RIGHT_ARM, LEFT_GLOVE, RIGHT_GLOVE, LEFT_BOOT, RIGHT_BOOT -> 0.81F;
            case LEFT_LEG, RIGHT_LEG -> 0.70F;
            case HELMET -> 1.0F;
        };
    }

    private static float meltEnd(SuitPiece piece) {
        return Math.min(1.0F, (1.0F - start(piece)) * 0.72F + 0.26F);
    }

    /** Ticks from the first pulse to the arrival of the front: from here on the piece works. */
    public static int attachTick(SuitPiece piece) {
        return 1 + Mth.floor(start(piece) / FORM_REACH * CommonConfig.NANO_FORM_TICKS.get());
    }

    public static int detachTick(SuitPiece piece) {
        return 1 + Mth.ceil(meltEnd(piece) / MELT_REACH * CommonConfig.NANO_MELT_TICKS.get());
    }
}
