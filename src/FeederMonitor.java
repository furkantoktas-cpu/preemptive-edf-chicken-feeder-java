
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class FeederMonitor {

    public static final int MAX_CAPACITY = 3;

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition schedulerCondition = lock.newCondition();

    //Suan yiyen tavuk listesi 
    private final List<Chicken> eatingChickens = new ArrayList<>();
    //Ac bekleyen tavuk listesi
    private final List<Chicken> waitingChickens = new ArrayList<>();

    private int currentSecond = 0;

    public int getCurrentSecond() {
        lock.lock();
        try {
            return currentSecond;
        } finally {
            lock.unlock();
        }
    }

    public boolean acquireFeeder(Chicken chicken, int simDurationSec) throws InterruptedException {
        lock.lock();
        try {
            if (!waitingChickens.contains(chicken) && chicken.isAlive()) {
                waitingChickens.add(chicken);
            }
            while (chicken.isAlive() && currentSecond < simDurationSec) {
                if (chicken.consumePreemptedFlag()) {
                    waitingChickens.remove(chicken);
                    return false;
                }
                if (eatingChickens.size() < MAX_CAPACITY && isHighestPriorityWaiting(chicken)) {
                    waitingChickens.remove(chicken);
                    eatingChickens.add(chicken);
                    chicken.onEnterFeeder();

                    return true;

                }
                schedulerCondition.await();
            }
            waitingChickens.remove(chicken);
            return false;
        } finally {
            lock.unlock();
        }

    }

    public void releaseFeeder(Chicken chicken) {
        lock.lock();
        try {
            eatingChickens.remove(chicken);
            schedulerCondition.signalAll();

        } finally {
            lock.unlock();
        }
    }

    public void notifyDeath(Chicken chicken) {
        lock.lock();
        try {
            eatingChickens.remove(chicken);
            waitingChickens.remove(chicken);
            schedulerCondition.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public void stepOneSecond(List<Chicken> allChickens, int simDurationSec) {
        lock.lock();
        try {
            if (currentSecond >= simDurationSec) {
                schedulerCondition.signalAll();
                return;
            }
            currentSecond++;

            for (Chicken c : allChickens) {
                if (c.getState() == ChickenState.DEAD) {
                    continue;
                }
                c.tickSecond(this);
                if (c.getState() == ChickenState.HUNGRY && !eatingChickens.contains(c) && !waitingChickens.contains(c)) {
                    waitingChickens.add(c);
                }
            }

            checkAndApplyPreemption();
            schedulerCondition.signalAll();
        } finally {
            lock.unlock();
        }
    }

    private boolean isHighestPriorityWaiting(Chicken candidate) {
        return waitingChickens.stream()
                .filter(Chicken::isAlive)
                .min(Comparator.comparingInt(Chicken::getRemainingDeadline))
                .map(top -> top == candidate)
                .orElse(false);
    }

    private void checkAndApplyPreemption() {
        if (eatingChickens.size() < MAX_CAPACITY || waitingChickens.isEmpty()) {

            return;
        }
        Chicken mostUrgentWaiting = waitingChickens.stream()
                .filter(Chicken::isAlive)
                .min(Comparator.comparingInt(Chicken::getRemainingDeadline))
                .orElse(null);
        if (mostUrgentWaiting == null) {
            return;
        }

        Chicken leastUrgentEating = eatingChickens.stream()
                .filter(c -> c.getState() == ChickenState.EATING)
                .max(Comparator.comparingInt(Chicken::getRemainingDeadline))
                .orElse(null);
        if (leastUrgentEating != null && mostUrgentWaiting.getRemainingDeadline() < leastUrgentEating.getRemainingDeadline()) {
            leastUrgentEating.markPreempted();
        }
    }
}
