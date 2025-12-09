package com.bmkg.retrofit;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.bmkg.retrofit.api.ApiClient;
import com.bmkg.retrofit.api.ApiService;
import com.bmkg.retrofit.model.CuacaItem;
import com.bmkg.retrofit.model.DailyForecast;
import com.bmkg.retrofit.model.DataItem;
import com.bmkg.retrofit.model.ResponseData;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WeatherActivity extends AppCompatActivity {

    private static final String TAG = "WeatherActivity"; // TAMBAHKAN

    TextView tvLokasi, tvSuhu, tvCuaca;
    RecyclerView rvJam;
    RecyclerView rvDaily;
    ProgressBar progressBar;
    View contentLayout;

    private WeatherHourAdapter hourAdapter;
    private DailyForecastAdapter dailyAdapter;
    private List<CuacaItem> jamList;
    private List<DailyForecast> dailyList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate: Started"); // TAMBAHKAN
        setContentView(R.layout.activity_weather);

        // TAMBAHKAN: Cek apakah view ditemukan
        tvLokasi = findViewById(R.id.tvLokasi);
        tvSuhu = findViewById(R.id.tvSuhu);
        tvCuaca = findViewById(R.id.tvCuaca);
        progressBar = findViewById(R.id.progressBar);
        contentLayout = findViewById(R.id.contentLayout);

        Log.d(TAG, "progressBar: " + (progressBar != null)); // TAMBAHKAN
        Log.d(TAG, "contentLayout: " + (contentLayout != null)); // TAMBAHKAN

        rvJam = findViewById(R.id.rvJam);
        rvJam.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        rvDaily = findViewById(R.id.rvDaily);
        rvDaily.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        );

        jamList = new ArrayList<>();
        hourAdapter = new WeatherHourAdapter(jamList, this);
        rvJam.setAdapter(hourAdapter);

        dailyList = new ArrayList<>();
        dailyAdapter = new DailyForecastAdapter(dailyList, this);
        rvDaily.setAdapter(dailyAdapter);

        String kodeAdm4 = getIntent().getStringExtra("kode_wilayah");
        Log.d(TAG, "kode_wilayah: " + kodeAdm4); // TAMBAHKAN

        if (kodeAdm4 == null || kodeAdm4.isEmpty()) {
            Toast.makeText(this, "Kode wilayah tidak valid", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadWeather(kodeAdm4);
    }

    private void loadWeather(String adm4Code) {
        Log.d(TAG, "loadWeather: Starting for code " + adm4Code); // TAMBAHKAN

        // Show loading
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
            Log.d(TAG, "ProgressBar set to VISIBLE"); // TAMBAHKAN
        }
        if (contentLayout != null) {
            contentLayout.setVisibility(View.GONE);
            Log.d(TAG, "ContentLayout set to GONE"); // TAMBAHKAN
        }

        ApiService api = ApiClient.getClient().create(ApiService.class);
        Call<ResponseData> call = api.getWeatherByAdm4(adm4Code);

        Log.d(TAG, "API Call URL: " + call.request().url()); // TAMBAHKAN - CEK URL

        call.enqueue(new Callback<ResponseData>() {
            @Override
            public void onResponse(Call<ResponseData> call, Response<ResponseData> response) {
                Log.d(TAG, "onResponse: Received, code=" + response.code()); // TAMBAHKAN

                // Hide loading
                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (contentLayout != null) contentLayout.setVisibility(View.VISIBLE);

                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "Response not successful or body is null"); // TAMBAHKAN
                    Toast.makeText(WeatherActivity.this,
                            "Gagal memuat data cuaca (Code: " + response.code() + ")",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                if (response.body().data == null || response.body().data.isEmpty()) {
                    Log.e(TAG, "Data is null or empty"); // TAMBAHKAN
                    Toast.makeText(WeatherActivity.this,
                            "Data cuaca tidak tersedia", Toast.LENGTH_SHORT).show();
                    return;
                }

                DataItem item = response.body().data.get(0);
                Log.d(TAG, "Data received for: " + item.lokasi.desa); // TAMBAHKAN

                tvLokasi.setText(item.lokasi.desa + ", " + item.lokasi.kecamatan);

                if (item.cuaca == null || item.cuaca.isEmpty() ||
                        item.cuaca.get(0) == null || item.cuaca.get(0).isEmpty()) {
                    Log.e(TAG, "Cuaca data is incomplete"); // TAMBAHKAN
                    Toast.makeText(WeatherActivity.this,
                            "Data cuaca tidak lengkap", Toast.LENGTH_SHORT).show();
                    return;
                }

                CuacaItem first = item.cuaca.get(0).get(0);
                tvSuhu.setText(first.t + "°");
                tvCuaca.setText(first.weather_desc);

                jamList.clear();
                for (List<CuacaItem> inner : item.cuaca) {
                    jamList.addAll(inner);
                }
                Log.d(TAG, "Total jam items: " + jamList.size()); // TAMBAHKAN
                hourAdapter.notifyDataSetChanged();

                dailyList.clear();
                int maxHari = Math.min(item.cuaca.size(), 5);

                for (int d = 0; d < maxHari; d++) {
                    List<CuacaItem> hariList = item.cuaca.get(d);
                    if (hariList == null || hariList.isEmpty()) continue;

                    int maxTemp = Integer.MIN_VALUE;
                    int minTemp = Integer.MAX_VALUE;
                    double totalTp = 0;

                    for (CuacaItem c : hariList) {
                        if (c.t > maxTemp) maxTemp = c.t;
                        if (c.t < minTemp) minTemp = c.t;
                        totalTp += c.tp;
                    }

                    double avgTp = totalTp / hariList.size();
                    int rainChance = (int) Math.min(100, Math.round(avgTp * 20));

                    CuacaItem rep = hariList.get(hariList.size() / 2);
                    String localDate = rep.local_datetime.substring(0, 10);
                    String dayLabel = localDate.substring(8, 10) + "/" + localDate.substring(5, 7);

                    DailyForecast df = new DailyForecast(
                            dayLabel, maxTemp, minTemp,
                            rep.weather_desc, rep.image, rainChance
                    );
                    dailyList.add(df);
                }

                Log.d(TAG, "Total daily items: " + dailyList.size()); // TAMBAHKAN
                dailyAdapter.notifyDataSetChanged();

                Log.d(TAG, "Weather loaded successfully!"); // TAMBAHKAN
            }

            @Override
            public void onFailure(Call<ResponseData> call, Throwable t) {
                Log.e(TAG, "onFailure: " + t.getMessage(), t); // TAMBAHKAN - FULL STACK TRACE

                if (progressBar != null) progressBar.setVisibility(View.GONE);
                if (contentLayout != null) contentLayout.setVisibility(View.VISIBLE);

                Toast.makeText(WeatherActivity.this,
                        "Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
