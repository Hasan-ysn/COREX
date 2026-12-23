package corex.simulation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Assembles editable LMC blocks into the course's 100 three-digit mailboxes. */
public final class LmcProgram {
    private LmcProgram() {}

    public enum Group { ARITHMETIC, MEMORY, BRANCH, IO, CONTROL, DATA }

    public enum Op {
        ADD(100, true, "Add", Group.ARITHMETIC, "Add the addressed mailbox to ACC."),
        SUB(200, true, "Subtract", Group.ARITHMETIC, "Subtract the addressed mailbox from ACC."),
        STO(300, true, "Store", Group.MEMORY, "Copy ACC to the addressed mailbox."),
        LDA(500, true, "Load", Group.MEMORY, "Copy the addressed mailbox into ACC."),
        BR(600, true, "Branch", Group.BRANCH, "Set PC to the target mailbox."),
        BRZ(700, true, "Branch if zero", Group.BRANCH, "Branch when ACC equals zero."),
        BRP(800, true, "Branch if nonnegative", Group.BRANCH, "Branch when ACC is zero or positive."),
        INP(901, false, "Input", Group.IO, "Read the next input into ACC."),
        OUT(902, false, "Output", Group.IO, "Send the accumulator to the output basket."),
        COB(0, false, "Halt", Group.CONTROL, "Finish the program."),
        DAT(0, false, "Data", Group.DATA, "Reserve a mailbox for a decimal value.");

        private final int code;
        private final boolean address;
        private final String title;
        private final Group group;
        private final String description;
        Op(int code, boolean address, String title, Group group, String description) {
            this.code=code;this.address=address;this.title=title;this.group=group;this.description=description;
        }
        public boolean hasAddress(){return address;}
        public String title(){return title;}
        public Group group(){return group;}
        public String description(){return description;}
        public int encode(int operand) {
            if(this==DAT) { if(operand<0||operand>999)throw new IllegalArgumentException("DAT requires 0–999."); return operand; }
            if(address) { if(operand<0||operand>99)throw new IllegalArgumentException("Mailbox address must be 00–99."); return code+operand; }
            return code;
        }
        public String defaultOperand(){return this==DAT?"0":address?"00":"";}
    }

    public record Block(String label, Op op, String operand) {
        public Block {
            if(op==null)throw new IllegalArgumentException("A block requires an instruction.");
            label=label==null?"":label.trim();
            operand=operand==null?"":operand.trim();
        }
        public static Block of(Op op){return new Block("",op,op.defaultOperand());}
    }
    public record Project(String name, List<Block> blocks, List<Integer> inputs) {
        public Project {
            name=name==null||name.isBlank()?"Untitled LMC program":name.trim();
            if(blocks==null||inputs==null)throw new IllegalArgumentException("A project requires blocks and an input queue.");
            blocks=List.copyOf(blocks);inputs=List.copyOf(inputs);
        }
    }
    public record Listing(int address, String label, String instruction, int word) {}
    public record Compiled(LmcMachine.Example example,List<Listing> listing) {}
    public record Demo(LmcMachine.Example example,int initialAccumulator,Integer dataAddress) {}

    public static Compiled compile(Project project) {
        var blocks=project.blocks();
        if(blocks.isEmpty()||blocks.size()>100)throw new IllegalArgumentException("Use 1–100 blocks in the program.");
        Map<String,Integer> labels=new HashMap<>();
        for(int i=0;i<blocks.size();i++){
            String label=blocks.get(i).label();
            if(label.isEmpty())continue;
            if(!label.matches("[A-Za-z][A-Za-z0-9_]*"))throw error(i,"Label must start with a letter and use letters, digits or underscores.");
            if(labels.putIfAbsent(label.toUpperCase(Locale.ROOT),i)!=null)throw error(i,"Duplicate label "+label+".");
        }
        int[] memory=new int[100];
        List<Listing> listing=new ArrayList<>();
        for(int i=0;i<blocks.size();i++){
            Block block=blocks.get(i);
            int operand=0;
            try{
                if(block.op().hasAddress()){
                    String value=block.operand().toUpperCase(Locale.ROOT);
                    Integer address=labels.get(value);
                    operand=address!=null?address:parseDecimal(value,"Enter a mailbox address or an existing label.");
                }else if(block.op()==Op.DAT){
                    operand=parseDecimal(block.operand(),"Enter DAT value from 0 to 999.");
                }
                memory[i]=block.op().encode(operand);
            }catch(IllegalArgumentException ex){throw error(i,ex.getMessage());}
            String instruction=block.op().name()+(block.op().hasAddress()?" "+String.format("%02d",operand):block.op()==Op.DAT?" "+String.format("%03d",operand):"");
            listing.add(new Listing(i,block.label(),instruction,memory[i]));
        }
        return new Compiled(new LmcMachine.Example(project.name(),0,memory,project.inputs()),List.copyOf(listing));
    }
    private static int parseDecimal(String value,String error){
        if(!value.matches("[0-9]+"))throw new IllegalArgumentException(error);
        try{return Integer.parseInt(value);}catch(NumberFormatException ex){throw new IllegalArgumentException(error);}
    }
    private static IllegalArgumentException error(int index,String message){
        return new IllegalArgumentException(String.format("Mailbox %02d: %s",index,message));
    }
    public static Demo demonstration(Op op,int accumulator,int address,int data,int input) {
        if(op==Op.DAT)throw new IllegalArgumentException("DAT reserves data and has no instruction cycle.");
        if(accumulator< -999||accumulator>999||address<1||address>99||data<0||data>999||input<0||input>999)
            throw new IllegalArgumentException("Use ACC −999–999, mailbox 01–99, and data/input 0–999.");
        int[] memory=new int[100];
        memory[0]=op.encode(address);
        boolean usesData=op.group()==Group.ARITHMETIC || op.group()==Group.MEMORY;
        if(usesData)memory[address]=data;
        return new Demo(new LmcMachine.Example(op.name()+" · "+op.title(),0,memory,op==Op.INP?List.of(input):List.of()),accumulator,usesData?address:null);
    }
    public static Project addTwoInputs(){
        return new Project("Add two inputs",List.of(Block.of(Op.INP),new Block("",Op.STO,"FIRST"),Block.of(Op.INP),
                new Block("",Op.ADD,"FIRST"),Block.of(Op.OUT),Block.of(Op.COB),new Block("FIRST",Op.DAT,"0")),List.of(15,40));
    }
    public static Project positiveDifference(){
        return new Project("Positive difference",List.of(Block.of(Op.INP),new Block("",Op.STO,"FIRST"),Block.of(Op.INP),
                new Block("",Op.STO,"SECOND"),new Block("",Op.SUB,"FIRST"),new Block("",Op.BRP,"RESULT"),
                new Block("",Op.LDA,"FIRST"),new Block("",Op.SUB,"SECOND"),new Block("RESULT",Op.OUT,""),Block.of(Op.COB),
                new Block("FIRST",Op.DAT,"0"),new Block("SECOND",Op.DAT,"0")),List.of(15,40));
    }
    public static Project countingLoop(){
        return new Project("Counting loop",List.of(new Block("",Op.LDA,"CURRENT"),new Block("LOOP",Op.OUT,""),
                new Block("",Op.ADD,"STEP"),new Block("",Op.STO,"CURRENT"),new Block("",Op.SUB,"LIMIT"),
                new Block("",Op.BRP,"FINISH"),new Block("",Op.LDA,"CURRENT"),new Block("",Op.BR,"LOOP"),
                new Block("FINISH",Op.COB,""),new Block("CURRENT",Op.DAT,"5"),new Block("STEP",Op.DAT,"5"),new Block("LIMIT",Op.DAT,"25")),List.of());
    }
}
