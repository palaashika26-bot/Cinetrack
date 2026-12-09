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
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database details
    private static final String DATABASE_NAME = "CineTrack.db";
    private static final int DATABASE_VERSION = 1;

    // Table name
    private static final String TABLE_MOVIES = "Movies";

    // Column names
    private static final String COLUMN_ID = "movie_id";
    private static final String COLUMN_NAME = "movie_name";
    private static final String COLUMN_GENRE = "genre";
    private static final String COLUMN_YEAR = "release_year";
    private static final String COLUMN_STATUS = "status";
    private static final String COLUMN_FAVOURITE = "favourite";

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
                + COLUMN_FAVOURITE + " INTEGER)";

        db.execSQL(createTableQuery);
    }

    // Called when the database version is updated
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MOVIES);
        onCreate(db);
    }

    // 1. insertMovie: Insert a new movie into SQLite database
    public boolean insertMovie(Movie movie) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_NAME, movie.getName());
        values.put(COLUMN_GENRE, movie.getGenre());
        values.put(COLUMN_YEAR, movie.getReleaseYear());
        values.put(COLUMN_STATUS, movie.getStatus());
        values.put(COLUMN_FAVOURITE, movie.getFavourite());

        long result = db.insert(TABLE_MOVIES, null, values);
        db.close();

        // If result is -1, insertion failed, otherwise success
        return result != -1;
    }

    // 2. getAllMovies: Retrieve all movies saved in the database
    public ArrayList<Movie> getAllMovies() {
        ArrayList<Movie> movieList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selectQuery = "SELECT * FROM " + TABLE_MOVIES + " ORDER BY " + COLUMN_ID + " DESC";
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String genre = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENRE));
                int year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR));
                String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
                int favourite = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FAVOURITE));

                Movie movie = new Movie(id, name, genre, year, status, favourite);
                movieList.add(movie);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return movieList;
    }

    // 3. getWatchlistMovies: Retrieve movies with status "Watchlist"
    public ArrayList<Movie> getWatchlistMovies() {
        ArrayList<Movie> movieList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selectQuery = "SELECT * FROM " + TABLE_MOVIES + " WHERE " + COLUMN_STATUS + " = ? ORDER BY " + COLUMN_ID + " DESC";
        Cursor cursor = db.rawQuery(selectQuery, new String[]{"Watchlist"});

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String genre = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENRE));
                int year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR));
                String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
                int favourite = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FAVOURITE));

                Movie movie = new Movie(id, name, genre, year, status, favourite);
                movieList.add(movie);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return movieList;
    }

    // 4. getWatchedMovies: Retrieve movies with status "Watched"
    public ArrayList<Movie> getWatchedMovies() {
        ArrayList<Movie> movieList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selectQuery = "SELECT * FROM " + TABLE_MOVIES + " WHERE " + COLUMN_STATUS + " = ? ORDER BY " + COLUMN_ID + " DESC";
        Cursor cursor = db.rawQuery(selectQuery, new String[]{"Watched"});

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String genre = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENRE));
                int year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR));
                String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
                int favourite = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FAVOURITE));

                Movie movie = new Movie(id, name, genre, year, status, favourite);
                movieList.add(movie);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return movieList;
    }

    // 5. getFavouriteMovies: Retrieve movies marked as favourite (favourite = 1)
    public ArrayList<Movie> getFavouriteMovies() {
        ArrayList<Movie> movieList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selectQuery = "SELECT * FROM " + TABLE_MOVIES + " WHERE " + COLUMN_FAVOURITE + " = 1 ORDER BY " + COLUMN_ID + " DESC";
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String genre = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENRE));
                int year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR));
                String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
                int favourite = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FAVOURITE));

                Movie movie = new Movie(id, name, genre, year, status, favourite);
                movieList.add(movie);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return movieList;
    }

    // 6. updateMovieStatus: Update the watch status of a movie ("Watchlist" or "Watched")
    public boolean updateMovieStatus(int movieId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, newStatus);

        int rowsAffected = db.update(TABLE_MOVIES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        db.close();
        return rowsAffected > 0;
    }

    // 7. updateFavourite: Update the favourite status of a movie (1 for favourite, 0 for not)
    public boolean updateFavourite(int movieId, int isFavourite) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FAVOURITE, isFavourite);

        int rowsAffected = db.update(TABLE_MOVIES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        db.close();
        return rowsAffected > 0;
    }

    // 8. deleteMovie: Delete a movie from SQLite database by movie_id
    public boolean deleteMovie(int movieId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = db.delete(TABLE_MOVIES, COLUMN_ID + " = ?", new String[]{String.valueOf(movieId)});
        db.close();
        return rowsDeleted > 0;
    }

    // 9. searchMovies: Search saved movies by movie name
    public ArrayList<Movie> searchMovies(String searchQuery) {
        ArrayList<Movie> movieList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selectQuery = "SELECT * FROM " + TABLE_MOVIES + " WHERE " + COLUMN_NAME + " LIKE ? ORDER BY " + COLUMN_ID + " DESC";
        Cursor cursor = db.rawQuery(selectQuery, new String[]{"%" + searchQuery + "%"});

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
                String genre = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENRE));
                int year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR));
                String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
                int favourite = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FAVOURITE));

                Movie movie = new Movie(id, name, genre, year, status, favourite);
                movieList.add(movie);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return movieList;
    }
}