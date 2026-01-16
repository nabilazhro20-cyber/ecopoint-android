package com.example.ecopoint;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory; // Tambahan untuk gambar
import android.os.Bundle;
import android.util.Base64; // Tambahan untuk gambar
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView; // Tambahan
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {

    private RecyclerView rvUserList;
    private TextView tvTotalUsers, tvTotalSampah;
    private AdminUserAdapter adapter;
    private List<User> userList;
    private List<String> userKeys;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        // --- 1. FITUR LOGOUT SAAT TOMBOL BACK DI TEKAN ---
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                tampilkanDialogLogout();
            }
        });

        // --- 2. INISIALISASI VIEW ---
        tvTotalUsers = findViewById(R.id.tvTotalUsers);
        tvTotalSampah = findViewById(R.id.tvTotalSampah);
        rvUserList = findViewById(R.id.rvUserList);
        MaterialButton btnScan = findViewById(R.id.btnScanBarcode);
        ImageView btnLogout = findViewById(R.id.btnAdminLogout);

        // --- 3. SETUP FIREBASE & LIST ---
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");
        userList = new ArrayList<>();
        userKeys = new ArrayList<>();

        rvUserList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminUserAdapter(userList, userKeys);
        rvUserList.setAdapter(adapter);

        // --- 4. LOAD DATA REALTIME ---
        loadDataUsers();

        // --- 5. AKSI KLIK TOMBOL ---
        btnScan.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, InputSetoranActivity.class)));
        btnLogout.setOnClickListener(v -> tampilkanDialogLogout());
    }

    private void tampilkanDialogLogout() {
        new AlertDialog.Builder(AdminActivity.this)
                .setTitle("Logout Admin")
                .setMessage("Apakah Anda yakin ingin keluar dari mode Admin?")
                .setPositiveButton("Ya, Keluar", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    startActivity(new Intent(AdminActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void loadDataUsers() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userList.clear();
                userKeys.clear();
                double totalBeratSemuaUser = 0;

                for (DataSnapshot data : snapshot.getChildren()) {
                    User user = data.getValue(User.class);
                    if (user != null) {
                        userList.add(user);
                        userKeys.add(data.getKey());
                        totalBeratSemuaUser += user.totalWeight;
                    }
                }

                adapter.notifyDataSetChanged();
                tvTotalUsers.setText(String.valueOf(userList.size()));
                tvTotalSampah.setText(String.format("%.1f kg", totalBeratSemuaUser));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminActivity.this, "Gagal memuat data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- ADAPTER RECYCLERVIEW (LOGIKA GAMBAR DITAMBAHKAN DI SINI) ---
    private class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.ViewHolder> {
        List<User> list;
        List<String> keys;

        public AdminUserAdapter(List<User> list, List<String> keys) {
            this.list = list;
            this.keys = keys;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user_admin, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User user = list.get(position);
            String uid = keys.get(position);

            if (user != null) {
                holder.tvName.setText(user.fullName != null ? user.fullName : "No Name");
                holder.tvEmail.setText(user.email != null ? user.email : "-");
                holder.tvPoints.setText(user.points + " Pts");

                // --- BAGIAN PENTING: MENAMPILKAN FOTO PROFIL ---
                if (user.photoBase64 != null && !user.photoBase64.isEmpty()) {
                    try {
                        byte[] decodedString = Base64.decode(user.photoBase64, Base64.DEFAULT);
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        holder.imgAvatar.setImageBitmap(decodedByte);
                    } catch (Exception e) {
                        holder.imgAvatar.setImageResource(R.drawable.ic_avatar_default);
                    }
                } else {
                    // Kalau user belum punya foto, pakai default
                    holder.imgAvatar.setImageResource(R.drawable.ic_avatar_default);
                }

                // Tekan Tahan untuk Hapus
                holder.itemView.setOnLongClickListener(v -> {
                    showActionDialog(user.fullName, uid);
                    return true;
                });
            }
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvEmail, tvPoints;
            ImageView imgAvatar; // Tambahan variabel gambar

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvAdminUserName);
                tvEmail = itemView.findViewById(R.id.tvAdminUserEmail);
                tvPoints = itemView.findViewById(R.id.tvAdminUserPoints);
                imgAvatar = itemView.findViewById(R.id.imgUserAvatar); // Hubungkan ke XML
            }
        }
    }

    private void showActionDialog(String namaUser, String uid) {
        String[] options = {"Hapus Pengguna", "Batal"};
        new AlertDialog.Builder(this)
                .setTitle("Opsi untuk: " + namaUser)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showDeleteConfirmation(namaUser, uid);
                    }
                })
                .show();
    }

    private void showDeleteConfirmation(String namaUser, String uid) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Permanen?")
                .setMessage("Yakin ingin menghapus " + namaUser + "?\nSemua poin dan data akan hilang.")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Hapus", (dialog, which) -> {
                    mDatabase.child(uid).removeValue()
                            .addOnSuccessListener(aVoid ->
                                    Toast.makeText(AdminActivity.this, "User berhasil dihapus", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e ->
                                    Toast.makeText(AdminActivity.this, "Gagal menghapus", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}