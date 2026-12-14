package com.example.jip_lays.fragment

import android.content.Context
import android.os.Bundle
import android.util.Base64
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
import com.example.jip_lays.data.model.KotakSaranModel
import com.example.jip_lays.data.repository.KotakSaranRepository
import com.example.jip_lays.databinding.FragmentKotakSaranBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.JsonObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject

class KotakSaranFragment : Fragment() {

    private var _binding: FragmentKotakSaranBinding? = null
    private val binding get() = _binding!!
    private val repository = KotakSaranRepository()
    private var saranAdapter: SaranAdapter? = null
    private var sekolahAdapter: SekolahAdapter? = null
    private val saranList = mutableListOf<KotakSaranModel>()
    private val sekolahList = mutableListOf<String>()
    private var selectedTab = 0
    private var loadJob: Job? = null

    private fun preferences() =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)

    private fun role(): String = preferences().getString("role", "") ?: ""
    private fun token(): String? = preferences().getString("access_token", null)

    private fun userId(): String? {
        preferences().getString("user_id", null)?.takeIf { it.isNotBlank() }?.let { return it }
        val parts = token()?.split(".") ?: return null
        if (parts.size < 2) return null
        return runCatching {
            val json = String(Base64.decode(
                parts[1],
                Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
            ))
            JSONObject(json).optString("sub").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentKotakSaranBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        saranAdapter = SaranAdapter(
            onEdit = { item -> showSaranForm(item) },
            onDelete = { item -> confirmDelete(item) },
            onStatus = { item -> showStatusOptions(item) }
        )
        sekolahAdapter = SekolahAdapter()
        binding.rvKotakSaran.layoutManager = LinearLayoutManager(requireContext())
        binding.rvKotakSaran.adapter = saranAdapter
        binding.tabSekolah.removeAllTabs()
        binding.tabSekolah.addTab(binding.tabSekolah.newTab().setText("Kotak Saran"))
        binding.tabSekolah.addTab(binding.tabSekolah.newTab().setText("Sekolah Target"))
        binding.tabSekolah.addOnTabSelectedListener(object :
            com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab) {
                selectedTab = tab.position
                renderTab()
                if (selectedTab == 0) loadSaran() else loadSekolah()
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab) = Unit
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab) {
                if (selectedTab == 0) loadSaran() else loadSekolah()
            }
        })

        binding.btnKirimSaran.visibility =
            if (role() in listOf("Penanggung Jawab Sekolah", "Penanggung Jawab Dapur")) View.VISIBLE else View.GONE
        binding.btnKirimSaran.setOnClickListener { showSaranForm(null) }

        if (savedInstanceState != null) selectedTab = savedInstanceState.getInt("selected_tab", 0)
        binding.tabSekolah.getTabAt(selectedTab)?.select()
        if (selectedTab == 0) loadSaran() else loadSekolah()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            if (selectedTab == 0) loadSaran() else loadSekolah()
        }
    }

    private fun renderTab() {
        val current = _binding ?: return
        val isSaran = selectedTab == 0
        current.btnKirimSaran.visibility =
            if (isSaran && role() in listOf("Penanggung Jawab Sekolah", "Penanggung Jawab Dapur")) View.VISIBLE else View.GONE
        current.rvKotakSaran.adapter = if (isSaran) saranAdapter else sekolahAdapter
        current.tvKosongKotakSaran.visibility = View.GONE
        current.tvKeteranganSaran.text = if (isSaran) {
            "Saran sekolah tersimpan dan dikelola melalui Supabase."
        } else {
            "Daftar sekolah target yang terdaftar pada Supabase."
        }
    }

    private fun loadSaran() {
        val current = _binding ?: return
        if (loadJob?.isActive == true) return
        current.progressKotakSaran.visibility = View.VISIBLE
        current.tvKosongKotakSaran.visibility = View.GONE
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            repository.getSaran(token()).onSuccess { rows ->
                if (_binding == null) return@onSuccess
                saranList.clear()
                saranList.addAll(rows)
                saranAdapter?.submit(saranList)
                current.tvKosongKotakSaran.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                current.tvKosongKotakSaran.text = "Belum ada saran tersimpan di Supabase."
            }.onFailure { error ->
                if (_binding == null) return@onFailure
                current.tvKosongKotakSaran.visibility = View.VISIBLE
                current.tvKosongKotakSaran.text =
                    "Gagal memuat kotak saran: ${error.localizedMessage ?: error.message}"
                toast("Gagal memuat kotak saran: ${error.localizedMessage ?: error.message}")
            }
            current.progressKotakSaran.visibility = View.GONE
        }
    }

    private fun loadSekolah() {
        val current = _binding ?: return
        if (loadJob?.isActive == true) return
        current.progressKotakSaran.visibility = View.VISIBLE
        current.tvKosongKotakSaran.visibility = View.GONE
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            repository.getSekolah(token()).onSuccess { rows ->
                if (_binding == null) return@onSuccess
                val names = rows.mapNotNull(::schoolName).distinct()
                sekolahList.clear()
                sekolahList.addAll(names)
                sekolahAdapter?.submit(sekolahList)
                current.tvKosongKotakSaran.visibility = if (names.isEmpty()) View.VISIBLE else View.GONE
                current.tvKosongKotakSaran.text =
                    "Tidak ditemukan kolom nama sekolah yang dikenali pada tabel mobile.sekolah."
            }.onFailure { error ->
                if (_binding == null) return@onFailure
                current.tvKosongKotakSaran.visibility = View.VISIBLE
                current.tvKosongKotakSaran.text =
                    "Gagal memuat sekolah: ${error.localizedMessage ?: error.message}"
                toast("Gagal memuat sekolah: ${error.localizedMessage ?: error.message}")
            }
            current.progressKotakSaran.visibility = View.GONE
        }
    }

    private fun schoolName(row: JsonObject): String? {
        val keys = listOf("nama_sekolah", "nama", "sekolah")
        return keys.firstNotNullOfOrNull { key ->
            row.get(key)?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() }
        }
    }

    private fun showSaranForm(existing: KotakSaranModel?) {
        if (role() !in listOf("Penanggung Jawab Sekolah", "Penanggung Jawab Dapur")) {
            toast("Hanya Penanggung Jawab Sekolah yang dapat mengirim saran.")
            return
        }
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val schoolInput = EditText(requireContext()).apply {
            hint = "Nama sekolah"
            setSingleLine(true)
            setText(existing?.sekolah.orEmpty())
        }
        val suggestionInput = EditText(requireContext()).apply {
            hint = "Tuliskan saran"
            minLines = 3
            maxLines = 5
            gravity = android.view.Gravity.TOP
            setText(existing?.saran.orEmpty())
        }
        form.addView(TextView(requireContext()).apply {
            text = "Nama Sekolah"
            setTextColor(requireContext().getColor(R.color.primary_navy))
            textSize = 13f
        })
        form.addView(schoolInput)
        form.addView(TextView(requireContext()).apply {
            text = "Isi Saran"
            setPadding(0, dp(12), 0, 0)
            setTextColor(requireContext().getColor(R.color.primary_navy))
            textSize = 13f
        })
        form.addView(suggestionInput)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Kirim Saran Sekolah" else "Edit Saran")
            .setView(form)
            .setNegativeButton("Batal", null)
            .setPositiveButton(if (existing == null) "Kirim" else "Simpan", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val school = schoolInput.text.toString().trim()
                val message = suggestionInput.text.toString().trim()
                if (school.isBlank() || message.isBlank()) {
                    toast("Nama sekolah dan isi saran wajib diisi.")
                    return@setOnClickListener
                }
                val uid = userId()
                if (uid.isNullOrBlank()) {
                    toast("ID pengguna Supabase tidak ditemukan. Logout lalu login kembali.")
                    return@setOnClickListener
                }
                dialog.dismiss()
                saveSaran(existing, school, message, uid)
            }
        }
        dialog.show()
    }

    private fun saveSaran(existing: KotakSaranModel?, school: String, message: String, uid: String) {
        val currentRole = role()
        val userName = preferences().getString("username", null)
        val model = KotakSaranModel(
            id = existing?.id,
            sekolah = school,
            saran = message,
            userId = existing?.userId ?: uid,
            namaPengirim = existing?.namaPengirim ?: userName,
            rolePengirim = existing?.rolePengirim ?: currentRole,
            status = existing?.status ?: "Dikirim"
        )
        viewLifecycleOwner.lifecycleScope.launch {
            val result = if (existing?.id == null) {
                repository.insertSaran(token(), model)
            } else {
                repository.updateSaran(token(), existing.id, model)
            }
            result.onSuccess {
                toast(if (existing == null) "Saran berhasil dikirim." else "Saran berhasil diperbarui.")
                loadSaran()
            }.onFailure { error ->
                toast("Gagal menyimpan saran: ${error.localizedMessage ?: error.message}")
            }
        }
    }

    private fun confirmDelete(item: KotakSaranModel) {
        val id = item.id ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Saran")
            .setMessage("Hapus saran dari ${item.sekolah ?: "sekolah ini"}?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteSaran(token(), id).onSuccess {
                        toast("Saran berhasil dihapus.")
                        loadSaran()
                    }.onFailure { error ->
                        toast("Gagal menghapus saran: ${error.localizedMessage ?: error.message}")
                    }
                }
            }.show()
    }

    private fun showStatusOptions(item: KotakSaranModel) {
        val id = item.id ?: return
        val statuses = arrayOf("Diterima", "Diproses", "Selesai")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tindak Lanjut Saran")
            .setItems(statuses) { _, which ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.updateSaran(token(), id, KotakSaranModel(status = statuses[which]))
                        .onSuccess {
                            toast("Status saran diperbarui.")
                            loadSaran()
                        }.onFailure { error ->
                            toast("Gagal memperbarui status: ${error.localizedMessage ?: error.message}")
                        }
                }
            }.show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) {
        if (_binding != null) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_tab", selectedTab)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        loadJob?.cancel()
        loadJob = null
        saranAdapter = null
        sekolahAdapter = null
        _binding = null
        super.onDestroyView()
    }

    private inner class SaranAdapter(
        private val onEdit: (KotakSaranModel) -> Unit,
        private val onDelete: (KotakSaranModel) -> Unit,
        private val onStatus: (KotakSaranModel) -> Unit
    ) : RecyclerView.Adapter<SaranAdapter.Holder>() {

        private val items = mutableListOf<KotakSaranModel>()
        inner class Holder(val root: LinearLayout) : RecyclerView.ViewHolder(root)

        fun submit(rows: List<KotakSaranModel>) {
            items.clear()
            items.addAll(rows)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val root = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(requireContext().getColor(R.color.white))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), requireContext().getColor(R.color.border))
                }
            }
            return Holder(root)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            val isOwner = item.userId == userId()
            val isSchool = role() == "Penanggung Jawab Sekolah"
            val isKitchen = role() == "Penanggung Jawab Dapur"
            holder.root.removeAllViews()
            holder.root.addView(TextView(requireContext()).apply {
                text = item.sekolah ?: "Sekolah tidak diketahui"
                textSize = 15f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(requireContext().getColor(R.color.primary_navy))
            })
            holder.root.addView(TextView(requireContext()).apply {
                text = "Pengirim: ${item.namaPengirim ?: "Pengguna"} • ${item.createdAt.orEmpty()}"
                textSize = 11f
                setTextColor(requireContext().getColor(R.color.text_body))
                setPadding(0, dp(4), 0, 0)
            })
            holder.root.addView(TextView(requireContext()).apply {
                text = item.saran ?: "Saran kosong"
                textSize = 13f
                setTextColor(requireContext().getColor(R.color.text_body))
                setPadding(0, dp(10), 0, 0)
            })
            holder.root.addView(TextView(requireContext()).apply {
                text = "Status: ${item.status ?: "Dikirim"}"
                textSize = 12f
                setTextColor(requireContext().getColor(R.color.primary_blue))
                setPadding(0, dp(8), 0, 0)
            })
            val actions = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.END
            }
            if (isKitchen || (isSchool && isOwner && (item.status == "Dikirim" || item.status.isNullOrBlank()))) {
                actions.addView(MaterialButton(requireContext()).apply {
                    text = "Edit"
                    textSize = 11f
                    setOnClickListener { onEdit(item) }
                })
                actions.addView(MaterialButton(requireContext()).apply {
                    text = "Hapus"
                    textSize = 11f
                    setTextColor(android.graphics.Color.RED)
                    setOnClickListener { onDelete(item) }
                })
            }
            if (isKitchen) {
                actions.addView(MaterialButton(requireContext()).apply {
                    text = "Tindak Lanjuti"
                    textSize = 11f
                    setOnClickListener { onStatus(item) }
                })
            }
            if (actions.childCount > 0) holder.root.addView(actions)
            holder.root.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }

        override fun getItemCount(): Int = items.size
    }

    private inner class SekolahAdapter : RecyclerView.Adapter<SekolahAdapter.Holder>() {
        private val items = mutableListOf<String>()
        inner class Holder(val text: TextView) : RecyclerView.ViewHolder(text)
        fun submit(rows: List<String>) {
            items.clear()
            items.addAll(rows)
            notifyDataSetChanged()
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val text = TextView(parent.context).apply {
                textSize = 14f
                setTextColor(requireContext().getColor(R.color.primary_navy))
                setPadding(dp(16), dp(18), dp(16), dp(18))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(requireContext().getColor(R.color.white))
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), requireContext().getColor(R.color.border))
                }
            }
            return Holder(text)
        }
        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.text.text = items[position]
            holder.text.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        override fun getItemCount(): Int = items.size
    }
}
