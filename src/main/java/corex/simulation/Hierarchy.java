package corex.simulation;

import java.util.*;

/** Educational sequential lookup with fills into faster levels. */
public final class Hierarchy {
    public record Level(String name,int blocks,double ns) {
        public Level{if(blocks<1||!Double.isFinite(ns)||ns<=0)throw new IllegalArgumentException("Positive capacity and latency required.");}
    }
    public record Access(int block,String source,List<String> path,double elapsedNs){}
    private final List<Level> levels;
    private final List<LinkedHashSet<Integer>> contents=new ArrayList<>();
    private final List<Access> history=new ArrayList<>();
    public Hierarchy(List<Level> levels){
        if(levels.size()<2)throw new IllegalArgumentException("Provide at least two levels.");
        this.levels=List.copyOf(levels);
        for(int i=0;i<levels.size();i++)contents.add(new LinkedHashSet<>());
    }
    public Access access(int block){
        if(block<0||block>=levels.getLast().blocks())throw new IllegalArgumentException("Block is outside storage.");
        int source=levels.size()-1;double elapsed=0;var path=new ArrayList<String>();
        for(int i=0;i<levels.size();i++){
            elapsed+=levels.get(i).ns(); path.add(levels.get(i).name());
            if(contents.get(i).contains(block)||i==levels.size()-1){source=i;break;}
        }
        for(int i=source;i>=0;i--){
            var set=contents.get(i);
            set.remove(block);set.add(block);
            if(set.size()>levels.get(i).blocks())set.removeFirst();
        }
        var result=new Access(block,levels.get(source).name(),List.copyOf(path),elapsed);history.add(result);return result;
    }
    public List<Level> levels(){return levels;}
    public List<Integer> content(int index){return List.copyOf(contents.get(index));}
    public List<Access> history(){return List.copyOf(history);}
}
