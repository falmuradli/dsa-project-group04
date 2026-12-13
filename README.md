# Group 04 Campus Service Dispatch

A deterministic command-driven simulation for routine deliveries and emergencies on a campus road map.

| Team member | Student ID | Contribution |
| --- | --- | --- |
| Faig Almuradli | 23168 | Package tree, routine queue, routing, and bonuses |
| Konul Abbasova | 20408 | Vehicle list, dispatcher, audit log, and interface |
| Maryam Aliyeva | 23162 | Emergency heap, request getters, and tests |

## Build, run, and test

The project uses **Java 21**. Run these commands from the project folder with JDK 21 or newer.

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

Enter one command per line. Command names and capability values are case-insensitive. IDs are case-sensitive and must start with an ASCII letter or digit. The remaining characters may be ASCII letters, digits, underscores, or hyphens. Duplicate IDs in use and unknown references produce errors. Vehicle and package IDs can be reused after deletion. Request IDs cannot be reused during a session. Invalid commands show an error, and the program keeps running.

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

## Claimed bonuses

### B-3 - 0/1 package loading

`PLAN_LOAD vehicleId capacity [packageId:weight:value ...]` uses dynamic programming to find the highest-value load that fits in a vehicle that can handle routine deliveries. Each package must already exist and can be selected only once. Capacity, weight, and value must be nonnegative integers. If two loads have the same value, the lighter one wins. If both weights are equal, the earlier combination wins. The command displays the plan without changing the simulation.
```text
ADD_VERTEX A
ADD_VEHICLE V1 A BOTH
ADD_PACKAGE P1 A
ADD_PACKAGE P2 A
ADD_PACKAGE P3 A
PLAN_LOAD V1 50 P1:10:60 P2:20:100 P3:30:120
```

Expected selection is `[P2, P3]` with weight 50 and value 220. Run `PackageLoadingTest` for the bonus tests.

### B-4 - Greedy service windows

`PLAN_WINDOWS vehicleId [windowId:start:end ...]` finds the most service windows one vehicle can take without overlap. Times must be whole numbers with 0 <= start < end. A window can start as soon as the previous one ends. The command picks the window that ends earliest. Ties are broken by earlier start time, then by window ID in lexicographic order. It shows the plan without changing the simulation

```text
ADD_VERTEX A
ADD_VEHICLE V1 A BOTH
PLAN_WINDOWS V1 LONG:0:10 W3:6:9 W2:3:6 W1:0:3
```

Expected selection is `W1`, `W2`, and `W3`. Run `ServiceWindowsTest` for the bonus tests.
