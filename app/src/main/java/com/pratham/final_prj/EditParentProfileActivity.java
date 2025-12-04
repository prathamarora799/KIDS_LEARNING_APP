package com.pratham.final_prj;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class EditParentProfileActivity extends AppCompatActivity {

    private static final int REQ_PICK_IMAGE = 3001;

    private ImageView ivAvatar;
    private Button btnChoosePhoto;
    private EditText etName, etAge, etPhone, etGoal;
    private Button btnSave;
    private TextView tvEmail, tvStatus;

    private Uri selectedUri;
    private FirebaseFirestore firestore;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_parent_profile);

        ivAvatar = findViewById(R.id.ivAvatar);
        btnChoosePhoto = findViewById(R.id.btnChoosePhoto);
        etName = findViewById(R.id.etName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        etGoal = findViewById(R.id.etGoal);
        btnSave = findViewById(R.id.btnSaveProfile);
        tvEmail = findViewById(R.id.tvEmail);
        tvStatus = findViewById(R.id.tvStatus);

        firestore = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        if (uid == null) {
            Toast.makeText(this, "Sign in required", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        String email = (FirebaseAuth.getInstance().getCurrentUser() != null) ?
                FirebaseAuth.getInstance().getCurrentUser().getEmail() : "";
        tvEmail.setText(email == null ? "" : email);

        loadProfileFromFirestore();

        btnChoosePhoto.setOnClickListener(v -> pickFromGallery());
        btnSave.setOnClickListener(v -> saveProfile());
    }

    private void pickFromGallery() {
        Intent i = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(i, REQ_PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            selectedUri = data.getData();
            Glide.with(this).load(selectedUri).centerCrop().into(ivAvatar);
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void loadProfileFromFirestore() {
        tvStatus.setText("Loading...");
        firestore.collection("users").document(uid)
                .get().addOnCompleteListener(task -> {
                    tvStatus.setText("");
                    if (!task.isSuccessful()) {
                        Toast.makeText(EditParentProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    DocumentSnapshot doc = task.getResult();
                    if (doc != null && doc.exists()) {
                        String name = doc.contains("name") ? doc.getString("name") : "";
                        Long age = doc.contains("age") ? doc.getLong("age") : null;
                        String phone = doc.contains("phone") ? doc.getString("phone") : "";
                        String goal = doc.contains("goal") ? doc.getString("goal") : "";
                        String photo = doc.contains("photoUrl") ? doc.getString("photoUrl") : null;

                        etName.setText(name);
                        etAge.setText(age == null ? "" : String.valueOf(age));
                        etPhone.setText(phone);
                        etGoal.setText(goal);
                        if (photo != null && !photo.isEmpty()) {
                            Glide.with(EditParentProfileActivity.this).load(photo).centerCrop().into(ivAvatar);
                        }
                    }
                });
    }

    private void saveProfile() {
        final String name = etName.getText().toString().trim();
        final String ageS = etAge.getText().toString().trim();
        final String phone = etPhone.getText().toString().trim();
        final String goal = etGoal.getText().toString().trim();
        final int age = ageS.isEmpty() ? 0 : Integer.parseInt(ageS);

        tvStatus.setText("Saving...");
        btnSave.setEnabled(false);

        if (selectedUri != null) {
            // read bytes then call CloudinaryUnsigned uploader
            new Thread(() -> {
                InputStream is = null;
                try {
                    is = getContentResolver().openInputStream(selectedUri);
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buffer = new byte[4096];
                    int read;
                    while (is != null && (read = is.read(buffer)) != -1) baos.write(buffer, 0, read);
                    byte[] bytes = baos.toByteArray();

                    CloudinaryUploader.uploadUnsigned(bytes, new CloudinaryUploader.UploadCallback() {
                        @Override public void onSuccess(String secureUrl) {
                            runOnUiThread(() -> {
                                Map<String, Object> m = new HashMap<>();
                                m.put("name", name);
                                m.put("age", age);
                                m.put("phone", phone);
                                m.put("goal", goal);
                                m.put("photoUrl", secureUrl);
                                commitProfileMap(m);
                            });
                        }
                        @Override public void onError(String errorMessage) {
                            runOnUiThread(() -> onSaveFailed("Upload error: " + errorMessage));
                        }
                    });

                } catch (final Exception e) {
                    runOnUiThread(() -> onSaveFailed("Failed to read image: " + e.getMessage()));
                } finally {
                    try { if (is != null) is.close(); } catch (Exception ignored) {}
                }
            }).start();
        } else {
            Map<String,Object> m = new HashMap<>();
            m.put("name", name);
            m.put("age", age);
            m.put("phone", phone);
            m.put("goal", goal);
            commitProfileMap(m);
        }
    }

    private void commitProfileMap(Map<String,Object> m) {
        firestore.collection("users").document(uid)
                .set(m, SetOptions.merge())
                .addOnCompleteListener(task -> {
                    btnSave.setEnabled(true);
                    tvStatus.setText("");
                    if (task.isSuccessful()) {
                        Toast.makeText(EditParentProfileActivity.this, "Profile saved", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        onSaveFailed("Save failed: " + (task.getException() == null ? "unknown" : task.getException().getMessage()));
                    }
                });
    }

    private void onSaveFailed(String message) {
        btnSave.setEnabled(true);
        tvStatus.setText("");
        Toast.makeText(EditParentProfileActivity.this, message, Toast.LENGTH_LONG).show();
    }
}
