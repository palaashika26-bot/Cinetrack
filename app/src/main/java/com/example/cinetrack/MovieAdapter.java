package com.example.cinetrack;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Locale;

/**
 * MovieAdapter binds Movie objects from an ArrayList to item_movie.xml views.
 * Handles user interactions like toggling favourites, changing watch status, and deleting movies.
 */
public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieViewHolder> {

    private Context context;
    private ArrayList<Movie> movieList;
    private OnMovieActionListener actionListener;

    // Interface to delegate movie item clicks back to the Activity
    public interface OnMovieActionListener {
        void onToggleFavourite(Movie movie);
        void onChangeStatus(Movie movie);
        void onDeleteMovie(Movie movie);
        void onEditMovie(Movie movie);
    }

    // Constructor
    public MovieAdapter(Context context, ArrayList<Movie> movieList, OnMovieActionListener actionListener) {
        this.context = context;
        this.movieList = movieList;
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    public MovieViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_movie, parent, false);
        return new MovieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MovieViewHolder holder, int position) {
        final Movie movie = movieList.get(position);

        // Bind data to views
        holder.tvMovieName.setText(movie.getName());
        // Series show genre + industry; movies also show the release year when set
        if (movie.isSeries()) {
            holder.tvMovieInfo.setText(movie.getGenre() + " • " + movie.getIndustry());
        } else if (movie.getReleaseYear() > 0) {
            holder.tvMovieInfo.setText(movie.getGenre() + " • " + movie.getReleaseYear()
                    + " • " + movie.getIndustry());
        } else {
            holder.tvMovieInfo.setText(movie.getGenre() + " • " + movie.getIndustry());
        }
        holder.tvMovieStatus.setText(movie.getStatus());

        // Style status text and change status button label
        if ("Watched".equalsIgnoreCase(movie.getStatus())) {
            holder.tvMovieStatus.setTextColor(ContextCompat.getColor(context, R.color.watched_green));
            holder.btnChangeStatus.setText("Move to Watchlist");
        } else {
            holder.tvMovieStatus.setTextColor(ContextCompat.getColor(context, R.color.watchlist_blue));
            holder.btnChangeStatus.setText("Mark Watched");
        }

        // Show rating when the entry has one
        if (movie.isRated()) {
            String ratingText = movie.getRating() == Math.round(movie.getRating())
                    ? String.format(Locale.getDefault(), "★ %.0f/10", movie.getRating())
                    : String.format(Locale.getDefault(), "★ %.1f/10", movie.getRating());
            holder.tvRating.setText(ratingText);
            holder.tvRating.setVisibility(View.VISIBLE);
        } else {
            holder.tvRating.setVisibility(View.GONE);
        }

        // Set star icon based on favourite status
        if (movie.isFavourite()) {
            holder.btnFavourite.setImageResource(android.R.drawable.btn_star_big_on);
        } else {
            holder.btnFavourite.setImageResource(android.R.drawable.btn_star_big_off);
        }

        // Click listener for the whole card: opens the entry for editing
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (actionListener != null) {
                    actionListener.onEditMovie(movie);
                }
            }
        });

        // Click listener for Favourite Star
        holder.btnFavourite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (actionListener != null) {
                    actionListener.onToggleFavourite(movie);
                }
            }
        });

        // Click listener for Change Status Button
        holder.btnChangeStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (actionListener != null) {
                    actionListener.onChangeStatus(movie);
                }
            }
        });

        // Click listener for Delete Button
        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (actionListener != null) {
                    actionListener.onDeleteMovie(movie);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return movieList.size();
    }

    // Helper method to update adapter data and refresh RecyclerView
    public void updateList(ArrayList<Movie> newList) {
        this.movieList = newList;
        notifyDataSetChanged();
    }

    // ViewHolder class holding references to item_movie.xml views
    public static class MovieViewHolder extends RecyclerView.ViewHolder {
        TextView tvMovieName;
        TextView tvMovieInfo;
        TextView tvMovieStatus;
        TextView tvRating;
        ImageView btnFavourite;
        Button btnChangeStatus;
        Button btnDelete;

        public MovieViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMovieName = itemView.findViewById(R.id.tvMovieName);
            tvMovieInfo = itemView.findViewById(R.id.tvMovieInfo);
            tvMovieStatus = itemView.findViewById(R.id.tvMovieStatus);
            tvRating = itemView.findViewById(R.id.tvRating);
            btnFavourite = itemView.findViewById(R.id.btnFavourite);
            btnChangeStatus = itemView.findViewById(R.id.btnChangeStatus);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}