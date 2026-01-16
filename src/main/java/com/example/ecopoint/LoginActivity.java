package com.example.ecopoint;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private MaterialButton btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin); // Pastikan ID ini sesuai di XML
        TextView tvRegister = findViewById(R.id.tvRegister);
        TextView tvForgot = findViewById(R.id.tvForgotPassword); // Pastikan ID ini ada (di layout lama mungkin belum ada ID-nya)

        // Tombol Register
        tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });

        // Tombol Lupa Password (Optional)
        if (tvForgot != null) {
            tvForgot.setOnClickListener(v -> {
                startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
            });
        }

        // Cek jika user sudah login sebelumnya
        if (mAuth.getCurrentUser() != null) {
            cekStatusUser(mAuth.getCurrentUser());
        }

        btnLogin.setOnClickListener(v -> loginUser());
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Isi email dan password!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Matikan tombol biar gak dipencet 2x
        btnLogin.setEnabled(false);
        btnLogin.setText("Loading...");

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            // Login Auth Berhasil, SEKARANG CEK DATABASE
                            FirebaseUser user = mAuth.getCurrentUser();
                            cekStatusUser(user);
                        } else {
                            // Login Gagal (Password salah / Email ga ada)
                            Toast.makeText(LoginActivity.this, "Login Gagal: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                            resetButton();
                        }
                    }
                });
    }

    // --- LOGIKA PENTING: CEK APAKAH USER SUDAH DIHAPUS ADMIN? ---
    private void cekStatusUser(FirebaseUser user) {
        String email = user.getEmail();

        // 1. Cek Apakah ini Admin?
        if (email != null && email.equals("admin@ecopoint.com")) {
            Toast.makeText(LoginActivity.this, "Selamat Datang Admin!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(LoginActivity.this, AdminActivity.class));
            finish();
            return;
        }

        // 2. Kalau User Biasa, Cek apakah datanya masih ada di Database?
        String uid = user.getUid();
        mDatabase.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Datanya ADA -> Boleh Masuk
                    Toast.makeText(LoginActivity.this, "Login Berhasil!", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    finish();
                } else {
                    // Datanya KOSONG -> Berarti sudah dihapus Admin!
                    // Paksa Logout & Hapus User dari Auth sekalian (Bersih-bersih)
                    Toast.makeText(LoginActivity.this, "Akun Anda telah dihapus/diblokir oleh Admin.", Toast.LENGTH_LONG).show();

                    user.delete(); // Hapus permanen dari Auth (opsional)
                    mAuth.signOut();
                    resetButton();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LoginActivity.this, "Gagal koneksi database.", Toast.LENGTH_SHORT).show();
                mAuth.signOut();
                resetButton();
            }
        });
    }

    private void resetButton() {
        btnLogin.setEnabled(true);
        btnLogin.setText("MASUK SEKARANG");
    }
}