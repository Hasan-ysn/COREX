package corex.simulation;

import java.util.*;

/** In-order timing model using explicit stage occupancy and declared register dependencies. */
public final class Pipeline {
    public record Instruction(String text, String destination, Set<String> reads, boolean load, boolean store, boolean taken) {
        public boolean memory() { return load || store; }
    }
    public record Cycle(int number, List<String> stages, String event) {}
    private final List<Instruction> program;
    private final boolean fourStage, forwarding, sharedMemory;
    private final int[] stages;
    private final List<Cycle> history = new ArrayList<>();
    private int next, retired;

    public Pipeline(List<Instruction> program, boolean fourStage, boolean forwarding, boolean sharedMemory) {
        if (program.isEmpty() || program.size() > 100) throw new IllegalArgumentException("Enter 1–100 instructions.");
        this.program = List.copyOf(program);
        this.fourStage = fourStage; this.forwarding = forwarding; this.sharedMemory = sharedMemory;
        stages = new int[fourStage ? 4 : 5];
        Arrays.fill(stages,-1);
    }
    public static List<Instruction> parse(String input) {
        List<Instruction> result = new ArrayList<>();
        for (String line : input.split("[;\n]+")) {
            String text = line.trim().toUpperCase(Locale.ROOT);
            if (text.isEmpty()) continue;
            String[] tokens = text.split("[,\\s]+");
            String op = tokens[0];
            if (op.equals("NOP")) result.add(new Instruction(text,"",Set.of(),false,false,false));
            else if (op.equals("BR") && tokens.length==2 && (tokens[1].equals("T") || tokens[1].equals("N")))
                result.add(new Instruction(text,"",Set.of(),false,false,tokens[1].equals("T")));
            else if (op.equals("LD") && tokens.length==3)
                result.add(new Instruction(text,register(tokens[1]),Set.of(register(tokens[2])),true,false,false));
            else if (op.equals("ST") && tokens.length==3)
                result.add(new Instruction(text,"",Set.copyOf(List.of(register(tokens[1]),register(tokens[2]))),false,true,false));
            else if (Set.of("ADD","SUB","AND","OR","XOR","MUL").contains(op) && tokens.length==4)
                result.add(new Instruction(text,register(tokens[1]),Set.copyOf(List.of(register(tokens[2]),register(tokens[3]))),false,false,false));
            else throw new IllegalArgumentException("Expected NOP, ADD/SUB/AND/OR/XOR/MUL Rd,Rs,Rt, LD Rd,Rs, ST Rs,Rt or BR T/N: " + text);
        }
        return result;
    }
    private static String register(String token) {
        if (!token.matches("R([0-9]|[12][0-9]|3[01])")) throw new IllegalArgumentException("Use registers R0–R31.");
        return token;
    }
    public boolean step() {
        if (finished()) return false;
        if (history.isEmpty() && next < program.size()) stages[0] = next++;
        int finalStage = stages.length-1;
        var event = new ArrayList<String>();
        var labels = new ArrayList<String>();
        for (int index : stages) labels.add(index < 0 ? "—" : "I"+(index+1)+"  "+program.get(index).text());
        if (stages[finalStage]>=0) retired++;
        int ex = stages[2], id = stages[1];
        boolean branch = !fourStage && ex>=0 && program.get(ex).taken();
        boolean structural = !fourStage && sharedMemory && ex>=0 && program.get(ex).memory();
        boolean stall = false;
        if (!fourStage && id>=0 && !branch) {
            var reads=program.get(id).reads();
            if (ex>=0 && reads.contains(program.get(ex).destination())) {
                if (!forwarding || program.get(ex).load()) {
                    stall=true; event.add(program.get(ex).load() ? "Load-use RAW stall" : "RAW stall");
                } else event.add("Forward EX result");
            }
            if (stages[3]>=0 && reads.contains(program.get(stages[3]).destination())) {
                if(!forwarding) { stall=true; event.add("RAW stall until write-back"); }
                else event.add("Forward MEM result");
            }
        }
        for (int i=finalStage;i>2;i--) stages[i]=stages[i-1];
        if (branch) {
            event.add("Taken branch in EX · flush IF and ID");
            if (id>=0) next=Math.min(next,id);
            if (stages[0]>=0) next=Math.min(next,stages[0]);
            if (id>=0) labels.set(1,labels.get(1)+" [flush]");
            if (stages[0]>=0) labels.set(0,labels.get(0)+" [flush]");
            stages[2]=-1; stages[1]=-1; stages[0]=-1;
            if(next<program.size()) stages[0]=next++;
        } else if(stall) {
            stages[2]=-1;
        } else {
            stages[2]=id;
            stages[1]=stages[0];
            stages[0]=-1;
            if(structural) event.add("Structural hazard · memory port busy; IF delayed");
            else if(next<program.size()) stages[0]=next++;
        }
        history.add(new Cycle(history.size()+1,List.copyOf(labels),event.isEmpty()?"Advance":String.join(" · ",event)));
        return true;
    }
    public boolean finished() { return retired == program.size(); }
    public int retired() { return retired; }
    public int instructionCount() { return program.size(); }
    public int cycles() { return history.size(); }
    public int nonPipelinedCycles() { return program.size()*stages.length; }
    public List<Cycle> history() { return List.copyOf(history); }
    public static List<Instruction> independent(int count) {
        if (count<1 || count>100) throw new IllegalArgumentException("Choose 1–100 instructions.");
        var result = new ArrayList<Instruction>();
        for(int i=0;i<count;i++) result.add(new Instruction("Instruction "+(i+1),"",Set.of(),false,false,false));
        return result;
    }
    public record Prediction(int index, String actual, String always, String previous, boolean alwaysCorrect, boolean previousCorrect) {}
    public static List<Prediction> predict(String sequence) {
        var result = new ArrayList<Prediction>();
        boolean previous=true;
        for (char c : sequence.toUpperCase(Locale.ROOT).toCharArray()) {
            if(Character.isWhitespace(c) || c==',') continue;
            if(c!='T' && c!='N') throw new IllegalArgumentException("Use T for taken and N for not taken.");
            boolean taken=c=='T';
            result.add(new Prediction(result.size()+1,""+c,"T",previous?"T":"N",taken,taken==previous));
            previous=taken;
        }
        if(result.isEmpty()||result.size()>1000) throw new IllegalArgumentException("Enter 1–1000 branch outcomes.");
        return result;
    }
}
