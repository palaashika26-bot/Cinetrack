package com.example.cinetrack;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * AddMovieActivity allows users to input details for a new movie or series
 * and save it to the SQLite database. It is also reused for editing an
 * existing entry when an {@link #EXTRA_ID} is supplied.
 */
public class AddMovieActivity extends AppCompatActivity {

    // Optional intent extra used to preselect the type (e.g. from the Series screen)
    public static final String EXTRA_TYPE = "extra_type";

    // Optional intent extra: when set, the form edits this existing entry
    public static final String EXTRA_ID = "extra_id";

    // UI Component declarations
    private EditText etMovieName;
    private EditText etGenre;
    private EditText etReleaseYear;
    private EditText etRating;
    private TextView tvNameLabel;
    private TextView tvScreenTitle;
    private RadioGroup rgType;
    private RadioButton rbMovie;
    private RadioButton rbSeries;
    private RadioButton rbWatchlist;
    private RadioButton rbWatched;
    private Spinner spIndustry;
    private EditText etCustomIndustry;
    private CheckBox cbFavourite;
    private Button btnSaveMovie;
    private ImageView btnBack;

    // DatabaseHelper object
    private DatabaseHelper databaseHelper;

    // Edit mode state
    private boolean isEditMode;
    private int editingId = -1;

    // Custom industry text to apply once the spinner listener fires
    private String pendingCustomIndustry = null;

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
        etRating = findViewById(R.id.etRating);
        tvNameLabel = findViewById(R.id.tvNameLabel);
        tvScreenTitle = findViewById(R.id.tvScreenTitle);
        rgType = findViewById(R.id.rgType);
        rbMovie = findViewById(R.id.rbMovie);
        rbSeries = findViewById(R.id.rbSeries);
        rbWatchlist = findViewById(R.id.rbWatchlist);
        rbWatched = findViewById(R.id.rbWatched);
        spIndustry = findViewById(R.id.spIndustry);
        etCustomIndustry = findViewById(R.id.etCustomIndustry);
        cbFavourite = findViewById(R.id.cbFavourite);
        btnSaveMovie = findViewById(R.id.btnSaveMovie);
        btnBack = findViewById(R.id.btnBack);

        // Populate the industry dropdown from res/values/arrays.xml
        ArrayAdapter<CharSequence> industryAdapter = ArrayAdapter.createFromResource(
                this, R.array.industries, android.R.layout.simple_spinner_item);
        industryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spIndustry.setAdapter(industryAdapter);

        // Show a free-text box when the user picks "Other"
        spIndustry.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean isOther = "Other".equals(parent.getItemAtPosition(position).toString());
                etCustomIndustry.setVisibility(isOther ? View.VISIBLE : View.GONE);
                if (isOther) {
                    // Restore a previously saved custom value while editing
                    if (pendingCustomIndustry != null) {
                        etCustomIndustry.setText(pendingCustomIndustry);
                        pendingCustomIndustry = null;
                    }
                } else {
                    pendingCustomIndustry = null;
                    etCustomIndustry.setText("");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                etCustomIndustry.setVisibility(View.GONE);
            }
        });

        // Edit mode: prefill every field from the existing entry
        int editId = getIntent().getIntExtra(EXTRA_ID, -1);
        isEditMode = editId > 0;
        editingId = editId;

        if (isEditMode) {
            loadEntryForEditing(editingId);
        } else if (Movie.TYPE_SERIES.equals(getIntent().getStringExtra(EXTRA_TYPE))) {
            // If we came from the Series screen, preselect "Series"
            rbSeries.setChecked(true);
        }

        // Switch the name label / title between Movie and Series
        rgType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                updateTypeLabels();
            }
        });
        updateTypeLabels();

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
     * Fills the form with an existing entry so it can be edited.
     */
    private void loadEntryForEditing(int entryId) {
        Movie movie = databaseHelper.getEntryById(entryId);
        if (movie == null) {
            Toast.makeText(this, "Entry not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etMovieName.setText(movie.getName());
        etGenre.setText(movie.getGenre());

        if (movie.getReleaseYear() > 0) {
            etReleaseYear.setText(String.valueOf(movie.getReleaseYear()));
        }

        if (movie.isRated()) {
            float rating = movie.getRating();
            etRating.setText(rating == Math.round(rating)
                    ? String.format(Locale.getDefault(), "%.0f", rating)
                    : String.format(Locale.getDefault(), "%.1f", rating));
        }

        if (movie.isSeries()) {
            rbSeries.setChecked(true);
        } else {
            rbMovie.setChecked(true);
        }

        if ("Watched".equalsIgnoreCase(movie.getStatus())) {
            rbWatched.setChecked(true);
        } else {
            rbWatchlist.setChecked(true);
        }

        cbFavourite.setChecked(movie.isFavourite());

        selectIndustry(movie.getIndustry());
    }

    /**
     * Selects the matching industry in the spinner, or "Other" plus the
     * free-text box when the stored value is a custom one.
     */
    @SuppressWarnings("unchecked")
    private void selectIndustry(String industry) {
        ArrayAdapter<CharSequence> adapter =
                (ArrayAdapter<CharSequence>) spIndustry.getAdapter();
        if (adapter == null || industry == null) {
            return;
        }

        int otherIndex = -1;
        for (int i = 0; i < adapter.getCount(); i++) {
            String option = adapter.getItem(i).toString();
            if (option.equalsIgnoreCase(industry)) {
                spIndustry.setSelection(i);
                return;
            }
            if ("Other".equals(option)) {
                otherIndex = i;
            }
        }

        if (otherIndex >= 0) {
            pendingCustomIndustry = industry;
            spIndustry.setSelection(otherIndex);
            etCustomIndustry.setText(industry);
            etCustomIndustry.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Updates the name field label, hint, screen title and button text
     * for the selected type and for add/edit mode.
     */
    private void updateTypeLabels() {
        boolean isSeries = rbSeries.isChecked();
        tvNameLabel.setText(isSeries ? "Series Name *" : "Movie Name *");
        etMovieName.setHint(isSeries ? "e.g. Breaking Bad" : "e.g. Inception");

        if (isEditMode) {
            tvScreenTitle.setText(isSeries ? "Edit Series" : "Edit Movie");
            btnSaveMovie.setText(isSeries ? "Update Series" : "Update Movie");
        } else {
            tvScreenTitle.setText(isSeries ? "Add New Series" : "Add New Movie");
            btnSaveMovie.setText(isSeries ? "Save Series" : "Save Movie");
        }
    }

    /**
     * Validates input fields and saves the movie/series to SQLite database.
     */
    private void saveMovieToDatabase() {
        // Read text inputs
        String name = etMovieName.getText().toString().trim();
        String genre = etGenre.getText().toString().trim();
        String yearStr = etReleaseYear.getText().toString().trim();

        // Validation 1: Check if Name is empty
        if (name.isEmpty()) {
            etMovieName.setError("Name is required!");
            etMovieName.requestFocus();
            return;
        }

        // Validation 2: Check if Genre is empty
        if (genre.isEmpty()) {
            etGenre.setError("Genre is required!");
            etGenre.requestFocus();
            return;
        }

        // Release year is optional: empty is stored as 0 ("not specified")
        int year = 0;
        if (!yearStr.isEmpty()) {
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
        }

        // Rating is optional: empty is stored as 0 ("not rated")
        String ratingStr = etRating.getText().toString().trim().replace(',', '.');
        float rating = 0f;
        if (!ratingStr.isEmpty()) {
            try {
                rating = Float.parseFloat(ratingStr);
                if (rating < 0f || rating > 10f) {
                    etRating.setError("Rating must be between 0 and 10");
                    etRating.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                etRating.setError("Invalid rating format!");
                etRating.requestFocus();
                return;
            }
        }

        // Determine type: Movie or Series
        String type = rbSeries.isChecked() ? Movie.TYPE_SERIES : Movie.TYPE_MOVIE;

        // Selected industry from the dropdown; "Other" uses the free-text box
        String industry = spIndustry.getSelectedItem().toString();
        if ("Other".equals(industry)) {
            String customIndustry = etCustomIndustry.getText().toString().trim();
            if (customIndustry.isEmpty()) {
                etCustomIndustry.setError("Please enter your industry / kind");
                etCustomIndustry.requestFocus();
                return;
            }
            industry = customIndustry;
        }

        // Determine watch status ("Watched" or "Watchlist")
        String status = rbWatched.isChecked() ? "Watched" : "Watchlist";

        // Determine favourite (1 if checked, 0 if unchecked)
        int favourite = cbFavourite.isChecked() ? 1 : 0;

        // Create new Movie object
        Movie newMovie = new Movie(name, genre, year, status, favourite, type, industry, rating);

        if (isEditMode) {
            // Update the existing row instead of inserting a new one
            newMovie.setId(editingId);
            boolean isUpdated = databaseHelper.updateMovie(newMovie);

            if (isUpdated) {
                String label = rbSeries.isChecked() ? "Series" : "Movie";
                Toast.makeText(this, label + " updated successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update. Please try again.", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        // Insert into SQLite database
        boolean isInserted = databaseHelper.insertMovie(newMovie);

        if (isInserted) {
            String label = rbSeries.isChecked() ? "Series" : "Movie";
            Toast.makeText(this, label + " saved successfully!", Toast.LENGTH_SHORT).show();
            finish(); // Return to previous screen
        } else {
            Toast.makeText(this, "Failed to save. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }
}
