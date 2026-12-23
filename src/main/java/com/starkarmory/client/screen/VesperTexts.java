package com.starkarmory.client.screen;

import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import com.starkarmory.client.story.ClientStory;
import com.starkarmory.story.Chapter;
import javax.annotation.Nullable;
import java.util.ArrayList;
import com.starkarmory.armory.ArmoryEntry;
import com.starkarmory.client.armory.ClientArmory;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Words shared by the tablet, the table and the hologram above it. */
public final class VesperTexts {
    private static final int IDLE = 10;

    private VesperTexts() {
    }

    public static Component state(ArmoryEntry entry) {
        Component state = Component.translatable("armory.starkarmory.state." + entry.state().name().toLowerCase(Locale.ROOT));
        return entry.friend().isEmpty() ? state : Component.translatable("screen.starkarmory.vesper.lent", state, entry.friend());
    }

    /** Something to read while the screen is open. */
    public static Component idle(int pick) {
        return Component.translatable("vesper.starkarmory.says", ClientArmory.assistant(), Component.translatable("vesper.starkarmory.idle." + (1 + Math.floorMod(pick, IDLE))));
    }

    public static String amount(long energy) {
        return energy >= 1_000_000L
            ? String.format(Locale.ROOT, "%.1fM", energy / 1_000_000.0)
            : energy >= 10_000L ? String.format(Locale.ROOT, "%.1fk", energy / 1000.0) : Long.toString(energy);
    }

    /** The first line is the title. */
    public static List<Component> missions() {
        List<Component> lines = new ArrayList<>();
        Chapter chapter = ClientStory.chapter();
        if (chapter == null) {
            lines.add(Component.translatable("screen.starkarmory.vesper.missions"));
            lines.add(Component.translatable("screen.starkarmory.vesper.missions." + (ClientStory.running() ? "over" : "none")));
            return lines;
        }

        lines.add(Component.translatable("screen.starkarmory.vesper.chapter", chapter.number(), Chapter.values().length, chapter.text("title")));
        lines.add(chapter.text("goal"));
        BlockPos trail = ClientStory.trail();
        Player player = Minecraft.getInstance().player;
        if (trail != null && player != null) {
            int distance = (int)Math.hypot(trail.getX() - player.getX(), trail.getZ() - player.getZ());
            lines.add(Component.translatable("screen.starkarmory.vesper.trail", trail.getX(), trail.getZ(), distance));
        }

        return lines;
    }

    /** What the chapter pays, for the page only. */
    @Nullable
    public static Component reward() {
        Chapter chapter = ClientStory.chapter();
        return chapter == null ? null : Component.translatable("screen.starkarmory.vesper.reward", chapter.text("reward"));
    }
}
