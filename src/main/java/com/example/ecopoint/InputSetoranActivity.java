package com.example.ecopoint;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

public class InputSetoranActivity extends AppCompatActivity {

    private TextInputEditText etTargetUser, etBerat;
    private AutoCompleteTextView actvJenisSampah;
    private DatabaseReference mDatabase;

    // HARGA POIN PER KG
    private final int HARGA_PLASTIK = 2000;
    private final int HARGA_KERTAS = 1000;
    private final int HARGA_BESI = 5000;
    private final int HARGA_KACA = 1500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_input_setoran);

        mDatabase = FirebaseDatabase.getInstance().getReference();

        etTargetUser = findViewById(R.id.etTargetUser);
        etBerat = findViewById(R.id.etBerat);
        actvJenisSampah = findViewById(R.id.actvJenisSampah);
        MaterialButton btnScan = findViewById(R.id.btnScanUser);
        MaterialButton btnProses = findViewById(R.id.btnProsesSetor);

        // 1. Setup Pilihan Jenis Sampah
        String[] jenis = {"Plastik", "Kertas", "Besi", "Kaca"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, jenis);
        actvJenisSampah.setAdapter(adapter);

        // 2. Tombol Scan (Admin Scan User)
        btnScan.setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setPrompt("Scan Barcode di HP User");
            options.setCaptureActivity(CaptureAct.class);
            options.setOrientationLocked(true);
            barLauncher.launch(options);
        });

        // 3. Tombol Proses
        btnProses.setOnClickListener(v -> prosesTransaksi());
    }

    // Menangani Hasil Scan
    androidx.activity.result.ActivityResultLauncher<ScanOptions> barLauncher = registerForActivityResult(new ScanContract(), result -> {
        if (result.getContents() != null) {
            etTargetUser.setText(result.getContents()); // Masukkan ID User hasil scan
        }
    });

    private void prosesTransaksi() {
        String targetUid = etTargetUser.getText().toString().trim();
        String beratStr = etBerat.getText().toString().trim();
        String jenis = actvJenisSampah.getText().toString();

        if (targetUid.isEmpty() || beratStr.isEmpty()) {
            Toast.makeText(this, "Isi semua data dulu!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Hitung Poin
        double berat = Double.parseDouble(beratStr);
        int hargaPerKg = 0;

        if (jenis.equals("Plastik")) hargaPerKg = HARGA_PLASTIK;
        else if (jenis.equals("Kertas")) hargaPerKg = HARGA_KERTAS;
        else if (jenis.equals("Besi")) hargaPerKg = HARGA_BESI;
        else if (jenis.equals("Kaca")) hargaPerKg = HARGA_KACA;

        int poinDapat = (int) (berat * hargaPerKg);

        // --- PROSES UPDATE DATABASE ---
        mDatabase.child("Users").child(targetUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);

                    if (user != null) {
                        // 1. Hitung Poin Baru
                        int poinBaru = user.points + poinDapat;

                        // 2. Hitung Berat Baru (LOGIKA BARU DITAMBAHKAN)
                        double beratLama = user.totalWeight; // Mengambil berat lama dari database
                        double beratBaru = beratLama + berat; // Menambahkan dengan berat setoran sekarang

                        // 3. Update ke Firebase (Simpan Poin & Simpan Berat)
                        mDatabase.child("Users").child(targetUid).child("points").setValue(poinBaru);
                        mDatabase.child("Users").child(targetUid).child("totalWeight").setValue(beratBaru);

                        // 4. Catat History di Akun User
                        String historyId = mDatabase.child("History").child(targetUid).push().getKey();
                        String tanggal = new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(new java.util.Date());

                        // Format history: "Setor Plastik (2.5kg)"
                        History history = new History("Setor " + jenis + " (" + berat + "kg)", tanggal, poinDapat, true);
                        mDatabase.child("History").child(targetUid).child(historyId).setValue(history);

                        Toast.makeText(InputSetoranActivity.this, "Sukses! +" + poinDapat + " Poin & +" + berat + "kg", Toast.LENGTH_LONG).show();
                        finish();
                    }
                } else {
                    Toast.makeText(InputSetoranActivity.this, "User ID tidak ditemukan!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(InputSetoranActivity.this, "Koneksi Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}