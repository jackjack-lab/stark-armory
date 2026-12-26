package com.starksolution.ability;

import com.starksolution.config.CommonConfig;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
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

    /** A number of this ability on this suit, from the datapack. */
    public float value(Ability ability, String key, float otherwise) {
        return AbilityTuning.value(this.suit, ability, key, otherwise);
    }

    public int ticks(Ability ability, String key, int otherwise) {
        return AbilityTuning.has(this.suit, ability, key) ? Math.round(this.value(ability, key, 0.0F) * 20.0F) : otherwise;
    }

    /** Damage as the datapack writes it; without an entry the usual one, scaled by the suit. */
    public float damage(Ability ability, float usual) {
        return this.damage(ability, "damage", usual);
    }

    public float damage(Ability ability, String key, float usual) {
        return AbilityTuning.has(this.suit, ability, key)
            ? this.value(ability, key, 0.0F) * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue()
            : usual * this.damageScale();
    }

    public float damageScale() {
        return this.suit.stats().damageMultiplier() * CommonConfig.ABILITY_DAMAGE_MULTIPLIER.get().floatValue();
    }
}
