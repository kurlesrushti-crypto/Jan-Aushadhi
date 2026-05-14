package com.example.janaushadhifinder

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.janaushadhifinder.databinding.DialogAddReminderBinding
import com.example.janaushadhifinder.databinding.FragmentRefillRemindersBinding
import org.json.JSONArray
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class RefillRemindersFragment : Fragment() {
    private var _binding: FragmentRefillRemindersBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MedicineViewModel by activityViewModels()
    private lateinit var adapter: ReminderAdapter
    private val medicineNames = mutableListOf<String>()

    private val calendar = Calendar.getInstance()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (!isGranted) {
            Toast.makeText(requireContext(), "Permission required for reminders", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRefillRemindersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        checkNotificationPermission()

        adapter = ReminderAdapter(emptyList()) { reminder ->
            viewModel.deleteReminder(reminder)
        }
        
        binding.recyclerViewReminders.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewReminders.adapter = adapter
        
        // Observe user-specific reminders from Room
        viewModel.reminders.observe(viewLifecycleOwner) { reminders ->
            adapter.updateList(reminders)
            if (reminders.isEmpty()) {
                binding.layoutEmptyState.visibility = View.VISIBLE
                binding.recyclerViewReminders.visibility = View.GONE
            } else {
                binding.layoutEmptyState.visibility = View.GONE
                binding.recyclerViewReminders.visibility = View.VISIBLE
            }
        }

        binding.fabAdd.setOnClickListener {
            showAddReminderDialog()
        }
    }

    private fun showAddReminderDialog() {
        val dialogBinding = DialogAddReminderBinding.inflate(layoutInflater)
        
        // Load names directly if not already observed
        val medicines = viewModel.allMedicines.value?.map { it.brandName } ?: emptyList()
        val nameAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, medicines)
        dialogBinding.etMedName.setAdapter(nameAdapter)
        dialogBinding.etMedName.threshold = 1

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .create()

        // Make dialog background transparent to see card rounded corners
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        
        // Add entry animation (fade/slide)
        dialog.window?.setWindowAnimations(com.google.android.material.R.style.Animation_Design_BottomSheetDialog)

        var isDateSelected = false
        var isTimeSelected = false

        dialogBinding.btnPickDate.setOnClickListener {
            DatePickerDialog(requireContext(), { _, year, month, day ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, day)
                isDateSelected = true
                val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
                dialogBinding.btnPickDate.text = dateStr
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        dialogBinding.btnPickTime.setOnClickListener {
            TimePickerDialog(requireContext(), { _, hour, minute ->
                calendar.set(Calendar.HOUR_OF_DAY, hour)
                calendar.set(Calendar.MINUTE, minute)
                calendar.set(Calendar.SECOND, 0)
                isTimeSelected = true
                val timeStr = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
                dialogBinding.btnPickTime.text = timeStr
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
        }

        dialogBinding.btnSave.setOnClickListener { view ->
            // Scale animation
            view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
            }.start()

            val name = dialogBinding.etMedName.text.toString()
            if (name.isNotEmpty() && isDateSelected && isTimeSelected) {
                if (calendar.timeInMillis < System.currentTimeMillis()) {
                    Toast.makeText(requireContext(), "Pick a future time", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val formattedDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.time)
                val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", 
                    calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE))
                
                viewModel.addReminder(name, calendar.timeInMillis, formattedDate, formattedTime)
                dialog.dismiss()
                Toast.makeText(requireContext(), "Reminder scheduled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
