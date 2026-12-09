import model.Dispatcher;
import model.Request;
import model.RequestState;
import model.RequestType;
import java.util.List;

public class DispatcherTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expectRejected(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException expected) {
            check(expected.getMessage() != null && !expected.getMessage().isBlank(),
                    "Rejected operations should explain the error.");
            return;
        }
        throw new AssertionError("Invalid operation should have been rejected.");
    }

    private static Dispatcher campus(String... vertices) {
        Dispatcher dispatcher = new Dispatcher();
        for (String vertex : vertices) dispatcher.getGraph().addVertex(vertex);
        return dispatcher;
    }

    private static Dispatcher referenceMap() {
        Dispatcher d = campus("A", "B", "C", "D");
        d.addRoad("A", "B", 2);
        d.addRoad("B", "C", 3);
        d.addRoad("A", "C", 8);
        d.addRoad("C", "D", 2);
        d.addRoad("B", "D", 7);
        return d;
    }

    private static void assignment(Dispatcher.Assignment result,
                                   String requestId, String vehicleId, long cost) {
        check(result != null, "Expected an assignment for " + requestId);
        check(requestId.equals(result.getRequest().getId()), "Wrong request selected.");
        check(vehicleId.equals(result.getVehicle().getId()), "Wrong vehicle selected.");
        check(result.getRoute().travelTime() == cost, "Incorrect route cost.");
        check(result.getRequest().getState() == RequestState.ASSIGNED,
                "Request should be assigned.");
        check(vehicleId.equals(result.getRequest().getAssignedVehicleId()),
                "Request has the wrong assigned vehicle.");
        check(!result.getVehicle().isAvailable(), "Vehicle should be busy.");
        check(requestId.equals(result.getVehicle().getAssignedRequestId()),
                "Vehicle has the wrong assigned request.");
    }

    // Section 2: request fields, pending state and arrival sequence.
    private static void requestCreation() {
        Dispatcher d = campus("A", "B");
        d.addPackage("P", "B");
        d.addRoutineRequest("R", "P");
        d.addEmergencyRequest("E1", "A", 1);
        d.addEmergencyRequest("E5", "B", 5);

        Request routine = d.findRequest("R");
        Request low = d.findRequest("E1");
        Request high = d.findRequest("E5");
        check(routine != null && low != null && high != null,
                "Created requests must be accessible by ID.");
        check(routine.getType() == RequestType.ROUTINE
                && "P".equals(routine.getPackageId())
                && "B".equals(routine.getDestination()),
                "Routine request must reference its package and destination.");
        check(low.getType() == RequestType.EMERGENCY && low.getUrgency() == 1
                && "A".equals(low.getDestination()), "Incorrect low-urgency request.");
        check(high.getType() == RequestType.EMERGENCY && high.getUrgency() == 5
                && "B".equals(high.getDestination()), "Incorrect high-urgency request.");
        check(routine.getArrivalSequence() < low.getArrivalSequence()
                && low.getArrivalSequence() < high.getArrivalSequence(),
                "Arrival sequence must follow request creation order.");
        check(d.getRequests().size() == 3, "Each request must be recorded once.");
        for (Request request : d.getRequests()) {
            check(request.getState() == RequestState.PENDING,
                    "New requests must be pending.");
        }
    }

    private static void referenceScenario() {
        Dispatcher d = referenceMap();
        d.addVehicle("V1", "A", true, true);
        d.addPackage("P1", "C");
        d.addRoutineRequest("R1", "P1");
        d.addEmergencyRequest("E1", "D", 5);
        Dispatcher.Assignment first = d.dispatch();
        assignment(first, "E1", "V1", 7);
        check(first.getRoute().path().equals(List.of("A", "B", "C", "D")),
                "Incorrect reference path.");
        check(d.findRequest("R1").getState() == RequestState.PENDING,
                "Routine request must wait.");
        check(d.dispatch() == null, "A busy vehicle cannot take another task.");
        d.complete("E1");
        check(d.findRequest("E1").getState() == RequestState.COMPLETED,
                "Emergency should be completed.");
        check(first.getVehicle().isAvailable(), "Completion must free the vehicle.");
        check("D".equals(first.getVehicle().getLocation()),
                "Completion must move the vehicle to D.");
        check(d.findRequest("R1").getState() == RequestState.PENDING,
                "Routine request must remain pending after completion.");
        assignment(d.dispatch(), "R1", "V1", 2);

        d.addEmergencyRequest("E2", "A", 5);
        check(d.dispatch() == null, "Busy vehicle must not be interrupted.");
        d.complete("R1");
        assignment(d.dispatch(), "E2", "V1", 5);
    }

    private static void priorityAndTies() {
        Dispatcher d = campus("A");
        d.addVehicle("V2", "A", true, true);
        d.addVehicle("V1", "A", true, true);
        d.addPackage("P", "A");
        d.addRoutineRequest("R", "P");
        d.addEmergencyRequest("Low", "A", 1);
        d.addEmergencyRequest("ZFirst", "A", 5);
        d.addEmergencyRequest("ASecond", "A", 5);
        assignment(d.dispatch(), "ZFirst", "V1", 0);
        check(d.findRequest("ASecond").getState() == RequestState.PENDING,
                "One dispatch must assign only one request.");
        assignment(d.dispatch(), "ASecond", "V2", 0);
        check(d.dispatch() == null, "Both vehicles are busy.");
        d.complete("ZFirst");
        assignment(d.dispatch(), "Low", "V1", 0);
        d.complete("ASecond");
        assignment(d.dispatch(), "R", "V2", 0);
    }

    private static void shortestVehicleRoute() {
        Dispatcher d = referenceMap();
        d.addVehicle("V1", "A", true, true);
        d.addVehicle("V9", "C", true, true);
        d.addVehicle("V0", "D", true, false);
        d.addEmergencyRequest("E", "D", 5);
        assignment(d.dispatch(), "E", "V9", 2);
    }

    private static void skippedEmergencies() {
        Dispatcher d = campus("A", "X");
        d.addVehicle("V1", "A", true, true);
        d.addEmergencyRequest("ZFirst", "X", 5);
        d.addEmergencyRequest("ASecond", "X", 5);
        d.addEmergencyRequest("Low", "A", 1);
        assignment(d.dispatch(), "Low", "V1", 0);
        d.complete("Low");
        check(d.dispatch() == null, "Remaining destinations are unreachable.");
        check(d.dispatch() == null, "Repeated unsuccessful dispatch should be safe.");
        check(d.findRequest("ZFirst").getState() == RequestState.PENDING
                && d.findRequest("ASecond").getState() == RequestState.PENDING,
                "Skipped emergencies must remain pending.");
        d.addVehicle("VX", "X", false, true);
        assignment(d.dispatch(), "ZFirst", "VX", 0);
        d.complete("ZFirst");
        assignment(d.dispatch(), "ASecond", "VX", 0);
    }

    private static void routineFallbackAndOrder() {
        Dispatcher d = campus("A", "X");
        d.addVehicle("V1", "A", true, false);
        d.addPackage("PX", "X");
        d.addPackage("PA", "A");
        d.addRoutineRequest("R1", "PX");
        d.addRoutineRequest("R2", "PA");
        d.addRoutineRequest("R3", "PX");
        d.addRoutineRequest("R4", "PA");
        d.addEmergencyRequest("E", "A", 5);
        assignment(d.dispatch(), "R2", "V1", 0);
        d.complete("R2");
        assignment(d.dispatch(), "R4", "V1", 0);
        d.complete("R4");
        check(d.dispatch() == null, "No pending request is serviceable.");
        check(d.findRequest("R1").getState() == RequestState.PENDING,
                "Skipped routine must remain pending.");
        check(d.findRequest("E").getState() == RequestState.PENDING,
                "Routine-only vehicle must not take an emergency.");
        d.addVehicle("VX", "X", true, false);
        assignment(d.dispatch(), "R1", "VX", 0);
        d.complete("R1");
        assignment(d.dispatch(), "R3", "VX", 0);
        d.addVehicle("VE", "A", false, true);
        assignment(d.dispatch(), "E", "VE", 0);
    }

    private static void pendingWithoutVehicles() {
        Dispatcher d = campus("A");
        d.addEmergencyRequest("E", "A", 5);
        check(d.dispatch() == null, "No assignment is possible without a vehicle.");
        check(d.findRequest("E").getState() == RequestState.PENDING,
                "An unsuccessful dispatch must preserve pending work.");
        d.addVehicle("V", "A", false, true);
        assignment(d.dispatch(), "E", "V", 0);
    }

    private static void unreachableEmergencyFallback() {
        Dispatcher d = campus("A", "X");
        d.addVehicle("V", "A", true, true);
        d.addPackage("P", "A");
        d.addRoutineRequest("R", "P");
        d.addEmergencyRequest("E", "X", 5);
        assignment(d.dispatch(), "R", "V", 0);
        check(d.findRequest("E").getState() == RequestState.PENDING,
                "An unreachable emergency must remain pending during routine fallback.");
        d.addVehicle("VX", "X", false, true);
        assignment(d.dispatch(), "E", "VX", 0);
    }

    private static void cancellationPreservesOrder() {
        Dispatcher d = campus("A");
        d.addVehicle("V", "A", true, true);
        for (int i = 1; i <= 3; i++) {
            d.addPackage("P" + i, "A");
            d.addRoutineRequest("R" + i, "P" + i);
        }
        d.addEmergencyRequest("E1", "A", 5);
        d.addEmergencyRequest("E2", "A", 5);
        d.addEmergencyRequest("E3", "A", 4);
        d.cancel("R2");
        d.cancel("E2");
        check(d.findRequest("R2").getState() == RequestState.CANCELLED
                && d.findRequest("E2").getState() == RequestState.CANCELLED,
                "Both cancelled requests must have CANCELLED state.");
        for (String id : new String[]{"E1", "E3", "R1", "R3"}) {
            assignment(d.dispatch(), id, "V", 0);
            d.complete(id);
        }
        check(d.dispatch() == null,
                "Completed and cancelled requests must not be dispatched again.");
    }

    private static void emergencyTransitions() {
        Dispatcher d = campus("A");
        d.addVehicle("V", "A", false, true);
        d.addEmergencyRequest("E", "A", 5);
        expectRejected(() -> d.complete("E"));
        assignment(d.dispatch(), "E", "V", 0);
        expectRejected(() -> d.cancel("E"));
        check(d.findRequest("E").getState() == RequestState.ASSIGNED,
                "A rejected cancellation must preserve the assignment.");
        d.complete("E");
        expectRejected(() -> d.complete("E"));
        expectRejected(() -> d.cancel("E"));
        check(d.dispatch() == null, "A completed emergency must not be reassigned.");
    }

    private static void validationAndTransitions() {
        Dispatcher d = campus("A");
        check(d.dispatch() == null, "Empty dispatch should return null.");
        expectRejected(() -> d.complete("missing"));
        expectRejected(() -> d.cancel("missing"));
        expectRejected(() -> d.deletePackage("missing"));
        expectRejected(() -> d.deleteVehicle("missing"));
        d.addVehicle("V", "A", true, true);
        d.addPackage("P", "A");
        d.addRoutineRequest("R", "P");
        expectRejected(() -> d.addVehicle("V", "A", true, true));
        expectRejected(() -> d.addPackage("P", "A"));
        expectRejected(() -> d.addRoutineRequest("R", "P"));
        expectRejected(() -> d.addEmergencyRequest("R", "A", 5));
        expectRejected(() -> d.addRoutineRequest("R2", "missing"));
        expectRejected(() -> d.addEmergencyRequest("E", "A", 0));
        expectRejected(() -> d.addEmergencyRequest("E", "A", 6));
        expectRejected(() -> d.addEmergencyRequest("E", "missing", 5));
        expectRejected(() -> d.addVehicle("bad", "A", false, false));
        expectRejected(() -> d.addVehicle("bad", "missing", true, true));
        expectRejected(() -> d.addPackage("bad", "missing"));
        expectRejected(() -> d.addVehicle(" ", "A", true, true));
        expectRejected(() -> d.addPackage(" ", "A"));
        expectRejected(() -> d.addRoutineRequest(" ", "P"));
        expectRejected(() -> d.addEmergencyRequest(null, "A", 5));
        expectRejected(() -> d.deletePackage("P"));
        expectRejected(() -> d.complete("R"));
        assignment(d.dispatch(), "R", "V", 0);
        expectRejected(() -> d.cancel("R"));
        expectRejected(() -> d.deleteVehicle("V"));
        expectRejected(() -> d.deletePackage("P"));
        check(d.findRequest("R").getState() == RequestState.ASSIGNED,
                "Rejected commands must preserve the assignment.");
        d.complete("R");
        expectRejected(() -> d.complete("R"));
        expectRejected(() -> d.cancel("R"));
        expectRejected(() -> d.addEmergencyRequest("R", "A", 5));
        d.deletePackage("P");
        d.deleteVehicle("V");
        check(d.getPackages().isEmpty() && d.getVehicles().isEmpty(),
                "Completed work should no longer block deletion.");

        d.addPackage("P2", "A");
        d.addRoutineRequest("R2", "P2");
        d.addEmergencyRequest("E", "A", 5);
        expectRejected(() -> d.addEmergencyRequest("E", "A", 1));
        expectRejected(() -> d.addRoutineRequest("E", "P2"));
        d.cancel("R2");
        d.cancel("E");
        check(d.findRequest("R2").getState() == RequestState.CANCELLED
                && d.findRequest("E").getState() == RequestState.CANCELLED,
                "Cancelled requests must have CANCELLED state.");
        expectRejected(() -> d.cancel("R2"));
        expectRejected(() -> d.cancel("E"));
        expectRejected(() -> d.complete("R2"));
        expectRejected(() -> d.complete("E"));
        d.deletePackage("P2");
        d.addVehicle("V2", "A", true, true);
        check(d.dispatch() == null, "Cancelled requests must not be dispatched.");
    }

    private static void largeRouteComparison() {
        Dispatcher d = campus("A", "B", "C");
        d.addRoad("A", "B", Integer.MAX_VALUE);
        d.addRoad("B", "C", Integer.MAX_VALUE);
        d.addVehicle("V1", "A", true, true);
        d.addVehicle("V2", "C", true, true);
        d.addEmergencyRequest("E1", "C", 5);
        assignment(d.dispatch(), "E1", "V2", 0);
        d.addEmergencyRequest("E2", "C", 4);
        assignment(d.dispatch(), "E2", "V1", 4_294_967_294L);
    }

    public static void main(String[] args) {
        largeRouteComparison();
        requestCreation();
        referenceScenario();
        priorityAndTies();
        shortestVehicleRoute();
        skippedEmergencies();
        routineFallbackAndOrder();
        pendingWithoutVehicles();
        unreachableEmergencyFallback();
        cancellationPreservesOrder();
        emergencyTransitions();
        validationAndTransitions();

        System.out.println("All dispatcher tests passed.");
    }
}
