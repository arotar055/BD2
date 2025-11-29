package com.example.ratedialog

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.RatingBar
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class RateDialogActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "rate_prefs"
        private const val KEY_LAUNCH_COUNT = "launch_count"
        private const val KEY_DIALOG_SHOWN = "dialog_shown"
        private const val KEY_RATED = "rated"
        private const val SHOW_AFTER_LAUNCHES = 10
    }

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(View(this))

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        incrementLaunchCountAndMaybeShow()
    }

    private fun incrementLaunchCountAndMaybeShow() {
        val launches = prefs.getInt(KEY_LAUNCH_COUNT, 0) + 1
        prefs.edit().putInt(KEY_LAUNCH_COUNT, launches).apply()

        val dialogShown = prefs.getBoolean(KEY_DIALOG_SHOWN, false)
        val rated = prefs.getBoolean(KEY_RATED, false)

        if (!dialogShown && !rated && launches >= SHOW_AFTER_LAUNCHES) {
            showRatePrompt()
        }
    }

    private fun showRatePrompt() {
        val inflater = LayoutInflater.from(this)
        val view = inflater.inflate(R.layout.dialog_rate_prompt, null)
        val ratingBar = view.findViewById<RatingBar>(R.id.dialog_rating_bar)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Tell us what you think")
            .setView(view)
            .setCancelable(false)
            .setPositiveButton("Submit") { d, _ ->
                val stars = ratingBar.rating.toInt()
                prefs.edit().putBoolean(KEY_DIALOG_SHOWN, true).apply()
                onRatingSubmitted(stars)
                d.dismiss()
            }
            .setNegativeButton("Later") { d, _ ->

                d.dismiss()
            }
            .create()

        dialog.show()
    }

    private fun onRatingSubmitted(stars: Int) {

        if (stars in 1..3) {
            showFeedbackDialog()
        } else if (stars >= 4) {
            // 4-5 — запропонувати перейти в Play Market
            showPlayMarketDialog()
        }
    }

    private fun showFeedbackDialog() {
        val inflater = LayoutInflater.from(this)
        val view = inflater.inflate(R.layout.dialog_feedback, null)
        val feedbackEdit = view.findViewById<EditText>(R.id.dialog_feedback_edit)

        AlertDialog.Builder(this)
            .setTitle("Ми цінуємо ваш фідбек")
            .setMessage("Розкажіть, що можна покращити — це допоможе нам стати кращими.")
            .setView(view)
            .setPositiveButton("Надіслати") { dialog, _ ->
                val text = feedbackEdit.text.toString().trim()
                sendFeedbackByEmail(text)

                prefs.edit().putBoolean(KEY_RATED, true).apply()
                dialog.dismiss()
            }
            .setNegativeButton("Скасувати") { d, _ -> d.dismiss() }
            .show()
    }

    private fun sendFeedbackByEmail(feedback: String) {
        if (feedback.isEmpty()) return

        val supportEmail = "support@example.com" // замініть на реальну пошту
        val subject = "App feedback"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(supportEmail))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, feedback)
        }

        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        }
    }

    private fun showPlayMarketDialog() {
        AlertDialog.Builder(this)
            .setTitle("Дякуємо!")
            .setMessage("Якщо вам подобається наш додаток, будь ласка, залиште відгук у Google Play.")
            .setPositiveButton("Зайти в Play Market") { dialog, _ ->
                openPlayStoreForRating()
                prefs.edit().putBoolean(KEY_RATED, true).apply()
                dialog.dismiss()
            }
            .setNegativeButton("Ні, дякую") { d, _ -> d.dismiss() }
            .show()
    }

    private fun openPlayStoreForRating() {
        val packageName = applicationContext.packageName
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
        } catch (e: ActivityNotFoundException) {

            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
    }
}
