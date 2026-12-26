package com.starksolution.item;

import com.starksolution.recall.RecallImplant;
import com.starksolution.registry.ModDamageTypes;
import com.starksolution.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class RecallImplantItem extends Item {
    public static final int INSTALL_TICKS = 40;
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.7F, 0.05F, 0.05F), 0.8F);

    public RecallImplantItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (RecallImplant.has(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.starkarmory.implant_present"), true);
            }

            return InteractionResultHolder.fail(stack);
        } else {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 40;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        int elapsed = 40 - remaining;
        if (level instanceof ServerLevel server) {
            if (elapsed % 8 == 0) {
                level.playSound(null, user.getX(), user.getY(), user.getZ(), ModSounds.SPARKS.get(), SoundSource.PLAYERS, 0.35F, 1.6F + elapsed / 40.0F);
            }

            Vec3 arm = forearm(user, elapsed % 2 == 0);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, arm.x, arm.y, arm.z, 2, 0.06, 0.06, 0.06, 0.02);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof ServerPlayer player && level instanceof ServerLevel server)) {
            return stack;
        } else {
            if (!RecallImplant.set(player, true)) {
                return stack;
            }

            player.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPLANT, null, null), 1.0F);

            for (boolean left : new boolean[]{false, true}) {
                Vec3 arm = forearm(player, left);
                server.sendParticles(BLOOD, arm.x, arm.y, arm.z, 8, 0.08, 0.08, 0.08, 0.0);
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, arm.x, arm.y, arm.z, 10, 0.12, 0.12, 0.12, 0.08);
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HUD_BEEP.get(), SoundSource.PLAYERS, 0.9F, 1.4F);
            player.displayClientMessage(Component.translatable("message.starkarmory.implant_installed"), false);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            return stack;
        }
    }

    private static Vec3 forearm(LivingEntity user, boolean left) {
        float yaw = user.yBodyRot * (float) (Math.PI / 180.0);
        double side = left ? 0.35 : -0.35;
        Vec3 look = user.getLookAngle();
        return user.position().add(Mth.cos(yaw) * side + look.x * 0.35, 1.15, Mth.sin(yaw) * side + look.z * 0.35);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starkarmory.recall_implant").withStyle(ChatFormatting.GRAY));
    }
}
