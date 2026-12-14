package com.example.jip_lays.fragment

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.jip_lays.LaporanKerusakanActivity
import com.example.jip_lays.R
import com.example.jip_lays.data.model.LaporanKerusakanModel
import com.example.jip_lays.data.repository.LaporanKerusakanRepository
import com.example.jip_lays.data.repository.StorageRepository
import com.example.jip_lays.databinding.FragmentLaporanBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LaporanFragment : Fragment() {

    private var _binding: FragmentLaporanBinding? = null
    private val binding get() = _binding!!
    private val repository = LaporanKerusakanRepository()
    private val storageRepository = StorageRepository()
    private val laporanList = mutableListOf<LaporanKerusakanModel>()
    private var searchQuery = ""
    private var selectedPrioritas = "Semua"
    private var loadJob: Job? = null

    private val createPdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) exportPdfToUri(uri)
    }

    private val formLaporanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) loadLaporanFromSupabase()
    }

    private fun role(): String =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""

    private fun token(): String? =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLaporanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvTanggalLaporan.text =
            SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())

        binding.btnBuatLaporan.visibility =
            if (role() == "Penanggung Jawab Dapur") View.VISIBLE else View.GONE
        binding.btnExportPdf.visibility =
            if (role() == "Penanggung Jawab Dapur") View.VISIBLE else View.GONE

        binding.btnBuatLaporan.setOnClickListener { openReportForm(null) }
        binding.btnExportPdf.setOnClickListener {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            createPdfLauncher.launch("Laporan_Kerusakan_$stamp.pdf")
        }

        binding.chipGroupPrioritas.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedPrioritas = when (checkedIds.firstOrNull()) {
                R.id.chipRendah -> "Rendah"
                R.id.chipSedang -> "Sedang"
                R.id.chipTinggi -> "Tinggi"
                R.id.chipDarurat -> "Darurat"
                else -> "Semua"
            }
            renderLaporan()
        }

        binding.etSearchLaporan.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s.toString().trim()
                renderLaporan()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        loadLaporanFromSupabase()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadLaporanFromSupabase()
    }

    private fun loadLaporanFromSupabase() {
        val current = _binding ?: return
        if (loadJob?.isActive == true) return
        if (token().isNullOrBlank()) {
            current.tvLaporanPorsi.text = "—"
            showMessage("Sesi Supabase tidak ditemukan. Silakan login kembali.")
            return
        }
        current.progressLaporan.visibility = View.VISIBLE
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.getLaporan(token()).onSuccess { rows ->
                    laporanList.clear()
                    laporanList.addAll(rows)
                    renderLaporan()
                }.onFailure { error ->
                    showMessage("Gagal memuat laporan: ${error.localizedMessage ?: error.message}")
                    current.tvLaporanPorsi.text = "—"
                    current.tvLaporanKaryawan.text = "—"
                    current.tvLaporanSekolah.text = "—"
                    current.containerKerusakan.removeAllViews()
                    current.containerKerusakan.addView(TextView(requireContext()).apply {
                        text = "Data laporan belum dapat dimuat dari Supabase. Ketuk tombol muat ulang pada halaman setelah koneksi diperiksa."
                        textSize = 13f
                        setTextColor(ContextCompat.getColor(requireContext(), R.color.text_body))
                    })
                }
            } finally {
                _binding?.progressLaporan?.visibility = View.GONE
            }
        }
    }

    private fun renderLaporan() {
        val current = _binding ?: return
        val filtered = laporanList.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                item.namaPeralatan.contains(searchQuery, ignoreCase = true) ||
                item.lokasi.contains(searchQuery, ignoreCase = true) ||
                item.deskripsi.contains(searchQuery, ignoreCase = true)
            val matchesPriority = selectedPrioritas == "Semua" ||
                item.tingkatKerusakan.equals(selectedPrioritas, ignoreCase = true)
            matchesSearch && matchesPriority
        }

        current.tvLaporanPorsi.text = laporanList.size.toString()
        current.tvLaporanKaryawan.text =
            laporanList.count { it.status.equals("Baru", true) || it.status.equals("Dikirim", true) }.toString()
        current.tvLaporanSekolah.text =
            laporanList.count { it.tingkatKerusakan.equals("Tinggi", true) || it.tingkatKerusakan.equals("Darurat", true) }.toString()

        current.containerKerusakan.removeAllViews()
        if (filtered.isEmpty()) {
            current.containerKerusakan.addView(TextView(requireContext()).apply {
                text = if (laporanList.isEmpty()) {
                    "Belum ada laporan kerusakan tersimpan di Supabase."
                } else {
                    "Tidak ada laporan yang sesuai dengan pencarian atau filter."
                }
                textSize = 13f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_body))
                setPadding(0, 16, 0, 16)
            })
            return
        }

        filtered.forEach { item -> current.containerKerusakan.addView(createReportCard(item)) }
    }

    private fun createReportCard(item: LaporanKerusakanModel): View {
        val context = requireContext()
        val card = MaterialCardView(context).apply {
            radius = 14f * resources.displayMetrics.density
            cardElevation = 2f * resources.displayMetrics.density
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.white))
            strokeWidth = (resources.displayMetrics.density).toInt()
            strokeColor = ContextCompat.getColor(context, R.color.border)
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }
        content.addView(TextView(context).apply {
            text = item.namaPeralatan
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.primary_navy))
        })
        content.addView(reportLabel("Lokasi: ${item.lokasi} • ${item.tanggalLaporan}"))
        content.addView(reportLabel(item.deskripsi))
        content.addView(reportLabel("Prioritas: ${item.tingkatKerusakan} • Status: ${item.status}"))
        if (!item.gambarUrl.isNullOrBlank()) {
            val image = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (160 * resources.displayMetrics.density).toInt()
                ).apply { topMargin = 10 }
                scaleType = ImageView.ScaleType.CENTER_CROP
                contentDescription = "Bukti ${item.namaPeralatan}"
            }
            Glide.with(this).load(item.gambarUrl).placeholder(R.drawable.lays)
                .error(R.drawable.lays).into(image)
            content.addView(image)
        }

        if (role() == "Penanggung Jawab Dapur") {
            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.END
            }
            actions.addView(MaterialButton(context).apply {
                text = "Edit"
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.primary_blue))
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { openReportForm(item) }
            })
            actions.addView(MaterialButton(context).apply {
                text = "Hapus"
                textSize = 11f
                setTextColor(Color.rgb(211, 47, 47))
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { confirmDelete(item) }
            })
            actions.addView(MaterialButton(context).apply {
                text = "Status"
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.primary_navy))
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { chooseStatus(item) }
            })
            content.addView(actions)
        }
        card.addView(content)
        card.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = (12 * resources.displayMetrics.density).toInt() }
        return card
    }

    private fun reportLabel(value: String) = TextView(requireContext()).apply {
        text = value
        textSize = 13f
        setTextColor(ContextCompat.getColor(requireContext(), R.color.text_body))
        setPadding(0, 7, 0, 0)
    }

    private fun openReportForm(item: LaporanKerusakanModel?) {
        val intent = Intent(requireContext(), com.example.jip_lays.LaporanKerusakanActivity::class.java)
        item?.let {
            intent.putExtra(LaporanKerusakanActivity.EXTRA_ID, it.id ?: -1L)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_NAME, it.namaPeralatan)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_LOCATION, it.lokasi)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_DESCRIPTION, it.deskripsi)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_PRIORITY, it.tingkatKerusakan)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_STATUS, it.status)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_IMAGE, it.gambarUrl)
            intent.putExtra(LaporanKerusakanActivity.EXTRA_DATE, it.tanggalLaporan)
        }
        formLaporanLauncher.launch(intent)
    }

    private fun confirmDelete(item: LaporanKerusakanModel) {
        val id = item.id ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Laporan")
            .setMessage("Hapus laporan kerusakan ${item.namaPeralatan}?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteLaporan(token(), id).onSuccess {
                        if (!item.gambarUrl.isNullOrBlank()) {
                            storageRepository.deleteLaporanImage(token(), item.gambarUrl)
                        }
                        showMessage("Laporan berhasil dihapus.")
                        loadLaporanFromSupabase()
                    }.onFailure { error ->
                        showMessage("Gagal menghapus laporan: ${error.localizedMessage ?: error.message}")
                    }
                }
            }.show()
    }

    private fun chooseStatus(item: LaporanKerusakanModel) {
        val id = item.id ?: return
        val statuses = arrayOf("Baru", "Dalam Proses", "Selesai")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Status Laporan")
            .setItems(statuses) { _, index ->
                val changed = item.copy(status = statuses[index])
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.updateLaporan(token(), id, changed).onSuccess {
                        showMessage("Status laporan diperbarui.")
                        loadLaporanFromSupabase()
                    }.onFailure { error ->
                        showMessage("Gagal memperbarui status: ${error.localizedMessage ?: error.message}")
                    }
                }
            }.show()
    }

    private fun exportPdfToUri(uri: Uri) {
        val rows = laporanList.toList()
        try {
            val document = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val headerPaint = Paint().apply {
                color = Color.rgb(12, 20, 70)
                textSize = 18f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply { color = Color.DKGRAY; textSize = 10f }
            val boldPaint = Paint().apply { color = Color.BLACK; textSize = 11f; isFakeBoldText = true }
            val linePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas: Canvas = page.canvas
            var y = 45f

            fun drawHeader() {
                canvas.drawText("LAPORAN KERUSAKAN PERALATAN DAPUR", 40f, y, headerPaint)
                y += 22f
                canvas.drawText("JIP-Lays SIMOD MBG • ${rows.size} laporan", 40f, y, bodyPaint)
                y += 22f
                canvas.drawLine(40f, y, 555f, y, linePaint)
                y += 22f
            }
            drawHeader()
            if (rows.isEmpty()) {
                canvas.drawText("Belum ada laporan kerusakan.", 40f, y, bodyPaint)
            } else {
                rows.forEachIndexed { index, report ->
                    if (y > 770f) {
                        canvas.drawText("Halaman $pageNumber", 40f, 815f, bodyPaint)
                        document.finishPage(page)
                        pageNumber++
                        page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                        canvas = page.canvas
                        y = 45f
                        drawHeader()
                    }
                    canvas.drawText("${index + 1}. ${report.namaPeralatan} [${report.tingkatKerusakan}]", 40f, y, boldPaint)
                    y += 16f
                    canvas.drawText("Lokasi: ${report.lokasi} • Tanggal: ${report.tanggalLaporan}", 48f, y, bodyPaint)
                    y += 15f
                    canvas.drawText("Status: ${report.status}", 48f, y, bodyPaint)
                    y += 15f
                    canvas.drawText("Deskripsi: ${report.deskripsi.take(90)}", 48f, y, bodyPaint)
                    y += 20f
                    canvas.drawLine(40f, y, 555f, y, linePaint)
                    y += 18f
                }
            }
            canvas.drawText("Dokumen otomatis JIP-Lays SIMOD MBG • Halaman $pageNumber", 40f, 815f, bodyPaint)
            document.finishPage(page)
            requireContext().contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
                ?: error("Tidak dapat membuka file tujuan PDF")
            document.close()
            showMessage("PDF laporan berhasil disimpan.")
        } catch (error: Exception) {
            showMessage("Gagal mengekspor PDF: ${error.localizedMessage ?: error.message}")
        }
    }

    private fun showMessage(message: String) {
        if (_binding != null) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        loadJob?.cancel()
        loadJob = null
        _binding = null
        super.onDestroyView()
    }
}
