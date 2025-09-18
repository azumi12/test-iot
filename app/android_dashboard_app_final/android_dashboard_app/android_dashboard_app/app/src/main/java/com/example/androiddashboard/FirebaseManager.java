package com.example.androiddashboard;

import android.util.Log;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class FirebaseManager {
    private static final String TAG = "FirebaseManager";
    private static FirebaseManager instance;
    private DatabaseReference databaseReference;
    private SensorDataListener sensorDataListener;
    
    // Interface para callbacks de datos de sensores
    public interface SensorDataListener {
        void onTemperatureUpdate(double temperature);
        void onHumidityUpdate(double humidity);
        void onConnectionStatusChanged(boolean isConnected);
        void onError(String error);
    }
    
    // Clase para representar datos de sensores
    public static class SensorData {
        public double temperature;
        public double humidity;
        public long timestamp;
        public String deviceId;
        
        public SensorData() {
            // Constructor vacío requerido por Firebase
        }
        
        public SensorData(double temperature, double humidity, long timestamp, String deviceId) {
            this.temperature = temperature;
            this.humidity = humidity;
            this.timestamp = timestamp;
            this.deviceId = deviceId;
        }
    }
    
    private FirebaseManager() {
        // Inicializar Firebase Database
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        // Configurar la URL de tu base de datos Firebase
        // database = FirebaseDatabase.getInstance("https://tu-proyecto-firebase-default-rtdb.firebaseio.com/");
        databaseReference = database.getReference();
        
        // Habilitar persistencia offline

    }
    
    public static synchronized FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }
    
    public void setSensorDataListener(SensorDataListener listener) {
        this.sensorDataListener = listener;
    }
    
    public void startListeningToSensorData() {
        // Escuchar cambios en tiempo real en los datos de sensores
        DatabaseReference sensorsRef = databaseReference.child("sensors");
        
        sensorsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                try {
                    if (dataSnapshot.exists()) {
                        SensorData sensorData = dataSnapshot.getValue(SensorData.class);
                        if (sensorData != null && sensorDataListener != null) {
                            sensorDataListener.onTemperatureUpdate(sensorData.temperature);
                            sensorDataListener.onHumidityUpdate(sensorData.humidity);
                            sensorDataListener.onConnectionStatusChanged(true);
                            Log.d(TAG, "Sensor data updated - Temp: " + sensorData.temperature + "°C, Humidity: " + sensorData.humidity + "%");
                        }
                    } else {
                        Log.w(TAG, "No sensor data found");
                        if (sensorDataListener != null) {
                            sensorDataListener.onConnectionStatusChanged(false);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing sensor data", e);
                    if (sensorDataListener != null) {
                        sensorDataListener.onError("Error al procesar datos: " + e.getMessage());
                    }
                }
            }
            
            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Firebase listener cancelled", databaseError.toException());
                if (sensorDataListener != null) {
                    sensorDataListener.onConnectionStatusChanged(false);
                    sensorDataListener.onError("Error de conexión: " + databaseError.getMessage());
                }
            }
        });
    }
    
    public void stopListeningToSensorData() {
        if (databaseReference != null) {
            databaseReference.child("sensors").child("esp32_001").removeEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {}
                
                @Override
                public void onCancelled(DatabaseError databaseError) {}
            });
        }
    }
    
    // Método para obtener historial de datos
    public void getHistoricalData(int limitToLast, HistoricalDataCallback callback) {
        DatabaseReference historyRef = databaseReference.child("history");
        
        historyRef.orderByChild("timestamp").limitToLast(limitToLast).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                try {
                    java.util.List<SensorData> historicalData = new java.util.ArrayList<>();
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        SensorData data = snapshot.getValue(SensorData.class);
                        if (data != null) {
                            historicalData.add(data);
                        }
                    }
                    callback.onHistoricalDataReceived(historicalData);
                } catch (Exception e) {
                    Log.e(TAG, "Error getting historical data", e);
                    callback.onError("Error al obtener datos históricos: " + e.getMessage());
                }
            }
            
            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Historical data query cancelled", databaseError.toException());
                callback.onError("Error de conexión: " + databaseError.getMessage());
            }
        });
    }
    
    // Interface para callbacks de datos históricos
    public interface HistoricalDataCallback {
        void onHistoricalDataReceived(java.util.List<SensorData> data);
        void onError(String error);
    }
    
    // Método para obtener alertas
    public void getAlerts(AlertsCallback callback) {
        DatabaseReference alertsRef = databaseReference.child("alerts");
        
        alertsRef.orderByChild("timestamp").limitToLast(50).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                try {
                    java.util.List<Alert> alerts = new java.util.ArrayList<>();
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        Alert alert = snapshot.getValue(Alert.class);
                        if (alert != null) {
                            alerts.add(alert);
                        }
                    }
                    callback.onAlertsReceived(alerts);
                } catch (Exception e) {
                    Log.e(TAG, "Error getting alerts", e);
                    callback.onError("Error al obtener alertas: " + e.getMessage());
                }
            }
            
            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Alerts query cancelled", databaseError.toException());
                callback.onError("Error de conexión: " + databaseError.getMessage());
            }
        });
    }
    
    // Clase para representar alertas
    public static class Alert {
        public String id;
        public String type;
        public String message;
        public String severity;
        public long timestamp;
        public boolean resolved;
        
        public Alert() {
            // Constructor vacío requerido por Firebase
        }
        
        public Alert(String id, String type, String message, String severity, long timestamp, boolean resolved) {
            this.id = id;
            this.type = type;
            this.message = message;
            this.severity = severity;
            this.timestamp = timestamp;
            this.resolved = resolved;
        }
    }
    
    // Interface para callbacks de alertas
    public interface AlertsCallback {
        void onAlertsReceived(java.util.List<Alert> alerts);
        void onError(String error);
    }
    
    // Método para generar reportes
    public void generateReport(String reportType, long startDate, long endDate, ReportCallback callback) {
        DatabaseReference historyRef = databaseReference.child("history");
        
        historyRef.orderByChild("timestamp").startAt(startDate).endAt(endDate).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                try {
                    java.util.List<SensorData> reportData = new java.util.ArrayList<>();
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        SensorData data = snapshot.getValue(SensorData.class);
                        if (data != null) {
                            reportData.add(data);
                        }
                    }
                    
                    // Generar estadísticas del reporte
                    ReportSummary summary = generateReportSummary(reportData, reportType);
                    callback.onReportGenerated(summary, reportData);
                } catch (Exception e) {
                    Log.e(TAG, "Error generating report", e);
                    callback.onError("Error al generar reporte: " + e.getMessage());
                }
            }
            
            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e(TAG, "Report query cancelled", databaseError.toException());
                callback.onError("Error de conexión: " + databaseError.getMessage());
            }
        });
    }
    
    private ReportSummary generateReportSummary(java.util.List<SensorData> data, String reportType) {
        if (data.isEmpty()) {
            return new ReportSummary(0, 0, 0, 0, 0, 0, 0);
        }
        
        double tempSum = 0, humSum = 0;
        double tempMin = Double.MAX_VALUE, tempMax = Double.MIN_VALUE;
        double humMin = Double.MAX_VALUE, humMax = Double.MIN_VALUE;
        
        for (SensorData item : data) {
            tempSum += item.temperature;
            humSum += item.humidity;
            
            tempMin = Math.min(tempMin, item.temperature);
            tempMax = Math.max(tempMax, item.temperature);
            humMin = Math.min(humMin, item.humidity);
            humMax = Math.max(humMax, item.humidity);
        }
        
        double tempAvg = tempSum / data.size();
        double humAvg = humSum / data.size();
        
        return new ReportSummary(tempAvg, humAvg, tempMin, tempMax, humMin, humMax, data.size());
    }
    
    // Clase para resumen de reportes
    public static class ReportSummary {
        public double avgTemperature;
        public double avgHumidity;
        public double minTemperature;
        public double maxTemperature;
        public double minHumidity;
        public double maxHumidity;
        public int totalReadings;
        
        public ReportSummary(double avgTemp, double avgHum, double minTemp, double maxTemp, 
                           double minHum, double maxHum, int total) {
            this.avgTemperature = avgTemp;
            this.avgHumidity = avgHum;
            this.minTemperature = minTemp;
            this.maxTemperature = maxTemp;
            this.minHumidity = minHum;
            this.maxHumidity = maxHum;
            this.totalReadings = total;
        }
    }
    
    // Interface para callbacks de reportes
    public interface ReportCallback {
        void onReportGenerated(ReportSummary summary, java.util.List<SensorData> data);
        void onError(String error);
    }
}

