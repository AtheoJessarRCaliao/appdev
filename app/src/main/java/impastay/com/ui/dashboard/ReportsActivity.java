package impastay.com.ui.dashboard;

import android.graphics.Color;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import impastay.com.R;
import java.util.ArrayList;
import java.util.List;

public class ReportsActivity extends AppCompatActivity {

    private BarChart revenueChart;
    private LineChart volumeChart;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);
        
        findViewById(R.id.toolbar).setOnClickListener(v -> finish());

        revenueChart = findViewById(R.id.revenueChart);
        volumeChart = findViewById(R.id.volumeChart);

        setupRevenueChart();
        setupVolumeChart();
    }

    private void setupRevenueChart() {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, 15000f));
        entries.add(new BarEntry(1, 22000f));
        entries.add(new BarEntry(2, 18000f));
        entries.add(new BarEntry(3, 28000f));
        entries.add(new BarEntry(4, 35000f));
        entries.add(new BarEntry(5, 31000f));

        BarDataSet dataSet = new BarDataSet(entries, "Monthly Revenue (₱)");
        dataSet.setColor(getResources().getColor(R.color.primaryColor));
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        revenueChart.setData(barData);
        
        // Customizing Axis
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun"};
        XAxis xAxis = revenueChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(months));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        
        revenueChart.getAxisRight().setEnabled(false);
        revenueChart.getDescription().setEnabled(false);
        revenueChart.animateY(1000);
        revenueChart.invalidate();
    }

    private void setupVolumeChart() {
        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(0, 10f));
        entries.add(new Entry(1, 15f));
        entries.add(new Entry(2, 12f));
        entries.add(new Entry(3, 20f));
        entries.add(new Entry(4, 25f));
        entries.add(new Entry(5, 22f));

        LineDataSet dataSet = new LineDataSet(entries, "Monthly Customers");
        dataSet.setColor(getResources().getColor(R.color.primaryColor));
        dataSet.setCircleColor(getResources().getColor(R.color.primaryColor));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(true);
        dataSet.setValueTextSize(10f);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        LineData lineData = new LineData(dataSet);
        volumeChart.setData(lineData);

        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun"};
        XAxis xAxis = volumeChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(months));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

        volumeChart.getAxisRight().setEnabled(false);
        volumeChart.getDescription().setEnabled(false);
        volumeChart.animateX(1000);
        volumeChart.invalidate();
    }
}
