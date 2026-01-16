package com.example.ecopoint;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    // Variabel Animasi
    Animation topAnim, bottomAnim;
    ImageView imgLogo;
    TextView tvTitle, tvSubtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Agar Full Screen (Hilangkan Status Bar atas)
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_splash);

        // 1. Load Animasi
        topAnim = AnimationUtils.loadAnimation(this, R.anim.top_animation);
        bottomAnim = AnimationUtils.loadAnimation(this, R.anim.bottom_animation);

        // 2. Hubungkan View (Pastikan ID di XML sudah benar)
        imgLogo = findViewById(R.id.imgLogoSplash);

        // PENTING: Tambahkan ID ini di XML kamu dulu kalau belum ada!
        // Di XML tadi kan cuma TextView tanpa ID, nanti kita tambahkan ID-nya di bawah
        tvTitle = findViewById(R.id.tvTitleSplash);
        tvSubtitle = findViewById(R.id.tvFooterSplash);

        // 3. Jalankan Animasi
        imgLogo.setAnimation(topAnim);
        tvTitle.setAnimation(bottomAnim);
        tvSubtitle.setAnimation(bottomAnim);

        // 4. Pindah Halaman setelah 3 detik
        new Handler().postDelayed(() -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                // Kalau user sudah login -> Ke Main Menu
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
            } else {
                // Kalau belum -> Ke Login
                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            }
            finish();
        }, 3000); // 3000 ms = 3 Detik
    }
}