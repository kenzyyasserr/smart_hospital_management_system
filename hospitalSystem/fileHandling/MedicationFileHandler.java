package fileHandling;
import design.item.prescriptions.Medication;
import java.util.ArrayList;
import java.util.List;

public class MedicationFileHandler {
    private static final String FILE = "data/medications.csv";

    public List<Medication> loadMedications() {
        List<Medication> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveMedications(List<Medication> medications) {
        List<String> lines = new ArrayList<>();
        for (Medication m : medications) {
            lines.add(toLine(m));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(Medication m) {
        return m.getId() + "," + FileHandler.clean(m.getName()) + ","
                + FileHandler.clean(m.getStrength()) + ","
                + FileHandler.clean(m.getForm()) + ","
                + m.getUnitPrice() + "," + m.getStockQuantity() + ","
                + m.getReorderLevel();
    }

    private Medication fromLine(String line) {
        String[] p = line.split(",", -1);
        return new Medication(
                Integer.parseInt(p[0]), p[1], p[2], p[3],
                Double.parseDouble(p[4]),
                Integer.parseInt(p[5]),
                Integer.parseInt(p[6]));
    }
}