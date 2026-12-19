package test;
import java.util.function.Supplier;

// tiny test helper (no JUnit needed): counts passes and failures
public class Check {
    static int passed = 0;
    static int failed = 0;

    static void that(String name, boolean condition) {
        if (condition) { passed++; System.out.println("  PASS  " + name); }
        else { failed++; System.out.println("  FAIL  " + name); }
    }

    // the action must throw exactly this kind of exception (or a subclass)
    static void throwsError(String name, Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("  FAIL  " + name + "  (nothing was thrown)");
        } catch (Throwable e) {
            if (expected.isInstance(e)) { passed++; System.out.println("  PASS  " + name); }
            else {
                failed++;
                System.out.println("  FAIL  " + name + "  (got " + e.getClass().getSimpleName()
                        + ": " + e.getMessage() + ")");
            }
        }
    }

    static <T> T value(Supplier<T> action) { return action.get(); }

    static void title(String text) { System.out.println("\n== " + text); }

    static void summary() {
        System.out.println("\nPassed: " + passed + "   Failed: " + failed);
        if (failed > 0) System.exit(1);
    }
}
