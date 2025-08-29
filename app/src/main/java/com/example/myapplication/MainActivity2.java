package com.example.myapplication;

import androidx.appcompat.app.AppCompatActivity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.TextView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity2 extends AppCompatActivity {

    public static final String PREFS_NAME = "PhoneBookPrefs";
    public static final String PHONE_BOOK_KEY = "phone_book";

    // Declare views
    EditText nameEditText, phoneNumberEditText;
    Button saveButton, loadButton;
    TextView phoneBookTextView;

    // A list to store the phone book
    List<Map<String, String>> phoneBook;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main2);

        // Initialize views
        nameEditText = findViewById(R.id.nameEditText);
        phoneNumberEditText = findViewById(R.id.phoneNumberEditText);
        saveButton = findViewById(R.id.saveButton);
        loadButton = findViewById(R.id.loadButton);
        phoneBookTextView = findViewById(R.id.phoneBookTextView);

        // Load the phone book from SharedPreferences
        phoneBook = loadPhoneBook();

        // Save name and phone number
        saveButton.setOnClickListener(v -> {
            String name = nameEditText.getText().toString();
            String phoneNumber = phoneNumberEditText.getText().toString();

            if (!name.isEmpty() && !phoneNumber.isEmpty()) {
                if (phoneBook.size() < 10) {
                    saveContact(name, phoneNumber);
                    nameEditText.setText(""); // Clear the name input field
                    phoneNumberEditText.setText(""); // Clear the phone number input field
                    Toast.makeText(MainActivity2.this, "Contact saved!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity2.this, "Phone book is full (maximum 10 contacts).", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(MainActivity2.this, "Please enter both name and phone number", Toast.LENGTH_SHORT).show();
            }
        });

        // Load phone numbers and names
        loadButton.setOnClickListener(v -> displayPhoneBook());
    }

    // Method to save a contact to the phone book
    private void saveContact(String name, String phoneNumber) {
        // Create a new contact
        Map<String, String> contact = new HashMap<>();
        contact.put("name", name);
        contact.put("phone", phoneNumber);

        // Add the contact to the phone book
        phoneBook.add(contact);

        // Save the updated phone book to SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String json = gson.toJson(phoneBook);
        editor.putString(PHONE_BOOK_KEY, json);
        editor.apply();
    }

    // Method to load the phone book from SharedPreferences
    private List<Map<String, String>> loadPhoneBook() {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        String json = sharedPreferences.getString(PHONE_BOOK_KEY, null);
        Type type = new TypeToken<ArrayList<Map<String, String>>>() {}.getType();

        if (json != null) {
            return gson.fromJson(json, type);
        } else {
            return new ArrayList<>(); // Return an empty list if no data is found
        }
    }

    // Method to display the phone book in the TextView
    private void displayPhoneBook() {
        if (!phoneBook.isEmpty()) {
            StringBuilder displayText = new StringBuilder();
            for (Map<String, String> contact : phoneBook) {
                displayText.append("Name: ").append(contact.get("name")).append(", Phone: ").append(contact.get("phone")).append("\n");
            }
            phoneBookTextView.setText(displayText.toString());
        } else {
            phoneBookTextView.setText("No contacts found.");
        }
    }
}




