
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class SimulationApp extends JFrame {

    private static final int SIM_DURATION_SEC = 90;

    private final List<Chicken> chickens = new ArrayList<>();
    private final List<ChickenCardPanel> cards = new ArrayList<>();
    private final FeederMonitor monitor = new FeederMonitor();
    private final JLabel clockLabel = new JLabel("Süre: 0 / 90 sn");

    public SimulationApp() {
        super("Kesintili EDF Tavuk Çiftliği Simülasyonu");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 760);
        setLayout(new BorderLayout(10, 10));

        ChickenParams[] dataset = {
            //(tavuk_no,yeme_suresi,tokluk_suresi,olum_suresi)
            new ChickenParams(0, 15, 20, 25),
            new ChickenParams(1, 4, 15, 6),
            new ChickenParams(2, 12, 25, 22),
            new ChickenParams(3, 5, 12, 7),
            new ChickenParams(4, 15, 30, 28),
            new ChickenParams(5, 6, 18, 8),
            new ChickenParams(6, 10, 22, 15),
            new ChickenParams(7, 3, 10, 4),
            new ChickenParams(8, 14, 28, 24),
            new ChickenParams(9, 7, 19, 10)
        };
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 8));
        clockLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        topBar.add(clockLabel);
        topBar.add(new JLabel("Kapasite 3 Tavuk | Algoritma: Preemptive EDF"));
        add(topBar, BorderLayout.NORTH);

        JPanel gridPanel = new JPanel(new GridLayout(2, 5, 8, 8));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        for (ChickenParams p : dataset) {
            Chicken c = new Chicken(p, SIM_DURATION_SEC, true);
            chickens.add(c);
            ChickenCardPanel card = new ChickenCardPanel(c);
            cards.add(card);
            gridPanel.add(card);
        }
        add(gridPanel, BorderLayout.CENTER);
        startSimulation();
    }

    private void startSimulation() {
        for (Chicken c : chickens) {
            Thread t = new Thread(() -> c.executeLifecycle(monitor), "Chicken-" + c.getParams().id);
            t.setDaemon(true);
            t.start();
        }

        Timer simTimer = new Timer(1000, e -> {
            int now = monitor.getCurrentSecond();
            if (now >= SIM_DURATION_SEC) {
                ((Timer) e.getSource()).stop();
                for (Chicken c : chickens) {
                    c.stopSimulation();
                }
                openFinalChartWindow();
                return;
            }
            monitor.stepOneSecond(chickens, SIM_DURATION_SEC);
            clockLabel.setText("Süre: " + monitor.getCurrentSecond() + " / " + SIM_DURATION_SEC + " sn");

            for (ChickenCardPanel card : cards) {
                card.refreshUI();
            }
        });
        simTimer.start();
    }

    private void openFinalChartWindow() {
        JFrame chartFrame = new JFrame("90 Saniyelik Zaman / Yüzdelik Doygunluk Grafiği");
        chartFrame.setSize(1050, 620);
        chartFrame.setLocationRelativeTo(this);
        chartFrame.add(new SatietyChartPanel(chickens, SIM_DURATION_SEC));
        chartFrame.setVisible(true);
    }

    private static class ChickenCardPanel extends JPanel {

        private final Chicken chicken;
        private final JLabel titleLabel = new JLabel();
        private final JLabel statusLabel = new JLabel();
        private final JProgressBar eatBar = new JProgressBar(0, 100);
        private final JProgressBar satBar = new JProgressBar(0, 100);
        private final JProgressBar deathBar = new JProgressBar(0, 100);

        public ChickenCardPanel(Chicken chicken) {
            this.chicken = chicken;
            setLayout(new GridLayout(6, 1, 3, 3));
            setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));

            ChickenParams p = chicken.getParams();
            titleLabel.setText(String.format("Tavuk %d (C:%d T:%d S:%d)", p.id, p.c, p.t, p.s));
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

            statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
            statusLabel.setHorizontalAlignment(SwingConstants.CENTER);

            eatBar.setStringPainted(true);
            satBar.setStringPainted(true);
            deathBar.setStringPainted(true);

            add(titleLabel);
            add(statusLabel);
            add(wrapBar("Yeme:", eatBar));
            add(wrapBar("Tokluk:", satBar));
            add(wrapBar("Ölüm Sınırı:", deathBar));

            refreshUI();
        }

        private JPanel wrapBar(String caption, JProgressBar bar) {
            JPanel row = new JPanel(new BorderLayout(4, 0));
            row.setOpaque(false);
            JLabel lbl = new JLabel(caption);
            lbl.setPreferredSize(new Dimension(72, 16));
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
            row.add(lbl, BorderLayout.WEST);
            row.add(bar, BorderLayout.CENTER);
            return row;
        }

        public void refreshUI() {
            ChickenState st = chicken.getState();
            ChickenParams p = chicken.getParams();

            statusLabel.setText(st.getLabelTr());

            switch (st) {
                case EATING ->
                    setBackground(new Color(209, 250, 229));   // Açık yeşil
                case SATIATED ->
                    setBackground(new Color(219, 234, 254)); // Açık mavi
                case HUNGRY ->
                    setBackground(new Color(254, 243, 199));   // Açık sarı
                case DEAD ->
                    setBackground(new Color(254, 202, 202));     // Açık kırmızı
            }

            // 1. Yeme ilerlemesi
            int eatPct = (int) Math.round((chicken.getEatenSeconds() * 100.0) / Math.max(1, p.c));
            eatBar.setValue(eatPct);
            eatBar.setString(chicken.getEatenSeconds() + "/" + p.c + " sn");

            // 2. Kalan tokluk
            int satPct = (int) Math.round((chicken.getRemainingSatSeconds() * 100.0) / Math.max(1, chicken.getTotalSatTargetSeconds()));
            satBar.setValue(satPct);
            satBar.setString(chicken.getRemainingSatSeconds() + " sn");

            // 3. Ölüm eşiği geri sayımı (kalan S oranına göre)
            int deathPct = (int) Math.round((chicken.getRemainingDeadline() * 100.0) / Math.max(1, p.s));
            deathBar.setValue(deathPct);
            deathBar.setString(chicken.getRemainingDeadline() + "/" + p.s + " sn");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SimulationApp().setVisible(true));
    }
}
