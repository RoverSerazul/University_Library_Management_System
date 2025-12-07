package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.BookDao;
import bd.ac.teestauniversity.library.dao.BookCopyDao;
import bd.ac.teestauniversity.library.dao.MemberDao;

import javax.swing.*;
import java.awt.*;

/** HomePanel showing book/member/copy counts (uses BookCopyDao for accurate copies). */
public class HomePanel extends JPanel {
    private final BookDao bookDao;
    private final MemberDao memberDao;
    private final BookCopyDao bookCopyDao;

    private final JLabel booksValue;
    private final JLabel membersValue;
    private final JLabel copiesValue;

    public HomePanel(BookDao bookDao, MemberDao memberDao, BookCopyDao bookCopyDao) {
        this.bookDao = bookDao;
        this.memberDao = memberDao;
        this.bookCopyDao = bookCopyDao;

        booksValue = new JLabel("0", SwingConstants.CENTER);
        membersValue = new JLabel("0", SwingConstants.CENTER);
        copiesValue = new JLabel("0", SwingConstants.CENTER);

        init();
        refresh();
    }

    private void init() {
        setLayout(new BorderLayout(12,12));
        JPanel top = new JPanel(new GridLayout(1,3,10,10));
        top.setBorder(BorderFactory.createEmptyBorder(20,20,20,20));

        top.add(makeStatCard("Books", booksValue));
        top.add(makeStatCard("Members", membersValue));
        top.add(makeStatCard("Copies", copiesValue));

        add(top, BorderLayout.NORTH);

        JTextArea info = new JTextArea("Welcome to the Teesta University Library system.\n\nUse the sidebar to navigate.");
        info.setEditable(false);
        info.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        add(info, BorderLayout.CENTER);
    }

    private JPanel makeStatCard(String title, JLabel valueLabel) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(12,12,12,12)));

        JLabel t = new JLabel(title, SwingConstants.LEFT);
        t.setFont(t.getFont().deriveFont(Font.PLAIN));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 20f));

        p.add(t, BorderLayout.NORTH);
        p.add(valueLabel, BorderLayout.CENTER);
        return p;
    }

    public void refresh() {
        try {
            int books = bookDao.countAll();
            int members = memberDao.countAll();
            int copies = 0;
            try {
                copies = bookCopyDao.countAll();
            } catch (Exception e) {
                copies = 0;
            }

            booksValue.setText(String.valueOf(books));
            membersValue.setText(String.valueOf(members));
            copiesValue.setText(String.valueOf(copies));
        } catch (Exception ex) {
            ex.printStackTrace();
            booksValue.setText("0");
            membersValue.setText("0");
            copiesValue.setText("0");
        }
    }
}
