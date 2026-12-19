package test;
import design.item.billing.Invoice;
import design.item.prescriptions.Medication;
import design.item.prescriptions.Prescription;
import design.item.prescriptions.PrescriptionItem;
import design.item.prescriptions.PrescriptionItemStatus;
import design.item.consultations.Consultation;
import design.person.Doctor;
import design.person.Patient;
import exception.HospitalException;
import exception.ValidationException;
import facade.PrescriptionLine;
import services.PharmacyService.DispenseRequest;
import java.util.ArrayList;
import java.util.List;

// prescriptions, dispensing and inventory
public class PharmacyTest {
    static PrescriptionLine line(int medicationId, int quantity) {
        PrescriptionLine l = new PrescriptionLine();
        l.medicationId = medicationId; l.dosage = "1 tablet"; l.frequency = "twice a day";
        l.duration = "5 days"; l.instructions = "after food"; l.quantity = quantity;
        return l;
    }

    static Prescription pendingFor(Patient patient, Doctor doctor, int medId, int qty) {
        List<PrescriptionLine> lines = new ArrayList<>();
        lines.add(line(medId, qty));
        Consultation c = TestFixture.finishedConsultation(patient, doctor, lines);
        for (Prescription p : TestFixture.pharmacist.getPendingPrescriptions()) {
            if (p.getConsultationId() == c.getId()) return p;
        }
        return null;
    }

    public static void main(String[] args) {
        Check.title("Inventory");
        Medication med = TestFixture.pharmacist.addMedication("TestMed " + TestFixture.next(), "500mg", "tablet", 10.0, 20, 5);
        Check.that("medication added with stock", med.getStockQuantity() == 20);
        TestFixture.pharmacist.restock(med.getId(), 5);
        Check.that("restock adds to the stock", med.getStockQuantity() == 25);
        Check.throwsError("restock of 0 is refused", ValidationException.class, () -> TestFixture.pharmacist.restock(med.getId(), 0));
        Check.throwsError("negative restock is refused", ValidationException.class, () -> TestFixture.pharmacist.restock(med.getId(), -3));
        Check.throwsError("restock of unknown medication is refused", HospitalException.class, () -> TestFixture.pharmacist.restock(99999, 5));
        Check.throwsError("negative price is refused", ValidationException.class, () ->
                TestFixture.pharmacist.addMedication("Bad", "1mg", "pill", -1, 5, 1));
        Check.throwsError("blank name is refused", ValidationException.class, () ->
                TestFixture.pharmacist.addMedication(" ", "1mg", "pill", 1, 5, 1));
        Medication low = TestFixture.pharmacist.addMedication("LowMed " + TestFixture.next(), "1mg", "pill", 1, 5, 5);
        Check.that("stock equal to the reorder level counts as low (boundary)", low.isLowStock());
        Check.that("low stock list contains it", TestFixture.pharmacist.getLowStockMedications().contains(low));
        Check.that("search finds the medication", !TestFixture.pharmacist.searchMedication("testmed").isEmpty());

        Check.title("Prescriptions");
        Doctor doctor = TestFixture.newDoctor();
        Patient patient = TestFixture.newPatient();
        Prescription rx = pendingFor(patient, doctor, med.getId(), 10);
        Check.that("the prescription shows up as pending", rx != null);
        PrescriptionItem item = rx.getItems().get(0);
        Check.that("the medication is available", TestFixture.pharmacist.isAvailable(item));

        Check.throwsError("prescribing an unknown medication is refused", ValidationException.class, () ->
                TestFixture.finishedConsultation(TestFixture.newPatient(), TestFixture.newDoctor(), List.of(line(99999, 1))));
        Check.throwsError("prescribing quantity 0 is refused", ValidationException.class, () ->
                TestFixture.finishedConsultation(TestFixture.newPatient(), TestFixture.newDoctor(), List.of(line(med.getId(), 0))));

        Check.title("Dispensing");
        Check.throwsError("dispensing more than prescribed is refused", ValidationException.class, () ->
                TestFixture.pharmacist.dispense(rx.getId(), List.of(new DispenseRequest(item.getId(), 11))));
        Check.throwsError("dispensing 0 is refused", ValidationException.class, () ->
                TestFixture.pharmacist.dispense(rx.getId(), List.of(new DispenseRequest(item.getId(), 0))));
        Check.throwsError("empty dispense list is refused", ValidationException.class, () ->
                TestFixture.pharmacist.dispense(rx.getId(), new ArrayList<>()));
        Check.that("nothing changed after the refused attempts", med.getStockQuantity() == 25 && item.getDispensedQuantity() == 0);

        Invoice partial = TestFixture.pharmacist.dispense(rx.getId(), List.of(new DispenseRequest(item.getId(), 4)));
        Check.that("partial dispense takes 4 from the stock", med.getStockQuantity() == 21);
        Check.that("the item is still pending with 6 left", item.isPending() && item.getRemainingQuantity() == 6);
        Check.that("a pharmacy invoice of 4 x 10 was created", Math.abs(partial.getTotal() - 40.0) < 0.001);
        TestFixture.pharmacist.dispense(rx.getId(), List.of(new DispenseRequest(item.getId(), 6)));
        Check.that("dispensing the rest closes the item", !item.isPending());
        Check.throwsError("dispensing a closed item is refused", HospitalException.class, () ->
                TestFixture.pharmacist.dispense(rx.getId(), List.of(new DispenseRequest(item.getId(), 1))));

        Check.title("Not enough stock");
        Medication scarce = TestFixture.pharmacist.addMedication("Scarce " + TestFixture.next(), "1mg", "pill", 5, 3, 1);
        Prescription rx2 = pendingFor(TestFixture.newPatient(), TestFixture.newDoctor(), scarce.getId(), 8);
        PrescriptionItem item2 = rx2.getItems().get(0);
        Check.that("availability check says no", !TestFixture.pharmacist.isAvailable(item2));
        Check.throwsError("dispensing more than the stock is refused", HospitalException.class, () ->
                TestFixture.pharmacist.dispense(rx2.getId(), List.of(new DispenseRequest(item2.getId(), 8))));
        Check.that("stock is unchanged after the refusal", scarce.getStockQuantity() == 3);
        TestFixture.pharmacist.dispense(rx2.getId(), List.of(new DispenseRequest(item2.getId(), 3)));
        Check.that("partial fulfilment up to the stock works", scarce.getStockQuantity() == 0 && item2.getRemainingQuantity() == 5);
        Check.throwsError("an out-of-stock medication cannot be dispensed", HospitalException.class, () ->
                TestFixture.pharmacist.dispense(rx2.getId(), List.of(new DispenseRequest(item2.getId(), 1))));

        Check.title("Rejecting");
        Prescription rx3 = pendingFor(TestFixture.newPatient(), TestFixture.newDoctor(), med.getId(), 2);
        PrescriptionItem item3 = rx3.getItems().get(0);
        Check.throwsError("rejecting without a reason is refused", ValidationException.class, () ->
                TestFixture.pharmacist.rejectItem(rx3.getId(), item3.getId(), " "));
        TestFixture.pharmacist.rejectItem(rx3.getId(), item3.getId(), "interaction");
        Check.that("item is rejected", item3.getStatus() == PrescriptionItemStatus.REJECTED);
        Check.throwsError("rejecting twice is refused", HospitalException.class, () ->
                TestFixture.pharmacist.rejectItem(rx3.getId(), item3.getId(), "again"));
        Check.throwsError("an item that does not belong to the prescription is refused", HospitalException.class, () ->
                TestFixture.pharmacist.rejectItem(rx3.getId(), 99999, "x"));

        Check.summary();
    }
}
