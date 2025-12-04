package com.pratham.final_prj;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.Toast;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.gridlayout.widget.GridLayout;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;



public class MatchPictureGameActivity extends AppCompatActivity {

    private TextView tvWord, tvResult, tvProgress, tvScore;
    private GridLayout grid;
    private List<Item> items;

    private int currentIndex = 0;
    private int score = 0;
    private final int TOTAL_QUESTIONS = 5;

    private boolean savingResult = false;
    private boolean waitingForNext = false;
    private String childId = "child1";

    static class Item {
        String word;
        String drawableName;
        Item(String w, String d) { word = w; drawableName = d; }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_match_picture_game);

        String getChild = getIntent().getStringExtra("childId");
        if (getChild != null) childId = getChild;

        tvWord = findViewById(R.id.tvWord);
        tvResult = findViewById(R.id.tvMatchResult);
        tvProgress = findViewById(R.id.tvProgress);
        tvScore = findViewById(R.id.tvScore);

        grid = findViewById(R.id.grid);
        grid.setColumnCount(2); // 2 columns for consistent look
        grid.setUseDefaultMargins(true);

        setupItems();
        nextQuestion();
    }

    private void setupItems() {
        items = new ArrayList<>();
        // drawable names should exist in res/drawable (a.png, b.png, ...)
        items.add(new Item("Apple", "a"));
        items.add(new Item("Ball", "b"));
        items.add(new Item("Cat", "c"));
        items.add(new Item("Dog", "d"));
        items.add(new Item("Elephant", "e"));
        items.add(new Item("Fish", "f"));
        // add more items if needed
    }

    private void nextQuestion() {
        // re-enable any behavior
        waitingForNext = false;

        if (currentIndex >= TOTAL_QUESTIONS) {
            finishQuiz();
            return;
        }

        currentIndex++;
        tvProgress.setText("Question: " + currentIndex + " / " + TOTAL_QUESTIONS);

        // shuffle and pick a target + four options (target included)
        Collections.shuffle(items);
        Item target = items.get(0);
        tvWord.setText(target.word);
        tvResult.setText("");

        // create options: take first 4 items (includes target), shuffle them
        List<Item> options = new ArrayList<>();
        for (int i = 0; i < Math.min(4, items.size()); i++) options.add(items.get(i));
        Collections.shuffle(options);

        // clear grid
        grid.removeAllViews();

        // uniform thumbnail height in dp
        final int thumbHeightDp = 140;
        final int thumbHeightPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                thumbHeightDp,
                getResources().getDisplayMetrics()
        );

        for (Item it : options) {
            final ImageButton btn = new ImageButton(this);
            // layout params for GridLayout child
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0; // let weight-like behavior: set columnSpec to '1f'
            lp.height = thumbHeightPx;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.rowSpec = GridLayout.spec(GridLayout.UNDEFINED);
            int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics());
            lp.setMargins(margin, margin, margin, margin);

            btn.setLayoutParams(lp);
            btn.setScaleType(ImageButton.ScaleType.CENTER_CROP);
            btn.setBackground(null);
            btn.setAdjustViewBounds(true);
            btn.setPadding(0,0,0,0);

            // load image by drawable name using Glide; fallback to built-in gallery icon
            int resId = getResources().getIdentifier(it.drawableName, "drawable", getPackageName());
            if (resId != 0) {
                Glide.with(this)
                        .load(resId)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_report_image)
                        .centerCrop()
                        .into(btn);
            } else {
                // resource not found -> show placeholder
                btn.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            // click handler - guard with waitingForNext to prevent multiple increments
            btn.setOnClickListener(v -> {
                if (waitingForNext) return;
                waitingForNext = true; // block further clicks until next question

                if (it.word.equals(target.word)) {
                    score++;
                    tvResult.setText("Correct!");
                    GameUtils.playSound(this, "correct");
                } else {
                    tvResult.setText("Wrong");
                    GameUtils.playSound(this, "wrong");
                }
                tvScore.setText("Score: " + score);

                // short delay then next question
                v.postDelayed(this::nextQuestion, 700);
            });

            grid.addView(btn);
        }
    }

    private void finishQuiz() {
        if (savingResult) return;  // prevents double save
        savingResult = true;

        tvResult.setText("Finished! Score: " + score + " / " + TOTAL_QUESTIONS);

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            Toast.makeText(this, "Not signed in", Toast.LENGTH_LONG).show();
            savingResult = false;
            return;
        }

        // Build local result object
        GameResultEntity e = new GameResultEntity();
        e.uid = uid;
        e.childId = childId;
        e.gameName = "Match Picture";
        e.score = score;
        e.totalQuestions = TOTAL_QUESTIONS;
        e.correct = score;
        e.incorrect = TOTAL_QUESTIONS - score;
        e.message = messageForScore(score);
        e.timestamp = System.currentTimeMillis();
        e.synced = false;

        ResultRepo repo = new ResultRepo(this);
        repo.saveLocal(e);
        repo.syncPending();

        Toast.makeText(this, "Saved! Pending: " + repo.countPending(), Toast.LENGTH_SHORT).show();

        savingResult = false;
    }

    private String messageForScore(int s) {
        if (s == TOTAL_QUESTIONS) return "Excellent!";
        if (s >= TOTAL_QUESTIONS - 1) return "Very good!";
        if (s >= TOTAL_QUESTIONS / 2) return "Good effort!";
        return "Keep practicing!";
    }
}
