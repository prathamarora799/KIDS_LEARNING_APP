package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.*;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AdminDashboard";

    private TextView tvTotalUsers, tvTotalParents, tvTotalQuizzes, tvPendingQuizzes;
    private RecyclerView rvUsers;
    private UserListAdapter adapter;
    private final List<UserItem> users = new ArrayList<>();
    private FirebaseFirestore db;
    private ListenerRegistration usersListener;

    private Button btnAddCategory, btnManageQuizzes, btnCategories, btnManageAllQuizzes;
    private View btnAdminLogout;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();

        // --- Find Views ---
        tvTotalUsers = safeFindTextView(R.id.tvTotalUsers);
        tvTotalParents = safeFindTextView(R.id.tvTotalParents);
        tvTotalQuizzes = safeFindTextView(R.id.tvTotalQuizzes);
        tvPendingQuizzes = safeFindTextView(R.id.tvPendingQuizzes);

        rvUsers = safeFindRecycler(R.id.rvUsers);

        btnAddCategory = safeFindButton(R.id.btnAddCategory);
        btnManageQuizzes = safeFindButton(R.id.btnManageQuizzes);
        btnCategories = safeFindButton(R.id.btnCategories);
        btnManageAllQuizzes = safeFindButton(R.id.btnManageAllQuizzes); // NEW BUTTON

        btnAdminLogout = findViewById(R.id.btnAdminLogout);

        // Set up RecyclerView
        if (rvUsers != null) {
            rvUsers.setLayoutManager(new LinearLayoutManager(this));
            adapter = new UserListAdapter(users, new UserListAdapter.OnItemClickListener() {
                @Override
                public void onItemClick(UserItem item) {
                    Intent i = new Intent(AdminDashboardActivity.this, UserDetailActivity.class);
                    i.putExtra("userId", item.uid);
                    startActivity(i);
                }

                @Override
                public void onToggleActive(UserItem item) {
                    toggleUserActive(item);
                }
            });
            rvUsers.setAdapter(adapter);
        }

        // Buttons
        if (btnAddCategory != null)
            btnAddCategory.setOnClickListener(v -> showAddCategoryDialog());

        if (btnCategories != null)
            btnCategories.setOnClickListener(v -> startActivity(new Intent(this, CategoryListActivity.class)));

        if (btnManageQuizzes != null)
            btnManageQuizzes.setOnClickListener(v -> startActivity(new Intent(this, AdminCreateQuizActivity.class)));

        // NEW BUTTON – opens Edit/Delete Quiz List
        if (btnManageAllQuizzes != null)
            btnManageAllQuizzes.setOnClickListener(v ->
                    startActivity(new Intent(this, AdminManageQuizzesActivity.class)));

        if (btnAdminLogout != null)
            btnAdminLogout.setOnClickListener(v -> logoutAdmin());

        attachUsersListener();
        refreshCounts();
        loadQuizCounts();
    }

    // Utility safe finders
    private TextView safeFindTextView(int id) {
        View v = findViewById(id);
        return (v instanceof TextView) ? (TextView) v : null;
    }

    private Button safeFindButton(int id) {
        View v = findViewById(id);
        return (v instanceof Button) ? (Button) v : null;
    }

    private RecyclerView safeFindRecycler(int id) {
        View v = findViewById(id);
        return (v instanceof RecyclerView) ? (RecyclerView) v : null;
    }

    // Logout
    private void logoutAdmin() {
        FirebaseAuth.getInstance().signOut();
        Intent i = new Intent(AdminDashboardActivity.this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // Toggle user activation
    private void toggleUserActive(UserItem item) {
        boolean newState = !item.active;

        db.collection("users").document(item.uid)
                .update("active", newState)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, newState ? "User Activated" : "User Deactivated", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // Listen to users
    private void attachUsersListener() {
        if (usersListener != null) usersListener.remove();

        usersListener = db.collection("users")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;

                    users.clear();
                    for (DocumentSnapshot ds : snap) {
                        String role = ds.getString("role");
                        if ("admin".equals(role)) continue;

                        UserItem ui = new UserItem();
                        ui.uid = ds.getId();
                        ui.name = ds.getString("name");
                        ui.email = ds.getString("email");
                        ui.role = role;
                        ui.active = Boolean.TRUE.equals(ds.getBoolean("active"));
                        users.add(ui);
                    }
                    adapter.notifyDataSetChanged();
                    updateCountsClientSide();
                });
    }

    // Counts
    private void refreshCounts() {
        db.collection("users").get().addOnSuccessListener(qs -> {
            int count = 0;
            for (DocumentSnapshot ds : qs) {
                if (!"admin".equals(ds.getString("role"))) count++;
            }
            tvTotalUsers.setText(String.valueOf(count));
            tvTotalParents.setText(String.valueOf(count));
        });
    }

    private void updateCountsClientSide() {
        tvTotalUsers.setText(String.valueOf(users.size()));
        tvTotalParents.setText(String.valueOf(users.size()));
    }

    private void loadQuizCounts() {
        db.collection("quizzes").get().addOnSuccessListener(qs ->
                tvTotalQuizzes.setText(String.valueOf(qs.size())));

        db.collection("quizzes").whereEqualTo("status", "pending").get()
                .addOnSuccessListener(qs ->
                        tvPendingQuizzes.setText(String.valueOf(qs.size())));
    }

    // Category creation
    private void showAddCategoryDialog() {
        EditText input = new EditText(this);
        input.setHint("Enter Category");

        new AlertDialog.Builder(this)
                .setTitle("Add Category")
                .setView(input)
                .setPositiveButton("Add", (d, w) -> createCategory(input.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createCategory(String name) {
        if (name.isEmpty()) return;

        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("createdAt", FieldValue.serverTimestamp());
        map.put("createdBy", FirebaseAuth.getInstance().getUid());

        db.collection("categories")
                .add(map)
                .addOnSuccessListener(r -> Toast.makeText(this, "Created", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        if (usersListener != null) usersListener.remove();
        super.onDestroy();
    }

    public static class UserItem {
        public String uid;
        public String name;
        public String email;
        public String role;
        public boolean active;
    }
}
