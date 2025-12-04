package com.pratham.final_prj;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;            // IMPORTANT
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class AdminCreateQuizActivity extends AppCompatActivity {

    EditText etTitle, etDescription;
    Button btnAddQuestion, btnSaveQuiz;
    RecyclerView rvQuestions;
    QuestionAdapter adapter;
    List<Question> localQuestions = new ArrayList<>();

    FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_create_quiz);

        etTitle = findViewById(R.id.etQuizTitle);
        etDescription = findViewById(R.id.etQuizDescription);
        btnAddQuestion = findViewById(R.id.btnAddQuestion);
        btnSaveQuiz = findViewById(R.id.btnSaveQuiz);
        rvQuestions = findViewById(R.id.rvLocalQuestions);

        rvQuestions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new QuestionAdapter(localQuestions);
        rvQuestions.setAdapter(adapter);

        firestore = FirebaseFirestore.getInstance();

        btnAddQuestion.setOnClickListener(v -> showAddQuestionDialog());
        btnSaveQuiz.setOnClickListener(v -> saveQuizToFirestore());
    }

    private void showAddQuestionDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_question, null, false);

        final EditText etQText = view.findViewById(R.id.etQuestionText);
        final EditText etOpt1 = view.findViewById(R.id.etOpt1);
        final EditText etOpt2 = view.findViewById(R.id.etOpt2);
        final EditText etOpt3 = view.findViewById(R.id.etOpt3);
        final EditText etOpt4 = view.findViewById(R.id.etOpt4);
        final RadioGroup rgCorrect = view.findViewById(R.id.rgCorrect);
        final RadioButton rbOpt1 = view.findViewById(R.id.rbOpt1);
        final RadioButton rbOpt2 = view.findViewById(R.id.rbOpt2);
        final RadioButton rbOpt3 = view.findViewById(R.id.rbOpt3);
        final RadioButton rbOpt4 = view.findViewById(R.id.rbOpt4);

        new AlertDialog.Builder(this)
                .setTitle("Add Question")
                .setView(view)
                .setPositiveButton("Add", (dialog, which) -> {
                    String text = etQText.getText() != null ? etQText.getText().toString().trim() : "";
                    String o1 = etOpt1.getText() != null ? etOpt1.getText().toString().trim() : "";
                    String o2 = etOpt2.getText() != null ? etOpt2.getText().toString().trim() : "";
                    String o3 = etOpt3.getText() != null ? etOpt3.getText().toString().trim() : "";
                    String o4 = etOpt4.getText() != null ? etOpt4.getText().toString().trim() : "";

                    if (TextUtils.isEmpty(text) || TextUtils.isEmpty(o1) || TextUtils.isEmpty(o2)) {
                        Toast.makeText(AdminCreateQuizActivity.this, "Please provide question and at least two options", Toast.LENGTH_LONG).show();
                        return;
                    }

                    int checked = rgCorrect.getCheckedRadioButtonId();
                    int correctIndex = 0;
                    if (checked == rbOpt1.getId()) correctIndex = 0;
                    else if (checked == rbOpt2.getId()) correctIndex = 1;
                    else if (checked == rbOpt3.getId()) correctIndex = 2;
                    else if (checked == rbOpt4.getId()) correctIndex = 3;

                    List<String> opts = new ArrayList<>();
                    opts.add(o1);
                    if (!TextUtils.isEmpty(o2)) opts.add(o2);
                    if (!TextUtils.isEmpty(o3)) opts.add(o3);
                    if (!TextUtils.isEmpty(o4)) opts.add(o4);

                    if (correctIndex >= opts.size()) correctIndex = 0;

                    Question q = new Question(text, opts, correctIndex);
                    localQuestions.add(q);
                    adapter.notifyItemInserted(localQuestions.size() - 1);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveQuizToFirestore() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String desc = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";

        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Enter quiz title", Toast.LENGTH_SHORT).show();
            return;
        }
        if (localQuestions.isEmpty()) {
            Toast.makeText(this, "Add at least one question", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSaveQuiz.setEnabled(false);
        Map<String,Object> quizMap = new HashMap<>();
        quizMap.put("title", title);
        quizMap.put("description", desc);
        quizMap.put("status", "pending");
        quizMap.put("createdBy", FirebaseAuth.getInstance().getUid());
        quizMap.put("createdAt", FieldValue.serverTimestamp());

        firestore.collection("quizzes")
                .add(quizMap)
                .addOnSuccessListener(quizDocRef -> {
                    WriteBatch batch = firestore.batch();
                    for (Question q : localQuestions) {
                        DocumentReference qRef = quizDocRef.collection("questions").document();
                        Map<String,Object> qm = new HashMap<>();
                        qm.put("text", q.text);
                        qm.put("options", q.options);
                        qm.put("correctIndex", q.correctIndex);
                        qm.put("createdAt", FieldValue.serverTimestamp());
                        batch.set(qRef, qm);
                    }
                    batch.commit().addOnSuccessListener(aVoid -> {
                        Toast.makeText(AdminCreateQuizActivity.this, "Quiz saved (pending)", Toast.LENGTH_SHORT).show();
                        finish();
                    }).addOnFailureListener(e -> {
                        btnSaveQuiz.setEnabled(true);
                        Toast.makeText(AdminCreateQuizActivity.this, "Failed to save questions: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                })
                .addOnFailureListener(e -> {
                    btnSaveQuiz.setEnabled(true);
                    Toast.makeText(AdminCreateQuizActivity.this, "Failed to create quiz: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // ---------- small adapter and model ----------
    static class Question {
        String text;
        List<String> options;
        int correctIndex;
        Question(String t, List<String> opts, int idx) { text = t; options = opts; correctIndex = idx; }
    }

    static class QuestionAdapter extends RecyclerView.Adapter<QuestionAdapter.VH> {
        private final List<Question> list;
        QuestionAdapter(List<Question> l) { list = l; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Question q = list.get(position);
            holder.t1.setText("Q" + (position+1) + ": " + q.text);
            holder.t2.setText("Options: " + TextUtils.join(", ", q.options) + "  (correct=" + (q.correctIndex+1) + ")");
        }

        @Override
        public int getItemCount() { return list.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView t1, t2;
            VH(View v) { super(v); t1 = v.findViewById(android.R.id.text1); t2 = v.findViewById(android.R.id.text2); }
        }
    }
}
