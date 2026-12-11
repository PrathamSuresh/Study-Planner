package com.example.batch_18_cie

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.launch
import kotlin.random.Random

// Topic Roulette: wheel of the day's topics, spin to pick one to study now
class WheelFragment : Fragment() {

    private var slots: List<Slot> = listOf()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_wheel, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val header = view.findViewById<View>(R.id.wheelHeader)
        val btnClose = view.findViewById<ImageButton>(R.id.btnClose)
        val wheel = view.findViewById<WheelView>(R.id.wheel)
        val cardResult = view.findViewById<MaterialCardView>(R.id.cardResult)
        val tvResult = view.findViewById<TextView>(R.id.tvResult)
        val btnSpin = view.findViewById<MaterialButton>(R.id.btnSpin)

        // Keep the header below the status bar
        val headerTop = header.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, headerTop + bars.top, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(header)

        btnClose.setOnClickListener { parentFragmentManager.popBackStack() }

        // Load the day's topics from Room (date sent by MainActivity in arguments)
        val date = arguments?.getString("date") ?: ""
        btnSpin.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dao = SlotDatabase.getDatabase(requireContext()).slotDao()
                val day = dao.getSlotsForDate(date)
                val pending = day.filter { !it.done }
                slots = if (pending.isNotEmpty()) pending else day     // prefer topics not done yet
                if (slots.isEmpty()) {
                    tvResult.text = "No slots for this day.\nAdd some topics first."
                } else {
                    wheel.setItems(slots.map { it.topic })
                    tvResult.text = "${slots.size} topics on the wheel. Tap SPIN!"
                    btnSpin.isEnabled = true
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        btnSpin.setOnClickListener {
            btnSpin.isEnabled = false
            tvResult.text = "Spinning..."
            // 5 full turns + a random angle, slowing down at the end
            val extra = 360f * 5 + Random.nextInt(360)
            wheel.animate()
                .rotation(wheel.rotation + extra)
                .setDuration(4000)
                .setInterpolator(DecelerateInterpolator(2f))
                .withEndAction {
                    if (!isAdded) return@withEndAction      // fragment was closed mid-spin
                    val chosen = slots[wheel.indexAtPointer()]
                    tvResult.text = "Study now: ${chosen.topic}\n${chosen.subject}  |  ${chosen.priority} priority"
                    cardResult.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.slide_up))
                    btnSpin.text = "SPIN AGAIN"
                    btnSpin.isEnabled = true
                }
                .start()
        }
    }
}
