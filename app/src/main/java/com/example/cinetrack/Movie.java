package com.example.cinetrack;

/**
 * Movie class represents a single Movie entity in the CineTrack app.
 * It holds details like id, name, genre, release year, status, and favourite.
 */
public class Movie {

    // Private member variables matching the database columns
    private int id;
    private String name;
    private String genre;
    private int releaseYear;
    private String status;      // "Watchlist" or "Watched"
    private int favourite;      // 1 for favourite, 0 for not favourite

    // Constructor without ID (used when creating a NEW movie to be saved in SQLite)
    public Movie(String name, String genre, int releaseYear, String status, int favourite) {
        this.name = name;
        this.genre = genre;
        this.releaseYear = releaseYear;
        this.status = status;
        this.favourite = favourite;
    }

    // Constructor with ID (used when retrieving EXISTING movies from SQLite)
    public Movie(int id, String name, String genre, int releaseYear, String status, int favourite) {
        this.id = id;
        this.name = name;
        this.genre = genre;
        this.releaseYear = releaseYear;
        this.status = status;
        this.favourite = favourite;
    }

    // Getter and Setter methods

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public int getReleaseYear() {
        return releaseYear;
    }

    public void setReleaseYear(int releaseYear) {
        this.releaseYear = releaseYear;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getFavourite() {
        return favourite;
    }

    public void setFavourite(int favourite) {
        this.favourite = favourite;
    }

    // Helper method to check if the movie is a favourite
    public boolean isFavourite() {
        return favourite == 1;
    }
}