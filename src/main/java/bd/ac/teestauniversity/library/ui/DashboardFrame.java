package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.*;
import bd.ac.teestauniversity.library.model.User;
import bd.ac.teestauniversity.library.service.ReservationScheduler;
import bd.ac.teestauniversity.library.util.DataSourceFactory;
import bd.ac.teestauniversity.library.util.IconLoader;

import javax.sql.DataSource;
import javax.swing.*;
import java.awt.*;

/**
 * Dashboard with a reordered sidebar and cards for each module.
 */
public class DashboardFrame extends JFrame {

    private final User currentUser;
    private final UserDao userDao;

    private final JPanel cards;
    private final CardLayout cardLayout;

    // card names
    private static final String BORROW = "BORROW";
    private static final String RETURN = "RETURN";
    private static final String FINES = "FINES";
    private static final String RESERVATIONS = "RESERVATIONS";
    private static final String HOME = "HOME";
    private static final String INVENTORY = "INVENTORY";
    private static final String MEMBERS = "MEMBERS";
    private static final String REPORTS = "REPORTS";

    private final BorrowPanel borrowPanel;
    private final ReturnPanel returnPanel;
    private final FinePaymentPanel finePaymentPanel;
    private final ReservationManagementPanel reservationManagementPanel;
    private final HomePanel homePanel;
    private final BookManagementPanel bookManagementPanel;
    private final MemberManagementPanel memberManagementPanel;
    private final ReportPanel reportPanel;

    private final ReservationScheduler reservationScheduler;

    public DashboardFrame(User currentUser, UserDao userDao) {
        super("Teesta University Library — Dashboard");
        this.currentUser = currentUser;
        this.userDao = userDao;

        DataSource ds = DataSourceFactory.getDataSource();

        // DAOs used by panels that require them
        BookDao bookDao = new BookDaoImpl(ds);
        MemberDao memberDao = new MemberDaoImpl(ds);
        BookCopyDao bookCopyDao = new BookCopyDaoImpl(ds);

        // Panels
        this.borrowPanel = new BorrowPanel();
        this.returnPanel = new ReturnPanel();
        this.finePaymentPanel = new FinePaymentPanel();
        this.reservationManagementPanel = new ReservationManagementPanel();
        this.homePanel = new HomePanel(bookDao, memberDao, bookCopyDao);
        this.bookManagementPanel = new BookManagementPanel(bookDao);
        this.memberManagementPanel = new MemberManagementPanel(memberDao);
        this.reportPanel = new ReportPanel();

        // Scheduler for reservation notifications
        this.reservationScheduler = new ReservationScheduler(ds);
        // for prod use large interval; for dev you can reduce (seconds)
        this.reservationScheduler.startPeriodic(30, 6 * 60 * 60);

        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);

        init();
    }

    private void init() {
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Left sidebar
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        sidebar.setBackground(new java.awt.Color(245,245,245));

        JLabel title = new JLabel("<html><b>Teesta University</b><br/><small>Library</small></html>");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setBorder(BorderFactory.createEmptyBorder(0,0,12,0));
        sidebar.add(title);

        // create buttons (icons optional)
        JButton borrowBtn = makeSidebarButton("Borrow", "borrow.png");
        JButton returnBtn = makeSidebarButton("Return", "return.png");
        JButton finesBtn = makeSidebarButton("Fines", "fines.png");
        JButton resBtn = makeSidebarButton("Reservations", "reservations.png");
        JButton homeBtn = makeSidebarButton("Home", "home.png");
        JButton invBtn = makeSidebarButton("Inventory", "inventory.png");
        JButton memBtn = makeSidebarButton("Members", "members.png");
        JButton reportsBtn = makeSidebarButton("Reports", "reports.png");
        JButton logoutBtn = makeSidebarButton("Logout", "logout.png");

        // listeners
        borrowBtn.addActionListener(e -> showCard(BORROW));
        returnBtn.addActionListener(e -> showCard(RETURN));
        finesBtn.addActionListener(e -> showCard(FINES));
        resBtn.addActionListener(e -> showCard(RESERVATIONS));
        homeBtn.addActionListener(e -> showCard(HOME));
        invBtn.addActionListener(e -> showCard(INVENTORY));
        memBtn.addActionListener(e -> showCard(MEMBERS));
        reportsBtn.addActionListener(e -> showCard(REPORTS));
        logoutBtn.addActionListener(e -> doLogout());

        // add in desired order
        sidebar.add(borrowBtn);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(returnBtn);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(finesBtn);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(resBtn);

        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(homeBtn);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(invBtn);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(memBtn);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(reportsBtn);

        sidebar.add(Box.createVerticalGlue());
        sidebar.add(logoutBtn);

        // Cards center
        cards.add(borrowPanel, BORROW);
        cards.add(returnPanel, RETURN);
        cards.add(finePaymentPanel, FINES);
        cards.add(reservationManagementPanel, RESERVATIONS);
        cards.add(homePanel, HOME);
        cards.add(bookManagementPanel, INVENTORY);
        cards.add(memberManagementPanel, MEMBERS);
        cards.add(reportPanel, REPORTS);

        // Main layout
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sidebar, cards);
        split.setDividerLocation(220);
        split.setOneTouchExpandable(true);
        split.setDividerSize(6);
        split.setBorder(null);

        setLayout(new BorderLayout());
        add(split, BorderLayout.CENTER);

        // bottom toolbar: manual controls
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.setBorder(BorderFactory.createEmptyBorder(6,8,8,8));

        JButton notifyNow = new JButton("Run Notifications");
        notifyNow.addActionListener(ev -> {
            // run in background
            new Thread(() -> {
                try {
                    reservationScheduler.runNow();
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Reservation notifications processed."));
                } catch (Exception ex) {
                    ex.printStackTrace();
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Notification failed: " + ex.getMessage()));
                }
            }, "notify-now").start();
        });

        JButton refreshBtn = new JButton("Refresh Inventory");
        refreshBtn.addActionListener(ev -> {
            // refresh relevant panels
            try {
                // if panels expose explicit refresh methods, call them; else call loadBooks via reflection-friendly approach
                bookManagementPanel.loadBooks(); // NOTE: this method must be public in your panel; if it's private, change visibility
                homePanel.refresh();           // NOTE: make sure HomePanel has refresh() public; else remove
            } catch (Throwable t) {
                // best-effort: fallback to showing inventory card then back to home to trigger refresh
                try { showCard(INVENTORY); showCard(HOME); } catch (Exception ignored) {}
            }
        });

        JButton resetPassBtn = new JButton("Reset User Password (librarian)");
        resetPassBtn.addActionListener(ev -> {
            JOptionPane.showMessageDialog(this, "Reset password action (implement UI).");
        });

        bottom.add(notifyNow);
        bottom.add(Box.createHorizontalStrut(8));
        bottom.add(refreshBtn);
        bottom.add(Box.createHorizontalStrut(8));
        bottom.add(resetPassBtn);

        add(bottom, BorderLayout.SOUTH);

        // show initial card
        showCard(HOME);
    }

    private JButton makeSidebarButton(String text, String iconName) {
        ImageIcon icon = IconLoader.loadScaled(iconName, 20);
        JButton b = (icon != null) ? new JButton(text, icon) : new JButton(text);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setIconTextGap(12);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    private void showCard(String name) {
        cardLayout.show(cards, name);
    }

    private void doLogout() {
        try {
            if (reservationScheduler != null) reservationScheduler.stop();
        } catch (Exception ignored) {}
        dispose();
        LoginFrame.showDefault();
    }
}
