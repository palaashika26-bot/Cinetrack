package com.example.cinetrack;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;

/**
 * SeriesActivity displays the Series section.
 * Shows every saved entry whose type is "Series"; movies stay in MainActivity.
 */
public class SeriesActivity extends AppCompatActivity implements MovieAdapter.OnMovieActionListener {

    // UI elements
    private RecyclerView rvSeries;
    private TextView tvEmptySeries;
    private EditText etSearchSeries;
    private FloatingActionButton fabAddMovie;

    // Navigation buttons
    private Button btnNavAll;
    private Button btnNavWatchlist;
    private Button btnNavWatched;
    private Button btnNavFavourites;
    private Button btnNavSeries;

    // Database and Adapter
    private DatabaseHelper databaseHelper;
    private MovieAdapter movieAdapter;
    private ArrayList<Movie> seriesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_series);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Bind UI elements
        rvSeries = findViewById(R.id.rvSeries);
        tvEmptySeries = findViewById(R.id.tvEmptySeries);
        etSearchSeries = findViewById(R.id.etSearchSeries);
        fabAddMovie = findViewById(R.id.fabAddMovie);

        btnNavAll = findViewById(R.id.btnNavAll);
        btnNavWatchlist = findViewById(R.id.btnNavWatchlist);
        btnNavWatched = findViewById(R.id.btnNavWatched);
        btnNavFavourites = findViewById(R.id.btnNavFavourites);
        btnNavSeries = findViewById(R.id.btnNavSeries);

        // Setup RecyclerView with LinearLayoutManager
        rvSeries.setLayoutManager(new LinearLayoutManager(this));

        // Load saved series from SQLite
        loadSeriesFromDatabase();

        // FAB opens Add screen with "Series" preselected
        fabAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SeriesActivity.this, AddMovieActivity.class);
                intent.putExtra(AddMovieActivity.EXTRA_TYPE, Movie.TYPE_SERIES);
                startActivity(intent);
            }
        });

        // Search Bar listener (Live Search)
        etSearchSeries.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchSeries(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Navigation Button Click Listeners
        btnNavAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SeriesActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavWatchlist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SeriesActivity.this, WatchlistActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavWatched.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SeriesActivity.this, WatchedActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavFavourites.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SeriesActivity.this, FavouriteActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSeries();
    }

    /**
     * Reloads the list while preserving whatever is typed in the search box.
     */
    private void refreshSeries() {
        searchSeries(etSearchSeries.getText().toString().trim());
    }

    /**
     * Loads all series from the SQLite database and displays them.
     */
    private void loadSeriesFromDatabase() {
        seriesList = databaseHelper.getAllSeries();
        tvEmptySeries.setText("No series found.\nTap + to add a series!");
        displaySeries(seriesList);
    }

    /**
     * Searches series by name using SQLite LIKE and updates the list.
     */
    private void searchSeries(String query) {
        if (query.isEmpty()) {
            loadSeriesFromDatabase();
        } else {
            seriesList = databaseHelper.searchSeries(query);
            displaySeries(seriesList);
            if (seriesList.isEmpty()) {
                tvEmptySeries.setText("No series found matching \"" + query + "\"");
                tvEmptySeries.setVisibility(View.VISIBLE);
            }
        }
    }

    /**
     * Binds the series list to the RecyclerView adapter and manages the empty state.
     */
    private void displaySeries(ArrayList<Movie> list) {
        if (movieAdapter == null) {
            movieAdapter = new MovieAdapter(this, list, this);
            rvSeries.setAdapter(movieAdapter);
        } else {
            movieAdapter.updateList(list);
        }

        if (list.isEmpty()) {
            tvEmptySeries.setVisibility(View.VISIBLE);
        } else {
            tvEmptySeries.setVisibility(View.GONE);
        }
    }

    // Callback 1: Toggle favourite status in SQLite
    @Override
    public void onToggleFavourite(Movie movie) {
        int newFavouriteStatus = movie.isFavourite() ? 0 : 1;
        databaseHelper.updateFavourite(movie.getId(), newFavouriteStatus);

        String msg = newFavouriteStatus == 1 ? "Added to Favourites! ⭐" : "Removed from Favourites";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();

        refreshSeries();
    }

    // Callback 2: Toggle status between "Watchlist" and "Watched" in SQLite
    @Override
    public void onChangeStatus(Movie movie) {
        String newStatus = "Watched".equalsIgnoreCase(movie.getStatus()) ? "Watchlist" : "Watched";
        databaseHelper.updateMovieStatus(movie.getId(), newStatus);

        Toast.makeText(this, "Status updated to: " + newStatus, Toast.LENGTH_SHORT).show();
        refreshSeries();
    }

    // Callback 3: Delete series from SQLite
    @Override
    public void onDeleteMovie(Movie movie) {
        databaseHelper.deleteMovie(movie.getId());
        Toast.makeText(this, "Series deleted!", Toast.LENGTH_SHORT).show();
        refreshSeries();
    }

    // Callback 4: Open the series in the Add form for editing
    @Override
    public void onEditMovie(Movie movie) {
        Intent intent = new Intent(SeriesActivity.this, AddMovieActivity.class);
        intent.putExtra(AddMovieActivity.EXTRA_ID, movie.getId());
        startActivity(intent);
    }
}
