package app.ui.shell;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;
import java.util.Vector;
import java.util.function.Function;

public final class UiUtil {
    public static final Color PRIMARY = new Color(0x0F766E);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color SUCCESS = new Color(0x1E8449);

    private UiUtil() {}

    // ---------- status label
    /** Shows a controller message: green on success, red on error. */
    public static void showStatus(JLabel label, String message, boolean error) {
        label.setForeground(error ? DANGER : SUCCESS);
        label.setText(message);
    }

    // ---------- tables
    /**
     * Configures a JTable dropped in the designer: sets the model, row height,
     * single selection, click-to-sort headers and column widths.
     * Call it in the constructor, after initComponents().
     */
    public static void setupTable(JTable table, ListTableModel<?> model, int... widths) {
        table.setModel(model);
        table.setRowHeight(26);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Colors the appointment status text: SCHEDULED blue, COMPLETED green, CANCELED red. */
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
    /** Renderer that shows each item as text built by f. Use: box.setRenderer(UiUtil.<Doctor>renderer(d -> ...)) */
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

    /** Typed access to the selected item (null if none). */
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
