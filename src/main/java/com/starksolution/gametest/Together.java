package com.starksolution.gametest;

import com.mojang.authlib.GameProfile;
import com.starksolution.StarkSolution;
import com.starksolution.ability.AbilityManager;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.armory.SuitIds;
import com.starksolution.block.entity.HallOfArmorBlockEntity;
import com.starksolution.block.entity.SuitRack;
import com.starksolution.data.StarkPlayerData;
import com.starksolution.entity.MechEntity;
import com.starksolution.recall.RecallService;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModBlocks;
import com.starksolution.suit.NanoReactors;
import com.starksolution.suit.SuitCapabilities;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** The server's part of tools/check_together.sh: a real server, one real player over the network and a second one moved from here. The player asks for each step in the chat. */
@EventBusSubscriber(modid = "starkarmory", value = Dist.DEDICATED_SERVER)
public final class Together {
    private static final boolean ON = System.getenv("STARK_TOGETHER") != null;
    private static ServerPlayer guest;
    private static ArmoryRecord called;

    private Together() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (ON && event.phase == TickEvent.Phase.END && guest != null) {
            guest.doTick();
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        String text = event.getRawText();
        if (ON && text.startsWith("step:")) {
            event.setCanceled(true);
            ServerPlayer player = event.getPlayer();
            player.server.execute(() -> {
                try {
                    step(player, player.serverLevel(), text.substring(5));
                    StarkSolution.LOGGER.info("TOGETHER server {} done", text);
                } catch (Throwable error) {
                    StarkSolution.LOGGER.error("TOGETHER server " + text, error);
                }
            });
        }
    }

    private static void dress(ServerPlayer player, String suit) {
        TestSuits.wear(player, TestSuits.suit(suit), SuitPiece.BODY.toArray(new SuitPiece[0]));
    }

    private static void strip(ServerPlayer player) {
        for (EquipmentSlot slot : SuitRack.SLOTS) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static void put(ServerLevel level, int x, int z, Block block) {
        level.setBlock(new BlockPos(x, -60, z), block.defaultBlockState(), 3);
    }

    private static void step(ServerPlayer player, ServerLevel level, String step) {
        switch (step) {
            case "dress" -> {
                level.setDayTime(6000L);
                player.setGameMode(GameType.SURVIVAL);
                player.teleportTo(level, 0.5, -60.0, 0.5, 0.0F, 0.0F);
                dress(player, "mark_3");
                GameProfile profile = new GameProfile(UUID.randomUUID(), "Guest");
                guest = new ServerPlayer(level.getServer(), level, profile);
                guest.connection = new FakePlayer(level, profile).connection;
                guest.setPos(0.5, -60.0, 7.5);
                guest.setYRot(180.0F);
                guest.setYHeadRot(180.0F);
                player.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(guest)));
                level.addNewPlayer(guest);
                dress(guest, "mark_7");
                put(level, -2, 1, ModBlocks.STARK_WORKBENCH.get());
                put(level, -2, -1, ModBlocks.REPAIR_STATION.get());
                put(level, 2, 1, ModBlocks.PROTOTYPE_BENCH.get());
                put(level, 2, -1, ModBlocks.ASSISTANT_CORE.get());
            }
            case "hurt" -> StarkSolution.LOGGER.info("TOGETHER guest health {} integrity {}", guest.getHealth(), SuitCapabilities.of(guest).energy(guest));
            case "shoot" -> {
                AbilityManager.onInput(guest, new ResourceLocation("starkarmory", "repulsor"), true, new int[0]);
                guest.setXRot(-20.0F);
            }
            case "fire" -> StarkSolution.LOGGER.info("TOGETHER guest fires {}", AbilityManager.fireAimed(guest));
            case "store" -> {
                strip(player);
                BlockPos pos = new BlockPos(5, -60, 5);
                level.setBlock(pos, ModBlocks.HALL_OF_ARMOR.get().defaultBlockState(), 3);
                HallOfArmorBlockEntity hall = (HallOfArmorBlockEntity) level.getBlockEntity(pos);
                ArmorySavedData data = ArmorySavedData.get(player.server);
                data.hallOwner(GlobalPos.of(level.dimension(), pos), player.getUUID(), false);
                NonNullList<ItemStack> items = TestSuits.items(TestSuits.suit("mark_42"));
                called = data.create(UUID.randomUUID(), player.getUUID(), TestSuits.suit("mark_42"));
                for (EquipmentSlot slot : SuitRack.SLOTS) {
                    ItemStack stack = items.get(SuitRack.index(slot));
                    SuitIds.stamp(stack, called.id());
                    hall.rack().set(slot, stack);
                }

                called.setHall(level.dimension(), pos, hall.rack().stacks());
                StarkPlayerData.get(player).ifPresent(own -> own.setImplant(true));
            }
            case "call" -> RecallService.call(player, called.id(), null);
            case "nano" -> {
                strip(guest);
                dress(guest, "mark_50");
                guest.teleportTo(0.5, -60.0, 4.5);
            }
            case "stow" -> StarkSolution.LOGGER.info("TOGETHER guest stows {}", NanoReactors.undress(guest));
            case "mech" -> {
                MechEntity mech = MechEntity.create(level, TestSuits.suit("iron_monger"), TestSuits.items(TestSuits.suit("iron_monger")), player.position().add(0.0, 0.0, -8.0), 0.0F, null, player.getUUID());
                level.addFreshEntity(mech);
                mech.enter(player);
            }
            case "leave" -> player.stopRiding();
            case "die" -> player.kill();
            case "where" -> StarkSolution.LOGGER.info("TOGETHER the called suit is {} at {}", called.state(), called.pos());
            case "end" -> level.getServer().halt(false);
            default -> StarkSolution.LOGGER.error("TOGETHER no step {}", step);
        }
    }
}
