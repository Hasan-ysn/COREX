package corex.simulation;

import java.util.*;

/** Byte-addressed write-allocate cache with explicit block data and replacement state. */
public final class Cache {
    public enum Replacement { FIFO, LRU }
    public enum WritePolicy { THROUGH, BACK }
    public record Config(int memorySize,int cacheSize,int blockSize,int ways,Replacement replacement,WritePolicy writePolicy,
                         double hitNs,double penaltyNs) {
        public Config {
            if(memorySize<1 || memorySize>1048576 || blockSize<1 || memorySize%blockSize!=0 ||
                    cacheSize<blockSize || cacheSize>memorySize || cacheSize%blockSize!=0 ||
                    cacheSize/blockSize>4096 || ways<1 || (cacheSize/blockSize)%ways!=0 || !Double.isFinite(hitNs) || hitNs<=0 ||
                    !Double.isFinite(penaltyNs) || penaltyNs<=0) throw new IllegalArgumentException("Invalid cache geometry or timing. Sizes must divide evenly.");
        }
        public int sets(){return cacheSize/blockSize/ways;}
    }
    public record Access(int address, int block, int set, int tag, int offset, int way, boolean hit,
                         int value, boolean write, String explanation, double ns) {}
    public record LineView(int set,int way,boolean valid,boolean dirty,int tag,int block,String data) {}
    private static final class Line {
        boolean valid,dirty;
        int tag,block;
        long loaded,used;
        byte[] data;
        Line(int size){data=new byte[size];}
    }
    private final Config config;
    private final byte[] memory;
    private final Line[][] lines;
    private final List<Access> history=new ArrayList<>();
    private long time;
    private int hits;
    private double totalNs;
    public Cache(Config config) {
        this.config=config;
        memory=new byte[config.memorySize];
        for(int i=0;i<memory.length;i++) memory[i]=(byte)(i%256);
        lines=new Line[config.sets()][config.ways];
        for(var set:lines) for(int i=0;i<set.length;i++) set[i]=new Line(config.blockSize);
    }
    public Access access(int address,Integer writeValue) {
        if(address<0 || address>=memory.length || (writeValue!=null && (writeValue<0||writeValue>255))) throw new IllegalArgumentException("Invalid byte address or byte value.");
        int block=address/config.blockSize, offset=address%config.blockSize, set=block%config.sets(), tag=block/config.sets();
        Line[] ways=lines[set];
        int way=-1;
        for(int i=0;i<ways.length;i++) if(ways[i].valid&&ways[i].tag==tag){way=i;break;}
        boolean hit=way>=0;
        double ns=config.hitNs;
        String detail;
        if(hit){hits++;detail="Tag matched";}
        else {
            for(int i=0;i<ways.length;i++) if(!ways[i].valid){way=i;break;}
            if(way<0){
                way=0;
                for(int i=1;i<ways.length;i++) if(age(ways[i])<age(ways[way]))way=i;
            }
            Line victim=ways[way]; detail="Load block "+block+" into set "+set+", way "+way;
            if(victim.valid) {
                detail+="; evict block "+victim.block;
                if(victim.dirty){System.arraycopy(victim.data,0,memory,victim.block*config.blockSize,config.blockSize);ns+=config.penaltyNs;detail+=" (write back)";}
            }
            System.arraycopy(memory,block*config.blockSize,victim.data,0,config.blockSize);
            victim.valid=true;victim.dirty=false;victim.tag=tag;victim.block=block;victim.loaded=time;
            ns+=config.penaltyNs;
        }
        Line line=ways[way];line.used=time++;
        if(writeValue!=null) {
            line.data[offset]=(byte)(int)writeValue;
            if(config.writePolicy==WritePolicy.THROUGH){memory[address]=(byte)(int)writeValue;ns+=config.penaltyNs;detail+="; write through";}
            else{line.dirty=true;detail+="; mark dirty";}
        }
        var access =new Access(address,block,set,tag,offset,way,hit,Byte.toUnsignedInt(line.data[offset]),writeValue!=null,detail,ns);
        history.add(access);totalNs+=ns;return access;
    }
    private long age(Line line){return config.replacement==Replacement.FIFO?line.loaded:line.used;}
    public List<LineView> lines(){return lines(0,config.sets());}
    public List<LineView> lines(int firstSet,int lastSet){
        var result=new ArrayList<LineView>();
        for(int set=firstSet;set<Math.min(lastSet,lines.length);set++)for(int way=0;way<lines[set].length;way++){
            Line line=lines[set][way];
            StringBuilder data=new StringBuilder();
            for(int i=0;i<Math.min(16,line.data.length);i++)data.append(String.format("%02X ",line.data[i]));
            if(line.data.length>16)data.append("…");
            result.add(new LineView(set,way,line.valid,line.dirty,line.tag,line.block,data.toString()));
        }
        return result;
    }
    public int memoryByte(int address){return Byte.toUnsignedInt(memory[address]);}
    public List<Access> history(){return List.copyOf(history);}
    public int hits(){return hits;}
    public int misses(){return history.size()-hits;}
    public double averageNs(){return history.isEmpty()?0:totalNs/history.size();}
    public Config config(){return config;}
}
