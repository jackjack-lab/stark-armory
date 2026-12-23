package com.starkarmory.story;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;

/** How far one player has come. */
public final class StoryProgress {
    private int done;
    private int closed;
    private int told;
    @Nullable
    private BlockPos trail;
    private long nextTrace;

    /** The job in hand; null when the story is over. */
    @Nullable
    public Chapter chapter() {
        return this.closed < Chapter.values().length ? Chapter.values()[this.closed] : null;
    }

    public int closed() {
        return this.closed;
    }

    public boolean has(Chapter chapter) {
        return (this.done & chapter.bit()) != 0;
    }

    boolean add(Chapter chapter) {
        boolean fresh = !this.has(chapter);
        this.done |= chapter.bit();
        return fresh;
    }

    void close() {
        this.closed++;
        this.trail = null;
    }

    boolean told() {
        return this.told > this.closed;
    }

    void tell() {
        this.told = this.closed + 1;
    }

    @Nullable
    public BlockPos trail() {
        return this.trail;
    }

    void setTrail(@Nullable BlockPos pos) {
        this.trail = pos;
    }

    boolean mayTrace(long now) {
        if (now < this.nextTrace && this.nextTrace - now <= Story.TRACE_TICKS) {
            return false;
        }

        this.nextTrace = now + Story.TRACE_TICKS;
        return true;
    }

    /** For an operator: as if every chapter before this one were done. */
    public void restart(int chapters) {
        this.done = (1 << chapters) - 1;
        this.closed = chapters;
        this.told = chapters;
        this.trail = null;
    }

    public void copyFrom(StoryProgress other) {
        this.load(other.save());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Done", this.done);
        tag.putInt("Closed", this.closed);
        tag.putInt("Told", this.told);
        if (this.trail != null) {
            tag.put("Trail", NbtUtils.writeBlockPos(this.trail));
        }

        return tag;
    }

    public void load(CompoundTag tag) {
        this.done = tag.getInt("Done");
        this.closed = Math.max(0, Math.min(tag.getInt("Closed"), Chapter.values().length));
        this.told = tag.getInt("Told");
        this.trail = tag.contains("Trail") ? NbtUtils.readBlockPos(tag.getCompound("Trail")) : null;
    }
}
