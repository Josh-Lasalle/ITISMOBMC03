package com.example.feedchud;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.ListenerRegistration;

public class ProfileActivity extends AppCompatActivity {
    private FirebaseAuth auth;
    private FirebaseUser user;
    private GameRepository repository;
    private ListenerRegistration profileListener;
    private TextView emailView;
    private EditText usernameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        user = auth.getCurrentUser();
        repository = new GameRepository();
        emailView = findViewById(R.id.profileEmail);
        usernameView = findViewById(R.id.profileUsername);

        findViewById(R.id.profileback).setOnClickListener(v -> finish());
        findViewById(R.id.saveUsername).setOnClickListener(v -> saveUsername());
        findViewById(R.id.changePassword).setOnClickListener(v -> showChangePasswordDialog());
        findViewById(R.id.logoutback).setOnClickListener(v -> logout());
    }

    @Override protected void onStart() {
        super.onStart();
        user = auth.getCurrentUser();
        if (user == null) { goToLogin(); return; }
        emailView.setText(user.getEmail() == null ? "No email available" : user.getEmail());
        profileListener = repository.player(user.getUid()).addSnapshotListener(this, (snapshot, error) -> {
            if (error != null) {
                Toast.makeText(this, "Couldn't load profile: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            if (snapshot != null && snapshot.exists()) {
                String username = snapshot.getString("username");
                if (username == null || username.trim().isEmpty()) username = user.getDisplayName();
                if (username != null && !usernameView.hasFocus()) usernameView.setText(username);
            }
        });
    }

    @Override protected void onStop() {
        if (profileListener != null) { profileListener.remove(); profileListener = null; }
        super.onStop();
    }

    private void saveUsername() {
        if (user == null) return;
        String username = usernameView.getText().toString().trim();
        if (!username.matches("[A-Za-z0-9_ ]{1,24}")) {
            usernameView.setError("Use 1–24 letters, numbers, spaces, or underscores");
            return;
        }
        repository.player(user.getUid()).update("username", username)
                .addOnSuccessListener(unused -> {
                    FirebaseUser currentUser = auth.getCurrentUser();
                    if (currentUser == null) return;
                    UserProfileChangeRequest request = new UserProfileChangeRequest.Builder()
                            .setDisplayName(username).build();
                    currentUser.updateProfile(request).addOnCompleteListener(task -> {
                        if (isFinishing()) return;
                        if (task.isSuccessful()) Toast.makeText(this, "Username saved", Toast.LENGTH_SHORT).show();
                        else Toast.makeText(this, "Username saved to your game, but account display name could not be updated.", Toast.LENGTH_LONG).show();
                    });
                })
                .addOnFailureListener(error -> Toast.makeText(this, "Couldn't save username: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show());
    }

    private void showChangePasswordDialog() {
        if (user == null || user.getEmail() == null) return;
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        int horizontalPadding = dp(24);
        fields.setPadding(horizontalPadding, dp(8), horizontalPadding, 0);
        EditText current = passwordField("Current password");
        EditText next = passwordField("New password (6+ characters)");
        EditText confirm = passwordField("Confirm new password");
        fields.addView(current, fieldParams());
        fields.addView(next, fieldParams());
        fields.addView(confirm, fieldParams());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change password")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Update", null)
                .create();
        dialog.setOnShowListener(unused -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String currentPassword = current.getText().toString();
            String newPassword = next.getText().toString();
            String confirmation = confirm.getText().toString();
            if (currentPassword.isEmpty()) { current.setError("Enter your current password"); return; }
            if (newPassword.length() < 6) { next.setError("Use at least 6 characters"); return; }
            if (!newPassword.equals(confirmation)) { confirm.setError("Passwords don't match"); return; }
            updatePassword(currentPassword, newPassword, dialog);
        }));
        dialog.show();
    }

    private void updatePassword(String currentPassword, String newPassword, AlertDialog dialog) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null || currentUser.getEmail() == null) return;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        currentUser.reauthenticate(EmailAuthProvider.getCredential(currentUser.getEmail(), currentPassword))
                .addOnSuccessListener(unused -> currentUser.updatePassword(newPassword)
                        .addOnCompleteListener(task -> {
                            if (isFinishing()) return;
                            if (task.isSuccessful()) {
                                dialog.dismiss();
                                Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show();
                            } else {
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                                Toast.makeText(this, "Couldn't update password: " + message(task.getException()), Toast.LENGTH_LONG).show();
                            }
                        }))
                .addOnFailureListener(error -> {
                    if (isFinishing()) return;
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    Toast.makeText(this, "Couldn't verify your current password: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private EditText passwordField(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return field;
    }

    private LinearLayout.LayoutParams fieldParams() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
    }

    private void logout() {
        auth.signOut();
        goToTitle();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void goToTitle() {
        Intent intent = new Intent(this, TitleActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private String message(Exception error) { return error == null ? "Please try again." : error.getLocalizedMessage(); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
