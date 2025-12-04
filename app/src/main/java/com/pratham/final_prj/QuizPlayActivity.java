package com.pratham.final_prj;

import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.*;

public class QuizPlayActivity extends AppCompatActivity {
    private static final String TAG = "QuizPlayActivity";

    private TextView tvProgress, tvQuestion;
    private LinearLayout optionsLayout;
    private Button btnNext;

    private FirebaseFirestore db;
    private String quizId;
    private String childId; // id where we'll save result (users/{childId}/results or children/{childId}/results)

    private List<QuestionModel> questions = new ArrayList<>();
    private int currentIndex = 0;
    private int score = 0;

    // Option UI controls
    private final List<Button> optionButtons = new ArrayList<>();
    private Integer selectedOptionIndex = null;
    private boolean answeredThisQuestion = false;

    // sounds
    private MediaPlayer mpRight;
    private MediaPlayer mpWrong;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_play);

        tvProgress = findViewById(R.id.tvQuizProgress);
        tvQuestion = findViewById(R.id.tvQuestionText);
        optionsLayout = findViewById(R.id.optionsLayout);
        btnNext = findViewById(R.id.btnNext);

        db = FirebaseFirestore.getInstance();
        quizId = getIntent().getStringExtra("quizId");
        childId = getIntent().getStringExtra("childId");
        if (childId == null || childId.isEmpty()) childId = FirebaseAuth.getInstance().getUid();

        // prepare media players (safe - ignore missing resources gracefully)
        try {
            mpRight = MediaPlayer.create(this, R.raw.right);
        } catch (Exception e) { mpRight = null; Log.w(TAG, "right sound load failed", e); }
        try {
            mpWrong = MediaPlayer.create(this, R.raw.wronga);
        } catch (Exception e) { mpWrong = null; Log.w(TAG, "wrong sound load failed", e); }

        if (quizId == null || quizId.isEmpty()) {
            Toast.makeText(this, "No quiz selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnNext.setOnClickListener(v -> onNextClicked());

        loadQuestionsForQuiz(quizId);
    }

    private void loadQuestionsForQuiz(String quizId) {
        db.collection("quizzes").document(quizId).collection("questions")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(qs -> {
                    questions.clear();
                    for (DocumentSnapshot ds : qs.getDocuments()) {
                        QuestionModel q = new QuestionModel();
                        q.id = ds.getId();
                        q.text = ds.contains("text") ? ds.getString("text") : "";
                        List<String> opts = new ArrayList<>();
                        if (ds.contains("options")) {
                            Object o = ds.get("options");
                            if (o instanceof List) {
                                for (Object it : (List) o) opts.add(String.valueOf(it));
                            } else {
                                opts.add(String.valueOf(o));
                            }
                        }
                        q.options = opts;
                        Long ci = ds.contains("correctIndex") ? ds.getLong("correctIndex") : null;
                        q.correctIndex = ci == null ? -1 : ci.intValue();
                        questions.add(q);
                    }

                    if (questions.isEmpty()) {
                        Toast.makeText(QuizPlayActivity.this, "No questions found for this quiz", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    currentIndex = 0;
                    score = 0;
                    showQuestionAt(currentIndex);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load questions", e);
                    Toast.makeText(QuizPlayActivity.this, "Failed to load questions", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void showQuestionAt(int idx) {
        if (idx < 0 || idx >= questions.size()) return;
        QuestionModel q = questions.get(idx);
        tvProgress.setText("Q " + (idx + 1) + " / " + questions.size());
        tvQuestion.setText(q.text != null ? q.text : "");

        optionsLayout.removeAllViews();
        optionButtons.clear();
        selectedOptionIndex = null;
        answeredThisQuestion = false;

        // create option buttons
        for (int i = 0; i < (q.options == null ? 0 : q.options.size()); i++) {
            final int optionIndex = i;
            String optText = q.options.get(i);

            Button optBtn = new Button(this);
            optBtn.setText(optText);
            optBtn.setAllCaps(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 8, 0, 0);
            optBtn.setLayoutParams(lp);

            // default style
            optBtn.setBackgroundResource(android.R.drawable.btn_default);

            // add to list BEFORE setting click to ensure optionButtons is fully populated
            optionButtons.add(optBtn);
            optionsLayout.addView(optBtn);

            optBtn.setOnClickListener(v -> {
                // If already answered this question, ignore further clicks
                if (answeredThisQuestion) return;

                selectedOptionIndex = optionIndex;
                answeredThisQuestion = true;

                // immediately evaluate and give feedback
                boolean correct = (q.correctIndex >= 0 && selectedOptionIndex == q.correctIndex);
                if (correct) {
                    score++;
                    playRightSound();
                    // visual feedback: green background
                    try { optBtn.setBackgroundColor(Color.parseColor("#4CAF50")); } catch (Exception ignored) {}
                } else {
                    playWrongSound();
                    try { optBtn.setBackgroundColor(Color.parseColor("#F44336")); } catch (Exception ignored) {}
                    // highlight correct option too (if available)
                    if (q.correctIndex >= 0 && q.correctIndex < optionButtons.size()) {
                        Button correctBtn = optionButtons.get(q.correctIndex);
                        try { correctBtn.setBackgroundColor(Color.parseColor("#4CAF50")); } catch (Exception ignored) {}
                    }
                }

                // disable all options after answer
                for (Button b : optionButtons) b.setEnabled(false);
            });
        }

        // update next button label (Finish for last)
        if (idx == questions.size() - 1) btnNext.setText("Finish");
        else btnNext.setText("Next");
    }

    private void onNextClicked() {
        // if user hasn't answered but is trying to go next, force them to select
        if (!answeredThisQuestion) {
            Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show();
            return;
        }

        // move next or finish
        if (currentIndex < questions.size() - 1) {
            currentIndex++;
            showQuestionAt(currentIndex);
        } else {
            // finished quiz -> save result and show result screen
            final int total = questions.size();
            final int fScore = score; // final copy for lambdas if needed later
            saveResultToFirestore(fScore, total);
            showResultDialog(fScore, total);
        }
    }

    private void saveResultToFirestore(int score, int total) {
        if (childId == null || childId.isEmpty()) childId = FirebaseAuth.getInstance().getUid();
        if (childId == null) {
            Log.w(TAG, "No childId available; skipping result save");
            return;
        }

        Map<String, Object> map = new HashMap<>();
        map.put("quizId", quizId);
        map.put("score", score);
        map.put("totalQuestions", total);
        map.put("timestamp", FieldValue.serverTimestamp());
        map.put("uid", childId);

        // primary: users/{childId}/results
        db.collection("users").document(childId).collection("results").document()
                .set(map)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Result saved to users/{uid}/results"))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to save result to users/{uid}/results", e);
                    // fallback: top-level children/{childId}/results
                    db.collection("children").document(childId).collection("results").document()
                            .set(map)
                            .addOnSuccessListener(a -> Log.d(TAG, "Result saved fallback"))
                            .addOnFailureListener(e2 -> Log.w(TAG, "Fallback save failed", e2));
                });
    }

    private void showResultDialog(int score, int total) {
        try {
            // Make final copies so lambdas below capture effectively-final values.
            final int fScore = score;
            final int fTotal = total;

            LayoutInflater inflater = LayoutInflater.from(this);
            View v = inflater.inflate(R.layout.dialog_quiz_result, null);

            TextView tvTitle = v.findViewById(R.id.tvResultTitle);
            TextView tvScore = v.findViewById(R.id.tvResultScore);
            TextView tvMessage = v.findViewById(R.id.tvResultMessage);
            Button btnRetry = v.findViewById(R.id.btnResultRetry);
            Button btnShare = v.findViewById(R.id.btnResultShare);
            Button btnClose = v.findViewById(R.id.btnResultClose);

            tvTitle.setText("Quiz Completed!");
            tvScore.setText(fScore + " / " + fTotal);
            int percent = (fTotal == 0) ? 0 : (int) Math.round(100.0 * fScore / fTotal);
            tvMessage.setText("You scored " + percent + "%");

            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setView(v)
                    .setCancelable(false)
                    .create();

            btnRetry.setOnClickListener(x -> {
                dialog.dismiss();
                currentIndex = 0;
                this.score = 0;
                showQuestionAt(currentIndex);
            });

            btnShare.setOnClickListener(x -> {
                try {
                    db.collection("quizzes").document(quizId).get()
                            .addOnSuccessListener(doc -> {
                                String title = (doc != null && doc.exists() && doc.contains("title")) ? doc.getString("title") : "Quiz";
                                String text = "I scored " + fScore + "/" + fTotal + " in \"" + title + "\"!";
                                shareText(text);
                            }).addOnFailureListener(e -> {
                                String text = "I scored " + fScore + "/" + fTotal + " in a quiz!";
                                shareText(text);
                            });
                } catch (Exception ex) {
                    shareText("I scored " + fScore + "/" + fTotal + " in a quiz!");
                }
            });

            btnClose.setOnClickListener(x -> {
                dialog.dismiss();
                finish();
            });

            dialog.show();

        } catch (Exception e) {
            Log.w(TAG, "showResultDialog failed", e);
            Toast.makeText(this, "You scored " + score + " out of " + total, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void shareText(String text) {
        try {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(share, "Share your score"));
        } catch (Exception e) {
            Log.w(TAG, "shareText failed", e);
            Toast.makeText(this, "Unable to share", Toast.LENGTH_SHORT).show();
        }
    }

    private void playRightSound() {
        try {
            if (mpRight != null) {
                mpRight.seekTo(0);
                mpRight.start();
            }
        } catch (Exception e) {
            Log.w(TAG, "playRightSound error", e);
        }
    }

    private void playWrongSound() {
        try {
            if (mpWrong != null) {
                mpWrong.seekTo(0);
                mpWrong.start();
            }
        } catch (Exception e) {
            Log.w(TAG, "playWrongSound error", e);
        }
    }

    @Override
    protected void onDestroy() {
        try {
            if (mpRight != null) {
                mpRight.stop();
                mpRight.release();
                mpRight = null;
            }
        } catch (Exception ignored) {}
        try {
            if (mpWrong != null) {
                mpWrong.stop();
                mpWrong.release();
                mpWrong = null;
            }
        } catch (Exception ignored) {}
        super.onDestroy();
    }

    // simple question model
    private static class QuestionModel {
        String id;
        String text;
        List<String> options = new ArrayList<>();
        int correctIndex = -1;
    }
}
