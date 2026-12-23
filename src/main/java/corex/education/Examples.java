package corex.education;

import corex.simulation.LmcMachine;
import java.util.List;

public final class Examples {
    private Examples() {}

    public static List<LmcMachine.Example> lmc() {
        int[] registerTrace = new int[100];
        registerTrace[65] = 590;
        registerTrace[66] = 192;
        registerTrace[67] = 390;
        registerTrace[90] = 111;
        registerTrace[92] = 222;
        int[] add = new int[100];
        int[] addProgram = {901, 399, 901, 199, 902, 0};
        System.arraycopy(addProgram, 0, add, 0, addProgram.length);
        int[] difference = new int[100];
        int[] differenceProgram = {901, 310, 901, 311, 210, 808, 510, 211, 902, 0};
        System.arraycopy(differenceProgram, 0, difference, 0, differenceProgram.length);
        int[] loop = new int[100];
        int[] loopProgram = {509, 902, 110, 309, 211, 808, 509, 601, 0, 5, 5, 25};
        System.arraycopy(loopProgram, 0, loop, 0, loopProgram.length);
        return List.of(new LmcMachine.Example("Chapter 7 · Register transfers", 65, registerTrace, List.of()),
                new LmcMachine.Example("Chapter 6 · Add two inputs", 0, add, List.of(15, 40)),
                new LmcMachine.Example("Chapter 6 · Positive difference", 0, difference, List.of(15, 40)),
                new LmcMachine.Example("Assignment · Counting loop", 0, loop, List.of()));
    }
}
