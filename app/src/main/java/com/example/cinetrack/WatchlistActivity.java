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
 * WatchlistActivity displays Screen 3: My Watchlist.
 * Displays all movies saved with status "Watchlist".
 */
public class WatchlistActivity extends AppCompatActivity implements MovieAdapter.OnMovieActionListener {

    // UI elements
    private RecyclerView rvWatchlist;
    private TextView tvEmptyWatchlist;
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
    private ArrayList<Movie> watchlistMovies;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_watchlist);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Bind UI elements
        rvWatchlist = findViewById(R.id.rvWatchlist);
        tvEmptyWatchlist = findViewById(R.id.tvEmptyWatchlist);
        fabAddMovie = findViewById(R.id.fabAddMovie);

        btnNavAll = findViewById(R.id.btnNavAll);
        btnNavWatchlist = findViewById(R.id.btnNavWatchlist);
        btnNavWatched = findViewById(R.id.btnNavWatched);
        btnNavFavourites = findViewById(R.id.btnNavFavourites);
        btnNavSeries = findViewById(R.id.btnNavSeries);

        // Setup RecyclerView with LinearLayoutManager
        rvWatchlist.setLayoutManager(new LinearLayoutManager(this));

        // Load watchlist movies from SQLite
        loadWatchlistMovies();

        // FAB Click Listener: Open AddMovieActivity
        fabAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchlistActivity.this, AddMovieActivity.class);
                startActivity(intent);
            }
        });

        // Navigation Button Click Listeners
        btnNavAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchlistActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavWatched.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchlistActivity.this, WatchedActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavFavourites.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchlistActivity.this, FavouriteActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavSeries.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WatchlistActivity.this, SeriesActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWatchlistMovies();
    }

    /**
     * Loads watchlist movies from SQLite database and displays them.
     */
    private void loadWatchlistMovies() {
        watchlistMovies = databaseHelper.getWatchlistMovies();

        if (movieAdapter == null) {
            movieAdapter = new MovieAdapter(this, watchlistMovies, this);
            rvWatchlist.setAdapter(movieAdapter);
        } else {
            movieAdapter.updateList(watchlistMovies);
        }

        // Toggle empty state message
        if (watchlistMovies.isEmpty()) {
            tvEmptyWatchlist.setVisibility(View.VISIBLE);
        } else {
            tvEmptyWatchlist.setVisibility(View.GONE);
        }
    }

    // Action 1: Toggle favourite status
    @Override
    public void onToggleFavourite(Movie movie) {
        int newFav = movie.isFavourite() ? 0 : 1;
        databaseHelper.updateFavourite(movie.getId(), newFav);

        String msg = newFav == 1 ? "Added to Favourites! ⭐" : "Removed from Favourites";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();

        loadWatchlistMovies();
    }

    // Action 2: Change status from Watchlist to Watched
    @Override
    public void onChangeStatus(Movie movie) {
        databaseHelper.updateMovieStatus(movie.getId(), "Watched");
        Toast.makeText(this, "Marked as Watched! ✅", Toast.LENGTH_SHORT).show();
        loadWatchlistMovies();
    }

    // Action 3: Delete movie
    @Override
    public void onDeleteMovie(Movie movie) {
        databaseHelper.deleteMovie(movie.getId());
        Toast.makeText(this, "Movie deleted from Watchlist", Toast.LENGTH_SHORT).show();
        loadWatchlistMovies();
    }

    // Action 4: Open the entry in the Add form for editing
    @Override
    public void onEditMovie(Movie movie) {
        Intent intent = new Intent(WatchlistActivity.this, AddMovieActivity.class);
        intent.putExtra(AddMovieActivity.EXTRA_ID, movie.getId());
        startActivity(intent);
    }
}