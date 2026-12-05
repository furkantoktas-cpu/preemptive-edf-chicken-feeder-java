
import java.awt.*;
import java.util.List;
import javax.swing.*;

public class SatietyChartPanel extends JPanel {

    private static final Color[] PALETTE = {
        new Color(220, 38, 38), // Tavuk 0 - Kırmızı
        new Color(37, 99, 235), // Tavuk 1 - Mavi
        new Color(22, 163, 74), // Tavuk 2 - Yeşil
        new Color(217, 119, 6), // Tavuk 3 - Turuncu
        new Color(147, 51, 234), // Tavuk 4 - Mor
        new Color(8, 145, 178), // Tavuk 5 - Camgöbeği
        new Color(219, 39, 119), // Tavuk 6 - Pembe
        new Color(101, 163, 13), // Tavuk 7 - Lime
        new Color(124, 45, 18), // Tavuk 8 - Kahverengi
        new Color(15, 23, 42) // Tavuk 9 - Lacivert/Siyah
    };

    private final List<Chicken> chickens;
    private final int maxSeconds;

    public SatietyChartPanel(List<Chicken> chickens, int maxSeconds) {
        this.chickens = chickens;
        this.maxSeconds = maxSeconds;
        setBackground(Color.WHITE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int padLeft = 65;
        int padRight = 150;
        int padTop = 35;
        int padBottom = 55;

        int plotW = Math.max(100, getWidth() - padLeft - padRight);
        int plotH = Math.max(100, getHeight() - padTop - padBottom);
        int zeroY = padTop + plotH / 2;
        g2.setColor(Color.DARK_GRAY);
        g2.drawRect(padLeft, padTop, plotW, plotH);

        g2.setColor(Color.DARK_GRAY);
        g2.drawLine(padLeft, zeroY, padLeft + plotW, zeroY);

        // Y ekseni etiketleri (+100%, 0%, -100%)
        g2.setColor(Color.BLACK);
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.drawString("+100%", 10, padTop + 12);
        g2.drawString("0%", 28, zeroY + 5);
        g2.drawString("-100%", 6, padTop + plotH);

        // X ekseni etiketleri (0..90 sn)
        for (int s = 0; s <= maxSeconds; s += 10) {
            int x = padLeft + (int) ((double) s / maxSeconds * plotW);
            g2.drawLine(x, padTop + plotH, x, padTop + plotH + 5);
            g2.drawString(s + "s", x - 10, padTop + plotH + 20);
        }

        // Her tavuk için çizgi çiz
        for (int i = 0; i < chickens.size(); i++) {
            List<Double> hist = chickens.get(i).getHistorySnapshot();
            if (hist.size() < 2) {
                continue;
            }

            Color c = PALETTE[i % PALETTE.length];
            g2.setColor(c);
            g2.setStroke(new BasicStroke(2.0f));

            for (int t = 0; t < hist.size() - 1; t++) {
                double v1 = hist.get(t);
                double v2 = hist.get(t + 1);

                int x1 = padLeft + (int) ((double) t / maxSeconds * plotW);
                int y1 = zeroY - (int) ((v1 / 100.0) * (plotH / 2.0));

                int x2 = padLeft + (int) ((double) (t + 1) / maxSeconds * plotW);
                int y2 = zeroY - (int) ((v2 / 100.0) * (plotH / 2.0));

                g2.drawLine(x1, y1, x2, y2);
            }

            // Lejant
            int legY = padTop + 15 + i * 20;
            g2.fillRect(padLeft + plotW + 15, legY - 10, 14, 14);
            g2.setColor(Color.BLACK);
            g2.drawString("Tavuk " + i, padLeft + plotW + 35, legY + 2);
        }
    }
}
