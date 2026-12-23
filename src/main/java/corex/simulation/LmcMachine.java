package corex.simulation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;

/** Decimal LMC and the register transfers shown in COE380 chapters 6–7. */
public final class LmcMachine {
    public enum Register { PC, MAR, MDR, IR, ACC, IOR }
    public enum Phase { FETCH, DECODE, MEMORY, EXECUTE, STORE, COMPLETE, FAULT }
    public record Transfer(Phase phase, String operation, String explanation,
                           Set<String> active, String from, String to, String signal) {}
    public record Trace(int number, int instructionAddress, String instruction, Transfer transfer) {}
    public record Example(String name, int start, int[] memory, List<Integer> inputs) {
        public Example {
            if (memory.length != 100 || start < 0 || start > 99) {
                throw new IllegalArgumentException("An LMC example needs 100 mailboxes and a valid PC.");
            }
            for (int word : memory) requireWord(word);
            for (int input : inputs) requireWord(input);
            memory = memory.clone();
            inputs = List.copyOf(inputs);
        }
        @Override public int[] memory() { return memory.clone(); }
    }
    private record State(int pc, int mar, int mdr, int ir, int acc, int ior,
                         int address, int micro, int count, boolean halted, String fault,
                         int[] memory, List<Integer> input, List<Integer> output, Transfer last) {}

    private int pc, mar, mdr, ir, acc, ior, address, micro, count;
    private boolean halted;
    private String fault = "";
    private int[] memory = new int[100];
    private final Deque<Integer> input = new ArrayDeque<>();
    private final List<Integer> output = new ArrayList<>();
    private final Deque<State> previous = new ArrayDeque<>();
    private final List<Trace> history = new ArrayList<>();
    private Example example;
    private Transfer last = ready();

    public LmcMachine(Example example) { load(example); }

    public void load(Example next) {
        example = next;
        reset();
    }

    public void reset() {
        pc = example.start(); mar = mdr = ir = acc = ior = micro = count = 0;
        address = pc;
        halted = false; fault = "";
        memory = example.memory();
        input.clear(); input.addAll(example.inputs());
        output.clear(); previous.clear(); history.clear();
        last = ready();
    }

    private static Transfer ready() {
        return new Transfer(Phase.FETCH, "Ready to fetch", "The program counter identifies the next mailbox.",
                Set.of("PC"), "", "", "");
    }

    public boolean step() {
        if (halted || !fault.isEmpty()) return false;
        if (micro == 4 && ir == 901 && input.isEmpty()) return false;
        previous.push(save());
        try {
            switch (micro) {
                case 0 -> {
                    address = pc;
                    requireAddress(pc);
                    mar = pc;
                    last = transfer(Phase.FETCH, "MAR ← PC", "Copy the address of the next instruction into MAR.",
                            "PC", "MAR", "MAR load");
                    micro = 1;
                }
                case 1 -> {
                    mdr = memory[mar];
                    last = transfer(Phase.FETCH, "MDR ← M[MAR]", "Read the instruction word from the selected mailbox.",
                            "MEM", "MDR", "Memory read");
                    micro = 2;
                }
                case 2 -> {
                    ir = mdr;
                    last = transfer(Phase.FETCH, "IR ← MDR", "Place the fetched instruction in the instruction register.",
                            "MDR", "IR", "IR load");
                    micro = 3;
                }
                case 3 -> {
                    if (disassemble(ir).equals("INVALID")) throw new IllegalArgumentException("Unknown instruction word " + ir);
                    last = transfer(Phase.DECODE, "Decode IR", "The control unit selects " + disassemble(ir) + ".",
                            "IR", "CU", "Decode");
                    micro = 4;
                }
                default -> execute();
            }
        } catch (IllegalArgumentException ex) {
            fault = ex.getMessage();
            last = new Transfer(Phase.FAULT, "Execution stopped", fault, Set.of("CU"), "", "", "Fault");
        }
        int word = last.phase() == Phase.FETCH && address >= 0 && address < 100 ? memory[address] : ir;
        history.add(new Trace(history.size() + 1, address, disassemble(word), last));
        return true;
    }

    private void execute() {
        int opcode = ir / 100;
        int operand = ir % 100;
        if (micro == 7) {
            pc++;
            complete(transfer(Phase.COMPLETE, "PC ← PC + 1", "Advance to the next instruction mailbox.",
                    "PC", "PC", "PC increment"));
            return;
        }
        switch (opcode) {
            case 0 -> {
                halted = true;
                complete(transfer(Phase.COMPLETE, "COB", "The halt instruction ends execution.",
                        "CU", "", "Halt"));
            }
            case 1, 2, 3, 5 -> memoryOperation(opcode, operand);
            case 6, 7, 8 -> {
                boolean taken = opcode == 6 || (opcode == 7 && acc == 0) || (opcode == 8 && acc >= 0);
                if (taken) {
                    pc = operand;
                    complete(transfer(Phase.EXECUTE, "PC ← IR[address]", "Branch taken. The next instruction is at mailbox " + pc + ".",
                            "IR", "PC", "PC load"));
                } else {
                    pc++;
                    complete(transfer(Phase.COMPLETE, "PC ← PC + 1", "Branch condition is false. Continue sequentially.",
                            "ACC", "PC", "PC increment"));
                }
            }
            case 9 -> {
                if (ir == 901) {
                    if (micro == 4) {
                        ior = input.removeFirst();
                        last = transfer(Phase.EXECUTE, "IOR ← input", "Read the next input value.",
                                "IN", "IOR", "Input read");
                        micro = 5;
                    } else {
                        acc = ior;
                        last = transfer(Phase.EXECUTE, "ACC ← IOR", "Copy the input into the accumulator.",
                                "IOR", "ACC", "ACC load");
                        micro = 7;
                    }
                } else if (micro == 4) {
                    ior = acc;
                    last = transfer(Phase.STORE, "IOR ← ACC", "Copy the accumulator to the I/O register.",
                            "ACC", "IOR", "IOR load");
                    micro = 5;
                } else {
                    output.add(ior);
                    last = transfer(Phase.STORE, "Output ← IOR", "Send the result to the output basket.",
                            "IOR", "OUT", "Output write");
                    micro = 7;
                }
            }
            default -> throw new IllegalArgumentException("Unsupported instruction.");
        }
    }

    private void memoryOperation(int opcode, int operand) {
        if (micro == 4) {
            mar = operand;
            last = transfer(Phase.MEMORY, "MAR ← IR[address]", "Select the operand mailbox " + operand + ".",
                    "IR", "MAR", "MAR load");
            micro = 5;
        } else if (micro == 5) {
            if (opcode == 3) {
                requireWord(acc);
                mdr = acc;
                last = transfer(Phase.STORE, "MDR ← ACC", "Prepare the value for writing to memory.",
                        "ACC", "MDR", "MDR load");
            } else {
                mdr = memory[mar];
                last = transfer(Phase.MEMORY, "MDR ← M[MAR]", "Read the operand into MDR.",
                        "MEM", "MDR", "Memory read");
            }
            micro = 6;
        } else {
            if (opcode == 3) {
                memory[mar] = mdr;
                last = transfer(Phase.STORE, "M[MAR] ← MDR", "Write the value to the selected mailbox.",
                        "MDR", "MEM", "Memory write");
            } else if (opcode == 5) {
                acc = mdr;
                last = transfer(Phase.EXECUTE, "ACC ← MDR", "Load the operand into the accumulator.",
                        "MDR", "ACC", "ACC load");
            } else {
                int result = opcode == 1 ? acc + mdr : acc - mdr;
                requireAccumulator(result);
                acc = result;
                last = new Transfer(Phase.EXECUTE, opcode == 1 ? "ACC ← ACC + MDR" : "ACC ← ACC − MDR",
                        "The ALU combines the accumulator and memory operand.",
                        Set.of("ACC", "MDR", "ALU", "CU"), "MDR", "ACC", opcode == 1 ? "ALU ADD" : "ALU SUB");
            }
            micro = 7;
        }
    }

    private void complete(Transfer transfer) { last = transfer; micro = 0; count++; }

    private static Transfer transfer(Phase phase, String operation, String explanation, String from, String to, String signal) {
        var active = new java.util.HashSet<String>();
        active.add("CU");
        if (!from.isEmpty()) active.add(from);
        if (!to.isEmpty()) active.add(to);
        if (from.equals("MEM") || to.equals("MEM")) active.add("MAR");
        return new Transfer(phase, operation, explanation, Set.copyOf(active), from, to, signal);
    }

    public boolean instructionStep() {
        int start = count;
        boolean changed = false;
        while (count == start && step()) changed = true;
        return changed;
    }

    public boolean previousStep() {
        if (previous.isEmpty()) return false;
        State s = previous.pop();
        pc = s.pc; mar = s.mar; mdr = s.mdr; ir = s.ir; acc = s.acc; ior = s.ior;
        address = s.address; micro = s.micro; count = s.count; halted = s.halted; fault = s.fault;
        memory = s.memory.clone();
        input.clear(); input.addAll(s.input);
        output.clear(); output.addAll(s.output);
        last = s.last;
        if (!history.isEmpty()) history.removeLast();
        return true;
    }

    private State save() {
        return new State(pc, mar, mdr, ir, acc, ior, address, micro, count, halted, fault,
                memory.clone(), List.copyOf(input), List.copyOf(output), last);
    }

    public int register(Register register) {
        return switch (register) {
            case PC -> pc; case MAR -> mar; case MDR -> mdr; case IR -> ir; case ACC -> acc; case IOR -> ior;
        };
    }

    public void editRegister(Register register, int value) {
        if ((register == Register.PC || register == Register.IR) && micro != 0) {
            throw new IllegalArgumentException("Edit PC or IR between complete instructions.");
        }
        switch (register) {
            case PC, MAR -> requireAddress(value);
            case MDR, IR -> requireWord(value);
            case ACC, IOR -> requireAccumulator(value);
        }
        switch (register) {
            case PC -> pc = value; case MAR -> mar = value; case MDR -> mdr = value;
            case IR -> ir = value; case ACC -> acc = value; case IOR -> ior = value;
        }
    }

    public int readMemory(int index) { requireAddress(index); return memory[index]; }
    public void editMemory(int index, int value) { requireAddress(index); requireWord(value); memory[index] = value; }
    public void enqueueInput(int value) { requireWord(value); input.addLast(value); }
    public List<Integer> inputs() { return List.copyOf(input); }
    public List<Integer> outputs() { return List.copyOf(output); }
    public List<Trace> history() { return List.copyOf(history); }
    public Transfer transfer() { return last; }
    public int completedInstructions() { return count; }
    public int instructionAddress() { return address; }
    public boolean halted() { return halted; }
    public boolean waitingForInput() { return !halted && fault.isEmpty() && micro == 4 && ir == 901 && input.isEmpty(); }
    public String fault() { return fault; }
    public String currentInstruction() {
        if(!halted && fault.isEmpty() && micro==0 && pc>=0 && pc<100)return disassemble(memory[pc]);
        if(micro>0 && micro<3 && address>=0 && address<100)return disassemble(memory[address]);
        return disassemble(ir);
    }
    public Example example() { return example; }
    public Example exportExample(String name) {
        return new Example(name, pc, memory, List.copyOf(input));
    }

    private static void requireAddress(int value) {
        if (value < 0 || value >= 100) throw new IllegalArgumentException("Mailbox address must be 00–99.");
    }
    private static void requireWord(int value) {
        if (value < 0 || value > 999) throw new IllegalArgumentException("Mailbox words and input must be 0–999.");
    }
    private static void requireAccumulator(int value) {
        if (value < -999 || value > 999) throw new IllegalArgumentException("Result exceeds the supported three-digit magnitude. The lecture does not define wraparound.");
    }

    public static String disassemble(int word) {
        if (word == 0) return "COB";
        if (word == 901) return "INP";
        if (word == 902) return "OUT";
        if (word < 100 || word > 999) return "INVALID";
        String op = switch (word / 100) {
            case 1 -> "ADD"; case 2 -> "SUB"; case 3 -> "STO"; case 5 -> "LDA";
            case 6 -> "BR"; case 7 -> "BRZ"; case 8 -> "BRP"; default -> "";
        };
        return op.isEmpty() ? "INVALID" : String.format("%s %02d", op, word % 100);
    }
}
