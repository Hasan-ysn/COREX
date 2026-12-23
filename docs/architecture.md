# COREX architecture

COREX uses a Java 21 desktop architecture with independent simulation engines and a Swing presentation layer. FlatLaf provides the two themes and Java2D renders the instructional graphics. The V1.5 workspace registers Dashboard, Instruction Lab, CPU Timing, Measured Benchmarking and Settings.

## Main design

```mermaid
flowchart TD
    A[CorexApp] --> B[MainFrame]
    B --> C[LmcWorkspace]
    C --> D[InstructionLabPanel]
    D --> E[LmcMachine]
    E --> F[Immutable snapshots and transfers]
    F --> G[CpuPanel and ProcessorDiagram]
    B --> H[PerformancePanel]
    H --> I[Performance]
    B --> J[BenchmarkPanel]
    J --> K[Benchmark worker]
    K --> L[Trial statistics]
    L --> M[BenchmarkChart]
    B --> N[Settings]
```

| Package | Role |
| --- | --- |
| corex.app | Startup, theme installation and smoke-mode entry |
| corex.ui | Navigation, learning panels, playback controls and chart presentation |
| corex.ui.visual | Animated datapath and other visual components |
| corex.simulation | LMC machine, earlier architecture engines and performance calculation |
| corex.education | Predefined educational examples |
| corex.persistence | JSON settings in the local application-data directory |

## Instruction state

The LMC machine stores 100 shared decimal mailboxes, PC, MAR, MDR, IR, ACC, IOR, input/output collections, current phase and state history. It recognizes ADD, SUB, STO, LDA, BR, BRZ, BRP, INP, OUT and COB.

An instruction has a one-digit opcode and a two-digit operand for memory-addressing instructions. The CPU moves through explicit transfers, including selecting instruction memory, reading a word, loading the instruction register, decoding, reading an operand where required, then executing and storing or branching. The educational convention increments PC at completion of an ordinary instruction. Transfers produce a phase, description, active nodes, source, destination and signal. Reverse stepping restores the preceding snapshot. UI timers invoke engine steps on the Swing event-dispatch thread.

## CPU performance tools

Performance calculates total cycles as the sum of count × CPI, average CPI as cycles divided by instruction count and execution time as cycles divided by clock frequency. Comparison between CPUs uses relative execution-time ratios.

The benchmark runs independently on a SwingWorker and measures actual Java code using a monotonic timer. It operates on 1,000-element input/output arrays, with warm-ups followed by configured trials and passes. Results include median, mean, minimum, maximum, per-element time, throughput and a validation flag. Both chart and table use the same results.

## Earlier modules

The codebase retains pipeline and cache models, the prior block-based assembler workflow, and other simulation code from earlier versions. They do not appear in V1.5 navigation. Program Builder and Program Simulation were removed after reported functional problems. Cache redesign is deferred. Any future reintroduction requires renewed UI and model validation.

