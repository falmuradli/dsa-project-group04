import model.AuditLog;
import java.util.List;

public class AuditLogTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEntry(AuditLog.Entry entry, int expectedNumber,
                                   String expectedDescription) {
        check(entry.getEventNumber() == expectedNumber,
                "Expected event number " + expectedNumber);
        check(expectedDescription.equals(entry.getDescription()),
                "Expected description: " + expectedDescription);
    }

    public static void main(String[] args) {
        AuditLog log = new AuditLog();
        check(log.isEmpty(), "New log should be empty.");
        check(log.size() == 0, "New log should have size 0.");
        check(log.toList().isEmpty(), "Forward list should be empty.");
        check(log.toListReversed().isEmpty(), "Reverse list should be empty.");

        check(log.append("DISPATCH E1 -> V1") == 1,
                "First append should return event number 1.");
        check(!log.isEmpty(), "Log should no longer be empty.");
        check(log.size() == 1, "Log should contain one entry.");

        List<AuditLog.Entry> firstSnapshot = log.toList();
        check(firstSnapshot.size() == 1, "Forward list should contain one entry.");
        checkEntry(firstSnapshot.get(0), 1, "DISPATCH E1 -> V1");

        List<AuditLog.Entry> firstReverse = log.toListReversed();
        check(firstReverse.size() == 1, "Reverse list should contain one entry.");
        checkEntry(firstReverse.get(0), 1, "DISPATCH E1 -> V1");

        check(log.append("COMPLETE E1") == 2,
                "Second append should return event number 2.");
        check(log.append("CANCEL R1") == 3,
                "Third append should return event number 3.");
        check(log.append("ERROR Unknown request: X") == 4,
                "Fourth append should return event number 4.");
        check(log.size() == 4, "Log should contain four entries.");

        String[] descriptions = {
                "DISPATCH E1 -> V1",
                "COMPLETE E1",
                "CANCEL R1",
                "ERROR Unknown request: X"
        };

        List<AuditLog.Entry> forward = log.toList();
        List<AuditLog.Entry> reverse = log.toListReversed();
        check(forward.size() == 4, "Forward list should contain four entries.");
        check(reverse.size() == 4, "Reverse list should contain four entries.");

        for (int i = 0; i < descriptions.length; i++) {
            checkEntry(forward.get(i), i + 1, descriptions[i]);

            int originalIndex = descriptions.length - 1 - i;
            checkEntry(reverse.get(i), originalIndex + 1,
                    descriptions[originalIndex]);
        }

        check(firstSnapshot.size() == 1,
                "An earlier list snapshot should still contain one entry.");
        checkEntry(firstSnapshot.get(0), 1, "DISPATCH E1 -> V1");
        checkEntry(firstReverse.get(0), 1, "DISPATCH E1 -> V1");

        forward.clear();
        reverse.clear();
        check(log.size() == 4, "Clearing returned lists must not clear the log.");
        check(!log.isEmpty(), "The original log must still contain entries.");

        List<AuditLog.Entry> preserved = log.toList();
        List<AuditLog.Entry> preservedReverse = log.toListReversed();
        check(preserved.size() == 4, "All entries should remain in the log.");
        check(preservedReverse.size() == 4, "Reverse traversal should remain intact.");

        for (int i = 0; i < descriptions.length; i++) {
            checkEntry(preserved.get(i), i + 1, descriptions[i]);

            int originalIndex = descriptions.length - 1 - i;
            checkEntry(preservedReverse.get(i), originalIndex + 1,
                    descriptions[originalIndex]);
        }

        AuditLog repeated = new AuditLog();
        check(repeated.append("DISPATCH: no assignment possible") == 1,
                "A separate log should start at event number 1.");
        check(repeated.append("DISPATCH: no assignment possible") == 2,
                "Repeated descriptions should receive a new event number.");
        check(repeated.size() == 2, "Both repeated events should be recorded.");
        check(repeated.toList().size() == 2, "Both entries should be accessible.");
        checkEntry(repeated.toList().get(0), 1, "DISPATCH: no assignment possible");
        checkEntry(repeated.toList().get(1), 2, "DISPATCH: no assignment possible");

        System.out.println("All audit log tests passed.");
    }
}