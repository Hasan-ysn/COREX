package corex.simulation;

import java.util.*;
import java.util.function.BooleanSupplier;

/** Measures complete Java floating-point array workloads with a monotonic timer. */
public final class Benchmark {
    public enum Operation { ADD, MULTIPLY, DIVIDE, LOG, SUBTRACT, SQRT, POWER }
    public record Result(Operation operation, double medianNs, double meanNs, double minNs,
                         double maxNs, double nsPerElement, double elementsPerSecond, boolean valid) {}
    private static volatile float observable;
    private Benchmark() {}
    public static List<Result> run(int warmups, int trials, int passes, BooleanSupplier cancelled) {
        if (warmups < 0 || trials < 1 || trials > 30 || passes < 1 || passes > 100000) {
            throw new IllegalArgumentException("Warm-ups ≥ 0, trials 1–30 and passes 1–100000.");
        }
        var random = new Random(380);
        float[] input = new float[1000], output = new float[1000];
        for (int i=0;i<input.length;i++) input[i] = .1f + 9.9f * random.nextFloat();
        var result = new ArrayList<Result>();
        for (Operation operation : Operation.values()) {
            for (int j=0;j<warmups;j++) {
                if(cancelled.getAsBoolean()) return result;
                apply(operation,input,output);
                observable = output[j % 1000];
            }
            double[] samples = new double[trials];
            for (int trial=0;trial<trials;trial++) {
                long start = System.nanoTime();
                for (int pass=0;pass<passes;pass++) {
                    if (cancelled.getAsBoolean()) return result;
                    apply(operation,input,output);
                    observable = output[pass % 1000];
                }
                samples[trial] = (System.nanoTime() - start) / (double) passes;
            }
            boolean valid = true;
            for(int i=0;i<input.length;i++) {
                double reference = switch(operation) {
                    case ADD -> input[i]+5.0; case MULTIPLY -> input[i]*5.0; case DIVIDE -> input[i]/5.0;
                    case LOG -> Math.log(input[i]); case SUBTRACT -> input[i]-5.0;
                    case SQRT -> Math.sqrt(input[i]); case POWER -> Math.pow(input[i],2);
                };
                valid &= Float.isFinite(output[i]) && Math.abs(output[i]-reference) <= 1e-5*Math.max(1,Math.abs(reference));
            }
            Arrays.sort(samples);
            double median = (samples[(trials-1)/2] + samples[trials/2])/2;
            double mean = Arrays.stream(samples).average().orElseThrow();
            result.add(new Result(operation, median, mean, samples[0], samples[trials-1], mean/1000, 1e12/median, valid));
        }
        return List.copyOf(result);
    }
    private static void apply(Operation operation,float[] a,float[] b) {
        switch(operation) {
            case ADD -> { for(int i=0;i<a.length;i++) b[i]=a[i]+5f; }
            case MULTIPLY -> { for(int i=0;i<a.length;i++) b[i]=a[i]*5f; }
            case DIVIDE -> { for(int i=0;i<a.length;i++) b[i]=a[i]/5f; }
            case LOG -> { for(int i=0;i<a.length;i++) b[i]=(float)Math.log(a[i]); }
            case SUBTRACT -> { for(int i=0;i<a.length;i++) b[i]=a[i]-5f; }
            case SQRT -> { for(int i=0;i<a.length;i++) b[i]=(float)Math.sqrt(a[i]); }
            case POWER -> { for(int i=0;i<a.length;i++) b[i]=(float)Math.pow(a[i],2); }
        }
    }
}
