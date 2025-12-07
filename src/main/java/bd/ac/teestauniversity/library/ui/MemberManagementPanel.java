package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.MemberDao;
import bd.ac.teestauniversity.library.model.Member;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

public class MemberManagementPanel extends JPanel {

    private final MemberDao memberDao;
    private JTable table;
    private DefaultTableModel model;
    private JTextField searchField;
    private JComboBox<String> filterCombo;

    public MemberManagementPanel(MemberDao memberDao) {
        this.memberDao = memberDao;
        init();
        loadMembers();
    }

    private void init() {
        setLayout(new BorderLayout(8,8));
        model = new DefaultTableModel(new Object[]{"MemberId","Type","UniversityId","Department","Contact"}, 0) {
            public boolean isCellEditable(int row,int col){ return false; }
        };
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(8,8));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refresh = new JButton("Refresh");
        left.add(refresh);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        filterCombo = new JComboBox<>(new String[]{"All","UniversityId","Department","Type"});
        searchField = new JTextField(18);
        JButton searchBtn = new JButton("Search");
        JButton clearBtn = new JButton("Clear");
        search.add(filterCombo);
        search.add(searchField);
        search.add(searchBtn);
        search.add(clearBtn);

        top.add(left, BorderLayout.WEST);
        top.add(search, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        refresh.addActionListener(e -> loadMembers());
        searchBtn.addActionListener(e -> doSearch());
        clearBtn.addActionListener(e -> { searchField.setText(""); loadMembers(); });
    }

    private void loadMembers() {
        model.setRowCount(0);
        // MemberDao currently has findByUniversityId and countAll only.
        // If you have other methods, replace this. For now we'll query by iterating student ids (not ideal).
        // For simplicity, attempt to use member count and then no details: better to extend MemberDao later.
        // We'll use a naive SQL query via DataSource for listing all members (small dataset).
        try (var c = bd.ac.teestauniversity.library.util.DataSourceFactory.getDataSource().getConnection();
             var ps = c.prepareStatement("SELECT member_id, member_type, university_id, department, contact FROM members ORDER BY member_id")) {
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getInt("member_id"),
                            rs.getString("member_type"),
                            rs.getString("university_id"),
                            rs.getString("department"),
                            rs.getString("contact")
                    });
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Failed to load members: " + ex.getMessage());
        }
    }

    private void doSearch() {
        String q = searchField.getText().trim().toLowerCase();
        String mode = (String) filterCombo.getSelectedItem();
        if (q.isEmpty()) { loadMembers(); return; }

        // naive in-memory filter: fetch all and filter
        java.util.List<Member> list = new java.util.ArrayList<>();
        try (var c = bd.ac.teestauniversity.library.util.DataSourceFactory.getDataSource().getConnection();
             var ps = c.prepareStatement("SELECT member_id, member_type, university_id, department, contact FROM members ORDER BY member_id")) {
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    Member m = new Member();
                    m.setMemberId(rs.getInt("member_id"));
                    m.setMemberType(rs.getString("member_type"));
                    m.setUniversityId(rs.getString("university_id"));
                    m.setDepartment(rs.getString("department"));
                    m.setContact(rs.getString("contact"));
                    list.add(m);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        List<Member> filtered = list.stream().filter(m -> {
            switch (mode) {
                case "UniversityId": return m.getUniversityId()!=null && m.getUniversityId().toLowerCase().contains(q);
                case "Department": return m.getDepartment()!=null && m.getDepartment().toLowerCase().contains(q);
                case "Type": return m.getMemberType()!=null && m.getMemberType().toLowerCase().contains(q);
                default:
                    return (m.getUniversityId()!=null && m.getUniversityId().toLowerCase().contains(q))
                            || (m.getDepartment()!=null && m.getDepartment().toLowerCase().contains(q))
                            || (m.getMemberType()!=null && m.getMemberType().toLowerCase().contains(q));
            }
        }).collect(Collectors.toList());

        model.setRowCount(0);
        for (Member m : filtered) {
            model.addRow(new Object[]{m.getMemberId(), m.getMemberType(), m.getUniversityId(), m.getDepartment(), m.getContact()});
        }
    }
}
