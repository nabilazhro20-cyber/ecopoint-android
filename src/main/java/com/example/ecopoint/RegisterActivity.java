package com.example.ecopoint;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText; // PENTING: Pakai EditText, bukan TextInputEditText
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class RegisterActivity extends AppCompatActivity {

    // Ubah tipe ke EditText biasa (sesuai desain XML baru yang "soft")
    private EditText etUsername, etNama, etEmail, etPhone, etPassword;
    private MaterialButton btnRegister;
    private TextView tvLoginLink;
    private ImageView btnBack;

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // 1. Inisialisasi Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        // 2. Inisialisasi View (Sesuaikan ID dengan XML Baru)
        etUsername = findViewById(R.id.etRegUsername); // ID Baru
        etNama = findViewById(R.id.etRegName);         // ID Baru
        etEmail = findViewById(R.id.etRegEmail);       // ID Baru
        etPhone = findViewById(R.id.etRegPhone);       // ID Baru
        etPassword = findViewById(R.id.etRegPassword); // ID Baru

        btnRegister = findViewById(R.id.btnRegister);
        tvLoginLink = findViewById(R.id.tvLoginLink);
        btnBack = findViewById(R.id.btnBackRegister);

        // 3. Logika Tombol

        // Tombol Back
        btnBack.setOnClickListener(v -> finish());

        // Pindah ke Login
        tvLoginLink.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });

        // Aksi Daftar
        btnRegister.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {
        // Ambil data dari EditText
        String username = etUsername.getText().toString().trim().toLowerCase(); // Username sebaiknya huruf kecil
        String nama = etNama.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // --- VALIDASI INPUT ---
        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Username wajib diisi!");
            etUsername.requestFocus();
            return;
        }
        if (username.contains(" ")) {
            etUsername.setError("Username tidak boleh ada spasi!");
            etUsername.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(nama)) {
            etNama.setError("Nama wajib diisi!");
            etNama.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email wajib diisi!");
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(phone)) {
            etPhone.setError("Nomor HP wajib diisi!");
            etPhone.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password wajib diisi!");
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Password minimal 6 karakter!");
            etPassword.requestFocus();
            return;
        }

        // --- PROSES REGISTER FIREBASE ---
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            // Register Auth Sukses -> Simpan Detail ke Database

                            // PENTING: Urutan parameter harus sama persis dengan User.java
                            // public User(String fullName, String username, String email, String phone)
                            User user = new User(nama, username, email, phone);

                            String userId = mAuth.getCurrentUser().getUid();

                            mDatabase.child(userId).setValue(user)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> task) {
                                            if (task.isSuccessful()) {
                                                Toast.makeText(RegisterActivity.this, "Registrasi Berhasil!", Toast.LENGTH_SHORT).show();

                                                // Logout dulu biar user login ulang (opsional, tapi lebih aman)
                                                mAuth.signOut();

                                                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                                                // Clear stack agar tidak bisa back ke register
                                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                                startActivity(intent);
                                                finish();
                                            } else {
                                                Toast.makeText(RegisterActivity.this, "Gagal simpan database!", Toast.LENGTH_SHORT).show();
                                            }
                                        }
                                    });
                        } else {
                            // Register Gagal (Misal email sudah dipakai / format salah)
                            Toast.makeText(RegisterActivity.this, "Gagal: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }
}