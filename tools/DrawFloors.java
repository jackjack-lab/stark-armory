import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/** Floors of the factory, the islands and the station, from what VisualCheck's scene "plans" reads. java tools/DrawFloors.java plan_x.txt out.png "Title" y=Name... */
public class DrawFloors {
    static final int C = 14;
    static final Map<String, String> NAMES = Map.ofEntries(Map.entry("DORMITORY", "Dormitorio"), Map.entry("ARMOURY", "Armeria"), Map.entry("RADIO", "Sala radio"),
        Map.entry("STORAGE", "Magazzino"), Map.entry("OFFICE", "Ufficio"), Map.entry("WORKSHOP", "Officina"), Map.entry("MESS", "Mensa"), Map.entry("LABORATORY", "Laboratorio"),
        Map.entry("VAULT", "Caveau"), Map.entry("DECK", "Ponte"), Map.entry("HALL", "Sala della console"), Map.entry("TOWER", "Torre: rampa"), Map.entry("CABIN", "Cabina di controllo"),
        Map.entry("DOCK", "Molo dei droni"), Map.entry("HANGAR", "Hangar"), Map.entry("GATE", "Ingresso"), Map.entry("PUMPS", "Pompe"), Map.entry("OUTSIDE", "Dal mare"),
        Map.entry("ASSEMBLY", "Catena di montaggio"), Map.entry("CONTROL", "Sala controllo"), Map.entry("RAMP", "Rampa"), Map.entry("YARD", "Piazzale"), Map.entry("WALK", "Passerella"), Map.entry("LOW_WALK", "Passerella bassa"), Map.entry("HIGH_WALK", "Passerella alta"));

    static Color color(char c) {
        return switch (c) {
            case '#' -> new Color(0x23262E);
            case 'G' -> new Color(0xB99BE8);
            case 'D' -> new Color(0xF08A24);
            case 'V' -> new Color(0xD02020);
            case 'M' -> new Color(0x35C4E8);
            case 'L' -> new Color(0xF07080);
            case 'K' -> new Color(0x8A2BE2);
            case 'C' -> new Color(0xE8B90C);
            case 'B' -> new Color(0x7FA6D6);
            case 'I', 'f' -> new Color(0xC9BFA9);
            case 'w' -> new Color(0xA9CFEA);
            case '.' -> new Color(0xFBF7EC);
            default -> new Color(0xEDF1F5);
        };
    }

    public static void main(String[] args) throws Exception {
        List<String[]> marks = new ArrayList<>();
        Map<Integer, List<String>> floors = new LinkedHashMap<>();
        int[] size = new int[4];
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] p = line.split(" ", 4);
            if (p[0].equals("size")) {
                String[] s = line.split(" ");
                for (int i = 0; i < 4; i++) size[i] = Integer.parseInt(s[i + 1]);
            } else if (p[0].equals("mark")) {
                marks.add(line.split(" "));
            } else {
                floors.computeIfAbsent(Integer.parseInt(p[1]), y -> new ArrayList<>()).add(p[3]);
            }
        }

        int w = (size[2] - size[0] + 1) * C;
        int h = (size[3] - size[1] + 1) * C;
        int count = args.length - 3;
        BufferedImage image = new BufferedImage(w + 40, 70 + count * (h + 50) + 50, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setColor(new Color(0x23262E));
        g.setFont(new Font("Segoe UI", Font.BOLD, 34));
        g.drawString(args[2], 20, 46);
        for (int n = 0; n < count; n++) {
            String[] floor = args[n + 3].split("=", 2);
            int y = Integer.parseInt(floor[0]);
            int top = 70 + n * (h + 50) + 36;
            g.setColor(new Color(0x23262E));
            g.setFont(new Font("Segoe UI", Font.BOLD, 22));
            g.drawString(floor[1], 20, top - 10);
            List<String> rows = floors.get(y);
            for (int r = 0; r < rows.size(); r++) {
                for (int x = 0; x < rows.get(r).length(); x++) {
                    g.setColor(color(rows.get(r).charAt(x)));
                    g.fillRect(20 + x * C, top + r * C, C, C);
                }
            }

            g.setFont(new Font("Segoe UI", Font.BOLD, 17));
            FontMetrics m = g.getFontMetrics();
            for (String[] mark : marks) {
                if (Math.abs(Integer.parseInt(mark[3]) - y) > 1) continue;
                String name = NAMES.getOrDefault(mark[1].replaceAll("\\d", ""), mark[1]);
                int cx = 20 + (Integer.parseInt(mark[2]) - size[0]) * C;
                int cy = top + (Integer.parseInt(mark[4]) - size[1]) * C;
                int wide = m.stringWidth(name);
                cx = Math.max(24 + wide / 2, Math.min(w + 14 - wide / 2, cx));
                g.setColor(new Color(255, 255, 255, 230));
                g.fillRoundRect(cx - wide / 2 - 5, cy - 11, wide + 10, 23, 8, 8);
                g.setColor(new Color(0x23262E));
                g.drawString(name, cx - wide / 2, cy + 6);
            }
        }

        Object[][] legend = {{'#', "muro"}, {'G', "vetro"}, {'D', "porta blindata"}, {'V', "porta del caveau"}, {'M', "membrana"}, {'L', "laser"}, {'K', "console"}, {'C', "cassa"}, {'B', "letto"}, {'w', "acqua"}, {'f', "arredi"}};
        g.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        int x = 20;
        for (Object[] entry : legend) {
            g.setColor(color((char)entry[0]));
            g.fillRect(x, image.getHeight() - 36, 18, 18);
            g.setColor(new Color(0x23262E));
            g.drawRect(x, image.getHeight() - 36, 18, 18);
            g.drawString((String)entry[1], x + 24, image.getHeight() - 21);
            x += 40 + g.getFontMetrics().stringWidth((String)entry[1]);
        }

        javax.imageio.ImageIO.write(image, "png", new java.io.File(args[1]));
    }
}
