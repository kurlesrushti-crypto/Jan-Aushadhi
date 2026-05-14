package com.example.janaushadhifinder

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.janaushadhifinder.databinding.FragmentSearchBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.*
import org.json.JSONArray
import java.nio.charset.Charset

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: MedicineViewModel by activityViewModels()
    private lateinit var adapter: MedicineAdapter
    private val allMedicines = mutableListOf<Medicine>()
    private var searchJob: Job? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadMedicinesFromJson()

        adapter = MedicineAdapter(
            allMedicines,
            onAddToSavings = { medicine ->
                viewModel.saveMedicine(medicine, isRefill = false)
                Toast.makeText(requireContext(), "${medicine.brandName} saved to Savings Hub", Toast.LENGTH_SHORT).show()
            },
            onAddToRefill = { medicine ->
                viewModel.saveMedicine(medicine, isRefill = true)
                Toast.makeText(requireContext(), "${medicine.brandName} added to Refill List (Long Click)", Toast.LENGTH_SHORT).show()
            },
            onStockCheck = { medicine ->
                val status = listOf("HIGH ON STOCK", "LOW STOCK AVAILABLE", "OUT OF STOCK").random()
                val color = when(status) {
                    "HIGH ON STOCK" -> "#22C55E"
                    "LOW STOCK AVAILABLE" -> "#F59E0B"
                    else -> "#EF4444"
                }
                Snackbar.make(binding.root, "${medicine.brandName}: $status", Snackbar.LENGTH_LONG)
                    .setBackgroundTint(android.graphics.Color.parseColor("#1E293B"))
                    .setTextColor(android.graphics.Color.parseColor(color))
                    .show()
            }
        )
        
        binding.recyclerViewMedicines.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewMedicines.adapter = adapter

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                performSearch(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun performSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(300)
            val filteredList = withContext(Dispatchers.Default) {
                viewModel.performFuzzySearch(query, allMedicines)
            }
            adapter.updateList(filteredList)
        }
    }

    private fun loadMedicinesFromJson() {
        if (allMedicines.isNotEmpty()) return
        try {
            val inputStream = requireContext().assets.open("medicines.json")
            val size = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            
            val jsonString = String(buffer, Charset.defaultCharset())
            val jsonArray = JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                allMedicines.add(
                    Medicine(
                        id = jsonObject.getInt("id"),
                        brandName = jsonObject.getString("brandName"),
                        genericName = jsonObject.getString("genericName"),
                        brandPrice = jsonObject.getDouble("brandPrice"),
                        genericPrice = jsonObject.getDouble("genericPrice"),
                        category = jsonObject.getString("category")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
