package com.example.ecopoint;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private EditText etUsername, etName, etPhone, etAddress;
    private ImageView imgProfile;

    // Firebase Variables
    private FirebaseAuth mAuth; // Tambahkan ini
    private DatabaseReference mDatabase;
    private FirebaseUser currentUser;
    private String currentUid;
    private String oldUsername = "";

    // Variabel Gambar
    private Uri imageUri;
    private String photoBase64 = "";
    private static final int PICK_IMAGE_REQUEST = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // 1. SETUP FIREBASE
        mAuth = FirebaseAuth.getInstance(); // Inisialisasi Auth
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            // Kalau tidak login, tendang ke LoginActivity
            startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
            finish();
            return;
        }
        currentUid = currentUser.getUid();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        // 2. SETUP VIEW
        ImageView btnBack = findViewById(R.id.btnBackProfile);
        imgProfile = findViewById(R.id.imgProfile);
        CardView btnChangePhoto = findViewById(R.id.btnChangePhoto);

        etUsername = findViewById(R.id.etUsername);
        etName = findViewById(R.id.etFullname);
        etPhone = findViewById(R.id.etPhone);
        etAddress = findViewById(R.id.etAddress);

        MaterialButton btnSave = findViewById(R.id.btnSave);
        MaterialButton btnChangePassword = findViewById(R.id.btnChangePassword);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        // 3. LOAD DATA
        loadCurrentData();

        // 4. ACTION LISTENERS (Tombol-tombol)

        // Tombol Back
        btnBack.setOnClickListener(v -> finish());

        // Tombol Ganti Foto
        btnChangePhoto.setOnClickListener(v -> openFileChooser());
        imgProfile.setOnClickListener(v -> openFileChooser());

        // Tombol Simpan
        btnSave.setOnClickListener(v -> validateInput());

        // --- INI YANG TADI HILANG (LOGOUT & PASSWORD) ---

        // Tombol Ubah Password
        btnChangePassword.setOnClickListener(v -> showResetPasswordDialog());

        // Tombol Logout
        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Konfirmasi")
                    .setMessage("Yakin ingin keluar akun?")
                    .setPositiveButton("Ya, Keluar", (dialog, which) -> {
                        mAuth.signOut(); // Proses Logout Firebase

                        // Pindah ke Login dan hapus history halaman sebelumnya
                        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Batal", null)
                    .show();
        });
    }

    // --- LOGIKA LOAD DATA ---
    private void loadCurrentData() {
        mDatabase.child(currentUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        etName.setText(user.getFullName());
                        if (snapshot.hasChild("username")) {
                            oldUsername = snapshot.child("username").getValue(String.class);
                            etUsername.setText(oldUsername);
                        }
                        if (snapshot.hasChild("phone")) etPhone.setText(snapshot.child("phone").getValue(String.class));
                        if (snapshot.hasChild("address")) etAddress.setText(snapshot.child("address").getValue(String.class));

                        // Load Foto Base64
                        if (snapshot.hasChild("photoBase64")) {
                            String base64Image = snapshot.child("photoBase64").getValue(String.class);
                            if (base64Image != null && !base64Image.isEmpty()) {
                                try {
                                    byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                                    Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                                    imgProfile.setImageBitmap(decodedByte);
                                    imgProfile.setColorFilter(null);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // --- LOGIKA PILIH FOTO ---
    private void openFileChooser() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageUri = data.getData();
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                imgProfile.setImageBitmap(bitmap);
                imgProfile.setColorFilter(null);
                photoBase64 = bitmapToString(bitmap);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private String bitmapToString(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        // Kompresi ke 40% kualitas, biar ringan di database tapi tetap jelas di HP
        bitmap.compress(Bitmap.CompressFormat.JPEG, 40, baos);
        byte[] imageBytes = baos.toByteArray();
        return Base64.encodeToString(imageBytes, Base64.DEFAULT);
    }

    // --- LOGIKA SIMPAN ---
    private void validateInput() {
        if (etUsername.getText().toString().isEmpty() || etName.getText().toString().isEmpty()) {
            Toast.makeText(this, "Nama dan Username wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }
        saveDataToDatabase(etUsername.getText().toString(), photoBase64);
    }

    private void saveDataToDatabase(String username, String base64Code) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("username", username);
        updates.put("fullName", etName.getText().toString());
        updates.put("phone", etPhone.getText().toString());
        updates.put("address", etAddress.getText().toString());

        if (!base64Code.isEmpty()) {
            updates.put("photoBase64", base64Code);
        }

        mDatabase.child(currentUid).updateChildren(updates)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(ProfileActivity.this, "Profil Berhasil Diupdate!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(ProfileActivity.this, "Gagal update!", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- LOGIKA UBAH PASSWORD ---
    private void showResetPasswordDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Ubah Password")
                .setMessage("Link reset password akan dikirim ke email: " + currentUser.getEmail())
                .setPositiveButton("Kirim Link", (dialog, which) -> {
                    mAuth.sendPasswordResetEmail(currentUser.getEmail())
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    Toast.makeText(ProfileActivity.this, "Cek email kamu sekarang!", Toast.LENGTH_LONG).show();
                                } else {
                                    Toast.makeText(ProfileActivity.this, "Gagal kirim email reset.", Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Batal", null).show();
    }
}