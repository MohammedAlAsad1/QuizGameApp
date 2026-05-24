package com.example.quizgameapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizgameapp.R;
import com.example.quizgameapp.models.Student;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {

    private List<Student> students = new ArrayList<>();

    public void setStudents(Map<String, Student> studentsMap) {
        students.clear();
        if (studentsMap != null) {
            students.addAll(studentsMap.values());
            // ترتيب حسب النقاط (الأعلى أولاً)
            students.sort((s1, s2) -> Integer.compare(s2.getScore(), s1.getScore()));
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student, parent, false);
        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        Student student = students.get(position);
        holder.bind(student, position + 1);
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvRank;
        private final TextView tvName;
        private final TextView tvScore;
        private final TextView tvCorrectAnswers;

        public StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tv_rank);
            tvName = itemView.findViewById(R.id.tv_name);
            tvScore = itemView.findViewById(R.id.tv_score);
            tvCorrectAnswers = itemView.findViewById(R.id.tv_correct_answers);
        }

        public void bind(Student student, int rank) {
            tvRank.setText(rank + ".");
            tvName.setText(student.getName());
            tvScore.setText(student.getScore() + " نقطة");
            tvCorrectAnswers.setText(student.getCorrectAnswers() + " صحيحة");

            // تمييز المراكز الأولى
            if (rank == 1) {
                itemView.setBackgroundColor(0xFFFFD700); // ذهبي فاتح
            } else if (rank == 2) {
                itemView.setBackgroundColor(0xFFC0C0C0); // فضي فاتح
            } else if (rank == 3) {
                itemView.setBackgroundColor(0xFFCD7F32); // برونزي فاتح
            } else {
                itemView.setBackgroundColor(0xFFFFFFFF); // أبيض
            }
        }
    }
}