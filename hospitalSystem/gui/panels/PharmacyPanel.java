package gui.panels;

import design.item.prescriptions.Medication;
import design.item.prescriptions.Prescription;
import design.item.prescriptions.PrescriptionItem;
import design.person.Role;
import event.EventType;
import facade.HospitalFacade;
import gui.FormPanel;
import gui.UiUtils;
import services.PharmacyService.DispenseRequest;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Pharmacist: inventory (add medication, add stock) and pending prescriptions (dispense, partly dispense, reject).
// The administrator can look but not change.
public class PharmacyPanel extends BasePanel {
    // inventory
    private JTextField search;
    private DefaultTableModel stockModel;
    private JTable stockTable;
    private JButton addMedication, addStock;
    private final List<Medication> medications = new ArrayList<>();
    // prescriptions
    private DefaultTableModel rxModel, itemModel;
    private JTable rxTable, itemTable;
    private JButton dispenseItem, dispenseAll, reject;
    private final List<Prescription> prescriptions = new ArrayList<>();
    private final List<PrescriptionItem> items = new ArrayList<>();

    public PharmacyPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        boolean pharmacist = facade.can(Role.PHARMACIST);
        search = UiUtils.textField(22);
        stockModel = UiUtils.model("Medication", "Form", "Stock", "Reorder level", "Unit price", "Status");
        stockTable = UiUtils.table(stockModel, "No medication found.");
        addMedication = UiUtils.primary("+ New Medication");
        addStock = UiUtils.secondary("+ Add Stock");
        addMedication.setVisible(pharmacist);
        addStock.setVisible(pharmacist);
        addStock.setEnabled(false);

        rxModel = UiUtils.model("Prescription", "Patient", "Date", "Items to fill");
        itemModel = UiUtils.model("Medication", "Dosage", "Frequency", "Duration", "Requested", "Dispensed", "In stock", "Status");
        rxTable = UiUtils.table(rxModel, "No pending prescriptions.");
        itemTable = UiUtils.table(itemModel, "Select a prescription to see its medication.");
        dispenseItem = UiUtils.primary("Dispense selected...");
        dispenseAll = UiUtils.positive("Dispense all available");
        reject = UiUtils.danger("Reject selected...");
        for (JButton b : new JButton[]{dispenseItem, dispenseAll, reject}) { b.setVisible(pharmacist); b.setEnabled(false); }
    }

    @Override protected void setupLayout() {
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(UiUtils.muted("Search medication")); searchBox.add(search);
        UiUtils.Card bar = new UiUtils.Card(new BorderLayout(12, 0));
        bar.add(UiUtils.heading("Pharmacy & Inventory"), BorderLayout.WEST);
        bar.add(searchBox, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(addStock); buttons.add(addMedication);
        bar.add(buttons, BorderLayout.EAST);
        JPanel inventory = new JPanel(new BorderLayout(0, 10));
        inventory.setOpaque(false);
        inventory.add(bar, BorderLayout.NORTH);
        inventory.add(tableCard(stockTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableCard(rxTable), tableCard(itemTable));
        split.setResizeWeight(0.4);
        split.setBorder(null);
        split.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(reject); actions.add(dispenseItem); actions.add(dispenseAll);
        JPanel prescriptionsTab = new JPanel(new BorderLayout(0, 10));
        prescriptionsTab.setOpaque(false);
        prescriptionsTab.add(split, BorderLayout.CENTER);
        prescriptionsTab.add(actions, BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Prescriptions", prescriptionsTab);
        tabs.addTab("Inventory", inventory);
        add(tabs, BorderLayout.CENTER);
    }

    @Override protected void registerListeners() {
        search.getDocument().addDocumentListener(UiUtils.onChange(this::refresh));
        stockTable.getSelectionModel().addListSelectionListener(e -> addStock.setEnabled(selectedMedication() != null));
        rxTable.getSelectionModel().addListSelectionListener(e -> { fillItems(); updateButtons(); });
        itemTable.getSelectionModel().addListSelectionListener(e -> updateButtons());
        addMedication.addActionListener(e -> medicationForm());
        addStock.addActionListener(e -> stockForm());
        dispenseItem.addActionListener(e -> dispenseSelected());
        dispenseAll.addActionListener(e -> dispenseAllAvailable());
        reject.addActionListener(e -> rejectSelected());
    }

    @Override protected Set<EventType> refreshOn() { return EnumSet.of(EventType.PHARMACY, EventType.CONSULTATIONS); }

    @Override protected void loadData() {
        medications.clear();
        medications.addAll(facade.searchMedication(search.getText()));
        stockModel.setRowCount(0);
        for (Medication m : medications) {
            String status = m.getStockQuantity() == 0 ? "Out of stock" : m.isLowStock() ? "Low stock" : "In stock";
            stockModel.addRow(new Object[]{m.getName() + " " + nullToEmpty(m.getStrength()), nullToEmpty(m.getForm()),
                    m.getStockQuantity(), m.getReorderLevel(), UiUtils.money(m.getUnitPrice()), status});
        }
        if (facade.can(Role.PHARMACIST)) loadPrescriptions();
        else { rxModel.setRowCount(0); itemModel.setRowCount(0); }
    }

    private void loadPrescriptions() {
        int keep = selectedPrescription() == null ? -1 : selectedPrescription().getId();
        prescriptions.clear();
        prescriptions.addAll(facade.getPendingPrescriptions());
        rxModel.setRowCount(0);
        for (Prescription p : prescriptions) {
            long open = p.getItems().stream().filter(PrescriptionItem::isPending).count();
            rxModel.addRow(new Object[]{"RX-" + p.getId(), facade.patientName(p.getPatientId()), UiUtils.date(p.getDate()), open});
        }
        for (int i = 0; i < prescriptions.size(); i++) {      // keep the same prescription selected after a reload
            if (prescriptions.get(i).getId() == keep) rxTable.setRowSelectionInterval(i, i);
        }
        fillItems();
        updateButtons();
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }

    private Medication selectedMedication() {
        int i = UiUtils.selectedRow(stockTable);
        return (i < 0 || i >= medications.size()) ? null : medications.get(i);
    }
    private Prescription selectedPrescription() {
        int i = UiUtils.selectedRow(rxTable);
        return (i < 0 || i >= prescriptions.size()) ? null : prescriptions.get(i);
    }
    private PrescriptionItem selectedItem() {
        int i = UiUtils.selectedRow(itemTable);
        return (i < 0 || i >= items.size()) ? null : items.get(i);
    }

    private void fillItems() {
        items.clear();
        itemModel.setRowCount(0);
        Prescription p = selectedPrescription();
        if (p == null) return;
        items.addAll(p.getItems());
        for (PrescriptionItem it : items) {
            Medication m = facade.getMedication(it.getMedicationId());
            itemModel.addRow(new Object[]{m == null ? "Unknown" : m.getName(), it.getDosage(), it.getFrequency(), it.getDuration(),
                    it.getQuantity(), it.getDispensedQuantity(), m == null ? 0 : m.getStockQuantity(),
                    UiUtils.pretty(it.getStatus())});
        }
    }

    private void updateButtons() {
        PrescriptionItem it = selectedItem();
        boolean open = it != null && it.isPending();
        dispenseItem.setEnabled(open);
        reject.setEnabled(open);
        dispenseAll.setEnabled(selectedPrescription() != null);
    }

    // ---------- dispensing ----------
    private void dispenseSelected() {
        Prescription p = selectedPrescription();
        PrescriptionItem it = selectedItem();
        if (p == null || it == null) return;
        Medication m = facade.getMedication(it.getMedicationId());
        int stock = (m == null) ? 0 : m.getStockQuantity();
        if (stock == 0) { UiUtils.error(this, "This medication is out of stock. You can reject it or wait for new stock."); return; }

        FormPanel form = new FormPanel();
        form.add("Medication", UiUtils.label(m.getName() + " (in stock: " + stock + ")", gui.Theme.BODY, gui.Theme.TEXT));
        JSpinner qty = form.add("Quantity to dispense (remaining " + it.getRemainingQuantity() + ")",
                new JSpinner(new SpinnerNumberModel(Math.min(stock, it.getRemainingQuantity()), 1, it.getRemainingQuantity(), 1)));
        boolean done = FormPanel.show(this, "Dispense", "Dispense", form, () -> {
            int q = (Integer) qty.getValue();
            if (q > stock) return "Only " + stock + " in stock";    // ordinary validation before asking the system
            facade.dispense(p.getId(), List.of(new DispenseRequest(it.getId(), q)));
            return null;
        });
        if (done) UiUtils.success(this, "Medication dispensed and invoice created");
    }

    // dispenses as much as the stock allows for every open item (partial fulfilment)
    private void dispenseAllAvailable() {
        Prescription p = selectedPrescription();
        if (p == null) return;
        List<DispenseRequest> requests = new ArrayList<>();
        for (PrescriptionItem it : p.getItems()) {
            if (!it.isPending()) continue;
            Medication m = facade.getMedication(it.getMedicationId());
            int qty = (m == null) ? 0 : Math.min(m.getStockQuantity(), it.getRemainingQuantity());
            if (qty > 0) requests.add(new DispenseRequest(it.getId(), qty));
        }
        if (requests.isEmpty()) { UiUtils.error(this, "Nothing can be dispensed: all open items are out of stock"); return; }
        if (UiUtils.confirm(this, "Dispense " + requests.size() + " item(s) now? Items without enough stock are dispensed partly.")) {
            attempt(() -> facade.dispense(p.getId(), requests), "Medication dispensed and invoice created");
        }
    }

    private void rejectSelected() {
        Prescription p = selectedPrescription();
        PrescriptionItem it = selectedItem();
        if (p == null || it == null) return;
        FormPanel form = new FormPanel();
        JTextField reason = form.add("Reason", UiUtils.textField(24));
        boolean done = FormPanel.show(this, "Reject medication", "Reject", form, () -> {
            if (UiUtils.blank(reason.getText())) return "Write the reason for rejecting";
            facade.rejectItem(p.getId(), it.getId(), reason.getText());
            return null;
        });
        if (done) UiUtils.success(this, "Item rejected");
    }

    // ---------- inventory ----------
    private void medicationForm() {
        FormPanel form = new FormPanel();
        JTextField name = form.add("Name", UiUtils.textField(20));
        JTextField strength = form.add("Strength (e.g. 500mg)", UiUtils.textField(20));
        JTextField medForm = form.add("Form (tablet, syrup...)", UiUtils.textField(20));
        JTextField price = form.add("Unit price (EGP)", UiUtils.textField(20));
        JTextField stock = form.add("Starting stock", UiUtils.textField(20));
        JTextField reorder = form.add("Reorder level", UiUtils.textField(20));
        boolean done = FormPanel.show(this, "New medication", "Add", form, () -> {
            Double pr = UiUtils.parseDouble(price.getText());
            Integer st = UiUtils.parseInt(stock.getText()), re = UiUtils.parseInt(reorder.getText());
            if (pr == null || st == null || re == null) return "Price, stock and reorder level must be numbers";
            facade.addMedication(name.getText(), strength.getText(), medForm.getText(), pr, st, re);
            return null;
        });
        if (done) UiUtils.success(this, "Medication added");
    }

    private void stockForm() {
        Medication m = selectedMedication();
        if (m == null) return;
        FormPanel form = new FormPanel();
        JTextField qty = form.add("Quantity to add to " + m.getName(), UiUtils.textField(12));
        boolean done = FormPanel.show(this, "Add stock", "Add", form, () -> {
            Integer q = UiUtils.parseInt(qty.getText());
            if (q == null || q <= 0) return "Enter a positive whole number";
            facade.restock(m.getId(), q);
            return null;
        });
        if (done) UiUtils.success(this, "Stock updated");
    }
}