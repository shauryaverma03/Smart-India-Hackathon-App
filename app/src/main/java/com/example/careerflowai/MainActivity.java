package com.example.careerflowai;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.os.Handler;
import android.widget.Button;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.auth.*;

import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    // List of animated punchlines
    private final List<String> punchlines = Arrays.asList(
            "Let's chit-chat",
            "Let's discover",
            "Let's create",
            "Let's explore",
            "Let's learn",
            "Let's grow",
            "Let's connect"
    );

    // Background color gradients
    private final int[][] bgColors = new int[][] {
            {0xFF39213E, 0xFF39213E}, // purple
            {0xFF1A2C1B, 0xFF1A2C1B}, // green
            {0xFF263238, 0xFF263238}, // dark blue-grey
            {0xFF4A148C, 0xFF6A1B9A}, // deep purple gradient
            {0xFF0D47A1, 0xFF1976D2}, // blue gradient
            {0xFF00695C, 0xFF26A69A}, // teal gradient
            {0xFF212121, 0xFF424242}  // grey gradient
    };

    private int punchIndex = 0, colorIndex = 0;
    private Handler handler;
    private TextView punchlineView;
    private LinearLayout googleBtn;
    private Button signupBtn, loginBtn;
    private View rootLayout;

    // Animation variables
    private int typingIndex = 0, erasingIndex = 0;
    private String currentPunchline = "";
    private Runnable typeRunnable, eraseRunnable, nextPunchlineRunnable;

    // Google Sign-In variables
    private GoogleSignInClient mGoogleSignInClient;
    private FirebaseAuth mAuth;
    private static final int RC_SIGN_IN = 9001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        punchlineView = findViewById(R.id.titleText);
        rootLayout = findViewById(R.id.rootLayout);
        googleBtn = findViewById(R.id.googleBtn);
        signupBtn = findViewById(R.id.signupBtn);
        loginBtn = findViewById(R.id.loginBtn);

        handler = new Handler();

        // Google Sign-In setup
        mAuth = FirebaseAuth.getInstance();
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id)) // Make sure this is in strings.xml
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        // Button listeners
        googleBtn.setOnClickListener(v -> signInWithGoogle());
        signupBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, SignupActivity.class)));
        loginBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, LoginActivity.class)));

        // Start punchline animation
        startPunchlineTypeEraseAnimation();
    }

    private void signInWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            try {
                GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
                firebaseAuthWithGoogle(account);
            } catch (ApiException e) {
                Toast.makeText(this, "Google sign-in failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(GoogleSignInAccount acct) {
        AuthCredential credential = GoogleAuthProvider.getCredential(acct.getIdToken(), null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Sign-in successful!", Toast.LENGTH_SHORT).show();
                        // Proceed to next activity or home screen
                        startActivity(new Intent(this, HomeActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this, "Sign-in failed!", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void startPunchlineTypeEraseAnimation() {
        showNextPunchline();
    }

    private void showNextPunchline() {
        currentPunchline = punchlines.get(punchIndex);
        typingIndex = 0;
        punchlineView.setText("");

        // Animate background color
        int[] colors = bgColors[colorIndex];
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                colors
        );
        gd.setCornerRadius(0f);
        rootLayout.setBackground(gd);

        // Start typing animation
        typeRunnable = new Runnable() {
            @Override
            public void run() {
                if (typingIndex <= currentPunchline.length()) {
                    punchlineView.setText(currentPunchline.substring(0, typingIndex));
                    typingIndex++;
                    handler.postDelayed(this, 55);
                } else {
                    handler.postDelayed(() -> startErasingAnimation(), 1200);
                }
            }
        };
        handler.post(typeRunnable);
    }

    private void startErasingAnimation() {
        erasingIndex = currentPunchline.length();
        eraseRunnable = new Runnable() {
            @Override
            public void run() {
                if (erasingIndex >= 0) {
                    punchlineView.setText(currentPunchline.substring(0, erasingIndex));
                    erasingIndex--;
                    handler.postDelayed(this, 35);
                } else {
                    nextPunchlineRunnable = () -> {
                        punchIndex = (punchIndex + 1) % punchlines.size();
                        colorIndex = (colorIndex + 1) % bgColors.length;
                        showNextPunchline();
                    };
                    handler.postDelayed(nextPunchlineRunnable, 300);
                }
            }
        };
        handler.post(eraseRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(typeRunnable);
        handler.removeCallbacks(eraseRunnable);
        handler.removeCallbacks(nextPunchlineRunnable);
    }
}