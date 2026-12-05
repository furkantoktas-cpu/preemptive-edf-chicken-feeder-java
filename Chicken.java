
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Chicken implements Runnable {

    private final ChickenParams params;
    private final int simDurationSec;

    private ChiceknState state = ChickenState.HUNGRY;
    private int remainingSatSeconds;
    private int totalSatTargetSeconds;
    private int remainingDeadline;
    private int eatenSeconds;

    private boolean preempted = false;
    private volatile boolean isRunning = true;

    private final List<Double> history = Collections.synchronizedList(new ArrayList<>());

    public Chicken(ChickenParams params, int simDurationSec, boolean startHungry) {
        this.params = params;
        this.simDurationSec = simDurationSec;

        if (startHungry) {
            this.state = ChickenState.HUNGRY;
            this.remainingDeadline = params.s;
            this.remainingSatSeconds = 0;
            this.totalSatTargetSeconds = params.t;
        } else {
            this.state = ChickenState.SATIATED;
            this.remainingSatSeconds = params.t;
            this.totalSatTargetSeconds = params.t;
            this.remainingDeadline = params.s;
        }
        history.add(computeSatietyScore());
    }

    public ChickenParams getParams() {
        return params;
    }

    public synchronized ChickenState getState() {
        return state;
    }

    public synchronized int getRemainingSatSeconds() {
        return remainingSatSeconds;
    }

    public synchronized int getTotalSatTargetSeconds() {
        return Math.max(1, totalSatTargetSeconds);
    }

    public synchronized int getRemainingDeadline() {
        return remainingDeadline;
    }

    public synchronized int getEatenSeconds() {
        return eatenSeconds;
    }

    public synchronized boolean isAlive() {
        return state != ChickenState.DEAD;
    }

    public synchronized void onEnterFeeder() {
        if (state != ChickenState.DEAD) {
            state = ChickenState.EATING;
            preemptedFlag = false;
        }
    }

    public synchronized void markPreemted() {
        if (state == ChickenState.EATING) {
            preemptedFlag = true;
        }
    }

    public synchronized boolean consumePreemptedFlag() {
        boolean val = preemptedFlag;
        preemptedFlag = false;
        return val;
    }

    public void stopSimulation() {
        running = false;
    }

    public synchronized void tickSecond(FeedMonitor monitor) {
        if (state == ChickenState.DEAD) {
            return;
        }
        switch (state) {
            case SATIATED -> {
                remainingSatSeconds--;
                if (remainingSatSeconds <= 0) {
                    remainingSatSeconds = 0;
                    state = ChickenState.HUNGRY;
                    remainingDeadline = params.s;
                }
            }
            case HUNGRY -> {
                remainingDeadLine--;
                if (remainingDeadLine <= 0) {
                    remainingDeadLine = 0;
                    state = ChickenState.DEAD;
                    monitor.notifyDeath(this);
                }
            }
            case EATING -> {
                eatenSeconds++;
                if (eatenSeconds >= params.c) {
                    eatenSeconds = 0;
                    totalSatTargetSeconds = params.t;
                    remainingSatSeconds = params.t;
                    remainingDeadline = params.s;
                    state = ChickenState.SATIATED;
                    monitor.releaseFeeder(this);

                }
            }
            case DEAD -> {
                //Öldü
            }
        };

        recordHistory();
    }

    private synchronized void applyPartialSatietyAndSleep(FeederMonitor monitor) {
        if (state == ChickenState.DEAD) {
            return;
        }
        double ratio = Math.min(1.0, (double) eatenSeconds / params.c);
        int partialT = Math.max(1, (int) Math.round(ratio * params.t));

        eatenSeconds = 0;
        totalSatTargetSeconds = partialT;
        remainingSatSeconds = partialT;
        remainingDeadline = params.s;
        state = ChickenState.SATIATED;
        monitor.releaseFeeder(this);
    }

    public synchronized double computeStietyScore() {
        return switch (state) {
            case SATIATED -> {
                double ratio = (double) remainingSatSeconds / Math.max(1, totalSatTargetSeconds);
                yield Math.max(0.0, Math.min(100.0, ratio * 100.0));
            }
            case EATING -> {
                double progress = (double) eatenSeconds / Math.max(1, params.c);
                yield Math.max(0.0, Math.min(100.0, progress * 100.0));
            }
            case HUNGRY -> {
                double hungerRatio = 1.0 - ((double) remainingDeadLine / Math.max(1, params.s));
                yield -Math.max(0.0, Math.min(100.0, hungerRatio * 100.0));
            }
            case DEAD ->
                -100.0;

        };

    }

    private void recordHistory() {
        history.add(computeSatietyScore());
    }

    public List<Double> getHistorySnapshot() {
        synchronized (history) {
            return new ArrayList<>(history);
        }
    }

    @Override
    public void run() {

    }

    public void executeLifecycle(FeedMonitor monitor) {
        try {
            while (running && isAlive() && monitor.geCurrentSecond() < simDurationSec) {
                ChickenState current;
                synchronized (this) {
                    current = this.state;
                }
                if (current == ChickenState.HUNGRY) {
                    boolean entered = monitor.acquireFeeder(this, simDurationSec);
                    if (entered) {
                        while (running && isAlive() && monitor.getCurrentSecond() < simDurationSec) {
                            boolean isPreempted;
                            ChickenState st;
                            synchronized (this) {
                                isPreempted = this.preemptedFlag;
                                st = this.state;
                            }
                            if (isPreempted) {
                                applyPartialSatietyAndSleep(monitor);
                                break;
                            }
                            if (st != ChickenState.EATING) {
                                break;
                            }
                            thread.sleep(1000);
                        }
                    } else {
                        boolean isPreempted;
                        synchronized (this) {
                            isPreempted = this.preemptedFlag;
                        }
                        if (isPreempted && isAlive()) {
                            applyPartialSatietyAndSleep(monitor);
                        }
                    }
                }
                thread.sleep(1000);
            }
        }catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
