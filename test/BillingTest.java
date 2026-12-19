package test;
import design.item.billing.Invoice;
import design.item.billing.InvoiceStatus;
import design.item.billing.InvoiceType;
import design.item.consultations.Consultation;
import design.person.Doctor;
import design.person.Patient;
import exception.HospitalException;
import exception.ValidationException;
import java.time.LocalDate;

// invoices, discounts and payments
public class BillingTest {
    public static void main(String[] args) {
        Doctor doctor = TestFixture.newDoctor();      // fee 500
        Patient patient = TestFixture.newPatient();
        Consultation c = TestFixture.finishedConsultation(patient, doctor, null);

        Check.title("Invoices");
        Invoice inv = TestFixture.accountant.createConsultationInvoice(c.getId(), 10);
        Check.that("consultation invoice uses the doctor's fee (500)", Math.abs(inv.getSubtotal() - 500) < 0.001);
        Check.that("10% discount gives 450", Math.abs(inv.getTotal() - 450) < 0.001);
        Check.that("new invoice is UNPAID", inv.getStatus() == InvoiceStatus.UNPAID);
        Check.that("type is CONSULTATION", inv.getType() == InvoiceType.CONSULTATION);
        Check.throwsError("billing the same consultation twice is refused", HospitalException.class, () ->
                TestFixture.accountant.createConsultationInvoice(c.getId(), 0));
        Check.throwsError("unknown consultation is refused", HospitalException.class, () ->
                TestFixture.accountant.createConsultationInvoice(99999, 0));
        Check.throwsError("discount above 100 is refused", ValidationException.class, () -> {
            Consultation c2 = TestFixture.finishedConsultation(TestFixture.newPatient(), TestFixture.newDoctor(), null);
            TestFixture.accountant.createConsultationInvoice(c2.getId(), 101);
        });
        Check.throwsError("negative discount is refused", ValidationException.class, () -> {
            Consultation c3 = TestFixture.finishedConsultation(TestFixture.newPatient(), TestFixture.newDoctor(), null);
            TestFixture.accountant.createConsultationInvoice(c3.getId(), -1);
        });
        Consultation c4 = TestFixture.finishedConsultation(TestFixture.newPatient(), TestFixture.newDoctor(), null);
        Invoice free = TestFixture.accountant.createConsultationInvoice(c4.getId(), 100);
        Check.that("100% discount (boundary) gives a total of 0 and PAID", free.getTotal() == 0 && free.getStatus() == InvoiceStatus.PAID);

        Invoice service = TestFixture.accountant.createServiceInvoice(c.getId(), "ECG", 2, 250);
        Check.that("service invoice for 2 x 250 = 500", Math.abs(service.getTotal() - 500) < 0.001);
        Check.throwsError("service invoice with quantity 0 is refused", ValidationException.class, () ->
                TestFixture.accountant.createServiceInvoice(c.getId(), "ECG", 0, 250));
        Check.throwsError("service invoice with a negative price is refused", ValidationException.class, () ->
                TestFixture.accountant.createServiceInvoice(c.getId(), "ECG", 1, -5));

        Check.title("Payments");
        Check.throwsError("payment of 0 is refused", ValidationException.class, () ->
                TestFixture.accountant.recordPayment(inv.getId(), 0, "cash"));
        Check.throwsError("negative payment is refused", ValidationException.class, () ->
                TestFixture.accountant.recordPayment(inv.getId(), -50, "cash"));
        Check.throwsError("payment above the balance is refused", ValidationException.class, () ->
                TestFixture.accountant.recordPayment(inv.getId(), 450.01, "cash"));
        Check.throwsError("payment without a method is refused", ValidationException.class, () ->
                TestFixture.accountant.recordPayment(inv.getId(), 10, " "));
        Check.throwsError("payment on an unknown invoice is refused", HospitalException.class, () ->
                TestFixture.accountant.recordPayment(99999, 10, "cash"));
        Check.that("balance is unchanged after refused payments", Math.abs(TestFixture.accountant.getBalance(inv.getId()) - 450) < 0.001);

        TestFixture.accountant.recordPayment(inv.getId(), 200, "cash");
        Check.that("partial payment leaves 250", Math.abs(TestFixture.accountant.getBalance(inv.getId()) - 250) < 0.001);
        Check.that("status is PARTIALLY_PAID", inv.getStatus() == InvoiceStatus.PARTIALLY_PAID);
        Check.that("payment history has one payment", TestFixture.accountant.getPaymentHistory(inv.getId()).size() == 1);
        TestFixture.accountant.recordPayment(inv.getId(), 250, "card");
        Check.that("paying the exact balance (boundary) settles it", inv.getStatus() == InvoiceStatus.PAID);
        Check.that("balance is 0", TestFixture.accountant.getBalance(inv.getId()) == 0);
        Check.throwsError("paying an already paid invoice is refused", HospitalException.class, () ->
                TestFixture.accountant.recordPayment(inv.getId(), 1, "cash"));
        Check.that("payment history has two payments", TestFixture.accountant.getPaymentHistory(inv.getId()).size() == 2);

        Check.title("Reports");
        Check.that("today's revenue includes the 450 received",
                TestFixture.accountant.getRevenue(LocalDate.now(), LocalDate.now()) >= 450);
        Check.that("the unpaid service invoice is in the unpaid list",
                TestFixture.accountant.getUnpaidInvoices().contains(service));
        Check.that("the paid invoice is not", !TestFixture.accountant.getUnpaidInvoices().contains(inv));
        Check.that("the patient's invoices can be listed",
                TestFixture.accountant.getInvoicesByPatient(patient.getId()).size() == 2);

        Check.summary();
    }
}
