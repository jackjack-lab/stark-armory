package com.starksolution.item;

import com.starksolution.config.CommonConfig;
import com.starksolution.entity.RepulsorBlastEntity;
import com.starksolution.gadget.Gadget;
import com.starksolution.gadget.GadgetTrials;
import com.starksolution.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A single pulse emitter on a work glove: weaker than a suit, but it needs none. */
public class PulseGloveItem extends GadgetItem {
    private static final int COST = 250;
    private static final int COOLDOWN = 14;

    public PulseGloveItem(Properties properties) {
        super(Gadget.PULSE_GLOVE, properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            if (!spend(player, stack, COST)) {
                return InteractionResultHolder.fail(stack);
            }

            player.getCooldowns().addCooldown(this, COOLDOWN);
            if (GadgetTrials.attempt(server, this.gadget)) {
                Vec3 look = player.getLookAngle();
                Vec3 from = player.getEyePosition().add(look.scale(0.6)).subtract(0.0, 0.25, 0.0);
                level.addFreshEntity(RepulsorBlastEntity.create(level, player, from, look.scale(2.0), 0.18F, CommonConfig.PULSE_GLOVE_DAMAGE.get().floatValue(), 0.0F, 0xFFC26A));
                level.playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(), SoundSource.PLAYERS, 0.6F, 1.4F);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
