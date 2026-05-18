package com.example.recipeapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.Toast;
import com.example.recipeapp.R; // Your actual app package

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recipeapp.Adapters.RandomRecipeAdapter;
import com.example.recipeapp.Listeners.RandomRecipeResponseListener;
import com.example.recipeapp.Listeners.RecipeClickListener;
import com.example.recipeapp.Models.CuisineModel;
import com.example.recipeapp.Models.RandomRecipesApiResponse;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    DrawerLayout drawerLayout;
    NavigationView navigationView;
    ProgressDialog dialog;
    RequestManager manager;
    RecyclerView recyclerView;
    RandomRecipeAdapter adapter;
    SearchView searchView;
    List<String> tags = new ArrayList<>();

    BottomNavigationView bottomNavigationView;
    RecyclerView cuisineRecycler;
    List<CuisineModel> cuisineList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        FloatingActionButton fabChatbot = findViewById(R.id.fab_chatbot);
        fabChatbot.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, chatbot.class);
            startActivity(intent);
        });

        FloatingActionButton fabblog = findViewById(R.id.fab_blog);
        fabblog.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, blog.class);
            startActivity(intent);
        });

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        
        setupCuisineClickListeners();

        navigationView.setNavigationItemSelectedListener(item -> {
            CharSequence title = item.getTitle();
            if (title != null) {
                String selectedTag = title.toString();
                tags.clear();
                tags.add(selectedTag);
                manager.getRandomRecipes(randomRecipeResponselistener, tags);
                dialog.show();
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                tags.clear();
                manager.getRandomRecipes(randomRecipeResponselistener, tags);
                dialog.show();
                return true;

            } else if (itemId == R.id.nav_ingredient) {
                Toast.makeText(this, "Search By Ingredients Clicked", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(MainActivity.this, IngredientSearchActivity.class));
                return true;

            } else if (itemId == R.id.nav_favorite) {
                Intent intent = new Intent(MainActivity.this, FavouriteRecipe.class);
                startActivity(intent);

                return true;

            } else if (itemId == R.id.nav_menu) {
                Toast.makeText(this, "Menu Clicked", Toast.LENGTH_SHORT).show();
                drawerLayout.openDrawer(GravityCompat.START);
                return true;
            }
            else if (itemId == R.id.nav_logout) {
                Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
                FirebaseAuth.getInstance().signOut();
                startActivity(new Intent(this, login.class));
                finish();
                return true;
            }

            return false;
        });

        dialog = new ProgressDialog(this);
        dialog.setTitle("Loading...");

        manager = new RequestManager(this);
        manager.getRandomRecipes(randomRecipeResponselistener, tags);
        dialog.show();

        searchView = findViewById(R.id.search_View);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                tags.clear();
                tags.add(query);
                manager.getRandomRecipes(randomRecipeResponselistener, tags);
                dialog.show();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        setupAutoComplete();
    }

    private void setupAutoComplete() {
        String[] suggestions = {
                "Biryani", "Karahi", "Nihari", "Haleem", "Seekh Kebab",
                "Chapli Kebab", "Kabuli Pulao", "Shinwari Karahi", "Mantu",
                "Karachi Street Food", "Sindhi Pulao", "Punjabi Thali", "Balochi Sajji"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, suggestions);
        AutoCompleteTextView autoComplete = searchView.findViewById(androidx.appcompat.R.id.search_src_text);
        autoComplete.setAdapter(adapter);

        autoComplete.setOnItemClickListener((parent, view, position, id) -> {
            String selectedQuery = adapter.getItem(position);
            searchView.setQuery(selectedQuery, false); // set query in search bar
        });
    }

    private void setupCuisineClickListeners() {
        int[] cuisineIds = {
                R.id.italian_circle,
                R.id.korean_circle,
                R.id.european_circle,
                R.id.asian_circle,
                R.id.chinese_circle,
                R.id.japanese_circle,
                R.id.thai_circle,
                R.id.spanish_circle,
                R.id.british_circle,
                R.id.mediterranean_circle
        };

        String[] cuisineNames = {
                "Italian",
                "Korean",
                "European",
                "Asian",
                "Chinese",
                "Japanese",
                "Thai",
                "Spanish",
                "British",
                "Mediterranean"
        };

        for (int i = 0; i < cuisineIds.length; i++) {
            int finalI = i;
            findViewById(cuisineIds[i]).setOnClickListener(v -> {
                fetchCuisineRecipes(cuisineNames[finalI]);
            });
        }
    }

    private void fetchCuisineRecipes(String cuisine) {
        dialog.show();
        manager.getRecipesByCuisine(randomRecipeResponselistener, cuisine);
    }


    private final RandomRecipeResponseListener randomRecipeResponselistener = new RandomRecipeResponseListener() {
        @Override
        public void didFetch(RandomRecipesApiResponse response, String message) {
            recyclerView = findViewById(R.id.recyclerrandom);
            recyclerView.setHasFixedSize(true);
            recyclerView.setLayoutManager(new GridLayoutManager(MainActivity.this, 1));
            adapter = new RandomRecipeAdapter(MainActivity.this, response.recipes, recipeClickListener);
            recyclerView.setAdapter(adapter);
            dialog.dismiss();
        }

        @Override
        public void didError(String message) {
            Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        }
    };

    private final RecipeClickListener recipeClickListener = id ->
            startActivity(new Intent(MainActivity.this, RecipeDetailsActivity.class).putExtra("id", id));

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
