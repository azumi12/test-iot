package com.example.androiddashboard;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlertsActivity extends AppCompatActivity implements FirebaseManager.AlertsCallback {
    
    private RecyclerView alertsRecyclerView;
    private ProgressBar progressBar;
    private TextView emptyTextView;
    private AlertsAdapter alertsAdapter;
    private FirebaseManager firebaseManager;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alerts);
        
        initializeViews();
        setupActionBar();
        setupRecyclerView();
        
        firebaseManager = FirebaseManager.getInstance();
        loadAlerts();
    }
    
    private void initializeViews() {
        alertsRecyclerView = findViewById(R.id.alertsRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        emptyTextView = findViewById(R.id.emptyTextView);
    }
    
    private void setupActionBar() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Alertas del Sistema");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }
    
    private void setupRecyclerView() {
        alertsAdapter = new AlertsAdapter(new ArrayList<>());
        alertsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        alertsRecyclerView.setAdapter(alertsAdapter);
    }
    
    private void loadAlerts() {
        showLoading(true);
        firebaseManager.getAlerts(this);
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        alertsRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
        emptyTextView.setVisibility(View.GONE);
    }
    
    @Override
    public void onAlertsReceived(List<FirebaseManager.Alert> alerts) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                showLoading(false);
                if (alerts.isEmpty()) {
                    emptyTextView.setVisibility(View.VISIBLE);
                    emptyTextView.setText("No hay alertas disponibles");
                } else {
                    alertsAdapter.updateData(alerts);
                }
            }
        });
    }
    
    @Override
    public void onError(String error) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                showLoading(false);
                Toast.makeText(AlertsActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                emptyTextView.setVisibility(View.VISIBLE);
                emptyTextView.setText("Error al cargar alertas");
            }
        });
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    // Adapter para el RecyclerView
    private static class AlertsAdapter extends RecyclerView.Adapter<AlertsAdapter.ViewHolder> {
        private List<FirebaseManager.Alert> alerts;
        private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        
        public AlertsAdapter(List<FirebaseManager.Alert> alerts) {
            this.alerts = alerts;
        }
        
        public void updateData(List<FirebaseManager.Alert> newAlerts) {
            this.alerts = newAlerts;
            notifyDataSetChanged();
        }
        
        @Override
        public ViewHolder onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_alert, parent, false);
            return new ViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            FirebaseManager.Alert alert = alerts.get(position);
            
            holder.messageTextView.setText(alert.message);
            holder.typeTextView.setText(alert.type != null ? alert.type.toUpperCase() : "ALERTA");
            holder.timestampTextView.setText(dateFormat.format(new Date(alert.timestamp)));
            
            // Configurar color según severidad
            int severityColor;
            switch (alert.severity != null ? alert.severity.toLowerCase() : "medium") {
                case "high":
                case "critical":
                    severityColor = android.R.color.holo_red_dark;
                    break;
                case "medium":
                    severityColor = android.R.color.holo_orange_dark;
                    break;
                case "low":
                    severityColor = android.R.color.holo_green_dark;
                    break;
                default:
                    severityColor = android.R.color.darker_gray;
                    break;
            }
            
            holder.severityIndicator.setBackgroundColor(
                holder.itemView.getContext().getResources().getColor(severityColor)
            );
            
            // Configurar estado resuelto
            if (alert.resolved) {
                holder.statusTextView.setText("RESUELTO");
                holder.statusTextView.setTextColor(
                    holder.itemView.getContext().getResources().getColor(android.R.color.holo_green_dark)
                );
                holder.itemView.setAlpha(0.6f);
            } else {
                holder.statusTextView.setText("ACTIVO");
                holder.statusTextView.setTextColor(
                    holder.itemView.getContext().getResources().getColor(android.R.color.holo_red_dark)
                );
                holder.itemView.setAlpha(1.0f);
            }
        }
        
        @Override
        public int getItemCount() {
            return alerts.size();
        }
        
        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView messageTextView;
            TextView typeTextView;
            TextView timestampTextView;
            TextView statusTextView;
            View severityIndicator;
            
            ViewHolder(View itemView) {
                super(itemView);
                messageTextView = itemView.findViewById(R.id.messageText);
                typeTextView = itemView.findViewById(R.id.typeText);
                timestampTextView = itemView.findViewById(R.id.timestampText);
                statusTextView = itemView.findViewById(R.id.statusText);
                severityIndicator = itemView.findViewById(R.id.severityIndicator);
            }
        }
    }
}

