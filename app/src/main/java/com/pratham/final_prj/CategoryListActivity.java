package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class CategoryListActivity extends AppCompatActivity {

    private static final String TAG = "CategoryList";
    private FirebaseFirestore db;
    private RecyclerView rv;
    private CategoryAdapter adapter;
    private List<Category> categories = new ArrayList<>();
    private Button btnAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_list);

        db = FirebaseFirestore.getInstance();
        rv = findViewById(R.id.rvCategories);
        btnAdd = findViewById(R.id.btnAddCategoryTop);

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CategoryAdapter(categories, item -> {
            Intent i = new Intent(CategoryListActivity.this, CategoryDetailActivity.class);
            i.putExtra("categoryId", item.id);
            i.putExtra("categoryName", item.name);
            startActivity(i);
        });
        rv.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> showAddCategoryDialog());

        listenCategories();
    }

    private void showAddCategoryDialog() {
        final EditText et = new EditText(this);
        et.setHint("Category name (e.g. Animals)");
        new AlertDialog.Builder(this)
                .setTitle("Create Category")
                .setView(et)
                .setPositiveButton("Create", (d, w) -> {
                    String name = et.getText() != null ? et.getText().toString().trim() : "";
                    if (name.isEmpty()) { Toast.makeText(this, "Enter a name", Toast.LENGTH_SHORT).show(); return; }
                    Map<String, Object> doc = new HashMap<>();
                    doc.put("name", name);
                    doc.put("createdBy", FirebaseAuth.getInstance().getUid());
                    doc.put("createdAt", FieldValue.serverTimestamp());
                    db.collection("categories").add(doc)
                            .addOnSuccessListener(ref -> Toast.makeText(this, "Category created", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> { Log.w(TAG, "create cat failed", e); Toast.makeText(this, "Failed", Toast.LENGTH_SHORT).show(); });
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void listenCategories() {
        db.collection("categories").orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) { Log.w(TAG, "cat listen", e); return; }
                    if (snap == null) return;
                    categories.clear();
                    for (DocumentSnapshot ds : snap.getDocuments()) {
                        Category c = new Category();
                        c.id = ds.getId();
                        c.name = ds.getString("name");
                        categories.add(c);
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    public static class Category { public String id, name; }
}
