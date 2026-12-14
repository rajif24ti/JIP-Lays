package com.example.jip_lays

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.jip_lays.data.model.LaporanKerusakanModel
import com.example.jip_lays.data.repository.LaporanKerusakanRepository
import com.example.jip_lays.data.repository.StorageRepository
import com.example.jip_lays.databinding.ActivityLaporanKerusakanBinding
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class LaporanKerusakanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLaporanKerusakanBinding
    private val laporanRepository = LaporanKerusakanRepository()
    private val storageRepository = StorageRepository()

    private var photoUri: Uri? = null
    private var currentPhotoPath: String? = null
    private var existingImageUrl: String? = null
    private var existingId: Long? = null
    private var originalDate: String? = null
    private var isSaving = false

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && photoUri != null) {
            displayCapturedImage()
            Toast.makeText(this, "Foto kamera berhasil diambil", Toast.LENGTH_SHORT).show()
        } else {
            currentPhotoPath = null
            Toast.makeText(this, "Pengambilan foto kamera dibatalkan", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                photoUri = uri
                val localFile = saveUriToInternalFile(uri)
                currentPhotoPath = localFile.absolutePath
                displayCapturedImage()
                Toast.makeText(this, "Foto galeri berhasil dipilih", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal memilih foto galeri: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLaporanKerusakanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val role = getSharedPreferences("user_pref", MODE_PRIVATE)
            .getString("role", "") ?: ""
        if (role != "Penanggung Jawab Dapur") {
            Toast.makeText(this, "Akses ditolak: Fitur ini khusus Penanggung Jawab Dapur", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setSupportActionBar(binding.toolbarKerusakan)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbarKerusakan.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.actTingkatKepentingan.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line,
                arrayOf("Rendah", "Sedang", "Tinggi", "Darurat"))
        )

        restoreOrReadEditData(savedInstanceState)
        binding.btnAmbilFoto.setOnClickListener { dispatchTakePictureIntent() }
        binding.btnPilihGaleri.setOnClickListener { pickGalleryLauncher.launch("image/*") }
        binding.btnAmbilUlang.setOnClickListener { dispatchTakePictureIntent() }
        binding.btnSimpanLaporan.setOnClickListener { saveReport() }
    }

    private fun restoreOrReadEditData(savedInstanceState: Bundle?) {
        val source = savedInstanceState
        existingId = source?.getLong(KEY_ID)?.takeIf { it > 0 }
            ?: intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }
        existingImageUrl = source?.getString(KEY_IMAGE) ?: intent.getStringExtra(EXTRA_IMAGE)
        originalDate = source?.getString(KEY_DATE) ?: intent.getStringExtra(EXTRA_DATE)

        val nama = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val lokasi = intent.getStringExtra(EXTRA_LOCATION).orEmpty()
        val deskripsi = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        val priority = intent.getStringExtra(EXTRA_PRIORITY).orEmpty()

        binding.etNamaPeralatan.setText(nama)
        binding.etLokasiDivisi.setText(lokasi)
        binding.etDeskripsi.setText(deskripsi)
        if (priority.isNotBlank()) binding.actTingkatKepentingan.setText(priority, false)

        if (existingId != null) {
            binding.toolbarKerusakan.title = "Edit Laporan Kerusakan"
            binding.btnSimpanLaporan.text = "Simpan Perubahan"
            existingImageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                Glide.with(this).load(url).placeholder(R.drawable.lays).error(R.drawable.lays)
                    .into(binding.imgBukti)
            }
        } else {
            binding.toolbarKerusakan.title = "Buat Laporan Kerusakan"
        }

        if (savedInstanceState != null) {
            photoUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                savedInstanceState.getParcelable(KEY_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                savedInstanceState.getParcelable(KEY_URI)
            }
            currentPhotoPath = savedInstanceState.getString(KEY_PATH)
            displayCapturedImage()
        }
    }

    private fun accessToken(): String? =
        getSharedPreferences("user_pref", MODE_PRIVATE).getString("access_token", null)

    private fun saveReport() {
        if (isSaving) return
        val nama = binding.etNamaPeralatan.text?.toString()?.trim().orEmpty()
        val lokasi = binding.etLokasiDivisi.text?.toString()?.trim().orEmpty()
        val deskripsi = binding.etDeskripsi.text?.toString()?.trim().orEmpty()
        val priority = binding.actTingkatKepentingan.text?.toString()?.trim().orEmpty()

        if (nama.isBlank() || lokasi.isBlank() || deskripsi.isBlank() ||
            priority !in listOf("Rendah", "Sedang", "Tinggi", "Darurat")
        ) {
            Toast.makeText(this, "Mohon lengkapi nama peralatan, lokasi, deskripsi, dan prioritas.", Toast.LENGTH_LONG).show()
            return
        }
        if (existingId == null && currentPhotoPath.isNullOrBlank()) {
            Toast.makeText(this, "Mohon sertakan foto bukti kerusakan.", Toast.LENGTH_LONG).show()
            return
        }
        val token = accessToken()
        if (token.isNullOrBlank()) {
            Toast.makeText(this, "Sesi Supabase tidak ditemukan. Silakan login kembali.", Toast.LENGTH_LONG).show()
            return
        }

        val localPhoto = currentPhotoPath?.let(::File)
        if (localPhoto != null && !localPhoto.exists()) {
            Toast.makeText(this, "File foto tidak ditemukan. Ambil foto kembali.", Toast.LENGTH_LONG).show()
            return
        }

        isSaving = true
        binding.btnSimpanLaporan.isEnabled = false
        binding.btnSimpanLaporan.text = "Menyimpan..."
        binding.progressSimpanLaporan.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                var imageUrl = existingImageUrl
                if (localPhoto != null) {
                    val upload = storageRepository.uploadLaporanImage(token, localPhoto)
                    upload.onSuccess { imageUrl = it }
                        .onFailure { error ->
                            finishSaving()
                            Toast.makeText(this@LaporanKerusakanActivity,
                                "Gagal mengunggah foto: ${error.localizedMessage ?: error.message}",
                                Toast.LENGTH_LONG).show()
                            return@launch
                        }
                }

                val report = LaporanKerusakanModel(
                    id = existingId,
                    namaPeralatan = nama,
                    lokasi = lokasi,
                    deskripsi = deskripsi,
                    gambarUrl = imageUrl,
                    tanggalLaporan = originalDate ?: todayIsoDate(),
                    tingkatKerusakan = priority,
                    status = intent.getStringExtra(EXTRA_STATUS) ?: "Baru"
                )

                val result = if (existingId == null) {
                    laporanRepository.insertLaporan(token, report)
                } else {
                    laporanRepository.updateLaporan(token, existingId!!, report)
                }

                result.onSuccess {
                    if (existingImageUrl != null && imageUrl != null && existingImageUrl != imageUrl) {
                        storageRepository.deleteLaporanImage(token, existingImageUrl!!)
                    }
                    Toast.makeText(this@LaporanKerusakanActivity,
                        if (existingId == null) "Laporan berhasil disimpan ke Supabase."
                        else "Laporan berhasil diperbarui.",
                        Toast.LENGTH_LONG).show()
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_CHANGED, true))
                    finish()
                }.onFailure { error ->
                    finishSaving()
                    Toast.makeText(this@LaporanKerusakanActivity,
                        "Gagal menyimpan laporan: ${error.localizedMessage ?: error.message}",
                        Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                finishSaving()
                Toast.makeText(this@LaporanKerusakanActivity,
                    "Terjadi kesalahan: ${e.localizedMessage ?: e.message}",
                    Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun finishSaving() {
        isSaving = false
        binding.btnSimpanLaporan.isEnabled = true
        binding.btnSimpanLaporan.text = if (existingId == null) "Simpan Laporan" else "Simpan Perubahan"
        binding.progressSimpanLaporan.visibility = View.GONE
    }

    private fun displayCapturedImage() {
        val path = currentPhotoPath
        if (!path.isNullOrEmpty() && File(path).exists()) {
            binding.imgBukti.setImageURI(Uri.fromFile(File(path)))
        } else if (existingImageUrl.isNullOrBlank()) {
            photoUri?.let { binding.imgBukti.setImageURI(it) }
        }
    }

    private fun dispatchTakePictureIntent() {
        try {
            val photoFile = createImageFile()
            currentPhotoPath = photoFile.absolutePath
            photoUri = FileProvider.getUriForFile(
                this, "${applicationContext.packageName}.fileprovider", photoFile
            )
            photoUri?.let { takePictureLauncher.launch(it) }
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuka kamera: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return File.createTempFile("LAPORAN_${timeStamp}_", ".jpg", filesDir)
    }

    private fun saveUriToInternalFile(uri: Uri): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val destination = File(filesDir, "LAPORAN_${timeStamp}_gallery.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Tidak dapat membaca gambar yang dipilih")
        return destination
    }

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("Asia/Jakarta") }
            .format(Date())

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        photoUri?.let { outState.putParcelable(KEY_URI, it) }
        currentPhotoPath?.let { outState.putString(KEY_PATH, it) }
        existingId?.let { outState.putLong(KEY_ID, it) }
        existingImageUrl?.let { outState.putString(KEY_IMAGE, it) }
        originalDate?.let { outState.putString(KEY_DATE, it) }
    }

    companion object {
        const val EXTRA_ID = "laporan_id"
        const val EXTRA_NAME = "laporan_nama"
        const val EXTRA_LOCATION = "laporan_lokasi"
        const val EXTRA_DESCRIPTION = "laporan_deskripsi"
        const val EXTRA_PRIORITY = "laporan_prioritas"
        const val EXTRA_STATUS = "laporan_status"
        const val EXTRA_IMAGE = "laporan_gambar_url"
        const val EXTRA_DATE = "laporan_tanggal"
        const val EXTRA_CHANGED = "laporan_changed"

        private const val KEY_URI = "photoUri"
        private const val KEY_PATH = "currentPhotoPath"
        private const val KEY_ID = "existingId"
        private const val KEY_IMAGE = "existingImageUrl"
        private const val KEY_DATE = "originalDate"
    }
}
