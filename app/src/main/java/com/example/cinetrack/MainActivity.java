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
 * MainActivity displays Screen 1: All Movies.
 * Shows all saved movies, search bar, navigation bar, and Add Movie button.
 */
public class MainActivity extends AppCompatActivity implements MovieAdapter.OnMovieActionListener {

    // UI elements
    private RecyclerView rvMovies;
    private TextView tvEmptyState;
    private EditText etSearch;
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
    private ArrayList<Movie> movieList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Bind UI elements
        rvMovies = findViewById(R.id.rvMovies);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        etSearch = findViewById(R.id.etSearch);
        fabAddMovie = findViewById(R.id.fabAddMovie);

        btnNavAll = findViewById(R.id.btnNavAll);
        btnNavWatchlist = findViewById(R.id.btnNavWatchlist);
        btnNavWatched = findViewById(R.id.btnNavWatched);
        btnNavFavourites = findViewById(R.id.btnNavFavourites);
        btnNavSeries = findViewById(R.id.btnNavSeries);

        // Setup RecyclerView with LinearLayoutManager
        rvMovies.setLayoutManager(new LinearLayoutManager(this));

        // Load saved movies from SQLite
        loadMoviesFromDatabase();

        // FAB Click Listener: Open AddMovieActivity
        fabAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, AddMovieActivity.class);
                startActivity(intent);
            }
        });

        // Search Bar listener (Live Search)
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchMovies(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Navigation Button Click Listeners
        btnNavWatchlist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WatchlistActivity.class);
                startActivity(intent);
            }
        });

        btnNavWatched.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WatchedActivity.class);
                startActivity(intent);
            }
        });

        btnNavFavourites.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, FavouriteActivity.class);
                startActivity(intent);
            }
        });

        btnNavSeries.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, SeriesActivity.class);
                startActivity(intent);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the list whenever returning, keeping any active search filter
        refreshMovies();
    }

    /**
     * Reloads the list while preserving whatever is currently typed in the search box.
     */
    private void refreshMovies() {
        searchMovies(etSearch.getText().toString().trim());
    }

    /**
     * Loads every saved movie from SQLite and displays them.
     */
    private void loadMoviesFromDatabase() {
        movieList = databaseHelper.getAllMovies();
        tvEmptyState.setText("No movies found.\nTap + to add a movie!");
        displayMovies(movieList);
    }

    /**
     * Searches movies by name using SQLite LIKE and updates the list.
     */
    private void searchMovies(String query) {
        if (query.isEmpty()) {
            loadMoviesFromDatabase();
        } else {
            movieList = databaseHelper.searchMovies(query);
            displayMovies(movieList);
            if (movieList.isEmpty()) {
                tvEmptyState.setText("No movies found matching \"" + query + "\"");
                tvEmptyState.setVisibility(View.VISIBLE);
            }
        }
    }

    /**
     * Binds movie list to RecyclerView adapter and manages empty state visibility.
     */
    private void displayMovies(ArrayList<Movie> list) {
        if (movieAdapter == null) {
            movieAdapter = new MovieAdapter(this, list, this);
            rvMovies.setAdapter(movieAdapter);
        } else {
            movieAdapter.updateList(list);
        }

        // Show empty message if list is empty
        if (list.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
        }
    }

    // Callback 1: Toggle favourite status in SQLite
    @Override
    public void onToggleFavourite(Movie movie) {
        int newFavouriteStatus = movie.isFavourite() ? 0 : 1;
        databaseHelper.updateFavourite(movie.getId(), newFavouriteStatus);

        String msg = newFavouriteStatus == 1 ? "Added to Favourites! ⭐" : "Removed from Favourites";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();

        refreshMovies();
    }

    // Callback 2: Toggle status between "Watchlist" and "Watched" in SQLite
    @Override
    public void onChangeStatus(Movie movie) {
        String newStatus = "Watched".equalsIgnoreCase(movie.getStatus()) ? "Watchlist" : "Watched";
        databaseHelper.updateMovieStatus(movie.getId(), newStatus);

        Toast.makeText(this, "Status updated to: " + newStatus, Toast.LENGTH_SHORT).show();
        refreshMovies();
    }

    // Callback 3: Delete movie from SQLite
    @Override
    public void onDeleteMovie(Movie movie) {
        databaseHelper.deleteMovie(movie.getId());
        Toast.makeText(this, "Movie deleted!", Toast.LENGTH_SHORT).show();
        refreshMovies();
    }

    // Callback 4: Open the entry in the Add form for editing
    @Override
    public void onEditMovie(Movie movie) {
        Intent intent = new Intent(MainActivity.this, AddMovieActivity.class);
        intent.putExtra(AddMovieActivity.EXTRA_ID, movie.getId());
        startActivity(intent);
    }
}