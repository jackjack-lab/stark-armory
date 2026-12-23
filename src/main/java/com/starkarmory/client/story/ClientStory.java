package com.starkarmory.client.story;

import com.starkarmory.story.Chapter;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/** What the server has told about this player's story. */
public final class ClientStory {
    private static int closed = -1;
    @Nullable
    private static BlockPos trail;

    private ClientStory() {
    }

    public static void set(int chapters, @Nullable BlockPos to) {
        closed = chapters;
        trail = to;
    }

    public static boolean running() {
        return closed >= 0;
    }

    @Nullable
    public static Chapter chapter() {
        return closed >= 0 && closed < Chapter.values().length ? Chapter.values()[closed] : null;
    }

    @Nullable
    public static BlockPos trail() {
        return trail;
    }
}
