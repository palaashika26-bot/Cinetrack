package com.example.cinetrack;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

/**
 * DatabaseHelper class manages SQLite database creation, table setup,
 * and CRUD (Create, Read, Update, Delete) operations for CineTrack.
 *
 * Movies and series live in the same table and are separated by the
 * "type" column (Movie / Series).
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database details
    private static final String DATABASE_NAME = "CineTrack.db";
    private static final int DATABASE_VERSION = 3;

    // Table name
    private static final String TABLE_MOVIES = "Movies";

    // Column names
    private static final String COLUMN_ID = "movie_id";
    private static final String COLUMN_NAME = "movie_name";
    private static final String COLUMN_GENRE = "genre";
    private static final String COLUMN_YEAR = "release_year";
    private static final String COLUMN_STATUS = "status";
    private static final String COLUMN_FAVOURITE = "favourite";
    private static final String COLUMN_TYPE = "type";
    private static final String COLUMN_INDUSTRY = "industry";
    private static final String COLUMN_RATING = "rating";

    // Constructor
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Called automatically when the database is created for the first time
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_MOVIES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT, "
                + COLUMN_GENRE + " TEXT, "
                + COLUMN_YEAR + " INTEGER, "
                + COLUMN_STATUS + " TEXT, "
                + COLUMN_FAVOURITE + " INTEGER, "
                + COLUMN_TYPE + " TEXT NOT NULL DEFAULT '" + Movie.TYPE_MOVIE + "', "
                + COLUMN_INDUSTRY + " TEXT NOT NULL DEFAULT 'Hollywood', "
                + COLUMN_RATING + " REAL NOT NULL DEFAULT 0)";

        db.execSQL(createTableQuery);
    }

    // Called when the database version is updated.
    // Version 2 adds type/industry; version 3 adds rating. Existing rows are kept.
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_MOVIES + " ADD COLUMN " + COLUMN_TYPE
                    + " TEXT NOT NULL DEFAULT '" + Movie.TYPE_MOVIE + "'");
            db.execSQL("ALTER TABLE " + TABLE_MOVIES + " ADD COLUMN " + COLUMN_INDUSTRY
                    + " TEXT NOT NULL DEFAULT 'Hollywood'");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_MOVIES + " ADD COLUMN " + COLUMN_RATING
                    + " REAL NOT NULL DEFAULT 0");
        }
    }

    // 1. insertMovie: Insert a new movie or series into SQLite database
    public boolean insertMovie(Movie movie) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_NAME, movie.getName());
        values.put(COLUMN_GENRE, movie.getGenre());
        values.put(COLUMN_YEAR, movie.getReleaseYear());
        values.put(COLUMN_STATUS, movie.getStatus());
        values.put(COLUMN_FAVOURITE, movie.getFavourite());
        values.put(COLUMN_TYPE, movie.getType());
        values.put(COLUMN_INDUSTRY, movie.getIndustry());
        values.put(COLUMN_RATING, movie.getRating());

        long result = db.insert(TABLE_MOVIES, null, values);
        db.close();

        // If result is -1, insertion failed, otherwise success
        return result != -1;
    }

    // 2. getAllEntries: Retrieve every saved movie and series
    public ArrayList<Movie> getAllEntries() {
        return queryList(null, null);
    }

    // 3. getAllMovies: Retrieve every entry whose type is "Movie"
    public ArrayList<Movie> getAllMovies() {
        return queryList(COLUMN_TYPE + " = ?", new String[]{Movie.TYPE_MOVIE});
    }

    // 4. getAllSeries: Retrieve every entry whose type is "Series"
    public ArrayList<Movie> getAllSeries() {
        return queryList(COLUMN_TYPE + " = ?", new String[]{Movie.TYPE_SERIES});
    }

    // 4. getWatchlistMovies: Retrieve movies and series with status "Watchlist"
    public ArrayList<Movie> getWatchlistMovies() {
        return queryList(COLUMN_STATUS + " = ?", new String[]{"Watchlist"});
    }

    // 5. getWatchedMovies: Retrieve movies and series with status "Watched"
    public ArrayList<Movie> getWatchedMovies() {
        return queryList(COLUMN_STATUS + " = ?", new String[]{"Watched"});
    }

    // 6. getFavouriteMovies: Retrieve movies and series marked as favourite
    public ArrayList<Movie> getFavouriteMovies() {
        return queryList(COLUMN_FAVOURITE + " = 1", null);
    }

    // 7. searchAll: Search MOVIES and SERIES by name
    public ArrayList<Movie> searchAll(String searchQuery) {
        return queryList(COLUMN_NAME + " LIKE ?", new String[]{"%" + searchQuery + "%"});
    }

    // 8. searchMovies: Search MOVIES by name
    public ArrayList<Movie> searchMovies(String searchQuery) {
        return queryList(
                COLUMN_TYPE + " = ? AND " + COLUMN_NAME + " LIKE ?",
                new String[]{Movie.TYPE_MOVIE, "%" + searchQuery + "%"});
    }

    // 9. searchSeries: Search SERIES by name
    public ArrayList<Movie> searchSeries(String searchQuery) {
        return queryList(
                COLUMN_TYPE + " = ? AND " + COLUMN_NAME + " LIKE ?",
                new String[]{Movie.TYPE_SERIES, "%" + searchQuery + "%"});
    }

    // 10. getEntryById: Retrieve one movie/series by its id
    public Movie getEntryById(int movieId) {
        ArrayList<Movie> matches = queryList(
                COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        return matches.isEmpty() ? null : matches.get(0);
    }

    // 11. updateMovie: Update every editable field of an existing entry
    public boolean updateMovie(Movie movie) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_NAME, movie.getName());
        values.put(COLUMN_GENRE, movie.getGenre());
        values.put(COLUMN_YEAR, movie.getReleaseYear());
        values.put(COLUMN_STATUS, movie.getStatus());
        values.put(COLUMN_FAVOURITE, movie.getFavourite());
        values.put(COLUMN_TYPE, movie.getType());
        values.put(COLUMN_INDUSTRY, movie.getIndustry());
        values.put(COLUMN_RATING, movie.getRating());

        int rowsAffected = db.update(TABLE_MOVIES, values,
                COLUMN_ID + " = ?", new String[]{String.valueOf(movie.getId())});
        db.close();
        return rowsAffected > 0;
    }

    // 12. updateMovieStatus: Update the watch status ("Watchlist" or "Watched")
    public boolean updateMovieStatus(int movieId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, newStatus);

        int rowsAffected = db.update(TABLE_MOVIES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        db.close();
        return rowsAffected > 0;
    }

    // 13. updateFavourite: Update the favourite status (1 for favourite, 0 for not)
    public boolean updateFavourite(int movieId, int isFavourite) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FAVOURITE, isFavourite);

        int rowsAffected = db.update(TABLE_MOVIES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        db.close();
        return rowsAffected > 0;
    }

    // 14. deleteMovie: Delete an entry by movie_id
    public boolean deleteMovie(int movieId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = db.delete(TABLE_MOVIES, COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        db.close();
        return rowsDeleted > 0;
    }

    // Runs a SELECT with the given WHERE clause and maps every row to a Movie
    private ArrayList<Movie> queryList(String selection, String[] selectionArgs) {
        ArrayList<Movie> movieList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selectQuery = "SELECT * FROM " + TABLE_MOVIES
                + (selection != null ? " WHERE " + selection : "")
                + " ORDER BY " + COLUMN_ID + " DESC";

        Cursor cursor = db.rawQuery(selectQuery, selectionArgs);
        try {
            if (cursor.moveToFirst()) {
                do {
                    movieList.add(cursorToMovie(cursor));
                } while (cursor.moveToNext());
            }
        } finally {
            cursor.close();
            db.close();
        }
        return movieList;
    }

    // Maps the current cursor row to a Movie object
    private Movie cursorToMovie(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
        String genre = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENRE));
        int year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR));
        String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
        int favourite = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FAVOURITE));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TYPE));
        String industry = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_INDUSTRY));
        float rating = cursor.getFloat(cursor.getColumnIndexOrThrow(COLUMN_RATING));

        return new Movie(id, name, genre, year, status, favourite, type, industry, rating);
    }
}
