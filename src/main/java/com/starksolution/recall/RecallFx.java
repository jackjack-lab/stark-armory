package com.starksolution.recall;

import com.starksolution.assistant.AssistantChat;
import com.starksolution.ability.AbilityFx;
import com.starksolution.network.AbilityFxPacket;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class RecallFx {
    private RecallFx() {
    }

    public static void lock(ServerLevel level, LivingEntity wearer, SuitPiece piece) {
        Vec3 at = piece.anchor(wearer);
        level.playSound(null, at.x, at.y, at.z, ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 1.0F, 0.9F + level.random.nextFloat() * 0.25F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, 0.15, 0.15, 0.15, 0.12);
        ModNetwork.sendToTrackingAndSelf(
            wearer,
            new AbilityFxPacket(wearer.getId(), AbilityFx.PIECE_LOCK, piece.ordinal(), piece != SuitPiece.HELMET && piece != SuitPiece.CHEST ? 0.6F : 1.0F)
        );
    }

    /** A piece clicks into its place in a case. */
    public static void settle(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.8F, 0.95F + level.random.nextFloat() * 0.25F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 6, 0.12, 0.12, 0.12, 0.08);
    }

    public static void release(ServerLevel level, LivingEntity wearer, SuitPiece piece) {
        Vec3 at = piece.anchor(wearer);
        level.playSound(null, at.x, at.y, at.z, ModSounds.METAL_CLANK.get(), SoundSource.PLAYERS, 0.8F, 1.25F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 5, 0.1, 0.1, 0.1, 0.06);
    }

    public static void nano(ServerLevel level, LivingEntity wearer, SuitPiece piece, boolean forming) {
        Vec3 at = piece.anchor(wearer);
        level.playSound(null, at.x, at.y, at.z, ModSounds.NANO_FORM.get(), SoundSource.PLAYERS, 0.5F, forming ? 1.0F + piece.stage() * 0.08F : 0.8F);
        ModNetwork.sendToTrackingAndSelf(wearer, new AbilityFxPacket(wearer.getId(), AbilityFx.NANO_WAVE, piece.ordinal(), forming ? 1.0F : 0.0F));
    }

    /** One sound for the whole front: it follows the wearer, on foot or in flight. */
    public static void nanoSuit(ServerLevel level, LivingEntity wearer, boolean forming) {
        level.playSound(null, wearer, (forming ? ModSounds.NANO_DRESS : ModSounds.NANO_UNDRESS).get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void hud(ServerPlayer player, Component message, boolean alert) {
        if (AssistantChat.speaking(player)) {
            AssistantChat.reply(player, message);
            return;
        }

        ModNetwork.sendToPlayer(player, new HudMessagePacket(message, alert));
    }

    public static void say(ServerPlayer player, String key, Object... args) {
        if (AssistantChat.speaking(player)) {
            AssistantChat.reply(player, Component.translatable(key, args));
        } else {
            player.displayClientMessage(Component.translatable(key, args), true);
        }
    }
}
