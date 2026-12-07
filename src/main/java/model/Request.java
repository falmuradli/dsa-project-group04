package model;

public class Request {

    private final String id;

    private final String destination;

    private final String packageId;

    private final long arrivalSequence;

    private final int urgency;

    private final RequestType type;

    private RequestState state;
    private String assignedVehicleId;

    public Request(String id,
                    String destination,
                        String packageId,
                            long arrivalSequence,
                                int urgency,
                                    RequestType type) {
        this.id = id;
        this.destination = destination;
        this.packageId = packageId;
        this.arrivalSequence = arrivalSequence;
        this.urgency = urgency;
        this.type = type;
        this.state = RequestState.PENDING;
        this.assignedVehicleId= null;
    }

    public RequestState getState() {
        return state;
    }

    public String getId() {
        return id;
    }

    public int getUrgency() {
        return urgency;
    }
    
    public long getArrivalSequence() {
        return arrivalSequence;
    }
    
    public RequestType getType() {
        return type;
    }
    
    public String getPackageId() {
        return packageId;
    }

    public String getDestination() {
        return destination;
    }

    public String getAssignedVehicleId() {
        return assignedVehicleId;
    }

    public void markAssigned(String vehicleId) {
        if (state != RequestState.PENDING) {
            throw new IllegalStateException("Illegal transition: " + id + " is " + state
                    + ", but it must be PENDING to be assigned");
        }
        this.state = RequestState.ASSIGNED;
        this.assignedVehicleId = vehicleId;
    }

    public void markCompleted() {
        requireState(RequestState.ASSIGNED, "completed");
        this.state = RequestState.COMPLETED;
    }

    public void markCancelled() {
        requireState(RequestState.PENDING, "cancelled");
        this.state = RequestState.CANCELLED;
    }

    private void requireState(RequestState required, String action) {
        if (state != required) {
            throw new IllegalStateException("Illegal transition: " + id + " is " + state
                    + ", but it must be " + required + " to be " + action);
        }
    }


    static void main(String[] args) {

        Request routine = new Request("R1", "C", "P1", 1L, 0, RequestType.ROUTINE);
        Request routine1 = new Request("R2", "A", "P2", 2L, 0, RequestType.ROUTINE);
        Request routine2 = new Request("R3", "B", "P3", 3L, 0, RequestType.ROUTINE);
        Request routine3 = new Request("R3", "B", "P3", 4L, 0, RequestType.ROUTINE);

        PackageTree packageTree = new PackageTree();
        packageTree.insert(new Package("P2", "B"));
        packageTree.insert(new Package("P1", "root"));
        packageTree.insert(new Package("P4", "B"));
        //packageTree.insert(new Package("P3", "B"));


        System.out.println(packageTree.findById("P3"));
        System.out.println(packageTree.findById("P4"));
        System.out.println(packageTree.deleteById("P2"));

        CampusGraph graph = new CampusGraph();
        graph.addVertex("A");
        graph.addVertex("B");
        graph.addVertex("C");

        graph.addRoad("A", "B", 2);
        graph.addRoad("B", "C", 3);
        graph.addRoad("A", "C", 8);

        Route route = graph.shortestRoute("A", "C");
        if (route != null) {
            System.out.println(route.path());
            System.out.println(route.travelTime());
        }

    }
}
