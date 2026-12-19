package fileHandling;
import design.item.prescriptions.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionFileHandler {
    private static final String FILE = "data/prescriptions.csv";
    private static final String ITEMS_FILE = "data/prescription_items.csv";

    public List<Prescription> loadPrescriptions() {
        // 1. load the prescriptions
        List<Prescription> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::prescriptionFromLine));
        }

        // 2. load the items and attach each one to its prescription
        for (String line : FileHandler.readLines(ITEMS_FILE)) {
            if (line.isBlank()) continue;
            PrescriptionItem item = FileHandler.parse(ITEMS_FILE, line, this::itemFromLine);
            Prescription owner = findPrescription(result, item.getPrescriptionId());
            if (owner != null) owner.addItem(item);
        }
        return result;
    }

    public void savePrescriptions(List<Prescription> prescriptions) {
        List<String> prescriptionLines = new ArrayList<>();
        List<String> itemLines = new ArrayList<>();

        for (Prescription p : prescriptions) {
            prescriptionLines.add(prescriptionToLine(p));
            for (PrescriptionItem item : p.getItems()) {
                itemLines.add(itemToLine(item));
            }
        }
        FileHandler.writeLines(FILE, prescriptionLines);
        FileHandler.writeLines(ITEMS_FILE, itemLines);
    }

    private Prescription findPrescription(List<Prescription> list, int id) {
        for (Prescription p : list) {
            if (p.getId() == id) return p;
        }
        return null;
    }

    // ---------- prescription ----------
    private String prescriptionToLine(Prescription p) {
        return p.getId() + "," + p.getPatientId() + "," + p.getDoctorId() + ","
                + p.getConsultationId() + "," + p.getDate();
    }

    private Prescription prescriptionFromLine(String line) {
        String[] p = line.split(",", -1);
        return new Prescription(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                Integer.parseInt(p[2]), Integer.parseInt(p[3]),
                LocalDate.parse(p[4]));
    }

    // ---------- prescription item ----------
    private String itemToLine(PrescriptionItem i) {
        return i.getId() + "," + i.getPrescriptionId() + "," + i.getMedicationId() + ","
                + FileHandler.clean(i.getDosage()) + ","
                + FileHandler.clean(i.getFrequency()) + ","
                + FileHandler.clean(i.getDuration()) + ","
                + FileHandler.clean(i.getInstructions()) + ","
                + i.getQuantity() + "," + i.getDispensedQuantity() + ","
                + i.getStatus() + "," + FileHandler.clean(i.getRejectionReason());
    }

    private PrescriptionItem itemFromLine(String line) {
        String[] p = line.split(",", -1);
        String rejectionReason = p[10].isEmpty() ? null : p[10];

        return new PrescriptionItem(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                p[3], p[4], p[5], p[6],
                Integer.parseInt(p[7]),
                Integer.parseInt(p[8]),
                PrescriptionItemStatus.valueOf(p[9]),
                rejectionReason);
    }
}