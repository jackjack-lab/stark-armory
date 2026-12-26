package com.starksolution.energy;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** A machine or a creature that takes energy through the air from any reactor in range. */
public interface WirelessReceiver {
    /** Returns how much of it was taken. */
    int receiveWireless(int amount);

    /** Told once a second by each reactor whose energy gets here, with what it has just given away. */
    default void reactorNear(ReactorGroup reactor, int spent) {
    }

    default Vec3 wirelessPosition() {
        return this instanceof BlockEntity block ? Vec3.atCenterOf(block.getBlockPos()) : ((Entity)this).position();
    }
}
