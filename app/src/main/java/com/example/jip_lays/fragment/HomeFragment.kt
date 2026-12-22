package com.example.jip_lays.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.jip_lays.BaseActivity
import com.example.jip_lays.LoginActivity
import com.example.jip_lays.MenuGridAdapter
import com.example.jip_lays.MenuGridModel
import com.example.jip_lays.R
import com.example.jip_lays.WebViewActivity
import com.example.jip_lays.data.repository.KaryawanRemoteRepository
import com.example.jip_lays.data.repository.KotakSaranRemoteRepository
import com.example.jip_lays.data.repository.ProduksiRemoteRepository
import com.example.jip_lays.data.repository.SekolahRemoteRepository
import com.example.jip_lays.databinding.FragmentHomeBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val produksiRepository = ProduksiRemoteRepository()
    private val karyawanRepository = KaryawanRemoteRepository()
    private val sekolahRepository = SekolahRemoteRepository()
    private val kotakSaranRepository = KotakSaranRemoteRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val role = requireActivity().intent.getStringExtra("role")
            ?: sharedPref.getString("role", "Penanggung Jawab Dapur")
            ?: "Penanggung Jawab Dapur"

        binding.tvWelcome.text = role

        setupOperationalMenuGrid()

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Konfirmasi Logout")
                .setMessage("Apakah Anda yakin ingin keluar dari akun?")
                .setNegativeButton("Tidak", null)
                .setPositiveButton("Ya") { dialog, _ ->
                    sharedPref.edit()
                        .putBoolean("isLogin", false)
                        .apply()

                    dialog.dismiss()

                    val logoutIntent = Intent(
                        requireContext(),
                        LoginActivity::class.java
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }

                    startActivity(logoutIntent)
                }
                .show()
        }

        loadDashboardMetricsAndActivities()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadDashboardMetricsAndActivities()
        }
    }

    private fun getToken(): String? =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)

    private fun loadDashboardMetricsAndActivities() {
        val currentBinding = _binding ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val token = getToken()

            val produksiRes = produksiRepository.getProduksi(token)
            val karyawanRes = karyawanRepository.getKaryawan(token)
            val sekolahRes = sekolahRepository.getSekolah(token)
            val saranRes = kotakSaranRepository.getKotakSaran(token)

            if (_binding == null) return@launch

            val produksiList = produksiRes.getOrNull().orEmpty()
            val karyawanList = karyawanRes.getOrNull().orEmpty()
            val sekolahList = sekolahRes.getOrNull().orEmpty()
            val saranList = saranRes.getOrNull().orEmpty()

            // Metrics
            val totalBatch = produksiList.size
            val totalPorsi = produksiList.sumOf { it.porsi }
            val activeKaryawan = karyawanList.count { it.statusKeaktifan.equals("Aktif", ignoreCase = true) }
            val totalKaryawan = karyawanList.size
            val totalSekolah = sekolahList.size

            currentBinding.tvProduksi.text = "$totalBatch batch"
            currentBinding.tvKaryawan.text = "$activeKaryawan/$totalKaryawan"
            currentBinding.tvSekolah.text = "$totalSekolah sekolah"
            currentBinding.tvPorsi.text = String.format(Locale.getDefault(), "%,d", totalPorsi).replace(',', '.')

            // Aktivitas 1: Produksi Terbaru
            val latestProduksi = produksiList.firstOrNull()
            if (latestProduksi != null) {
                currentBinding.tvAktivitas1Judul.text = "Produksi ${latestProduksi.status} · ${latestProduksi.menu}"
                currentBinding.tvAktivitas1Sub.text = "${latestProduksi.porsi} porsi • ${latestProduksi.tanggal}"
            } else {
                currentBinding.tvAktivitas1Judul.text = "Belum ada data produksi di Supabase"
                currentBinding.tvAktivitas1Sub.text = "Tambahkan jadwal produksi makanan baru"
            }

            // Aktivitas 2: Karyawan Terbaru / Aktif
            val latestKaryawan = karyawanList.firstOrNull()
            if (latestKaryawan != null) {
                currentBinding.tvAktivitas2Judul.text = "Staf karyawan · ${latestKaryawan.nama}"
                currentBinding.tvAktivitas2Sub.text = "Divisi: ${latestKaryawan.divisi} (${latestKaryawan.jabatan ?: "Staf"})"
            } else {
                currentBinding.tvAktivitas2Judul.text = "Belum ada data karyawan di Supabase"
                currentBinding.tvAktivitas2Sub.text = "Tambahkan data staf karyawan operasional"
            }

            // Aktivitas 3: Kotak Saran Terbaru
            val latestSaran = saranList.firstOrNull()
            if (latestSaran != null) {
                currentBinding.tvAktivitas3Judul.text = "Kotak saran · ${latestSaran.namaSekolah}"
                currentBinding.tvAktivitas3Sub.text = latestSaran.isiSaranTampil()
            } else {
                currentBinding.tvAktivitas3Judul.text = "Belum ada masukan sekolah di Supabase"
                currentBinding.tvAktivitas3Sub.text = "Masukan evaluasi dari sekolah penerima"
            }
        }
    }

    private fun setupOperationalMenuGrid() {
        val menuItems = listOf(
            MenuGridModel(
                "Absensi Karyawan",
                "Pencatatan absensi masuk & pulang karyawan.",
                R.drawable.ic_karyawan,
                "ABSENSI"
            ),
            MenuGridModel(
                "Menu Gizi & Produksi",
                "Pemantauan status produksi & menu harian.",
                R.drawable.ic_gizi,
                "PRODUKSI"
            ),
            MenuGridModel(
                "Laporan Kerusakan",
                "Form bukti foto kerusakan & ekspor PDF.",
                R.drawable.ic_laporan,
                "LAPORAN"
            ),
            MenuGridModel(
                "Portal Web MBG",
                "Akses informasi resmi portal MBG.",
                R.drawable.ic_language,
                "WEBSITE"
            )
        )

        val adapter = MenuGridAdapter(menuItems) { item ->
            when (item.actionType) {
                "ABSENSI" -> {
                    (activity as? BaseActivity)?.selectBottomMenuItem(R.id.menu_karyawan)
                }
                "PRODUKSI" -> {
                    (activity as? BaseActivity)?.selectBottomMenuItem(R.id.menu_produksi)
                }
                "LAPORAN" -> {
                    (activity as? BaseActivity)?.selectBottomMenuItem(R.id.menu_laporan)
                }
                "WEBSITE" -> {
                    startActivity(Intent(requireContext(), WebViewActivity::class.java))
                }
            }
        }

        binding.rvMenuGrid.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvMenuGrid.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
