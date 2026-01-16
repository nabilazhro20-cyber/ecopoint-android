package com.example.ecopoint;

public class User {
    // Variabel public (bisa diakses langsung) atau private (harus pakai getter)
    public String fullName, username, email, phone, address, photoUrl;
    public String photoBase64;
    public int points;

    // Constructor Kosong (Wajib untuk Firebase)
    public User() {
    }

    // Constructor Lengkap (Dipakai waktu Register)
    public User(String fullName, String username, String email, String phone) {
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.address = "-"; // Default alamat
        this.photoUrl = ""; // Default foto kosong
        this.points = 0;
    }

    // --- BAGIAN INI YANG KAMU KURANG (GETTER) ---

    public double totalWeight;

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public int getPoints() {
        return points;
    }
    public String getPhotoBase64() {
        return photoBase64;
    }
}