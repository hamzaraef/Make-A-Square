package threading;

import java.util.concurrent.CancellationException;

/** Lets the GUI thread pause, stop and slow down the solver threads. */
public final class SearchControl {

    private volatile int delayMillis;
    private volatile boolean paused;
    private volatile boolean stopped;

    public void setDelayMillis(int millis) {
        delayMillis = Math.max(0, millis);
    }

    public synchronized void setPaused(boolean value) {
        paused = value;
        notifyAll(); // Wake any worker waiting in checkpoint().
    }

    public synchronized void stop() {
        stopped = true;
        notifyAll();
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isStopped() {
        return stopped;
    }

    /** Called by a worker after each step: sleeps, then waits while paused. */
    void checkpoint() {
        try {
            if (delayMillis > 0 && !stopped) {
                Thread.sleep(delayMillis);
            }
            synchronized (this) {
                while (paused && !stopped) {
                    wait();
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        }
        if (stopped) {
            throw new CancellationException();
        }
    }
}
