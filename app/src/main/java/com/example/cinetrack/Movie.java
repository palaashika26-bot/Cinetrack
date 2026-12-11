package com.example.cinetrack;

/**
 * Movie class represents a single entry in the CineTrack library.
 * An entry can be a movie or a series; both share the same fields.
 */
public class Movie {

    // Values stored in the "type" column
    public static final String TYPE_MOVIE = "Movie";
    public static final String TYPE_SERIES = "Series";

    private int id;
    private String name;
    private String genre;
    private int releaseYear;
    private String status;      // "Watchlist" or "Watched"
    private int favourite;      // 1 for favourite, 0 for not favourite
    private String type;        // "Movie" or "Series"
    private String industry;    // "Hollywood", "Bollywood", "Korean", ...
    private float rating;       // 0 = not rated, otherwise 0.0 – 10.0

    // Constructor without ID (used when creating a NEW entry to be saved in SQLite)
    public Movie(String name, String genre, int releaseYear, String status,
                 int favourite, String type, String industry, float rating) {
        this.name = name;
        this.genre = genre;
        this.releaseYear = releaseYear;
        this.status = status;
        this.favourite = favourite;
        this.type = type;
        this.industry = industry;
        this.rating = rating;
    }

    // Constructor with ID (used when retrieving EXISTING entries from SQLite)
    public Movie(int id, String name, String genre, int releaseYear, String status,
                 int favourite, String type, String industry, float rating) {
        this.id = id;
        this.name = name;
        this.genre = genre;
        this.releaseYear = releaseYear;
        this.status = status;
        this.favourite = favourite;
        this.type = type;
        this.industry = industry;
        this.rating = rating;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    // Helper methods

    public boolean isFavourite() {
        return favourite == 1;
    }

    public boolean isRated() {
        return rating > 0f;
    }

    public boolean isSeries() {
        return TYPE_SERIES.equals(type);
    }
}
