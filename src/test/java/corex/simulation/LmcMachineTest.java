package corex.simulation;

import corex.education.Examples;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LmcMachineTest {
    @Test void chapterSevenRegisterTrace() {
        var cpu = new LmcMachine(Examples.lmc().getFirst());
        assertTrue(cpu.step());
        assertEquals(65, cpu.register(LmcMachine.Register.MAR));
        assertTrue(cpu.step());
        assertEquals(590, cpu.register(LmcMachine.Register.MDR));
        assertTrue(cpu.instructionStep());
        assertRegisters(cpu,66,90,590,111,111);
        assertTrue(cpu.instructionStep());
        assertRegisters(cpu,67,92,192,222,333);
        assertTrue(cpu.instructionStep());
        assertRegisters(cpu,68,90,390,333,333);
        assertEquals(333,cpu.readMemory(90));
        assertTrue(cpu.previousStep());
        assertTrue(cpu.previousStep());
        assertEquals(111,cpu.readMemory(90));
        assertTrue(cpu.instructionStep());
        assertEquals(333,cpu.readMemory(90));
        cpu.instructionStep();
        assertTrue(cpu.halted());
        cpu.reset();
        assertRegisters(cpu,65,0,0,0,0);
        assertEquals(111,cpu.readMemory(90));
    }
    @Test void chapterSixInputOutputAndBranches() {
        var examples = Examples.lmc();
        var cpu = new LmcMachine(examples.get(1));
        run(cpu);
        assertEquals(List.of(55),cpu.outputs());
        cpu.load(examples.get(2));
        run(cpu);
        assertEquals(List.of(25),cpu.outputs());
        cpu.load(examples.get(3));
        run(cpu);
        assertEquals(List.of(5,10,15,20),cpu.outputs());
    }
    @Test void inputWaitAndPreviousRestoreQueue() {
        int[] words = new int[100];
        words[0] = 901;
        var cpu = new LmcMachine(new LmcMachine.Example("Input",0,words,List.of()));
        cpu.instructionStep();
        assertTrue(cpu.waitingForInput());
        assertFalse(cpu.step());
        cpu.enqueueInput(19);
        assertTrue(cpu.step());
        assertTrue(cpu.inputs().isEmpty());
        assertTrue(cpu.previousStep());
        assertEquals(List.of(19),cpu.inputs());
        cpu.instructionStep();
        assertEquals(19,cpu.register(LmcMachine.Register.ACC));
    }
    @Test void invalidInputsAndUnsupportedOpcode() {
        var cpu = new LmcMachine(Examples.lmc().getFirst());
        assertThrows(IllegalArgumentException.class, () -> cpu.editMemory(100,1));
        assertThrows(IllegalArgumentException.class, () -> cpu.editMemory(0,1000));
        assertThrows(IllegalArgumentException.class, () -> cpu.editRegister(LmcMachine.Register.PC,-1));
        cpu.editMemory(65,400);
        cpu.instructionStep();
        assertFalse(cpu.fault().isEmpty());
        assertTrue(cpu.previousStep());
        assertTrue(cpu.fault().isEmpty());
    }
    @Test void controlRegistersCannotChangeDecodedInstructionMidCycle(){
        var cpu=new LmcMachine(Examples.lmc().getFirst());
        cpu.step();
        assertThrows(IllegalArgumentException.class,()->cpu.editRegister(LmcMachine.Register.IR,10));
        assertThrows(IllegalArgumentException.class,()->cpu.editRegister(LmcMachine.Register.PC,0));
        assertEquals(65,cpu.register(LmcMachine.Register.PC));
    }
    private static void run(LmcMachine cpu) {
        for (int i=0;i<100 && !cpu.halted();i++) assertTrue(cpu.instructionStep());
        assertTrue(cpu.halted());
        assertEquals("",cpu.fault());
    }
    private static void assertRegisters(LmcMachine cpu,int pc,int mar,int ir,int mdr,int acc) {
        assertEquals(pc,cpu.register(LmcMachine.Register.PC));
        assertEquals(mar,cpu.register(LmcMachine.Register.MAR));
        assertEquals(ir,cpu.register(LmcMachine.Register.IR));
        assertEquals(mdr,cpu.register(LmcMachine.Register.MDR));
        assertEquals(acc,cpu.register(LmcMachine.Register.ACC));
    }
}
