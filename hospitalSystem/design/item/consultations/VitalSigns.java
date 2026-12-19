package design.item.consultations;
import exception.ValidationException;

public class VitalSigns {
    private final double temperature;
    private final int pulse;
    private final int respiratoryRate;
    private final int systolic;   // top number of blood pressure
    private final int diastolic;  // bottom number

    public VitalSigns(double temperature, int pulse, int respiratoryRate,
                      int systolic, int diastolic) {
        if (temperature <= 0 || pulse <= 0 || respiratoryRate <= 0
                || systolic <= 0 || diastolic <= 0) {
            throw new ValidationException("Vital signs must be positive numbers");
        }
        this.temperature = temperature;
        this.pulse = pulse;
        this.respiratoryRate = respiratoryRate;
        this.systolic = systolic;
        this.diastolic = diastolic;
    }

    public double getTemperature() { return temperature; }
    public int getPulse() { return pulse; }
    public int getRespiratoryRate() { return respiratoryRate; }
    public int getSystolic() { return systolic; }
    public int getDiastolic() { return diastolic; }

    public String getBloodPressure() {
        return systolic + "/" + diastolic;
    }
}