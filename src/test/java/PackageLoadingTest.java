import app.CommandProcessor;
import model.PackageLoading;
import model.PackageLoading.Option;
import java.util.List;

public class PackageLoadingTest {
    private static void expect(Object actual, Object expected) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        expect(PackageLoading.maximize(50, List.of(
                new Option("P1", 10, 60), new Option("P2", 20, 100), new Option("P3", 30, 120))),
                new PackageLoading.Plan(List.of("P2", "P3"), 50, 220));
        expect(PackageLoading.maximize(8, List.of(new Option("P1", 4, 9))),
                new PackageLoading.Plan(List.of("P1"), 4, 9));
        expect(PackageLoading.maximize(0, List.of(
                new Option("free", 0, 7), new Option("heavy", 1, 100))),
                new PackageLoading.Plan(List.of("free"), 0, 7));
        expect(PackageLoading.maximize(5, List.of(new Option("P1", 4, 8),
                new Option("P2", 3, 8), new Option("P3", 3, 8))),
                new PackageLoading.Plan(List.of("P2"), 3, 8));
        expect(PackageLoading.maximize(0, List.of(new Option("P1", 0, Integer.MAX_VALUE),
                new Option("P2", 0, Integer.MAX_VALUE))),
                new PackageLoading.Plan(List.of("P1", "P2"), 0, 4_294_967_294L));

        var commands = new CommandProcessor();
        commands.execute("ADD_VERTEX A");
        commands.execute("ADD_VEHICLE V1 A BOTH");
        commands.execute("ADD_PACKAGE P1 A");
        expect(commands.execute("PLAN_LOAD V1 10 P1:4:5"), "Load V1 packages=[P1] weight=4/10 value=5");
        expect(commands.execute("PLAN_LOAD V1 10 P1:4:5 P1:4:6"),
                "ERROR: Duplicate package in load plan: P1");
        expect(commands.execute("PLAN_LOAD V1 10 P2:1:9"), "ERROR: Unknown package ID: P2");
        expect(commands.execute("PLAN_LOAD V1 -1"), "ERROR: Capacity must be nonnegative");
        System.out.println("All package-loading bonus tests passed.");
    }
}
