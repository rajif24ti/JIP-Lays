package com.example.jip_lays.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.example.jip_lays.R
import com.example.jip_lays.data.model.ProduksiModel
import com.example.jip_lays.databinding.BottomSheetProduksiDetailBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class ProduksiDetailBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetProduksiDetailBinding? = null
    private val binding get() = _binding!!
    private var itemProduksi: ProduksiModel? = null

    companion object {
        fun newInstance(item: ProduksiModel): ProduksiDetailBottomSheet {
            val fragment = ProduksiDetailBottomSheet()
            fragment.itemProduksi = item
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetProduksiDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val item = itemProduksi ?: return

        binding.tvBottomSheetMenuName.text = item.menu
        binding.tvBottomSheetInfo.text = "Tanggal: ${item.tanggal} • ${item.porsi} Porsi"
        binding.tvBottomSheetStatus.text = "Status: ${item.status}"

        val gizi = item.gizi
        fun fmt(num: Double?): String {
            if (num == null) return "-"
            return if (num % 1.0 == 0.0) num.toLong().toString() else num.toString()
        }
        val energiStr = fmt(gizi?.energi)
        val proteinStr = fmt(gizi?.protein)
        val karboStr = fmt(gizi?.karbohidrat)
        val lemakStr = fmt(gizi?.lemak)
        val catatanStr = gizi?.catatan?.takeIf { it.isNotBlank() } ?: "-"

        binding.tvBottomSheetNutrisi.text =
            "Energi: $energiStr kkal • Protein: $proteinStr g • Karbo: $karboStr g • Lemak: $lemakStr g\nCatatan: $catatanStr"

        val sekolahText = item.sekolahTujuan.orEmpty()
            .joinToString("\n") { "• ${it.sekolah}: ${it.porsi} porsi" }
            .ifBlank { "Belum ada alokasi sekolah penerima." }
        binding.tvBottomSheetSekolah.text = sekolahText

        if (!item.gambarUrl.isNullOrBlank()) {
            Glide.with(this)
                .load(item.gambarUrl)
                .placeholder(R.drawable.lays)
                .error(R.drawable.lays)
                .into(binding.imgBottomSheetMenu)
        } else {
            binding.imgBottomSheetMenu.setImageResource(R.drawable.lays)
        }

        binding.btnTutupBottomSheet.setOnClickListener {
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
