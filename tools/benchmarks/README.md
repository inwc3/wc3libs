# ObjMerger and SLK benchmark

Use Java 25 and run from the repository root.

```sh
./gradlew jar -I tools/benchmarks/runtime-classpath.gradle writeBenchmarkClasspath
java -Xms256m -Xmx1g -XX:+UseG1GC \
  -cp "build/libs/wc3libs-2.0.0-SNAPSHOT.jar:$(cat build/benchmark-classpath.txt)" \
  tools/benchmarks/ObjMergerBenchmark.java castle 3000 700 6
```

On Windows, use `gradlew.bat`, read the classpath with `Get-Content -Raw`, and join the jar and dependencies with a semicolon. For a comparison, save the jars built from both revisions and alternate separate JVM runs. Use the same heap, warmup, sample duration and count on both.

- `castle` and `small` copy and merge the Castle Fight and smaller version 3 ability fixtures over bundled custom data.
- `forest` opens and merges the Forest Defense map. `forest-write` also copies the input to a temporary file and writes the merge back.
- `slk-parse` and `slk-roundtrip` parse and optionally serialize the bundled custom AbilityData table.
- `raw-slk` loads the separate AbilityData test fixture through the public generic SLK reader.

The digest covers ordered merge results and report data, serialized table bytes, or generic SLK cell values and their types. The first call is timed separately. Discard the first measurement window after it when warmup is enabled. The remaining windows report mean wall time, calling-thread allocation, and calling-thread CPU time per operation. Profile separately by adding `-XX:StartFlightRecording=filename=build/objmerger.jfr,settings=profile` before `-cp`.
