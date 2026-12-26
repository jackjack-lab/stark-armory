package com.starksolution.client.recall;

import com.starksolution.entity.SuitPieceEntity;
import com.starksolution.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

public final class PieceEffects {
    private PieceEffects() {
    }

    public static void start(SuitPieceEntity piece) {
        Minecraft.getInstance().getSoundManager().play(new PieceEffects.Whoosh(piece));
    }

    private static final class Whoosh extends AbstractTickableSoundInstance {
        private static final double HEARING = 96.0;
        private final SuitPieceEntity piece;

        Whoosh(SuitPieceEntity piece) {
            super(ModSounds.PIECE_WHOOSH.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.piece = piece;
            this.looping = true;
            this.delay = 0;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.01F;
            this.relative = false;
            this.follow();
        }

        @Override
        public void tick() {
            if (this.piece.isRemoved()) {
                this.stop();
            } else {
                this.follow();
            }
        }

        private void follow() {
            this.x = this.piece.getX();
            this.y = this.piece.getY();
            this.z = this.piece.getZ();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                double distance = mc.player.distanceTo(this.piece);
                float near = (float)Mth.clamp(1.0 - distance / 96.0, 0.0, 1.0);
                float speed = (float)Mth.clamp(this.piece.getDeltaMovement().length() / 1.2, 0.2, 1.0);
                this.volume = 0.05F + near * near * 0.55F * speed;
                this.pitch = 0.8F + near * 0.5F;
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
