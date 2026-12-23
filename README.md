# COREX

An offline computer architecture learning application that turns a Little Man Computer instruction into a visible sequence of register transfers and control signals. COREX also contains a theoretical CPU timing calculator and a measured arithmetic benchmark.

**Status:** Active development — V1.5.0 is the focused instructional release. The current three learning tools have passed startup and functionality checks. Earlier expanded features remain in source at varying maturity and are not accessible from the current workspace.

![COREX instruction lab showing an operand moving through the datapath](assets/screenshots/instruction-lab.png)

## What's available in V1.5

| Tool | What students can explore |
| --- | --- |
| Instruction lab | Ten individual decimal LMC instructions, PC/MAR/MDR/IR/ACC/IOR, memory and bus transfers, play/pause, microstep, instruction step, reverse and reset |
| CPU timing | Calculate clock cycles, weighted CPI, execution time and relative processor performance from instruction counts and CPI |
| Measured benchmarking | Compare seven Java array workloads with trial statistics, output validation and an adjustable comparison chart |

The application also provides dark and light themes and local settings.

![Measured benchmarking page](assets/screenshots/measured-benchmarking.png)

## Architecture

```mermaid
flowchart LR
    A[Swing application] --> B[Instruction Lab]
    A --> C[CPU Timing]
    A --> D[Measured Benchmarking]
    B --> E[LMC state engine]
    E --> F[Reversible state history]
    E --> G[Java2D datapath]
    C --> H[Performance calculations]
    D --> I[Background benchmark worker]
    I --> J[Results chart and table]
```

The simulation uses an explicit, deterministic processor state with 100 three-digit decimal mailboxes and six virtual registers. The Java2D display receives register-transfer descriptions from the engine. Theoretical CPU timing is calculated from user-supplied instruction mix and clock values. The benchmarking tool measures complete Java array workloads with `System.nanoTime()`.

Read the [architecture](docs/architecture.md), [technical report](docs/technical-report.md) and [user guide](docs/user-guide.md).

## Build and run

Requires a Java 21 JDK and Maven 3.9+. COREX uses Swing and FlatLaf 3.6 for its user interface, Gson 2.13.1 for local settings and JUnit Jupiter 5.11.4 for tests.

```powershell
mvn clean verify
java -jar target/corex-1.5.0.jar
```

The optional `package.ps1` builds a portable Windows x64 app image with a bundled Java runtime. First set `JAVA_HOME` to your Java 21 JDK, then run the script using a fresh destination.

```powershell
.\package.ps1 -Destination dist-v1.5
```

A full Maven build expects its dependencies to be available locally or through the Maven repository. The portfolio copy has been recompiled with Java 21 and checked using the built-in GUI smoke routine and dependencies from the previously packaged application.

## Example workflow

1. Open Instruction lab and select ADD with a starting accumulator of 20, mailbox 90 and data 7.
2. Step through fetch, decode, operand read and arithmetic. The highlighted buses and registers explain each microoperation. Toggle details to inspect history and memory, and use Previous to reverse state.
3. Open CPU timing to compare two modeled CPUs from given instruction counts, CPI and clock rates.
4. Open Measured benchmarking to configure warm-ups and trials, execute the actual Java workloads, and review the results.

## Testing and current scope

The original V1.5 release records 22 JUnit tests passed in three test suites. A fresh source compilation and built-in GUI smoke on the staged copy succeeded, rendered all five pages in both themes, exercised the ten instruction demonstrations and measured benchmark workflow, and verified theme contrast. Additional full Maven regression verification is pending dependency availability.

Program Builder and Program Simulation were withdrawn from V1.5 after reported functional issues. Pipeline, cache memory, number-system and other standalone modules remain as earlier code. Cache redesign is deferred. See the [changelog](CHANGELOG.md) for development history.

## Repository structure

- `src/main/java/corex/app` — entry point
- `src/main/java/corex/ui` — Swing layouts and Java2D visualizations
- `src/main/java/corex/simulation` — instruction state, timing calculations and benchmark logic
- `src/main/java/corex/education` — learning examples
- `src/main/java/corex/persistence` — local settings
- `src/main/resources` — bundled learning resources
- `src/test/java` — JUnit regression tests
- `branding`, `assets/screenshots`, `docs` — project visuals and documentation

## Contributors

COREX was developed collaboratively by Hasan Yassin and Jawad Srour for computer organization study. Individual attribution is limited to the roles supported by the available records. See [third-party notices](THIRD_PARTY_NOTICES.md) for dependency licenses.

## Technical report (PDF)

[Download the technical report](docs/technical-report.pdf).

## License

Project-owned source code is available under the [MIT License](LICENSE). Third-party components and dependencies retain their respective licenses.
