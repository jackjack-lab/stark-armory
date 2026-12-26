package com.starksolution.suit;

import com.starksolution.StarkSolution;
import com.starksolution.ability.AbilityContext;
import com.starksolution.ability.AbilityManager;
import com.starksolution.ability.AbilityTuning;
import com.starksolution.ability.MechRubble;
import com.starksolution.energy.SuitEnergy;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraftforge.event.entity.player.PlayerEvent.HarvestCheck;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.Orbit;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.entity.MechEntity;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.recall.DeliveryManager;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "starkarmory")
public final class MechEvents {
    private static final float DIG_SPEED = 8.0F;
    private static final int DIG_COST = 40;

    private MechEvents() {
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            MechEntity mech = SuitAccess.drivenMech(player);
            DamageSource source = event.getSource();
            if (mech != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !inside(source)) {
                event.setCanceled(true);
                if (!source.is(DamageTypes.IN_WALL) && !source.is(DamageTypes.DROWN) && !source.is(DamageTypes.FALL)) {
                    if (source.getEntity() != player && source.getEntity() != mech) {
                        mech.hurt(source, event.getAmount());
                    }
                }
            }
        }
    }

    /** Hunger, poison and wither are in the body of the pilot: no plating takes them. */
    private static boolean inside(DamageSource source) {
        return source.is(DamageTypes.STARVE) || source.getEntity() == null && (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.WITHER));
    }

    /** Up to what needs iron. */
    @SubscribeEvent
    public static void onHarvest(HarvestCheck event) {
        MechEntity mech = SuitAccess.drivenMech(event.getEntity());
        if (mech != null && mech.digs() && !event.canHarvest() && !event.getTargetBlock().is(BlockTags.NEEDS_DIAMOND_TOOL)) {
            event.setCanHarvest(true);
        }
    }

    /** The game slows down whoever does not touch the ground five times: the pilot never does, the machine is what counts. */
    @SubscribeEvent
    public static void onDigSpeed(BreakSpeed event) {
        Player player = event.getEntity();
        MechEntity mech = SuitAccess.drivenMech(player);
        if (mech != null) {
            float speed = player.onGround() ? event.getNewSpeed() : event.getNewSpeed() * 5.0F;
            event.setNewSpeed(mech.digs() && mech.suit() != null ? Math.max(speed, AbilityTuning.passive(mech.suit(), "dig_speed", DIG_SPEED)) : speed);
        }
    }

    @SubscribeEvent
    public static void onDug(BreakEvent event) {
        MechEntity mech = SuitAccess.drivenMech(event.getPlayer());
        if (mech != null && !MechRubble.crushing() && !event.getPlayer().getAbilities().instabuild) {
            SuitEnergy.extract(mech.reactor(), DIG_COST, false);
        }
    }

    @SubscribeEvent
    public static void onStroke(LeftClickBlock event) {
        if (!event.getLevel().isClientSide) {
            MechEntity mech = SuitAccess.drivenMech(event.getEntity());
            if (mech != null) {
                mech.digging(event.getAction() == LeftClickBlock.Action.START || event.getAction() == LeftClickBlock.Action.CLIENT_HOLD);
            }
        }
    }

    /** The left button is an arm of the machine, with the energy and the pauses of its punch. */
    @SubscribeEvent
    public static void onHit(AttackEntityEvent event) {
        if (event.getTarget() instanceof LivingEntity && SuitAccess.drivenMech(event.getEntity()) != null) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer player) {
                AbilityManager.onInput(player, StarkSolution.id("mech_punch"), true, AbilityContext.NO_TARGETS);
            }
        }
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 20 == 3 && player.isAlive() && !player.isSpectator()) {
            Orbit.collect(player);
        }

        if (!player.isPassenger() && !player.isSpectator() && player.isAlive()) {
            SuitDefinition suit = SuitCapabilities.wornSuit(player);
            if (suit != null && suit.mech()) {
                UUID id = SuitIds.wornWhole(player);
                if (!DeliveryManager.isBusy(id)) {
                    NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);

                    for (EquipmentSlot slot : SuitRack.SLOTS) {
                        items.set(SuitRack.index(slot), player.getItemBySlot(slot));
                        player.setItemSlot(slot, ItemStack.EMPTY);
                    }

                    ServerLevel level = player.serverLevel();
                    ArmorySavedData data = ArmorySavedData.get(player.server);
                    ArmoryRecord record = data.get(id);
                    MechEntity mech = MechEntity.create(
                        level,
                        suit,
                        items,
                        player.position(),
                        player.getYRot(),
                        record == null ? null : record.id(),
                        record == null ? player.getUUID() : record.owner()
                    );
                    if (record != null) {
                        record.setShell(mech.getUUID(), level.dimension(), player.blockPosition(), items);
                        data.changed(record);
                    }

                    level.addFreshEntity(mech);
                    mech.enter(player);
                }
            }
        }
    }
}
