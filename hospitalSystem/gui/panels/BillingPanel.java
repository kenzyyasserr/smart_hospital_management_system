package gui.panels;

import design.item.billing.Invoice;
import design.item.billing.InvoiceItem;
import design.item.billing.Payment;
import design.item.consultations.Consultation;
import design.person.Role;
import event.EventType;
import facade.HospitalFacade;
import gui.FormPanel;
import gui.Theme;
import gui.UiUtils;
import gui.UiUtils.Item;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Accountant: unpaid invoices or one patient's invoices, the selected invoice in detail
// (items, totals, payment history), new invoices and payments. The administrator only views.
@SuppressWarnings("unchecked")
public class BillingPanel extends BasePanel {
    private JTextField patientId;
    private JButton searchPatient, showUnpaid, newInvoice, pay;
    private DefaultTableModel invoiceModel, itemModel, paymentModel;
    private JTable invoiceTable, itemTable, paymentTable;
    private JLabel invoiceTitle, status, subtotal, discount, total, paid, remaining;
    private final List<Invoice> invoices = new ArrayList<>();
    private Integer patientFilter;                              // null = show the unpaid invoices

    public BillingPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        patientId = UiUtils.textField(8);
        searchPatient = UiUtils.secondary("Patient's invoices");
        showUnpaid = UiUtils.secondary("Unpaid invoices");
        newInvoice = UiUtils.primary("+ New Invoice");
        pay = UiUtils.positive("Process Payment");
        boolean accountant = facade.can(Role.ACCOUNTANT);
        newInvoice.setVisible(accountant);
        pay.setVisible(accountant);
        pay.setEnabled(false);

        invoiceModel = UiUtils.model("Invoice", "Patient", "Type", "Date", "Total", "Balance", "Status");
        itemModel = UiUtils.model("Description", "Qty", "Unit price", "Amount");
        paymentModel = UiUtils.model("Date", "Amount", "Method");
        invoiceTable = UiUtils.table(invoiceModel, "No invoices to show.");
        itemTable = UiUtils.table(itemModel, "Select an invoice.");
        paymentTable = UiUtils.table(paymentModel, "No payments yet.");

        invoiceTitle = UiUtils.label("No invoice selected", Theme.HEADING, Theme.TEXT);
        status = UiUtils.label(" ", Theme.BOLD, Theme.TEXT);
        subtotal = UiUtils.label("-", Theme.BODY, Theme.TEXT);
        discount = UiUtils.label("-", Theme.BODY, Theme.TEXT);
        total = UiUtils.label("-", Theme.BOLD, Theme.TEXT);
        paid = UiUtils.label("-", Theme.BOLD, Theme.GREEN);
        remaining = UiUtils.label("-", Theme.BOLD, Theme.RED);
    }

    @Override protected void setupLayout() {
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(UiUtils.muted("Patient ID")); searchBox.add(patientId);
        searchBox.add(searchPatient); searchBox.add(showUnpaid);
        UiUtils.Card bar = new UiUtils.Card(new BorderLayout(12, 0));
        bar.add(UiUtils.heading("Invoices"), BorderLayout.WEST);
        bar.add(searchBox, BorderLayout.CENTER);
        bar.add(newInvoice, BorderLayout.EAST);

        // right side: the selected invoice
        UiUtils.Card details = new UiUtils.Card(new BorderLayout(0, 10));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(invoiceTitle, BorderLayout.WEST);
        head.add(status, BorderLayout.EAST);
        details.add(head, BorderLayout.NORTH);

        JPanel summary = new JPanel(new GridLayout(5, 2, 8, 6));
        summary.setOpaque(false);
        summary.add(UiUtils.muted("Subtotal")); summary.add(subtotal);
        summary.add(UiUtils.muted("Discount")); summary.add(discount);
        summary.add(UiUtils.muted("Total")); summary.add(total);
        summary.add(UiUtils.muted("Paid")); summary.add(paid);
        summary.add(UiUtils.muted("Remaining")); summary.add(remaining);
        JPanel lower = new JPanel(new BorderLayout(0, 8));
        lower.setOpaque(false);
        lower.add(summary, BorderLayout.NORTH);
        JPanel history = new JPanel(new BorderLayout(0, 4));
        history.setOpaque(false);
        history.add(UiUtils.heading("Payment history"), BorderLayout.NORTH);
        history.add(UiUtils.scroll(paymentTable), BorderLayout.CENTER);
        lower.add(history, BorderLayout.CENTER);
        lower.add(pay, BorderLayout.SOUTH);

        JSplitPane right = new JSplitPane(JSplitPane.VERTICAL_SPLIT, UiUtils.scroll(itemTable), lower);
        right.setResizeWeight(0.35);
        right.setBorder(null);
        right.setOpaque(false);
        details.add(right, BorderLayout.CENTER);
        details.setPreferredSize(new Dimension(470, 0));

        add(bar, BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);
        center.add(tableCard(invoiceTable), BorderLayout.CENTER);
        center.add(details, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);
    }

    @Override protected void registerListeners() {
        invoiceTable.getSelectionModel().addListSelectionListener(e -> showSelected());
        showUnpaid.addActionListener(e -> { patientFilter = null; refresh(); });
        searchPatient.addActionListener(e -> {
            Integer id = UiUtils.parseInt(patientId.getText());
            if (id == null || id <= 0) { UiUtils.error(this, "Enter the patient ID as a number (for example 3)"); return; }
            patientFilter = id;
            refresh();
        });
        newInvoice.addActionListener(e -> invoiceForm());
        pay.addActionListener(e -> paymentForm());
    }

    @Override protected Set<EventType> refreshOn() {
        return EnumSet.of(EventType.BILLING, EventType.PHARMACY, EventType.CONSULTATIONS);
    }

    @Override protected void loadData() {
        int keep = selected() == null ? -1 : selected().getId();
        invoices.clear();
        invoices.addAll(patientFilter == null ? facade.getUnpaidInvoices() : facade.getInvoicesByPatient(patientFilter));
        invoiceModel.setRowCount(0);
        for (Invoice i : invoices) {
            invoiceModel.addRow(new Object[]{UiUtils.invoiceCode(i), facade.patientName(i.getPatientId()), UiUtils.pretty(i.getType()),
                    UiUtils.date(i.getDate()), UiUtils.money(i.getTotal()), UiUtils.money(i.getBalance()), UiUtils.pretty(i.getStatus())});
        }
        for (int i = 0; i < invoices.size(); i++) {
            if (invoices.get(i).getId() == keep) invoiceTable.setRowSelectionInterval(i, i);
        }
        showSelected();
    }

    private Invoice selected() {
        int i = UiUtils.selectedRow(invoiceTable);
        return (i < 0 || i >= invoices.size()) ? null : invoices.get(i);
    }

    private void showSelected() {
        Invoice inv = selected();
        itemModel.setRowCount(0);
        paymentModel.setRowCount(0);
        if (inv == null) {
            invoiceTitle.setText("No invoice selected");
            status.setText(" ");
            for (JLabel l : new JLabel[]{subtotal, discount, total, paid, remaining}) l.setText("-");
            pay.setEnabled(false);
            return;
        }
        invoiceTitle.setText(UiUtils.invoiceCode(inv) + "  -  " + facade.patientName(inv.getPatientId()));
        status.setText(UiUtils.pretty(inv.getStatus()));
        status.setForeground(UiUtils.statusColor(inv.getStatus().name()));
        for (InvoiceItem it : inv.getItems()) {
            itemModel.addRow(new Object[]{it.getDescription(), it.getQuantity(), UiUtils.money(it.getUnitPrice()), UiUtils.money(it.getSubtotal())});
        }
        subtotal.setText(UiUtils.money(inv.getSubtotal()));
        discount.setText(inv.getDiscountPercent() + " %");
        total.setText(UiUtils.money(inv.getTotal()));
        paid.setText(UiUtils.money(inv.getAmountPaid()));
        remaining.setText(UiUtils.money(inv.getBalance()));
        for (Payment p : facade.getPaymentHistory(inv.getId())) {
            paymentModel.addRow(new Object[]{UiUtils.date(p.getDate()), UiUtils.money(p.getAmount()), p.getMethod()});
        }
        pay.setEnabled(!inv.isPaid());
    }

    private void paymentForm() {
        Invoice inv = selected();
        if (inv == null) return;
        double balance = facade.getBalance(inv.getId());
        FormPanel form = new FormPanel();
        form.add("Remaining balance", UiUtils.label(UiUtils.money(balance), Theme.BOLD, Theme.RED));
        JTextField amount = form.add("Amount (EGP)", UiUtils.textField(14));
        JComboBox<String> method = form.add("Method", new JComboBox<>(new String[]{"Cash", "Card", "Bank transfer"}));
        boolean done = FormPanel.show(this, "Payment for " + UiUtils.invoiceCode(inv), "Pay", form, () -> {
            Double a = UiUtils.parseDouble(amount.getText());
            if (a == null) return "The amount must be a number";
            if (a <= 0) return "The amount must be greater than zero";
            if (a > balance + 0.001) return "The amount is more than the remaining balance (" + UiUtils.money(balance) + ")";
            facade.recordPayment(inv.getId(), a, (String) method.getSelectedItem());
            return null;
        });
        if (done) UiUtils.success(this, "Payment recorded");
    }

    // a new invoice for one finished consultation: the consultation fee, or an extra service
    private void invoiceForm() {
        FormPanel form = new FormPanel();
        JTextField patient = form.add("Patient ID", UiUtils.textField(12));
        JButton load = UiUtils.secondary("Load consultations");
        form.add("", load);
        JComboBox<Item<Integer>> consultation = form.add("Consultation", new JComboBox<>());
        JComboBox<String> kind = form.add("Invoice for", new JComboBox<>(new String[]{"Consultation fee", "Additional service"}));
        JTextField discount = form.add("Discount % (consultation fee)", UiUtils.textField(12));
        JTextField description = form.add("Service description", UiUtils.textField(12));
        JTextField qty = form.add("Quantity", UiUtils.textField(12));
        JTextField price = form.add("Unit price (EGP)", UiUtils.textField(12));
        discount.setText("0"); qty.setText("1");

        load.addActionListener(e -> {
            consultation.removeAllItems();
            Integer id = UiUtils.parseInt(patient.getText());
            if (id == null) { UiUtils.error(this, "Enter the patient ID as a number"); return; }
            try {
                for (Consultation c : facade.getPatientConsultations(id)) {
                    consultation.addItem(new Item<>(c.getId(), UiUtils.date(c.getDateTime().toLocalDate()) + " - " + c.getDiagnosis()));
                }
            } catch (RuntimeException ex) {
                UiUtils.error(this, UiUtils.messageOf(ex));
                return;
            }
            if (consultation.getItemCount() == 0) UiUtils.info(this, "This patient has no finished consultations.");
            else UiUtils.info(this, "Patient: " + facade.patientName(id));
        });

        boolean done = FormPanel.show(this, "New invoice", "Create", form, () -> {
            Item<Integer> c = (Item<Integer>) consultation.getSelectedItem();
            if (c == null) return "Load the patient's consultations and choose one";
            if ("Consultation fee".equals(kind.getSelectedItem())) {
                Double d = UiUtils.parseDouble(discount.getText());
                if (d == null) return "The discount must be a number";
                facade.createConsultationInvoice(c.value(), d);
            } else {
                Integer q = UiUtils.parseInt(qty.getText());
                Double p = UiUtils.parseDouble(price.getText());
                if (UiUtils.blank(description.getText())) return "Write the service description";
                if (q == null || q <= 0) return "The quantity must be a positive whole number";
                if (p == null || p < 0) return "The price must be a number";
                facade.createServiceInvoice(c.value(), description.getText().trim(), q, p);
            }
            return null;
        });
        if (done) UiUtils.success(this, "Invoice created");
    }
}