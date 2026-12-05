package com.aether.launcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.aether.launcher.system.Inbox

/** Passes a link or shared text with an Aether code to the home screen, then gets out of the way. */
class ImportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = Inbox.from(intent)
        if (!text.isNullOrBlank()) {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra(Inbox.EXTRA, text.take(2000))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
        finish()
    }
}
