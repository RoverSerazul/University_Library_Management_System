import bd.ac.teestauniversity.library.util.DataSourceFactory;
import bd.ac.teestauniversity.library.service.ReservationNotificationService;

public class ReservationNotifyTest {
    public static void main(String[] args) {
        var ds = DataSourceFactory.getDataSource();
        var svc = new ReservationNotificationService(ds);

        // test: notify next for book id 1 (adjust id as needed)
        boolean notified = svc.notifyNextWaiting(1);
        System.out.println("notifyNextWaiting returned: " + notified);

        // optionally: process expirations
        // svc.processExpiredHolds();

        DataSourceFactory.closeDataSource();
    }
}
