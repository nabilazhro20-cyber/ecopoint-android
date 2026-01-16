package com.example.ecopoint;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private FirebaseAuth mAuth;
    private ProgressDialog loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        etEmail = findViewById(R.id.etResetEmail);
        MaterialButton btnSend = findViewById(R.id.btnResetSend);
        TextView tvBack = findViewById(R.id.tvBackLogin);

        mAuth = FirebaseAuth.getInstance();

        // Setup Loading biar kelihatan pro
        loading = new ProgressDialog(this);
        loading.setMessage("Mengirim link reset...");
        loading.setCancelable(false);

        // Aksi Tombol Kirim
        btnSend.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();

            if (TextUtils.isEmpty(email)) {
                etEmail.setError("Email wajib diisi!");
                return;
            }

            loading.show(); // Munculkan loading

            // PERINTAH FIREBASE UNTUK KIRIM EMAIL RESET
            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        loading.dismiss(); // Hilangkan loading

                        if (task.isSuccessful()) {
                            // Kalau berhasil
                            Toast.makeText(ForgotPasswordActivity.this, "Link reset sudah dikirim ke email " + email, Toast.LENGTH_LONG).show();
                            finish(); // Tutup halaman ini, balik ke login
                        } else {
                            // Kalau gagal (misal email ga terdaftar)
                            String errorMsg = task.getException().getMessage();
                            Toast.makeText(ForgotPasswordActivity.this, "Gagal: " + errorMsg, Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        // Aksi Tombol Kembali
        tvBack.setOnClickListener(v -> finish());
    }
}