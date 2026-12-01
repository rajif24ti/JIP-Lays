package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class MenuGiziModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("produksi_id") val produksiId: Long? = null,
    @SerializedName("nama_menu") val namaMenu: String? = null,
    @SerializedName("energi") val energi: Double? = null,
    @SerializedName("protein") val protein: Double? = null,
    @SerializedName("karbohidrat") val karbohidrat: Double? = null,
    @SerializedName("lemak") val lemak: Double? = null,
    @SerializedName("serat") val serat: Double? = null,
    @SerializedName("kalsium") val kalsium: Double? = null,
    @SerializedName("zat_besi") val zatBesi: Double? = null,
    @SerializedName("catatan") val catatan: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
