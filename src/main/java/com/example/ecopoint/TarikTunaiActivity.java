package com.example.ecopoint;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.util.Random;

public class TarikTunaiActivity extends AppCompatActivity {

    private TextView tvCurrentPoint;
    private DatabaseReference mDatabase;
    private int myPoints = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tarik_tunai);

        tvCurrentPoint = findViewById(R.id.tvCurrentPoint);
        ImageView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        // --- 1. SETUP VOUCHER BELANJA (Indomaret & Alfamart) ---
        // Harganya 50.000, Tipe "Voucher" (Muncul Barcode)
        setupRedeemVoucher(findViewById(R.id.cardIndomaret), 50000, "Voucher Indomaret");
        setupRedeemVoucher(findViewById(R.id.cardAlfamart), 50000, "Voucher Alfamart");


        // --- 2. SETUP E-WALLET (LOGIKA BARU) ---
        // Harganya 25.000 (Sesuai XML kamu)
        CardView cardEwallet = findViewById(R.id.cardEwallet);
        cardEwallet.setOnClickListener(v -> {
            int cost = 25000;
            if (myPoints >= cost) {
                showEwalletInputDialog(cost); // Panggil Dialog Khusus E-Wallet
            } else {
                Toast.makeText(this, "Poin tidak cukup! Butuh " + cost, Toast.LENGTH_SHORT).show();
            }
        });

        // Di dalam onCreate
        CardView cardOther = findViewById(R.id.cardOther);
        cardOther.setOnClickListener(v -> {
            showLainnyaDialog(); // Panggil fungsi menu rahasia
        });


        // Load Poin Realtime
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        mDatabase = FirebaseDatabase.getInstance().getReference("Users").child(userId);
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    myPoints = user.points;
                    tvCurrentPoint.setText(myPoints + " Poin");
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void showLainnyaDialog() {
        // Pilihan menu
        String[] options = {"Isi Pulsa (All Operator)", "Token Listrik (PLN)", "Donasi Penanaman Pohon"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Pilih Layanan Lainnya");
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // Pilihan Pulsa
                    showPulsaDialog();
                    break;
                case 1: // Pilihan PLN
                    showPLNDialog();
                    break;
                case 2: // Pilihan Donasi
                    showDonasiDialog();
                    break;
            }
        });
        builder.show();
    }

    private void showPulsaDialog() {
        int cost = 12000; // Misal harga pulsa 10k harganya 12k poin

        if (myPoints < cost) {
            Toast.makeText(this, "Poin kurang! Butuh " + cost, Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Isi Pulsa 10rb");

        // Gunakan Layout EditText sederhana lewat Java
        final TextInputEditText input = new TextInputEditText(this);
        input.setHint("Nomor HP (08xx)");
        input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);

        // Bungkus EditText biar ada margin rapi
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        android.widget.FrameLayout.LayoutParams params = new  android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = 50;
        params.rightMargin = 50;
        input.setLayoutParams(params);
        container.addView(input);

        builder.setView(container);

        builder.setPositiveButton("Beli Pulsa", (dialog, which) -> {
            String noHp = input.getText().toString();
            if (noHp.length() > 9) {
                // Proses Transaksi
                prosesPotongPoin(cost, "Pulsa 10rb (" + noHp + ")", false);
            } else {
                Toast.makeText(this, "Nomor HP tidak valid", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Batal", null);
        builder.show();
    }

    private void showPLNDialog() {
        int cost = 22000; // Token 20k harganya 22k poin

        if (myPoints < cost) {
            Toast.makeText(this, "Poin kurang! Butuh " + cost, Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Token Listrik 20rb");

        final TextInputEditText input = new TextInputEditText(this);
        input.setHint("ID Pelanggan / No Meter");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        android.widget.FrameLayout.LayoutParams params = new  android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = 50; params.rightMargin = 50;
        input.setLayoutParams(params);
        container.addView(input);

        builder.setView(container);

        builder.setPositiveButton("Beli Token", (dialog, which) -> {
            String idPel = input.getText().toString();
            if (idPel.length() > 10) {
                // Token Listrik dianggap VOUCHER karena butuh kode token 20 digit
                prosesPotongPoin(cost, "Token PLN 20k (" + idPel + ")", true);
            } else {
                Toast.makeText(this, "ID Pelanggan salah", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Batal", null);
        builder.show();
    }
    private void showDonasiDialog() {
        int cost = 5000; // Donasi murah 5000 poin

        new AlertDialog.Builder(this)
                .setTitle("Donasi Lingkungan 🌳")
                .setMessage("Tukar 5.000 poin untuk donasi penanaman 1 bibit pohon bakau?")
                .setPositiveButton("Donasi Sekarang", (dialog, which) -> {
                    if (myPoints >= cost) {
                        prosesPotongPoin(cost, "Donasi Tanam Pohon", false);
                        Toast.makeText(this, "Terima kasih Pahlawan Lingkungan! 🌱", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Poin tidak cukup!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Nanti Saja", null)
                .show();
    }

    // --- LOGIKA 1: UNTUK VOUCHER BARANG (Indomaret/Alfamart) ---
    private void setupRedeemVoucher(CardView card, int cost, String itemName) {
        card.setOnClickListener(v -> {
            if (myPoints >= cost) {
                new AlertDialog.Builder(this)
                        .setTitle("Konfirmasi")
                        .setMessage("Tukar " + cost + " poin dengan " + itemName + "?")
                        .setPositiveButton("Ya, Tukar", (dialog, which) -> {
                            // true = Tipe Voucher (Muncul Barcode)
                            prosesPotongPoin(cost, itemName, true);
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            } else {
                Toast.makeText(this, "Poin tidak cukup! Butuh " + cost, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- LOGIKA 2: POP-UP INPUT E-WALLET ---
    private void showEwalletInputDialog(int cost) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_input_ewallet, null);
        builder.setView(dialogView);

        RadioGroup rgEwallet = dialogView.findViewById(R.id.rgEwallet);
        TextInputEditText etPhone = dialogView.findViewById(R.id.etEwalletNumber);

        builder.setPositiveButton("Transfer Sekarang", (dialog, which) -> {
            // Tombol ini akan di-override nanti agar bisa validasi input dulu
        });
        builder.setNegativeButton("Batal", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        // Override tombol positif biar dialog gak langsung nutup kalau input salah
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int selectedId = rgEwallet.getCheckedRadioButtonId();
            String phoneNumber = etPhone.getText().toString().trim();

            if (selectedId == -1) {
                Toast.makeText(this, "Pilih jenis E-Wallet dulu!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (TextUtils.isEmpty(phoneNumber)) {
                etPhone.setError("Nomor HP wajib diisi");
                return;
            }
            if (phoneNumber.length() < 10) {
                etPhone.setError("Nomor HP tidak valid");
                return;
            }

            // Ambil nama E-Wallet yang dipilih
            RadioButton selectedRb = dialogView.findViewById(selectedId);
            String provider = selectedRb.getText().toString();

            // Lanjut ke Proses Potong Poin
            String judulHistory = "Saldo " + provider + " (" + phoneNumber + ")";
            dialog.dismiss();

            // false = Bukan Voucher (Hanya pesan sukses)
            prosesPotongPoin(cost, judulHistory, false);
        });
    }


    // --- LOGIKA UTAMA: POTONG POIN & SIMPAN DATABASE ---
    private void prosesPotongPoin(int cost, String itemTitle, boolean isVoucher) {
        // 1. Kurangi Poin
        int sisaPoin = myPoints - cost;
        mDatabase.child("points").setValue(sisaPoin);

        // 2. Generate Kode (Cuma dipakai kalau Voucher)
        String kodeUnik = generateKodeVoucher();

        // 3. Simpan History
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        DatabaseReference historyRef = FirebaseDatabase.getInstance().getReference("History").child(userId);
        String historyId = historyRef.push().getKey();
        String tanggal = new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(new java.util.Date());

        // Kalau Voucher, judulnya ditambah kode. Kalau E-Wallet, judulnya polos aja.
        String finalTitle = isVoucher ? itemTitle + " (Kode: " + kodeUnik + ")" : itemTitle;

        History history = new History(finalTitle, tanggal, cost, false);
        historyRef.child(historyId).setValue(history);

        // 4. TAMPILKAN HASIL KE USER
        if (isVoucher) {
            // Tampilkan Barcode (Untuk Indomaret/Alfamart)
            tampilkanBarcodeVoucher(itemTitle, kodeUnik);
        } else {
            // Tampilkan Pesan Sukses Transfer (Untuk E-Wallet)
            tampilkanSuksesTransfer(itemTitle);
        }
    }

    // --- TAMPILAN 1: SUKSES TRANSFER E-WALLET ---
    private void tampilkanSuksesTransfer(String detailTransaksi) {
        new AlertDialog.Builder(this)
                .setTitle("TRANSAKSI BERHASIL! ✅")
                .setMessage("Saldo berhasil di transfer ke " + detailTransaksi + ".\n\nSaldo akan masuk dalam waktu 1x24 jam.")
                .setPositiveButton("Mantap", (dialog, which) -> {
                    finish(); // Keluar halaman
                })
                .setCancelable(false)
                .show();
    }

    // --- TAMPILAN 2: BARCODE VOUCHER ---
    private void tampilkanBarcodeVoucher(String itemName, String kodeVoucher) {
        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(kodeVoucher, BarcodeFormat.CODE_128, 600, 300);

            ImageView imageView = new ImageView(this);
            imageView.setImageBitmap(bitmap);
            imageView.setPadding(20, 20, 20, 20);

            new AlertDialog.Builder(this)
                    .setTitle("VOUCHER BERHASIL! 🎉")
                    .setMessage("Tunjukkan barcode ini ke kasir " + itemName + ".\nKode: " + kodeVoucher)
                    .setView(imageView)
                    .setCancelable(false)
                    .setPositiveButton("Simpan & Selesai", (dialog, which) -> {
                        finish();
                    })
                    .show();
        } catch (Exception e) { }
    }

    private String generateKodeVoucher() {
        Random random = new Random();
        int number = random.nextInt(9000) + 1000;
        return "VCH-" + number;
    }
}