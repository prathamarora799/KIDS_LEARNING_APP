package com.pratham.final_prj;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.pratham.final_prj.GameResultEntity;
import com.pratham.final_prj.ResultRepo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class ColorPickerGameActivity extends AppCompatActivity {

    private TextView tvPrompt, tvResult, tvProgress, tvScore;
    private ProgressBar pbGameProgress;
    private Button btnColor1, btnColor2, btnColor3, btnPlayAgain, btnBack;

    private final Random rnd = new Random();
    private final String[] colors = {"RED", "GREEN", "BLUE"};
    private final int[] colorInts = {0xFFFF5252, 0xFF66BB6A, 0xFF42A5F5};

    private final int TOTAL_QUESTIONS = 5;
    private int currentQuestion = 0;
    private int score = 0;

    private boolean savingResult = false;
    private String childId = "child1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_color_picker_game); // ensure this is the layout name

        String fromIntent = getIntent().getStringExtra("childId");
        if (fromIntent != null && !fromIntent.isEmpty()) childId = fromIntent;

        tvPrompt = findViewById(R.id.tvPrompt);
        tvResult = findViewById(R.id.tvResult);
        tvProgress = findViewById(R.id.tvProgress);
        tvScore = findViewById(R.id.tvScore);
        pbGameProgress = findViewById(R.id.pbGameProgress);

        btnColor1 = findViewById(R.id.btnColor1);
        btnColor2 = findViewById(R.id.btnColor2);
        btnColor3 = findViewById(R.id.btnColor3);

        btnPlayAgain = findViewById(R.id.btnPlayAgain);
        btnBack = findViewById(R.id.btnBack);

        // Hide extra controls initially
        if (btnPlayAgain != null) btnPlayAgain.setVisibility(View.GONE);
        if (btnBack != null) btnBack.setVisibility(View.GONE);

        View.OnClickListener colorClick = v -> {
            if (currentQuestion > TOTAL_QUESTIONS) return; // quiz finished
            Button b = (Button) v;
            Object tagObj = b.getTag();
            int selectedIndex = -1;
            if (tagObj instanceof Integer) selectedIndex = (int) tagObj;
            else {
                try { selectedIndex = Integer.parseInt(String.valueOf(tagObj)); } catch (Exception ignored) {}
            }

            int correctIndex = -1;
            Object tagPrompt = tvPrompt.getTag();
            if (tagPrompt instanceof Integer) correctIndex = (int) tagPrompt;
            else {
                try { correctIndex = Integer.parseInt(String.valueOf(tagPrompt)); } catch (Exception ignored) {}
            }

            if (selectedIndex != -1 && correctIndex != -1 && selectedIndex == correctIndex) {
                score++;
                tvResult.setText("Correct!");
                GameUtils.playSound(ColorPickerGameActivity.this, "correct");
            } else {
                tvResult.setText("Wrong");
                GameUtils.playSound(ColorPickerGameActivity.this, "wrong");
            }
            tvScore.setText("Score: " + score);

            // next after short delay
            b.postDelayed(() -> {
                if (currentQuestion < TOTAL_QUESTIONS) setupRound();
                else finishQuiz();
            }, 700);
        };

        // attach listeners
        btnColor1.setOnClickListener(colorClick);
        btnColor2.setOnClickListener(colorClick);
        btnColor3.setOnClickListener(colorClick);

        if (btnPlayAgain != null) btnPlayAgain.setOnClickListener(v -> resetQuiz());
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        resetQuiz();
    }

    private void resetQuiz() {
        score = 0;
        currentQuestion = 0;
        tvScore.setText("Score: 0");
        tvResult.setText("");
        if (pbGameProgress != null) {
            pbGameProgress.setMax(TOTAL_QUESTIONS);
            pbGameProgress.setProgress(0);
        }
        if (btnPlayAgain != null) btnPlayAgain.setVisibility(View.GONE);
        if (btnBack != null) btnBack.setVisibility(View.GONE);
        setupRound();
    }

    private void setupRound() {
        currentQuestion++;
        if (tvProgress != null) tvProgress.setText("Question: " + currentQuestion + " / " + TOTAL_QUESTIONS);
        if (pbGameProgress != null) pbGameProgress.setProgress(currentQuestion);

        int correctIndex = rnd.nextInt(colors.length);
        if (tvPrompt != null) {
            tvPrompt.setText("Pick " + colors[correctIndex]);
            tvPrompt.setTag(correctIndex); // store correct index for click check
            tvResult.setText("");
        }

        // prepare randomized order for buttons
        List<Integer> order = new ArrayList<>();
        order.add(0); order.add(1); order.add(2);
        Collections.shuffle(order);

        Button[] btns = {btnColor1, btnColor2, btnColor3};
        for (int i = 0; i < 3; i++) {
            int colorIndex = order.get(i);
            Button b = btns[i];
            if (b == null) continue;
            // set background tint/color - using colorInts mapping
            try {
                b.setBackgroundColor(colorInts[colorIndex]);
            } catch (Exception ignored) {}
            // set a visible label (improves accessibility)
            b.setText(colors[colorIndex]);
            // tag with index so clicks map to same index space as correctIndex
            b.setTag(colorIndex);
        }
    }

    private void finishQuiz() {
        if (savingResult) return;
        savingResult = true;

        tvResult.setText("Quiz finished! Your score: " + score + " / " + TOTAL_QUESTIONS);
        if (btnPlayAgain != null) btnPlayAgain.setVisibility(View.VISIBLE);
        if (btnBack != null) btnBack.setVisibility(View.VISIBLE);

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            Toast.makeText(this, "Not signed in: result not saved", Toast.LENGTH_LONG).show();
            savingResult = false;
            return;
        }

        int correct = score;
        int incorrect = TOTAL_QUESTIONS - score;
        String message = messageForScore(score, TOTAL_QUESTIONS);

        // Build local entity and save via ResultRepo
        GameResultEntity e = new GameResultEntity();
        e.uid = uid;
        e.childId = childId;
        e.gameName = "Color Picker";
        e.score = score;
        e.totalQuestions = TOTAL_QUESTIONS;
        e.correct = correct;
        e.incorrect = incorrect;
        e.message = message;
        e.timestamp = System.currentTimeMillis();
        e.synced = false;

        ResultRepo repo = new ResultRepo(this);
        repo.saveLocal(e);
        repo.syncPending();

        Toast.makeText(this, "Result saved locally. Pending sync: " + repo.countPending(), Toast.LENGTH_SHORT).show();

        // small delay to avoid accidental double-finish
        tvResult.postDelayed(() -> savingResult = false, 1000);
    }

    private String messageForScore(int s, int total) {
        if (s >= total) return "Congratulations!";
        if (s >= total - 1) return "Very nice!";
        if (s >= total / 2) return "Good job";
        return "Keep practicing!";
    }
}
