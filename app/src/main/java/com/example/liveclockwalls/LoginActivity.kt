package com.example.liveclockwalls

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class LoginActivity : Activity() {
    private val RC = 7001
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        Theme.setup(this)
        super.onCreate(savedInstanceState)
        build()
    }

    private fun btn(text: String, bg: Int, fg: Int, onClick: () -> Unit) = TextView(this).apply {
        this.text = text; textSize = 16f; setTextColor(fg); gravity = Gravity.CENTER
        setPadding(dp(20), dp(14), dp(20), dp(14))
        background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(26).toFloat() }
        setOnClickListener { onClick() }
    }

    private fun build() {
        val P = Theme.get(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(8), dp(16), dp(24)); setBackgroundColor(P.bg)
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "\u2039"; textSize = 36f; setTextColor(P.text); setPadding(dp(8), 0, dp(12), dp(4))
            setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply {
            text = "Login"; textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(View(this), LinearLayout.LayoutParams(dp(44), dp(1)))
        root.addView(top)

        fun info(t: String) = TextView(this).apply {
            text = t; textSize = 14f; setTextColor(P.sub); setPadding(dp(8), dp(14), dp(8), dp(10))
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(6), 0, dp(6)) }
        val user = Cloud.user(this)
        when {
            !Cloud.available(this) -> {
                root.addView(info("Google login is not set up in this build yet. Add google-services.json to the project " +
                    "(steps are in SETUP_LOGIN.md in the repository) and build again."))
            }
            user == null -> {
                root.addView(info("Sign in with your Google account to save your lock screen customisations, favourites and " +
                    "app theme, and get them back on any phone."))
                root.addView(btn("Login with Google Account", P.sel, P.selText) { signIn() }, lp)
            }
            else -> {
                val photo = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    Avatar.cached(this@LoginActivity)?.let { setImageBitmap(it) }
                }
                root.addView(photo, LinearLayout.LayoutParams(dp(104), dp(104)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(18) })
                Avatar.refresh(this, user) { photo.setImageBitmap(it) }
                if (!user.displayName.isNullOrEmpty()) root.addView(TextView(this).apply {
                    text = user.displayName; textSize = 20f; setTextColor(P.text); gravity = Gravity.CENTER
                    setPadding(0, dp(12), 0, 0)
                })
                root.addView(TextView(this).apply {
                    text = user.email ?: "Google account"; textSize = 14f; setTextColor(P.sub); gravity = Gravity.CENTER
                    setPadding(0, dp(2), 0, dp(10))
                })
                root.addView(info("Your changes are saved to this account automatically."))
                root.addView(btn("Sync now", P.apply, 0xFFFFFFFF.toInt()) {
                    Cloud.upload(this) { ok -> toast(if (ok) "Saved to your account" else "Could not save, check internet") }
                }, lp)
                root.addView(btn("Restore from account", P.chip, P.chipText) { askRestore(false) }, lp)
                root.addView(btn("Sign out", P.chip, P.chipText) {
                    try { FirebaseAuth.getInstance().signOut() } catch (e: Throwable) { }
                    Avatar.clear(this)
                    recreate()
                }, lp)
            }
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(P.bg); addView(root) })
        Theme.bars(this)
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    private fun signIn() {
        val id = resources.getIdentifier("default_web_client_id", "string", packageName)
        if (id == 0) { toast("Login is not set up (missing google-services.json)"); return }
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(id)).requestEmail().build()
        startActivityForResult(GoogleSignIn.getClient(this, gso).signInIntent, RC)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != RC) return
        try {
            val acct = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException::class.java)
            val cred = GoogleAuthProvider.getCredential(acct.idToken, null)
            FirebaseAuth.getInstance().signInWithCredential(cred).addOnCompleteListener { t ->
                if (t.isSuccessful) askRestore(true) else toast("Login failed, please try again")
            }
        } catch (e: ApiException) {
            toast("Google sign-in failed (code " + e.statusCode + ")")
        }
    }

    /** After login: if the account already has saved customisations, offer to restore them. */
    private fun askRestore(afterLogin: Boolean) {
        Cloud.download(this) { json ->
            if (json == null) {
                if (afterLogin) { Cloud.upload(this, null); recreate() }     // first login: save this phone's setup
                else toast("Nothing saved in this account yet")
                return@download
            }
            AlertDialog.Builder(this)
                .setTitle("Restore your customisations?")
                .setMessage("Your account has saved lock screen settings. Restore them on this phone?")
                .setPositiveButton("Restore") { _, _ ->
                    try { Cloud.restore(this, json); toast("Restored"); recreate() } catch (e: Exception) { toast("Could not restore") }
                }
                .setNegativeButton(if (afterLogin) "Keep this phone's" else "Cancel") { _, _ ->
                    if (afterLogin) { Cloud.upload(this, null); recreate() }
                }
                .show()
        }
    }
}
