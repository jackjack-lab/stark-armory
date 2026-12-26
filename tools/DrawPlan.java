import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/** The plan of an outpost, floor by floor, from what VisualCheck's scene "plan" reads. java tools/DrawPlan.java plan.txt out.png */
public class DrawPlan {
    static final int C = 17;
    static final int R = 27;
    static final int SIDE = (2 * R + 1) * C;
    static final Color INK = new Color(0x23262E);
    static final Color YARD = new Color(0xE4EADB);
    static final Color ROOM = new Color(0xFBF7EC);
    static final Color ROOF = new Color(0xD5D8DE);
    static final Map<String, String> NAMES = Map.ofEntries(Map.entry("DORMITORY", "Dormitorio"), Map.entry("ARMOURY", "Armeria"), Map.entry("RADIO", "Sala radio"),
        Map.entry("STORAGE", "Magazzino"), Map.entry("OFFICE", "Ufficio"), Map.entry("WORKSHOP", "Officina"), Map.entry("MESS", "Mensa"), Map.entry("LABORATORY", "Laboratorio"),
        Map.entry("GUARDROOM", "Corpo di guardia"), Map.entry("CELLS", "Celle"), Map.entry("VAULT", "Deposito"));
    static Graphics2D g;
    static char[][] cells;

    static char at(int x, int z) {
        return Math.abs(x) > R || Math.abs(z) > R ? ' ' : cells[z + R][x + R];
    }

    static boolean in(int x, int z, int x0, int z0, int x1, int z1) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    static boolean tower(int x, int z) {
        return in(Math.abs(x), Math.abs(z), 16, 16, 24, 24);
    }

    static boolean room(int y, int x, int z) {
        boolean inTower = in(Math.abs(x), Math.abs(z), 17, 17, 23, 23);
        boolean keep = in(x, z, -12, -19, 12, -7);
        return y < 0 || inTower || y < 12 && keep || y == 1 && (in(x, z, -18, -4, -7, 9) || in(Math.abs(x), z, 5, 12, 15, 18));
    }

    /** What belongs to this floor; the rest is only drawn as roofs seen from above. */
    static boolean shown(int y, int x, int z) {
        return y == 1 || y < 0 && (in(x, z, -14, -20, 13, -6) || in(x, z, -26, -13, -14, -11)) || tower(x, z) && y > 0 || y > 1 && tower(x, z) || y == 6 && (in(x, z, -12, -19, 12, -7) || Math.max(Math.abs(x), Math.abs(z)) >= 20);
    }

    static boolean stair(int y, int x, int z) {
        boolean spiral = Math.max(Math.abs(Math.abs(x) - 20), Math.abs(Math.abs(z) - 20)) == 1;
        return y > 0 && y < 12 && spiral || y == 12 && at(x, z) == ' ' && spiral || (y == 1 || y == 6) && in(x, z, -10, -12, -6, -12) || y < 2 && in(x, z, 6, -12, 11, -12);
    }

    static void fill(int x, int z, Color color) {
        g.setColor(color);
        g.fillRect((x + R) * C, (z + R) * C, C, C);
    }

    static void inset(int x, int z, Color color, int gap) {
        g.setColor(color);
        g.fillRoundRect((x + R) * C + gap, (z + R) * C + gap, C - 2 * gap, C - 2 * gap, 4, 4);
    }

    static void roof(String name, int x0, int z0, int x1, int z1) {
        g.setColor(ROOF);
        g.fillRect((x0 + R) * C, (z0 + R) * C, (x1 - x0 + 1) * C, (z1 - z0 + 1) * C);
        g.setColor(new Color(0xB3B8C2));
        g.setStroke(new BasicStroke(1.5F));
        g.drawRect((x0 + R) * C, (z0 + R) * C, (x1 - x0 + 1) * C, (z1 - z0 + 1) * C);
        label(name, (x0 + x1) / 2.0, (z0 + z1) / 2.0, 14, false);
    }

    static void label(String text, double x, double z, int size, boolean bold) {
        g.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        FontMetrics m = g.getFontMetrics();
        String[] lines = text.split("\n");
        int w = Arrays.stream(lines).mapToInt(m::stringWidth).max().orElse(0);
        int h = m.getHeight() - 3;
        int cx = (int)((x + R + 0.5) * C);
        int cy = (int)((z + R + 0.5) * C);
        if (bold) {
            g.setColor(new Color(255, 255, 255, 225));
            g.fillRoundRect(cx - w / 2 - 5, cy - h * lines.length / 2 - 1, w + 10, h * lines.length + 3, 8, 8);
        }

        g.setColor(bold ? INK : new Color(0x4B515E));
        for (int i = 0; i < lines.length; i++) {
            g.drawString(lines[i], cx - m.stringWidth(lines[i]) / 2, cy - h * lines.length / 2 + h * i + m.getAscent() - 1);
        }
    }

    /** Points the way that goes up. */
    static void arrow(double x0, double z0, double x1, double z1) {
        double ax = (x0 + R + 0.5) * C;
        double ay = (z0 + R + 0.5) * C;
        double bx = (x1 + R + 0.5) * C;
        double by = (z1 + R + 0.5) * C;
        double angle = Math.atan2(by - ay, bx - ax);
        g.setColor(new Color(0x0B6E4F));
        g.setStroke(new BasicStroke(2.5F));
        g.draw(new Line2D.Double(ax, ay, bx, by));
        Path2D head = new Path2D.Double();
        head.moveTo(bx + 7 * Math.cos(angle), by + 7 * Math.sin(angle));
        head.lineTo(bx + 6 * Math.cos(angle + 2.2), by + 6 * Math.sin(angle + 2.2));
        head.lineTo(bx + 6 * Math.cos(angle - 2.2), by + 6 * Math.sin(angle - 2.2));
        head.closePath();
        g.fill(head);
    }

    static void cell(char c, int px, int py, boolean stairs) {
        int x = px;
        int z = py;
        if (stairs) {
            fill(x, z, new Color(0xBFE3D3));
            g.setColor(new Color(0x7DB9A1));
            g.setStroke(new BasicStroke(1));
            g.drawRect((x + R) * C, (z + R) * C, C, C);
            return;
        }

        switch (c) {
            case '#' -> fill(x, z, INK);
            case 'G' -> {
                fill(x, z, INK);
                inset(x, z, new Color(0xB99BE8), 4);
            }
            case 'D' -> fill(x, z, new Color(0xF08A24));
            case 'L' -> inset(x, z, new Color(0xE0303A), 5);
            case 'I' -> inset(x, z, new Color(0x7B8290), 5);
            case 'K' -> inset(x, z, new Color(0x8A2BE2), 1);
            case 'C' -> inset(x, z, new Color(0xE8B90C), 2);
            case 'B' -> inset(x, z, new Color(0x7FA6D6), 1);
            case 'f' -> inset(x, z, new Color(0xB9AE9A), 3);
            default -> {
            }
        }
    }

    static void floor(int y, String title, String note, Map<Integer, char[][]> all, List<String[]> marks, int ox, int oy) {
        cells = all.get(y);
        AffineTransform old = g.getTransform();
        g.translate(ox, oy);
        g.setColor(INK);
        g.setFont(new Font("Segoe UI", Font.BOLD, 28));
        g.drawString(title, 8, 30);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        g.drawString(note, 8, 54);
        g.translate(0, 64);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, SIDE, SIDE);
        if (y == 1) {
            g.setColor(YARD);
            g.fillRect((R - 22) * C, (R - 22) * C, 45 * C, 45 * C);
        } else if (y > 1) {
            g.setColor(new Color(0xF1F4EC));
            g.fillRect((R - 22) * C, (R - 22) * C, 45 * C, 45 * C);
            if (y == 12) {
                roof("Tetto del mastio", -12, -19, 12, -7);
                label("camminamento (piano sotto)", 0, 21, 14, false);
            }

            roof("Tetto dell'hangar", -18, -4, -7, 9);
            roof("Tetto", -15, 12, -5, 18);
            roof("Tetto", 5, 12, 15, 18);
            label("cortile (sotto)", 7, 3, 14, false);
        }

        for (int z = -R; z <= R; z++) {
            for (int x = -R; x <= R; x++) {
                if (!shown(y, x, z)) {
                    continue;
                }

                char c = at(x, z);
                boolean near = false;
                for (int i = 0; i < 9; i++) {
                    near |= at(x + i % 3 - 1, z + i / 3 - 1) != '#' && Math.abs(x + i % 3 - 1) < 26 && Math.abs(z + i / 3 - 1) < 23;
                }

                if (c == '#' && y < 0 && !near) {
                    continue;
                }

                boolean stairs = stair(y, x, z);
                if (room(y, x, z) && c != ' ' || y == 6 && c == '.') {
                    fill(x, z, y == 6 && !room(y, x, z) ? new Color(0xEFE6D2) : ROOM);
                } else if (c == ' ' && y == 6 && in(x, z, -3, -18, 3, -11)) {
                    fill(x, z, new Color(0xE9EDF5));
                }

                cell(c, x, z, stairs);
            }
        }

        if (y == 1 || y == 6) {
            arrow(-10, -12, -7, -12);
        }

        if (y < 2) {
            arrow(6, -12, 9.7, -12);
        }

        for (String[] mark : marks) {
            String name = NAMES.get(mark[1].replaceAll("\\d", ""));
            if (name != null && Integer.parseInt(mark[3]) == y) {
                int x = Integer.parseInt(mark[2]);
                label(name, x == -2 ? -2.5 : x, Integer.parseInt(mark[4]), 14, true);
            }
        }

        if (y < 0) {
            g.setColor(new Color(0xB3B8C2));
            g.setStroke(new BasicStroke(1.5F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{7, 6}, 0));
            g.drawRect((R - 22) * C, (R - 22) * C, 45 * C, 45 * C);
            label("tratteggio: le mura al piano di sopra", 0, 4, 14, false);
            label("sale al\npiano terra", 8.5, -9.8, 12, false);
            label("Condotto segreto", -18.5, -9.5, 14, true);
            label("scala a pioli:\nesce fuori\ndalle mura", -18.3, -16, 13, false);
        } else if (y == 1) {
            label("Sala di comando", 0, -10.4, 14, true);
            label("Hangar", -12.5, 7, 14, true);
            label("Piazzola\ncon navetta", 13, 3, 14, true);
            label("Cortile", 0, 4, 15, true);
            label("sale al\nprimo piano", -8, -9.6, 12, false);
            label("scende al\nsotterraneo", 8.3, -9.6, 12, false);
            label("Cancello", 0, 20, 14, true);
            label("strada d'arrivo", 0, 26, 14, false);
            inset(-24, -12, new Color(0xE0303A), 2);
            label("grata", -25, -13.6, 12, true);
        } else if (y == 6) {
            label("Ballatoio", 0, -8.5, 14, true);
            label("Scala", -8, -10, 14, true);
            label("sala di comando\n(vuoto sotto)", 0, -14.5, 13, false);
            label("Camminamento", 0, -21, 14, true);
            label("Camminamento", 0, 20.5, 14, true);
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (y > 0) {
                    label(y == 12 ? sx == sz ? "Torretta" : "Cecchino" : "Torre", sx * 20, sz * 25.6, 14, true);
                }
            }
        }

        g.setColor(new Color(0xC3C8D1));
        g.setStroke(new BasicStroke(1.5F));
        g.drawRect(0, 0, SIDE, SIDE);
        g.setTransform(old);
    }

    public static void main(String[] args) throws Exception {
        Map<Integer, char[][]> all = new HashMap<>();
        List<String[]> marks = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] part = line.split(" ", 4);
            if (part[0].equals("mark")) {
                marks.add(line.split(" "));
            } else {
                all.computeIfAbsent(Integer.parseInt(part[1]), k -> new char[2 * R + 1][])[Integer.parseInt(part[2]) + R] = part[3].toCharArray();
            }
        }

        int pad = 26;
        int w = 2 * SIDE + 3 * pad;
        int h = 70 + 2 * (SIDE + 64 + pad) + 100;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0xF6F7F9));
        g.fillRect(0, 0, w, h);
        g.setColor(INK);
        g.setFont(new Font("Segoe UI", Font.BOLD, 34));
        g.drawString("Avamposto Acheron (2.6): planimetria", pad + 8, 48);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        g.drawString("Cancello in basso. 1 quadretto = 1 blocco.", w - 400, 46);
        floor(-5, "Sotterraneo", "Sotto il mastio: celle dietro i laser e deposito in fondo", all, marks, pad, 70);
        floor(1, "Piano terra", "Mastio in alto, hangar e piazzola, due baracche ai lati del cancello", all, marks, 2 * pad + SIDE, 70);
        int second = 70 + SIDE + 64 + pad;
        floor(6, "Primo piano e camminamento", "Le torri portano al giro delle mura", all, marks, pad, second);
        floor(12, "Cima delle torri", "Due aperte con la torretta, due coperte con il cecchino", all, marks, 2 * pad + SIDE, second);
        int y = h - 74;
        Object[][] legend = {{'#', "muro"}, {'G', "finestra"}, {'D', "porta blindata"}, {'L', "laser"}, {'I', "sbarre"}, {'K', "console"}, {'C', "cassa"}, {'B', "letto"}, {'f', "arredo, rilievi"}, {'s', "scale (la freccia sale)"}};
        int x = pad + 8;
        g.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        for (Object[] item : legend) {
            AffineTransform old = g.getTransform();
            g.translate(x, y);
            cell((char)item[0], -R, -R, (char)item[0] == 's');
            g.setTransform(old);
            g.setColor(INK);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 18));
            g.drawString((String)item[1], x + C + 7, y + 15);
            x += C + 32 + g.getFontMetrics().stringWidth((String)item[1]);
        }

        g.drawString("Le stanze con arredo si scambiano di posto da un avamposto all'altro, e la pianta pu\u00f2 essere specchiata. Dormitorio, armeria e sala radio ci sono sempre.", pad + 8, h - 24);
        javax.imageio.ImageIO.write(image, "png", new java.io.File(args[1]));
        System.out.println(w + "x" + h);
    }
}
