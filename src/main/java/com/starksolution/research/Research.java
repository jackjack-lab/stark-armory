package com.starksolution.research;

import com.starksolution.network.ModNetwork;
import com.starksolution.network.SyncResearchPacket;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class Research {
    private Research() {
    }

    public static Set<ResourceLocation> unlocked(ServerPlayer player) {
        return ResearchData.get(player.server).of(player.getUUID());
    }

    public static boolean isUnlocked(ServerPlayer player, ResearchProject project) {
        return ResearchData.get(player.server).has(player.getUUID(), project.id());
    }

    public static boolean canResearch(Set<ResourceLocation> unlocked, ResearchProject project) {
        return !unlocked.contains(project.id()) && !project.blueprintOnly() && unlocked.containsAll(project.requires());
    }

    public static void unlock(MinecraftServer server, UUID playerId, ResearchProject project) {
        if (ResearchData.get(server).unlock(playerId, project.id())) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) {
                player.sendSystemMessage(Component.translatable("message.starkarmory.research_done", project.name()).withStyle(ChatFormatting.AQUA));
                player.level().playSound((Player)null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
                sync(player);
            }
        }
    }

    public static int unlockAll(ServerPlayer player) {
        ResearchData data = ResearchData.get(player.server);
        int added = 0;

        for (ResearchProject project : ResearchProjects.all()) {
            if (data.unlock(player.getUUID(), project.id())) {
                added++;
            }
        }

        sync(player);
        return added;
    }

    public static void sync(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, new SyncResearchPacket(List.copyOf(unlocked(player))));
    }
}
