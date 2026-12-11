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
 * FavouriteActivity displays Screen 5: Favourite Movies.
 * Displays all movies marked as favourite (favourite = 1).
 */
public class FavouriteActivity extends AppCompatActivity implements MovieAdapter.OnMovieActionListener {

    // UI elements
    private RecyclerView rvFavourites;
    private TextView tvEmptyFavourites;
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
    private ArrayList<Movie> favouriteMovies;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favourite);

        // Initialize DatabaseHelper
        databaseHelper = new DatabaseHelper(this);

        // Bind UI elements
        rvFavourites = findViewById(R.id.rvFavourites);
        tvEmptyFavourites = findViewById(R.id.tvEmptyFavourites);
        fabAddMovie = findViewById(R.id.fabAddMovie);

        btnNavAll = findViewById(R.id.btnNavAll);
        btnNavWatchlist = findViewById(R.id.btnNavWatchlist);
        btnNavWatched = findViewById(R.id.btnNavWatched);
        btnNavFavourites = findViewById(R.id.btnNavFavourites);
        btnNavSeries = findViewById(R.id.btnNavSeries);

        // Setup RecyclerView with LinearLayoutManager
        rvFavourites.setLayoutManager(new LinearLayoutManager(this));

        // Load favourite movies from SQLite
        loadFavouriteMovies();

        // FAB Click Listener: Open AddMovieActivity
        fabAddMovie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FavouriteActivity.this, AddMovieActivity.class);
                startActivity(intent);
            }
        });

        // Navigation Button Click Listeners
        btnNavAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FavouriteActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavWatchlist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FavouriteActivity.this, WatchlistActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavWatched.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FavouriteActivity.this, WatchedActivity.class);
                startActivity(intent);
                finish();
            }
        });

        btnNavSeries.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FavouriteActivity.this, SeriesActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFavouriteMovies();
    }

    /**
     * Loads favourite movies from SQLite database and displays them.
     */
    private void loadFavouriteMovies() {
        favouriteMovies = databaseHelper.getFavouriteMovies();

        if (movieAdapter == null) {
            movieAdapter = new MovieAdapter(this, favouriteMovies, this);
            rvFavourites.setAdapter(movieAdapter);
        } else {
            movieAdapter.updateList(favouriteMovies);
        }

        // Toggle empty state message
        if (favouriteMovies.isEmpty()) {
            tvEmptyFavourites.setVisibility(View.VISIBLE);
        } else {
            tvEmptyFavourites.setVisibility(View.GONE);
        }
    }

    // Action 1: Toggle favourite status (Remove from Favourites list)
    @Override
    public void onToggleFavourite(Movie movie) {
        int newFav = movie.isFavourite() ? 0 : 1;
        databaseHelper.updateFavourite(movie.getId(), newFav);

        String msg = newFav == 1 ? "Added to Favourites! ⭐" : "Removed from Favourites";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();

        loadFavouriteMovies();
    }

    // Action 2: Change status between Watchlist and Watched
    @Override
    public void onChangeStatus(Movie movie) {
        String newStatus = "Watched".equalsIgnoreCase(movie.getStatus()) ? "Watchlist" : "Watched";
        databaseHelper.updateMovieStatus(movie.getId(), newStatus);

        Toast.makeText(this, "Status updated to: " + newStatus, Toast.LENGTH_SHORT).show();
        loadFavouriteMovies();
    }

    // Action 3: Delete movie
    @Override
    public void onDeleteMovie(Movie movie) {
        databaseHelper.deleteMovie(movie.getId());
        Toast.makeText(this, "Movie deleted!", Toast.LENGTH_SHORT).show();
        loadFavouriteMovies();
    }

    // Action 4: Open the entry in the Add form for editing
    @Override
    public void onEditMovie(Movie movie) {
        Intent intent = new Intent(FavouriteActivity.this, AddMovieActivity.class);
        intent.putExtra(AddMovieActivity.EXTRA_ID, movie.getId());
        startActivity(intent);
    }
}