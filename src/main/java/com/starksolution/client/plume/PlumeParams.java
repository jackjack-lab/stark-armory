package com.starksolution.client.plume;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every value of the jet of one state, read from assets/starkarmory/plumes/&lt;state&gt;.json. Lengths and widths are in
 * nozzle diameters (D), intensities 1 = full, colours as #RRGGBB from the nozzle to the end.
 */
public final class PlumeParams {
    /** A value the tuning screen shows as a slider: name in the file, lowest, highest, step. */
    public record Knob(String key, double min, double max, double step) {
    }

    /** In the order of the tuning screen, page by page. */
    public static final List<Knob> FLAME = List.of(
        new Knob("nozzle_size", 0.4, 4.0, 0.05),
        new Knob("nozzle_intensity", 0.0, 2.0, 0.05),
        new Knob("core_length", 0.0, 12.0, 0.1),
        new Knob("core_width", 0.1, 1.5, 0.05),
        new Knob("core_width_end", 0.0, 1.0, 0.05),
        new Knob("core_intensity", 0.0, 2.0, 0.05),
        new Knob("core_double", 0.0, 6.0, 0.1),
        new Knob("plume_length", 0.0, 30.0, 0.5),
        new Knob("plume_width", 0.2, 3.0, 0.05),
        new Knob("plume_width_mid", 0.2, 3.0, 0.05),
        new Knob("plume_width_end", 0.0, 3.0, 0.05),
        new Knob("plume_intensity", 0.0, 2.0, 0.05),
        new Knob("plume_fade", 0.05, 1.0, 0.05),
        new Knob("scroll", 0.0, 40.0, 0.5),
        new Knob("flicker", 0.0, 0.3, 0.01)
    );
    public static final List<Knob> DISKS = List.of(
        new Knob("disk_count", 0.0, 12.0, 1.0),
        new Knob("disk_first", 0.0, 4.0, 0.05),
        new Knob("disk_spacing", 0.3, 4.0, 0.05),
        new Knob("disk_shrink", 0.0, 0.3, 0.01),
        new Knob("disk_size", 0.1, 2.0, 0.05),
        new Knob("disk_size_step", 0.5, 1.2, 0.01),
        new Knob("disk_intensity", 0.0, 2.0, 0.05),
        new Knob("disk_intensity_step", 0.3, 1.0, 0.01),
        new Knob("core_pinch", 0.0, 0.5, 0.01)
    );
    public static final List<String> COLOURS = List.of(
        "nozzle_color_in", "nozzle_color_out", "core_color_start", "core_color_end",
        "plume_color_start", "plume_color_end", "disk_color_start", "disk_color_end"
    );

    private final Map<String, Double> numbers = new LinkedHashMap<>();
    private final Map<String, Integer> colours = new LinkedHashMap<>();

    /** The afterburner of the guide: turbo. */
    public static PlumeParams turbo() {
        PlumeParams p = new PlumeParams();
        p.set("diameter_boot", 0.25);
        p.set("diameter_hand", 0.19);
        p.set("diameter_back", 0.16);
        p.set("nozzle_size", 1.6);
        p.set("nozzle_intensity", 1.0);
        p.set("core_length", 5.0);
        p.set("core_width", 0.6);
        p.set("core_width_end", 0.2);
        p.set("core_intensity", 0.9);
        p.set("core_double", 2.0);
        p.set("core_scroll", 2.0);
        p.set("plume_length", 14.0);
        p.set("plume_width", 1.0);
        p.set("plume_width_mid", 1.25);
        p.set("plume_width_end", 0.8);
        p.set("plume_intensity", 0.45);
        p.set("plume_fade", 0.4);
        p.set("plume_repeat", 4.0);
        p.set("scroll", 14.0);
        p.set("flicker", 0.05);
        p.set("disk_count", 6.0);
        p.set("disk_first", 0.9);
        p.set("disk_spacing", 1.3);
        p.set("disk_shrink", 0.06);
        p.set("disk_size", 0.7);
        p.set("disk_size_step", 0.94);
        p.set("disk_intensity", 0.8);
        p.set("disk_intensity_step", 0.72);
        p.set("disk_jitter", 0.02);
        p.set("disk_flicker", 0.08);
        p.set("core_pinch", 0.15);
        p.set("core_darken", 0.1);
        p.set("altitude_from", 64.0);
        p.set("altitude_to", 320.0);
        p.set("altitude_spacing", 0.35);
        p.set("altitude_disks_lost", 2.0);
        p.colour("nozzle_color_in", 0xFFF3DC);
        p.colour("nozzle_color_out", 0xFF9A4A);
        p.colour("core_color_start", 0xFFFFFF);
        p.colour("core_color_end", 0xBFE6FF);
        p.colour("plume_color_start", 0xA9DCFF);
        p.colour("plume_color_end", 0x5FA8F0);
        p.colour("disk_color_start", 0xFFD9D0);
        p.colour("disk_color_end", 0xF08FA0);
        return p;
    }

    public double get(String key) {
        Double value = this.numbers.get(key);
        return value == null ? 0.0 : value;
    }

    public float f(String key) {
        return (float)this.get(key);
    }

    public void set(String key, double value) {
        this.numbers.put(key, value);
    }

    public int colour(String key) {
        Integer value = this.colours.get(key);
        return value == null ? 0xFFFFFF : value;
    }

    public void colour(String key, int rgb) {
        this.colours.put(key, rgb & 0xFFFFFF);
    }

    /** What the file says over these values; anything it leaves out or gets wrong stays as it is. */
    public PlumeParams read(JsonObject json) {
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            JsonElement value = entry.getValue();
            if (!value.isJsonPrimitive()) {
                continue;
            }

            if (value.getAsJsonPrimitive().isNumber()) {
                this.set(entry.getKey(), value.getAsDouble());
            } else if (value.getAsJsonPrimitive().isString()) {
                Integer rgb = parse(value.getAsString());
                if (rgb != null) {
                    this.colour(entry.getKey(), rgb);
                }
            }
        }

        return this;
    }

    public JsonObject write() {
        JsonObject json = new JsonObject();
        this.numbers.forEach((key, value) -> json.addProperty(key, Math.round(value * 1000.0) / 1000.0));
        this.colours.forEach((key, value) -> json.addProperty(key, hex(value)));
        return json;
    }

    /** Every value moved the share k of the way towards those of the other: smooth changes from one state to the next. */
    public void approach(PlumeParams target, float k) {
        target.numbers.forEach((key, value) -> this.numbers.merge(key, value, (now, wanted) -> now + (wanted - now) * k));
        target.colours.forEach((key, value) -> this.colours.merge(key, value, (now, wanted) -> blend(now, wanted, k)));
    }

    /** Between two sets of values: 0 is the first, 1 the second. */
    public static PlumeParams between(PlumeParams a, PlumeParams b, float t) {
        PlumeParams out = a.copy();
        out.approach(b, t);
        return out;
    }

    public static int blend(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float from = a >> shift & 0xFF;
            float to = b >> shift & 0xFF;
            out |= Math.round(from + (to - from) * t) << shift;
        }

        return out;
    }

    public PlumeParams copy() {
        PlumeParams copy = new PlumeParams();
        copy.numbers.putAll(this.numbers);
        copy.colours.putAll(this.colours);
        return copy;
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    /** #RRGGBB or RRGGBB; null when it is not a colour. */
    public static Integer parse(String text) {
        String digits = text.trim().startsWith("#") ? text.trim().substring(1) : text.trim();
        if (digits.length() != 6) {
            return null;
        }

        try {
            return Integer.parseInt(digits, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
