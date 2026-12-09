# Group 04 Campus Service Dispatch

A deterministic command-driven simulation for routine deliveries and emergencies on a campus road map.

| Team member | Student ID | Contribution |
| --- | --- | --- |
| Faig Almuradli | 23168 | Package tree, routine queue, routing, and bonuses |
| Konul Abbasova | 20408 | Vehicle list, dispatcher, audit log, and interface |
| Maryam Aliyeva | 23162 | Emergency heap, request getters, and tests |

## Build, run, and test

Language: Java 21. Run from the project directory with JDK 21 or newer.

### Windows PowerShell

```powershell
$classes = Join-Path ([System.IO.Path]::GetTempPath()) ('clede-' + [guid]::NewGuid().ToString('N'))
javac --release 21 -d $classes (Get-ChildItem src -Recurse -Filter *.java).FullName
Get-Content sample.clede | java -cp $classes app.Main
foreach ($test in (Get-ChildItem src/test/java -Filter '*Test.java').BaseName) {
    java -cp $classes $test
    if ($LASTEXITCODE -ne 0) { throw "$test failed" }
}
```

### macOS or Linux

```sh
classes=$(mktemp -d)
find src -name '*.java' > "$classes/sources.txt"
javac --release 21 -d "$classes" @"$classes/sources.txt"
java -cp "$classes" app.Main < sample.clede
for test in src/test/java/*Test.java; do
    java -cp "$classes" "$(basename "$test" .java)" || exit 1
done
```

For an interactive session, after compiling, run this command in the same terminal. It works in PowerShell, macOS, and Linux:

```sh
java -cp "$classes" app.Main
```

The application reads one command per line. Blank lines and lines beginning with `#` are ignored. `EXIT`, `QUIT`, and end of input end the session.

The sample assigns `E1` to `V1` along `A-B-C-D` at cost 7. Cancellation of the assigned emergency produces an expected error. Completion leaves `V1` available at `D` and `R1` pending. The test suites exit with a nonzero status if an assertion fails.

## Commands

Command names and capability tokens are case-insensitive. IDs are case-sensitive. Building, vehicle, package, request, and window IDs start with an ASCII letter or digit and may also contain underscores and hyphens. Buildings, vehicles, and packages each have their own ID namespace. Vehicle and package IDs can be reused after deletion. Request IDs are unique across both request types for the entire session. Duplicate IDs and unknown references are rejected. Roads are undirected and may have parallel entries. Road times are integers from 0 to 2147483647.

| Command | Action |
| --- | --- |
| `ADD_VERTEX building` | Add a building before the map locks. |
| `ADD_ROAD from to time` | Add an undirected road between declared buildings before the map locks. |
| `START` | Lock the map. The first `DISPATCH` also locks it. |
| `ADD_VEHICLE id location capability` | Add an available vehicle. Capability is `ROUTINE`, `EMERGENCY`, or `BOTH`. |
| `DELETE_VEHICLE id` | Delete an available vehicle. |
| `ADD_PACKAGE id destination` | Add a ready package to the package BST. |
| `DELETE_PACKAGE id` | Delete a package with no pending or assigned request referencing it. |
| `ADD_ROUTINE requestId packageId` | Enqueue a request for an existing package's destination. |
| `ADD_EMERGENCY requestId destination urgency` | Enqueue an emergency with integer urgency 1 through 5. |
| `DISPATCH` | Assign one serviceable pending request, or report that no assignment is possible. |
| `COMPLETE requestId` | Complete an assigned request, move its vehicle to the destination, and free it. |
| `CANCEL requestId` | Cancel a pending request and remove it from its queue. |
| `SHOW_REQUESTS` | Show requests in arrival order with their states and assignment details. |
| `SHOW_VEHICLES` | Show vehicles with their locations, capabilities, and states. |
| `SHOW_PACKAGES` | Show packages and destinations in package ID order. |
| `SHOW_ROUTE from to` | Show a shortest route and total cost, or report that the destination is unreachable. |
| `SHOW_LOG` | Show prior command events in chronological order. |
| `EXIT` or `QUIT` | End the session. |

Dispatch tries emergencies in descending urgency and then ascending arrival sequence. If none is serviceable, it checks routine requests in FIFO order. Skipped requests retain their priority and arrival order. An available vehicle must have the right capability and a route to the destination. The shortest travel time wins, with a lexicographic vehicle ID tie-break. Dijkstra settles equal-distance vertices by lexicographic building ID and retains the first predecessor found at an equal cost. Completion releases the vehicle at the destination. A busy vehicle finishes its assignment before it can accept another.

Each executed or rejected command generates one numbered audit entry. Request sequence numbers increase independently as requests are accepted. Malformed commands report an error and processing continues.

## Claimed bonuses

Run each demonstration below in a fresh interactive session using the command above.

### B-3 — 0/1 package loading

`PLAN_LOAD vehicleId capacity [packageId:weight:value ...]` computes a loading plan for one routine-capable vehicle. Every candidate package must exist in the BST and can be selected once. Capacity, weight, and value are nonnegative integers. The dynamic program tracks the greatest value for each reachable total weight. It prefers lower weight on equal value and keeps the earlier candidate combination at the same weight and value. The result is a plan and leaves the simulation state intact.

```text
ADD_VERTEX A
ADD_VEHICLE V1 A BOTH
ADD_PACKAGE P1 A
ADD_PACKAGE P2 A
ADD_PACKAGE P3 A
PLAN_LOAD V1 50 P1:10:60 P2:20:100 P3:30:120
```

Expected selection is `[P2, P3]` with weight 50 and value 220. Run `PackageLoadingTest` for the bonus tests.

### B-4 — Greedy service windows

`PLAN_WINDOWS vehicleId [windowId:start:end ...]` selects the largest set of non-overlapping windows for one vehicle. Start and end times are integers with `0 <= start < end`. Intervals use the half-open convention `[start, end)`, so two windows can share an endpoint. Sort order is earliest finish, then earliest start, then lexicographic window ID. The result is a plan and leaves the simulation state intact.

```text
ADD_VERTEX A
ADD_VEHICLE V1 A BOTH
PLAN_WINDOWS V1 LONG:0:10 W3:6:9 W2:3:6 W1:0:3
```

Expected selection is `W1`, `W2`, and `W3`. Run `ServiceWindowsTest` for the bonus tests.
