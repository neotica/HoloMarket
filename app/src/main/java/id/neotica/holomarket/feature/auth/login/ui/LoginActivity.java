package id.neotica.holomarket.feature.auth.login.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import id.neotica.holomarket.R;
import id.neotica.holomarket.feature.auth.common.ui.PasswordEyeToggle;
import id.neotica.holomarket.feature.auth.forgotpassword.ui.ForgotPasswordActivity;
import id.neotica.holomarket.feature.auth.login.contract.LoginView;
import id.neotica.holomarket.feature.auth.login.presenter.LoginPresenter;
import id.neotica.holomarket.feature.auth.register.ui.RegisterActivity;
import id.neotica.holomarket.feature.downloads.service.DownloadService;
import id.neotica.holomarket.feature.downloads.ui.DownloadsActivity;
import id.neotica.holomarket.feature.home.ui.MainActivity;
import id.neotica.holomarket.utils.CrashCatcher;
import id.neotica.holomarket.utils.TopBarHelper;

public class LoginActivity extends Activity implements LoginView {

    public static final String EXTRA_NEXT_MY_APPS = "next_my_apps";
    public static final String EXTRA_NEXT_OPEN_PACKAGE = "next_open_package";

    private EditText etUsername, etPassword;
    private LoginPresenter presenter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashCatcher.init(this.getApplicationContext());
        setContentView(R.layout.activity_login);
        CrashCatcher.showCrashLogIfAny(this);

        TopBarHelper.setup(this, getString(R.string.auth_login_title), false);

        presenter = new LoginPresenter(this);
        presenter.attach(this);

        etUsername = (EditText) findViewById(R.id.et_username);
        etPassword = (EditText) findViewById(R.id.et_password);
        Button btnLogin = (Button) findViewById(R.id.btn_login);

        PasswordEyeToggle.attach(etPassword, R.drawable.ic_eye_open, R.drawable.ic_eye_closed);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presenter.login(etUsername.getText().toString().trim(), etPassword.getText().toString().trim());
            }
        });

        Button btnRegister = (Button) findViewById(R.id.btn_register);
        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });

        TextView tvForgotPassword = (TextView) findViewById(R.id.tv_forgot_password);
        tvForgotPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
            }
        });

        findViewById(R.id.layout_root).setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                return false;
            }
        });
    }

    @Override
    public void showUsernameError() {
        etUsername.setError(getString(R.string.common_error_enter_username));
    }

    @Override
    public void showPasswordError() {
        etPassword.setError(getString(R.string.common_error_enter_password));
    }

    @Override
    public void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void navigateToMain() {
        if (getIntent().getBooleanExtra(EXTRA_NEXT_MY_APPS, false)) {
            Intent intent = new Intent(LoginActivity.this, DownloadsActivity.class);
            String openPackage = getIntent().getStringExtra(EXTRA_NEXT_OPEN_PACKAGE);
            if (!TextUtils.isEmpty(openPackage)) {
                intent.putExtra(DownloadService.EXTRA_OPEN_PACKAGE, openPackage);
            }
            startActivity(intent);
            finish();
            return;
        }
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (presenter != null) {
            presenter.detach();
        }
        super.onDestroy();
    }
}