import model.Request;
import model.RequestType;
import model.RoutineQueue;

public class RoutineQueueTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Request request(int number) {
        return new Request("R" + number, "A", "P" + number,
                number, 0, RequestType.ROUTINE);
    }

    private static RoutineQueue queue(int... numbers) {
        RoutineQueue queue = new RoutineQueue();
        for (int number : numbers) queue.enqueue(request(number));
        return queue;
    }

    private static void expectOrder(RoutineQueue queue, int... numbers) {
        for (int number : numbers) {
            String id = "R" + number;
            Request front = queue.peek();
            check(front != null && id.equals(front.getId()),
                    "Expected front " + id);
            check(id.equals(queue.peek().getId()), "Peek changed the front.");

            Request removed = queue.dequeue();
            check(removed != null && id.equals(removed.getId()),
                    "Expected dequeue " + id);
            check(removed.getArrivalSequence() == number,
                    "Arrival sequence changed for " + id);
        }
        check(queue.peek() == null, "Queue should now be empty.");
        check(queue.dequeue() == null, "Empty dequeue should return null.");
    }

    public static void main(String[] args) {
        RoutineQueue empty = new RoutineQueue();
        check(empty.peek() == null, "Empty peek should return null.");
        check(empty.dequeue() == null, "Empty dequeue should return null.");
        check(!empty.removeById("missing"), "Unknown removal should fail.");

        expectOrder(queue(1, 2, 3), 1, 2, 3);

        RoutineQueue front = queue(1, 2, 3, 4);
        check(front.removeById("R1"), "Front removal failed.");
        expectOrder(front, 2, 3, 4);

        RoutineQueue middle = queue(1, 2, 3, 4);
        check(middle.removeById("R2"), "Middle removal failed.");
        check(!middle.removeById("R2"), "Removed request should not be found.");
        expectOrder(middle, 1, 3, 4);

        RoutineQueue tail = queue(1, 2, 3, 4);
        check(tail.removeById("R4"), "Tail removal failed.");
        tail.enqueue(request(5));
        expectOrder(tail, 1, 2, 3, 5);

        RoutineQueue unknown = queue(1, 2, 3);
        check(!unknown.removeById("missing"), "Unknown removal should fail.");
        expectOrder(unknown, 1, 2, 3);

        RoutineQueue single = queue(1);
        check(single.removeById("R1"), "Single request removal failed.");
        expectOrder(single);
        single.enqueue(request(2));
        expectOrder(single, 2);

        RoutineQueue reused = queue(1, 2);
        expectOrder(reused, 1, 2);
        reused.enqueue(request(3));
        reused.enqueue(request(4));
        expectOrder(reused, 3, 4);

        System.out.println("All routine queue tests passed.");
    }
}