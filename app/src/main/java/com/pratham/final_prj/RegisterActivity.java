package com.pratham.final_prj;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.*;
import com.google.firebase.firestore.*;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText nameEt, emailEt, passwordEt;
    private RadioGroup roleGroup;
    private Button registerBtn;
    private TextView loginLink;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private ProgressDialog pd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        nameEt = findViewById(R.id.nameEt);
        emailEt = findViewById(R.id.emailEt);
        passwordEt = findViewById(R.id.passwordEt);
        roleGroup = findViewById(R.id.roleGroup);
        registerBtn = findViewById(R.id.registerBtn);
        loginLink = findViewById(R.id.loginLink);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        pd = new ProgressDialog(this);
        pd.setMessage("Creating account...");
        pd.setCancelable(false);

        registerBtn.setOnClickListener(v -> onRegisterClicked());
        loginLink.setOnClickListener(v -> startActivity(new Intent(RegisterActivity.this, LoginActivity.class)));
    }

    private void onRegisterClicked() {
        String name = nameEt.getText() == null ? "" : nameEt.getText().toString().trim();
        String email = emailEt.getText() == null ? "" : emailEt.getText().toString().trim();
        String password = passwordEt.getText() == null ? "" : passwordEt.getText().toString();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedId = roleGroup.getCheckedRadioButtonId();
        if (selectedId == -1) {
            Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show();
            return;
        }

        RadioButton selectedRoleBtn = findViewById(selectedId);
        String roleLabel = selectedRoleBtn.getText() == null ? "" : selectedRoleBtn.getText().toString().trim();

        final String role;
        if (roleLabel.equalsIgnoreCase("Kid") || roleLabel.equalsIgnoreCase("👶 Kid")) role = "kid";
        else if (roleLabel.equalsIgnoreCase("Parent") || roleLabel.equalsIgnoreCase("👨‍👩‍👧 Parent")) role = "parent";
        else if (roleLabel.equalsIgnoreCase("Admin") || roleLabel.equalsIgnoreCase("⚙️ Admin")) role = "admin";
        else role = "parent"; // fallback

        pd.show();
        registerBtn.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        pd.dismiss();
                        registerBtn.setEnabled(true);
                        String msg = task.getException() != null ? task.getException().getMessage() : "Registration failed";
                        Toast.makeText(RegisterActivity.this, "Error: " + msg, Toast.LENGTH_LONG).show();
                        return;
                    }

                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                    if (firebaseUser == null) {
                        pd.dismiss();
                        registerBtn.setEnabled(true);
                        Toast.makeText(RegisterActivity.this, "Unexpected error: user is null", Toast.LENGTH_LONG).show();
                        return;
                    }

                    final String uid = firebaseUser.getUid();

                    Map<String, Object> user = new HashMap<>();
                    user.put("name", name);
                    user.put("email", email);
                    user.put("role", role);       // "kid" / "parent" / "admin"
                    user.put("active", true);
                    user.put("createdAt", FieldValue.serverTimestamp());

                    // Save user profile
                    db.collection("users").document(uid)
                            .set(user)
                            .addOnSuccessListener(aVoid -> {
                                pd.dismiss();
                                registerBtn.setEnabled(true);
                                Toast.makeText(RegisterActivity.this, "Registration Successful", Toast.LENGTH_SHORT).show();

                                // Route users based on role
                                if ("admin".equals(role)) {
                                    // Admin: go directly to admin dashboard (or to LoginActivity if you prefer)
                                    startActivity(new Intent(RegisterActivity.this, AdminDashboardActivity.class));
                                } else if ("parent".equals(role)) {
                                    // Parent: go to RoleSelectionActivity as requested
                                    startActivity(new Intent(RegisterActivity.this, RoleSelectionActivity.class));
                                } else {
                                    // Kid: go to LoginActivity (or KidDashboardActivity if you want auto-login)
                                    startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                                }
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                pd.dismiss();
                                registerBtn.setEnabled(true);
                                // Attempt to remove the newly-created auth user to avoid orphan account
                                try {
                                    FirebaseUser u = mAuth.getCurrentUser();
                                    if (u != null) u.delete();
                                } catch (Exception ignored) {}
                                Toast.makeText(RegisterActivity.this, "DB Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                });
    }
}
