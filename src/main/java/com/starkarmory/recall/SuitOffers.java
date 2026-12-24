package com.starkarmory.recall;

import com.starkarmory.command.VesperCommand;
import com.starkarmory.armory.ArmoryRecord;
import com.starkarmory.armory.ArmorySavedData;
import com.starkarmory.config.CommonConfig;
import com.starkarmory.vesper.Vesper;
import com.starkarmory.vesper.VesperOrders;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** Suits offered to a friend: nothing leaves before the friend says yes. */
public final class SuitOffers {
    private static final Map<UUID, Offer> PENDING = new HashMap<>();

    public enum Answer {
        WEAR,
        DEFEND,
        DECLINE
    }

    private record Offer(UUID caller, List<UUID> suits, long expires) {
    }

    private SuitOffers() {
    }

    public static boolean ask(ServerPlayer caller, ServerPlayer friend, List<UUID> suits) {
        long now = caller.server.getTickCount();
        Offer open = PENDING.get(friend.getUUID());
        if (open != null && open.expires > now && !open.caller.equals(caller.getUUID())) {
            RecallFx.say(caller, "message.starkarmory.offer_busy", friend.getDisplayName());
            return false;
        }

        ArmoryRecord first = ArmorySavedData.get(caller.server).get(suits.get(0));
        if (first == null || first.suit() == null) {
            return false;
        }

        PENDING.put(friend.getUUID(), new Offer(caller.getUUID(), List.copyOf(suits), now + CommonConfig.OFFER_SECONDS.get() * 20L));
        Component what = suits.size() == 1
            ? Component.translatable(first.suit().translationKey())
            : Component.translatable("vesper.starkarmory.suits", suits.size());
        Vesper.say(friend, Component.translatable("vesper.starkarmory.offer", caller.getDisplayName(), what), true);
        friend.sendSystemMessage(
            Component.translatable("vesper.starkarmory.offer", caller.getDisplayName(), what)
                .append(" ")
                .append(button("wear", ChatFormatting.GREEN))
                .append(" ")
                .append(button("defend", ChatFormatting.AQUA))
                .append(" ")
                .append(button("decline", ChatFormatting.RED))
        );
        Vesper.remark(caller, Vesper.Line.OFFERED, friend.getDisplayName());
        return true;
    }

    private static MutableComponent button(String answer, ChatFormatting color) {
        return Component.translatable("vesper.starkarmory.answer." + answer)
            .withStyle(
                style -> style.withColor(color)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + VesperCommand.NAME + " " + answer))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("vesper.starkarmory.answer." + answer + ".tooltip")))
            );
    }

    public static boolean waiting(ServerPlayer friend) {
        Offer offer = PENDING.get(friend.getUUID());
        return offer != null && offer.expires >= friend.server.getTickCount();
    }

    /** False if there was nothing to answer. */
    public static boolean answer(ServerPlayer friend, Answer answer) {
        Offer offer = PENDING.remove(friend.getUUID());
        ServerPlayer caller = offer == null ? null : Vesper.online(friend.server, offer.caller);
        if (offer == null || offer.expires < friend.server.getTickCount() || caller == null || !friend.isAlive() || friend.isSpectator()) {
            RecallFx.say(friend, "message.starkarmory.no_offer");
            return false;
        }

        if (answer == Answer.DECLINE) {
            Vesper.remark(caller, Vesper.Line.DECLINED, friend.getDisplayName());
            return true;
        }

        int sent = 0;
        for (UUID suit : offer.suits) {
            if (VesperOrders.deliver(caller, friend, suit, answer == Answer.WEAR && sent == 0, sent)) {
                sent++;
            }
        }

        if (sent == 0) {
            RecallFx.say(friend, "message.starkarmory.offer_gone");
            RecallFx.say(caller, "message.starkarmory.offer_gone");
        } else {
            Vesper.remark(caller, Vesper.Line.SENT, friend.getDisplayName());
        }

        return sent > 0;
    }

    public static void forget(UUID player) {
        PENDING.remove(player);
        PENDING.values().removeIf(offer -> offer.caller.equals(player));
    }

    public static void clear() {
        PENDING.clear();
    }
}
