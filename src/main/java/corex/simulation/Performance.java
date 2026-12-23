package corex.simulation;

import java.util.Arrays;

public final class Performance {
    private Performance() {}
    public record Result(long instructions, double cycles, double cpi, double seconds, double throughput) {}

    public static Result calculate(long[] counts, double[] cpis, double ghz) {
        if (counts.length != cpis.length || counts.length == 0 || !Double.isFinite(ghz) || ghz <= 0) {
            throw new IllegalArgumentException("Enter matching instruction classes and a positive clock rate.");
        }
        long total = 0; double cycles = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] < 0 || !Double.isFinite(cpis[i]) || cpis[i] <= 0) throw new IllegalArgumentException("Counts must be nonnegative and CPI positive.");
            total = Math.addExact(total,counts[i]);
            cycles += counts[i] * cpis[i];
        }
        if (total == 0 || !Double.isFinite(cycles)) throw new IllegalArgumentException("Enter a valid nonempty workload.");
        double seconds = cycles / (ghz * 1e9);
        return new Result(total, cycles, cycles/total, seconds, total/seconds);
    }
}
