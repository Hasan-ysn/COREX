package corex.simulation;

public final class Addressing {
    public enum Mode { IMMEDIATE,DIRECT,INDIRECT,REGISTER,REGISTER_INDIRECT,INDEXED,RELATIVE,IMPLIED }
    public record Result(Integer effectiveAddress,int operand,String calculation){}
    private Addressing(){}
    public static Result resolve(Mode mode,int field,int register,int pc,int[] memory) {
        return switch(mode){
            case IMMEDIATE -> new Result(null,field,"Operand is the instruction's literal field: "+field);
            case REGISTER,IMPLIED -> new Result(null,register,"Operand is the selected register value: "+register);
            case DIRECT -> read(memory,field,"EA = address field = "+field);
            case INDIRECT -> { int pointer=check(memory,field);yield read(memory,pointer,"EA = M["+field+"] = "+pointer); }
            case REGISTER_INDIRECT -> read(memory,register,"EA = register = "+register);
            case INDEXED -> read(memory,Math.addExact(register,field),"EA = index register + offset = "+register+" + "+field);
            case RELATIVE -> read(memory,Math.addExact(pc,field),"EA = next PC + displacement = "+pc+" + "+field);
        };
    }
    private static int check(int[] memory,int address){
        if(address<0||address>=memory.length)throw new IllegalArgumentException("Effective address outside memory: "+address);
        return memory[address];
    }
    private static Result read(int[] memory,int address,String calculation){
        return new Result(address,check(memory,address),calculation+"\nOperand = M["+address+"] = "+memory[address]);
    }
}
