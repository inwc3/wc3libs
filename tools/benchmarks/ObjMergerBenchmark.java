import com.sun.management.ThreadMXBean;
import net.moonlightflower.wc3libs.app.ObjMerger;
import net.moonlightflower.wc3libs.app.objMerge.BundledGameData;
import net.moonlightflower.wc3libs.app.objMerge.GameData;
import net.moonlightflower.wc3libs.app.objMerge.SlkTable;
import net.moonlightflower.wc3libs.bin.app.objMod.W3A;
import net.moonlightflower.wc3libs.slk.RawSLK;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Standalone benchmark for Java 25. Run from the repository root with its runtime classpath. */
public class ObjMergerBenchmark {
    private static final Path RESOURCES = Path.of("src/test/resources");
    private static final String ABILITY_DATA = "Units\\AbilityData.slk";
    private static final Path FOREST = RESOURCES.resolve("wc3data/Map/Forest_Defense_0.18w.w3x");
    private static volatile Object sink;

    @FunctionalInterface
    private interface Operation {
        Object run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 4) {
            throw new IllegalArgumentException("Usage: ObjMergerBenchmark <castle|small|forest|forest-write|slk-parse|slk-roundtrip|raw-slk> [warmup ms] [sample ms] [samples]");
        }
        String workload = args[0];
        long warmupMillis = args.length >= 2 ? Long.parseLong(args[1]) : 3000;
        long sampleMillis = args.length >= 3 ? Long.parseLong(args[2]) : 700;
        int samples = args.length >= 4 ? Integer.parseInt(args[3]) : 6;

        byte[] slk = workload.startsWith("slk-") ? BundledGameData.custom().read(ABILITY_DATA) : null;
        Path mapCopy = workload.equals("forest-write") ? Files.createTempFile("wc3libs-benchmark-", ".w3x") : null;
        try {
            Operation op = switch (workload) {
                case "castle" -> merger("war3map_cfde.w3a");
                case "small" -> merger("war3map_format3.w3a");
                case "forest" -> () -> ObjMerger.ofMap(FOREST.toFile()).merge();
                case "forest-write" -> () -> {
                    Files.copy(FOREST, mapCopy, StandardCopyOption.REPLACE_EXISTING);
                    ObjMerger.Result result = ObjMerger.ofMap(mapCopy.toFile()).merge();
                    result.writeToMap(mapCopy.toFile());
                    return result;
                };
                case "slk-parse" -> () -> SlkTable.parse(slk);
                case "slk-roundtrip" -> () -> SlkTable.parse(slk).toBytes();
                case "raw-slk" -> () -> new RawSLK(RESOURCES.resolve("wc3data/Units/AbilityData.slk").toFile());
                default -> throw new IllegalArgumentException("Unknown workload " + workload);
            };
            long start = System.nanoTime();
            Object first = op.run();
            double firstMillis = (System.nanoTime() - start) / 1e6;
            System.out.printf(Locale.ROOT, "workload=%s java=%s first=%.3f ms digest=%s%n",
                workload, Runtime.version(), firstMillis, digest(first));
            if (warmupMillis > 0) measure(op, warmupMillis);
            for (int i = 0; i < samples; i++) measure(op, sampleMillis);
        } finally {
            if (mapCopy != null) Files.deleteIfExists(mapCopy);
        }
    }

    private static Operation merger(String name) throws Exception {
        W3A abilities = new W3A(RESOURCES.resolve("wc3data/W3A").resolve(name).toFile());
        GameData data = BundledGameData.custom();
        return () -> {
            ObjMerger merger = new ObjMerger(data);
            merger.add(abilities);
            return merger.merge();
        };
    }

    private static void measure(Operation op, long millis) throws Exception {
        var thread = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long bytesBefore = thread.getCurrentThreadAllocatedBytes();
        long cpuBefore = thread.getCurrentThreadCpuTime();
        long start = System.nanoTime();
        long deadline = start + millis * 1_000_000;
        long elapsed;
        int operations = 0;
        do {
            sink = op.run();
            operations++;
            elapsed = System.nanoTime();
        } while (elapsed < deadline);
        double cpuMillisPerOp = cpuBefore < 0 ? Double.NaN
            : (thread.getCurrentThreadCpuTime() - cpuBefore) / 1e6 / operations;
        long bytes = thread.getCurrentThreadAllocatedBytes() - bytesBefore;
        System.out.printf(Locale.ROOT, "%d ops %.3f ms/op %.3f MiB/op %.3f CPU-ms/op%n",
            operations, (elapsed - start) / 1e6 / operations, bytes / 1048576.0 / operations,
            cpuMillisPerOp);
    }

    private static String digest(Object output) throws Exception {
        MessageDigest hash = MessageDigest.getInstance("SHA-256");
        switch (output) {
            case ObjMerger.Result result -> {
                for (Map.Entry<String, byte[]> file : result.getFiles().entrySet()) {
                    update(hash, file.getKey());
                    hash.update(file.getValue());
                }
                for (String path : result.getRemovedFiles()) update(hash, path);
                for (Map.Entry<?, List<String>> entry : result.getReport().getMerged().entrySet()) {
                    update(hash, entry.getKey().toString());
                    for (String id : entry.getValue()) update(hash, id);
                }
                result.getReport().getSkipped().forEach(skipped -> update(hash, skipped.toString()));
                update(hash, result.getReport().toString());
            }
            case SlkTable table -> hash.update(table.toBytes());
            case byte[] bytes -> hash.update(bytes);
            case RawSLK table -> {
                for (var entry : table.getObjs().entrySet()) {
                    update(hash, entry.getKey().toString());
                    for (var cell : entry.getValue().getVals().entrySet()) {
                        update(hash, cell.getKey().toString());
                        if (cell.getValue() != null) update(hash, cell.getValue().getClass().getName());
                        update(hash, String.valueOf(cell.getValue()));
                    }
                }
            }
            default -> throw new IllegalArgumentException("Unexpected output " + output.getClass());
        }
        return HexFormat.of().formatHex(hash.digest());
    }

    private static void update(MessageDigest hash, String value) {
        hash.update(value.getBytes(StandardCharsets.UTF_8));
        hash.update((byte) 0);
    }
}
