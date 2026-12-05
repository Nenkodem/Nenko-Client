Run cd nenko-client/nenko-client && gradle build
Starting a Gradle Daemon (subsequent builds will be faster)

> Configure project :
Fabric Loom: 1.14.10

Cannot remap modifiers because it does not exists in any of the targets [] or their parents.
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:14: error: package pl.nenko.client.waypoint does not exist

> Task :compileJava
import pl.nenko.client.waypoint.Waypoint;
                               ^
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:35: error: cannot find symbol
    private final List<Waypoint> all = new ArrayList<>();
                       ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:115: error: cannot find symbol
    public List<Waypoint> forWorld() {
                ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:127: error: cannot find symbol
    public Waypoint addHere() {
           ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:142: error: cannot find symbol
    public void remove(Waypoint waypoint) {
                       ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:208: error: cannot find symbol
    private void drawMarker(GuiGraphics graphics, Waypoint waypoint, int sx, int sy, double distance) {
                                                  ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:71: error: cannot find symbol
            Waypoint[] loaded = GSON.fromJson(reader, Waypoint[].class);
            ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:71: error: cannot find symbol
            Waypoint[] loaded = GSON.fromJson(reader, Waypoint[].class);
                                                      ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:73: error: cannot find symbol
                for (Waypoint waypoint : loaded) {
                     ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:86: error: cannot find symbol
            GSON.toJson(all.toArray(new Waypoint[0]), writer);
                                        ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:117: error: cannot find symbol
        List<Waypoint> result = new ArrayList<>();
             ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:118: error: cannot find symbol
        for (Waypoint waypoint : all) {
             ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:128: error: cannot find symbol
        Waypoint waypoint = new Waypoint();
        ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:128: error: cannot find symbol
        Waypoint waypoint = new Waypoint();
                                ^
  symbol:   class Waypoint
  location: class WaypointModule
/home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:182: error: cannot find symbol
        for (Waypoint waypoint : all) {
             ^
  symbol:   class Waypoint
  location: class WaypointModule
15 errors

> Task :compileJava FAILED
gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run-1796485301258.json


FAILURE: Build failed with an exception.
[Incubating] Problems report is available at: file:///home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/build/reports/problems/problems-report.html


* What went wrong:
Execution failed for task ':compileJava' (registered by plugin class 'org.gradle.api.plugins.JavaBasePlugin').
> Compilation failed; see the compiler output below.
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:14: error: package pl.nenko.client.waypoint does not exist
  import pl.nenko.client.waypoint.Waypoint;
                                 ^
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:35: error: cannot find symbol
      private final List<Waypoint> all = new ArrayList<>();
                         ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:115: error: cannot find symbol
      public List<Waypoint> forWorld() {
                  ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:127: error: cannot find symbol
      public Waypoint addHere() {
             ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:142: error: cannot find symbol
      public void remove(Waypoint waypoint) {
                         ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:208: error: cannot find symbol
      private void drawMarker(GuiGraphics graphics, Waypoint waypoint, int sx, int sy, double distance) {
                                                    ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:71: error: cannot find symbol
              Waypoint[] loaded = GSON.fromJson(reader, Waypoint[].class);
              ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:71: error: cannot find symbol
              Waypoint[] loaded = GSON.fromJson(reader, Waypoint[].class);
                                                        ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:73: error: cannot find symbol
                  for (Waypoint waypoint : loaded) {
                       ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:86: error: cannot find symbol
              GSON.toJson(all.toArray(new Waypoint[0]), writer);
                                          ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:117: error: cannot find symbol
          List<Waypoint> result = new ArrayList<>();
               ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:118: error: cannot find symbol
          for (Waypoint waypoint : all) {
               ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:128: error: cannot find symbol
          Waypoint waypoint = new Waypoint();
          ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:128: error: cannot find symbol
          Waypoint waypoint = new Waypoint();
                                  ^
    symbol:   class Waypoint
    location: class WaypointModule
  /home/runner/work/Nenko-Client/Nenko-Client/nenko-client/nenko-client/src/main/java/pl/nenko/client/module/impl/WaypointModule.java:182: error: cannot find symbol
          for (Waypoint waypoint : all) {
               ^
    symbol:   class Waypoint
    location: class WaypointModule
  15 errors

* Try:
> Check your code and dependencies to fix the compilation error(s)
> Run with --scan to get full insights from a Build Scan (powered by Develocity).

BUILD FAILED in 38s
Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.9.3/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.
1 actionable task: 1 executed
Error: Process completed with exit code 1.
