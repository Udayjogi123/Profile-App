package com.example.profileapp;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;
import com.google.firebase.storage.*;

public class ProfileActivity extends AppCompatActivity {

    EditText name, phone, bio;
    ImageView profileImage;
    Button saveBtn, changeImageBtn;
    FirebaseUser user;
    DatabaseReference ref;
    StorageReference storageRef;
    Uri imageUri;

    private static final int IMAGE_PICK_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        name = findViewById(R.id.name);
        phone = findViewById(R.id.phone);
        bio = findViewById(R.id.bio);
        profileImage = findViewById(R.id.profileImage);
        changeImageBtn = findViewById(R.id.changeImageBtn);
        saveBtn = findViewById(R.id.saveBtn);

        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ref = FirebaseDatabase.getInstance().getReference("users").child(user.getUid());
        storageRef = FirebaseStorage.getInstance().getReference("profile_images").child(user.getUid() + ".jpg");

        loadProfile();

        changeImageBtn.setOnClickListener(v -> selectImage());
        saveBtn.setOnClickListener(v -> saveProfile());
    }

    void loadProfile() {
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    name.setText(snapshot.child("name").getValue(String.class));
                    phone.setText(snapshot.child("phone").getValue(String.class));
                    bio.setText(snapshot.child("bio").getValue(String.class));

                    String imageUrl = snapshot.child("image").getValue(String.class);
                    if (imageUrl != null && !isFinishing()) {
                        Glide.with(ProfileActivity.this)
                                .load(imageUrl)
                                .placeholder(R.drawable.ic_placeholder) // make sure you have a placeholder image
                                .into(profileImage);
                    }
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(ProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
            }
        });
    }

    void selectImage() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, IMAGE_PICK_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_PICK_CODE && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            profileImage.setImageURI(imageUri);
        }
    }

    void saveProfile() {
        String nameText = name.getText().toString().trim();
        String phoneText = phone.getText().toString().trim();
        String bioText = bio.getText().toString().trim();

        if (nameText.isEmpty() || phoneText.isEmpty() || bioText.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Saving...");
        pd.setCancelable(false);
        pd.show();

        if (imageUri != null) {
            storageRef.putFile(imageUri)
                    .addOnSuccessListener(task -> storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        saveData(nameText, phoneText, bioText, uri.toString());
                        pd.dismiss();
                    }))
                    .addOnFailureListener(e -> {
                        pd.dismiss();
                        Toast.makeText(this, "Image upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            saveData(nameText, phoneText, bioText, null);
            pd.dismiss();
        }
    }

    void saveData(String nameText, String phoneText, String bioText, String imageUrl) {
        ref.child("name").setValue(nameText);
        ref.child("phone").setValue(phoneText);
        ref.child("bio").setValue(bioText);
        if (imageUrl != null) ref.child("image").setValue(imageUrl);

        Toast.makeText(this, "Profile Saved", Toast.LENGTH_SHORT).show();
    }
}
