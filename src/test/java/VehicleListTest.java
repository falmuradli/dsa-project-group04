import model.RequestType;
import model.Vehicle;
import model.VehicleList;
import java.util.List;

public class VehicleListTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static VehicleList roster(String... ids) {
        VehicleList list = new VehicleList();
        for (String id : ids) {
            check(list.insert(new Vehicle(id, "A", true, true)),
                    "Insertion failed for " + id);
        }
        return list;
    }

    private static void expectVehicles(VehicleList list, String... ids) {
        List<Vehicle> vehicles = list.toList();
        check(vehicles.size() == ids.length, "Incorrect roster size.");
        for (String id : ids) {
            Vehicle found = list.find(id);
            check(found != null && id.equals(found.getId()), "Missing vehicle " + id);
            int count = 0;
            for (Vehicle vehicle : vehicles) {
                if (id.equals(vehicle.getId())) count++;
            }
            check(count == 1, "Expected exactly one occurrence of " + id);
        }
    }

    public static void main(String[] args) {
        VehicleList empty = new VehicleList();
        expectVehicles(empty);
        check(empty.find("missing") == null, "Empty lookup should return null.");
        check(!empty.delete("missing"), "Empty deletion should fail.");
        check(!empty.assign("missing", "R1"), "Unknown assignment should fail.");
        check(!empty.release("missing", "A"), "Unknown release should fail.");

        VehicleList list = roster("V1", "V2", "V3");
        expectVehicles(list, "V1", "V2", "V3");
        check(!list.insert(new Vehicle("V1", "B", false, true)),
                "Duplicate insertion should fail.");
        check("A".equals(list.find("V1").getLocation()),
                "Duplicate insertion replaced the original vehicle.");
        check(list.find("V1").canHandle(RequestType.ROUTINE),
                "Duplicate insertion changed capabilities.");
        expectVehicles(list, "V1", "V2", "V3");
        check(list.find("missing") == null, "Unknown lookup should return null.");
        check(!list.delete("missing"), "Unknown deletion should fail.");
        expectVehicles(list, "V1", "V2", "V3");

        check(list.find("V2").isAvailable(), "New vehicle should be available.");
        check(list.assign("V2", "R1"), "Assignment failed.");
        check(!list.find("V2").isAvailable(), "Assigned vehicle should be busy.");
        check("R1".equals(list.find("V2").getAssignedRequestId()),
                "Incorrect assigned request.");
        check("A".equals(list.find("V2").getLocation()),
                "Assignment should not move the vehicle yet.");
        check(list.find("V1").isAvailable(), "Another vehicle was changed.");

        check(list.release("V2", "B"), "Release through the roster failed.");
        check(list.find("V2").isAvailable(), "Released vehicle should be available.");
        check(list.find("V2").getAssignedRequestId() == null,
                "Release should clear the assigned request.");
        check("B".equals(list.find("V2").getLocation()),
                "Release should update the location.");

        VehicleList deleting = roster("V1", "V2", "V3", "V4");
        check(deleting.delete("V1"), "Head deletion failed.");
        expectVehicles(deleting, "V2", "V3", "V4");
        check(deleting.delete("V3"), "Middle deletion failed.");
        expectVehicles(deleting, "V2", "V4");
        check(deleting.delete("V4"), "Tail deletion failed.");
        expectVehicles(deleting, "V2");
        check(deleting.find("V1") == null && deleting.find("V3") == null
                && deleting.find("V4") == null, "Deleted vehicles are still present.");
        check(deleting.insert(new Vehicle("V5", "A", true, true)),
                "Insertion after tail deletion failed.");
        expectVehicles(deleting, "V2", "V5");

        check(deleting.delete("V2") && deleting.delete("V5"), "Deletion failed.");
        expectVehicles(deleting);
        check(!deleting.delete("V5"), "Repeated deletion should fail.");
        check(deleting.insert(new Vehicle("V6", "A", true, true)),
                "Insertion after emptying failed.");
        expectVehicles(deleting, "V6");

        Vehicle routine = new Vehicle("VR", "A", true, false);
        Vehicle emergency = new Vehicle("VE", "A", false, true);
        check(routine.canHandle(RequestType.ROUTINE)
                && !routine.canHandle(RequestType.EMERGENCY), "Routine capability error.");
        check(emergency.canHandle(RequestType.EMERGENCY)
                && !emergency.canHandle(RequestType.ROUTINE), "Emergency capability error.");
        check(list.find("V1").canHandle(RequestType.ROUTINE)
                && list.find("V1").canHandle(RequestType.EMERGENCY), "Both capabilities error.");

        System.out.println("All vehicle list tests passed.");
    }
}
