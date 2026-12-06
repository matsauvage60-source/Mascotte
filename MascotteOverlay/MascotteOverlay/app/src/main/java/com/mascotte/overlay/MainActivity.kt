package com.mascotte.overlay

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.io.File

class MainActivity : Activity() {
    private val PICK = 42

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        val prefs = getSharedPreferences("p", MODE_PRIVATE)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }

        fun btn(t: String, a: () -> Unit) = Button(this).apply { text = t; setOnClickListener { a() }; root.addView(this) }

        btn("1. Autoriser l'affichage par-dessus les apps") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btn("2. Choisir une image / GIF / WebP animé") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
            }, PICK)
        }
        root.addView(TextView(this).apply { text = "Taille du perso" })
        root.addView(SeekBar(this).apply {
            max = 100; progress = prefs.getInt("size", 40)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { prefs.edit().putInt("size", p).apply() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
        btn("3. Afficher le perso") {
            if (!Settings.canDrawOverlays(this)) toast("Autorise d'abord l'étape 1")
            else if (!File(filesDir, "perso").exists()) toast("Choisis d'abord une image")
            else startForegroundService(Intent(this, OverlayService::class.java))
        }
        btn("Masquer le perso") {
            startService(Intent(this, OverlayService::class.java).setAction("STOP"))
        }
        setContentView(root)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data ?: return
        if (req == PICK && res == RESULT_OK) {
            contentResolver.openInputStream(uri)?.use { i -> File(filesDir, "perso").outputStream().use { i.copyTo(it) } }
            toast("Image enregistrée")
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
