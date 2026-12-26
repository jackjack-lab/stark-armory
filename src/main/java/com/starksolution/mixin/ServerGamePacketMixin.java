package com.starksolution.mixin;

import com.starksolution.armory.LostPieces;
import com.starksolution.suit.NanoReactors;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The creative inventory writes straight into the slots: not over a formed nanotech suit. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(
        method = "handleSetCreativeModeSlot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
            shift = At.Shift.AFTER
        ),
        cancellable = true
    )
    private void starkarmory$locked(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        int slot = packet.getSlotNum();
        if (slot >= 5 && slot <= 8 && NanoReactors.isPiece(this.player.inventoryMenu.getSlot(slot).getItem())) {
            this.player.inventoryMenu.sendAllDataToRemote();
            ci.cancel();
        } else if (this.player.gameMode.isCreative() && slot >= 1 && slot < this.player.inventoryMenu.slots.size()) {
            LostPieces.deleted(this.player, this.player.inventoryMenu.getSlot(slot).getItem());
        }
    }
}
