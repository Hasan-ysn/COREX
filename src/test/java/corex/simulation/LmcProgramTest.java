package corex.simulation;

import java.util.List;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import static corex.simulation.LmcProgram.Op.*;
import static org.junit.jupiter.api.Assertions.*;

class LmcProgramTest {
    @Test void blockAssemblyWithLabelsAndData(){
        var compiled=LmcProgram.compile(LmcProgram.addTwoInputs());
        assertArrayEquals(new int[]{901,306,901,106,902,0,0},
                java.util.Arrays.copyOf(compiled.example().memory(),7));
        assertEquals("ADD 06",compiled.listing().get(3).instruction());
        assertEquals("FIRST",compiled.listing().get(6).label());
        assertEquals(List.of(55),run(compiled));
    }
    @Test void courseProgramsRunUsingAssembledBlocks(){
        assertEquals(List.of(25),run(LmcProgram.compile(LmcProgram.positiveDifference())));
        assertEquals(List.of(5,10,15,20),run(LmcProgram.compile(LmcProgram.countingLoop())));
    }
    @Test void reorderingBlocksResolvesLabelToNewAddress(){
        var program=new LmcProgram.Project("Reordered",List.of(new LmcProgram.Block("",LDA,"VALUE"),
                new LmcProgram.Block("",ADD,"VALUE"),LmcProgram.Block.of(OUT),LmcProgram.Block.of(COB),
                new LmcProgram.Block("VALUE",DAT,"9")),List.of());
        var compiled=LmcProgram.compile(program);
        assertEquals(504,compiled.example().memory()[0]);
        assertEquals(104,compiled.example().memory()[1]);assertEquals(List.of(18),run(compiled));
    }
    @Test void allInstructionDemonstrationsUseExactlyOneInstruction(){
        for(var op:LmcProgram.Op.values()){
            if(op==DAT)continue;
            var demo=LmcProgram.demonstration(op,20,90,7,42);
            var cpu=new LmcMachine(demo.example());
            cpu.editRegister(LmcMachine.Register.ACC,demo.initialAccumulator());
            assertTrue(cpu.instructionStep(),op.name());
            assertEquals(1,cpu.completedInstructions(),op.name());assertEquals("",cpu.fault(),op.name());
            if(op==ADD)assertEquals(27,cpu.register(LmcMachine.Register.ACC));
            if(op==SUB)assertEquals(13,cpu.register(LmcMachine.Register.ACC));
            if(op==STO)assertEquals(20,cpu.readMemory(90));
            if(op==LDA)assertEquals(7,cpu.register(LmcMachine.Register.ACC));
            if(op==BR||op==BRP)assertEquals(90,cpu.register(LmcMachine.Register.PC));
            if(op==BRZ)assertEquals(1,cpu.register(LmcMachine.Register.PC));
            if(op==INP)assertEquals(42,cpu.register(LmcMachine.Register.ACC));
            if(op==OUT)assertEquals(List.of(20),cpu.outputs());
            if(op==COB)assertTrue(cpu.halted());
        }
    }
    @Test void bothConditionalBranchesUseAccumulatorConditions(){
        for(var op:List.of(BRZ,BRP)){
            for(int acc:new int[]{-7,0,7}){
                var demo=LmcProgram.demonstration(op,acc,42,0,0);
                var cpu=new LmcMachine(demo.example());
                cpu.editRegister(LmcMachine.Register.ACC,acc);cpu.instructionStep();
                boolean taken=op==BRZ?acc==0:acc>=0;
                assertEquals(taken?42:1,cpu.register(LmcMachine.Register.PC));
            }
        }
    }
    @Test void rejectsInvalidBlocksAndLabels(){
        assertThrows(IllegalArgumentException.class,()->LmcProgram.compile(new LmcProgram.Project("Empty",List.of(),List.of())));
        assertThrows(IllegalArgumentException.class,()->LmcProgram.compile(new LmcProgram.Project("Bad address",List.of(new LmcProgram.Block("",LDA,"100")),List.of())));
        assertThrows(IllegalArgumentException.class,()->LmcProgram.compile(new LmcProgram.Project("Missing label",List.of(new LmcProgram.Block("",BR,"UNKNOWN")),List.of())));
        assertThrows(IllegalArgumentException.class,()->LmcProgram.compile(new LmcProgram.Project("Duplicate",List.of(new LmcProgram.Block("X",DAT,"1"),new LmcProgram.Block("x",DAT,"2")),List.of())));
        assertThrows(IllegalArgumentException.class,()->LmcProgram.compile(new LmcProgram.Project("Bad DAT",List.of(new LmcProgram.Block("",DAT,"1000")),List.of())));
    }
    @Test void jsonProjectRoundTripPreservesBlocksLabelsAndInput(){
        var original=LmcProgram.addTwoInputs();
        var gson=new Gson();
        var restored=gson.fromJson(gson.toJson(original),LmcProgram.Project.class);
        assertEquals(original,restored);
        assertEquals(List.of(55),run(LmcProgram.compile(restored)));
    }
    private static List<Integer> run(LmcProgram.Compiled compiled){
        var cpu=new LmcMachine(compiled.example());
        for(int i=0;i<200&&!cpu.halted();i++)assertTrue(cpu.instructionStep(),"Program stopped unexpectedly");
        assertTrue(cpu.halted());assertEquals("",cpu.fault());return cpu.outputs();
    }
}
