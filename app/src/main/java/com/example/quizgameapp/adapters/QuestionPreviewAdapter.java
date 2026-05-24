package com.example.quizgameapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizgameapp.R;
import com.example.quizgameapp.models.Question;

import java.util.ArrayList;
import java.util.List;

public class QuestionPreviewAdapter extends RecyclerView.Adapter<QuestionPreviewAdapter.QuestionViewHolder> {

    private List<Question> questions;
    private List<Boolean> sendStatus;
    private OnQuestionActionListener listener;

    public interface OnQuestionActionListener {
        void onEditClick(int position, Question question);
        void onDeleteClick(int position);
        void onSendStatusChanged(int position, boolean isSelected);
    }

    public QuestionPreviewAdapter(List<Question> questions, OnQuestionActionListener listener) {
        this.questions = new ArrayList<>(questions);
        this.listener = listener;
        this.sendStatus = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            sendStatus.add(true);
        }
    }

    @NonNull
    @Override
    public QuestionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_question_preview, parent, false);
        return new QuestionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuestionViewHolder holder, int position) {
        Question question = questions.get(position);
        holder.bind(question, position);
    }

    @Override
    public int getItemCount() {
        return questions.size();
    }

    public List<Question> getSelectedQuestions() {
        List<Question> selected = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            if (sendStatus.get(i)) {
                selected.add(questions.get(i));
            }
        }
        return selected;
    }

    public void updateQuestion(int position, Question newQuestion) {
        questions.set(position, newQuestion);
        notifyItemChanged(position);
    }

    public void deleteQuestion(int position) {
        questions.remove(position);
        sendStatus.remove(position);
        notifyItemRemoved(position);
        notifyItemRangeChanged(position, questions.size());
    }

    class QuestionViewHolder extends RecyclerView.ViewHolder {
        TextView tvQuestionNumber, tvQuestionText, tvOptions, tvCorrectAnswer;
        CheckBox cbSend;
        Button btnEdit, btnDelete;

        public QuestionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvQuestionNumber = itemView.findViewById(R.id.tv_question_number);
            tvQuestionText = itemView.findViewById(R.id.tv_question_text);
            tvOptions = itemView.findViewById(R.id.tv_options);
            tvCorrectAnswer = itemView.findViewById(R.id.tv_correct_answer);
            cbSend = itemView.findViewById(R.id.cb_send);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }

        void bind(Question question, int position) {
            tvQuestionNumber.setText("السؤال " + (position + 1));
            tvQuestionText.setText(question.getText());

            StringBuilder optionsStr = new StringBuilder();
            if (question.getOptions() != null) {
                String[] letters = {"أ", "ب", "ج", "د"};
                for (int i = 0; i < question.getOptions().size(); i++) {
                    optionsStr.append(letters[i]).append(". ").append(question.getOptions().get(i)).append("\n");
                }
            }
            tvOptions.setText(optionsStr.toString());

            String[] letters = {"أ", "ب", "ج", "د"};
            int correctIndex = question.getCorrectAnswerIndex();
            tvCorrectAnswer.setText("✅ الإجابة الصحيحة: " + letters[correctIndex]);

            cbSend.setChecked(sendStatus.get(position));

            cbSend.setOnCheckedChangeListener((buttonView, isChecked) -> {
                sendStatus.set(position, isChecked);
                if (listener != null) {
                    listener.onSendStatusChanged(position, isChecked);
                }
            });

            btnEdit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEditClick(position, question);
                }
            });

            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(position);
                }
            });
        }
    }
}