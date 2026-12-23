package corex.ui;

import com.google.gson.Gson;
import corex.persistence.Settings;
import java.awt.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;

final class PracticePanel extends LabPage {
    private record Question(String chapter,String difficulty,String type,String prompt,String[] options,String answer,String solution) {}
    private final List<Question> questions;
    private final JComboBox<String> chapter,difficulty;
    private final JLabel progress=Ui.title("");
    private final JTextArea question=Ui.explanation(""),feedback=Ui.explanation("");
    private final JPanel answerPanel=new JPanel(new BorderLayout());
    private final JTextField answer=field("",22);
    private final JComboBox<String> options=new JComboBox<>();
    private final Settings settings;
    private int index;
    private List<Question> filtered;
    private boolean answered;
    PracticePanel(Settings settings){
        super("Learning and practice","COE380   /   Guided chapter exercises, calculation questions and simulation challenges");
        this.settings=settings;
        try(var stream=PracticePanel.class.getResourceAsStream("/corex/questions.json")){
            if(stream==null)throw new IllegalStateException("Missing questions.");
            questions=List.of(new Gson().fromJson(new InputStreamReader(stream,StandardCharsets.UTF_8),Question[].class));
        }catch(Exception e){throw new IllegalStateException("Unable to load practice content.",e);}
        chapter=new JComboBox<>(new String[]{"All chapters","Introduction","Chapter 6","Chapter 7","Chapter 7 plus","Chapter 8"});
        difficulty=new JComboBox<>(new String[]{"All levels","Beginner","Intermediate"});
        addRow(chapter,difficulty,Ui.button("Apply",this::filter),progress);
        JPanel page=Ui.card(new BorderLayout(8,12));question.setFont(new Font("Segoe UI",Font.PLAIN,20));question.setRows(4);
        page.add(question,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout());center.setOpaque(false);
        center.add(answerPanel,BorderLayout.NORTH);feedback.setRows(8);feedback.setFont(new Font("Segoe UI",Font.PLAIN,17));center.add(feedback);
        page.add(center);
        page.add(Ui.row(Ui.primary("Check answer",this::check),Ui.button("Solution",()->feedback.setText(filtered.get(index).solution())),Ui.button("Next question",()->{index=(index+1)%filtered.size();showQuestion();})),BorderLayout.SOUTH);
        content.add(page);filter();
    }
    private void filter(){
        var next=questions.stream().filter(q->(chapter.getSelectedIndex()==0||q.chapter.equals(chapter.getSelectedItem()))&&(difficulty.getSelectedIndex()==0||q.difficulty.equals(difficulty.getSelectedItem()))).toList();
        if(next.isEmpty())throw new IllegalArgumentException("No questions in this filter.");
        filtered=next;index=0;showQuestion();
    }
    private void showQuestion(){
        var q=filtered.get(index);answered=false;question.setText(q.chapter+"  ·  "+q.difficulty+"  ·  "+q.type+"\n\n"+q.prompt);feedback.setText("");answer.setText("");
        answerPanel.removeAll();options.removeAllItems();
        if(q.options.length>0){for(String option:q.options)options.addItem(option);answerPanel.add(Ui.row(options));}
        else answerPanel.add(Ui.row(Ui.muted("Your answer"),answer));
        answerPanel.revalidate();answerPanel.repaint();updateProgress();status.setText("Question "+(index+1)+" of "+filtered.size());
    }
    private void check(){
        var q=filtered.get(index);String response=q.options.length>0?(String)options.getSelectedItem():answer.getText().trim();
        if(response==null||response.isBlank())throw new IllegalArgumentException("Enter an answer.");
        boolean correct=response.equalsIgnoreCase(q.answer);
        if(!correct && q.options.length==0 && !q.prompt.contains("binary digits")){
            try{correct=Double.parseDouble(response)==Double.parseDouble(q.answer);}catch(NumberFormatException ignored){}
        }
        if(!answered){settings.attempts++;if(correct)settings.correctAnswers++;answered=true;try{settings.save();}catch(Exception e){Ui.error(this,"Could not save progress: "+e.getMessage());}}
        feedback.setText((correct?"Correct.":"Answer: "+q.answer)+"\n\n"+q.solution);updateProgress();
    }
    private void updateProgress(){progress.setText(settings.correctAnswers+" correct / "+settings.attempts+" attempts");}
}
