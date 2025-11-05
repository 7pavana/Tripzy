package com.tripzy.app.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.tripzy.app.MainActivityJava;
import com.tripzy.app.R;
import com.tripzy.app.utils.FirebaseManager;

public class SignUpActivity extends AppCompatActivity {

    private EditText nameField, emailField, passwordField, confirmPasswordField;
    private Button signUpButton;
    private TextView loginLink;
    private FirebaseAuth mAuth;
    private FirebaseManager firebaseManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Make status bar transparent to show gradient
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        );

        // Hide the action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        mAuth = FirebaseAuth.getInstance();
        firebaseManager = FirebaseManager.getInstance();

        initializeViews();
        setupListeners();
    }

    private void initializeViews() {
        nameField = findViewById(R.id.name_field);
        emailField = findViewById(R.id.email_field);
        passwordField = findViewById(R.id.password_field);
        confirmPasswordField = findViewById(R.id.confirm_password_field);
        signUpButton = findViewById(R.id.signup_button);
        loginLink = findViewById(R.id.login_link);
    }

    private void setupListeners() {
        signUpButton.setOnClickListener(v -> signUpUser());
        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void signUpUser() {
        String name = nameField.getText().toString().trim();
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString().trim();
        String confirmPassword = confirmPasswordField.getText().toString().trim();

        // Validation
        if (TextUtils.isEmpty(name)) {
            nameField.setError("Name is required");
            return;
        }

        if (TextUtils.isEmpty(email)) {
            emailField.setError("Email is required");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            passwordField.setError("Password is required");
            return;
        }

        if (password.length() < 6) {
            passwordField.setError("Password must be at least 6 characters");
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordField.setError("Please confirm your password");
            return;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordField.setError("Passwords do not match");
            return;
        }

        signUpButton.setEnabled(false);
        signUpButton.setText("Creating Account...");

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // Update display name
                            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                    .setDisplayName(name)
                                    .build();

                            user.updateProfile(profileUpdates)
                                    .addOnCompleteListener(profileTask -> {
                                        // Create user profile in Firestore
                                        createUserProfile(name);
                                    });
                        }
                    } else {
                        signUpButton.setEnabled(true);
                        signUpButton.setText("CREATE ACCOUNT");

                        String errorMessage = "Sign up failed";
                        if (task.getException() != null) {
                            errorMessage = task.getException().getMessage();
                        }
                        Toast.makeText(SignUpActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void createUserProfile(String name) {
        firebaseManager.createUserProfile(name, new FirebaseManager.OnCompleteCallback() {
            @Override
            public void onSuccess() {
                signUpButton.setEnabled(true);
                signUpButton.setText("CREATE ACCOUNT");
                Toast.makeText(SignUpActivity.this,
                        "Welcome to Tripzy! Account created successfully!",
                        Toast.LENGTH_SHORT).show();
                navigateToMainActivity();
            }

            @Override
            public void onFailure(String error) {
                signUpButton.setEnabled(true);
                signUpButton.setText("CREATE ACCOUNT");
                Toast.makeText(SignUpActivity.this,
                        "Account created, but profile setup failed. You can still use the app!",
                        Toast.LENGTH_SHORT).show();
                navigateToMainActivity();
            }
        });
    }

    private void navigateToMainActivity() {
        startActivity(new Intent(SignUpActivity.this, MainActivityJava.class));
        finish();
    }
}
