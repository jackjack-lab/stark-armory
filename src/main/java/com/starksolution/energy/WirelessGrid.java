package com.starksolution.energy;

import com.starksolution.block.entity.RepeaterBlockEntity;
import com.starksolution.config.CommonConfig;
import com.starksolution.item.GadgetItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Who can receive energy in a level and how far reactors and repeaters reach. Only what is loaded counts. */
@EventBusSubscriber(modid = "starkarmory")
public final class WirelessGrid {
    public static final int INTERVAL = 20;
    private static final Map<LevelAccessor, WirelessGrid> GRIDS = new HashMap<>();
    private final Set<WirelessReceiver> receivers = new LinkedHashSet<>();
    private final Set<RepeaterBlockEntity> repeaters = new LinkedHashSet<>();

    /** A box and how far from it the energy goes. */
    public record Node(AABB box, double radius) {
        public boolean reaches(Vec3 at) {
            double x = Math.max(0.0, Math.max(this.box.minX - at.x, at.x - this.box.maxX));
            double y = Math.max(0.0, Math.max(this.box.minY - at.y, at.y - this.box.maxY));
            double z = Math.max(0.0, Math.max(this.box.minZ - at.z, at.z - this.box.maxZ));
            return x * x + y * y + z * z <= this.radius * this.radius;
        }
    }

    private WirelessGrid() {
    }

    public static WirelessGrid of(Level level) {
        return GRIDS.computeIfAbsent(level, k -> new WirelessGrid());
    }

    public static void join(Level level, WirelessReceiver receiver) {
        if (level != null && !level.isClientSide) {
            of(level).receivers.add(receiver);
        }
    }

    public static void leave(Level level, WirelessReceiver receiver) {
        if (level != null && !level.isClientSide && GRIDS.containsKey(level)) {
            of(level).receivers.remove(receiver);
        }
    }

    public Set<RepeaterBlockEntity> repeaters() {
        return this.repeaters;
    }

    /** From 8 blocks for a single one to 48 for the 5x5x5, growing with the side of the shape. */
    public static double radius(int blocks) {
        double near = CommonConfig.WIRELESS_MIN_RADIUS.get();
        double far = CommonConfig.WIRELESS_MAX_RADIUS.get();
        return near + (far - near) * (Math.cbrt(blocks) - 1.0) / (ReactorShapes.MAX_SIDE - 1.0);
    }

    /** The reactor and every repeater its energy gets to, one through the other. */
    public List<Node> reach(ReactorGroup reactor) {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node(reactor.bounds(), radius(reactor.shape().volume())));
        List<RepeaterBlockEntity> waiting = new ArrayList<>(this.repeaters);
        for (int i = 0; i < nodes.size() && !waiting.isEmpty(); i++) {
            Node node = nodes.get(i);
            waiting.removeIf(repeater -> {
                if (node.reaches(Vec3.atCenterOf(repeater.getBlockPos()))) {
                    repeater.touch();
                    nodes.add(new Node(new AABB(repeater.getBlockPos()), CommonConfig.WIRELESS_REPEATER_RADIUS.get()));
                    return true;
                }

                return false;
            });
        }

        return nodes;
    }

    /** One second of energy for everybody in range. */
    public void feed(Level level, ReactorGroup reactor) {
        List<Node> nodes = this.reach(reactor);
        BlockEnergy energy = reactor.energy();
        int before = energy.getEnergyStored();
        int machineShare = CommonConfig.WIRELESS_MACHINE_RATE.get() * INTERVAL;
        for (WirelessReceiver receiver : List.copyOf(this.receivers)) {
            if (energy.getEnergyStored() > 0 && nodes.stream().anyMatch(node -> node.reaches(receiver.wirelessPosition()))) {
                energy.take(receiver.receiveWireless(Math.min(machineShare, energy.getEnergyStored())));
            }
        }

        int playerShare = CommonConfig.WIRELESS_PLAYER_RATE.get() * INTERVAL;
        for (Player player : level.players()) {
            if (energy.getEnergyStored() > 0 && !player.isSpectator() && nodes.stream().anyMatch(node -> node.reaches(player.position()))) {
                energy.take(SuitEnergy.receive(player, Math.min(playerShare, energy.getEnergyStored()), false));
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (stack.getItem() instanceof GadgetItem) {
                        energy.take(GadgetItem.receive(stack, Math.min(playerShare, energy.getEnergyStored())));
                    }
                }
            }
        }

        for (WirelessReceiver receiver : List.copyOf(this.receivers)) {
            if (nodes.stream().anyMatch(node -> node.reaches(receiver.wirelessPosition()))) {
                receiver.reactorNear(reactor, before - energy.getEnergyStored());
            }
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        GRIDS.remove(event.getLevel());
    }
}
