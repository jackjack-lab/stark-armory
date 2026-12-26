package com.starksolution.suit;

import net.minecraft.util.Mth;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ArmorItem.Type;

public record SuitStats(
    int helmetArmor,
    int chestArmor,
    int legsArmor,
    int bootsArmor,
    float toughness,
    float knockbackResistance,
    boolean canFly,
    float flightSpeed,
    float acceleration,
    int maxAltitude,
    int energyCapacity,
    int hoverCost,
    int flightCost,
    float boostFactor,
    float boostSpeed,
    float damageMultiplier,
    int integrity
) {
    public static final int NO_ALTITUDE_LIMIT = Integer.MAX_VALUE;
    public static final SuitStats DEFAULT = new SuitStats(3, 8, 6, 3, 2.0F, 0.0F, true, 1.2F, 0.08F, Integer.MAX_VALUE, 200000, 4, 10, 3.0F, 2.8F, 1.0F, 1000);

    public int armorFor(Type type) {
        return switch (type) {
            case HELMET -> this.helmetArmor;
            case CHESTPLATE -> this.chestArmor;
            case LEGGINGS -> this.legsArmor;
            case BOOTS -> this.bootsArmor;
        };
    }

    public SuitStats merge(JsonObject json) {
        JsonObject armor = GsonHelper.getAsJsonObject(json, "armor", new JsonObject());
        return new SuitStats(
            GsonHelper.getAsInt(armor, "helmet", this.helmetArmor),
            GsonHelper.getAsInt(armor, "chest", this.chestArmor),
            GsonHelper.getAsInt(armor, "legs", this.legsArmor),
            GsonHelper.getAsInt(armor, "boots", this.bootsArmor),
            GsonHelper.getAsFloat(json, "toughness", this.toughness),
            GsonHelper.getAsFloat(json, "knockback_resistance", this.knockbackResistance),
            GsonHelper.getAsBoolean(json, "can_fly", this.canFly),
            GsonHelper.getAsFloat(json, "flight_speed", this.flightSpeed),
            GsonHelper.getAsFloat(json, "acceleration", this.acceleration),
            json.has("max_altitude") && json.get("max_altitude").isJsonNull() ? Integer.MAX_VALUE : GsonHelper.getAsInt(json, "max_altitude", this.maxAltitude),
            GsonHelper.getAsInt(json, "energy_capacity", this.energyCapacity),
            GsonHelper.getAsInt(json, "hover_cost", this.hoverCost),
            GsonHelper.getAsInt(json, "flight_cost", this.flightCost),
            GsonHelper.getAsFloat(json, "boost_factor", this.boostFactor),
            GsonHelper.getAsFloat(json, "boost_speed", this.boostSpeed),
            GsonHelper.getAsFloat(json, "damage_multiplier", this.damageMultiplier),
            GsonHelper.getAsInt(json, "integrity", this.integrity)
        );
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonObject armor = new JsonObject();
        armor.addProperty("helmet", this.helmetArmor);
        armor.addProperty("chest", this.chestArmor);
        armor.addProperty("legs", this.legsArmor);
        armor.addProperty("boots", this.bootsArmor);
        json.add("armor", armor);
        json.addProperty("toughness", this.toughness);
        json.addProperty("knockback_resistance", this.knockbackResistance);
        json.addProperty("can_fly", this.canFly);
        json.addProperty("flight_speed", this.flightSpeed);
        json.addProperty("acceleration", this.acceleration);
        if (this.maxAltitude == Integer.MAX_VALUE) {
            json.add("max_altitude", JsonNull.INSTANCE);
        } else {
            json.addProperty("max_altitude", this.maxAltitude);
        }

        json.addProperty("energy_capacity", this.energyCapacity);
        json.addProperty("hover_cost", this.hoverCost);
        json.addProperty("flight_cost", this.flightCost);
        json.addProperty("boost_factor", this.boostFactor);
        json.addProperty("boost_speed", this.boostSpeed);
        json.addProperty("damage_multiplier", this.damageMultiplier);
        json.addProperty("integrity", this.integrity);
        return json;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.helmetArmor);
        buf.writeVarInt(this.chestArmor);
        buf.writeVarInt(this.legsArmor);
        buf.writeVarInt(this.bootsArmor);
        buf.writeFloat(this.toughness);
        buf.writeFloat(this.knockbackResistance);
        buf.writeBoolean(this.canFly);
        buf.writeFloat(this.flightSpeed);
        buf.writeFloat(this.acceleration);
        buf.writeInt(this.maxAltitude);
        buf.writeVarInt(this.energyCapacity);
        buf.writeVarInt(this.hoverCost);
        buf.writeVarInt(this.flightCost);
        buf.writeFloat(this.boostFactor);
        buf.writeFloat(this.boostSpeed);
        buf.writeFloat(this.damageMultiplier);
        buf.writeVarInt(this.integrity);
    }

    public static SuitStats read(FriendlyByteBuf buf) {
        return new SuitStats(
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readBoolean(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readVarInt()
        );
    }

    /** How many times faster than its normal flight a suit gets in a boost, unless its data say otherwise: the quicker, the more. */
    public static float boostFor(float flightSpeed) {
        return Math.round((2.2F + (Mth.clamp(flightSpeed, 0.8F, 2.0F) - 0.8F) / 1.2F * 1.3F) * 20.0F) / 20.0F;
    }

    public SuitStats.Builder toBuilder() {
        return new SuitStats.Builder(this);
    }

    public static final class Builder {
        private int helmet;
        private int chest;
        private int legs;
        private int boots;
        private int maxAltitude;
        private int energyCapacity;
        private int hoverCost;
        private int flightCost;
        private int integrity;
        private float toughness;
        private float knockback;
        private float flightSpeed;
        private float acceleration;
        private float boostFactor;
        private float damageMultiplier;
        private boolean canFly;

        private Builder(SuitStats s) {
            this.helmet = s.helmetArmor;
            this.chest = s.chestArmor;
            this.legs = s.legsArmor;
            this.boots = s.bootsArmor;
            this.toughness = s.toughness;
            this.knockback = s.knockbackResistance;
            this.canFly = s.canFly;
            this.flightSpeed = s.flightSpeed;
            this.acceleration = s.acceleration;
            this.maxAltitude = s.maxAltitude;
            this.energyCapacity = s.energyCapacity;
            this.hoverCost = s.hoverCost;
            this.flightCost = s.flightCost;
            this.boostFactor = s.boostFactor;
            this.damageMultiplier = s.damageMultiplier;
            this.integrity = s.integrity;
        }

        public SuitStats.Builder armor(int helmet, int chest, int legs, int boots) {
            this.helmet = helmet;
            this.chest = chest;
            this.legs = legs;
            this.boots = boots;
            return this;
        }

        public SuitStats.Builder toughness(float v) {
            this.toughness = v;
            return this;
        }

        public SuitStats.Builder knockbackResistance(float v) {
            this.knockback = v;
            return this;
        }

        public SuitStats.Builder noFlight() {
            this.canFly = false;
            return this;
        }

        public SuitStats.Builder flightSpeed(float v) {
            this.flightSpeed = v;
            return this;
        }

        public SuitStats.Builder acceleration(float v) {
            this.acceleration = v;
            return this;
        }

        public SuitStats.Builder maxAltitude(int v) {
            this.maxAltitude = v;
            return this;
        }

        public SuitStats.Builder energy(int v) {
            this.energyCapacity = v;
            return this;
        }

        public SuitStats.Builder costs(int hover, int flight) {
            this.hoverCost = hover;
            this.flightCost = flight;
            return this;
        }

        public SuitStats.Builder boostFactor(float v) {
            this.boostFactor = v;
            return this;
        }

        public SuitStats.Builder damage(float v) {
            this.damageMultiplier = v;
            return this;
        }

        public SuitStats.Builder integrity(int v) {
            this.integrity = v;
            return this;
        }

        public SuitStats build() {
            return new SuitStats(
                this.helmet,
                this.chest,
                this.legs,
                this.boots,
                this.toughness,
                this.knockback,
                this.canFly,
                this.flightSpeed,
                this.acceleration,
                this.maxAltitude,
                this.energyCapacity,
                this.hoverCost,
                this.flightCost,
                this.boostFactor,
                boostFor(this.flightSpeed),
                this.damageMultiplier,
                this.integrity
            );
        }
    }
}
