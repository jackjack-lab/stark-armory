package com.starksolution.client.voice;

import com.starksolution.StarkSolution;
import com.starksolution.config.ClientConfig;
import com.sun.jna.platform.win32.Ole32;
import java.util.concurrent.LinkedBlockingDeque;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Reads aloud what the assistant says, with the voices the computer already has. Elsewhere than on Windows the narrator of the game speaks. */
public final class AssistantVoice {
    private static final String SAYS = "assistant.starkarmory.says";
    private static final int MOST_WAITING = 2;
    private static final LinkedBlockingDeque<Line> LINES = new LinkedBlockingDeque<>();
    private static Thread mouth;
    private static String latest = "";
    private static long latestAt;

    private record Line(String text, String language, boolean female, float volume) {
    }

    private AssistantVoice() {
    }

    public static void turn(boolean on) {
        ClientConfig.VOICE.set(on);
        ClientConfig.VOICE.save();
        if (!on) {
            LINES.clear();
        }
    }

    public static void setFemale(boolean female) {
        ClientConfig.VOICE_FEMALE.set(female);
        ClientConfig.VOICE_FEMALE.save();
    }

    /** Only what the assistant itself says. */
    public static void hear(Component text, boolean alert) {
        if (text.getContents() instanceof TranslatableContents says && says.getKey().equals(SAYS) && says.getArgs().length == 2) {
            say(says.getArgs()[1] instanceof Component said ? said.getString() : String.valueOf(says.getArgs()[1]), alert);
        }
    }

    public static void say(String text, boolean alert) {
        String spoken = Voices.spoken(text);
        float volume = ClientConfig.VOICE_VOLUME.get().floatValue() * Minecraft.getInstance().options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER);
        long now = Util.getMillis();
        if (!ClientConfig.VOICE.get() || volume <= 0.0F || spoken.isEmpty() || spoken.equals(latest) && now - latestAt < 2000L) {
            return;
        }

        latest = spoken;
        latestAt = now;
        if (alert) {
            LINES.clear();
        }

        while (LINES.size() >= MOST_WAITING) {
            // It would talk about things long past.
            LINES.pollFirst();
        }

        String language = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("it") ? "10" : "09";
        LINES.add(new Line(spoken, language, ClientConfig.VOICE_FEMALE.get(), Math.min(1.0F, volume)));
        if (mouth == null) {
            mouth = new Thread(AssistantVoice::speak, "Stark assistant voice");
            mouth.setDaemon(true);
            mouth.start();
        }
    }

    private static void speak() {
        WindowsVoice voice = null;
        if (Util.getPlatform() == Util.OS.WINDOWS) {
            try {
                Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_MULTITHREADED);
                voice = new WindowsVoice();
                StarkSolution.LOGGER.info("The assistant has {} voices to choose from", voice.voices().size());
            } catch (Throwable e) {
                StarkSolution.LOGGER.warn("No voices of Windows, the narrator of the game speaks instead", e);
            }
        }

        while (true) {
            try {
                Line line = LINES.take();
                if (voice != null && !voice.voices().isEmpty()) {
                    voice.say(line.text, line.language, line.female, line.volume, ClientConfig.VOICE::get);
                } else {
                    com.mojang.text2speech.Narrator.getNarrator().say(line.text, false);
                }
            } catch (InterruptedException e) {
                return;
            } catch (Throwable e) {
                StarkSolution.LOGGER.warn("The assistant lost its voice", e);
                return;
            }
        }
    }
}
