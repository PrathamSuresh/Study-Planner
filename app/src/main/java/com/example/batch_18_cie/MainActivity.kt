package com.example.batch_18_cie

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        var themeJustChanged = false     // true while switching light/dark, so the new screen fades in
    }

    private lateinit var sp: SharedPreferences      // only settings: name, remember, hideDone, darkMode, sortBy
    private lateinit var dao: SlotDao               // all study slots live in Room
    private lateinit var tvDate: TextView
    private lateinit var tvDayTag: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvPercent: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var progressBar: LinearProgressIndicator
    private lateinit var swHide: MaterialSwitch
    private lateinit var adapter: SlotAdapter

    private val cal = Calendar.getInstance()                                   // day being shown
    private val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)            // how dates are stored
    private val showFmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_main)

        sp = getSharedPreferences("planner", MODE_PRIVATE)
        dao = SlotDatabase.getDatabase(this).slotDao()

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)               // toolbar now shows our options menu
        val tvHello = findViewById<TextView>(R.id.tvHello)
        tvDate = findViewById(R.id.tvDate)
        tvDayTag = findViewById(R.id.tvDayTag)
        tvProgress = findViewById(R.id.tvProgress)
        tvPercent = findViewById(R.id.tvPercent)
        tvEmpty = findViewById(R.id.tvEmpty)
        progressBar = findViewById(R.id.progressBar)
        swHide = findViewById(R.id.swHide)
        val btnPrev = findViewById<ImageButton>(R.id.btnPrev)
        val btnNext = findViewById<ImageButton>(R.id.btnNext)
        val btnAdd = findViewById<ExtendedFloatingActionButton>(R.id.btnAdd)
        val rvSlots = findViewById<RecyclerView>(R.id.rvSlots)

        // Push the header below the status bar and the screen above the nav bar
        val root = findViewById<View>(R.id.root)
        val header = findViewById<View>(R.id.header)
        val headerTop = header.paddingTop

        // Smooth light/dark switch: the recreated screen fades in
        if (themeJustChanged) {
            themeJustChanged = false
            root.alpha = 0f
            root.animate().alpha(1f).setDuration(400).start()
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            header.setPadding(header.paddingLeft, headerTop + bars.top, header.paddingRight, header.paddingBottom)
            v.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        // Greet by name (sent from NameActivity with putExtra)
        val name = intent.getStringExtra("name") ?: "there"
        tvHello.text = "Hello, $name!"
        tvHello.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_in))

        btnPrev.setOnClickListener { cal.add(Calendar.DAY_OF_MONTH, -1); refresh() }
        btnNext.setOnClickListener { cal.add(Calendar.DAY_OF_MONTH, 1); refresh() }

        // Switch: remember "hide completed" choice in SharedPreferences
        swHide.isChecked = sp.getBoolean("hideDone", false)
        swHide.setOnCheckedChangeListener { _, isChecked ->
            sp.edit().putBoolean("hideDone", isChecked).commit()
            refresh()
        }

        adapter = SlotAdapter(listOf(),
            { slot, isChecked, row -> toggleDone(slot, isChecked, row) },
            { slot, anchor -> showPopup(slot, anchor) })
        rvSlots.layoutManager = LinearLayoutManager(this)
        rvSlots.adapter = adapter

        // Shrink the Add button to just the icon while scrolling down
        rvSlots.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0) btnAdd.shrink() else if (dy < 0) btnAdd.extend()
            }
        })

        // Topic Roulette: open WheelFragment on top of this screen
        val btnRoulette = findViewById<MaterialButton>(R.id.btnRoulette)
        btnRoulette.setOnClickListener {
            val fragment = WheelFragment()
            val args = Bundle()
            args.putString("date", keyFmt.format(cal.time))     // spin the topics of the day on screen
            fragment.arguments = args
            supportFragmentManager.beginTransaction()
                .setCustomAnimations(R.anim.slide_up, android.R.anim.fade_out,
                    android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)          // Back button closes the wheel
                .commit()
        }

        btnAdd.setOnClickListener {
            val i = Intent(this, AddSlotActivity::class.java)
            i.putExtra("date", keyFmt.format(cal.time))     // new slot defaults to the day on screen
            startActivity(i)
        }
    }

    // Called every time we come back from AddSlotActivity, so the list is always fresh
    override fun onResume() {
        super.onResume()
        refresh()
    }

    // Reads the day's slots from Room (sorted in the query) and updates the screen
    private fun refresh() {
        val key = keyFmt.format(cal.time)
        tvDate.text = showFmt.format(cal.time)

        // TODAY / TOMORROW / YESTERDAY tag above the date
        val c = Calendar.getInstance()
        val today = keyFmt.format(c.time)
        c.add(Calendar.DAY_OF_MONTH, 1)
        val tomorrow = keyFmt.format(c.time)
        c.add(Calendar.DAY_OF_MONTH, -2)
        val yesterday = keyFmt.format(c.time)
        tvDayTag.text = when (key) {
            today -> "TODAY"
            tomorrow -> "TOMORROW"
            yesterday -> "YESTERDAY"
            else -> "PLANNER"
        }

        lifecycleScope.launch {
            try {
                // Sort choice from the options menu (default: priority)
                val day = if (sp.getString("sortBy", "priority") == "time") dao.getSlotsForDate(key)
                          else dao.getSlotsForDateByPriority(key)
                val done = day.count { it.done }

                // Own feature: daily progress tracker
                if (day.isEmpty()) {
                    tvProgress.text = "No slots planned"
                    tvPercent.text = "0%"
                    progressBar.max = 1
                    progressBar.setProgressCompat(0, true)
                } else {
                    tvProgress.text = "Completed $done of ${day.size}"
                    tvPercent.text = "${done * 100 / day.size}%"
                    progressBar.max = day.size
                    progressBar.setProgressCompat(done, true)
                }

                val shown = if (swHide.isChecked) day.filter { !it.done } else day
                adapter.update(shown)

                // Empty state message
                if (shown.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    tvEmpty.text = if (day.isEmpty()) "No slots yet.\nTap Add Slot to plan your day."
                                   else "All done for this day.\nGreat work!"
                } else {
                    tvEmpty.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setDone(slot: Slot, done: Boolean) {
        lifecycleScope.launch {
            try {
                dao.update(slot.copy(done = done))     // copy = same slot with done changed
                refresh()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun toggleDone(slot: Slot, isChecked: Boolean, row: View) {
        if (isChecked) {
            val anim = AnimationUtils.loadAnimation(this, R.anim.done_anim)
            anim.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation?) {}
                override fun onAnimationRepeat(animation: Animation?) {}
                override fun onAnimationEnd(animation: Animation?) {
                    setDone(slot, true)     // save after the animation finishes
                }
            })
            row.startAnimation(anim)
            Toast.makeText(this, "Well done! ${slot.subject} completed", Toast.LENGTH_SHORT).show()
        } else {
            setDone(slot, false)
        }
    }

    private fun showPopup(slot: Slot, anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.slot_popup, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.itemEdit -> {
                    val i = Intent(this, AddSlotActivity::class.java)
                    i.putExtra("id", slot.id)
                    startActivity(i)
                }
                R.id.itemDelete -> confirmDelete(slot)
                R.id.itemPostpone -> postpone(slot)
            }
            true
        }
        popup.show()
    }

    private fun confirmDelete(slot: Slot) {
        AlertDialog.Builder(this)
            .setTitle("Delete slot")
            .setMessage("Delete ${slot.subject} at ${slot.time}?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        dao.delete(slot)
                        refresh()
                        Toast.makeText(this@MainActivity, "Slot deleted", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show()
    }

    private fun postpone(slot: Slot) {
        val c = Calendar.getInstance()
        c.time = keyFmt.parse(slot.date)!!
        c.add(Calendar.DAY_OF_MONTH, 1)
        val newDate = keyFmt.format(c.time)
        lifecycleScope.launch {
            try {
                dao.update(slot.copy(date = newDate, done = false))
                refresh()
                Toast.makeText(this@MainActivity, "${slot.subject} moved to tomorrow", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Options menu (top bar)
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)

        // Tick the current sort option
        if (sp.getString("sortBy", "priority") == "time") menu.findItem(R.id.itemSortTime).isChecked = true
        else menu.findItem(R.id.itemSortPriority).isChecked = true

        // Dark mode switch lives inside the toolbar (menu item with an actionLayout)
        val swDark = menu.findItem(R.id.itemDarkMode).actionView!!.findViewById<MaterialSwitch>(R.id.swDarkMode)
        swDark.isChecked = sp.getBoolean("darkMode", false)
        swDark.setOnCheckedChangeListener { _, isChecked ->
            sp.edit().putBoolean("darkMode", isChecked).commit()
            themeJustChanged = true
            // Fade the screen out first, then switch. Android recreates the screen
            // with values-night colours (black) or normal values (white); it then fades back in.
            findViewById<View>(R.id.root).animate().alpha(0f).setDuration(250).withEndAction {
                if (isChecked) AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                else AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }.start()
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.itemShare -> sharePlan()
            R.id.itemToday -> { cal.time = Date(); refresh() }
            R.id.itemSortPriority -> {
                sp.edit().putString("sortBy", "priority").commit()
                item.isChecked = true
                refresh()
            }
            R.id.itemSortTime -> {
                sp.edit().putString("sortBy", "time").commit()
                item.isChecked = true
                refresh()
            }
            R.id.itemChangeName -> {
                sp.edit().remove("name").putBoolean("remember", false).commit()
                startActivity(Intent(this, NameActivity::class.java))
                finish()
            }
        }
        return super.onOptionsItemSelected(item)
    }

    // Implicit intent: share the day's plan with any app (WhatsApp, Gmail, ...)
    private fun sharePlan() {
        val key = keyFmt.format(cal.time)
        lifecycleScope.launch {
            try {
                val day = dao.getSlotsForDate(key)
                if (day.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Nothing to share for this day", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val sb = StringBuilder()
                sb.append("My study plan for ${tvDate.text}\n\n")
                for (s in day) {
                    val mark = if (s.done) "[done]" else "[ ]"
                    sb.append("$mark ${s.time}  ${s.subject} - ${s.topic} (${s.priority})\n")
                }
                val i = Intent(Intent.ACTION_SEND)
                i.type = "text/plain"
                i.putExtra(Intent.EXTRA_TEXT, sb.toString())
                startActivity(Intent.createChooser(i, "Share plan via"))
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
