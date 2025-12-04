package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.*;
import com.google.firebase.firestore.*;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvRegister;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        tvRegister.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String pass = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        if (email.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);
        auth.signInWithEmailAndPassword(email, pass)
                .addOnCompleteListener(this, task -> {
                    btnLogin.setEnabled(true);
                    if (!task.isSuccessful()) {
                        String msg = task.getException() != null ? task.getException().getMessage() : "Authentication failed";
                        Log.w(TAG, "signIn failed: " + msg);
                        Toast.makeText(LoginActivity.this, "Login failed: " + msg, Toast.LENGTH_LONG).show();
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        Toast.makeText(this, "Unexpected error: user is null", Toast.LENGTH_LONG).show();
                        return;
                    }

                    final String uid = user.getUid();
                    firestore.collection("users").document(uid).get()
                            .addOnCompleteListener(docTask -> {
                                if (!docTask.isSuccessful()) {
                                    Exception e = docTask.getException();
                                    Log.w(TAG, "Failed to read user profile", e);
                                    Toast.makeText(LoginActivity.this, "Could not read profile (network/permissions).", Toast.LENGTH_LONG).show();
                                    goToRoleSelection(); // fallback
                                    return;
                                }

                                DocumentSnapshot ds = docTask.getResult();
                                if (ds == null || !ds.exists()) {
                                    Log.w(TAG, "Profile doc not found for uid: " + uid);
                                    Toast.makeText(LoginActivity.this, "Profile not found. Please register.", Toast.LENGTH_LONG).show();
                                    goToRoleSelection();
                                    return;
                                }

                                String role = ds.contains("role") ? ds.getString("role") : null;
                                Log.i(TAG, "User role fetched: " + role);

                                Boolean active = ds.contains("active") ? ds.getBoolean("active") : true;
                                if (active != null && !active) {
                                    Toast.makeText(LoginActivity.this, "Account deactivated. Contact admin.", Toast.LENGTH_LONG).show();
                                    FirebaseAuth.getInstance().signOut();
                                    return;
                                }

                                // NEW routing: parent should go to RoleSelectionActivity
                                if (role != null && role.equalsIgnoreCase("admin")) {
                                    startActivity(new Intent(LoginActivity.this, AdminDashboardActivity.class));
                                    finish();
                                } else if (role != null && role.equalsIgnoreCase("parent")) {
                                    // Parent (including kid/parent combined) -> show RoleSelection so they can choose the actual UI
                                    startActivity(new Intent(LoginActivity.this, RoleSelectionActivity.class));
                                    finish();
                                } else {
                                    // unknown -> fallback to RoleSelection
                                    goToRoleSelection();
                                }
                            });
                });
    }

    private void goToRoleSelection() {
        Intent i = new Intent(LoginActivity.this, RoleSelectionActivity.class);
        startActivity(i);
        finish();
    }
}
