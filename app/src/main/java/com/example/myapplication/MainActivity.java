package com.example.myapplication;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int SMS_PERMISSION_REQUEST_CODE = 3;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 4;

    private EditText driverName, driverPhone, driverAddress, driverNumberPlate;
    private Button sendButton, scanQRCodeButton, logoutButton, selectContactsButton;
    private TextView userEmailTextView;

    private FusedLocationProviderClient fusedLocationClient;
    private String latitude = "Latitude Not Available";
    private String longitude = "Longitude Not Available";
    private List<Map<String, String>> selectedContacts;

    // Firebase Authentication
    private FirebaseAuth auth;
    private FirebaseUser user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase authentication
        auth = FirebaseAuth.getInstance();
        user = auth.getCurrentUser();

        if (user == null) {
            // Redirect to login if user is not authenticated
            Intent intent = new Intent(getApplicationContext(), Login.class);
            startActivity(intent);
            finish();
        } else {
            // Set the authenticated user's email
            userEmailTextView = findViewById(R.id.user);
            userEmailTextView.setText(user.getEmail());
        }

        // Initialize UI elements
        driverName = findViewById(R.id.driverName);
        driverPhone = findViewById(R.id.driverPhone);
        driverAddress = findViewById(R.id.driverAddress);
        driverNumberPlate = findViewById(R.id.driverNumberPlate);
        sendButton = findViewById(R.id.sendButton);
        scanQRCodeButton = findViewById(R.id.scanQRCodeButton);
        logoutButton = findViewById(R.id.logout);
        selectContactsButton = findViewById(R.id.selectContactsButton);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Load selected contacts from MainActivity2
        loadSelectedContacts();

        // Handle sending driver details via SMS
        sendButton.setOnClickListener(v -> {
            if (selectedContacts.isEmpty()) {
                Toast.makeText(MainActivity.this, "No contacts selected", Toast.LENGTH_SHORT).show();
            } else if (!hasSmsPermission()) {
                requestSmsPermission();
            } else {
                sendDriverDetails();
            }
        });

        // Scan QR code button handler
        scanQRCodeButton.setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setPrompt("Scan a QR Code");
            options.setCameraId(0);  // Use a specific camera of the device
            options.setBeepEnabled(false);
            options.setBarcodeImageEnabled(true);
            qrCodeLauncher.launch(options);
        });

        // Select contacts button handler
        selectContactsButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MainActivity2.class);
            startActivity(intent);
        });

        // Logout button handler
        logoutButton.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(getApplicationContext(), Login.class));
            finish();
        });

        // Request location updates
        requestLocationUpdates();
    }

    // QR Code Scan handler
    private final ActivityResultLauncher<ScanOptions> qrCodeLauncher = registerForActivityResult(new ScanContract(), result -> {
        if (result.getContents() != null) {
            // Parse the scanned QR code content
            try {
                Gson gson = new Gson();
                Map<String, String> driverDetails = gson.fromJson(result.getContents(), new TypeToken<Map<String, String>>() {}.getType());

                // Update the driver details fields
                driverName.setText(driverDetails.getOrDefault("name", ""));
                driverPhone.setText(driverDetails.getOrDefault("phone", ""));
                driverAddress.setText(driverDetails.getOrDefault("address", ""));
                driverNumberPlate.setText(driverDetails.getOrDefault("number_plate", ""));

                Toast.makeText(MainActivity.this, "Driver details updated from QR code", Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                Toast.makeText(MainActivity.this, "Invalid QR code format", Toast.LENGTH_LONG).show();
                Log.e("MainActivity", "Error parsing QR code: " + e.getMessage());
            }
        }
    });

    // Load selected contacts from SharedPreferences
    private void loadSelectedContacts() {
        SharedPreferences sharedPreferences = getSharedPreferences(MainActivity2.PREFS_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        String json = sharedPreferences.getString(MainActivity2.PHONE_BOOK_KEY, null);
        Type type = new TypeToken<ArrayList<Map<String, String>>>() {}.getType();
        if (json != null) {
            selectedContacts = gson.fromJson(json, type);
            Log.d("MainActivity", "Loaded contacts: " + selectedContacts.toString());
        } else {
            selectedContacts = new ArrayList<>();
            Log.d("MainActivity", "No contacts loaded.");
        }
    }

    // Send driver details to selected contacts via SMS
    private void sendDriverDetails() {
        String locationUrl = "https://maps.google.com/?q=" + latitude + "," + longitude;
        String message ="Driver Details\n"+ "Driver Name: " + driverName.getText().toString() + "\nPhone: " + driverPhone.getText().toString() + "\nAddress: " + driverAddress.getText().toString() + "\nNumber Plate: " + driverNumberPlate.getText().toString() + "\nLocation: " + locationUrl;

        for (Map<String, String> contact : selectedContacts) {
            String phoneNumber = contact.get("phone");
            Log.d("MainActivity", "Sending SMS to: " + phoneNumber);

            SmsManager smsManager = SmsManager.getDefault();
            ArrayList<String> parts = smsManager.divideMessage(message);

            try {
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null);
                Toast.makeText(this, "SMS sent to " + phoneNumber, Toast.LENGTH_SHORT).show();
            } catch (SecurityException e) {
                Log.e("MainActivity", "SMS permission denied: " + e.getMessage());
                Toast.makeText(this, "Permission denied to send SMS", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Log.e("MainActivity", "Failed to send SMS to: " + phoneNumber, e);
                Toast.makeText(this, "Failed to send SMS to " + phoneNumber, Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Check if SMS permission is granted
    private boolean hasSmsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    // Request SMS permission
    private void requestSmsPermission() {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_REQUEST_CODE);
    }

    // Request location updates
    private void requestLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            startLocationUpdates();
        }
    }

    // Start location updates
    private void startLocationUpdates() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000L)
                .setMinUpdateIntervalMillis(5000L)
                .build();

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null);
    }

    // Location callback to receive location updates
    private final LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult locationResult) {
            if (locationResult.getLocations().size() > 0) {
                Location location = locationResult.getLocations().get(0);
                latitude = String.valueOf(location.getLatitude());
                longitude = String.valueOf(location.getLongitude());
                Log.d("MainActivity", "Current Location: Latitude=" + latitude + ", Longitude=" + longitude);
            }
        }
    };

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SMS_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                sendDriverDetails();
            } else {
                Toast.makeText(this, "SMS permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }
}



