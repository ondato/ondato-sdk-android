package com.kyc.ondato.sample

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ondato.sdk.Ondato
import com.ondato.sdk.OndatoConfig
import com.ondato.sdk.enums.Language
import com.ondato.sdk.enums.OndatoError
import com.ondato.sdk.error.OndatoFailure

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initSdk()
        findViewById<View>(R.id.start_button)?.setOnClickListener { startIdentification() }
    }

    private fun initSdk() {
        val config = OndatoConfig.Builder()
            .setIdentityVerificationId("<Your identification id here>")
            .setMode(OndatoConfig.Mode.TEST)
            .setLanguage(Language.English)
            .build()

        Ondato.init(config)
    }

    private fun startIdentification() {
        Ondato.startIdentification(applicationContext, object : Ondato.DetailedResultListener {
            override fun onSuccess(identificationId: String?) {
                findViewById<TextView>(R.id.result_text_view)?.text = "Success"
            }

            override fun onFailure(identificationId: String?, failure: OndatoFailure) {
                findViewById<TextView>(R.id.result_text_view)?.text = "Failed"
            }
        })
    }
}
