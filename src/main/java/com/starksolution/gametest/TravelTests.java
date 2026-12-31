package com.starksolution.gametest;

import static com.starksolution.gametest.TestSuits.check;

import com.starksolution.data.StarkPlayerData;
import com.starksolution.item.ChestReactorItem;
import com.starksolution.recall.RecallImplant;
import com.starksolution.recall.SuitPiece;
import com.starksolution.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** Going to another world, with a command, a portal or the Bifrost of the Thor mod: the reactor, the implants and the flight come along. */
@GameTestHolder("starkarmory_b")
@PrefixGameTestTemplate(false)
public final class TravelTests {
    /** What the server says to one player. */
    private static final class Ears extends ServerGamePacketListenerImpl {
        final List<Packet<?>> heard = new ArrayList<>();

        Ears(ServerPlayer player) {
            super(player.server, new Connection(PacketFlow.CLIENTBOUND), player);
        }

        @Override
        public void send(Packet<?> packet) {
            this.heard.add(packet);
        }

        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener listener) {
            this.heard.add(packet);
        }

        /** Whether the client knows that it may fly: a new world starts from a player who may not. */
        boolean mayFly() {
            boolean may = false;
            for (Packet<?> packet : this.heard) {
                if (packet instanceof ClientboundRespawnPacket) {
                    may = false;
                } else if (packet instanceof ClientboundPlayerAbilitiesPacket abilities) {
                    may = abilities.canFly();
                }
            }

            return may;
        }
    }

    private static ServerPlayer traveller(GameTestHelper helper) {
        ServerPlayer player = TestSuits.rider(helper);
        player.setPos(helper.absoluteVec(new Vec3(2.0, 60.0, 2.0)));
        return player;
    }

    private static void go(ServerPlayer player, ServerLevel there) {
        player.teleportTo(there, player.getX(), 120.0, player.getZ(), 0.0F, 0.0F);
        check(player.level() == there, "still in the old world");
    }

    /** Through a portal: Minecraft does it another way than with a command. */
    private static void goThroughAPortal(ServerPlayer player, ServerLevel there) {
        player.changeDimension(there, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity entity, ServerLevel to, Function<ServerLevel, PortalInfo> usual) {
                return new PortalInfo(new Vec3(entity.getX(), 120.0, entity.getZ()), Vec3.ZERO, 0.0F, 0.0F);
            }
        });
        check(player.level() == there, "still in the old world");
    }

    private static ServerLevel nether(ServerPlayer player) {
        return player.server.getLevel(Level.NETHER);
    }

    @GameTest(template = "empty")
    public static void theReactorAndTheImplantGoInAnywhere(GameTestHelper helper) {
        ServerPlayer player = traveller(helper);
        ServerLevel home = player.serverLevel();
        go(player, nether(player));
        ItemStack implant = new ItemStack(ModItems.RECALL_IMPLANT.get());
        implant.finishUsingItem(player.level(), player);
        check(RecallImplant.has(player) && implant.isEmpty(), "the implant does not go under the skin in another world");
        ItemStack reactor = ChestReactorItem.stack(1);
        reactor.finishUsingItem(player.level(), player);
        check(StarkPlayerData.get(player).map(data -> data.reactor().level()).orElse(0) == 1 && reactor.isEmpty(), "the reactor does not go into the chest in another world");

        go(player, home);
        check(RecallImplant.has(player) && StarkPlayerData.get(player).orElseThrow().reactor().level() == 1, "coming back they are gone");
        player.remove(Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSuitStillFliesAfterTheTrip(GameTestHelper helper) {
        ServerPlayer player = traveller(helper);
        Ears ears = new Ears(player);
        ServerLevel home = player.serverLevel();
        TestSuits.wear(player, TestSuits.suit("mark_7"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        TestSuits.tick(player);
        check(player.getAbilities().mayfly && ears.mayFly(), "it does not even fly at home");
        for (ServerLevel there : List.of(nether(player), home)) {
            go(player, there);
            TestSuits.tick(player);
            check(player.getAbilities().mayfly, "the suit does not fly in " + there.dimension().location());
            check(ears.mayFly(), "nobody told the client that it may fly in " + there.dimension().location());
        }

        // Taken off in another world, the flight goes with it.
        go(player, nether(player));
        TestSuits.wear(player, TestSuits.suit("mark_7"));
        TestSuits.tick(player);
        check(!player.getAbilities().mayfly && !ears.mayFly(), "without the suit he still flies");
        check(player.getAbilities().getFlyingSpeed() > 0.0F, "the flying speed of the suit stays behind");
        player.remove(Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPortalIsATripToo(GameTestHelper helper) {
        ServerPlayer player = traveller(helper);
        Ears ears = new Ears(player);
        ServerLevel home = player.serverLevel();
        TestSuits.wear(player, TestSuits.suit("mark_7"), SuitPiece.BODY.toArray(new SuitPiece[0]));
        goThroughAPortal(player, nether(player));
        TestSuits.tick(player);
        check(player.getAbilities().mayfly && ears.mayFly(), "the suit does not fly after a portal");
        ItemStack reactor = ChestReactorItem.stack(1);
        reactor.finishUsingItem(player.level(), player);
        check(reactor.isEmpty(), "the reactor does not go into the chest after a portal");
        goThroughAPortal(player, home);
        check(StarkPlayerData.get(player).map(data -> data.reactor().level()).orElse(0) == 1, "coming back through the portal the reactor is gone");
        player.remove(Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dyingLosesNothing(GameTestHelper helper) {
        for (boolean trip : new boolean[]{false, true}) {
            ServerPlayer player = traveller(helper);
            ChestReactorItem.stack(1).finishUsingItem(player.level(), player);
            if (trip) {
                go(player, nether(player));
            }

            ServerPlayer reborn = traveller(helper);
            player.remove(Entity.RemovalReason.KILLED);
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(reborn, player, true));
            check(StarkPlayerData.get(reborn).orElseThrow().reactor().level() == 1, "the reactor is lost with the body" + (trip ? " after a trip" : ""));
            reborn.remove(Entity.RemovalReason.DISCARDED);
        }

        helper.succeed();
    }
}
