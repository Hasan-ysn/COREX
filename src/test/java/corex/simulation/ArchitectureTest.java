package corex.simulation;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArchitectureTest {
    @Test void coursePipelineCycles() {
        int[] counts={3,8,20}, expected={6,11,23};
        for(int i=0;i<counts.length;i++){
            var p=new Pipeline(Pipeline.independent(counts[i]),true,false,false);
            while(p.step()){}
            assertEquals(expected[i],p.cycles());
            assertEquals(counts[i]*4,p.nonPipelinedCycles());
        }
    }
    @Test void forwardingAndHazards(){
        var list=Pipeline.parse("LD R1,R2; ADD R3,R1,R4; ADD R5,R3,R6");
        var forward=new Pipeline(list,false,true,false);
        var noForward=new Pipeline(list,false,false,false);
        while(forward.step()){}
        while(noForward.step()){}
        assertEquals(8,forward.cycles());
        assertTrue(noForward.cycles()>forward.cycles());
        assertTrue(forward.history().stream().anyMatch(c->c.event().contains("Load-use")));
        var branch=new Pipeline(Pipeline.parse("BR T; NOP; NOP"),false,true,false);
        while(branch.step()){}
        assertEquals(9,branch.cycles());
        assertTrue(branch.history().stream().anyMatch(c->c.event().contains("flush")));
        var structural=new Pipeline(Pipeline.parse("LD R1,R2; NOP; NOP; NOP; NOP"),false,true,true);
        while(structural.step()){}
        assertEquals(10,structural.cycles());
        assertTrue(structural.history().stream().noneMatch(c->c.stages().get(3).contains("LD")&&!c.stages().getFirst().equals("—")));
    }
    @Test void branchPredictorCourse(){
        var trace=Pipeline.predict("TTNT");
        assertEquals(3,trace.stream().filter(Pipeline.Prediction::alwaysCorrect).count());
        assertEquals(2,trace.stream().filter(Pipeline.Prediction::previousCorrect).count());
        assertEquals(11,Pipeline.predict("TTTN".repeat(5)).stream().filter(Pipeline.Prediction::previousCorrect).count());
        assertEquals(1,Pipeline.predict("TN".repeat(10)).stream().filter(Pipeline.Prediction::previousCorrect).count());
    }
    @Test void courseCacheTraversal(){
        int[] stride={1,3,5},miss={4,10,16};
        for(int i=0;i<stride.length;i++){
            var c=new Cache(new Cache.Config(2048,320,64,1,Cache.Replacement.FIFO,Cache.WritePolicy.THROUGH,1,50));
            for(int j=0;j<100;j++)c.access(j*stride[i]*2,null);
            assertEquals(miss[i],c.misses());assertEquals(100-miss[i],c.hits());
        }
    }
    @Test void cacheReplacementAndWriteback(){
        for(var policy:Cache.Replacement.values()){
            var c=new Cache(new Cache.Config(64,8,4,2,policy,Cache.WritePolicy.BACK,1,10));
            c.access(0,99);c.access(4,null);c.access(0,null);c.access(8,null);
            assertEquals(policy==Cache.Replacement.FIFO?99:0,c.memoryByte(0));
            assertEquals(policy==Cache.Replacement.LRU,c.access(0,null).hit());
        }
        var c=new Cache(new Cache.Config(64,8,4,1,Cache.Replacement.FIFO,Cache.WritePolicy.THROUGH,1,10));
        c.access(1,99);assertEquals(99,c.memoryByte(1));
        assertEquals(21,c.averageNs());
        assertThrows(IllegalArgumentException.class,()->c.access(64,null));
    }
    @Test void aluCourseShiftsAndOverflow(){
        assertEquals("01011010",Alu.compute(Alu.Operation.SHIFT_LEFT,8,45,1,false).bits());
        assertEquals("10010110",Alu.compute(Alu.Operation.ROTATE_RIGHT,8,45,1,false).bits());
        assertEquals("11100110",Alu.compute(Alu.Operation.ARITHMETIC_RIGHT,8,-103,2,true).bits());
        assertTrue(Alu.compute(Alu.Operation.ADD,8,127,1,true).overflow());
        assertTrue(Alu.compute(Alu.Operation.ADD,8,255,1,false).carry());
        assertTrue(Alu.compute(Alu.Operation.SUBTRACT,8,8,8,false).zero());
        assertEquals(15,Alu.compute(Alu.Operation.XOR,8,12,3,false).unsigned());
        assertThrows(IllegalArgumentException.class,()->Alu.compute(Alu.Operation.DIVIDE,8,10,0,false));
    }
    @Test void addressingModes(){
        int[] memory=new int[100]; memory[12]=20;memory[20]=45;memory[32]=99;
        assertEquals(12,Addressing.resolve(Addressing.Mode.IMMEDIATE,12,20,30,memory).operand());
        assertEquals(20,Addressing.resolve(Addressing.Mode.DIRECT,12,20,30,memory).operand());
        assertEquals(45,Addressing.resolve(Addressing.Mode.INDIRECT,12,20,30,memory).operand());
        assertEquals(99,Addressing.resolve(Addressing.Mode.INDEXED,12,20,30,memory).operand());
        assertEquals(99,Addressing.resolve(Addressing.Mode.RELATIVE,2,20,30,memory).operand());
        assertThrows(IllegalArgumentException.class,()->Addressing.resolve(Addressing.Mode.DIRECT,100,0,0,memory));
    }
    @Test void coursePerformanceAndConversion(){
        var a=Performance.calculate(new long[]{2,1,2},new double[]{1,2,3},2);
        var b=Performance.calculate(new long[]{4,1,1},new double[]{1,2,3},2);
        assertEquals(10,a.cycles());assertEquals(2,a.cpi());
        assertEquals(9,b.cycles());assertEquals(1.5,b.cpi());
        assertEquals("404",NumberConversion.convert("624",8).decimal());
        assertEquals("214",NumberConversion.convert("11010110",2).decimal());
        assertEquals("1667",NumberConversion.convert("5735",10).hexadecimal());
        assertEquals("1F67",NumberConversion.convert("8039",10).hexadecimal());
        assertThrows(NumberFormatException.class,()->NumberConversion.convert("2",2));
    }
    @Test void hierarchyAndControlStore(){
        var h=new Hierarchy(List.of(new Hierarchy.Level("L1",1,1),new Hierarchy.Level("L2",2,4),new Hierarchy.Level("RAM",10,20)));
        assertEquals("RAM",h.access(1).source());assertEquals("L1",h.access(1).source());
        h.access(2);assertEquals("L2",h.access(1).source());
        for(var ins:ControlSequencer.Instruction.values()){
            var hard=new ControlSequencer(ins,ControlSequencer.Method.HARDWIRED);
            var micro=new ControlSequencer(ins,ControlSequencer.Method.MICROPROGRAMMED);
            while(!hard.finished())assertEquals(hard.step(),micro.step());
            assertTrue(micro.finished());
        }
    }
    @Test void measuredBenchmarkProducesValidResults(){
        var r=Benchmark.run(1,2,2,()->false);
        assertEquals(7,r.size());
        assertTrue(r.stream().allMatch(x->x.valid()&&x.medianNs()>0&&x.elementsPerSecond()>0));
    }
}
