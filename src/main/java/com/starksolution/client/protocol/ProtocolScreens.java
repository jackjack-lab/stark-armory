package com.starksolution.client.protocol;

import com.starksolution.network.ModNetwork;
import com.starksolution.network.ProtocolPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class ProtocolScreens {
    private ProtocolScreens() {
    }

    public static void confirmCleanSlate(@Nullable Screen back) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(
            new ConfirmScreen(
                confirmed -> {
                    if (confirmed) {
                        ModNetwork.sendToServer(new ProtocolPacket(ProtocolPacket.Protocol.CLEAN_SLATE));
                    }

                    mc.setScreen(confirmed ? null : back);
                },
                Component.translatable("screen.starkarmory.clean_slate.title"),
                Component.translatable("screen.starkarmory.clean_slate.message"),
                Component.translatable("screen.starkarmory.clean_slate.confirm"),
                Component.translatable("screen.starkarmory.clean_slate.cancel")
            )
        );
    }

    public static void houseParty() {
        ModNetwork.sendToServer(new ProtocolPacket(ProtocolPacket.Protocol.HOUSE_PARTY));
    }
}
