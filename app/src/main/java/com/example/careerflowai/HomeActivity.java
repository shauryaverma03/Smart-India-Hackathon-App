package com.example.careerflowai;

import android.content.Intent;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class HomeActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();

        Button startBuildingBtn = findViewById(R.id.startBuildingBtn);
        startBuildingBtn.setOnClickListener(v -> {
            // Redirect to ChatbotActivity
            startActivity(new Intent(HomeActivity.this, ChatbotActivity.class));
        });

        // Make email clickable
        TextView emailView = findViewById(R.id.email);
        emailView.setPaintFlags(emailView.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        emailView.setOnClickListener(v ->
                openUrl("mailto:shauryaverma036@gmail.com")
        );

        // Social icons
        findViewById(R.id.linkedin).setOnClickListener(v ->
                openUrl("https://www.linkedin.com/in/shauryaverma03")
        );
        findViewById(R.id.twitter).setOnClickListener(v ->
                openUrl("https://twitter.com/")
        );
        findViewById(R.id.instagram).setOnClickListener(v ->
                openUrl("https://instagram.com/")
        );
        findViewById(R.id.telegram).setOnClickListener(v ->
                openUrl("https://t.me/")
        );
        findViewById(R.id.github).setOnClickListener(v ->
                openUrl("https://github.com/shauryaverma03")
        );

        // Menu icon click shows profile bottom sheet
        ImageView menuIcon = findViewById(R.id.menu);
        menuIcon.setOnClickListener(v -> showProfileSheet());
    }

    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        startActivity(intent);
    }

    private void showProfileSheet() {
        BottomSheetDialog sheetDialog = new BottomSheetDialog(this, R.style.CustomBottomSheetDialog);
        sheetDialog.setContentView(R.layout.profile_dialog);

        // Get authenticated user
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String name = (user != null && user.getDisplayName() != null) ? user.getDisplayName() : "User";
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : "No email";

        TextView nameView = sheetDialog.findViewById(R.id.profileName);
        TextView emailView = sheetDialog.findViewById(R.id.profileEmail);
        Button logoutBtn = sheetDialog.findViewById(R.id.logoutBtn);

        nameView.setText(name);
        emailView.setText(email);

        logoutBtn.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            sheetDialog.dismiss();
            Intent intent = new Intent(HomeActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        sheetDialog.show();
    }
}