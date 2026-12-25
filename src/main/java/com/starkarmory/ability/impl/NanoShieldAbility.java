package com.starkarmory.ability.impl;

import com.starkarmory.ability.Ability;
import com.starkarmory.ability.AbilityContext;
import com.starkarmory.ability.AbilityManager;
import com.starkarmory.ability.AbilitySlot;
import com.starkarmory.ability.AbilityToggles;
import com.starkarmory.ability.AbilityTuning;
import com.starkarmory.ability.InputType;
import com.starkarmory.item.SuitArmorItem;
import com.starkarmory.registry.ModSounds;
import com.starkarmory.suit.SuitCapabilities;
import com.starkarmory.suit.SuitDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * A shield in front. The plain one pays energy for every blow; the one of nanotech suits is a blue field that takes a fixed amount
 * of damage, cracks on the way and has to recharge once broken. What it has taken is on the chestplate, so everybody sees the cracks.
 */
public final class NanoShieldAbility extends Ability {
    public static final int COST_PER_DAMAGE = 120;
    /** Pictures of the field, from whole to about to burst. */
    public static final int CRACKS = 4;
    private static final String TAG = "NanoShield";
    private static final int RECHARGE = 240;
    /** Quiet ticks before a field that held starts to mend. */
    private static final int MEND_DELAY = 40;
    private final boolean nanites;

    public NanoShieldAbility() {
        this(true);
    }

    public NanoShieldAbility(boolean nanites) {
        super(Ability.Properties.of(AbilitySlot.SECONDARY, InputType.TOGGLE).energy(500).cooldown(10));
        this.nanites = nanites;
    }

    /** Whether the left arm is holding a shield. */
    public static boolean up(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof SuitArmorItem
            && AbilityToggles.anyOn(chest)
            && AbilityToggles.anyActive(chest, NanoShieldAbility.class)
            && SuitCapabilities.fullSuit(entity) != null;
    }

    public boolean nanites() {
        return this.nanites;
    }

    @Override
    public int upkeep() {
        return 6;
    }

    @Override
    public void onToggle(AbilityContext ctx, boolean on) {
        NanoBladesAbility.NanoToggleEffects.play(ctx, this, on, this.nanites);
    }

    @Override
    public int cooldownAfter(AbilityContext ctx) {
        CompoundTag tag = ctx.chest().getTagElement(TAG);
        if (tag != null && tag.getBoolean("Broken")) {
            ctx.chest().removeTagKey(TAG);
            return ctx.ticks(this, "recharge", RECHARGE);
        }

        return this.nanites ? this.cooldown(1.0F) : super.cooldownAfter(ctx);
    }

    private float max(SuitDefinition suit) {
        return AbilityTuning.value(suit, this, "absorb", 40.0F);
    }

    /** Damage the field can still take. */
    public float left(SuitDefinition suit, ItemStack chest, long now) {
        CompoundTag tag = chest.getTagElement(TAG);
        float max = this.max(suit);
        if (tag == null) {
            return max;
        }

        float seconds = Math.max(0L, now - tag.getLong("At") - MEND_DELAY) / 20.0F;
        return Math.min(max, max - tag.getFloat("Taken") + seconds * max / AbilityTuning.value(suit, this, "recharge", RECHARGE / 20.0F));
    }

    /** From 0, whole, to the last picture. */
    public int cracks(SuitDefinition suit, ItemStack chest, long now) {
        return Mth.clamp((int)((1.0F - this.left(suit, chest, now) / this.max(suit)) * CRACKS), 0, CRACKS - 1);
    }

    /** Takes a blow and gives back what goes through. */
    public float take(ServerPlayer player, SuitDefinition suit, ItemStack chest, float amount) {
        long now = player.level().getGameTime();
        float left = this.left(suit, chest, now);
        CompoundTag tag = chest.getOrCreateTagElement(TAG);
        tag.putFloat("Taken", this.max(suit) - Math.max(0.0F, left - amount));
        tag.putLong("At", now);
        if (amount < left) {
            playSound(player, ModSounds.SHIELD_HIT.get(), 0.9F, 0.8F + 0.5F * (left - amount) / this.max(suit));
            return 0.0F;
        }

        tag.putBoolean("Broken", true);
        playSound(player, ModSounds.SHIELD_BREAK.get(), 1.2F, 1.0F);
        AbilityManager.switchOff(player, suit, chest, this);
        return amount - left;
    }
}
