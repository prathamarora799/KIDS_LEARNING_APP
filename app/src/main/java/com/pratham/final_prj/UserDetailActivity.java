package com.pratham.final_prj;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.*;
import android.view.LayoutInflater;

import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.List;

public class UserDetailActivity extends AppCompatActivity {

    private TextView tvName, tvEmail, tvRole, tvLastActivity;
    private Button btnDeactivate, btnViewChildren;
    private RecyclerView rvChildren;
    private ChildrenAdapter childrenAdapter;
    private List<ChildItem> children = new ArrayList<>();

    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_detail);

        tvName = findViewById(R.id.tvDetailName);
        tvEmail = findViewById(R.id.tvDetailEmail);
        tvRole = findViewById(R.id.tvDetailRole);
        tvLastActivity = findViewById(R.id.tvDetailLastActivity);
        btnDeactivate = findViewById(R.id.btnDeactivate);
        btnViewChildren = findViewById(R.id.btnViewChildren);
        rvChildren = findViewById(R.id.rvChildren);

        rvChildren.setLayoutManager(new LinearLayoutManager(this));
        childrenAdapter = new ChildrenAdapter(children);
        rvChildren.setAdapter(childrenAdapter);

        db = FirebaseFirestore.getInstance();

        userId = getIntent().getStringExtra("userId");
        if (userId == null) {
            Toast.makeText(this, "No user id", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadUser();

        btnDeactivate.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleDeactivate(); }
        });

        btnViewChildren.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadChildren(); }
        });
    }

    private void loadUser() {
        db.collection("users").document(userId).get().addOnSuccessListener(ds -> {
            if (ds == null || !ds.exists()) {
                Toast.makeText(UserDetailActivity.this, "User not found", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            tvName.setText(ds.contains("name") ? ds.getString("name") : "");
            tvEmail.setText(ds.contains("email") ? ds.getString("email") : "");
            tvRole.setText(ds.contains("role") ? ds.getString("role") : "");
            tvLastActivity.setText(ds.contains("lastActive") ? ds.getString("lastActive") : "N/A");

            Boolean active = ds.contains("active") ? ds.getBoolean("active") : true;
            btnDeactivate.setText(active != null && active ? "Deactivate" : "Activate");
        }).addOnFailureListener(e -> Toast.makeText(UserDetailActivity.this, "Failed to load", Toast.LENGTH_SHORT).show());
    }

    private void toggleDeactivate() {
        db.collection("users").document(userId)
                .get().addOnSuccessListener(ds -> {
                    if (ds == null) return;
                    Boolean active = ds.contains("active") ? ds.getBoolean("active") : true;
                    final boolean newVal = !(active != null && active);
                    db.collection("users").document(userId).update("active", newVal)
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    btnDeactivate.setText(newVal ? "Deactivate" : "Activate");
                                    Toast.makeText(UserDetailActivity.this, newVal ? "Activated" : "Deactivated", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(UserDetailActivity.this, "Update failed", Toast.LENGTH_SHORT).show();
                                }
                            });
                });
    }

    private void loadChildren() {
        children.clear();
        db.collection("users").document(userId).collection("children")
                .get().addOnSuccessListener(qs -> {
                    for (DocumentSnapshot ds : qs.getDocuments()) {
                        String cid = ds.getId();
                        String name = ds.contains("name") ? ds.getString("name") : "Child";
                        int age = ds.contains("age") && ds.getLong("age") != null ? ds.getLong("age").intValue() : 0;
                        children.add(new ChildItem(cid, name, age));
                    }
                    childrenAdapter.notifyDataSetChanged();
                }).addOnFailureListener(e -> Toast.makeText(UserDetailActivity.this, "Failed to load children", Toast.LENGTH_SHORT).show());
    }

    // simple child model & adapter
    static class ChildItem {
        String id, name; int age;
        ChildItem(String id, String name, int age) { this.id = id; this.name = name; this.age = age; }
    }

    static class ChildrenAdapter extends RecyclerView.Adapter<ChildrenAdapter.VH> {
        private List<ChildItem> list;
        ChildrenAdapter(List<ChildItem> l) { list = l; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH holder, int position) {
            ChildItem c = list.get(position);
            holder.t1.setText(c.name);
            holder.t2.setText("Age: " + c.age);
        }
        @Override public int getItemCount() { return list.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView t1, t2;
            VH(View v) { super(v); t1 = v.findViewById(android.R.id.text1); t2 = v.findViewById(android.R.id.text2); }
        }
    }
}
