package bd.ac.teestauniversity.library.service;

import bd.ac.teestauniversity.library.util.DataSourceFactory;

import javax.sql.DataSource;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReservationScheduler {

    private final ScheduledExecutorService executor;
    private final ReservationNotificationService svc;

    public ReservationScheduler(DataSource ds) {
        this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reservation-scheduler");
            t.setDaemon(true);
            return t;
        });
        this.svc = new ReservationNotificationService(ds);
    }

    /** Start periodic job: check expired holds every X minutes. */
    public void startPeriodic(long initialDelaySeconds, long periodSeconds) {
        executor.scheduleAtFixedRate(() -> {
            try {
                svc.processExpiredHolds();
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }, initialDelaySeconds, periodSeconds, TimeUnit.SECONDS);
    }

    /** Stop scheduler and cancel tasks. */
    public void stop() {
        try {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {}
    }

    /** Convenience: run an immediate sweep (blocking). */
    public void runNow() {
        try {
            svc.processExpiredHolds();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /** Expose service if you want to notify a specific book immediately. */
    public ReservationNotificationService getNotificationService() {
        return svc;
    }
}
