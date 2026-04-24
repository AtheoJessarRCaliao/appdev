package impastay.com.ui.dashboard;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.models.Booking;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalyticsFragment extends Fragment {

    private static final String TAG = "AnalyticsFragment";
    private LineChart revenueChart;
    private BarChart customerBarChart, demographicsChart;
    private TextView tvTotalRevenue, tvAvgNightly, tvOccupancyRate;
    private FirebaseFirestore db;
    private String ownerId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);

        db = FirebaseFirestore.getInstance();
        ownerId = FirebaseAuth.getInstance().getUid();

        revenueChart = view.findViewById(R.id.revenueChart);
        customerBarChart = view.findViewById(R.id.customerBarChart);
        demographicsChart = view.findViewById(R.id.demographicsChart);
        tvTotalRevenue = view.findViewById(R.id.tvTotalRevenue);
        tvAvgNightly = view.findViewById(R.id.tvAvgNightly);
        tvOccupancyRate = view.findViewById(R.id.tvOccupancyRate);

        setupCharts();
        loadAnalyticsData();

        return view;
    }

    private void setupCharts() {
        // Setup Line Chart (Revenue)
        revenueChart.getDescription().setEnabled(false);
        revenueChart.setTouchEnabled(true);
        revenueChart.setDrawGridBackground(false);
        revenueChart.setNoDataText("Analyzing revenue trends...");
        revenueChart.getAxisRight().setEnabled(false);
        revenueChart.getLegend().setEnabled(false);

        XAxis revX = revenueChart.getXAxis();
        revX.setPosition(XAxis.XAxisPosition.BOTTOM);
        revX.setDrawGridLines(false);
        revX.setAxisLineColor(Color.LTGRAY);
        revX.setTextColor(Color.GRAY);
        revX.setGranularity(1f);
        revX.setYOffset(10f);

        YAxis revY = revenueChart.getAxisLeft();
        revY.setDrawGridLines(true);
        revY.setGridColor(Color.parseColor("#F0F0F0"));
        revY.setAxisLineColor(Color.TRANSPARENT);
        revY.setTextColor(Color.GRAY);
        revY.setAxisMinimum(0f);
        revY.setXOffset(10f);
        revY.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000) return "₱" + (int)(value/1000) + "k";
                return "₱" + (int)value;
            }
        });

        // Setup Bar Chart (Customer Volume)
        customerBarChart.getDescription().setEnabled(false);
        customerBarChart.setDrawGridBackground(false);
        customerBarChart.setNoDataText("Analyzing guest volume...");
        customerBarChart.setDrawBarShadow(false);
        customerBarChart.getAxisRight().setEnabled(false);
        customerBarChart.getLegend().setEnabled(false);

        XAxis custX = customerBarChart.getXAxis();
        custX.setPosition(XAxis.XAxisPosition.BOTTOM);
        custX.setDrawGridLines(false);
        custX.setAxisLineColor(Color.LTGRAY);
        custX.setTextColor(Color.GRAY);
        custX.setGranularity(1f);
        custX.setYOffset(10f);

        YAxis custY = customerBarChart.getAxisLeft();
        custY.setDrawGridLines(true);
        custY.setGridColor(Color.parseColor("#F0F0F0"));
        custY.setAxisLineColor(Color.TRANSPARENT);
        custY.setTextColor(Color.GRAY);
        custY.setAxisMinimum(0f);
        custY.setGranularity(1f);
        custY.setXOffset(10f);

        // Setup Demographics Chart
        demographicsChart.getDescription().setEnabled(false);
        demographicsChart.setDrawGridBackground(false);
        demographicsChart.getAxisRight().setEnabled(false);
        demographicsChart.getLegend().setEnabled(true);
        demographicsChart.getLegend().setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        demographicsChart.getLegend().setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        
        XAxis demoX = demographicsChart.getXAxis();
        demoX.setPosition(XAxis.XAxisPosition.BOTTOM);
        demoX.setDrawGridLines(false);
        demoX.setGranularity(1f);
        
        YAxis demoY = demographicsChart.getAxisLeft();
        demoY.setAxisMinimum(0f);
        demoY.setGranularity(1f);
    }

    private void loadAnalyticsData() {
        if (ownerId == null) return;

        db.collection(FirestoreContract.COLLECTION_BOOKINGS)
                .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Listen failed.", error);
                        return;
                    }

                    if (value != null) {
                        List<Booking> bookings = value.toObjects(Booking.class);
                        db.collection(FirestoreContract.COLLECTION_UNITS)
                                .whereEqualTo(FirestoreContract.FIELD_OWNER_ID, ownerId)
                                .get()
                                .addOnSuccessListener(unitSnapshots -> {
                                    if (isAdded()) {
                                        processAnalytics(bookings, unitSnapshots.size());
                                    }
                                });
                    }
                });
    }

    private void processAnalytics(List<Booking> bookings, int totalUnits) {
        double totalRevenue = 0;
        int confirmedBookings = 0;
        long totalBookedDays = 0;
        
        for (Booking booking : bookings) {
            String status = booking.status != null ? booking.status.toUpperCase() : "";
            if (status.equals("CONFIRMED") || status.equals("CHECKED_IN") || 
                status.equals("COMPLETED") || status.equals("CHECKED_OUT") || status.equals("APPROVED")) {
                
                double amount = booking.getResolvedAmount();
                totalRevenue += amount;
                confirmedBookings++;
                
                Date start = booking.getResolvedStartDate();
                Date end = booking.getResolvedEndDate();
                if (start != null && end != null) {
                    long diff = end.getTime() - start.getTime();
                    totalBookedDays += (diff / (1000 * 60 * 60 * 24));
                }
            }
        }

        tvTotalRevenue.setText("₱" + String.format(Locale.getDefault(), "%,.2f", totalRevenue));
        
        if (confirmedBookings > 0) {
            tvAvgNightly.setText("₱" + String.format(Locale.getDefault(), "%,.2f", totalRevenue / confirmedBookings));
        } else {
            tvAvgNightly.setText("₱0.00");
        }

        if (totalUnits > 0) {
            double occupancy = (double) totalBookedDays / (totalUnits * 30.0) * 100;
            tvOccupancyRate.setText(String.format(Locale.getDefault(), "%.1f%%", Math.min(occupancy, 100)));
        } else {
            tvOccupancyRate.setText("0%");
        }

        updateCharts(bookings);
        updateDemographicsChart(bookings);
    }

    private void updateCharts(List<Booking> bookings) {
        Map<String, Double> monthlyRevenue = new LinkedHashMap<>();
        Map<String, Integer> monthlyVolume = new LinkedHashMap<>();
        Map<String, String> monthLabels = new LinkedHashMap<>();
        
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyyMM", Locale.getDefault());
        SimpleDateFormat labelFormat = new SimpleDateFormat("MMM", Locale.getDefault());
        
        // Initialize last 6 months chronologically (past to present)
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -5);
        
        for (int i = 0; i < 6; i++) {
            String key = keyFormat.format(cal.getTime());
            monthlyRevenue.put(key, 0.0);
            monthlyVolume.put(key, 0);
            monthLabels.put(key, labelFormat.format(cal.getTime()));
            cal.add(Calendar.MONTH, 1);
        }

        for (Booking booking : bookings) {
            String status = booking.status != null ? booking.status.toUpperCase() : "";
            if (status.equals("CONFIRMED") || status.equals("CHECKED_IN") || 
                status.equals("COMPLETED") || status.equals("CHECKED_OUT") || status.equals("APPROVED")) {
                
                Date date = booking.getResolvedStartDate();
                if (date != null) {
                    String key = keyFormat.format(date);
                    if (monthlyRevenue.containsKey(key)) {
                        monthlyRevenue.put(key, monthlyRevenue.get(key) + booking.getResolvedAmount());
                        monthlyVolume.put(key, monthlyVolume.get(key) + (booking.occupants > 0 ? booking.occupants : 1));
                    }
                }
            }
        }

        ArrayList<Entry> revEntries = new ArrayList<>();
        ArrayList<BarEntry> custEntries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        int index = 0;
        
        for (String key : monthlyRevenue.keySet()) {
            revEntries.add(new Entry(index, monthlyRevenue.get(key).floatValue()));
            custEntries.add(new BarEntry(index, monthlyVolume.get(key).floatValue()));
            labels.add(monthLabels.get(key));
            index++;
        }

        // Apply Line Chart Data
        LineDataSet revSet = new LineDataSet(revEntries, "Monthly Revenue");
        styleLineDataSet(revSet);
        LineData revData = new LineData(revSet);
        revenueChart.setData(revData);
        revenueChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        revenueChart.animateY(1000);
        revenueChart.invalidate();

        // Apply Bar Chart Data
        BarDataSet custSet = new BarDataSet(custEntries, "Monthly Guests");
        styleBarDataSet(custSet);
        BarData custData = new BarData(custSet);
        custData.setBarWidth(0.6f);
        customerBarChart.setData(custData);
        customerBarChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        customerBarChart.animateY(1000);
        customerBarChart.invalidate();
    }

    private void updateDemographicsChart(List<Booking> bookings) {
        int female = 0, male = 0, foreigner = 0;
        for (Booking b : bookings) {
            String status = b.status != null ? b.status.toUpperCase() : "";
            if (status.equals("CONFIRMED") || status.equals("CHECKED_IN") || status.equals("COMPLETED") || status.equals("CHECKED_OUT")) {
                female += b.getResolvedFemaleCount();
                male += b.getResolvedMaleCount();
                foreigner += b.getResolvedForeignerCount();
            }
        }

        ArrayList<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, female));
        entries.add(new BarEntry(1, male));
        entries.add(new BarEntry(2, foreigner));

        BarDataSet dataSet = new BarDataSet(entries, "Guest Categories");
        dataSet.setColors(new int[]{Color.parseColor("#E91E63"), Color.parseColor("#2196F3"), Color.parseColor("#FF9800")});
        dataSet.setDrawValues(true);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float value) { return String.valueOf((int)value); }
        });

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.5f);
        demographicsChart.setData(data);
        demographicsChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(new String[]{"Female", "Male", "Foreigner"}));
        demographicsChart.animateY(1000);
        demographicsChart.invalidate();
    }

    private void styleLineDataSet(LineDataSet dataSet) {
        int primaryColor = Color.parseColor("#2E7D32");
        try {
            primaryColor = ContextCompat.getColor(requireContext(), R.color.primaryColor);
        } catch (Exception ignored) {}

        dataSet.setColor(primaryColor);
        dataSet.setLineWidth(3f);
        dataSet.setCircleColor(primaryColor);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(true);
        dataSet.setCircleHoleRadius(2f);
        dataSet.setCircleHoleColor(Color.WHITE);
        
        dataSet.setDrawFilled(true);
        dataSet.setFillAlpha(40);
        
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawValues(true);
        dataSet.setValueTextSize(9f);
        dataSet.setValueTextColor(Color.GRAY);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value == 0) return "";
                if (value >= 1000) return "₱" + (int)(value/1000) + "k";
                return "₱" + (int)value;
            }
        });
    }

    private void styleBarDataSet(BarDataSet dataSet) {
        int color = Color.parseColor("#8BC34A"); // Default secondary green
        try {
            color = ContextCompat.getColor(requireContext(), R.color.secondaryColor);
        } catch (Exception ignored) {}

        dataSet.setColor(color);
        dataSet.setDrawValues(true);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(Color.GRAY);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value > 0 ? String.valueOf((int) value) : "";
            }
        });
    }
}
