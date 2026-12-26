package com.starksolution.gadget;

import com.starksolution.assistant.Assistant;
import com.starksolution.block.entity.PrototypeBenchBlockEntity;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.network.GadgetSyncPacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModSounds;
import com.starksolution.research.MaterialCost;
import com.starksolution.suit.SuitDamage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Building gadgets and trying them out. A design is unstable until its owner has seen it work three times: before that, each use
 * may go wrong in some silly way that hurts nobody. What was learnt counts for every other piece of the same kind.
 */
@EventBusSubscriber(modid = "starkarmory")
public final class GadgetTrials {
    public static final int SCRAMBLE_TICKS = 200;

    private GadgetTrials() {
    }

    public static boolean definitive(ServerPlayer player, Gadget gadget) {
        return StarkPlayerData.get(player).map(data -> data.trials()[gadget.ordinal()] >= CommonConfig.GADGET_TRIALS.get()).orElse(true);
    }

    /** One use: true if it works, which also counts as a trial while the design is not definitive. */
    public static boolean attempt(ServerPlayer player, Gadget gadget) {
        if (definitive(player, gadget)) {
            return true;
        }

        if (player.getRandom().nextDouble() < CommonConfig.GADGET_DEFECT_CHANCE.get()) {
            mishap(player, gadget);
            return false;
        }

        int[] trials = StarkPlayerData.get(player).orElseThrow().trials();
        int done = ++trials[gadget.ordinal()];
        Component name = gadget == Gadget.SCAN_GLASSES ? Glasses.title(Assistant.name(player)) : Component.translatable("item.starkarmory." + gadget.id());
        int needed = CommonConfig.GADGET_TRIALS.get();
        if (done >= needed) {
            player.displayClientMessage(Component.translatable("message.starkarmory.gadget_definitive", name).withStyle(ChatFormatting.GREEN), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        } else {
            player.displayClientMessage(Component.translatable("message.starkarmory.gadget_trial", name, done, needed).withStyle(ChatFormatting.AQUA), true);
        }

        sync(player, 0);
        return true;
    }

    /** What goes wrong. Never damage, never lost things. */
    private static void mishap(ServerPlayer player, Gadget gadget) {
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0.0, 1.0, 0.0);
        switch (gadget) {
            case PULSE_GLOVE -> {
                Vec3 back = player.getLookAngle().multiply(-1.0, 0.0, -1.0).normalize().scale(0.45);
                player.push(back.x, 0.35, back.z);
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, false));
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 14, 0.3, 0.2, 0.3, 0.05);
                level.playSound(null, player.blockPosition(), SoundEvents.CHICKEN_HURT, SoundSource.PLAYERS, 0.8F, 0.7F);
            }
            case SCAN_GLASSES -> sync(player, SCRAMBLE_TICKS);
            case HELPER_DRONE -> level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
            case PULSE_GRENADE -> {
            }
            case PORTABLE_BATTERY -> {
                player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 100, 1, false, false, false));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.9, at.z, 40, 0.3, 0.3, 0.3, 0.2);
                level.playSound(null, player.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.PLAYERS, 1.0F, 1.6F);
            }
        }

        player.displayClientMessage(Component.translatable("message.starkarmory.mishap." + gadget.id()).withStyle(ChatFormatting.GOLD), true);
    }

    /** Checks everything again: the screen only asks. */
    public static boolean build(ServerPlayer player, BlockPos pos, Gadget gadget) {
        if (!(player.level().isLoaded(pos) && player.distanceToSqr(Vec3.atCenterOf(pos)) < 64.0 && player.level().getBlockEntity(pos) instanceof PrototypeBenchBlockEntity bench)) {
            return false;
        }

        boolean free = player.getAbilities().instabuild;
        if (!free) {
            if (bench.energy().getEnergyStored() < Gadget.BUILD_ENERGY || !gadget.cost().stream().allMatch(cost -> count(player.getInventory(), cost) >= cost.count())) {
                return false;
            }

            bench.energy().take(Gadget.BUILD_ENERGY);
            gadget.cost().forEach(cost -> take(player.getInventory(), cost));
        }

        SuitDamage.giveOrDrop(player, gadget.result());
        player.level().playSound(null, pos, ModSounds.METAL_CLANK.get(), SoundSource.BLOCKS, 0.7F, 1.5F);
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 20, 0.25, 0.1, 0.25, 0.15);
        return true;
    }

    public static int count(Inventory inventory, MaterialCost cost) {
        int found = 0;
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            ItemStack stack = inventory.items.get(slot);
            found += cost.ingredient().test(stack) ? stack.getCount() : 0;
        }

        return found;
    }

    private static void take(Inventory inventory, MaterialCost cost) {
        int left = cost.count();
        for (int slot = 0; slot < inventory.items.size() && left > 0; slot++) {
            ItemStack stack = inventory.items.get(slot);
            if (cost.ingredient().test(stack)) {
                int used = Math.min(left, stack.getCount());
                stack.shrink(used);
                left -= used;
            }
        }

        inventory.setChanged();
    }

    public static void sync(ServerPlayer player, int scramble) {
        StarkPlayerData.get(player).ifPresent(data -> ModNetwork.sendToPlayer(player, new GadgetSyncPacket(data.trials(), scramble)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player, 0);
        }
    }
}
