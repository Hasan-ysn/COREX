# COREX

## Executive summary

COREX is an offline educational computer architecture application developed collaboratively by Hasan Yassin and Jawad Srour. Its V1.5 workspace provides an individual instruction lab, theoretical CPU timing and an actual Java arithmetic benchmark. The LMC engine makes instruction flow visible through reversible virtual register transfers, memory, buses and control signals. The performance tools demonstrate both formula-based and measured workloads. COREX remains an active development project with a focused current release and earlier modules at differing maturity. The sanitized portfolio source was compiled with Java 21 and passed the project's built-in GUI smoke routine.

## Background and objectives

Introductory computer organization often combines symbolic register names, abstract instruction-cycle descriptions and equations for processor performance. COREX offers interactive demonstrations where a learner can change starting values, inspect transfers, pause an execution and move backward in history. Its theoretical CPU timing feature allows comparison using instruction counts, CPI and clock rate, while its separate benchmark provides a real timing experiment. The project grew out of work on the CPU Performance Analyzer and extends that idea into a student learning workspace.

## Requirements and tools

The source is a Java 21 Maven application. Java Swing provides the desktop controls, Java2D draws the processor and charts, and FlatLaf 3.6 provides light and dark appearance. Gson 2.13.1 serializes preferences. JUnit Jupiter 5.11.4 supports the regression suite. Maven and its packaging plugins compile, test and produce a shaded JAR. A PowerShell script invokes jpackage to create a portable Windows x64 app image with a bundled Java runtime.

The archived V1.5 application is designed to run offline. The original release records show packaged Windows verification. A source build requires Maven dependencies and a Java 21 JDK. The staged compile used Java 21.0.11 and the previously packaged dependency JAR.

## Architecture and design

The application startup creates settings, installs a theme and opens MainFrame. The latter lazily instantiates pages in a CardLayout. In V1.5 the active pages are Dashboard, Instruction Lab, CPU Timing, Measured Benchmarking and Settings. The application separates presentation from deterministic Java state engines. Each engine defines its state and calculations, and the relevant Swing panel presents those results.

The LmcWorkspace creates the isolated instruction lab. InstructionLabPanel selects an instruction and sets up its initial mailbox and register values. The LmcMachine controls transfers, phase, instruction completion, fault status and history. CpuPanel handles playback and presents details, while ProcessorDiagram visualizes the state and transfer descriptions. Benchmarks use a SwingWorker so the UI can remain responsive during measurements.

## LMC instruction execution

The educational CPU uses 100 shared mailboxes numbered 00–99, each with a three-digit decimal word. Its register state includes the program counter PC, memory address MAR, memory data MDR, instruction register IR, accumulator ACC and input/output register IOR. The code recognizes ten instruction categories: ADD, SUB, STO, LDA, BR, BRZ, BRP, INP, OUT and COB. Its program assembler and earlier program execution infrastructure remain in source, but the V1.5 active workspace focuses on isolated instruction demonstrations.

During fetch, a register transfer selects the current program address and reads the instruction word into memory data and instruction registers. Decode identifies the operation. Operand instructions select and read memory, then update the accumulator or memory as appropriate. Branches update the next program counter according to their conditions. Input and output pass through IOR. The model advances PC at completion of ordinary instructions, following the selected teaching convention.

Each microoperation has a phase, an explanatory message, active components, direction and control signal. The engine records snapshots so reverse stepping restores registers, memory and input/output state together. This is a bounded teaching processor. Arithmetic or memory values outside supported decimal bounds produce explicit faults. Hardware resources, instruction timing and real register values are modeled concepts.

## CPU timing and benchmarking

The CPU timing calculator accepts instruction counts per class, CPI per class and frequency for two processors. It calculates total cycles as the sum of count multiplied by CPI, average CPI as total cycles divided by instruction count, and modeled execution time as total cycles divided by frequency. It reports relative performance and the clock frequency required for equal execution time.

The measured benchmark runs seven operations on arrays of 1,000 floats: addition, multiplication, division, natural logarithm, subtraction, square root and power. Positive inputs are generated using a fixed Java Random seed. The workload applies the selected operations over configurable warm-ups and timed passes. System.nanoTime supplies the monotonic time source. Results include median, mean, minimum and maximum time per pass, mean time per element, throughput and validation against double-precision reference expressions. A volatile observable consumes output values during the experiment.

The benchmark includes Java runtime and loop overhead. The fixed Java exponent is 2.0 and library/intrinsic optimizations can vary between JVM versions. This experiment is distinct from the theoretical timing calculator and from the native C benchmark that inspired the work.

## Development history and current scope

The original repository has tagged versions V1.0.0 through V1.5.0 and records development through distinct releases. V1.0 was the initial broad learning simulator. V1.1 refined the visual design and navigation. V1.2 combined register and control views in a focused LMC processor and introduced block-oriented program building and simulation. Several older modules were removed from the active workspace. V1.3 expanded the datapath and grouped detailed state and history. V1.4 offered independent learning pages and the comparison chart. V1.5 removed Program Builder and Program Simulation after reported functional issues and retained the three active learning tools.

Pipeline and cache simulation classes remain in source, as do the previous ALU, addressing, memory hierarchy, number system and practice modules. The current workspace does not register these panels. Cache redesign is deferred. Their existence does not establish complete V1.5 learning workflows.

## Testing and observed results

Archived V1.5 Surefire reports record 10 ArchitectureTest, five LmcMachineTest and seven LmcProgramTest methods passing, with zero failures, errors or skipped tests. The original release test report also describes a packaged Windows launcher smoke that rendered five pages in both themes.

The portfolio copy recompiled the Java 21 application sources against the original shaded dependency JAR after removing student identification numbers from the credits display. The built-in GUI smoke routine then executed using the newly compiled classes and current resources. It initialized all five pages in both themes, verified ten individual instruction demonstrations, exercised expandable details, benchmark page flow and theme contrast, produced ten screenshot files and exited with code 0. The included screenshots were captured from this verification run. Full independent Maven testing was unavailable because the matching build dependencies were missing from the local Maven cache. This limitation is reflected in the source build documentation.

A benchmark screenshot from the staged smoke run illustrates valid results for all seven operations. Its trial times vary considerably across operations, and JVM optimization, compilation state, system load, warm-up and measurement overhead affect the outcome. It serves as evidence of the measured workflow. It does not establish processor-specific instruction performance.

## Engineering challenges and solutions

The LMC uses explicit state and transfer records to make a repeated execution deterministic and reversible. Keeping the engine separate from Swing reduces the coupling between registers, graphical animation and input widgets. Background benchmark execution separates performance work from the main event-dispatch thread. Local JSON settings preserve appearance without requiring an online service.

The project deliberately reduced the visible learning surface in V1.5 when problems arose in program-level simulation. The portfolio records this change and retains the source for continued engineering work. For privacy, contributor names are preserved while student identification numbers are removed from the staged UI and previous original binaries, settings screenshots and academic materials remain outside the public source snapshot.

## Limitations and future development

COREX is an educational model of a constrained decimal computer. Its instruction transfers, data bounds and memory layout follow teaching conventions. It does not emulate a commercial CPU microarchitecture. The cache and pipeline engines are earlier source implementations rather than current end-user tools. Program simulation requires functional correction before reintroduction.

Future work includes confirming a fresh Maven and packaged-build regression with all dependencies, redesigning cache visualization, validating the older pipeline workflow, and resolving program builder and simulation issues before exposing those pages. Further performance studies can use controlled repeated experiments and record raw measured results across JVMs.

## Conclusion

COREX combines a visible instruction datapath, modeled performance calculation and measured Java workloads in a focused desktop learning interface. The archived V1.5 tests and freshly compiled smoke run support the current learning workspace. The project continues to evolve and the present documentation clearly describes the withdrawn modules and remaining work.

## References

- COREX V1.5 source and original development changelog, architecture and test report.
- Original V1.5 Surefire reports for ArchitectureTest, LmcMachineTest and LmcProgramTest.
- Project academic background identifies Irv Englander, The Architecture of Computer Hardware, Systems Software and Networking, fifth edition, Wiley.
- Project dependency notices for FlatLaf, Gson and the bundled Java runtime.

