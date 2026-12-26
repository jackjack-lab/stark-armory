package com.starksolution.ability;

import com.starksolution.suit.SuitDefinition;
import com.starksolution.network.AbilityFxPacket;
import com.starksolution.network.ActionPosePacket;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public abstract class Ability {
    private final AbilitySlot slot;
    private final InputType input;
    private final int energyCost;
    private final int cooldown;
    private final int maxChargeTicks;
    private final float minCharge;
    private final ActionPose pose;
    private ResourceLocation id;

    protected Ability(Ability.Properties properties) {
        this.slot = properties.slot;
        this.input = properties.input;
        this.energyCost = properties.energyCost;
        this.cooldown = properties.cooldown;
        this.maxChargeTicks = properties.maxChargeTicks;
        this.minCharge = properties.minCharge;
        this.pose = properties.pose;
    }

    public final AbilitySlot slot() {
        return this.slot;
    }

    public final InputType input() {
        return this.input;
    }

    /** Aimed abilities charge while their key is held, fire on a click and are called off by letting go. */
    public boolean aimed() {
        return false;
    }

    /** What keeps the wearer from using it right now, or null. */
    @Nullable
    public Component obstacle(Player player) {
        return null;
    }

    public int maxChargeTicks() {
        return this.maxChargeTicks;
    }

    public final float minCharge() {
        return this.minCharge;
    }

    public final ActionPose pose() {
        return this.pose;
    }

    /** The pose for this wearer: it may depend on which arms are armored. */
    public ActionPose pose(ServerPlayer player) {
        return this.pose;
    }

    public int energyCost(float charge) {
        return this.energyCost;
    }

    public int cooldown(float charge) {
        return this.cooldown;
    }

    public int cooldownAfter(AbilityContext ctx) {
        if (this.input == InputType.TOGGLE && !AbilityToggles.isOn(ctx.chest(), this) && AbilityTuning.has(ctx.suit(), this, "recharge")) {
            return ctx.ticks(this, "recharge", 0);
        }

        return ctx.ticks(this, "cooldown", this.cooldown(ctx.charge()));
    }

    /** Whether the time of a toggle with a "duration" is running out right now. */
    public boolean timeRuns(ServerPlayer player) {
        return true;
    }

    /** What it costs on this suit; charged abilities pay in proportion. */
    public final int energyCost(SuitDefinition suit, float charge) {
        if (!AbilityTuning.has(suit, this, "energy")) {
            return this.energyCost(charge);
        }

        int full = this.energyCost(1.0F);
        float share = this.input == InputType.CHARGE && full > 0 ? (float)this.energyCost(charge) / full : 1.0F;
        return Math.round(AbilityTuning.value(suit, this, "energy", 0.0F) * share);
    }

    public int upkeep() {
        return 0;
    }

    public boolean activate(AbilityContext ctx) {
        return false;
    }

    public void channelTick(AbilityContext ctx, int tick) {
    }

    public void startCharging(ServerPlayer player) {
    }

    /** The charge is over: let go, called off or fired. */
    public void stopCharging(ServerPlayer player) {
    }

    public void onToggle(AbilityContext ctx, boolean on) {
    }

    /** Every tick a toggle is on, on the server. */
    public void toggleTick(AbilityContext ctx) {
    }

    public boolean canSwitchOn(AbilityContext ctx) {
        return true;
    }

    public final ResourceLocation id() {
        if (this.id == null) {
            this.id = ModAbilities.key(this);
        }

        return this.id;
    }

    public final String translationKey() {
        return "ability." + this.id().getNamespace() + "." + this.id().getPath();
    }

    public final Component displayName() {
        return Component.translatable(this.translationKey());
    }

    public final ResourceLocation icon() {
        return this.id().withPath("textures/gui/ability/" + this.id().getPath() + ".png");
    }

    @Override
    public String toString() {
        return "Ability[" + this.id() + "]";
    }

    protected static void showPose(ServerPlayer player, ActionPose pose, int ticks, boolean charging) {
        ModNetwork.sendToTrackingAndSelf(player, new ActionPosePacket(player.getId(), pose, ticks, charging));
    }

    protected static void showFx(ServerPlayer player, AbilityFx fx, int duration, float power) {
        ModNetwork.sendToTrackingAndSelf(player, new AbilityFxPacket(player.getId(), fx, duration, power));
    }

    protected static void playSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        // Attached to the wearer, who may be flying away from here.
        player.level().playSound(null, player, sound, SoundSource.PLAYERS, volume, pitch);
    }

    protected static void hudMessage(ServerPlayer player, Component text, boolean alert) {
        ModNetwork.sendToPlayer(player, new HudMessagePacket(text, alert));
    }

    public static final class Properties {
        private final AbilitySlot slot;
        private final InputType input;
        private int energyCost;
        private int cooldown;
        private int maxChargeTicks = 20;
        private float minCharge;
        private ActionPose pose = ActionPose.NONE;

        private Properties(AbilitySlot slot, InputType input) {
            this.slot = slot;
            this.input = input;
        }

        public static Ability.Properties of(AbilitySlot slot, InputType input) {
            return new Ability.Properties(slot, input);
        }

        public Ability.Properties energy(int fe) {
            this.energyCost = fe;
            return this;
        }

        public Ability.Properties cooldown(int ticks) {
            this.cooldown = ticks;
            return this;
        }

        public Ability.Properties charge(int maxTicks, float minCharge) {
            this.maxChargeTicks = Math.max(1, maxTicks);
            this.minCharge = minCharge;
            return this;
        }

        public Ability.Properties pose(ActionPose pose) {
            this.pose = pose;
            return this;
        }
    }
}
