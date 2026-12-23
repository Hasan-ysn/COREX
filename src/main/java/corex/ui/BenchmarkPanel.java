package corex.ui;

import corex.simulation.Benchmark;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Actual Java array-workload measurements, separate from theoretical CPU timing. */
final class BenchmarkPanel extends LabPage {
    private final JTextField warm=field("200",4),trials=field("7",3),passes=field("500",5);
    private final DefaultTableModel results=model("Operation","Median (ns)","Mean (ns)","Min (ns)","Max (ns)","ns/element","Elements/s","Valid");
    private final BenchmarkChart chart=new BenchmarkChart();
    private final JButton run=Ui.primary("Benchmark",this::measure);
    private final JButton cancel=Ui.button("Cancel",this::cancel);
    private SwingWorker<List<Benchmark.Result>,Void> worker;

    BenchmarkPanel(){
        super("Measured benchmarking","Compare actual arithmetic workloads on this computer.");
        addRow(Ui.muted("Warm-ups"),warm,Ui.muted("Trials"),trials,Ui.muted("Passes/trial"),passes,run,cancel);
        cancel.setEnabled(false);
        JPanel graph=Ui.card(new BorderLayout(6,6));
        JPanel graphHeader=new JPanel(new BorderLayout());graphHeader.setOpaque(false);
        graphHeader.add(Ui.title("Operation comparison"),BorderLayout.WEST);
        JComboBox<BenchmarkChart.Metric> metrics=new JComboBox<>(BenchmarkChart.Metric.values());
        metrics.addActionListener(e->chart.setMetric((BenchmarkChart.Metric)metrics.getSelectedItem()));
        graphHeader.add(metrics,BorderLayout.EAST);graph.add(graphHeader,BorderLayout.NORTH);graph.add(chart);
        JPanel data=Ui.card(new BorderLayout(4,6));data.add(Ui.title("Measured results"),BorderLayout.NORTH);
        JTable table=new JTable(results);table.setRowHeight(20);table.getTableHeader().setReorderingAllowed(false);
        table.setFont(table.getFont().deriveFont(12f));table.getTableHeader().setFont(table.getFont());
        int[] widths={85,94,94,85,85,90,140,46};
        for(int i=0;i<widths.length;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JScrollPane rows=new JScrollPane(table);rows.setPreferredSize(new Dimension(500,184));data.add(rows);
        JLabel explanation=Ui.muted("Times are per pass (1,000 float elements). Includes Java overhead. Warm-ups are excluded.");
        explanation.setFont(explanation.getFont().deriveFont(12f));data.add(explanation,BorderLayout.SOUTH);
        content.add(graph,BorderLayout.CENTER);content.add(data,BorderLayout.SOUTH);
        status.setText("Ready to measure · Actual JVM workload timing");
    }

    private void measure(){
        if(worker!=null&&!worker.isDone())return;
        int w=integer(warm),t=integer(trials),p=integer(passes);
        if(w<0||t<1||t>30||p<1||p>100000)throw new IllegalArgumentException("Warm-ups ≥ 0, trials 1–30 and passes 1–100000.");
        displayResults(List.of());status.setText("Benchmark running…");run.setEnabled(false);cancel.setEnabled(true);
        worker=new SwingWorker<>(){
            @Override protected List<Benchmark.Result> doInBackground(){return Benchmark.run(w,t,p,this::isCancelled);}
            @Override protected void done(){
                try{displayResults(get());status.setText("Actual benchmark completed · "+System.getProperty("os.arch")+" · Java "+Runtime.version());}
                catch(CancellationException e){status.setText("Benchmark cancelled.");}
                catch(Exception e){status.setText("Benchmark failed: "+e.getMessage());}
                finally{run.setEnabled(true);cancel.setEnabled(false);}
            }
        };worker.execute();
    }
    private void cancel(){if(worker!=null)worker.cancel(true);}
    private void displayResults(List<Benchmark.Result> values){
        results.setRowCount(0);
        for(var r:values)results.addRow(new Object[]{r.operation(),fmt(r.medianNs()),fmt(r.meanNs()),fmt(r.minNs()),fmt(r.maxNs()),fmt(r.nsPerElement()),fmt(r.elementsPerSecond()),r.valid()});
        chart.setResults(values);
    }
    private static String fmt(double value){return String.format(Locale.US,"%,.2f",value);}

    void verifyChart(){
        var measured=Benchmark.run(200,7,500,()->false);
        displayResults(measured);
        if(measured.size()!=Benchmark.Operation.values().length||measured.stream().anyMatch(r->!r.valid()||r.medianNs()<=0)
                ||chart.resultCount()!=measured.size()||results.getRowCount()!=measured.size())
            throw new IllegalStateException("Benchmark chart/table did not receive valid measured results.");
        status.setText("Actual benchmark completed · "+System.getProperty("os.arch")+" · Java "+Runtime.version());
    }
}
