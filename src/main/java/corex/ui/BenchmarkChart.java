package corex.ui;

import corex.simulation.Benchmark;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import javax.swing.JPanel;

/** A scaled comparison of the timings returned by the real workload. */
final class BenchmarkChart extends JPanel {
    enum Metric {
        MEDIAN("Median time", "ns/pass", Benchmark.Result::medianNs, false),
        MEAN("Mean time", "ns/pass", Benchmark.Result::meanNs, false),
        ELEMENT("Mean time per element", "ns/element", Benchmark.Result::nsPerElement, false),
        THROUGHPUT("Throughput", "elements/s", Benchmark.Result::elementsPerSecond, true);

        final String name, unit;
        final ToDoubleFunction<Benchmark.Result> value;
        final boolean higherBetter;
        Metric(String name,String unit,ToDoubleFunction<Benchmark.Result> value,boolean higherBetter){
            this.name=name;this.unit=unit;this.value=value;this.higherBetter=higherBetter;
        }
        @Override public String toString(){return name;}
    }

    private List<Benchmark.Result> results=List.of();
    private Metric metric=Metric.MEDIAN;

    BenchmarkChart(){
        setOpaque(false);setPreferredSize(new Dimension(420,300));
        setToolTipText("Bars use a common zero-based scale. Green identifies the best valid result for the selected metric.");
    }
    void setResults(List<Benchmark.Result> values){results=List.copyOf(values);repaint();}
    void setMetric(Metric metric){this.metric=metric;repaint();}
    int resultCount(){return results.size();}

    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(getFont().deriveFont(12f));
        FontMetrics fm=g.getFontMetrics();
        if(results.isEmpty()){
            String message="Run the benchmark to compare measured operations.";
            g.setColor(Theme.muted());g.drawString(message,Math.max(8,(getWidth()-fm.stringWidth(message))/2),getHeight()/2);
            g.dispose();return;
        }
        int left=94, right=130, top=23, bottom=25;
        int plotWidth=Math.max(1,getWidth()-left-right), plotHeight=Math.max(1,getHeight()-top-bottom);
        double max=results.stream().mapToDouble(metric.value).filter(Double::isFinite).max().orElse(0);
        double scale=max>0?max*1.08:1;
        double best=results.stream().filter(Benchmark.Result::valid).mapToDouble(metric.value).filter(Double::isFinite)
                .reduce(metric.higherBetter?Math::max:Math::min).orElse(Double.NaN);
        g.setColor(Theme.muted());
        String direction=metric.unit+"  ·  "+(metric.higherBetter?"Higher is better":"Lower is better");
        g.drawString(direction,left,14);
        String legend="Green = best valid result";
        g.setColor(Theme.accentText());g.drawString(legend,getWidth()-fm.stringWidth(legend)-5,14);
        for(int tick=0;tick<=4;tick++){
            int x=left+plotWidth*tick/4;
            g.setColor(Theme.stroke());g.drawLine(x,top,x,top+plotHeight);
            g.setColor(Theme.muted());String label=axisValue(scale*tick/4);
            g.drawString(label,x-fm.stringWidth(label)/2,top+plotHeight+19);
        }
        double row=plotHeight/(double)results.size();
        for(int i=0;i<results.size();i++){
            Benchmark.Result result=results.get(i);
            double value=metric.value.applyAsDouble(result);
            int center=(int)(top+row*(i+.5));
            int height=Math.max(4,Math.min(27,(int)(row*.64)));
            int width=(int)Math.round(Math.max(0,Math.min(1,value/scale))*plotWidth);
            boolean fastest=result.valid()&&Double.compare(value,best)==0;
            g.setColor(Theme.text());
            g.drawString(operationName(result.operation()),6,center+(fm.getAscent()-fm.getDescent())/2);
            g.setColor(!result.valid()?Theme.RED:fastest?Theme.accentText():Theme.primary());
            if(width>0)g.fillRoundRect(left,center-height/2,width,height,Math.min(12,height),Math.min(12,height));
            g.setColor(fastest?Theme.accentText():Theme.text());
            g.drawString(String.format(Locale.US,"%,.2f",value),left+width+8,center+(fm.getAscent()-fm.getDescent())/2);
        }
        g.dispose();
    }
    private static String operationName(Benchmark.Operation op){
        return switch(op){case ADD->"Addition";case SUBTRACT->"Subtraction";case MULTIPLY->"Multiply";
            case DIVIDE->"Divide";case LOG->"Logarithm";case SQRT->"Square root";case POWER->"Power";};
    }
    private static String axisValue(double value){
        if(value>=1e9)return String.format(Locale.US,"%.1fB",value/1e9);
        if(value>=1e6)return String.format(Locale.US,"%.1fM",value/1e6);
        if(value>=1e3)return String.format(Locale.US,"%.1fk",value/1e3);
        return String.format(Locale.US,value>=10?"%.0f":"%.2f",value);
    }
}
