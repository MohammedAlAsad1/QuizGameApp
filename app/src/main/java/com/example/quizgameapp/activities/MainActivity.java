package com.example.quizgameapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizgameapp.R;

public class MainActivity extends AppCompatActivity {

    private Button btnCreateQuiz;
    private Button btnCreateGroup;
    private Button btnJoinGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        btnCreateQuiz = findViewById(R.id.btn_create_quiz);
        btnCreateGroup = findViewById(R.id.btn_create_group);
        btnJoinGroup = findViewById(R.id.btn_join_group);
    }

    private void setupClickListeners() {
        btnCreateQuiz.setOnClickListener(v -> {
            // فتح اختيار الملف
            openFilePicker();
        });

        btnCreateGroup.setOnClickListener(v -> {
            // إنشاء مجموعة جديدة (كمدرس)
            Intent intent = new Intent(MainActivity.this, TeacherActivity.class);
            startActivity(intent);
        });

        btnJoinGroup.setOnClickListener(v -> {
            // انضمام للمجموعة (كطالب)
            Intent intent = new Intent(MainActivity.this, JoinActivity.class);
            startActivity(intent);
        });
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        String[] mimeTypes = {
                "application/vnd.ms-excel",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        startActivityForResult(Intent.createChooser(intent, "اختر ملف الأسئلة"), 100);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            if (data.getData() != null) {
                // تمرير الملف إلى TeacherActivity مع البيانات
                Intent intent = new Intent(MainActivity.this, TeacherActivity.class);
                intent.setData(data.getData());
                startActivity(intent);
            }
        }
    }
}