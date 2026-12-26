package com.starksolution.mixin;

import com.starksolution.protocol.RemotePilot;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.entity.EntityAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Whoever pilots a suit far away gets the world around the suit, not around the body. */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    @Redirect(
        method = {"move", "updatePlayerPos"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/SectionPos;of(Lnet/minecraft/world/level/entity/EntityAccess;)Lnet/minecraft/core/SectionPos;")
    )
    private SectionPos starkarmory$section(EntityAccess player) {
        return SectionPos.of(RemotePilot.eyes((ServerPlayer)player));
    }

    @Redirect(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getBlockX()I"))
    private int starkarmory$blockX(ServerPlayer player) {
        return RemotePilot.eyes(player).getBlockX();
    }

    @Redirect(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getBlockZ()I"))
    private int starkarmory$blockZ(ServerPlayer player) {
        return RemotePilot.eyes(player).getBlockZ();
    }
}
