package com.hms.ui.shell;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.HierarchyEvent;

import java.util.List;
import java.util.Vector;
import java.util.function.Function;

public final class UiUtil {
    public static final Color PRIMARY = new Color(0x0F766E);
    public static final Color PRIMARY_DARK = new Color(0x0B5C56);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color SUCCESS = new Color(0x1E8449);
    public static final Color BORDER = new Color(0xD0D7DE);
    public static final Color MUTED = new Color(0x6B7785);

    private UiUtil() {}


    /**
     * Runs r every time the component becomes visible (for example when its tab
     * is selected).
     */
    public static void onShown(JComponent c, Runnable r) {
        c.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && c.isShowing()) {
                r.run();
            }
        });
    }
    
    // ---------- buttons (FlatLaf style strings; harmless if FlatLaf isn't installed)
    public static JButton primary(JButton b) {
        b.putClientProperty("FlatLaf.style",
                "background:#0F766E; foreground:#FFFFFF; hoverBackground:#0B5C56; "
                        + "pressedBackground:#094A45; borderWidth:0; focusWidth:0; font:bold");
        return b;
    }

    public static JButton danger(JButton b) {
        b.putClientProperty("FlatLaf.style",
                "foreground:#C0392B; borderColor:#C0392B; hoverBackground:#FDECEA");
        return b;
    }

    public static JButton topBarButton(JButton b) {
        b.putClientProperty("FlatLaf.style",
                "background:#0B5C56; foreground:#FFFFFF; hoverBackground:#094A45; "
                        + "pressedBackground:#073B37; borderWidth:0; focusWidth:0");
        return b;
    }

    // ---------- labels
    public static void showStatus(JLabel label, String message, boolean error) {
        label.setForeground(error ? DANGER : SUCCESS);
        label.setText(message);
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 14f));
        l.setForeground(PRIMARY_DARK);
        return l;
    }

    // ---------- layout helpers
    public static JPanel formPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        return p;
    }

    /** Vertical stack, left aligned. */
    public static JPanel vbox(int gap, JComponent... items) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < items.length; i++) {
            items[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(items[i]);
            if (i < items.length - 1) p.add(Box.createVerticalStrut(gap));
        }
        return p;
    }

    /** Horizontal row, left aligned. */
    public static JPanel hbox(int gap, JComponent... items) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        for (int i = 0; i < items.length; i++) {
            p.add(items[i]);
            if (i < items.length - 1) p.add(Box.createHorizontalStrut(gap));
        }
        p.add(Box.createHorizontalGlue());
        return p;
    }

    public static JPanel form() {
        return new JPanel(new GridBagLayout());
    }

    public static void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 10);

        c.gridx = 0;
        c.anchor = field instanceof JScrollPane ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        form.add(new JLabel(label), c);

        c.gridx = 1;
        c.anchor = GridBagConstraints.WEST;
        form.add(field, c);

        c.gridx = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(Box.createHorizontalGlue(), c);   // keeps the form left-aligned
    }

    public static JPanel searchBar(JTextField field, String prompt, Runnable onSearch) {
        field.putClientProperty("JTextField.placeholderText", prompt);
        JButton go = primary(new JButton("Search"));
        go.addActionListener(e -> onSearch.run());
        field.addActionListener(e -> onSearch.run());
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        p.add(field, BorderLayout.CENTER);
        p.add(go, BorderLayout.EAST);
        return p;
    }

    // ---------- tables
    public static <T> JTable table(ListTableModel<T> model, int... widths) {
        JTable t = new JTable(model);
        t.setRowHeight(28);
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setShowVerticalLines(false);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        return t;
    }

    public static JComponent tableWrap(JTable t, int top) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(top, 10, 10, 10));
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    /** Colors the appointment status text. */
    public static DefaultTableCellRenderer statusRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                           boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, focus, r, c);
                setFont(getFont().deriveFont(Font.BOLD));
                if (!sel) {
                    setForeground(switch (String.valueOf(v)) {
                        case "COMPLETED" -> SUCCESS;
                        case "CANCELED" -> DANGER;
                        default -> new Color(0x1F6FB2);
                    });
                }
                return this;
            }
        };
    }

    // ---------- combo boxes
    @SuppressWarnings("unchecked")
    public static <T> ListCellRenderer<Object> renderer(Function<T, String> f) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText(value == null ? "" : f.apply((T) value));
                return this;
            }
        };
    }

    /** Replaces the items and leaves nothing selected. */
    public static <T> void setItems(JComboBox<T> box, List<T> items) {
        box.setModel(new DefaultComboBoxModel<T>(new Vector<T>(items)));
        box.setSelectedIndex(-1);
    }

    @SuppressWarnings("unchecked")
    public static <T> T selected(JComboBox<T> box) {
        return (T) box.getSelectedItem();
    }

    // ---------- dialogs
    public static void alert(Component parent, int messageType, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Hospital Management System", messageType);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Please confirm",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
