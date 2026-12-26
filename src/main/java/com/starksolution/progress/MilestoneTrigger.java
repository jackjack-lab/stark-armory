package com.starksolution.progress;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.starksolution.StarkSolution;
import java.util.Arrays;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

/** Ties the advancements to the milestones: only those a player still misses are looked at. */
public final class MilestoneTrigger extends SimpleCriterionTrigger<MilestoneTrigger.Instance> {
    public static final MilestoneTrigger INSTANCE = new MilestoneTrigger();
    private static final ResourceLocation ID = StarkSolution.id("milestone");

    private MilestoneTrigger() {
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        String id = GsonHelper.getAsString(json, "milestone");
        return new Instance(
            player, Arrays.stream(Milestone.values()).filter(m -> m.id().equals(id)).findFirst().orElseThrow(() -> new JsonSyntaxException("No milestone " + id))
        );
    }

    /** Whatever holds now, also in worlds that are older than the advancements. */
    public void look(ServerPlayer player) {
        this.trigger(player, instance -> instance.milestone.state != null && instance.milestone.state.test(player));
    }

    void reached(ServerPlayer player, Milestone milestone) {
        this.trigger(player, instance -> instance.milestone == milestone);
    }

    static final class Instance extends AbstractCriterionTriggerInstance {
        private final Milestone milestone;

        private Instance(ContextAwarePredicate player, Milestone milestone) {
            super(ID, player);
            this.milestone = milestone;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            json.addProperty("milestone", this.milestone.id());
            return json;
        }
    }
}
