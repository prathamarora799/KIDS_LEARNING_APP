package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class RoleSelectionActivity extends AppCompatActivity {

    private Button btnKid, btnParent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_selection);

        btnKid = findViewById(R.id.btnKid);
        btnParent = findViewById(R.id.btnParent);

        btnKid.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(RoleSelectionActivity.this, KidDashboardActivity.class));
            }
        });

        btnParent.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // For now pass a default childId. Replace with real selection if you support multiple children.
                String childId = "child1";
                Intent i = new Intent(RoleSelectionActivity.this, ScoreboardActivity.class);
                i.putExtra("childId", childId);
                startActivity(i);
            }
        });
    }
}
