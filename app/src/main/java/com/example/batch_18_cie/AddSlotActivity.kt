package com.example.batch_18_cie

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.DatePicker
import android.widget.EditText
import android.widget.TimePicker
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch
import java.util.Locale

class AddSlotActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_add_slot)
        val dao = SlotDatabase.getDatabase(this).slotDao()

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val actvSubject = findViewById<AutoCompleteTextView>(R.id.actvSubject)
        val etTopic = findViewById<EditText>(R.id.etTopic)
        val cgPriority = findViewById<ChipGroup>(R.id.cgPriority)
        val datePicker = findViewById<DatePicker>(R.id.datePicker)
        val timePicker = findViewById<TimePicker>(R.id.timePicker)
        val btnSave = findViewById<MaterialButton>(R.id.btnSave)

        // Toolbar goes below the status bar, Save button above the nav bar
        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            toolbar.setPadding(0, bars.top, 0, 0)
            v.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        toolbar.setNavigationOnClickListener { finish() }     // back arrow

        // AutoCompleteTextView: subject suggestions
        val subjects = arrayOf("DBMS", "MAD", "BDA", "Deep Learning", "REA", "Maths", "CN", "OS")
        val subAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, subjects)
        actvSubject.setAdapter(subAdapter)
        actvSubject.threshold = 1

        timePicker.setIs24HourView(true)

        val editId = intent.getLongExtra("id", -1L)      // -1 means "add new"
        var editingSlot: Slot? = null                     // the slot being edited (null when adding)

        // New slot: start on the day that was open on the main screen
        val startDate = intent.getStringExtra("date")
        if (startDate != null) {
            val d = startDate.split("-")
            datePicker.updateDate(d[0].toInt(), d[1].toInt() - 1, d[2].toInt())   // month is 0-based
        }

        // Edit mode: load the slot from Room and fill the form
        if (editId != -1L) {
            toolbar.title = "Edit Study Slot"
            btnSave.text = "Update Slot"
            lifecycleScope.launch {
                try {
                    val slot = dao.getSlotById(editId)
                    if (slot != null) {
                        editingSlot = slot
                        actvSubject.setText(slot.subject)
                        etTopic.setText(slot.topic)
                        when (slot.priority) {
                            "High" -> cgPriority.check(R.id.chipHigh)
                            "Low" -> cgPriority.check(R.id.chipLow)
                            else -> cgPriority.check(R.id.chipMedium)
                        }
                        val d = slot.date.split("-")
                        datePicker.updateDate(d[0].toInt(), d[1].toInt() - 1, d[2].toInt())
                        val t = slot.time.split(":")
                        timePicker.hour = t[0].toInt()
                        timePicker.minute = t[1].toInt()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@AddSlotActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnSave.setOnClickListener {
            val subject = clean(actvSubject.text.toString())
            val topic = clean(etTopic.text.toString())
            if (subject.isEmpty() || topic.isEmpty()) {
                Toast.makeText(this, "Enter subject and topic", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val priority = when (cgPriority.checkedChipId) {
                R.id.chipHigh -> "High"
                R.id.chipLow -> "Low"
                else -> "Medium"
            }
            val date = String.format(Locale.US, "%04d-%02d-%02d",
                datePicker.year, datePicker.month + 1, datePicker.dayOfMonth)
            val time = String.format(Locale.US, "%02d:%02d", timePicker.hour, timePicker.minute)

            lifecycleScope.launch {
                try {
                    val old = editingSlot
                    if (old == null) {
                        dao.insert(Slot(subject = subject, topic = topic, priority = priority,
                            date = date, time = time))
                    } else {
                        dao.update(old.copy(subject = subject, topic = topic, priority = priority,
                            date = date, time = time))
                    }
                    Toast.makeText(this@AddSlotActivity, "Slot saved", Toast.LENGTH_SHORT).show()
                    finish()      // back to MainActivity, onResume() refreshes the list
                } catch (e: Exception) {
                    Toast.makeText(this@AddSlotActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun clean(text: String): String = text.trim()
}
