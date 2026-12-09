package com.example.cinetrack;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * AddMovieActivity allows users to input details for a new movie
 * and save it to the SQLite database.
 */
public class AddMovieActivity extends AppCompatActivity {

    // UI Component declarations
    private EditText etMovieName;
    private EditText etGenre;
    private EditText etReleaseYear;
    private RadioGroup rgStatus;
    private RadioButton rbWatchlist;
    private RadioButton rbWatched;
    private CheckBox cbFavourite;
    private Button btnSaveMovie;
    private ImageView btnBack;

    // DatabaseHelper object
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_movie);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Connect XML views to Java objects
        etMovieName = findViewById(R.id.etMovieName);
        etGenre = findViewById(R.id.etGenre);
        etReleaseYear = findViewById(R.id.etReleaseYear);
        rgStatus = findViewById(R.id.rgStatus);
        rbWatchlist = findViewById(R.id.rbWatchlist);
        rbWatched = findViewById(R.id.rbWatched);
        cbFavourite = findViewById(R.id.cbFavourite);
        btnSaveMovie = findViewById(R.id.btnSaveMovie);
        btnBack = findViewById(R.id.btnBack);

        // Back button click listener
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish(); // Close activity and return to previous screen
            }
        });

        // Save button click listener
        btnSaveMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveMovieToDatabase();
            }
        });
    }

    /**
     * Validates input fields and saves the movie to SQLite database.
     */
    private void saveMovieToDatabase() {
        // Read text inputs
        String name = etMovieName.getText().toString().trim();
        String genre = etGenre.getText().toString().trim();
        String yearStr = etReleaseYear.getText().toString().trim();

        // Validation 1: Check if Movie Name is empty
        if (name.isEmpty()) {
            etMovieName.setError("Movie name is required!");
            etMovieName.requestFocus();
            return;
        }

        // Validation 2: Check if Genre is empty
        if (genre.isEmpty()) {
            etGenre.setError("Genre is required!");
            etGenre.requestFocus();
            return;
        }

        // Validation 3: Check if Release Year is empty
        if (yearStr.isEmpty()) {
            etReleaseYear.setError("Release year is required!");
            etReleaseYear.requestFocus();
            return;
        }

        // Validation 4: Parse release year and check valid range
        int year;
        try {
            year = Integer.parseInt(yearStr);
            if (year < 1888 || year > 2100) {
                etReleaseYear.setError("Please enter a valid year (1888 - 2100)");
                etReleaseYear.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            etReleaseYear.setError("Invalid year format!");
            etReleaseYear.requestFocus();
            return;
        }

        // Determine watch status ("Watched" or "Watchlist")
        String status = "Watchlist";
        if (rbWatched.isChecked()) {
            status = "Watched";
        }

        // Determine favourite (1 if checked, 0 if unchecked)
        int favourite = cbFavourite.isChecked() ? 1 : 0;

        // Create new Movie object
        Movie newMovie = new Movie(name, genre, year, status, favourite);

        // Insert movie into SQLite database
        boolean isInserted = databaseHelper.insertMovie(newMovie);

        if (isInserted) {
            Toast.makeText(this, "Movie saved successfully! 🎬", Toast.LENGTH_SHORT).show();
            finish(); // Return to previous screen
        } else {
            Toast.makeText(this, "Failed to save movie. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }
}