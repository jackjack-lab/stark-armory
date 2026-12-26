package com.starksolution.acheron.base;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

/**
 * How a straight wall is drawn, from the foot to the edge. Each row is the wall itself, what stands one block out of it and, after another
 * bar, two blocks out; one letter for each block until the drawing repeats. What stands out never makes a hole in the wall.
 * <pre>
 * # foot   F field   D dark   T copper   B beam   P strip of light   G glass
 * n sloping up to the wall   u the same upside down   &lt; &gt; half an arch   - high slab   _ low slab
 * w thin post   t shutter   | pipe going up   = pipe along the wall   . nothing
 * </pre>
 */
public enum WallPattern {
    /** Beams from top to bottom, shutters at the windows, arches between them. */
    RIBBED("######|#nnnnn", "#FFFFF|B.....", "DFFFFF|B.....", "DFGGGF|Bt...t", "TTTTTT|T-----", "DFFFFF|B<...>", "DDDDDD|Duuuuu"),
    /** Dark pilasters with light behind, a thin post in the middle of each panel. */
    PANELLED("########|#nnn#nnn", "DTTTTTTT|D...w...", "PFFFDFFF|D...w...", "PFGGDGGF|D...w...", "TDDDTDDD|T___T___", "PFFFDFFF|D<.>w<.>", "DTTTDTTT|Duuuuuuu"),
    /** Heavy buttresses on a sloping foot, narrow windows. */
    BUTTRESSED("########|##nnnnn#|#.......", "########|#.......|n.......", "DFFFFFFF|#.......", "DFFGGGFF|#.t...t.", "TTTTTTTT|#-------", "DFFFFFFF|n.......", "DDDDDDDD|uuuuuuuu"),
    /** Pairs of pipes climbing to the one that runs along the top. */
    PIPED("#######|#nn##nn", "DFFFFFF|B..||..", "DFFDDFF|B..||..", "DGGDDGG|B..||..", "TTTTTTT|B--||--", "DFFDDFF|=======", "DDDDDDD|uuuuuuu"),
    /** Thin posts close to one another in front of wide windows. */
    COLONNADE("######|#_#_#_", "DFFFFF|w.w.w.", "DFFPFF|w.w.w.", "DGGGGG|w.w.w.", "TTTTTT|------", "DFFFFF|w.w.w.", "DDDDDD|uuuuuu"),
    /** Deep niches closed by an arch. */
    ARCHED("########|##nnnnn#", "########|Dw_____w", "DFFFFFFF|Dw.....w", "DFFGGGFF|Dwt...tw", "TTTTTTTT|D-------", "DFFFFFFF|DD<...>D", "TTTTTTTT|DDD<.>DD");

    private static final int FOOT = 0;
    private static final int ABOVE_FOOT = 1;
    private static final int PLAIN = 2;
    private static final int WINDOW = 3;
    private static final int BAND = 4;
    private static final int UNDER_EDGE = 5;
    private static final int EDGE = 6;
    private final String[][] rows;

    WallPattern(String... rows) {
        this.rows = new String[rows.length][];
        int wide = rows[0].indexOf('|');
        for (int i = 0; i < rows.length; i++) {
            this.rows[i] = new String[(rows[i].length() + 1) / (wide + 1)];
            for (int far = 0; far < this.rows[i].length; far++) {
                this.rows[i][far] = rows[i].substring(far * (wide + 1), far * (wide + 1) + wide);
            }
        }
    }

    /** Blocks after which the wall repeats. */
    public int rhythm() {
        return this.rows[0][0].length();
    }

    /** From one end to the other, y0 to y1; relief: whether anything may stand out toward out. */
    public void raise(BaseBuilder b, BasePalette p, int x0, int z0, int x1, int z1, int y0, int y1, Direction out, boolean windows, boolean relief) {
        int dx = Integer.signum(x1 - x0);
        int dz = Integer.signum(z1 - z0);
        Direction along = dx != 0 ? Direction.EAST : Direction.SOUTH;
        int length = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        int top = y1 - y0;
        // Counted from the middle, so that both ends look alike.
        int shift = Math.floorMod(-(length / 2), this.rhythm());
        for (int i = 0; i <= length; i++) {
            int t = (i + shift) % this.rhythm();
            boolean end = i == 0 || i == length;
            int x = x0 + dx * i;
            int z = z0 + dz * i;
            for (int h = 0; h <= top; h++) {
                String[] row = this.rows[row(h, top)];
                char face = row[0].charAt(t);
                if (end) {
                    face = h == 0 ? '#' : 'B';
                } else if (face == 'G' && !windows) {
                    face = 'D';
                } else if (face == 'F' && (h == 1 && b.pick(x, y0 + h, z, 10) < 5 || h == 2 && b.pick(x, y0 + h, z, 10) < 2)) {
                    // The rough stone of the foot fades into the metal.
                    face = '#';
                }

                b.set(x, y0 + h, z, block(p, face, out, along));
                for (int far = 1; relief && !end && far < row.length; far++) {
                    BlockState near = block(p, row[far].charAt(t), out, along);
                    if (near != null) {
                        b.set(x + far * out.getStepX(), y0 + h, z + far * out.getStepZ(), near);
                    }
                }
            }
        }
    }

    /** Which row goes at this height: a low wall loses the plain ones first, a high one gets a second floor of windows. */
    private static int row(int h, int top) {
        if (h == 0) {
            return FOOT;
        }

        if (h >= top - 1) {
            return h == top ? EDGE : UNDER_EDGE;
        }

        if (top < 5) {
            return WINDOW;
        }

        if (h == 1) {
            return ABOVE_FOOT;
        }

        int body = top - 3;
        int at = h - 2;
        if (body < 3) {
            return WINDOW;
        }

        if (body < 5) {
            return at == 0 || at == body - 1 && body > 3 ? PLAIN : WINDOW;
        }

        int band = body / 2 - 1;
        return at == band ? BAND : at < band ? WINDOW : at == band + 1 ? PLAIN : WINDOW;
    }

    @Nullable
    private static BlockState block(BasePalette p, char sign, Direction out, Direction along) {
        Direction in = out.getOpposite();
        return switch (sign) {
            case '#' -> p.plinth();
            case 'F' -> p.field();
            case 'D' -> p.dark();
            case 'T' -> p.trim();
            case 'B' -> p.beam(Direction.Axis.Y);
            case 'P' -> p.panel();
            case 'G' -> p.glass();
            case 'n' -> p.stairs(in, Half.BOTTOM);
            case 'u' -> p.stairs(in, Half.TOP);
            case '<' -> p.stairs(along.getOpposite(), Half.TOP);
            case '>' -> p.stairs(along, Half.TOP);
            case '-' -> p.slab(SlabType.TOP);
            case '_' -> p.slab(SlabType.BOTTOM);
            case 'w' -> p.post();
            case 't' -> p.shutter(out);
            case '|' -> p.pipe(Direction.Axis.Y);
            case '=' -> p.pipe(along.getAxis());
            default -> null;
        };
    }
}
