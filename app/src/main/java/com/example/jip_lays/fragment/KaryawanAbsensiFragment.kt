package com.example.jip_lays.fragment

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.jip_lays.R
import com.example.jip_lays.data.model.KaryawanModel
import com.example.jip_lays.data.repository.KaryawanRemoteRepository
import com.example.jip_lays.databinding.FragmentKaryawanAbsensiBinding
import com.example.jip_lays.data.network.DateFilterManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class KaryawanAbsensiFragment : Fragment() {

    private var _binding: FragmentKaryawanAbsensiBinding? = null
    private val binding get() = _binding!!
    private val repository = KaryawanRemoteRepository()
    private var activeEmployees: List<KaryawanModel> = emptyList()
    private var dateFilterManager: DateFilterManager? = null
    private var currentSelectedIsoDate: String = ""
    private var absensiAdapter: AbsensiListAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentKaryawanAbsensiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val currentBinding = _binding ?: return

        binding.rvAbsensiKaryawan.layoutManager = LinearLayoutManager(requireContext())
        absensiAdapter = AbsensiListAdapter(
            emptyList(),
            getCurrentIsoDate = { currentSelectedIsoDate },
            onMasukClick = { karyawan -> catatAbsensi(karyawan, isMasuk = true) },
            onPulangClick = { karyawan -> catatAbsensi(karyawan, isMasuk = false) },
            onEditClick = { karyawan -> showEditAbsensiDialog(karyawan) },
            onResetClick = { karyawan -> confirmResetAbsensi(karyawan) }
        )
        binding.rvAbsensiKaryawan.adapter = absensiAdapter

        dateFilterManager = DateFilterManager(currentBinding.dateFilterBar) { isoDate: String, displayDate: String ->
            currentSelectedIsoDate = isoDate
            currentBinding.tvTanggalAbsensi.text = "Tanggal Operasional: $displayDate"
            absensiAdapter?.notifyDataSetChanged()
        }

        loadEmployees()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadEmployees()
    }

    private fun loadEmployees() {
        val token = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)
        lifecycleScope.launch {
            repository.getKaryawan(token).onSuccess { rows ->
                activeEmployees = rows.filter { it.statusKeaktifan.equals("Aktif", ignoreCase = true) }
                absensiAdapter?.updateData(activeEmployees)
            }.onFailure {
                Toast.makeText(
                    requireContext(),
                    "Gagal memuat karyawan: ${it.localizedMessage ?: it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun checkRolePermission(): Boolean {
        val role = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""
        if (role != "Penanggung Jawab Dapur") {
            Toast.makeText(requireContext(), "Akses ditolak: Pengelolaan absensi khusus untuk Penanggung Jawab Dapur", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun catatAbsensi(selected: KaryawanModel, isMasuk: Boolean) {
        if (!checkRolePermission()) return

        val key = attendanceKey(selected)
        val iso = currentSelectedIsoDate.ifBlank { null }
        if (!isMasuk && KaryawanRepository.absensiHariIni(requireContext(), key, iso).jamMasuk == null) {
            Toast.makeText(requireContext(), "Catat jam masuk terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        val saved = if (isMasuk) {
            KaryawanRepository.catatJamMasuk(requireContext(), key, iso)
        } else {
            KaryawanRepository.catatJamPulang(requireContext(), key, iso)
        }
        if (saved) {
            absensiAdapter?.notifyDataSetChanged()
            val label = if (isMasuk) "Jam masuk" else "Jam pulang"
            Toast.makeText(
                requireContext(),
                "$label ${selected.nama} tercatat pukul ${KaryawanRepository.waktuSekarang()}",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val label = if (isMasuk) "Jam masuk" else "Jam pulang"
            Toast.makeText(requireContext(), "$label ${selected.nama} pada tanggal ini sudah tercatat", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showEditAbsensiDialog(selected: KaryawanModel) {
        if (!checkRolePermission()) return
        val context = requireContext()
        val key = attendanceKey(selected)
        val iso = currentSelectedIsoDate.ifBlank { null }
        val currentAbsensi = KaryawanRepository.absensiHariIni(context, key, iso)

        val formLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }
        val etMasuk = EditText(context).apply {
            hint = "Jam Masuk (misal: 07:30)"
            setText(currentAbsensi.jamMasuk.orEmpty())
        }
        val etPulang = EditText(context).apply {
            hint = "Jam Pulang (misal: 16:00)"
            setText(currentAbsensi.jamPulang.orEmpty())
        }
        formLayout.addView(etMasuk)
        formLayout.addView(etPulang)

        MaterialAlertDialogBuilder(context)
            .setTitle("Edit Absensi — ${selected.nama}")
            .setView(formLayout)
            .setPositiveButton("Simpan") { dialog, _ ->
                val masuk = etMasuk.text.toString().trim()
                val pulang = etPulang.text.toString().trim()
                KaryawanRepository.updateAbsensi(context, key, masuk, pulang, iso)
                absensiAdapter?.notifyDataSetChanged()
                Toast.makeText(context, "Absensi ${selected.nama} diperbarui!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmResetAbsensi(selected: KaryawanModel) {
        if (!checkRolePermission()) return
        val key = attendanceKey(selected)
        val iso = currentSelectedIsoDate.ifBlank { null }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reset Absensi")
            .setMessage("Apakah Anda yakin ingin mereset absensi ${selected.nama} pada tanggal ini?")
            .setPositiveButton("Reset") { dialog, _ ->
                KaryawanRepository.hapusAbsensi(requireContext(), key, iso)
                absensiAdapter?.notifyDataSetChanged()
                Toast.makeText(requireContext(), "Absensi ${selected.nama} direset!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun attendanceKey(karyawan: KaryawanModel): String = karyawan.id?.toString() ?: karyawan.nama

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

private class AbsensiListAdapter(
    private var karyawanList: List<KaryawanModel>,
    private val getCurrentIsoDate: () -> String,
    private val onMasukClick: (KaryawanModel) -> Unit,
    private val onPulangClick: (KaryawanModel) -> Unit,
    private val onEditClick: (KaryawanModel) -> Unit,
    private val onResetClick: (KaryawanModel) -> Unit
) : RecyclerView.Adapter<AbsensiListAdapter.ViewHolder>() {

    fun updateData(newList: List<KaryawanModel>) {
        this.karyawanList = newList
        notifyDataSetChanged()
    }

    class ViewHolder(val card: MaterialCardView) : RecyclerView.ViewHolder(card)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val card = MaterialCardView(parent.context).apply {
            radius = 16f * resources.displayMetrics.density
            cardElevation = 2f * resources.displayMetrics.density
            strokeWidth = (1 * resources.displayMetrics.density).toInt()
            setStrokeColor(parent.context.getColor(R.color.border))
            setCardBackgroundColor(parent.context.getColor(R.color.white))
            val padding = (16 * resources.displayMetrics.density).toInt()
            setContentPadding(padding, padding, padding, padding)
        }
        return ViewHolder(card)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = karyawanList[position]
        val context = holder.card.context
        val key = item.id?.toString() ?: item.nama
        val iso = getCurrentIsoDate().ifBlank { null }
        val attendance = KaryawanRepository.absensiHariIni(context, key, iso)

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Title: Employee Name
        content.addView(TextView(context).apply {
            text = item.nama
            textSize = 16f
            setTextColor(context.getColor(R.color.primary_navy))
            setTypeface(null, android.graphics.Typeface.BOLD)
        })

        // Division & Role
        content.addView(TextView(context).apply {
            text = "Divisi: ${item.divisi} (${item.jabatan ?: "Staf"})"
            textSize = 12f
            setPadding(0, (4 * context.resources.displayMetrics.density).toInt(), 0, 0)
            setTextColor(context.getColor(R.color.text_body))
        })

        // Visual Layout 2 Kartu: Jam Masuk (Hijau) & Jam Pulang (Biru)
        val cardsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        // Kartu 1: JAM MASUK (Hijau Soft)
        val cardMasuk = MaterialCardView(context).apply {
            radius = 10f * context.resources.displayMetrics.density
            cardElevation = 0f
            strokeWidth = (1 * context.resources.displayMetrics.density).toInt()
            setStrokeColor(Color.parseColor("#16A36A"))
            setCardBackgroundColor(Color.parseColor("#E6F7ED"))
            val inner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 12, 16, 12)
            }
            inner.addView(TextView(context).apply {
                text = "🟢 JAM MASUK"
                textSize = 11f
                setTextColor(Color.parseColor("#16A36A"))
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            inner.addView(TextView(context).apply {
                text = attendance.jamMasuk?.let { "$it WIB" } ?: "Belum Absen (—)"
                textSize = 13f
                setPadding(0, 4, 0, 0)
                setTextColor(Color.parseColor("#064E3B"))
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            addView(inner)
        }

        // Kartu 2: JAM PULANG (Biru Soft)
        val cardPulang = MaterialCardView(context).apply {
            radius = 10f * context.resources.displayMetrics.density
            cardElevation = 0f
            strokeWidth = (1 * context.resources.displayMetrics.density).toInt()
            setStrokeColor(Color.parseColor("#2878F0"))
            setCardBackgroundColor(Color.parseColor("#EBF2FC"))
            val inner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 12, 16, 12)
            }
            inner.addView(TextView(context).apply {
                text = "🔵 JAM PULANG"
                textSize = 11f
                setTextColor(Color.parseColor("#2878F0"))
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            inner.addView(TextView(context).apply {
                text = attendance.jamPulang?.let { "$it WIB" } ?: "Belum Absen (—)"
                textSize = 13f
                setPadding(0, 4, 0, 0)
                setTextColor(Color.parseColor("#101B42"))
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            addView(inner)
        }

        cardsRow.addView(cardMasuk, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = (4 * context.resources.displayMetrics.density).toInt()
        })
        cardsRow.addView(cardPulang, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            leftMargin = (4 * context.resources.displayMetrics.density).toInt()
        })

        content.addView(cardsRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = (10 * context.resources.displayMetrics.density).toInt() })

        val role = context.getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""

        if (role == "Penanggung Jawab Dapur") {
            // Baris Tombol 1: Catat Masuk & Catat Pulang
            val btnRow1 = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            btnRow1.addView(MaterialButton(context).apply {
                text = "Catat Masuk"
                textSize = 11f
                isAllCaps = false
                setTextColor(context.getColor(R.color.white))
                setBackgroundColor(Color.parseColor("#16A36A"))
                setOnClickListener { onMasukClick(item) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 4
            })
            btnRow1.addView(MaterialButton(context).apply {
                text = "Catat Pulang"
                textSize = 11f
                isAllCaps = false
                setTextColor(context.getColor(R.color.white))
                setBackgroundColor(Color.parseColor("#2878F0"))
                setOnClickListener { onPulangClick(item) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 4
            })

            // Baris Tombol 2: Edit & Reset (Full CRUD!)
            val btnRow2 = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            btnRow2.addView(MaterialButton(context).apply {
                text = "Edit Jam"
                textSize = 11f
                isAllCaps = false
                setTextColor(context.getColor(R.color.primary_blue))
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { onEditClick(item) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 4
            })
            btnRow2.addView(MaterialButton(context).apply {
                text = "Reset Absensi"
                textSize = 11f
                isAllCaps = false
                setTextColor(Color.parseColor("#DC4545"))
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { onResetClick(item) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 4
            })

            content.addView(btnRow1, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * context.resources.displayMetrics.density).toInt() })

            content.addView(btnRow2, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 0 })
        }

        holder.card.removeAllViews()
        holder.card.addView(content)
        holder.card.layoutParams = RecyclerView.LayoutParams(
            RecyclerView.LayoutParams.MATCH_PARENT,
            RecyclerView.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = (12 * context.resources.displayMetrics.density).toInt()
        }
    }

    override fun getItemCount(): Int = karyawanList.size
}
