package corex.simulation;

import java.util.*;

/** A small control-store exercise implementing the same teaching transfers by two methods. */
public final class ControlSequencer {
    public enum Instruction { LDA, ADD, STO }
    public enum Method { HARDWIRED, MICROPROGRAMMED }
    public record Word(String label,String signal,String next){}
    private final Instruction instruction;
    private final Method method;
    private String state="FETCH1";
    private int clock;
    private final Map<String,Word> store=new LinkedHashMap<>();
    public ControlSequencer(Instruction instruction,Method method){
        this.instruction=instruction;this.method=method;
        word("FETCH1","PC out / MAR load","FETCH2");word("FETCH2","READ / MDR load","FETCH3");word("FETCH3","MDR out / IR load","DECODE");
        word("DECODE","Opcode decode","MAR");word("MAR","IR address out / MAR load",instruction==Instruction.STO?"STORE":"READ");
        word("READ","READ / MDR load","ALU");word("ALU",instruction==Instruction.ADD?"ALU ADD / ACC load":"MDR out / ACC load","INCREMENT");
        word("STORE","ACC out / MDR load","WRITE");word("WRITE","WRITE / MDR out","INCREMENT");word("INCREMENT","PC increment","END");
    }
    private void word(String label,String signal,String next){store.put(label,new Word(label,signal,next));}
    public Word step(){
        if(finished())return null;
        Word w=method==Method.MICROPROGRAMMED?store.get(state):hardwired();
        state=w.next();clock++;return w;
    }
    private Word hardwired(){
        return switch(state){
            case "FETCH1" -> new Word(state,"PC out / MAR load","FETCH2");
            case "FETCH2" -> new Word(state,"READ / MDR load","FETCH3");
            case "FETCH3" -> new Word(state,"MDR out / IR load","DECODE");
            case "DECODE" -> new Word(state,"Opcode decode","MAR");
            case "MAR" -> new Word(state,"IR address out / MAR load",instruction==Instruction.STO?"STORE":"READ");
            case "READ" -> new Word(state,"READ / MDR load","ALU");
            case "ALU" -> new Word(state,instruction==Instruction.ADD?"ALU ADD / ACC load":"MDR out / ACC load","INCREMENT");
            case "STORE" -> new Word(state,"ACC out / MDR load","WRITE");
            case "WRITE" -> new Word(state,"WRITE / MDR out","INCREMENT");
            case "INCREMENT" -> new Word(state,"PC increment","END");
            default -> throw new IllegalStateException("Invalid control state");
        };
    }
    public int clock(){return clock;}
    public String state(){return state;}
    public boolean finished(){return state.equals("END");}
    public List<Word> controlStore(){return List.copyOf(store.values());}
}
