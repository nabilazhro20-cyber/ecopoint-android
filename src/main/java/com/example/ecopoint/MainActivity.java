package com.example.ecopoint;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory; // Tambahan Penting
import android.os.Bundle;
import android.util.Base64; // Tambahan Penting
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.google.zxing.BarcodeFormat;

public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting, tvPoints;
    private CardView btnTukarPoin, btnHistory;
    private MaterialButton btnShowQR;
    private ImageView imgProfile;

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        mDatabase = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());

        // Inisialisasi View
        tvGreeting = findViewById(R.id.tvGreeting);
        tvPoints = findViewById(R.id.tvPoints);
        btnTukarPoin = findViewById(R.id.btnTukarPoin);
        btnHistory = findViewById(R.id.btnHistory);
        btnShowQR = findViewById(R.id.btnShowQR);
        imgProfile = findViewById(R.id.imgProfile);

        // Load Data User
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        tvGreeting.setText("Halo, " + user.fullName + "!");
                        tvPoints.setText(String.valueOf(user.points));

                        // --- LOGIKA BARU: BACA GAMBAR DARI BASE64 ---
                        if (user.photoBase64 != null && !user.photoBase64.isEmpty()) {
                            try {
                                // 1. Pecah kode teks menjadi byte
                                byte[] decodedString = Base64.decode(user.photoBase64, Base64.DEFAULT);
                                // 2. Ubah byte menjadi Gambar (Bitmap)
                                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                                // 3. Pasang ke ImageView
                                imgProfile.setImageBitmap(decodedByte);
                            } catch (Exception e) {
                                e.printStackTrace();
                                // Jika gagal, pakai gambar default
                                imgProfile.setImageResource(R.drawable.ic_avatar_default);
                            }
                        }
                        // Cek backup kalau pake URL (misal login Google)
                        else if (user.photoUrl != null && !user.photoUrl.isEmpty()) {
                            Glide.with(MainActivity.this).load(user.photoUrl).into(imgProfile);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Gagal ambil data", Toast.LENGTH_SHORT).show();
            }
        });

        // Navigasi Tombol
        btnTukarPoin.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, TarikTunaiActivity.class)));
        btnHistory.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, RiwayatActivity.class)));
        imgProfile.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProfileActivity.class)));

        btnShowQR.setOnClickListener(v -> tampilkanBarcodeUser());
    }

    private void tampilkanBarcodeUser() {
        if (mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();

        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(userId, BarcodeFormat.QR_CODE, 600, 600);

            ImageView imageView = new ImageView(this);
            imageView.setImageBitmap(bitmap);
            imageView.setPadding(40, 40, 40, 40);

            new AlertDialog.Builder(this)
                    .setTitle("Kartu Member Saya")
                    .setView(imageView)
                    .setPositiveButton("Tutup", null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuat barcode", Toast.LENGTH_SHORT).show();
        }
    }
}