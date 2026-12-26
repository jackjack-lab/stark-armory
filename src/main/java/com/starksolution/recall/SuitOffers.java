package com.starksolution.recall;

import com.starksolution.command.AssistantCommand;
import com.starksolution.armory.ArmoryRecord;
import com.starksolution.armory.ArmorySavedData;
import com.starksolution.config.CommonConfig;
import com.starksolution.assistant.Assistant;
import com.starksolution.assistant.AssistantOrders;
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
            : Component.translatable("assistant.starkarmory.suits", suits.size());
        Assistant.say(friend, Component.translatable("assistant.starkarmory.offer", caller.getDisplayName(), what), true);
        friend.sendSystemMessage(
            Component.translatable("assistant.starkarmory.offer", caller.getDisplayName(), what)
                .append(" ")
                .append(button("wear", ChatFormatting.GREEN))
                .append(" ")
                .append(button("defend", ChatFormatting.AQUA))
                .append(" ")
                .append(button("decline", ChatFormatting.RED))
        );
        Assistant.remark(caller, Assistant.Line.OFFERED, friend.getDisplayName());
        return true;
    }

    private static MutableComponent button(String answer, ChatFormatting color) {
        return Component.translatable("assistant.starkarmory.answer." + answer)
            .withStyle(
                style -> style.withColor(color)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + AssistantCommand.NAME + " " + answer))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("assistant.starkarmory.answer." + answer + ".tooltip")))
            );
    }

    public static boolean waiting(ServerPlayer friend) {
        Offer offer = PENDING.get(friend.getUUID());
        return offer != null && offer.expires >= friend.server.getTickCount();
    }

    /** False if there was nothing to answer. */
    public static boolean answer(ServerPlayer friend, Answer answer) {
        Offer offer = PENDING.remove(friend.getUUID());
        ServerPlayer caller = offer == null ? null : Assistant.online(friend.server, offer.caller);
        if (offer == null || offer.expires < friend.server.getTickCount() || caller == null || !friend.isAlive() || friend.isSpectator()) {
            RecallFx.say(friend, "message.starkarmory.no_offer");
            return false;
        }

        if (answer == Answer.DECLINE) {
            Assistant.remark(caller, Assistant.Line.DECLINED, friend.getDisplayName());
            return true;
        }

        int sent = 0;
        for (UUID suit : offer.suits) {
            if (AssistantOrders.deliver(caller, friend, suit, answer == Answer.WEAR && sent == 0, sent)) {
                sent++;
            }
        }

        if (sent == 0) {
            RecallFx.say(friend, "message.starkarmory.offer_gone");
            RecallFx.say(caller, "message.starkarmory.offer_gone");
        } else {
            Assistant.remark(caller, Assistant.Line.SENT, friend.getDisplayName());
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
