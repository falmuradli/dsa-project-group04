package app;

import model.AuditLog;
import model.Dispatcher;
import model.Package;
import model.PackageLoading;
import model.Request;
import model.RequestType;
import model.Route;
import model.ServiceWindows;
import model.Vehicle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CommandProcessor {
    private final Dispatcher dispatcher = new Dispatcher();
    private final AuditLog log = new AuditLog();
    private boolean exitRequested;
    private String note;

    public boolean isExitRequested() {
        return exitRequested;
    }

    public Dispatcher getDispatcher() {
        return dispatcher;
    }

    public AuditLog getLog() {
        return log;
    }

     public String execute(String line) {
        String text = line == null ? "" : line.trim();
        if (text.isEmpty() || text.startsWith("#")) return null;

        String[] t = text.split("\\s+");
        String command = t[0].toUpperCase(Locale.ROOT);
        note = "CMD " + text;
        try {
            String output = run(command, t);
            log.append(note);
            return output;
        } catch (IllegalArgumentException | IllegalStateException e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            log.append("ERROR " + text + " : " + message);
            return "ERROR: " + message;
        } catch (RuntimeException e) { 
            log.append("ERROR " + text + " : unexpected " + e.getClass().getSimpleName());
            return "ERROR: unexpected failure (" + e.getClass().getSimpleName() + ")";
        }
    }

    private String run(String command,String[] t){
        switch (command) {
            case "ADD_VERTEX":
                args(t, 1, "ADD_VERTEX <building>");
                dispatcher.addVertex(t[1]);
                return "Building "+t[1]+" added.";
            case "ADD_ROAD":
                args(t, 3, "ADD_ROAD <from> <to> <travelTime>");
                dispatcher.addRoad(t[1], t[2], integer(t[3], "travel time"));
                return "Road " + t[1] + " - " + t[2] + " (" + t[3] + ") added.";
            case "START":
                args(t, 0, "START");
                dispatcher.start();
                return "Map locked.";
            case "ADD_VEHICLE":
                args(t, 3, "ADD_VEHICLE <id> <location> <ROUTINE|EMERGENCY|BOTH>");
                addVehicle(t);
                return "Vehicle " + t[1] + " added at " + t[2] + ".";
            case "ADD_PACKAGE":
                args(t, 2, "ADD_PACKAGE <id> <destination>");
                dispatcher.addPackage(t[1], t[2]);
                return "Package " + t[1] + " added.";
            case "ADD_ROUTINE":
                args(t, 2, "ADD_ROUTINE <requestId> <packageId>");
                dispatcher.addRoutineRequest(t[1], t[2]);
                return "Routine request " + t[1] + " is PENDING.";
            case "ADD_EMERGENCY":
                args(t, 3, "ADD_EMERGENCY <requestId> <destination> <urgency 1-5>");
                dispatcher.addEmergencyRequest(t[1], t[2], integer(t[3], "urgency"));
                return "Emergency request " + t[1] + " is PENDING.";
            case "DISPATCH":
                args(t, 0, "DISPATCH");
                return dispatch();
            case "COMPLETE":
                args(t, 1, "COMPLETE <requestId>");
                return complete(t[1]);
            case "CANCEL":
                args(t, 1, "CANCEL <requestId>");
                dispatcher.cancel(t[1]);
                note = "CANCEL " + t[1];
                return "Request " + t[1] + " cancelled.";
            case "DELETE_VEHICLE":
                args(t, 1, "DELETE_VEHICLE <id>");
                dispatcher.deleteVehicle(t[1]);
                return "Vehicle " + t[1] + " deleted.";
            case "DELETE_PACKAGE":
                args(t, 1, "DELETE_PACKAGE <id>");
                dispatcher.deletePackage(t[1]);
                return "Package " + t[1] + " deleted.";
            case "SHOW_REQUESTS":
                args(t, 0, "SHOW_REQUESTS");
                return showRequests();
            case "SHOW_VEHICLES":
                args(t, 0, "SHOW_VEHICLES");
                return showVehicles();
            case "SHOW_PACKAGES":
                args(t, 0, "SHOW_PACKAGES");
                return showPackages();
            case "SHOW_ROUTE":
                args(t, 2, "SHOW_ROUTE <from> <to>");
                return showRoute(t[1], t[2]);
            case "SHOW_LOG":
                args(t, 0, "SHOW_LOG");
                return showLog();
            case "PLAN_LOAD":
                return planLoad(t);
            case "PLAN_WINDOWS":
                return planWindows(t);
            case "EXIT":
            case "QUIT":
                args(t, 0, command);
                exitRequested = true;
                return "Bye.";
            default:
                throw new IllegalArgumentException("Unknown command '" + t[0] + "'. See README.md for the command list.");
        }
    }

    private void addVehicle(String[] t) {
        String caps = t[3].toUpperCase(Locale.ROOT);
        boolean routine;
        boolean emergency;
        switch (caps) {
            case "ROUTINE": routine = true; emergency = false; break;
            case "EMERGENCY": routine = false; emergency = true; break;
            case "BOTH": routine = true; emergency = true; break;
            default:
                throw new IllegalArgumentException("Capability must be ROUTINE, EMERGENCY or BOTH, got '" + t[3] + "'");
        }
        dispatcher.addVehicle(t[1], t[2], routine, emergency);
    }

    private String dispatch() {
        Dispatcher.Assignment a = dispatcher.dispatch();
        if (a == null) {
            note = "DISPATCH no assignment possible";
            return "No assignment possible.";
        }
        String text = "DISPATCH " + a.getRequest().getId() + " -> " + a.getVehicle().getId()
                + " route " + String.join("-", a.getRoute().getPath()) + " cost " + a.getRoute().getTravelTime();
        note = text;
        return text;
    }

    private String complete(String requestId) {
        Request r = dispatcher.complete(requestId);
        String vehicleId = r.getAssignedVehicleId();
        String text = "COMPLETE " + requestId + ": vehicle " + vehicleId + " now available at " + r.getDestination();
        note = text;
        return text;
    }

    private String showRequests() {
        List<Request> list = dispatcher.getRequests();
        if (list.isEmpty()) return "(no requests)";
        StringBuilder sb = new StringBuilder();
        for (Request r : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(r.getId()).append(' ').append(r.getType()).append(' ').append(r.getState())
              .append(" seq=").append(r.getArrivalSequence())
              .append(" dest=").append(r.getDestination());
            if (r.getType() == RequestType.EMERGENCY) sb.append(" urgency=").append(r.getUrgency());
            else sb.append(" package=").append(r.getPackageId());
            if (r.getAssignedVehicleId() != null) sb.append(" vehicle=").append(r.getAssignedVehicleId());
        }
        return sb.toString();
    }

    private String showVehicles() {
        List<Vehicle> list = dispatcher.getVehicles();
        if (list.isEmpty()) return "(no vehicles)";
        StringBuilder sb = new StringBuilder();
        for (Vehicle v : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(v);
        }
        return sb.toString();
    }

    private String showPackages() {
        List<Package> list = dispatcher.getPackages();
        if (list.isEmpty()) return "(no packages)";
        StringBuilder sb = new StringBuilder();
        for (Package p : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(p.getId()).append(" dest=").append(p.getDestination());
        }
        return sb.toString();
    }
    private String showRoute(String from, String to) {
        Route route = dispatcher.route(from, to);
        if (route == null) {
            note = "SHOW_ROUTE " + from + " " + to + " unreachable";
            return "No route from " + from + " to " + to + " (unreachable).";
        }
        return "Route " + String.join("-", route.getPath()) + " cost " + route.getTravelTime();
    }
    
    private String showLog() {
        StringBuilder sb = new StringBuilder();
        for (AuditLog.Entry e : log.toList()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(e);
        }
        return sb.length() == 0 ? "(log is empty)" : sb.toString();
    }

    private String planLoad(String[] tokens) {
        if (tokens.length < 3) {
            throw new IllegalArgumentException("Usage: PLAN_LOAD <vehicleId> <capacity> [packageId:weight:value ...]");
        }
        Vehicle vehicle = planningVehicle(tokens[1]);
        if (!vehicle.canHandle(RequestType.ROUTINE)) {
            throw new IllegalArgumentException("Vehicle cannot carry routine packages: " + vehicle.getId());
        }
        int capacity = integer(tokens[2], "capacity");
        List<PackageLoading.Option> packages = new ArrayList<>();
        for (int i = 3; i < tokens.length; i++) {
            String[] fields = planningFields(tokens[i], "packageId:weight:value");
            if (dispatcher.getPackageTree().findById(fields[0]) == null) {
                throw new IllegalArgumentException("Unknown package ID: " + fields[0]);
            }
            packages.add(new PackageLoading.Option(fields[0],
                    integer(fields[1], "weight"), integer(fields[2], "value")));
        }
        PackageLoading.Plan plan = PackageLoading.maximize(capacity, packages);
        return "Load " + vehicle.getId() + " packages=" + plan.packageIds()
                + " weight=" + plan.totalWeight() + "/" + capacity + " value=" + plan.totalValue();
    }

    private String planWindows(String[] tokens) {
        if (tokens.length < 2) {
            throw new IllegalArgumentException("Usage: PLAN_WINDOWS <vehicleId> [windowId:start:end ...]");
        }
        Vehicle vehicle = planningVehicle(tokens[1]);
        List<ServiceWindows.Window> windows = new ArrayList<>();
        for (int i = 2; i < tokens.length; i++) {
            String[] fields = planningFields(tokens[i], "windowId:start:end");
            if (!fields[0].matches("[A-Za-z0-9][A-Za-z0-9_-]*")) {
                throw new IllegalArgumentException("Invalid window ID: " + fields[0]);
            }
            windows.add(new ServiceWindows.Window(fields[0],
                    integer(fields[1], "start time"), integer(fields[2], "end time")));
        }
        List<ServiceWindows.Window> selected = ServiceWindows.select(windows);
        return "Windows " + vehicle.getId() + " " + selected.stream()
                .map(window -> window.id() + "[" + window.start() + "," + window.end() + ")")
                .toList() + " count=" + selected.size();
    }

    private Vehicle planningVehicle(String id) {
        for (Vehicle vehicle : dispatcher.getVehicles()) {
            if (vehicle.getId().equals(id)) return vehicle;
        }
        throw new IllegalArgumentException("Unknown vehicle ID: " + id);
    }

    private static String[] planningFields(String token, String format) {
        String[] fields = token.split(":", -1);
        if (fields.length != 3) {
            throw new IllegalArgumentException("Expected " + format + ", got '" + token + "'");
        }
        return fields;
    }

    private static void args(String[] t, int expected, String usage) {
        if (t.length - 1 != expected) {
            throw new IllegalArgumentException("Wrong number of arguments. Usage: " + usage);
        }
    }
    private static int integer(String s, String what) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + what + " '" + s + "': an integer is required");
        }
    }

}
