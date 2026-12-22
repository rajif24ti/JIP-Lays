package com.example.jip_lays.fragment

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.bumptech.glide.Glide
import com.example.jip_lays.KerusakanModel
import com.example.jip_lays.LaporanKerusakanActivity
import com.example.jip_lays.KerusakanRepository
import com.example.jip_lays.R
import com.example.jip_lays.data.model.LaporanKerusakanModel
import com.example.jip_lays.data.repository.LaporanKerusakanRemoteRepository
import com.example.jip_lays.databinding.FragmentLaporanBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LaporanFragment : Fragment() {

    private var _binding: FragmentLaporanBinding? = null
    private val binding get() = _binding!!

    private var searchQuery = ""
    private var selectedPrioritas = "Semua Prioritas"

    private val createPdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            exportPdfToUri(uri)
        } else {
            Toast.makeText(requireContext(), "Ekspor PDF dibatalkan", Toast.LENGTH_SHORT).show()
        }
    }

    private val formKerusakanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            tampilkanDaftarKerusakan()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLaporanBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val tanggal = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
        binding.tvTanggalLaporan.text = tanggal

        muatRingkasanLaporan()

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val role = sharedPref.getString("role", "Penanggung Jawab Dapur") ?: "Penanggung Jawab Dapur"

        // Tombol Buat Laporan
        binding.btnBuatLaporan.setOnClickListener {
            if (role == "Penanggung Jawab Dapur") {
                val intent = Intent(requireContext(), LaporanKerusakanActivity::class.java)
                formKerusakanLauncher.launch(intent)
            } else {
                Toast.makeText(
                    requireContext(),
                    "Fitur ini khusus untuk Penanggung Jawab Dapur",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Tombol Export PDF
        binding.btnExportPdf.setOnClickListener {
            if (role == "Penanggung Jawab Dapur") {
                val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                createPdfLauncher.launch("Laporan_Kerusakan_$dateStr.pdf")
            } else {
                Toast.makeText(
                    requireContext(),
                    "Fitur ekspor PDF khusus untuk Penanggung Jawab Dapur",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Setup ChipGroup filter listener (MODUL 10 Requirement)
        binding.chipGroupPrioritas.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) {
                selectedPrioritas = "Semua Prioritas"
            } else {
                val chipId = checkedIds.first()
                selectedPrioritas = when (chipId) {
                    R.id.chipRendah -> "Rendah"
                    R.id.chipSedang -> "Sedang"
                    R.id.chipTinggi -> "Tinggi"
                    R.id.chipDarurat -> "Darurat"
                    else -> "Semua Prioritas"
                }
            }
            tampilkanDaftarKerusakan()
        }

        // Search listener
        binding.etSearchLaporan.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s.toString().trim().lowercase()
                tampilkanDaftarKerusakan()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        tampilkanDaftarKerusakan()
    }

    private fun muatRingkasanLaporan() {
        val currentBinding = _binding ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val token = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                .getString("access_token", null)

            com.example.jip_lays.data.repository.LaporanKerusakanRemoteRepository()
                .getLaporanKerusakan(token).onSuccess { list ->
                    if (_binding == null) return@launch
                    val totalLaporan = list.size
                    val tinggiDarurat = list.count { it.tingkatKepentingan.equals("Tinggi", ignoreCase = true) || it.tingkatKepentingan.equals("Darurat", ignoreCase = true) }
                    val sedangRendah = list.count { it.tingkatKepentingan.equals("Sedang", ignoreCase = true) || it.tingkatKepentingan.equals("Rendah", ignoreCase = true) }

                    currentBinding.tvLaporanPorsi.text = "$totalLaporan Laporan"
                    currentBinding.tvLaporanKaryawan.text = tinggiDarurat.toString()
                    currentBinding.tvLaporanSekolah.text = sedangRendah.toString()
                }.onFailure {
                    if (_binding == null) return@launch
                    currentBinding.tvLaporanPorsi.text = "0 Laporan"
                    currentBinding.tvLaporanKaryawan.text = "0"
                    currentBinding.tvLaporanSekolah.text = "0"
                }
        }
    }

    override fun onResume() {
        super.onResume()
        muatRingkasanLaporan()
        tampilkanDaftarKerusakan()
    }

    private fun tampilkanDaftarKerusakan() {
        val currentBinding = _binding ?: return
        currentBinding.containerKerusakan.removeAllViews()

        val token = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)

        var remoteReportsList = emptyList<LaporanKerusakanModel>()

        viewLifecycleOwner.lifecycleScope.launch {
            com.example.jip_lays.data.repository.LaporanKerusakanRemoteRepository()
                .getLaporanKerusakan(token).onSuccess { remoteList ->
                    remoteReportsList = remoteList
                    KerusakanRepository.daftarKerusakan.clear()
                    remoteList.forEach { remote ->
                        KerusakanRepository.daftarKerusakan.add(
                            KerusakanModel(
                                id = remote.id?.toString() ?: System.currentTimeMillis().toString(),
                                namaPeralatan = remote.namaPeralatan,
                                lokasiDivisi = remote.lokasiDivisi,
                                deskripsi = remote.deskripsi,
                                tingkatKepentingan = remote.tingkatKepentingan,
                                photoPath = remote.photoPath,
                                tanggal = remote.tanggal ?: "Hari ini"
                            )
                        )
                    }
                }

            if (_binding == null) return@launch
            currentBinding.containerKerusakan.removeAllViews()

            val filteredList = KerusakanRepository.daftarKerusakan.filter { item ->
                val matchesSearch = searchQuery.isEmpty() ||
                        item.namaPeralatan.lowercase().contains(searchQuery) ||
                        item.lokasiDivisi.lowercase().contains(searchQuery) ||
                        item.deskripsi.lowercase().contains(searchQuery)
                val matchesPrioritas = selectedPrioritas == "Semua Prioritas" ||
                        item.tingkatKepentingan.equals(selectedPrioritas, ignoreCase = true)
                matchesSearch && matchesPrioritas
            }

            if (filteredList.isEmpty()) {
                val tvEmpty = TextView(requireContext()).apply {
                    text = "Belum ada laporan kerusakan pada Supabase."
                    textSize = 13f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.text_body))
                    setPadding(0, 16, 0, 16)
                }
                currentBinding.containerKerusakan.addView(tvEmpty)
                return@launch
            }

        filteredList.forEach { item ->
            val card = MaterialCardView(requireContext()).apply {
                radius = 14f * resources.displayMetrics.density
                cardElevation = 2f * resources.displayMetrics.density
                setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.white))
                strokeWidth = 1
                strokeColor = Color.parseColor("#DFE6EF")
            }

            val layout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 16, 16, 16)
            }

            val tvNama = TextView(requireContext()).apply {
                text = item.namaPeralatan
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_navy))
                setTypeface(null, Typeface.BOLD)
            }

            val tvDivisi = TextView(requireContext()).apply {
                text = "Lokasi: ${item.lokasiDivisi} | ${item.tanggal}"
                textSize = 12f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_body))
                setPadding(0, 4, 0, 0)
            }

            val tvDeskripsi = TextView(requireContext()).apply {
                text = item.deskripsi
                textSize = 13f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_body))
                setPadding(0, 8, 0, 0)
            }

            val tvPrioritas = TextView(requireContext()).apply {
                text = "Prioritas: ${item.tingkatKepentingan}"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setPadding(20, 10, 20, 10)
                when (item.tingkatKepentingan.lowercase()) {
                    "darurat" -> {
                        setBackgroundColor(Color.parseColor("#FFDADA"))
                        setTextColor(Color.parseColor("#C00000"))
                    }
                    "tinggi" -> {
                        setBackgroundColor(Color.parseColor("#FFF0CC"))
                        setTextColor(Color.parseColor("#956000"))
                    }
                    "sedang" -> {
                        setBackgroundColor(Color.parseColor("#E8EEF6"))
                        setTextColor(Color.parseColor("#2B5C92"))
                    }
                    else -> {
                        setBackgroundColor(Color.parseColor("#E7EAF0"))
                        setTextColor(Color.parseColor("#505B6B"))
                    }
                }
            }

            layout.addView(tvNama)
            layout.addView(tvDivisi)
            layout.addView(tvDeskripsi)

            val prioritasParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
            }
            layout.addView(tvPrioritas, prioritasParams)

            // MODUL 10 Requirement: Glide Image Loading for evidence photos
            if (!item.photoPath.isNullOrEmpty()) {
                val imgFile = File(item.photoPath)
                if (imgFile.exists()) {
                    val imgPreview = ImageView(requireContext()).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                    Glide.with(this@LaporanFragment)
                        .load(imgFile)
                        .into(imgPreview)

                    val imgParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (140 * resources.displayMetrics.density).toInt()
                    ).apply {
                        topMargin = 12
                    }
                    layout.addView(imgPreview, imgParams)
                }
            }

            val role = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                .getString("role", "") ?: ""

            if (role == "Penanggung Jawab Dapur") {
                val actions = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.END
                }
                val remoteMatch = remoteReportsList.firstOrNull {
                    it.id?.toString() == item.id
                } ?: remoteReportsList.firstOrNull { it.namaPeralatan == item.namaPeralatan }
                actions.addView(MaterialButton(requireContext()).apply {
                    text = "Edit"
                    textSize = 11f
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue))
                    setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener { showEditLaporanDialog(remoteMatch) }
                })
                actions.addView(MaterialButton(requireContext()).apply {
                    text = "Hapus"
                    textSize = 11f
                    setTextColor(Color.parseColor("#DC4545"))
                    setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener { confirmDeleteLaporan(remoteMatch) }
                })
                layout.addView(actions)
            }

            card.addView(layout)

            val cardParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
            currentBinding.containerKerusakan.addView(card, cardParams)
        }
        }
    }

    private fun showEditLaporanDialog(item: LaporanKerusakanModel?) {
        val id = item?.id ?: return
        val context = requireContext()
        val formLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }
        val etNama = EditText(context).apply {
            hint = "Nama Peralatan"
            setText(item.namaPeralatan)
        }
        val etLokasi = EditText(context).apply {
            hint = "Lokasi Divisi"
            setText(item.lokasiDivisi)
        }
        val etDeskripsi = EditText(context).apply {
            hint = "Deskripsi Kerusakan"
            setText(item.deskripsi)
        }
        val etPrioritas = EditText(context).apply {
            hint = "Tingkat Prioritas (Rendah / Sedang / Tinggi / Darurat)"
            setText(item.tingkatKepentingan)
        }
        formLayout.addView(etNama)
        formLayout.addView(etLokasi)
        formLayout.addView(etDeskripsi)
        formLayout.addView(etPrioritas)

        MaterialAlertDialogBuilder(context)
            .setTitle("Edit Laporan Kerusakan")
            .setView(formLayout)
            .setPositiveButton("Simpan Perubahan") { dialog, _ ->
                val nama = etNama.text.toString().trim()
                val lokasi = etLokasi.text.toString().trim()
                val deskripsi = etDeskripsi.text.toString().trim()
                val prioritas = etPrioritas.text.toString().trim()
                if (nama.isNotBlank() && deskripsi.isNotBlank()) {
                    dialog.dismiss()
                    val token = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                        .getString("access_token", null)
                    lifecycleScope.launch {
                        val updated = LaporanKerusakanModel(
                            id = id,
                            namaPeralatan = nama,
                            lokasiDivisi = lokasi,
                            deskripsi = deskripsi,
                            tingkatKepentingan = prioritas,
                            photoPath = item.photoPath,
                            tanggal = item.tanggal
                        )
                        LaporanKerusakanRemoteRepository().updateLaporanKerusakan(token, id, updated).onSuccess {
                            Toast.makeText(context, "Laporan berhasil diperbarui di Supabase!", Toast.LENGTH_SHORT).show()
                            tampilkanDaftarKerusakan()
                        }.onFailure { e ->
                            Toast.makeText(context, "Gagal memperbarui laporan: ${e.localizedMessage ?: e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDeleteLaporan(item: LaporanKerusakanModel?) {
        val id = item?.id ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Laporan Kerusakan")
            .setMessage("Apakah Anda yakin ingin menghapus laporan kerusakan ${item.namaPeralatan}?")
            .setPositiveButton("Hapus") { dialog, _ ->
                dialog.dismiss()
                val token = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                    .getString("access_token", null)
                lifecycleScope.launch {
                    LaporanKerusakanRemoteRepository().deleteLaporanKerusakan(token, id).onSuccess {
                        Toast.makeText(requireContext(), "Laporan kerusakan berhasil dihapus dari Supabase!", Toast.LENGTH_SHORT).show()
                        tampilkanDaftarKerusakan()
                    }.onFailure { e ->
                        Toast.makeText(requireContext(), "Gagal menghapus laporan: ${e.localizedMessage ?: e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun exportPdfToUri(uri: Uri) {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Standard A4 (595x842 pt)
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val paintHeader = Paint().apply {
                color = Color.parseColor("#0C1446") // primary_navy
                textSize = 18f
                isFakeBoldText = true
            }

            val paintSubHeader = Paint().apply {
                color = Color.parseColor("#2B5C92") // primary_blue
                textSize = 12f
            }

            val paintBodyBold = Paint().apply {
                color = Color.BLACK
                textSize = 11f
                isFakeBoldText = true
            }

            val paintBody = Paint().apply {
                color = Color.DKGRAY
                textSize = 10f
            }

            val paintLine = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            var y = 40f

            // Title Header
            canvas.drawText("LAPORAN KERUSAKAN PERALATAN DAPUR", 40f, y, paintHeader)
            y += 20f
            canvas.drawText("JIP-Lays (SIMOD MBG - Sistem Informasi Manajemen Operasional Dapur)", 40f, y, paintSubHeader)
            y += 15f

            val tanggalStr = SimpleDateFormat("dd MMMM yyyy HH:mm", Locale.forLanguageTag("id-ID")).format(Date())
            canvas.drawText("Tanggal Ekspor: $tanggalStr", 40f, y, paintBody)
            y += 15f

            canvas.drawLine(40f, y, 555f, y, paintLine)
            y += 25f

            // Section title
            canvas.drawText("DAFTAR KERUSAKAN PERALATAN DAPUR", 40f, y, paintBodyBold)
            y += 20f

            val reportsToExport = KerusakanRepository.daftarKerusakan

            if (reportsToExport.isEmpty()) {
                canvas.drawText("Tidak ada data laporan kerusakan.", 40f, y, paintBody)
            } else {
                reportsToExport.forEachIndexed { index, item ->
                    if (y > 760f) {
                        // Footer page number
                        canvas.drawText("Halaman 1 - SIMOD MBG", 40f, 810f, paintBody)
                        pdfDocument.finishPage(page)
                        return@forEachIndexed
                    }

                    canvas.drawText("${index + 1}. ${item.namaPeralatan} [${item.tingkatKepentingan.uppercase()}]", 40f, y, paintBodyBold)
                    y += 14f
                    canvas.drawText("    Lokasi/Divisi: ${item.lokasiDivisi} | Tanggal: ${item.tanggal}", 40f, y, paintBody)
                    y += 14f
                    canvas.drawText("    Deskripsi: ${item.deskripsi}", 40f, y, paintBody)
                    y += 16f

                    // If photo exists, draw thumbnail
                    if (!item.photoPath.isNullOrEmpty()) {
                        val imgFile = File(item.photoPath)
                        if (imgFile.exists()) {
                            try {
                                val originalBitmap = BitmapFactory.decodeFile(imgFile.absolutePath)
                                if (originalBitmap != null) {
                                    val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 120, 80, true)
                                    canvas.drawBitmap(scaledBitmap, 50f, y, null)
                                    y += 90f
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }

                    canvas.drawLine(40f, y, 555f, y, paintLine)
                    y += 15f
                }
            }

            // Footer
            canvas.drawText("Dokumen ini diterbitkan secara otomatis oleh Aplikasi JIP-Lays SIMOD MBG", 40f, 810f, paintBody)

            pdfDocument.finishPage(page)

            requireContext().contentResolver.openOutputStream(uri)?.use { outputStream ->
                pdfDocument.writeTo(outputStream)
            }
            pdfDocument.close()

            Toast.makeText(requireContext(), "Laporan PDF berhasil disimpan!", Toast.LENGTH_LONG).show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Gagal mengekspor PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
