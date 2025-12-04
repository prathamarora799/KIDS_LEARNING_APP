package com.pratham.final_prj;

import static com.pratham.final_prj.R.id.rvLetters;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.*;
import java.util.*;

public class AlphabetActivity extends AppCompatActivity {

    private RecyclerView rvLetters;
    private LetterAdapter adapter;
    private List<String> letters;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alphabet);

        // ensure view exists in the layout (see activity_alphabet.xml below)
        rvLetters = findViewById(R.id.rvLetters);

        // prepare letter list (A - F)
        letters = Arrays.asList("A","B","C","D","E","F");

        adapter = new LetterAdapter(this, letters);
        rvLetters.setLayoutManager(new GridLayoutManager(this, 2, RecyclerView.VERTICAL, false));
        rvLetters.setAdapter(adapter);
    }
}
