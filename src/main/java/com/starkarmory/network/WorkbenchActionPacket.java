package com.starkarmory.network;

import com.starkarmory.menu.StarkWorkbenchMenu;
import com.starkarmory.research.ResearchProject;
import com.starkarmory.research.ResearchProjects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record WorkbenchActionPacket(int containerId, ResourceLocation project, int action) {
    public static void encode(WorkbenchActionPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.containerId);
        buf.writeResourceLocation(packet.project);
        buf.writeVarInt(packet.action);
    }

    public static WorkbenchActionPacket decode(FriendlyByteBuf buf) {
        return new WorkbenchActionPacket(buf.readVarInt(), buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(WorkbenchActionPacket packet, Supplier<Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && !player.isSpectator()) {
            if (player.containerMenu instanceof StarkWorkbenchMenu menu && menu.containerId == packet.containerId && menu.stillValid(player)) {
                ResearchProject project = ResearchProjects.get(packet.project);
                if (project != null) {
                    menu.handleAction(player, project, packet.action);
                }
            }
        }
    }
}
