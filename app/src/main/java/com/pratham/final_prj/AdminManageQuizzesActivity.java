package com.pratham.final_prj;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.*;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.firebase.firestore.*;
import java.util.*;

/**
 * Manage quizzes - list, delete, edit (title/description) and open question editor.
 * Replaces previous version: edit action now fetches quiz and shows an inline edit dialog.
 */
public class AdminManageQuizzesActivity extends AppCompatActivity {
    private static final String TAG = "AdminManageQuizzes";

    private RecyclerView rvQuizzes;
    private QuizAdapter adapter;
    private final List<QuizItem> quizzes = new ArrayList<>();
    private FirebaseFirestore db;
    private ListenerRegistration quizzesListener;
    private TextView tvEmpty;
    private View btnCreate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_manage_quizzes);

        db = FirebaseFirestore.getInstance();

        rvQuizzes = findViewById(R.id.rvQuizzes);
        tvEmpty = findViewById(R.id.tvQuizzesEmpty);
        btnCreate = findViewById(R.id.btnCreateQuiz);

        rvQuizzes.setLayoutManager(new LinearLayoutManager(this));
        adapter = new QuizAdapter(quizzes);
        rvQuizzes.setAdapter(adapter);

        if (btnCreate != null) {
            btnCreate.setOnClickListener(v -> {
                startActivity(new Intent(AdminManageQuizzesActivity.this, AdminCreateQuizActivity.class));
            });
        }

        listenQuizzes();
    }

    private void listenQuizzes() {
        if (quizzesListener != null) quizzesListener.remove();

        quizzesListener = db.collection("quizzes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Log.w(TAG, "listenQuizzes error", e);
                        Toast.makeText(AdminManageQuizzesActivity.this, "Failed to load quizzes", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    quizzes.clear();
                    if (snap != null && !snap.isEmpty()) {
                        for (DocumentSnapshot ds : snap.getDocuments()) {
                            QuizItem qi = new QuizItem();
                            qi.id = ds.getId();
                            qi.title = ds.contains("title") ? ds.getString("title") : "Untitled";
                            qi.description = ds.contains("description") ? ds.getString("description") : "";
                            // status not shown on UI by default
                            qi.status = ds.contains("status") ? ds.getString("status") : "pending";
                            qi.createdBy = ds.contains("createdBy") ? ds.getString("createdBy") : null;
                            quizzes.add(qi);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(quizzes.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    @Override
    protected void onDestroy() {
        if (quizzesListener != null) quizzesListener.remove();
        super.onDestroy();
    }

    // Delete quiz with cascade to questions
    private void deleteQuizCascade(String quizId) {
        if (quizId == null) return;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Deleting quiz...");
        pd.setCancelable(false);
        pd.show();

        CollectionReference questionsRef = db.collection("quizzes").document(quizId).collection("questions");
        questionsRef.get().addOnSuccessListener(qs -> {
            if (qs == null || qs.isEmpty()) {
                // no questions — delete quiz directly
                db.collection("quizzes").document(quizId).delete()
                        .addOnSuccessListener(aVoid -> {
                            pd.dismiss();
                            Toast.makeText(this, "Quiz deleted", Toast.LENGTH_SHORT).show();
                        }).addOnFailureListener(e -> {
                            pd.dismiss();
                            Log.w(TAG, "Failed to delete quiz doc", e);
                            Toast.makeText(this, "Failed to delete quiz: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
                return;
            }

            final int total = qs.size();
            final int[] done = {0};

            for (DocumentSnapshot ds : qs.getDocuments()) {
                if (ds == null) {
                    done[0]++;
                    continue;
                }
                ds.getReference().delete().addOnSuccessListener(aVoid -> {
                    done[0]++;
                    if (done[0] >= total) {
                        // now delete quiz doc
                        db.collection("quizzes").document(quizId).delete()
                                .addOnSuccessListener(aVoid2 -> {
                                    pd.dismiss();
                                    Toast.makeText(this, "Quiz deleted", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    pd.dismiss();
                                    Log.w(TAG, "Failed to delete quiz doc after deleting questions", e);
                                    Toast.makeText(this, "Failed deleting quiz doc: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                });
                    }
                }).addOnFailureListener(e -> {
                    done[0]++;
                    Log.w(TAG, "Failed to delete question doc", e);
                    if (done[0] >= total) {
                        pd.dismiss();
                        Toast.makeText(this, "Some deletes failed. Try again.", Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).addOnFailureListener(e -> {
            pd.dismiss();
            Log.w(TAG, "Failed to fetch questions for delete", e);
            Toast.makeText(this, "Failed to delete quiz: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    // Fetch quiz from Firestore and open edit dialog (title/description) with option to edit questions
    private void openEditDialogForQuiz(final String quizId) {
        if (quizId == null) return;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Loading quiz...");
        pd.setCancelable(false);
        pd.show();

        DocumentReference qr = db.collection("quizzes").document(quizId);
        qr.get().addOnSuccessListener(doc -> {
            pd.dismiss();
            if (doc == null || !doc.exists()) {
                Toast.makeText(this, "Quiz not found", Toast.LENGTH_SHORT).show();
                return;
            }
            String title = doc.contains("title") ? doc.getString("title") : "";
            String desc = doc.contains("description") ? doc.getString("description") : "";

            // Build a simple dialog with two EditTexts programmatically (no extra xml required)
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            layout.setPadding(pad, pad, pad, pad);

            final EditText etTitle = new EditText(this);
            etTitle.setHint("Quiz title");
            etTitle.setText(title);
            etTitle.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            layout.addView(etTitle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            final EditText etDesc = new EditText(this);
            etDesc.setHint("Quiz description (optional)");
            etDesc.setText(desc);
            etDesc.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
            layout.addView(etDesc, lp);

            AlertDialog.Builder b = new AlertDialog.Builder(this)
                    .setTitle("Edit Quiz")
                    .setView(layout)
                    .setNegativeButton("Cancel", (d, w) -> { /* nothing */ });

            b.setNeutralButton("Edit Questions", (dialog, which) -> {
                // Open the question editor activity that already exists (AdminCreateQuizActivity)
                Intent i = new Intent(AdminManageQuizzesActivity.this, AdminCreateQuizActivity.class);
                i.putExtra("quizId", quizId);
                startActivity(i);
            });

            b.setPositiveButton("Save", null); // override later to prevent auto-dismiss

            final AlertDialog dialog = b.create();
            dialog.setOnShowListener(dialogInterface -> {
                Button saveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                saveBtn.setOnClickListener(v -> {
                    String newTitle = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    String newDesc = etDesc.getText() != null ? etDesc.getText().toString().trim() : "";

                    if (newTitle.isEmpty()) {
                        etTitle.setError("Title required");
                        return;
                    }

                    // update fields
                    Map<String, Object> update = new HashMap<>();
                    update.put("title", newTitle);
                    update.put("description", newDesc);
                    update.put("updatedAt", FieldValue.serverTimestamp());

                    ProgressDialog saving = new ProgressDialog(this);
                    saving.setMessage("Saving...");
                    saving.setCancelable(false);
                    saving.show();

                    qr.update(update).addOnSuccessListener(aVoid -> {
                        saving.dismiss();
                        Toast.makeText(AdminManageQuizzesActivity.this, "Quiz updated", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }).addOnFailureListener(e -> {
                        saving.dismiss();
                        Log.w(TAG, "Failed to update quiz", e);
                        Toast.makeText(AdminManageQuizzesActivity.this, "Failed to update: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                });
            });

            dialog.show();

        }).addOnFailureListener(e -> {
            pd.dismiss();
            Log.w(TAG, "Failed to load quiz for edit", e);
            Toast.makeText(AdminManageQuizzesActivity.this, "Failed to load quiz: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    // ------- RecyclerView adapter -------
    private class QuizAdapter extends RecyclerView.Adapter<QuizAdapter.QVH> {
        private final List<QuizItem> list;
        QuizAdapter(List<QuizItem> l) { this.list = l; }

        @NonNull
        @Override
        public QVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = getLayoutInflater().inflate(R.layout.item_quiz_manage, parent, false);
            return new QVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull QVH holder, int position) {
            QuizItem q = list.get(position);
            holder.tvTitle.setText(q.title != null ? q.title : "Untitled");
            holder.tvDesc.setText(q.description != null ? q.description : "");

            holder.btnEdit.setOnClickListener(v -> {
                // NEW: fetch quiz doc and open an inline edit dialog for title/description
                openEditDialogForQuiz(q.id);
            });

            holder.btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(AdminManageQuizzesActivity.this)
                        .setTitle("Delete quiz")
                        .setMessage("Delete \"" + (q.title != null ? q.title : "this quiz") + "\" ? This will remove all its questions.")
                        .setPositiveButton("Delete", (dialog, which) -> deleteQuizCascade(q.id))
                        .setNegativeButton("Cancel", null)
                        .show();
            });

            holder.itemView.setOnClickListener(v -> {
                // open full editor (questions) if user taps card
                Intent i = new Intent(AdminManageQuizzesActivity.this, AdminCreateQuizActivity.class);
                i.putExtra("quizId", q.id);
                startActivity(i);
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class QVH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvDesc;
            ImageButton btnEdit, btnDelete;
            QVH(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvItemQuizTitle);
                tvDesc = itemView.findViewById(R.id.tvItemQuizDesc);
                btnEdit = itemView.findViewById(R.id.btnItemEdit);
                btnDelete = itemView.findViewById(R.id.btnItemDelete);
            }
        }
    }

    // simple model
    private static class QuizItem {
        String id;
        String title;
        String description;
        String status;
        String createdBy;
    }
}
