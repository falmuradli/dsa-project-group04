package model;

import java.util.ArrayList;
import java.util.List;


public class Dispatcher {
    public static class Assignment {
        private final Request request;
        private final Vehicle vehicle;
        private final Route route;

        Assignment(Request request, Vehicle vehicle, Route route) {
            this.request = request;
            this.vehicle = vehicle;
            this.route = route;
        }

        public Request getRequest() {
            return request;
        }

        public Vehicle getVehicle() {
            return vehicle;
        }

        public Route getRoute() {
            return route;
        }

        @Override
        public String toString() {
            return "DISPATCH " + request.getId() + " -> " + vehicle.getId() + " route " + route;
        }
    }

    private static class Candidate {
        final Vehicle vehicle;
        final Route route;

        Candidate(Vehicle vehicle, Route route) {
            this.vehicle = vehicle;
            this.route = route;
        }
    }

    private final CampusGraph graph = new CampusGraph();
    private final PackageTree packages = new PackageTree();
    private final VehicleList vehicles = new VehicleList();
    private final RoutineQueue routineQueue = new RoutineQueue();
    private final EmergencyHeap emergencyHeap = new EmergencyHeap();
    private final List<Request> requests = new ArrayList<>();
    private long nextSequence =1;

    public void start() {
        graph.lock();
    }

    public void addVertex(String name) {
        requireId(name, "Building");
        graph.addVertex(name);
    }
    
    public void addRoad(String from, String to, int travelTime) {
       graph.addRoad(from, to, travelTime);

    }

    public void addVehicle(String id, String location, boolean canHandleRoutine, boolean canHandleEmergency) {
        requireId(id, "Vehicle");
        requireVertex(location);
        if (!canHandleRoutine && !canHandleEmergency) {
            throw new IllegalArgumentException("A vehicle needs at least one capability");
        }
        if (!vehicles.insert(new Vehicle(id, location, canHandleRoutine, canHandleEmergency))) {
            throw new IllegalArgumentException("Duplicate vehicle ID: " + id);
        }
    }

    public void addPackage(String id, String destination) {
        requireId(id, "Package");
        requireVertex(destination);
        if (!packages.insert(new Package(id, destination))) {
            throw new IllegalArgumentException("Duplicate package ID: " + id);
        }
    }

    public void addRoutineRequest(String id, String packageId) {
        requireId(id, "Request");
        requireId(packageId, "Package");
        if (findRequest(id) != null) {
            throw new IllegalArgumentException("Duplicate request ID: " + id);
        }
        Package parcel = packages.findById(packageId);
        if (parcel == null) {
            throw new IllegalArgumentException("Unknown package ID: " + packageId);
        }
        Request request = new Request(id, parcel.getDestination(), packageId, nextSequence++, 0, RequestType.ROUTINE);
        requests.add(request);
        routineQueue.enqueue(request);
    }

    public void addEmergencyRequest(String id, String destination, int urgency) {
        requireId(id, "Request");
        if (findRequest(id) != null) {
            throw new IllegalArgumentException("Duplicate request ID: " + id);
        }
        requireVertex(destination);
        if (urgency < 1 || urgency > 5) {
            throw new IllegalArgumentException("Urgency must be between 1 and 5");
        }
        Request request = new Request(id, destination, null, nextSequence++, urgency, RequestType.EMERGENCY);
        requests.add(request);
        emergencyHeap.insert(request);
    }

    public Assignment dispatch() {
        start();
        Request chosen = null;
        Candidate best = null;

        List<Request> skipped = new ArrayList<>();
        while (!emergencyHeap.isEmpty()) {
            Request emergency = emergencyHeap.removeHighest();
            Candidate candidate = findBestVehicle(emergency);
            if (candidate != null) {
                chosen = emergency;
                best = candidate;
                break;
            }
            skipped.add(emergency);
        }

        for (Request request : skipped) {
            emergencyHeap.insert(request);
        }

        if (chosen == null) {
            for (Request routine : routineQueue.toList()) {
                Candidate candidate = findBestVehicle(routine);
                if (candidate != null) {
                    chosen = routine;
                    best = candidate;
                    routineQueue.removeById(routine.getId());
                    break;
                }
            }
        }

        if (chosen == null) return null;

        chosen.markAssigned(best.vehicle.getId());
        vehicles.assign(best.vehicle.getId(), chosen.getId());
        return new Assignment(chosen, best.vehicle, best.route);
    }

    private Candidate findBestVehicle(Request request) {
        Candidate best = null;
        for (Vehicle vehicle : vehicles.toList()) {
            if (!vehicle.isAvailable() || !vehicle.canHandle(request.getType())) continue;

            Route route = graph.shortestRoute(vehicle.getLocation(), request.getDestination());
            if (route == null) continue;   // no road to the destination

            if (best == null
                    || route.getTravelTime() < best.route.getTravelTime()
                    || (route.getTravelTime() == best.route.getTravelTime() && vehicle.getId().compareTo(best.vehicle.getId()) < 0)) {
                best = new Candidate(vehicle, route);
            }
        }
        return best;
    }

    public Request complete(String requestId) {
        Request request = requireRequest(requestId);
        request.requireState(RequestState.ASSIGNED, "completed");
        Vehicle vehicle = vehicles.find(request.getAssignedVehicleId());
        if (vehicle == null || !requestId.equals(vehicle.getAssignedRequestId())
                || !vehicles.release(vehicle.getId(), request.getDestination())) {
            throw new IllegalStateException("No matching vehicle assignment for request " + requestId);
        }
        request.markCompleted();
        return request;
    }

    public Request cancel(String requestId) {
        Request request = requireRequest(requestId);
        request.markCancelled();                                          
        if (request.getType() == RequestType.ROUTINE) {
            routineQueue.removeById(requestId);
        } else {
            emergencyHeap.removeById(requestId);
        }
        return request;
    }

    public void deletePackage(String id) {
        requireId(id, "Package");
        if (packages.findById(id) == null) {
            throw new IllegalArgumentException("Unknown package ID: " + id);
        }
        for (Request request : requests) {
            boolean active = request.getState() == RequestState.PENDING || request.getState() == RequestState.ASSIGNED;
            if (active && id.equals(request.getPackageId())) {
                throw new IllegalStateException("Package " + id + " is used by " + request.getState()
                        + " request " + request.getId());
            }
        }
        packages.deleteById(id);
    }

    public void deleteVehicle(String id) {
        Vehicle vehicle = vehicles.find(id);
        if (vehicle == null) {
            throw new IllegalArgumentException("Unknown vehicle ID: " + id);
        }
        if (!vehicle.isAvailable()) {
            throw new IllegalStateException("Vehicle " + id + " is busy with " + vehicle.getAssignedRequestId());
        }
        vehicles.delete(id);
    }

     public Route route(String from, String to) {
        return graph.shortestRoute(from, to);
    }

     public List<Request> getRequests() {
        return new ArrayList<>(requests);
    }

    public List<Vehicle> getVehicles() {
        return vehicles.toList();
    }

    public List<Package> getPackages() {
        return packages.inOrder();
    }

    public CampusGraph getGraph() {
        return graph;
    }

    public PackageTree getPackageTree() {
        return packages;
    }

    public RoutineQueue getRoutineQueue() {
        return routineQueue;
    }

    public EmergencyHeap getEmergencyHeap() {
        return emergencyHeap;
    }

     private Request requireRequest(String id) {
        Request request = findRequest(id);
        if (request == null) {
            throw new IllegalArgumentException("Unknown request ID: " + id);
        }
        return request;
    }


    public Request findRequest(String id) {
        for (Request request : requests) {
            if (request.getId().equals(id)) return request;
        }
        return null;
    }

    private void requireVertex(String building) {
        if (building == null || !graph.hasVertex(building)) {
            throw new IllegalArgumentException("Unknown building: " + building);
        }
    }

    private void requireId(String id, String type) {
        if (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9_-]*")) {
            throw new IllegalArgumentException("Invalid " + type + " ID: " + id);
        }
    }
}
