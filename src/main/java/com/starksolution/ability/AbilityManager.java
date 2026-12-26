package com.starksolution.ability;

import com.starksolution.acheron.AcheronAuditor;
import com.starksolution.suit.NaniteReserve;
import com.starksolution.ability.impl.FlaresAbility;
import com.starksolution.ability.impl.RepulsorAbility;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.energy.SuitEnergy;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.network.AbilityCooldownPacket;
import com.starksolution.network.ActionPosePacket;
import com.starksolution.network.HudMessagePacket;
import com.starksolution.network.ModNetwork;
import com.starksolution.registry.ModEffects;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.suit.SuitDefinition;
import com.starksolution.suit.SuitTrait;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class AbilityManager {
    private static final int CHARGE_TIMEOUT = 200;
    private static final int UPKEEP_INTERVAL = 10;
    private static final float EFFICIENT_COST = 0.6F;
    private static final float OVERCHARGED_COOLDOWN = 0.75F;
    private static final float OVERDRIVE_COOLDOWN = 0.5F;

    private AbilityManager() {
    }

    public static void onInput(ServerPlayer player, ResourceLocation id, boolean pressed, int[] targets) {
        if (!player.isSpectator() && player.isAlive()) {
            Ability ability = ModAbilities.get(id);
            SuitDefinition suit = SuitAccess.active(player);
            if (ability != null && suit != null && ModAbilities.has(suit, ability)) {
                if (!SuitAccess.allows(player, ability)) {
                    if (pressed) {
                        ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.ability.needs_full_suit"), true));
                    }

                    return;
                }

                Component obstacle = pressed ? ability.obstacle(player) : null;
                if (obstacle != null) {
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(obstacle, true));
                    return;
                }

                StarkPlayerData.get(player).ifPresent(data -> {
                    if (pressed) {
                        press(player, suit, data.abilities(), ability, targets);
                    } else if (data.abilities().charging() == ability) {
                        if (ability.aimed()) {
                            cancelCharge(player, data.abilities());
                        } else {
                            finishCharge(player, suit, data.abilities());
                        }
                    }
                });
            }
        }
    }

    private static void press(ServerPlayer player, SuitDefinition suit, AbilityState state, Ability ability, int[] targets) {
        ItemStack chest = SuitAccess.reactor(player);
        long now = player.level().getGameTime();
        if (state.onCooldown(ability, now)) {
            ModNetwork.sendToPlayer(player, new AbilityCooldownPacket(ability.id(), state.cooldownLeft(ability, now)));
        } else {
            switch (ability.input()) {
                case TOGGLE:
                    toggle(player, suit, chest, state, ability, now);
                    break;
                case TAP:
                    if (state.channel() == null && state.charging() == null) {
                        fire(player, suit, chest, state, ability, 1.0F, targets);
                    }
                    break;
                case CHARGE:
                    if (state.channel() != null || state.charging() != null) {
                        return;
                    }

                    if (!hasEnergy(player, chest, cost(suit, ability, ability.minCharge()))) {
                        noEnergy(player, ability);
                        return;
                    }

                    state.startCharging(ability, now);
                    ability.startCharging(player);
                    showCharge(player, state, ability);
            }
        }
    }

    /** A click with the hands in aim: the one whose turn it is fires with the charge it has gathered, then starts over. */
    public static boolean fireAimed(ServerPlayer player) {
        SuitDefinition suit = SuitAccess.active(player);
        StarkPlayerData data = StarkPlayerData.get(player).orElse(null);
        if (suit == null || data == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }

        AbilityState state = data.abilities();
        Ability ability = state.charging();
        long now = player.level().getGameTime();
        if (!(ability instanceof RepulsorAbility repulsor) || state.onCooldown(ability, now) || !SuitAccess.allows(player, ability) || ability.obstacle(player) != null) {
            return false;
        }

        boolean left = repulsor.nextLeft(player, state);
        float charge = Mth.clamp((float)(now - state.handStart(left)) / ability.maxChargeTicks(), 0.0F, 1.0F);
        if (!fire(player, suit, SuitAccess.reactor(player), state, ability, charge, AbilityContext.NO_TARGETS)) {
            return false;
        }

        state.restartHand(left, now);
        return true;
    }

    private static void showCharge(ServerPlayer player, AbilityState state, Ability ability) {
        state.setChargePose(ability.pose(player));
        ModNetwork.sendToTrackingAndSelf(player, new ActionPosePacket(player.getId(), state.chargePose(), ability.aimed() ? ActionPose.HELD : 0, true));
    }

    private static void cancelCharge(ServerPlayer player, AbilityState state) {
        if (state.charging() != null) {
            state.charging().stopCharging(player);
        }

        state.stopCharging();
        ModNetwork.sendToTrackingAndSelf(player, new ActionPosePacket(player.getId(), ActionPose.NONE, 0, false));
    }

    private static void finishCharge(ServerPlayer player, SuitDefinition suit, AbilityState state) {
        Ability ability = state.charging();
        if (ability != null) {
            long held = player.level().getGameTime() - state.chargeStart();
            state.stopCharging();
            ability.stopCharging(player);
            float charge = Mth.clamp((float)held / ability.maxChargeTicks(), 0.0F, 1.0F);
            boolean fired = charge >= ability.minCharge() && fire(player, suit, SuitAccess.reactor(player), state, ability, charge, AbilityContext.NO_TARGETS);
            if (!fired) {
                ModNetwork.sendToTrackingAndSelf(player, new ActionPosePacket(player.getId(), ActionPose.NONE, 0, false));
            }
        }
    }

    private static boolean fire(ServerPlayer player, SuitDefinition suit, ItemStack chest, AbilityState state, Ability ability, float charge, int[] targets) {
        int cost = cost(suit, ability, charge);
        if (!hasEnergy(player, chest, cost)) {
            noEnergy(player, ability);
            return false;
        }

        int nanites = NaniteReserve.cost(suit, ability);
        if (!enoughNanites(player, suit, chest, nanites)) {
            return false;
        }

        AbilityContext ctx = new AbilityContext(player, suit, chest, state, charge, targets);
        if (!ability.activate(ctx)) {
            return false;
        }

        NaniteReserve.use(suit, chest, nanites);
        AcheronAuditor.witness(player, ability);

        StarkPlayerData.get(player).ifPresent(data -> data.suitMotion().fired(ability.slot(), charge, player.level().getGameTime()));
        spend(player, chest, cost);
        startCooldown(player, state, ability, scaledCooldown(player, suit, ability, ability.cooldownAfter(ctx)));
        return true;
    }

    private static void toggle(ServerPlayer player, SuitDefinition suit, ItemStack chest, AbilityState state, Ability ability, long now) {
        boolean on = !AbilityToggles.isOn(chest, ability);
        AbilityContext ctx = new AbilityContext(player, suit, chest, state, 1.0F, AbilityContext.NO_TARGETS);
        if (on) {
            if (!ability.canSwitchOn(ctx)) {
                return;
            }

            int cost = cost(suit, ability, 1.0F);
            if (!hasEnergy(player, chest, cost)) {
                noEnergy(player, ability);
                return;
            }

            if (!enoughNanites(player, suit, chest, NaniteReserve.cost(suit, ability))) {
                return;
            }

            spend(player, chest, cost);
            state.resetToggle(ability);
            AcheronAuditor.witness(player, ability);
        }

        AbilityToggles.set(chest, ability, on);
        ability.onToggle(ctx, on);
        startCooldown(player, state, ability, scaledCooldown(player, suit, ability, ability.cooldownAfter(ctx)));
    }

    /** Turns a toggle off from outside: its time is over, or something broke it. */
    public static void switchOff(ServerPlayer player, SuitDefinition suit, ItemStack chest, Ability ability) {
        StarkPlayerData.get(player).ifPresent(data -> {
            AbilityState state = data.abilities();
            AbilityContext ctx = new AbilityContext(player, suit, chest, state, 1.0F, AbilityContext.NO_TARGETS);
            AbilityToggles.set(chest, ability, false);
            ability.onToggle(ctx, false);
            startCooldown(player, state, ability, scaledCooldown(player, suit, ability, ability.cooldownAfter(ctx)));
        });
    }

    public static void tick(ServerPlayer player, StarkPlayerData data) {
        AbilityState state = data.abilities();
        SuitDefinition suit = SuitAccess.active(player);
        ItemStack chest = SuitAccess.reactor(player);
        if (AbilityToggles.anyOn(chest) && SuitAccess.drivenMech(player) == null && !SuitCapabilities.of(player).full()) {
            AbilityToggles.clear(chest);
        }

        if (suit != null && player.isAlive()) {
            long now = player.level().getGameTime();
            Ability charging = state.charging();
            if (charging != null && !charging.aimed() && now - state.chargeStart() > charging.maxChargeTicks() + 200) {
                finishCharge(player, suit, state);
            }

            charging = state.charging();
            if (charging != null) {
                Component obstacle = charging.obstacle(player);
                if (obstacle != null) {
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(obstacle, true));
                    cancelCharge(player, state);
                } else if (charging.aimed() && charging.pose(player) != state.chargePose()) {
                    // A hand has just left, or come back.
                    showCharge(player, state, charging);
                }
            }

            Ability channel = state.channel();
            if (channel != null) {
                channel.channelTick(new AbilityContext(player, suit, chest, state, state.channelPower(), AbilityContext.NO_TARGETS), state.channelTick());
                state.advanceChannel();
            }

            if (state.flareTicks() > 0) {
                FlaresAbility.deflect(player, FlaresAbility.radiusFor(suit));
                state.setFlareTicks(state.flareTicks() - 1);
            }

            tickToggles(player, suit, state, chest, now);
        } else {
            shutDown(player, state, chest);
        }
    }

    private static void tickToggles(ServerPlayer player, SuitDefinition suit, AbilityState state, ItemStack chest, long now) {
        List<Ability> active = AbilityToggles.active(chest);
        if (!active.isEmpty()) {
            float upkeep = 0.0F;

            for (Ability ability : active) {
                int limit = Math.round(AbilityTuning.value(suit, ability, "duration", 0.0F) * 20.0F);
                if (limit > 0 && ability.timeRuns(player) && state.tickToggle(ability) >= limit) {
                    switchOff(player, suit, chest, ability);
                    continue;
                }

                ability.toggleTick(new AbilityContext(player, suit, chest, state, 1.0F, AbilityContext.NO_TARGETS));
                upkeep += ability.upkeep();
            }

            int owed = state.addUpkeep(upkeep * CommonConfig.ENERGY_MULTIPLIER.get().floatValue() * costScale(suit), now % 10L == 0L);
            if (owed > 0 && !player.getAbilities().instabuild) {
                if (SuitEnergy.extract(player, owed, false) < owed) {
                    AbilityToggles.clear(chest);
                    ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.ability.power_lost"), true));
                }
            }
        }
    }

    private static void shutDown(ServerPlayer player, AbilityState state, ItemStack chest) {
        if (state.charging() != null || state.channel() != null) {
            state.stopCharging();
            state.stopChannel();
            ModNetwork.sendToTrackingAndSelf(player, new ActionPosePacket(player.getId(), ActionPose.NONE, 0, false));
        }

        state.setFlareTicks(0);
        if (chest.getItem() instanceof SuitArmorItem && AbilityToggles.anyOn(chest)) {
            AbilityToggles.clear(chest);
        }
    }

    private static int cost(SuitDefinition suit, Ability ability, float charge) {
        return Math.round(ability.energyCost(suit, charge) * CommonConfig.ENERGY_MULTIPLIER.get().floatValue() * costScale(suit));
    }

    public static float costScale(SuitDefinition suit) {
        return suit.has(SuitTrait.EFFICIENT_REACTOR) ? 0.6F : 1.0F;
    }

    private static int scaledCooldown(ServerPlayer player, SuitDefinition suit, Ability ability, int ticks) {
        float scale = AbilityTuning.passive(suit, "weapon_cooldown", 1.0F);
        if (suit.has(SuitTrait.OVERCHARGED_REPULSORS) && (ability.slot() == AbilitySlot.REPULSOR || ability.slot() == AbilitySlot.UNIBEAM)) {
            scale *= 0.75F;
        }

        if (player.hasEffect(ModEffects.OVERDRIVE.get())) {
            scale *= 0.5F;
        }

        return Math.round(ticks * scale);
    }

    public static void lockout(ServerPlayer player, Ability ability, int ticks) {
        StarkPlayerData.get(player).ifPresent(data -> {
            long now = player.level().getGameTime();
            int left = Math.max(ticks, data.abilities().cooldownLeft(ability, now));
            data.abilities().setCooldown(ability, now + left);
            ModNetwork.sendToPlayer(player, new AbilityCooldownPacket(ability.id(), left));
        });
    }

    private static boolean hasEnergy(ServerPlayer player, ItemStack chest, int cost) {
        return player.getAbilities().instabuild || SuitEnergy.extract(player, cost, true) >= cost;
    }

    private static void spend(ServerPlayer player, ItemStack chest, int cost) {
        if (!player.getAbilities().instabuild) {
            SuitEnergy.extract(player, cost, false);
        }
    }

    private static void startCooldown(ServerPlayer player, AbilityState state, Ability ability, int base) {
        int ticks = Math.round(base * CommonConfig.ABILITY_COOLDOWN_MULTIPLIER.get().floatValue());
        if (ticks > 0) {
            state.setCooldown(ability, player.level().getGameTime() + ticks);
            ModNetwork.sendToPlayer(player, new AbilityCooldownPacket(ability.id(), ticks));
        }
    }

    private static boolean enoughNanites(ServerPlayer player, SuitDefinition suit, ItemStack chest, int cost) {
        int free = cost == 0 ? 0 : NaniteReserve.free(suit, chest);
        if (cost > free) {
            ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.no_nanites", cost, free), true));
            return false;
        }

        return true;
    }

    private static void noEnergy(ServerPlayer player, Ability ability) {
        ModNetwork.sendToPlayer(player, new HudMessagePacket(Component.translatable("hud.starkarmory.ability.no_energy", ability.displayName()), true));
    }
}
