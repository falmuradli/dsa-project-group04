import model.AuditLog;
import java.util.List;

public class AuditLogTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        AuditLog log = new AuditLog();
        check(log.isEmpty(), "New log should be empty.");
        check(log.isEmpty(), "New log should have size 0.");
        check(log.toList().isEmpty(), "Empty log should have no entries.");

        String[] descriptions = {
                "ADD VEHICLE V1 at A",
                "DISPATCH E1 -> V1",
                "COMPLETE E1",
                "CANCEL R1",
                "ERROR Unknown request: X"
        };

        int[] eventNumbers = new int[descriptions.length];
        eventNumbers[0] = log.append(descriptions[0]);
        AuditLog.Entry first = log.toList().getFirst();

        for (int i = 1; i < descriptions.length; i++) {
            eventNumbers[i] = log.append(descriptions[i]);
            check(eventNumbers[i] > eventNumbers[i - 1],
                    "Event numbers must increase.");
        }

        check(!log.isEmpty(), "Log should contain entries.");
        check(log.size() == descriptions.length, "Incorrect log size.");
        List<AuditLog.Entry> entries = log.toList();
        check(entries.size() == descriptions.length, "An entry is missing.");

        for (int i = 0; i < descriptions.length; i++) {
            check(entries.get(i).getEventNumber() == eventNumbers[i],
                    "Events must remain in chronological order.");
            check(descriptions[i].equals(entries.get(i).getDescription()),
                    "An entry description is incorrect or was changed.");
        }

        check(first.getEventNumber() == eventNumbers[0]
                && descriptions[0].equals(first.getDescription()),
                "Appending must not change an earlier entry.");

        System.out.println("All audit log tests passed.");
    }
}
