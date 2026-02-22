package info.mandarini.RestDocker.client;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import javax.imageio.ImageIO;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;

import info.mandarini.RestDocker.entities.Anagrafe;

public class AnagrafeApp extends JFrame {

    // ====== DIPENDENZE ======
    private final AnagClient client;

    // ====== PLACEHOLDER (solo quando entrambe chiuse) ======
    private JPanel topPlaceholder;
    private JPanel bottomPlaceholder;

    // ====== INSERT UI ======
    private final JTextField insEmail = new JTextField();
    private final JTextField insNome  = new JTextField();
    private final JButton btnRegistra = new JButton("Registra");
    private final JTextArea insResult = new JTextArea(4, 60);

    // ====== DATA UI ======
    private final JTextField dataId = new JTextField();
    private final JButton btnById = new JButton("CERCA PER ID");

    private final JTextField dataEmail = new JTextField();
    private final JButton btnByEmail = new JButton("CERCA PER EMAIL");

    private final JButton btnAll = new JButton("MOSTRA TUTTO");

    // Sort controls
    private final JComboBox<String> sortColumn = new JComboBox<>(new String[]{"ID", "NOME", "EMAIL"});
    private final JToggleButton sortAsc = new JToggleButton("ASC", true);
    private final JButton btnApplySort = new JButton("Applica ordinamento");

    // Table
    private final AnagrafeTableModel tableModel = new AnagrafeTableModel();
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<AnagrafeTableModel> sorter = new TableRowSorter<>(tableModel);

    // Status bar
    private final JLabel status = new JLabel("Pronto.");

    // Accordion sections
    private Collapsible insertSection;
    private Collapsible dataSection;

    // Material-like icons (vector)
    private final Icon deleteIcon = new MaterialTrashIcon(18);
    private final Icon editIcon   = new MaterialPencilIcon(18);

    public AnagrafeApp(AnagClient client) {
        super("Anagrafe - Sicura");
        this.client = Objects.requireNonNull(client);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 720));
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(buildMainPanel(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        setupTable();
        wireActions();

        updatePlaceholdersVisibility();
    }

    // =========================
    // MAIN LAYOUT
    // =========================
    private JComponent buildMainPanel() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        // TOP placeholder (logo)
        topPlaceholder = new JPanel(new GridBagLayout());
        topPlaceholder.setBorder(new EmptyBorder(12, 12, 12, 12));
        JLabel logoLabel = new JLabel("Caricamento logo...");
        topPlaceholder.add(logoLabel);
        loadLogoAsync(logoLabel);

        // BOTTOM placeholder (testo)
        bottomPlaceholder = new JPanel();
        bottomPlaceholder.setLayout(new BoxLayout(bottomPlaceholder, BoxLayout.Y_AXIS));
        bottomPlaceholder.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel t1 = new JLabel("Anagrafe");
        t1.setAlignmentX(Component.CENTER_ALIGNMENT);
        t1.setFont(t1.getFont().deriveFont(Font.BOLD, 40f));
        t1.setForeground(new Color(0, 140, 0)); // verde

        JLabel t2 = new JLabel("Sicura");
        t2.setAlignmentX(Component.CENTER_ALIGNMENT);
        t2.setFont(t2.getFont().deriveFont(Font.PLAIN, 28f));
        t2.setForeground(new Color(200, 0, 0)); // rosso

        bottomPlaceholder.add(t1);
        bottomPlaceholder.add(Box.createVerticalStrut(6));
        bottomPlaceholder.add(t2);

        // CENTER: sections
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        // build sections (both closed by default)
        insertSection = buildSection("INSERT", buildInsertPanel(), false);
        dataSection   = buildSection("DATA",   buildDataPanel(),   false);

        // accordion behavior
        installAccordion(insertSection, dataSection);

        center.add(insertSection.container);
        center.add(Box.createVerticalStrut(10));
        center.add(dataSection.container);

        root.add(topPlaceholder, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(bottomPlaceholder, BorderLayout.SOUTH);

        return root;
    }

    private JComponent buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(6, 10, 6, 10));
        status.setFont(status.getFont().deriveFont(Font.PLAIN, 12f));
        p.add(status, BorderLayout.CENTER);
        return p;
    }

    // =========================
    // INSERT PANEL
    // =========================
    private JComponent buildInsertPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        
        // NOME
        c.gridy = 0;

        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(new JLabel("NOME"), c);

        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        insNome.setColumns(30);
        p.add(insNome, c);

        // EMAIL
        c.gridy = 1;

        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(new JLabel("EMAIL"), c);

        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        insEmail.setColumns(30);
        p.add(insEmail, c);

        // button
        c.gridy = 2;
        c.gridx = 0; c.gridwidth = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(btnRegistra, c);
        c.gridwidth = 1;

        // result area
        c.gridy = 3;
        insResult.setEditable(false);
        insResult.setLineWrap(true);
        insResult.setWrapStyleWord(true);

        JScrollPane sp = new JScrollPane(insResult);
        sp.setPreferredSize(new Dimension(900, 140));

        c.gridx = 0; c.gridwidth = 2;
        c.weightx = 1.0; c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        p.add(sp, c);

        return p;
    }

    // =========================
    // DATA PANEL
    // =========================
    private JComponent buildDataPanel() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel controls = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        int r = 0;

        // ID row
        c.gridy = r;

        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(new JLabel("Id"), c);

        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        dataId.setColumns(14);
        controls.add(dataId, c);

        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(btnById, c);

        // EMAIL row
        r++; c.gridy = r;

        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(new JLabel("Email"), c);

        c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
        dataEmail.setColumns(30);
        controls.add(dataEmail, c);

        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(btnByEmail, c);

        // ALL
        r++; c.gridy = r;
        c.gridx = 0; c.gridwidth = 3; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(btnAll, c);
        c.gridwidth = 1;

        // SORT
        r++; c.gridy = r;

        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(new JLabel("Ordina per"), c);

        c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(sortColumn, c);

        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(sortAsc, c);

        c.gridx = 3; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        controls.add(btnApplySort, c);

        root.add(controls, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(table);
        root.add(tableScroll, BorderLayout.CENTER);

        return root;
    }

    // =========================
    // COLLAPSIBLE SECTION (no listeners inside)
    // =========================
    private Collapsible buildSection(String title, JComponent content, boolean expandedByDefault) {
        JPanel container = new JPanel(new BorderLayout());
        container.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(new EmptyBorder(8, 10, 8, 10));
        header.setBackground(new Color(245, 245, 245));
        header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(lblTitle.getFont().deriveFont(Font.BOLD, 13f));
        lblTitle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel lblArrow = new JLabel();
        lblArrow.setFont(lblArrow.getFont().deriveFont(Font.BOLD, 14f));
        lblArrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        header.add(lblTitle, BorderLayout.WEST);
        header.add(lblArrow, BorderLayout.EAST);

        container.add(header, BorderLayout.NORTH);
        container.add(content, BorderLayout.CENTER);

        Collapsible sec = new Collapsible(container, header, lblTitle, lblArrow, content);
        sec.setExpanded(expandedByDefault);

        return sec;
    }

    private void installAccordion(Collapsible a, Collapsible b) {
        // click su tutta la barra (header + title + arrow) => toggle con mutua esclusione
        MouseAdapter clickA = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                boolean newState = !a.expanded;
                a.setExpanded(newState);
                if (newState) b.setExpanded(false);
                updatePlaceholdersVisibility();
            }
        };
        MouseAdapter clickB = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                boolean newState = !b.expanded;
                b.setExpanded(newState);
                if (newState) a.setExpanded(false);
                updatePlaceholdersVisibility();
            }
        };

        a.header.addMouseListener(clickA);
        a.title.addMouseListener(clickA);
        a.arrow.addMouseListener(clickA);

        b.header.addMouseListener(clickB);
        b.title.addMouseListener(clickB);
        b.arrow.addMouseListener(clickB);
    }

    private void updatePlaceholdersVisibility() {
        boolean bothClosed = (insertSection != null && dataSection != null)
                && !insertSection.expanded
                && !dataSection.expanded;

        if (topPlaceholder != null) topPlaceholder.setVisible(bothClosed);
        if (bottomPlaceholder != null) bottomPlaceholder.setVisible(bothClosed);

        revalidate();
        repaint();
    }

    // =========================
    // TABLE SETUP
    // =========================
    private void setupTable() {
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);
        table.setRowHeight(30);

        TableColumnModel cols = table.getColumnModel();
        cols.getColumn(0).setPreferredWidth(80);
        cols.getColumn(1).setPreferredWidth(260);
        cols.getColumn(2).setPreferredWidth(360);
        cols.getColumn(3).setPreferredWidth(60);
        cols.getColumn(4).setPreferredWidth(60);

        cols.getColumn(3).setCellRenderer(new IconRenderer(deleteIcon));
        cols.getColumn(3).setCellEditor(new IconEditor(deleteIcon, this::onDeleteRow));

        cols.getColumn(4).setCellRenderer(new IconRenderer(editIcon));
        cols.getColumn(4).setCellEditor(new IconEditor(editIcon, this::onEditRow));

        sorter.setComparator(0, Comparator.comparingLong(a -> (Long) a));
        sorter.setComparator(1, Comparator.comparing(a -> String.valueOf(a), String.CASE_INSENSITIVE_ORDER));
        sorter.setComparator(2, Comparator.comparing(a -> String.valueOf(a), String.CASE_INSENSITIVE_ORDER));

        applySortFromControls();
    }

    private void wireActions() {
        btnRegistra.addActionListener(e -> doInsert());

        btnAll.addActionListener(e -> doGetAll());
        btnByEmail.addActionListener(e -> doGetByEmail());
        btnById.addActionListener(e -> doGetById());

        btnApplySort.addActionListener(e -> applySortFromControls());
        sortAsc.addActionListener(e -> sortAsc.setText(sortAsc.isSelected() ? "ASC" : "DESC"));

        dataEmail.addActionListener(e -> doGetByEmail());
        dataId.addActionListener(e -> doGetById());
    }

    private void applySortFromControls() {
        int col = switch (String.valueOf(sortColumn.getSelectedItem())) {
            case "NOME" -> 1;
            case "EMAIL" -> 2;
            default -> 0;
        };
        SortOrder order = sortAsc.isSelected() ? SortOrder.ASCENDING : SortOrder.DESCENDING;
        sorter.setSortKeys(List.of(new RowSorter.SortKey(col, order)));
        sorter.sort();
    }

    // =========================
    // ASYNC ACTIONS
    // =========================
    private void doInsert() {
        String email = insEmail.getText().trim();
        String nome  = insNome.getText().trim();

        if (email.isBlank() || nome.isBlank()) {
            JOptionPane.showMessageDialog(this, "Compila EMAIL e NOME.", "Dati mancanti", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setBusy(true, "Inserimento in corso...");

        new SwingWorker<Anagrafe, Void>() {
            @Override protected Anagrafe doInBackground() throws Exception {
                // Adatta se il tuo inserisciSecure restituisce Anagrafe invece che String
                return client.saveSecure(null, nome, email);
            }

            @Override protected void done() {
                try {
                    String result = get().toString();
                    insResult.setText(result != null ? result : "");
                    setBusy(false, "Inserimento completato.");
                    doGetAll();
                } catch (Exception ex) {
                    setBusy(false, "Errore inserimento.");
                    showError("Inserimento fallito", ex);
                }
            }
        }.execute();
    }

    private void doGetAll() {
        setBusy(true, "Caricamento elenco...");
        new SwingWorker<List<Anagrafe>, Void>() {
            @Override protected List<Anagrafe> doInBackground() throws Exception {
                return client.getAllSecure();
            }

            @Override protected void done() {
                try {
                    List<Anagrafe> list = get();
                    tableModel.setRows(list);
                    setBusy(false, "Caricati " + (list == null ? 0 : list.size()) + " record.");
                    applySortFromControls();
                } catch (Exception ex) {
                    setBusy(false, "Errore caricamento.");
                    showError("Caricamento lista fallito", ex);
                }
            }
        }.execute();
    }

    private void doGetByEmail() {
        String email = dataEmail.getText().trim();
        if (email.isBlank()) {
            JOptionPane.showMessageDialog(this, "Inserisci un'EMAIL.", "Dati mancanti", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setBusy(true, "Ricerca per email...");
        new SwingWorker<Anagrafe, Void>() {
            @Override protected Anagrafe doInBackground() throws Exception {
                return client.getByEmailSecure(email);
            }

            @Override protected void done() {
                try {
                    Anagrafe a = get();
                    tableModel.setRows(a == null ? List.of() : List.of(a));
                    setBusy(false, a == null ? "Nessun record trovato." : "Trovato 1 record.");
                    applySortFromControls();
                } catch (Exception ex) {
                    setBusy(false, "Errore ricerca.");
                    showError("Ricerca per email fallita", ex);
                }
            }
        }.execute();
    }

    private void doGetById() {
        String s = dataId.getText().trim();
        if (s.isBlank()) {
            JOptionPane.showMessageDialog(this, "Inserisci un ID.", "Dati mancanti", JOptionPane.WARNING_MESSAGE);
            return;
        }

        long id;
        try { id = Long.parseLong(s); }
        catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "ID non valido.", "Errore", JOptionPane.ERROR_MESSAGE);
            return;
        }

        setBusy(true, "Ricerca per id...");
        new SwingWorker<Anagrafe, Void>() {
            @Override protected Anagrafe doInBackground() throws Exception {
                return client.getByIdSecure(id);
            }

            @Override protected void done() {
                try {
                    Anagrafe a = get();
                    tableModel.setRows(a == null ? List.of() : List.of(a));
                    setBusy(false, a == null ? "Nessun record trovato." : "Trovato 1 record.");
                    applySortFromControls();
                } catch (Exception ex) {
                    setBusy(false, "Errore ricerca.");
                    showError("Ricerca per id fallita", ex);
                }
            }
        }.execute();
    }

    private void onDeleteRow(int viewRow) {
        int modelRow = table.convertRowIndexToModel(viewRow);
        Anagrafe a = tableModel.getRow(modelRow);
        if (a == null) return;

        int ok = JOptionPane.showConfirmDialog(
                this,
                "Confermi cancellazione?\nID: " + a.getId() + "\nEMAIL: " + a.getEmail(),
                "Conferma cancellazione",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) return;

        setBusy(true, "Cancellazione in corso...");

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                client.deleteSecure(a.getId());
                return null;
            }

            @Override protected void done() {
                try {
                    get();
                    tableModel.removeRow(modelRow);
                    setBusy(false, "Cancellazione completata.");
                } catch (Exception ex) {
                    setBusy(false, "Errore cancellazione.");
                    showError("Cancellazione fallita", ex);
                }
            }
        }.execute();
    }

    private void onEditRow(int viewRow) {
        int modelRow = table.convertRowIndexToModel(viewRow);
        Anagrafe a = tableModel.getRow(modelRow);
        if (a == null) return;

        EditDialog dlg = new EditDialog(this, a);
        dlg.setVisible(true);
        if (!dlg.isConfirmed()) return;

        String newNome  = dlg.getNome();
        String newEmail = dlg.getEmail();

        setBusy(true, "Aggiornamento in corso...");

        new SwingWorker<Anagrafe, Void>() {
            @Override protected Anagrafe doInBackground() throws Exception {
                return client.saveSecure(a.getId(), newNome, newEmail);

                
            }

            @Override protected void done() {
                try {
                    Anagrafe updated = get();
                    if (updated != null) tableModel.updateRow(modelRow, updated);
                    setBusy(false, "Aggiornamento completato.");
                } catch (Exception ex) {
                    setBusy(false, "Errore aggiornamento.");
                    showError("Aggiornamento fallito", ex);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy, String msg) {
        status.setText(msg);
        btnRegistra.setEnabled(!busy);
        btnAll.setEnabled(!busy);
        btnByEmail.setEnabled(!busy);
        btnById.setEnabled(!busy);
        btnApplySort.setEnabled(!busy);
        table.setEnabled(!busy);
        setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    private void showError(String title, Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) message = ex.toString();
        JTextArea area = new JTextArea(message, 10, 80);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), title, JOptionPane.ERROR_MESSAGE);
    }

    // =========================
    // LOGO LOADING
    // =========================
    private void loadLogoAsync(JLabel logoLabel) {
        new SwingWorker<ImageIcon, Void>() {
            @Override protected ImageIcon doInBackground() throws Exception {
                URL url = new URL("https://www.conoscenzacreativa.it/LOGO.png");
                BufferedImage img = ImageIO.read(url);

                int targetW = 340;
                int w = img.getWidth();
                int h = img.getHeight();
                int targetH = (int) ((double) h * targetW / (double) w);

                Image scaled = img.getScaledInstance(targetW, targetH, Image.SCALE_SMOOTH);
                return new ImageIcon(scaled);
            }

            @Override protected void done() {
                try {
                    ImageIcon icon = get();
                    logoLabel.setText("");
                    logoLabel.setIcon(icon);
                } catch (Exception e) {
                    logoLabel.setText("Logo non disponibile");
                }
            }
        }.execute();
    }

    // =========================
    // INNER CLASSES
    // =========================
    private static final class Collapsible {
        final JPanel container;
        final JPanel header;
        final JLabel title;
        final JLabel arrow;
        final JComponent content;
        boolean expanded;

        Collapsible(JPanel container, JPanel header, JLabel title, JLabel arrow, JComponent content) {
            this.container = container;
            this.header = header;
            this.title = title;
            this.arrow = arrow;
            this.content = content;
        }

        void setExpanded(boolean on) {
            expanded = on;
            content.setVisible(on);
            arrow.setText(on ? "▲" : "▼");
            container.revalidate();
            container.repaint();
        }
    }

    private static final class AnagrafeTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "NOME", "EMAIL", "", ""};
        private final List<Anagrafe> rows = new ArrayList<>();

        void setRows(List<Anagrafe> list) {
            rows.clear();
            if (list != null) rows.addAll(list);
            fireTableDataChanged();
        }

        Anagrafe getRow(int modelRow) {
            if (modelRow < 0 || modelRow >= rows.size()) return null;
            return rows.get(modelRow);
        }

        void removeRow(int modelRow) {
            if (modelRow < 0 || modelRow >= rows.size()) return;
            rows.remove(modelRow);
            fireTableRowsDeleted(modelRow, modelRow);
        }

        void updateRow(int modelRow, Anagrafe updated) {
            if (modelRow < 0 || modelRow >= rows.size()) return;
            rows.set(modelRow, updated);
            fireTableRowsUpdated(modelRow, modelRow);
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Anagrafe a = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> a.getId();
                case 1 -> a.getNome();
                case 2 -> a.getEmail();
                case 3 -> ""; // icon
                case 4 -> ""; // icon
                default -> "";
            };
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 3 || columnIndex == 4;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Long.class;
                default -> String.class;
            };
        }
    }

    // ===== Material-like icon render/editor =====
    private static final class IconRenderer extends JButton implements TableCellRenderer {
        IconRenderer(Icon icon) {
            setIcon(icon);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorderPainted(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    private static final class IconEditor extends AbstractCellEditor implements TableCellEditor, ActionListener {
        private final JButton button = new JButton();
        private final Consumer<Integer> onClick;
        private int currentRow = -1;

        IconEditor(Icon icon, Consumer<Integer> onClick) {
            this.onClick = onClick;
            button.setIcon(icon);
            button.setHorizontalAlignment(SwingConstants.CENTER);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setContentAreaFilled(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.addActionListener(this);
        }

        @Override public Object getCellEditorValue() { return ""; }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            currentRow = row;
            return button;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            fireEditingStopped();
            if (currentRow >= 0) onClick.accept(currentRow);
        }
    }

    // ===== Edit dialog =====
    private static final class EditDialog extends JDialog {
        private boolean confirmed = false;
        private final JTextField nome = new JTextField(26);
        private final JTextField email = new JTextField(26);

        EditDialog(Frame owner, Anagrafe a) {
            super(owner, "Modifica record", true);

            nome.setText(a.getNome());
            email.setText(a.getEmail());

            JPanel p = new JPanel(new GridBagLayout());
            p.setBorder(new EmptyBorder(12, 12, 12, 12));
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(6, 6, 6, 6);
            c.anchor = GridBagConstraints.WEST;

            int r = 0;
            c.gridy = r;

            c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(new JLabel("NOME"), c);

            c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
            p.add(nome, c);

            r++; c.gridy = r;

            c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(new JLabel("EMAIL"), c);

            c.gridx = 1; c.weightx = 1.0; c.fill = GridBagConstraints.HORIZONTAL;
            p.add(email, c);

            JButton ok = new JButton("Salva");
            JButton cancel = new JButton("Annulla");

            ok.addActionListener(e -> {
                if (getNome().isBlank() || getEmail().isBlank()) {
                    JOptionPane.showMessageDialog(this, "NOME e EMAIL sono obbligatori.", "Errore", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                confirmed = true;
                setVisible(false);
            });

            cancel.addActionListener(e -> setVisible(false));

            r++; c.gridy = r;
            c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(ok, c);

            c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(cancel, c);

            setContentPane(p);
            pack();
            setLocationRelativeTo(owner);
        }

        boolean isConfirmed() { return confirmed; }
        String getNome() { return nome.getText().trim(); }
        String getEmail() { return email.getText().trim(); }
    }

    // =========================
    // MATERIAL-LIKE ICONS (vector)
    // =========================
    private static final class MaterialTrashIcon implements Icon {
        private final int size;
        MaterialTrashIcon(int size) { this.size = size; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int s = size;
                float stroke = Math.max(1.6f, s / 10f);
                g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // color: material-ish dark gray
                g2.setColor(new Color(60, 60, 60));

                // normalize to a 24x24 grid
                double scale = s / 24.0;
                g2.translate(x, y);
                g2.scale(scale, scale);

                // Lid
                g2.draw(new RoundRectangle2D.Double(7, 6, 10, 2.5, 2, 2));
                // Handle
                g2.draw(new RoundRectangle2D.Double(10, 4.5, 4, 2, 2, 2));

                // Bin body
                RoundRectangle2D body = new RoundRectangle2D.Double(8, 9, 8, 11, 2.5, 2.5);
                g2.draw(body);

                // Inner lines
                g2.draw(new Line2D.Double(10.5, 11, 10.5, 18));
                g2.draw(new Line2D.Double(12, 11, 12, 18));
                g2.draw(new Line2D.Double(13.5, 11, 13.5, 18));

            } finally {
                g2.dispose();
            }
        }
    }

    private static final class MaterialPencilIcon implements Icon {
        private final int size;
        private final Color color;

        MaterialPencilIcon(int size) {
            this(size, new Color(35, 35, 35));
        }

        MaterialPencilIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        @Override public int getIconWidth()  { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // scala su griglia 24x24
                double s = size / 24.0;
                g2.translate(x, y);
                g2.scale(s, s);

                // stroke proporzionato
                float stroke = (float) (2.0);
                g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(color);

                // Matita diagonale: da bottom-left a top-right
                // Corpo (outline) = "capsule" inclinata
                // Costruiamo in coordinate locali con un'AffineTransform

                AffineTransform old = g2.getTransform();

                // Centro e rotazione circa 45°
                g2.translate(12, 12);
                g2.rotate(Math.toRadians(-35)); // inclinazione simile all'immagine
                g2.translate(-12, -12);

                // Corpo principale (capsule lunga)
                // rettangolo arrotondato: x=6, y=9, w=14, h=6
                RoundRectangle2D body = new RoundRectangle2D.Double(6, 9, 14, 6, 6, 6);
                g2.draw(body);

                // Punta: triangolo a sinistra
                Path2D tip = new Path2D.Double();
                tip.moveTo(6, 12);     // attacco al corpo
                tip.lineTo(3.2, 13.6); // basso
                tip.lineTo(4.5, 12);   // vertice
                tip.lineTo(3.2, 10.4); // alto
                tip.closePath();
                g2.draw(tip);

                // Linea interna della punta (separazione legno/grafite)
                g2.draw(new Line2D.Double(5.2, 11.1, 4.1, 12));
                g2.draw(new Line2D.Double(5.2, 12.9, 4.1, 12));

                // Gomma (in cima a destra): piccolo arrotondato
                RoundRectangle2D eraser = new RoundRectangle2D.Double(19.2, 9.6, 3.2, 4.8, 2.4, 2.4);
                g2.draw(eraser);

                // Ghiera metallica: una fascia prima della gomma + 2 righe
                // fascia
                g2.draw(new Line2D.Double(17.6, 9.4, 17.6, 14.6));
                // due linee orizzontali sulla fascia (come in figura)
                g2.draw(new Line2D.Double(18.3, 10.6, 20.7, 10.6));
                g2.draw(new Line2D.Double(18.3, 13.4, 20.7, 13.4));

                // Ripristina trasformazione
                g2.setTransform(old);

            } finally {
                g2.dispose();
            }
        }
    }

    // =========================
    // MAIN (esempio)
    // =========================
    public static void main(String[] args) {
    	AnagClient client = ClientBuilder.getInstance();

        SwingUtilities.invokeLater(() -> {
            AnagrafeApp ui = new AnagrafeApp(client);
            ui.setVisible(true);
        });
    }
}