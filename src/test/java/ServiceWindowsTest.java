import app.CommandProcessor;
import model.ServiceWindows;
import model.ServiceWindows.Window;
import java.util.List;

public class ServiceWindowsTest {
    private static void expect(Object actual, Object expected) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        var first = new Window("W1", 0, 3);
        var second = new Window("W2", 3, 6);
        var third = new Window("W3", 6, 9);
        expect(ServiceWindows.select(List.of(new Window("LONG", 0, 10), third, second, first)),
                List.of(first, second, third));
        expect(ServiceWindows.select(List.of(new Window("Z", 0, 3), new Window("EARLY_END", 1, 3), first)),
                List.of(first));
        expect(ServiceWindows.select(List.of()), List.of());

        var commands = new CommandProcessor();
        commands.execute("ADD_VERTEX A");
        commands.execute("ADD_VEHICLE V1 A BOTH");
        expect(commands.execute("PLAN_WINDOWS V1 LONG:0:10 W3:6:9 W2:3:6 W1:0:3"),
                "Windows V1 [W1[0,3), W2[3,6), W3[6,9)] count=3");
        expect(commands.execute("PLAN_WINDOWS V1 W1:0:3 W1:3:7"),
                "ERROR: Duplicate window ID: W1");
        expect(commands.execute("PLAN_WINDOWS V1 W2:3:3"),
                "ERROR: A window requires 0 <= start < end: W2");
        System.out.println("All service-window bonus tests passed.");
    }
}
