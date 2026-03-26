//ESTUDIANTE, panel de estudiante, generar QR
package com.example.controlacademico

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder

class QRCodeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qr_code)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val ivQRCode = findViewById<ImageView>(R.id.ivQRCodeLarge)
        val tvName = findViewById<TextView>(R.id.tvStudentName)
        val tvId = findViewById<TextView>(R.id.tvStudentId)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val btnDone = findViewById<Button>(R.id.btnDone)

        btnBack.setOnClickListener { finish() }
        btnDone.setOnClickListener { finish() }

        val user = auth.currentUser
        if (user != null) {
            tvId.text = "ID: ${user.uid}"
            
            // Generar QR
            try {
                val barcodeEncoder = BarcodeEncoder()
                val bitmap: Bitmap = barcodeEncoder.encodeBitmap(user.uid, BarcodeFormat.QR_CODE, 1000, 1000)
                ivQRCode.setImageBitmap(bitmap)
            } catch (e: Exception) {
                Toast.makeText(this, "Error al generar QR", Toast.LENGTH_SHORT).show()
            }

            // Obtener nombre desde Firestore
            db.collection("users").document(user.uid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        tvName.text = document.getString("name") ?: "Estudiante"
                    }
                }
        }
    }
}
