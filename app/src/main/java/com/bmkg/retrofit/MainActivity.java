package com.bmkg.retrofit;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.bmkg.retrofit.model.Location;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    RecyclerView rvLokasi;
    ProgressBar progressBar; // TAMBAHKAN INI
    private ExecutorService executorService; // TAMBAHKAN INI

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rvLokasi = findViewById(R.id.rvLokasi);
        progressBar = findViewById(R.id.progressBar); // TAMBAHKAN INI

        rvLokasi.setLayoutManager(new LinearLayoutManager(this));
        executorService = Executors.newSingleThreadExecutor(); // TAMBAHKAN INI

        // UBAH: Load data di background thread
        loadLocationsAsync();
    }

    // TAMBAHKAN METHOD INI
    private void loadLocationsAsync() {
        progressBar.setVisibility(View.VISIBLE);
        rvLokasi.setVisibility(View.GONE);

        executorService.execute(() -> {
            List<Location> list = loadLocations();

            // Update UI di main thread
            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                rvLokasi.setVisibility(View.VISIBLE);

                if (list != null && !list.isEmpty()) {
                    LocationAdapter adapter = new LocationAdapter(list,
                            loc -> {
                                Intent intent = new Intent(MainActivity.this, WeatherActivity.class);
                                intent.putExtra("kode_wilayah", loc.getCode());
                                startActivity(intent);
                            },
                            loc -> {
                                openGoogleMaps(loc);
                            }
                    );
                    rvLokasi.setAdapter(adapter);
                } else {
                    Toast.makeText(MainActivity.this, "Tidak ada data lokasi", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown(); // TAMBAHKAN INI
        }
    }

    private void openGoogleMaps(Location location) {
        double lat = location.getLat();
        double lng = location.getLng();

        if (lat == 0.0 && lng == 0.0) {
            Toast.makeText(this, "Koordinat tidak tersedia untuk lokasi ini", Toast.LENGTH_SHORT).show();
            return;
        }

        String uri = "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + location.getName() + ")";
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
        intent.setPackage("com.google.android.apps.maps");

        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            String url = "https://www.google.com/maps/search/?api=1&query=" + lat + "," + lng;
            Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(webIntent);
        }
    }

    private List<Location> loadLocations() {
        List<Location> list = new ArrayList<>();

        try {
            InputStream is = getAssets().open("lokasi.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();

            String json = new String(buffer, "UTF-8");

            Gson gson = new Gson();
            Type listType = new TypeToken<List<Location>>() {}.getType();
            list = gson.fromJson(json, listType);

        } catch (Exception e) {
            e.printStackTrace();
            runOnUiThread(() -> {
                Toast.makeText(this, "Error loading locations: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        }

        return list;
    }
}