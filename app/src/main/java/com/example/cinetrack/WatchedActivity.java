package com.example.cinetrack;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;

/**
 * WatchedActivity displays Screen 4: Watched Movies.
 * Displays all movies saved with status "Watched".
 */
public class WatchedActivity extends AppCompatActivity implements MovieAdapter.OnMovieActionListener {

    // UI elements
    private RecyclerView rvWatched;
    private TextView tvEmptyWatched;
    private FloatingActionButton fabAddMovie;

    // Navigation buttons
    private Button btnNavAll;
    private Button btnNavWatchlist;
    private Button btnNavWatched;
    private Button btnNavFavourites;
    private Button btnNavSeries;

    // Database & Adapter
    private DatabaseHelper databaseHelper;
    private MovieAdapter movieAdapter;
    private ArrayList<Movie> watchedMovies;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_watched);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Bind UI elements
        rvWatched = findViewById(R.id.rvWatched);
        tvEmptyWatched = findViewById(R.id.tvEmptyWatched);
        fabAddMovie = findViewById(R.id.fabAddMovie);

        btnNavAll = findViewById(R.id.btnNavAll);
        btnNavWatchlist = findViewById(R.id.btnNavWatchlist);
        btnNavWatched = findViewById(R.id.btnNavWatched);
        btnNavFavourites = findViewById(R.id.btnNavFavourites);
        btnNavSeries = findViewById(R.id.btnNavSeries);

        // Setup RecyclerView with LinearLayoutManager
        rvWatched.setLayoutManager(new LinearLayoutManager(this));

        // Load watched movies from SQLite
        loadWatchedMovies();

        // FAB Click Listener: Open AddMovieActivity
        fabAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchedActivity.this, AddMovieActivity.class);
                startActivity(intent);
            }
        });

        // Navigation Button Click Listeners
        btnNavAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchedActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavWatchlist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchedActivity.this, WatchlistActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavFavourites.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchedActivity.this, FavouriteActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavSeries.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchedActivity.this, SeriesActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWatchedMovies();
    }

    /**
     * Loads watched movies from SQLite database and displays them.
     */
    private void loadWatchedMovies() {
        watchedMovies = databaseHelper.getWatchedMovies();

        if (movieAdapter == null) {
            movieAdapter = new MovieAdapter(this, watchedMovies, this);
            rvWatched.setAdapter(movieAdapter);
        } else {
            movieAdapter.updateList(watchedMovies);
        }

        // Toggle empty state message
        if (watchedMovies.isEmpty()) {
            tvEmptyWatched.setVisibility(View.VISIBLE);
        } else {
            tvEmptyWatched.setVisibility(View.GONE);
        }
    }

    // Action 1: Toggle favourite status
    @Override
    public void onToggleFavourite(Movie movie) {
        int newFav = movie.isFavourite() ? 0 : 1;
        databaseHelper.updateFavourite(movie.getId(), newFav);

        String msg = newFav == 1 ? "Added to Favourites! ⭐" : "Removed from Favourites";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();

        loadWatchedMovies();
    }

    // Action 2: Change status from Watched back to Watchlist
    @Override
    public void onChangeStatus(Movie movie) {
        databaseHelper.updateMovieStatus(movie.getId(), "Watchlist");
        Toast.makeText(this, "Moved back to Watchlist 📌", Toast.LENGTH_SHORT).show();
        loadWatchedMovies();
    }

    // Action 3: Delete movie
    @Override
    public void onDeleteMovie(Movie movie) {
        databaseHelper.deleteMovie(movie.getId());
        Toast.makeText(this, "Movie deleted!", Toast.LENGTH_SHORT).show();
        loadWatchedMovies();
    }

    // Action 4: Open the entry in the Add form for editing
    @Override
    public void onEditMovie(Movie movie) {
        Intent intent = new Intent(WatchedActivity.this, AddMovieActivity.class);
        intent.putExtra(AddMovieActivity.EXTRA_ID, movie.getId());
        startActivity(intent);
    }
}