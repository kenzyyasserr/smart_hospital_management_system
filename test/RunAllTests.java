package test;
// runs every test class one after the other in the same program
public class RunAllTests {
    public static void main(String[] args) throws Exception {
        ManagementTest.main(args);
        AppointmentTest.main(args);
        PharmacyTest.main(args);
        BillingTest.main(args);
        AuthorizationTest.main(args);
    }
}
