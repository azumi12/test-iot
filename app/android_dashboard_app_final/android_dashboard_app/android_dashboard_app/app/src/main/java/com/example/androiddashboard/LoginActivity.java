package com.example.androiddashboard;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.gson.JsonObject;

public class LoginActivity extends AppCompatActivity {
    
    private EditText emailEditText;
    private EditText passwordEditText;
    private Button loginButton;
    private Button registerButton;
    private ProgressBar progressBar;
    private TextView errorTextView;
    
    private SupabaseClient supabaseClient;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        initializeViews();
        setupClickListeners();
        
        supabaseClient = SupabaseClient.getInstance();
    }
    
    private void initializeViews() {
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        registerButton = findViewById(R.id.registerButton);
        progressBar = findViewById(R.id.progressBar);
        errorTextView = findViewById(R.id.errorTextView);
        
        // Hide progress bar and error text initially
        progressBar.setVisibility(View.GONE);
        errorTextView.setVisibility(View.GONE);
    }
    
    private void setupClickListeners() {
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performLogin();
            }
        });
        
        registerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateToRegister();
            }
        });
    }
    
    private void performLogin() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        
        // Validate input
        if (email.isEmpty()) {
            showError("Por favor ingresa tu email");
            return;
        }
        
        if (password.isEmpty()) {
            showError("Por favor ingresa tu contraseña");
            return;
        }
        
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Por favor ingresa un email válido");
            return;
        }
        
        // Show loading state
        setLoadingState(true);
        hideError();
        
        // Perform login
        supabaseClient.signIn(email, password, new SupabaseClient.AuthCallback() {
            @Override
            public void onSuccess(String accessToken, String refreshToken, JsonObject user) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setLoadingState(false);
                        Toast.makeText(LoginActivity.this, "¡Bienvenido!", Toast.LENGTH_SHORT).show();
                        navigateToDashboard();
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setLoadingState(false);
                        showError(getErrorMessage(error));
                    }
                });
            }
        });
    }
    
    private void navigateToRegister() {
        Intent intent = new Intent(this, RegisterActivity.class);
        startActivity(intent);
    }
    
    private void navigateToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        startActivity(intent);

    }
    
    private void setLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!isLoading);
        registerButton.setEnabled(!isLoading);
        emailEditText.setEnabled(!isLoading);
        passwordEditText.setEnabled(!isLoading);
        
        if (isLoading) {
            loginButton.setText("Iniciando sesión...");
        } else {
            loginButton.setText("Iniciar Sesión");
        }
    }
    
    private void showError(String message) {
        errorTextView.setText(message);
        errorTextView.setVisibility(View.VISIBLE);
    }
    
    private void hideError() {
        errorTextView.setVisibility(View.GONE);
    }
    
    private String getErrorMessage(String error) {
        if (error.contains("Invalid login credentials")) {
            return "Email o contraseña incorrectos";
        } else if (error.contains("Email not confirmed")) {
            return "Por favor confirma tu email antes de iniciar sesión";
        } else if (error.contains("Network error")) {
            return "Error de conexión. Verifica tu internet.";
        } else {
            return "Error al iniciar sesión: " + error;
        }
    }
}

