package gui.panels;

import design.item.billing.Invoice;
import design.item.prescriptions.Medication;
import design.person.Role;
import event.EventType;
import facade.HospitalFacade;
import gui.StatCard;
import gui.Theme;
import gui.UiUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Revenue between two dates, the total still owed, the unpaid invoices and (administrator) the low-stock medication.
public class ReportsPanel extends BasePanel {
    private JTextField from, to;
    private JButton apply;
    private StatCard revenue, outstanding, unpaidCount;
    private DefaultTableModel unpaidModel, stockModel;
    private JTable unpaidTable, stockTable;

    public ReportsPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        from = UiUtils.textField(10);
        to = UiUtils.textField(10);
        from.setText(LocalDate.now().withDayOfMonth(1).toString());
        to.setText(LocalDate.now().toString());
        apply = UiUtils.primary("Show report");
        revenue = new StatCard("Revenue in period", Theme.PURPLE);
        outstanding = new StatCard("Total outstanding", Theme.RED);
        unpaidCount = new StatCard("Unpaid invoices", Theme.ORANGE);
        unpaidModel = UiUtils.model("Invoice", "Patient", "Date", "Total", "Balance", "Status");
        stockModel = UiUtils.model("Medication", "Stock", "Reorder level");
        unpaidTable = UiUtils.table(unpaidModel, "No unpaid invoices. Everything is settled.");
        stockTable = UiUtils.table(stockModel, "All medication is well stocked.");
    }

    @Override protected void setupLayout() {
        JPanel range = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        range.setOpaque(false);
        range.add(UiUtils.muted("From (yyyy-MM-dd)")); range.add(from);
        range.add(UiUtils.muted("To")); range.add(to);
        range.add(apply);
        UiUtils.Card bar = new UiUtils.Card(new BorderLayout(12, 0));
        bar.add(UiUtils.heading("Reports"), BorderLayout.WEST);
        bar.add(range, BorderLayout.CENTER);

        JPanel cards = new JPanel(new GridLayout(1, 3, 12, 0));
        cards.setOpaque(false);
        cards.add(revenue); cards.add(outstanding); cards.add(unpaidCount);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(bar, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        boolean showStock = facade.can(Role.ADMINISTRATOR);
        JPanel center = new JPanel(new GridLayout(1, showStock ? 2 : 1, 12, 0));
        center.setOpaque(false);
        center.add(section("Unpaid invoices", UiUtils.scroll(unpaidTable)));
        if (showStock) center.add(section("Low-stock medication", UiUtils.scroll(stockTable)));
        add(center, BorderLayout.CENTER);
    }

    private static JPanel section(String title, JComponent body) {
        UiUtils.Card card = new UiUtils.Card(new BorderLayout(0, 8));
        card.add(UiUtils.heading(title), BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    @Override protected void registerListeners() { apply.addActionListener(e -> refresh()); }

    @Override protected Set<EventType> refreshOn() { return EnumSet.of(EventType.BILLING, EventType.PHARMACY); }

    @Override protected void loadData() {
        LocalDate a = UiUtils.parseDate(from.getText()), b = UiUtils.parseDate(to.getText());
        if (a == null || b == null) {
            UiUtils.error(this, "Write both dates like 2026-12-01");
        } else if (a.isAfter(b)) {
            UiUtils.error(this, "The start date must be before the end date");
        } else {
            revenue.setValue(UiUtils.money(facade.getRevenue(a, b)));
            revenue.setNote(UiUtils.date(a) + " - " + UiUtils.date(b));
        }
        outstanding.setValue(UiUtils.money(facade.getTotalOutstanding()));

        List<Invoice> unpaid = facade.getUnpaidInvoices();
        unpaidCount.setValue(String.valueOf(unpaid.size()));
        unpaidModel.setRowCount(0);
        for (Invoice i : unpaid) {
            unpaidModel.addRow(new Object[]{UiUtils.invoiceCode(i), facade.patientName(i.getPatientId()), UiUtils.date(i.getDate()),
                    UiUtils.money(i.getTotal()), UiUtils.money(i.getBalance()), UiUtils.pretty(i.getStatus())});
        }
        stockModel.setRowCount(0);
        if (facade.can(Role.ADMINISTRATOR)) {
            for (Medication m : facade.getLowStockMedications()) {
                stockModel.addRow(new Object[]{m.getName(), m.getStockQuantity(), m.getReorderLevel()});
            }
        }
    }
}