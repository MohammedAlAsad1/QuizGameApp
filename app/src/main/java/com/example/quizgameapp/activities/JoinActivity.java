package com.example.quizgameapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.quizgameapp.R;
import com.example.quizgameapp.models.Student;
import com.example.quizgameapp.utils.QRCodeHelper;
import com.example.quizgameapp.firebase.FirebaseHelper;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.UUID;

public class JoinActivity extends AppCompatActivity {

    private EditText etStudentName;
    private Button btnScanQR, btnJoin;
    private TextView tvGroupInfo;
    private ImageView ivQRPreview;

    private String scannedGroupId = "";
    private String teacherName = "";
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join);

        initViews();
        setupClickListeners();

        firebaseHelper = FirebaseHelper.getInstance();
    }

    private void initViews() {
        etStudentName = findViewById(R.id.et_student_name);
        btnScanQR = findViewById(R.id.btn_scan_qr);
        btnJoin = findViewById(R.id.btn_join);
        tvGroupInfo = findViewById(R.id.tv_group_info);
        ivQRPreview = findViewById(R.id.iv_qr_preview);

        btnJoin.setEnabled(false);
    }

    private void setupClickListeners() {
        btnScanQR.setOnClickListener(v -> startQRScanner());

        btnJoin.setOnClickListener(v -> joinGroup());
    }

    private void startQRScanner() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("امسح باركود المجموعة");
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        barcodeLauncher.launch(options);
    }

    private final androidx.activity.result.ActivityResultLauncher<ScanOptions> barcodeLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    String qrData = result.getContents();
                    QRCodeHelper.GroupData groupData = QRCodeHelper.parseGroupData(qrData);

                    if (groupData != null) {
                        scannedGroupId = groupData.groupId;
                        teacherName = groupData.teacherName;

                        tvGroupInfo.setText("المجموعة: " + scannedGroupId + "\nالأستاذ: " + teacherName);
                        tvGroupInfo.setVisibility(View.VISIBLE);
                        btnJoin.setEnabled(true);

                        Toast.makeText(this, "تم مسح الباركود بنجاح", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "باركود غير صالح", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, "تم إلغاء المسح", Toast.LENGTH_SHORT).show();
                }
            });

    private void joinGroup() {
        String studentName = etStudentName.getText().toString().trim();

        if (studentName.isEmpty()) {
            Toast.makeText(this, "الرجاء إدخال اسم الطالب", Toast.LENGTH_SHORT).show();
            return;
        }

        if (scannedGroupId.isEmpty()) {
            Toast.makeText(this, "الرجاء مسح الباركود أولاً", Toast.LENGTH_SHORT).show();
            return;
        }

        // إنشاء معرف فريد للطالب
        String studentId = UUID.randomUUID().toString();
        Student student = new Student(studentId, studentName);
        student.setGroupId(scannedGroupId);

        btnJoin.setEnabled(false);
        btnJoin.setText("جاري الانضمام...");

        firebaseHelper.joinGroup(scannedGroupId, student, new FirebaseHelper.Callback<Student>() {
            @Override
            public void onSuccess(Student student) {
                runOnUiThread(() -> {
                    Toast.makeText(JoinActivity.this, "تم الانضمام بنجاح!", Toast.LENGTH_LONG).show();

                    // الانتقال إلى واجهة الطالب
                    Intent intent = new Intent(JoinActivity.this, StudentActivity.class);
                    intent.putExtra("group_id", scannedGroupId);
                    intent.putExtra("student_id", student.getId());
                    intent.putExtra("student_name", student.getName());
                    startActivity(intent);
                    finish();
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(JoinActivity.this, "فشل الانضمام: " + error, Toast.LENGTH_SHORT).show();
                    btnJoin.setEnabled(true);
                    btnJoin.setText("انضمام للمجموعة");
                });
            }
        });
    }
}