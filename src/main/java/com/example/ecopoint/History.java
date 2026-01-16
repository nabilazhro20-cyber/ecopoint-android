package com.example.ecopoint;

public class History {
    public String title;
    public String date;
    public int points;
    public boolean isPositive; // True jika poin nambah (+), False jika poin berkurang (-)

    // Constructor kosong wajib untuk Firebase
    public History() { }

    public History(String title, String date, int points, boolean isPositive) {
        this.title = title;
        this.date = date;
        this.points = points;
        this.isPositive = isPositive;
    }
}