# User guide

## Launch

Build COREX with Java 21 and Maven using the [README](../README.md). Start the shaded JAR. If a portable Windows image has been built, keep its folder intact and launch COREX.exe. Learning tools operate offline.

## Instruction lab

Select one of the ten instruction buttons. Adjust the visible numeric controls for starting ACC, mailbox address, mailbox data or input when the chosen instruction uses them. Replay loads that isolated example.

- **Run / Pause** begins or stops animated execution.
- **Microstep** advances one transfer.
- **Instruction** advances to the next completed instruction.
- **Previous** restores the preceding state.
- **Reset** restores the original example.
- **Show details** expands register, memory and instruction history information.

The datapath highlights relevant registers, active memory addresses, bus activity and control signals. For an ADD example with ACC 20 and mailbox 90 containing 7, the completed instruction should produce ACC 27.

## CPU timing

Enter an instruction count for each class, CPI for CPU A and B, and frequency in GHz. Calculate summarizes total cycles, average CPI, CPU execution time, relative performance and equal-runtime frequency. These results use your entered model assumptions.

## Measured benchmarking

Set the number of warm-ups, trials and passes per trial and select Benchmark. The worker processes addition, multiplication, division, logarithm, subtraction, square root and power. Review the timing and validation table. The chart can show median or mean pass time, mean time per element or throughput. Use Cancel to end work.

The values measure Java array workloads. The JVM compiler, warm-up and scheduling can change results. Repeat the same configuration before making comparisons.

## Settings

Use the appearance switch to change themes. The application stores preferences in a local settings JSON file. Current navigation excludes program building, cache and pipeline tools pending further development.

