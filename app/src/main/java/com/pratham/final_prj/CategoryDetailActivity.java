package com.pratham.final_prj;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.*;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class CategoryDetailActivity extends AppCompatActivity {

    private static final String TAG = "CategoryDetailActivity";

    private FirebaseFirestore db;
    private String categoryId;
    private String categoryName;

    private RecyclerView rv;
    private ItemAdapter adapter;
    private List<Item> items = new ArrayList<>();

    private Button btnAddItem;
    private TextView tvTitle;

    private ListenerRegistration itemsListener;
    private boolean readOnly = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_detail);

        db = FirebaseFirestore.getInstance();
        categoryId = getIntent().getStringExtra("categoryId");
        categoryName = getIntent().getStringExtra("categoryName");

        // Read readonly flag (default false)
        readOnly = getIntent().getBooleanExtra("readonly", false);

        tvTitle = findViewById(R.id.tvCategoryTitle);
        rv = findViewById(R.id.rvCategoryItems);
        btnAddItem = findViewById(R.id.btnAddItem);

        if (categoryId == null) {
            Toast.makeText(this, "Category id missing", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        tvTitle.setText(categoryName != null ? categoryName : "Category");

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ItemAdapter(items);
        rv.setAdapter(adapter);

        // If readonly (kid view) hide add button and do NOT attach listener.
        if (readOnly) {
            btnAddItem.setVisibility(View.GONE);
        } else {
            btnAddItem.setVisibility(View.VISIBLE);
            btnAddItem.setOnClickListener(v -> showAddItemDialog());
        }

        listenItems();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (itemsListener != null) itemsListener.remove();
    }

    private void showAddItemDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null, false);
        final EditText etTitle = view.findViewById(R.id.etItemTitle);
        final EditText etImage = view.findViewById(R.id.etImageName);
        final EditText etSound = view.findViewById(R.id.etSoundName);

        new AlertDialog.Builder(this)
                .setTitle("Add Item")
                .setView(view)
                .setPositiveButton("Add", (d, w) -> {
                    String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    String img = etImage.getText() != null ? etImage.getText().toString().trim().toLowerCase() : "";
                    String snd = etSound.getText() != null ? etSound.getText().toString().trim().toLowerCase() : "";

                    if (title.isEmpty()) {
                        Toast.makeText(this, "Enter title", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // simple validation: resource names should be lowercase, no extension
                    if (!img.isEmpty() && img.matches(".*\\.(png|jpg|jpeg)$")) {
                        Toast.makeText(this, "Image name should NOT include extension; use resource name only (e.g. lion)", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!snd.isEmpty() && snd.matches(".*\\.(mp3|wav|ogg)$")) {
                        Toast.makeText(this, "Sound name should NOT include extension; use raw resource name only (e.g. lion_roar)", Toast.LENGTH_LONG).show();
                        return;
                    }

                    Map<String, Object> doc = new HashMap<>();
                    doc.put("title", title);
                    doc.put("imageName", img);
                    doc.put("soundName", snd);
                    doc.put("createdAt", FieldValue.serverTimestamp());
                    doc.put("createdBy", FirebaseAuth.getInstance().getUid());

                    db.collection("categories")
                            .document(categoryId)
                            .collection("items")
                            .add(doc)
                            .addOnSuccessListener(ref -> Toast.makeText(this, "Item added", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> {
                                Log.w(TAG, "create item failed", e);
                                Toast.makeText(this, "Failed to add item", Toast.LENGTH_LONG).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void listenItems() {
        itemsListener = db.collection("categories")
                .document(categoryId)
                .collection("items")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Log.w(TAG, "listenItems:onError", e);
                        return;
                    }
                    if (snap == null) return;

                    items.clear();
                    for (DocumentSnapshot ds : snap.getDocuments()) {
                        Item it = new Item();
                        it.id = ds.getId();
                        it.title = ds.getString("title");
                        it.imageName = ds.getString("imageName");
                        it.soundName = ds.getString("soundName");
                        items.add(it);
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    // small data holder
    public static class Item {
        public String id;
        public String title;
        public String imageName;
        public String soundName;
    }

    // adapter shows title, thumbnail (if resource exists) and play button
    private class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.VH> {

        private final List<Item> list;

        ItemAdapter(List<Item> list) { this.list = list; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category_item, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Item it = list.get(position);
            holder.tv.setText(it.title != null ? it.title : "Untitled");

            // load drawable by name (resource must be in res/drawable, name lowercase, no extension)
            String imgName = (it.imageName == null) ? "" : it.imageName.trim().toLowerCase();
            if (!imgName.isEmpty()) {
                int resId = getResources().getIdentifier(imgName, "drawable", getPackageName());
                if (resId != 0) {
                    holder.thumb.setImageResource(resId);
                } else {
                    // placeholder if drawable not found
                    holder.thumb.setImageResource(android.R.drawable.ic_menu_report_image);
                }
            } else {
                holder.thumb.setImageResource(android.R.drawable.ic_menu_report_image);
            }

            // play sound when play button tapped
            holder.play.setOnClickListener(v -> {
                String snd = (it.soundName == null) ? "" : it.soundName.trim().toLowerCase();
                if (snd.isEmpty()) {
                    Toast.makeText(CategoryDetailActivity.this, "No sound provided", Toast.LENGTH_SHORT).show();
                    return;
                }

                // check raw resource existence
                int rawId = getResources().getIdentifier(snd, "raw", getPackageName());
                if (rawId == 0) {
                    Toast.makeText(CategoryDetailActivity.this, "Sound not found in raw: " + snd, Toast.LENGTH_LONG).show();
                    return;
                }

                // use your GameUtils helper
                GameUtils.playSound(CategoryDetailActivity.this, snd);
            });

            // clicking the whole item could optionally play sound too or open detail — keep it simple:
            holder.itemView.setOnClickListener(v -> {
                String snd = (it.soundName == null) ? "" : it.soundName.trim().toLowerCase();
                int rawId = snd.isEmpty() ? 0 : getResources().getIdentifier(snd, "raw", getPackageName());
                if (rawId != 0) {
                    GameUtils.playSound(CategoryDetailActivity.this, snd);
                } else {
                    Toast.makeText(CategoryDetailActivity.this, it.title, Toast.LENGTH_SHORT).show();
                }
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tv;
            android.widget.ImageView thumb;
            android.widget.ImageButton play;

            VH(View v) {
                super(v);
                tv = v.findViewById(R.id.tvItemTitle);
                thumb = v.findViewById(R.id.ivItemThumb);
                play = v.findViewById(R.id.btnPlaySound);
            }
        }
    }
}
