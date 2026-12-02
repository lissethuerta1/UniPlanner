package com.example.uniplanner.finanzas

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uniplanner.databinding.FragmentFinanzasBinding
import com.example.uniplanner.home.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FinanzasFragment : Fragment() {

    private var _binding: FragmentFinanzasBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by activityViewModels()
    private lateinit var adapter: GastosAdapter

    private var presupuestoActual = 1000.0
    private var totalGastadoActual = 0.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFinanzasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarSpinner()
        configurarRecyclerView()
        observarDatos()
        configurarBotones()

        viewModel.cargarFinanzas()
    }

    private fun configurarSpinner() {
        val categorias = listOf("Comida", "Transporte", "Material", "Otros")
        val spinnerAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, categorias)
        binding.spCategoria.adapter = spinnerAdapter
    }

    private fun configurarRecyclerView() {
        adapter = GastosAdapter(emptyList()) { gasto ->
            viewModel.eliminarGasto(gasto.id)
            Toast.makeText(requireContext(), "Gasto eliminado", Toast.LENGTH_SHORT).show()
        }
        binding.rvGastos.layoutManager = LinearLayoutManager(requireContext())
        binding.rvGastos.adapter = adapter
    }

    private fun observarDatos() {
        viewModel.presupuestoTotal.observe(viewLifecycleOwner) { presupuesto ->
            presupuestoActual = presupuesto
            actualizarTarjetasResumen()
        }

        viewModel.listaGastos.observe(viewLifecycleOwner) { gastos ->
            adapter.actualizarLista(gastos)
            totalGastadoActual = gastos.sumOf { it.monto }
            actualizarTarjetasResumen()
        }
    }

    private fun actualizarTarjetasResumen() {
        val restante = presupuestoActual - totalGastadoActual
        binding.tvPresupuestoBase.text = String.format(Locale.US, "Presupuesto: $%.2f", presupuestoActual)
        binding.tvTotalGastado.text = String.format(Locale.US, "Gastado: $%.2f", totalGastadoActual)
        binding.tvRestante.text = String.format(Locale.US, "$%.2f MXN", restante)

        // Cambiar color a rojo si se pasa del presupuesto
        if (restante < 0) {
            binding.tvRestante.setTextColor(Color.parseColor("#D32F2F"))
        } else {
            binding.tvRestante.setTextColor(Color.parseColor("#2E7D32"))
        }
    }

    private fun configurarBotones() {
        binding.btnGuardarGasto.setOnClickListener {
            val concepto = binding.etConcepto.text.toString().trim()
            val montoStr = binding.etMonto.text.toString().trim()
            val categoria = binding.spCategoria.selectedItem.toString()

            if (concepto.isEmpty() || montoStr.isEmpty()) {
                Toast.makeText(requireContext(), "Ingresa concepto y monto", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val monto = montoStr.toDoubleOrNull()
            if (monto == null || monto <= 0) {
                Toast.makeText(requireContext(), "Ingresa un monto válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fechaHoy = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
            viewModel.registrarGasto(concepto, monto, categoria, fechaHoy)

            binding.etConcepto.text?.clear()
            binding.etMonto.text?.clear()
            Toast.makeText(requireContext(), "Gasto registrado", Toast.LENGTH_SHORT).show()
        }

        binding.btnEditarPresupuesto.setOnClickListener {
            mostrarDialogoPresupuesto()
        }
    }

    private fun mostrarDialogoPresupuesto() {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Ej. 1200"
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Presupuesto Semanal (MXN)")
            .setMessage("Ingresa tu límite de gasto:")
            .setView(input)
            .setPositiveButton("Guardar") { _, _ ->
                val nuevo = input.text.toString().toDoubleOrNull()
                if (nuevo != null && nuevo > 0) {
                    viewModel.actualizarPresupuesto(nuevo)
                    Toast.makeText(requireContext(), "Presupuesto actualizado", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}