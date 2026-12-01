package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class UserModel(
    @SerializedName("id") val id: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName(value = "nama_lengkap", alternate = ["nama"]) val nama: String? = null,
    @SerializedName(value = "no_handphone", alternate = ["handphone", "telepon", "no_telepon"]) val handphone: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
