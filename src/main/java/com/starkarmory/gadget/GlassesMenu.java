package com.starkarmory.gadget;

import com.starkarmory.vesper.VesperOrders.Order;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** What the glasses show in place of the list once a suit is chosen: the orders for it, and the way back as the last line. */
public final class GlassesMenu {
    public static final List<Order> ORDERS = List.of(Order.CALL, Order.STAY, Order.FOLLOW, Order.DEFEND, Order.PLATFORM, Order.HOME);
    public static final int LINES = ORDERS.size() + 1;
    private boolean open;
    private int at;

    public boolean open() {
        return this.open;
    }

    public int at() {
        return this.at;
    }

    /** Round and round; false if there is nothing to scroll here. */
    public boolean scroll(int steps) {
        if (this.open) {
            this.at = Math.floorMod(this.at + steps, LINES);
        }

        return this.open;
    }

    /** The first time it opens; then it gives the order under the mark and closes. Null when there is none to give. */
    @Nullable
    public Order confirm() {
        this.open = !this.open;
        if (this.open) {
            this.at = 0;
            return null;
        }

        return this.at < ORDERS.size() ? ORDERS.get(this.at) : null;
    }

    public void close() {
        this.open = false;
    }
}
