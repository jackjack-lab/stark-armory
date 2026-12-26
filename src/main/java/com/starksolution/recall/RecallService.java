package com.starksolution.recall;

import net.minecraft.util.Mth;
import com.starksolution.energy.ChestReactor;
import com.starksolution.suit.NanoReactors;
import java.util.List;
import net.minecraft.core.GlobalPos;
import com.starksolution.suit.PlatformSuits;
import com.starksolution.dressing.Platforms;
import com.starksolution.block.entity.DressingPlatformBlockEntity;
import com.starksolution.energy.SuitPowerHandler;
import com.starksolution.suit.SuitCapabilities;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.ArmoryState;
import com.starksolution.armory.Depot;
import com.starksolution.armory.Orbit;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.config.CommonConfig;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.MechEntity;
import com.starksolution.entity.SuitShellEntity;
import com.starksolution.item.RecallBraceletsItem;
import com.starksolution.item.SuitArmorItem;
import com.starksolution.item.SuitcaseItem;
import com.starksolution.registry.ModSounds;
import com.starksolution.suit.DeployType;
import com.starksolution.suit.SuitAccess;
import com.starksolution.suit.SuitDamage;
import com.starksolution.suit.SuitDefinition;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class RecallService {
    public static final double ALLY_RANGE = 32.0;

    private RecallService() {
    }

    /** The nanites of the reactor in the chest: out, or back in. False if there are none. */
    public static boolean nano(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        ArmoryRecord worn = data.get(SuitIds.wornWhole(player));
        ChestReactor reactor = NanoReactors.reactor(player);
        ArmoryRecord own = reactor == null || reactor.nano() == null ? null : data.get(reactor.nanoId());
        if (worn != null && worn.suit() != null && isNano(worn.suit()) && (worn.owner().equals(player.getUUID()) || NanoReactors.applies(worn.suit()))) {
            // Whatever is left in the reactor: the nanites always have enough of their own to come back.
            stow(player, worn);
        } else if (own != null && !reactor.out()) {
            formOwn(player, own);
        } else if (own != null && own.state() == ArmoryState.SHELL) {
            call(player, own.id(), null);
        } else {
            // Extremis lives in the body and has no reactor.
            ArmoryRecord inside = data.get(lastSuit(player, data));
            if (inside == null || inside.state() != ArmoryState.STOWED || !inside.heldBy(player.getUUID()) || !inside.owner().equals(player.getUUID())) {
                return false;
            }

            call(player, inside.id(), null);
        }

        return true;
    }

    /** The nanites if there are any, else the suit used last. */
    public static void callLast(ServerPlayer player) {
        if (!nano(player)) {
            UUID last = lastSuit(player, ArmorySavedData.get(player.server));
            if (last == null) {
                RecallFx.say(player, "message.starkarmory.no_registered_suits");
            } else {
                call(player, last, null);
            }
        }
    }

    /** The call key, tapped. */
    public static void callKey(ServerPlayer player) {
        callLast(player);
    }

    /** Its pieces fly on their own and find the body without implants. */
    public static boolean inPieces(SuitDefinition suit) {
        return !suit.mech() && !isNano(suit) && !PlatformSuits.needs(suit) && suit.deployType() != DeployType.DROP_POD
            && (suit.modular() || suit.deployType() == DeployType.PIECES);
    }

    /** Whether a called suit goes straight onto the body instead of landing beside the player. */
    public static boolean ontoBody(ServerPlayer player, ArmoryRecord record) {
        ChestReactor reactor = NanoReactors.reactor(player);
        return RecallImplant.has(player)
            || inPieces(record.suit())
            || record.suit().deployType() == DeployType.AUTOCATCH && RecallBraceletsItem.carries(player)
            || reactor != null && record.id().equals(reactor.nanoId());
    }

    /** A nanotech suit that is in a case with its reactor, or standing somewhere: first the reactor goes into the chest. */
    private static void bring(ServerPlayer player, ArmoryRecord record, SuitDefinition suit) {
        ChestReactor reactor = NanoReactors.reactor(player);
        if (reactor == null || reactor.out()) {
            NanoReactors.say(player, "nano_compress_first");
            return;
        }
        SuitSource source = SuitSource.take(player.server, player, record, false);
        if (source == null) {
            RecallFx.say(player, "message.starkarmory.suit_unreachable_loose");
            return;
        }
        if (source.feet() != null) {
            RecallGesture.point(player, source.feet().add(0.0, 1.0, 0.0));
        }
        if (NanoReactors.install(player, NanoReactors.pack(suit, source.items()))) {
            ArmoryRecord installed = ArmorySavedData.get(player.server).get(reactor.nanoId());
            formOwn(player, installed);
        }
    }

    /** The suit runs out of the reactor in the player's own chest. */
    private static void formOwn(ServerPlayer player, ArmoryRecord record) {
        SuitDefinition suit = record.suit();
        if (suit != null) {
            if (DeliveryManager.isBusy(record.id())) {
                RecallFx.say(player, "message.starkarmory.suit_on_its_way");
            } else if (SuitAccess.drivenMech(player) != null) {
                RecallFx.say(player, "message.starkarmory.leave_mech_first");
            } else if (!SuitPowerHandler.strongEnough(player, suit)) {
                RecallFx.say(player, "message.starkarmory.reactor_too_weak", CommonConfig.NANOTECH_LEVEL.get());
            } else if (NanoReactors.undress(player)) {
                if (!formNano(player, player, record, suit, player.serverLevel())) {
                    RecallFx.say(player, "message.starkarmory.suit_unreachable_loose");
                    return;
                }
                ArmorySavedData.get(player.server).changed(record);
                StarkPlayerData.get(player).ifPresent(stark -> stark.setLastSuit(record.id()));
                RecallFx.hud(player, Component.translatable("hud.starkarmory.nano_forming", Component.translatable(suit.translationKey())), false);
            }
        }
    }

    public static void call(ServerPlayer caller, UUID recordId, @Nullable ServerPlayer ally) {
        ArmorySavedData data = ArmorySavedData.get(caller.server);
        ArmoryRecord record = data.get(recordId);
        SuitDefinition suit = record == null ? null : record.suit();
        if (record != null && suit != null && record.owner().equals(caller.getUUID())) {
            LivingEntity wearer = ally != null ? ally : caller;
            if (ally == null && Platforms.wear(caller, record)) {
                return;
            }
            if (NanoReactors.applies(suit) && ally == null && record.state().recallable() && !DeliveryManager.isBusy(recordId) && !NanoReactors.worn(caller)) {
                ChestReactor reactor = NanoReactors.reactor(caller);
                if (reactor == null || !recordId.equals(reactor.nanoId())) {
                    bring(caller, record, suit);
                    return;
                }
                if (record.state() == ArmoryState.STOWED) {
                    formOwn(caller, record);
                    return;
                }
                if (!NanoReactors.undress(caller)) {
                    return;
                }
            }
            boolean bracelets = suit.deployType() == DeployType.AUTOCATCH && RecallBraceletsItem.carries(caller);
            if (!RecallImplant.has(caller) && !bracelets && !(ally == null && (inPieces(suit) || suit.mech()))) {
                RecallFx.say(caller, "message.starkarmory.implant_required");
            } else if (DeliveryManager.isBusy(recordId) || record.state() == ArmoryState.IN_FLIGHT || shellComing(caller, record)) {
                RecallFx.say(caller, "message.starkarmory.suit_on_its_way");
            } else if (!record.state().recallable()) {
                RecallFx.say(
                    caller,
                    record.state() == ArmoryState.WORN && record.heldBy(wearer.getUUID())
                        ? "message.starkarmory.suit_already_worn"
                        : "message.starkarmory.suit_unreachable_" + record.state().name().toLowerCase(Locale.ROOT)
                );
            } else if (Depot.waiting(caller.server, record) > 0) {
                RecallFx.say(caller, "message.starkarmory.deposit_waiting", Component.translatable(suit.translationKey()), Depot.clock(Depot.waiting(caller.server, record)));
            } else if (record.state() == ArmoryState.ORBIT && SpawnPoints.podLanding((ServerLevel)wearer.level(), wearer) == null) {
                Orbit.refuse(caller);
            } else if (NanoReactors.worn(wearer)) {
                RecallFx.say(caller, "message.starkarmory.nano_compress_first");
            } else if (record.state() == ArmoryState.STOWED && !record.heldBy(wearer.getUUID())) {
                RecallFx.say(caller, "message.starkarmory.suit_unreachable_stowed");
            } else if (SuitAccess.drivenMech(wearer) != null) {
                RecallFx.say(caller, "message.starkarmory.leave_mech_first");
            } else if (wearer instanceof Player body && !SuitPowerHandler.strongEnough(body, suit)) {
                RecallFx.say(caller, "message.starkarmory.reactor_too_weak", CommonConfig.NANOTECH_LEVEL.get());
            } else {
                ServerLevel level = (ServerLevel)wearer.level();
                boolean ok;
                if (PlatformSuits.needs(suit)) {
                    DressingPlatformBlockEntity platform = Platforms.nearestFree(level, wearer.position(), CommonConfig.PLATFORM_CALL_RANGE.get());
                    if (record.state() == ArmoryState.PLATFORM && record.dimension().equals(level.dimension())
                        && record.pos().distToCenterSqr(wearer.position()) <= Mth.square(CommonConfig.PLATFORM_CALL_RANGE.get().doubleValue())) {
                        RecallFx.say(caller, "message.starkarmory.platform_waiting", Component.translatable(suit.translationKey()));
                        return;
                    }

                    if (platform == null) {
                        RecallFx.say(caller, "message.starkarmory.no_free_platform", Component.translatable(suit.translationKey()));
                        return;
                    }

                    platform.reserve();
                    ok = flyShell(caller, wearer, record, suit, level, false, platform);
                } else if (suit.deployType() == DeployType.EXTREMIS) {
                    if (!(wearer instanceof Player body) || !feedExtremis(body)) {
                        RecallFx.say(caller, "message.starkarmory.extremis_hungry");
                        return;
                    }

                    ok = formNano(caller, wearer, record, suit, level);
                } else if (isNano(suit)) {
                    ok = formNano(caller, wearer, record, suit, level);
                } else if (suit.mech() || suit.deployType() == DeployType.DROP_POD) {
                    ok = dropPod(caller, wearer, record, suit, level);
                } else if (!inPieces(suit)) {
                    ok = flyShell(caller, wearer, record, suit, level, suit.deployType() == DeployType.AUTOCATCH, null);
                } else {
                    ok = flyPieces(caller, wearer, record, suit, level);
                }

                if (!ok) {
                    RecallFx.say(caller, "message.starkarmory.suit_unreachable_loose");
                } else {
                    record.lend(ally == null ? null : ally.getUUID());
                    data.changed(record);
                    if (ally == null) {
                        StarkPlayerData.get(caller).ifPresent(stark -> stark.setLastSuit(recordId));
                    }

                    Component name = Component.translatable(suit.translationKey());
                    RecallFx.say(
                        caller,
                        ally == null ? "message.starkarmory.suit_called" : "message.starkarmory.suit_sent_to",
                        name,
                        ally == null ? "" : ally.getDisplayName()
                    );
                    if (ally != null) {
                        RecallFx.hud(ally, Component.translatable("hud.starkarmory.suit_incoming", caller.getDisplayName(), name), false);
                    }
                }
            }
        } else {
            RecallFx.say(caller, "message.starkarmory.suit_not_registered");
        }
    }

    @Nullable
    private static UUID lastSuit(ServerPlayer player, ArmorySavedData data) {
        UUID last = StarkPlayerData.get(player).map(StarkPlayerData::lastSuit).orElse(null);
        ArmoryRecord record = data.get(last);
        if (record != null && record.owner().equals(player.getUUID())) {
            return last;
        }

        for (ArmoryRecord owned : data.owned(player.getUUID())) {
            if (owned.state().recallable()) {
                return owned.id();
            }
        }

        return null;
    }

    private static boolean shellComing(ServerPlayer caller, ArmoryRecord record) {
        if (record.state() == ArmoryState.SHELL && record.holder() != null) {
            ServerLevel there = caller.server.getLevel(record.dimension());
            return (there == null ? null : there.getEntity(record.holder())) instanceof SuitShellEntity shell && shell.mode().flying();
        } else {
            return false;
        }
    }

    private static boolean isNano(SuitDefinition suit) {
        return suit.nanotech() || suit.deployType() == DeployType.NANO || suit.deployType() == DeployType.EXTREMIS;
    }

    private static boolean feedExtremis(Player body) {
        if (body.getAbilities().instabuild) {
            return true;
        }

        FoodData food = body.getFoodData();
        int cost = CommonConfig.EXTREMIS_FOOD_COST.get();
        if (food.getFoodLevel() < cost) {
            return false;
        }

        food.setFoodLevel(food.getFoodLevel() - cost);
        return true;
    }

    private static boolean formNano(ServerPlayer caller, LivingEntity wearer, ArmoryRecord record, SuitDefinition suit, ServerLevel level) {
        SuitSource source = SuitSource.take(caller.server, wearer, record, false);
        if (source == null) {
            return false;
        }

        if (source.feet() != null) {
            RecallGesture.point(caller, source.feet().add(0.0, 1.0, 0.0));
        }

        DeliveryManager.start(
            new AssemblyDelivery(level, record.id(), wearer, caller.getUUID(), suit, source.items(), AssemblyDelivery.Style.NANO, Map.of(), false)
        );
        return true;
    }

    private static boolean flyPieces(ServerPlayer caller, LivingEntity wearer, ArmoryRecord record, SuitDefinition suit, ServerLevel level) {
        SuitSource source = SuitSource.take(caller.server, wearer, record, false);
        if (source == null) {
            return false;
        }

        Map<SuitPiece, Vec3> spawns;
        Vec3 from;
        if (source.near() && source.feet() != null) {
            spawns = SpawnPoints.body(source.feet(), source.yaw());
            from = source.feet().add(0.0, 1.0, 0.0);
        } else {
            from = SpawnPoints.far(level, wearer, source.feet());
            spawns = SpawnPoints.scatter(from, level.random);
        }

        RecallGesture.point(caller, from);
        DeliveryManager.start(
            new AssemblyDelivery(
                level, record.id(), wearer, caller.getUUID(), suit, source.items(), AssemblyDelivery.Style.FLY, spawns, source.fromCase() && source.near()
            ).through(CaseDoor.at(level, source.glass()))
        );
        return true;
    }

    private static boolean flyShell(ServerPlayer caller, LivingEntity wearer, ArmoryRecord record, SuitDefinition suit, ServerLevel level, boolean catchMode, @Nullable DressingPlatformBlockEntity platform) {
        SuitSource source = SuitSource.take(caller.server, wearer, record, true);
        if (source == null) {
            return false;
        }

        SuitShellEntity shell = source.shell();
        if (shell == null) {
            Vec3 start;
            if (source.near() && source.feet() != null) {
                start = source.feet();
            } else if (catchMode) {
                start = SpawnPoints.intercept(level, wearer, source.feet());
            } else {
                start = SpawnPoints.far(level, wearer, source.feet()).subtract(0.0, 0.95, 0.0);
            }

            shell = SuitShellEntity.forSuit(level, suit, source.items(), start, source.yaw(), record.id(), caller.getUUID());
            record.setShell(shell.getUUID(), level.dimension(), BlockPos.containing(start), source.items());
            level.addFreshEntity(shell);
        }

        if (platform != null) {
            shell.flyHome(GlobalPos.of(level.dimension(), platform.getBlockPos()));
        } else {
            shell.flyTo(wearer, catchMode, 0);
        }

        source.sendOut(shell);
        RecallGesture.point(caller, shell.position().add(0.0, 1.0, 0.0));
        return true;
    }

    private static boolean dropPod(ServerPlayer caller, LivingEntity wearer, ArmoryRecord record, SuitDefinition suit, ServerLevel level) {
        Vec3 landing = SpawnPoints.podLanding(level, wearer);
        if (landing == null) {
            return flyShell(caller, wearer, record, suit, level, false, null);
        } else {
            SuitSource source = SuitSource.take(caller.server, wearer, record, true);
            if (source == null) {
                return false;
            } else if (source.shell() != null) {
                // Up and down again: no machine of that size finds its way between houses and trees.
                source.shell().climbForPod(wearer, landing);
                RecallGesture.point(caller, source.shell().position().add(0.0, 1.0, 0.0));
                return true;
            } else if (source.glass() != null) {
                SuitShellEntity shell = SuitShellEntity.forSuit(level, suit, source.items(), source.feet(), source.yaw(), record.id(), caller.getUUID());
                record.setShell(shell.getUUID(), level.dimension(), source.glass(), source.items());
                level.addFreshEntity(shell);
                shell.climbForPod(wearer, landing);
                source.sendOut(shell);
                RecallGesture.point(caller, source.feet().add(0.0, 1.0, 0.0));
                return true;
            } else {
                RecallGesture.point(caller, landing.add(0.0, 40.0, 0.0));
                DropPodDelivery.launch(level, record.id(), wearer, caller.getUUID(), suit, source.items(), landing);
                return true;
            }
        }
    }

    public static void sendBack(ServerPlayer player) {
        ArmorySavedData data = ArmorySavedData.get(player.server);
        MechEntity mech = SuitAccess.drivenMech(player);
        if (mech != null) {
            sendMechBack(player, mech, data.get(mech.recordId()));
        } else {
            ArmoryRecord record = data.get(SuitIds.wornWhole(player));
            SuitDefinition suit = record == null ? null : record.suit();
            if (PlatformSuits.worn(player)) {
                PlatformSuits.refuse(player, true);
            } else if (record == null || suit == null || !record.owner().equals(player.getUUID())) {
                RecallFx.say(player, "message.starkarmory.suit_not_registered");
            } else if (NanoReactors.applies(suit)) {
                stow(player, record);
            } else if (!DeliveryManager.isBusy(record.id())) {
                if (record.home() == null) {
                    RecallFx.say(player, "message.starkarmory.suit_no_home");
                } else {
                    if (!suit.modular() && suit.deployType() != DeployType.PIECES) {
                        SuitShellEntity shell = stepOut(player);
                        if (shell != null) {
                            shell.flyHome(record.home());
                        }
                    } else {
                        NonNullList<ItemStack> worn = NonNullList.withSize(4, ItemStack.EMPTY);

                        for (EquipmentSlot slot : SuitRack.SLOTS) {
                            worn.set(SuitRack.index(slot), player.getItemBySlot(slot));
                        }

                        record.setInFlight(player.level().dimension(), player.blockPosition());
                        data.changed(record);
                        DeliveryManager.start(new ReturnDelivery(player.serverLevel(), record.id(), player, suit, record.home(), worn));
                    }

                    RecallFx.say(player, "message.starkarmory.suit_sent_home", Component.translatable(suit.translationKey()));
                }
            }
        }
    }

    private static void sendMechBack(ServerPlayer player, MechEntity mech, @Nullable ArmoryRecord record) {
        SuitDefinition suit = mech.suit();
        if (record == null || suit == null || !record.owner().equals(player.getUUID())) {
            RecallFx.say(player, "message.starkarmory.suit_not_registered");
        } else {
            player.stopRiding();
            mech.flyHome(null);
            RecallFx.say(player, "message.starkarmory.mech_sent_up", Component.translatable(suit.translationKey()));
        }
    }

    public static void leaveStanding(ServerPlayer player) {
        if (SuitAccess.drivenMech(player) != null) {
            player.stopRiding();
        } else {
            SuitDefinition suit = SuitCapabilities.wornSuit(player);
            if (suit == null) {
                RecallFx.say(player, "message.starkarmory.no_full_suit");
            } else if (PlatformSuits.needs(suit)) {
                PlatformSuits.refuse(player, true);
            } else if (suit.deployType() == DeployType.SUITCASE) {
                packSuitcase(player, suit);
            } else {
                SuitShellEntity shell = stepOut(player);
                if (shell != null) {
                    if (suit.sentry()) {
                        shell.guard(shell.position());
                        RecallFx.say(player, "message.starkarmory.sentry_on", Component.translatable(suit.translationKey()));
                    } else {
                        RecallFx.say(player, "message.starkarmory.suit_left_standing");
                    }
                }
            }
        }
    }

    public static void suitJump(ServerPlayer player, SuitShellEntity next) {
        boolean stuckIn = PlatformSuits.worn(player);
        if (stuckIn || PlatformSuits.needs(next.suit())) {
            PlatformSuits.refuse(player, stuckIn);
            return;
        }

        ChestReactor reactor = NanoReactors.reactor(player);
        if (next.carriesReactor() && reactor != null && reactor.out()) {
            NanoReactors.say(player, "nano_compress_first");
            return;
        }
        SuitShellEntity previous = stepOut(player);
        if (previous == null) {
            RecallFx.say(player, "message.starkarmory.suit_jump_blocked");
        } else {
            SuitDefinition left = previous.suit();
            if (left != null && left.sentry()) {
                previous.follow();
            }

            next.enter(player);
        }
    }

    private static void packSuitcase(ServerPlayer player, SuitDefinition suit) {
        UUID id = SuitIds.wornWhole(player);
        if (!DeliveryManager.isBusy(id)) {
            NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);

            for (EquipmentSlot slot : SuitRack.SLOTS) {
                items.set(SuitRack.index(slot), player.getItemBySlot(slot));
                player.setItemSlot(slot, ItemStack.EMPTY);
            }

            ArmorySavedData data = ArmorySavedData.get(player.server);
            ArmoryRecord record = data.get(id);
            if (record != null) {
                record.setLoose(player.level().dimension(), player.blockPosition());
                data.changed(record);
            }

            SuitDamage.giveOrDrop(player, SuitcaseItem.holding(suit, items));
            RecallFx.release(player.serverLevel(), player, SuitPiece.CHEST);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.FACEPLATE_CLOSE.get(), SoundSource.PLAYERS, 1.0F, 1.5F);
            RecallFx.say(player, "message.starkarmory.suit_packed", Component.translatable(suit.translationKey()));
        }
    }

    @Nullable
    public static SuitShellEntity stepOut(ServerPlayer player) {
        SuitDefinition suit = SuitCapabilities.wornSuit(player);
        if (suit != null && !suit.mech()) {
            UUID id = SuitIds.wornWhole(player);
            if (DeliveryManager.isBusy(id)) {
                return null;
            }

            ArmorySavedData data = ArmorySavedData.get(player.server);
            ArmoryRecord record = data.get(id);
            NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);

            for (EquipmentSlot slot : SuitRack.SLOTS) {
                items.set(SuitRack.index(slot), player.getItemBySlot(slot));
                player.setItemSlot(slot, ItemStack.EMPTY);
            }

            ServerLevel level = player.serverLevel();
            UUID owner = record != null ? record.owner() : player.getUUID();
            SuitShellEntity shell = SuitShellEntity.forSuit(level, suit, items, player.position(), player.yBodyRot, record == null ? null : record.id(), owner);
            if (record != null) {
                record.setShell(shell.getUUID(), level.dimension(), player.blockPosition(), items);
                data.changed(record);
            }

            level.addFreshEntity(shell);
            StepOut.move(player);
            RecallFx.release(level, shell, SuitPiece.CHEST);
            return shell;
        } else {
            return null;
        }
    }

    private static void stow(ServerPlayer player, ArmoryRecord record) {
        if (!DeliveryManager.isBusy(record.id())) {
            NonNullList<ItemStack> worn = NonNullList.withSize(4, ItemStack.EMPTY);

            for (EquipmentSlot slot : SuitRack.SLOTS) {
                worn.set(SuitRack.index(slot), player.getItemBySlot(slot));
            }

            record.setInFlight(player.level().dimension(), player.blockPosition());
            ArmorySavedData.get(player.server).changed(record);
            DeliveryManager.start(new NanoStowDelivery(player.serverLevel(), record.id(), player, worn));
        }
    }

    @Nullable
    public static HallOfArmorBlockEntity loadedCase(ServerLevel level, ArmoryRecord record) {
        BlockPos pos = record.pos();
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof HallOfArmorBlockEntity hall) {
            return record.id().equals(SuitIds.common(hall.rack().stacks())) ? hall : null;
        } else {
            return null;
        }
    }
}
