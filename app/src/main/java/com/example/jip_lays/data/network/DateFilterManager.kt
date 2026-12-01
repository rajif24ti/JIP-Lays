package com.example.jip_lays.data.network

import android.app.DatePickerDialog
import android.content.Context
import com.example.jip_lays.databinding.LayoutDateFilterBarBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DateFilterManager(
    private val binding: LayoutDateFilterBarBinding,
    private val onDateSelected: (isoDate: String, displayDate: String) -> Unit
) {
    private val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))

    val isoDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(calendar.time)

    val displayDate: String
        get() = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(calendar.time)

    init {
        updateUi()
        binding.btnDatePrev.setOnClickListener {
            calendar.add(Calendar.DAY_OF_MONTH, -1)
            updateUi()
        }
        binding.btnDateNext.setOnClickListener {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
            updateUi()
        }
        binding.btnDateToday.setOnClickListener {
            calendar.time = Date()
            updateUi()
        }
        binding.btnDateSelect.setOnClickListener { context ->
            showDatePickerDialog(context.context)
        }
    }

    fun setDate(dateIsoString: String) {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            }.parse(dateIsoString)?.let { calendar.time = it }
        }
        updateUi()
    }

    private fun updateUi() {
        binding.btnDateSelect.text = displayDate
        onDateSelected(isoDate, displayDate)
    }

    private fun showDatePickerDialog(context: Context) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                updateUi()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}
