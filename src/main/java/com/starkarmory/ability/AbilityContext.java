package com.starkarmory.ability;

import com.starkarmory.config.CommonConfig;
import com.starkarmory.suit.SuitAccess;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.suit.SuitDefinition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record AbilityContext(ServerPlayer player, SuitDefinition suit, ItemStack chest, AbilityState state, float charge, int[] targets) {
    public static final int[] NO_TARGETS = new int[0];

    public ServerLevel level() {
        return this.player.serverLevel();
    }

    /** Repulsor power of one side, lower when only the chest feeds it. */
    public float repulsorPower(boolean left) {
        return SuitAccess.drivenMech(this.player) != null ? 1.0F : SuitCapabilities.of(this.player).repulsorPower(left);
    }

    public float unibeamPower() {
        return SuitAccess.drivenMech(this.player) != null ? 1.0F : SuitCapabilities.of(this.player).unibeamPower();
    }

    public float damageScale() {
        return this.suit.stats().damageMultiplier() * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue();
    }
}
