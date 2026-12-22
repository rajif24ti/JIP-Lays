package com.example.jip_lays.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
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
import com.example.jip_lays.data.model.SekolahModel
import com.example.jip_lays.data.repository.KotakSaranRemoteRepository
import com.example.jip_lays.data.repository.SekolahRemoteRepository
import com.example.jip_lays.databinding.FragmentKotakSaranBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class KotakSaranFragment : Fragment() {

    private var _binding: FragmentKotakSaranBinding? = null
    private val binding get() = _binding!!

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
        binding.viewPagerSaran.adapter = KotakSaranPagerAdapter(this)
        TabLayoutMediator(binding.tabSekolah, binding.viewPagerSaran) { tab, position ->
            tab.text = if (position == 0) "Kotak Saran" else "Sekolah Target"
        }.attach()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class KotakSaranPagerAdapter(fragment: Fragment) :
    androidx.viewpager2.adapter.FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> DaftarSaranFragment()
        1 -> DaftarSekolahFragment()
        else -> DaftarSaranFragment()
    }
}

class DaftarSaranFragment : Fragment() {

    private val repository = KotakSaranRemoteRepository()
    private var adapterSaran: SaranAdapter? = null
    private var tvStatus: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (16 * resources.displayMetrics.density).toInt(),
                (12 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt()
            )
        }

        val role = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""

        val btnTambah = MaterialButton(requireContext()).apply {
            text = "+ Kirim Saran Sekolah"
            textSize = 12f
            setTextColor(requireContext().getColor(R.color.white))
            setBackgroundColor(requireContext().getColor(R.color.primary_blue))
            visibility = if (role == "Penanggung Jawab Sekolah") View.VISIBLE else View.GONE
            setOnClickListener { showTambahSaranDialog(null) }
        }
        layout.addView(btnTambah)

        val statusView = TextView(requireContext()).apply {
            textSize = 13f
            setTextColor(requireContext().getColor(R.color.text_body))
            setPadding(0, (12 * resources.displayMetrics.density).toInt(), 0, 0)
            visibility = View.GONE
        }
        tvStatus = statusView
        layout.addView(statusView)

        val recyclerView = RecyclerView(requireContext()).apply {
            layoutManager = LinearLayoutManager(requireContext())
            clipToPadding = false
        }
        layout.addView(recyclerView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ).apply { topMargin = (12 * resources.displayMetrics.density).toInt() })

        adapterSaran = SaranAdapter(
            emptyList(),
            onEditClick = { item -> showTambahSaranDialog(item) },
            onDeleteClick = { item -> confirmDelete(item) }
        )
        recyclerView.adapter = adapterSaran

        return layout
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tvStatus = null
    }

    private fun getToken(): String? =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)

    private fun loadData() {
        viewLifecycleOwner.lifecycleScope.launch {
            repository.getKotakSaran(getToken()).onSuccess { data ->
                adapterSaran?.updateData(data)
                if (data.isEmpty()) {
                    tvStatus?.text = "Belum ada saran dari sekolah."
                    tvStatus?.visibility = View.VISIBLE
                } else {
                    tvStatus?.visibility = View.GONE
                }
            }.onFailure { e ->
                adapterSaran?.updateData(emptyList())
                tvStatus?.text = "Gagal memuat saran: ${e.localizedMessage ?: e.message}"
                tvStatus?.visibility = View.VISIBLE
            }
        }
    }

    private fun showTambahSaranDialog(existing: KotakSaranModel?) {
        val context = requireContext()
        val formLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }
        val actNama = android.widget.AutoCompleteTextView(context).apply {
            hint = "Pilih Nama Sekolah"
            setText(existing?.namaSekolah.orEmpty(), false)
        }
        val actJenjang = android.widget.AutoCompleteTextView(context).apply {
            hint = "Pilih Jenjang Sekolah"
            setText(existing?.jenjang.orEmpty().ifBlank { "Sekolah Dasar (SD)" }, false)
        }
        val etSaran = EditText(context).apply {
            hint = "Isi Saran / Evaluasi"
            setText(existing?.isiSaranTampil().orEmpty())
        }

        val jenjangOptions = listOf("Sekolah Dasar (SD)", "Sekolah Menengah Pertama (SMP)", "Sekolah Menengah Atas (SMA)")
        actJenjang.setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, jenjangOptions))
        actJenjang.setOnClickListener { actJenjang.showDropDown() }

        formLayout.addView(actNama)
        formLayout.addView(actJenjang)
        formLayout.addView(etSaran)

        var sekolahList = emptyList<SekolahModel>()
        lifecycleScope.launch {
            SekolahRemoteRepository().getSekolah(getToken()).onSuccess { list ->
                sekolahList = list
                val schoolNames = if (list.isNotEmpty()) list.map { it.namaSekolah } else listOf(
                    "SD Negeri 001 Pekanbaru",
                    "SD Negeri 002 Pekanbaru",
                    "SD Negeri 003 Pekanbaru",
                    "SMP Negeri 1 Pekanbaru",
                    "SMP Negeri 2 Pekanbaru"
                )
                actNama.setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, schoolNames))
                actNama.setOnClickListener { actNama.showDropDown() }
                actNama.setOnItemClickListener { _, _, pos, _ ->
                    val selected = sekolahList.getOrNull(pos)
                    if (selected != null) {
                        actJenjang.setText(selected.jenjang ?: "Sekolah Dasar (SD)", false)
                    }
                }
            }
        }

        val title = if (existing == null) "Kirim Saran Sekolah" else "Edit Saran Sekolah"
        val btnLabel = if (existing == null) "Kirim" else "Simpan Perubahan"

        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(formLayout)
            .setPositiveButton(btnLabel) { dialog, _ ->
                val nama = actNama.text.toString().trim()
                val jenjang = actJenjang.text.toString().trim()
                val saran = etSaran.text.toString().trim()
                if (nama.isNotBlank() && saran.isNotBlank()) {
                    dialog.dismiss()
                    lifecycleScope.launch {
                        val model = KotakSaranModel(
                            id = existing?.id,
                            namaSekolah = nama,
                            jenjang = if (jenjang.isBlank()) "SD" else jenjang,
                            isiSaran = saran
                        )
                        val res = if (existing?.id == null) {
                            repository.insertKotakSaran(getToken(), model)
                        } else {
                            repository.updateKotakSaran(getToken(), existing.id, model)
                        }
                        res.onSuccess {
                            Toast.makeText(context, if (existing == null) "Saran berhasil dikirim!" else "Saran berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                            loadData()
                        }.onFailure { e ->
                            Toast.makeText(context, "Gagal menyimpan saran: ${e.localizedMessage ?: e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDelete(item: KotakSaranModel) {
        val id = item.id ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Saran")
            .setMessage("Apakah Anda yakin ingin menghapus saran dari ${item.namaSekolah}?")
            .setPositiveButton("Hapus") { dialog, _ ->
                dialog.dismiss()
                lifecycleScope.launch {
                    repository.deleteKotakSaran(getToken(), id).onSuccess {
                        Toast.makeText(requireContext(), "Saran berhasil dihapus!", Toast.LENGTH_SHORT).show()
                        loadData()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}

class DaftarSekolahFragment : Fragment() {

    private val repository = SekolahRemoteRepository()
    private var adapterSekolah: SekolahAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (16 * resources.displayMetrics.density).toInt(),
                (12 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt()
            )
        }

        val role = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""

        val btnTambah = MaterialButton(requireContext()).apply {
            text = "+ Tambah Sekolah Target"
            textSize = 12f
            setTextColor(requireContext().getColor(R.color.white))
            setBackgroundColor(requireContext().getColor(R.color.primary_navy))
            visibility = if (role == "Penanggung Jawab Sekolah") View.VISIBLE else View.GONE
            setOnClickListener { showTambahSekolahDialog(null) }
        }
        layout.addView(btnTambah)

        val recyclerView = RecyclerView(requireContext()).apply {
            layoutManager = LinearLayoutManager(requireContext())
            clipToPadding = false
        }
        layout.addView(recyclerView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.MATCH_PARENT
        ).apply { topMargin = (12 * resources.displayMetrics.density).toInt() })

        adapterSekolah = SekolahAdapter(
            emptyList(),
            onEditClick = { item -> showTambahSekolahDialog(item) },
            onDeleteClick = { item -> confirmDelete(item) }
        )
        recyclerView.adapter = adapterSekolah

        loadData()
        return layout
    }

    private fun getToken(): String? =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("access_token", null)

    private fun loadData() {
        lifecycleScope.launch {
            repository.getSekolah(getToken()).onSuccess { data ->
                adapterSekolah?.updateData(data)
            }.onFailure {
                adapterSekolah?.updateData(emptyList())
            }
        }
    }

    private fun showTambahSekolahDialog(existing: SekolahModel?) {
        val context = requireContext()
        val formLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }
        val etNama = EditText(context).apply {
            hint = "Nama Sekolah"
            setText(existing?.namaSekolah.orEmpty())
        }
        val etJenjang = EditText(context).apply {
            hint = "Jenjang (SD / SMP / SMA)"
            setText(existing?.jenjang.orEmpty())
        }
        val etAlamat = EditText(context).apply {
            hint = "Alamat Sekolah"
            setText(existing?.alamat.orEmpty())
        }
        formLayout.addView(etNama)
        formLayout.addView(etJenjang)
        formLayout.addView(etAlamat)

        val title = if (existing == null) "Tambah Sekolah Target" else "Edit Data Sekolah"
        val btnLabel = if (existing == null) "Simpan" else "Simpan Perubahan"

        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(formLayout)
            .setPositiveButton(btnLabel) { dialog, _ ->
                val nama = etNama.text.toString().trim()
                val jenjang = etJenjang.text.toString().trim()
                val alamat = etAlamat.text.toString().trim()
                if (nama.isNotBlank()) {
                    dialog.dismiss()
                    lifecycleScope.launch {
                        val model = SekolahModel(
                            id = existing?.id,
                            namaSekolah = nama,
                            jenjang = if (jenjang.isBlank()) "SD" else jenjang,
                            alamat = alamat
                        )
                        val res = if (existing?.id == null) {
                            repository.insertSekolah(getToken(), model)
                        } else {
                            repository.updateSekolah(getToken(), existing.id, model)
                        }
                        res.onSuccess {
                            Toast.makeText(context, if (existing == null) "Sekolah berhasil ditambahkan!" else "Sekolah berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                            loadData()
                        }.onFailure { e ->
                            Toast.makeText(context, "Gagal menyimpan sekolah: ${e.localizedMessage ?: e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDelete(item: SekolahModel) {
        val id = item.id ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Sekolah")
            .setMessage("Apakah Anda yakin ingin menghapus data ${item.namaSekolah}?")
            .setPositiveButton("Hapus") { dialog, _ ->
                dialog.dismiss()
                lifecycleScope.launch {
                    repository.deleteSekolah(getToken(), id).onSuccess {
                        Toast.makeText(requireContext(), "Sekolah berhasil dihapus!", Toast.LENGTH_SHORT).show()
                        loadData()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}

private class SaranAdapter(
    private var daftarSaran: List<KotakSaranModel>,
    private val onEditClick: (KotakSaranModel) -> Unit,
    private val onDeleteClick: (KotakSaranModel) -> Unit
) : RecyclerView.Adapter<SaranAdapter.ViewHolder>() {

    fun updateData(newList: List<KotakSaranModel>) {
        this.daftarSaran = newList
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
        val item = daftarSaran[position]
        val context = holder.card.context
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(TextView(context).apply {
            text = item.namaSekolah
            textSize = 16f
            setTextColor(context.getColor(R.color.primary_navy))
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        content.addView(TextView(context).apply {
            text = item.jenjang ?: "Sekolah Dasar (SD)"
            textSize = 12f
            setPadding(0, (4 * resources.displayMetrics.density).toInt(), 0, 0)
            setTextColor(context.getColor(R.color.primary_blue))
        })
        content.addView(TextView(context).apply {
            text = item.isiSaranTampil()
            textSize = 14f
            setPadding(0, (12 * resources.displayMetrics.density).toInt(), 0, 0)
            setTextColor(context.getColor(R.color.text_body))
        })
        val role = context.getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""
        if (item.id != null && role == "Penanggung Jawab Sekolah") {
            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.END
            }
            actions.addView(MaterialButton(context).apply {
                text = "Edit"
                textSize = 11f
                setTextColor(context.getColor(R.color.primary_blue))
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnClickListener { onEditClick(item) }
            })
            actions.addView(MaterialButton(context).apply {
                text = "Hapus"
                textSize = 11f
                setTextColor(android.graphics.Color.rgb(211, 47, 47))
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnClickListener { onDeleteClick(item) }
            })
            content.addView(actions)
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

    override fun getItemCount(): Int = daftarSaran.size
}

private class SekolahAdapter(
    private var daftarSekolah: List<SekolahModel>,
    private val onEditClick: (SekolahModel) -> Unit,
    private val onDeleteClick: (SekolahModel) -> Unit
) : RecyclerView.Adapter<SekolahAdapter.ViewHolder>() {

    fun updateData(newList: List<SekolahModel>) {
        this.daftarSekolah = newList
        notifyDataSetChanged()
    }

    class ViewHolder(val card: MaterialCardView) : RecyclerView.ViewHolder(card)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val card = MaterialCardView(parent.context).apply {
            radius = 14f * resources.displayMetrics.density
            cardElevation = 1f * resources.displayMetrics.density
            strokeWidth = (1 * resources.displayMetrics.density).toInt()
            setStrokeColor(parent.context.getColor(R.color.border))
            setCardBackgroundColor(parent.context.getColor(R.color.white))
            val padding = (16 * resources.displayMetrics.density).toInt()
            setContentPadding(padding, padding, padding, padding)
        }
        return ViewHolder(card)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = daftarSekolah[position]
        val context = holder.card.context
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(TextView(context).apply {
            text = item.namaSekolah
            textSize = 15f
            setTextColor(context.getColor(R.color.primary_navy))
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        content.addView(TextView(context).apply {
            text = "${item.jenjang ?: "SD"} • ${item.alamat ?: "Panam, Pekanbaru"}"
            textSize = 12f
            setPadding(0, (5 * resources.displayMetrics.density).toInt(), 0, 0)
            setTextColor(context.getColor(R.color.text_body))
        })
        val role = context.getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("role", "") ?: ""
        if (item.id != null && role == "Penanggung Jawab Sekolah") {
            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.END
            }
            actions.addView(MaterialButton(context).apply {
                text = "Edit"
                textSize = 11f
                setTextColor(context.getColor(R.color.primary_blue))
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnClickListener { onEditClick(item) }
            })
            actions.addView(MaterialButton(context).apply {
                text = "Hapus"
                textSize = 11f
                setTextColor(android.graphics.Color.rgb(211, 47, 47))
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnClickListener { onDeleteClick(item) }
            })
            content.addView(actions)
        }
        holder.card.removeAllViews()
        holder.card.addView(content)
        holder.card.layoutParams = RecyclerView.LayoutParams(
            RecyclerView.LayoutParams.MATCH_PARENT,
            RecyclerView.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = (10 * context.resources.displayMetrics.density).toInt()
        }
    }

    override fun getItemCount(): Int = daftarSekolah.size
}
