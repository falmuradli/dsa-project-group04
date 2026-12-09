import app.Main;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class CommandLineTest {
    private static String run(String commands) throws Exception {
        var output = new ByteArrayOutputStream();
        try (var printer = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            Main.run(new BufferedReader(new StringReader(commands)), printer);
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    private static void contains(String output, String expected) {
        if (!output.contains(expected)) {
            throw new AssertionError("Expected " + expected + " in:\n" + output);
        }
    }

    public static void main(String[] args) throws Exception {
        String commands = """
                # Reference scenario
                ADD_VERTEX A
                ADD_VERTEX B
                ADD_VERTEX C
                ADD_VERTEX D
                ADD_ROAD A B 2
                ADD_ROAD B C 3
                ADD_ROAD A C 8
                ADD_ROAD C D 2
                ADD_ROAD B D 7
                ADD_VEHICLE V1 A both
                START
                ADD_VERTEX X
                ADD_ROAD A D 0
                ADD_PACKAGE P1 C
                SHOW_PACKAGES
                ADD_ROUTINE R1 P1
                DELETE_PACKAGE P1
                ADD_EMERGENCY E1 D 5
                dispatch
                CANCEL E1
                COMPLETE E1
                SHOW_REQUESTS
                SHOW_VEHICLES
                SHOW_ROUTE A D
                QUIT extra
                SHOW_LOG
                EXIT
                UNKNOWN_AFTER_EXIT
                """;
        String output = run(commands);
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            if (!output.equals(run(commands))) throw new AssertionError("Console output changed across runs");
        } finally {
            Locale.setDefault(original);
        }
        contains(output, "ERROR: The campus map is locked");
        contains(output, "P1 dest=C");
        contains(output, "ERROR: Package P1 is used by PENDING request R1");
        contains(output, "DISPATCH E1 -> V1 route A-B-C-D cost 7");
        contains(output, "COMPLETE E1: vehicle V1 now available at D");
        contains(output, "R1 ROUTINE PENDING");
        contains(output, "E1 EMERGENCY COMPLETED");
        contains(output, "caps = BOTH AVAILABLE");
        contains(output, "Route A-B-C-D cost 7");
        contains(output, "#20 ERROR CANCEL E1");
        contains(output, "ERROR: Wrong number of arguments. Usage: QUIT");
        if (!output.stripTrailing().endsWith("Bye.") || output.contains("UNKNOWN_AFTER_EXIT")) {
            throw new AssertionError("Exit must stop processing subsequent lines");
        }
        contains(run("DISPATCH\n"), "No assignment possible.");
        System.out.println("All command-line tests passed.");
    }
}
