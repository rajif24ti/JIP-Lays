package com.example.jip_lays.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.jip_lays.data.repository.ProduksiRemoteRepository
import com.example.jip_lays.databinding.FragmentProduksiRingkasanBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ProduksiRingkasanFragment : Fragment() {

    private var _binding: FragmentProduksiRingkasanBinding? = null
    private val binding get() = _binding!!
    private val repository = ProduksiRemoteRepository()
    private var summaryJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProduksiRingkasanBinding.inflate(inflater, container, false)
        return binding.root
    }

    private var dateFilterManager: com.example.jip_lays.data.network.DateFilterManager? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val currentBinding = _binding ?: return
        dateFilterManager = com.example.jip_lays.data.network.DateFilterManager(currentBinding.dateFilterBar) { isoDate, displayDate ->
            calculateAndDisplaySummary(isoDate, displayDate)
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            val manager = dateFilterManager
            if (manager != null) {
                calculateAndDisplaySummary(manager.isoDate, manager.displayDate)
            } else {
                calculateAndDisplaySummary(todayIsoDate(), todayDisplayDate())
            }
        }
    }

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(Date())

    private fun todayDisplayDate(): String =
        SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(Date())

    private fun getToken(): String? {
        return requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)
    }

    private fun calculateAndDisplaySummary(targetIsoDate: String = todayIsoDate(), targetDisplayDate: String = todayDisplayDate()) {
        val currentBinding = _binding ?: return
        if (summaryJob?.isActive == true) return

        summaryJob = viewLifecycleOwner.lifecycleScope.launch {
            val result = repository.getProduksi(getToken())
            if (_binding == null) return@launch

            result.onSuccess { list ->
                val dateItems = list.filter { item -> item.tanggal == targetIsoDate }
                val targetList = if (dateItems.isNotEmpty()) dateItems else list

                val totalPorsi = targetList.sumOf { item ->
                    if (item.porsi > 0) item.porsi else item.sekolahTujuan.orEmpty().sumOf { it.porsi }
                }
                val uniqueMenus = targetList.map { it.menu.lowercase().trim() }.distinct().size
                val uniqueSchools = targetList.flatMap { item ->
                    item.sekolahTujuan.orEmpty().map { it.sekolah }
                }.filter { it.isNotBlank() }.distinct().size

                currentBinding.tvRingkasanTotalPorsi.text = String.format(Locale.getDefault(), "%,d Porsi", totalPorsi).replace(',', '.')
                currentBinding.tvRingkasanTanggalInfo.text = if (dateItems.isNotEmpty()) {
                    "Data Produksi $targetDisplayDate (${dateItems.size} batch)"
                } else {
                    "Total Operasional Produksi (${list.size} batch)"
                }
                currentBinding.tvRingkasanTotalMenu.text = uniqueMenus.toString()
                currentBinding.tvRingkasanTotalSekolah.text = uniqueSchools.toString()
                currentBinding.tvRingkasanStatusInfo.text = if (targetList.isEmpty()) {
                    "Belum ada produksi yang tercatat pada Supabase."
                } else {
                    val planned = targetList.count { it.status == "Direncanakan" }
                    val inProgress = targetList.count { it.status == "Dalam Proses" }
                    val completed = targetList.count { it.status == "Selesai" }
                    val distributed = targetList.count { it.status == "Didistribusikan" }
                    "Status operasional: $planned direncanakan, $inProgress dalam proses, $completed selesai, $distributed didistribusikan."
                }

            }.onFailure { exception ->
                currentBinding.tvRingkasanTotalPorsi.text = "0 Porsi"
                currentBinding.tvRingkasanTotalMenu.text = "0"
                currentBinding.tvRingkasanTotalSekolah.text = "0"
                currentBinding.tvRingkasanTanggalInfo.text = "Data produksi tidak dapat dimuat."
                currentBinding.tvRingkasanStatusInfo.text =
                    "Gagal memuat Supabase: ${exception.localizedMessage ?: exception.message}"
            }
        }
    }

    override fun onDestroyView() {
        summaryJob?.cancel()
        summaryJob = null
        super.onDestroyView()
        _binding = null
    }
}
