package com.pratham.final_prj;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class NumberActivity extends AppCompatActivity {

    private static final String TAG = "NumberActivity";
    private RecyclerView recyclerView;
    private NumberAdapter adapter;
    private List<String> numbers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_number); // make sure activity_number.xml has a RecyclerView with id recyclerView

        recyclerView = findViewById(R.id.recyclerView);
        if (recyclerView == null) {
            String err = "RecyclerView with id R.id.recyclerView not found in activity_number.xml";
            Log.e(TAG, err);
            Toast.makeText(this, err, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Prepare numbers 1..6 (adapter expects "1","2",... so it can build resource names like num1 and n1)
        numbers = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            numbers.add(String.valueOf(i));
        }

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NumberAdapter(this, numbers); // pass Context + list
        recyclerView.setAdapter(adapter);
    }
}
