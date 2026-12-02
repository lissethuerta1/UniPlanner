package com.example.uniplanner.home.tareas

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uniplanner.R
import com.example.uniplanner.core.ResponseService
import com.example.uniplanner.core.model.TareaModel
import com.example.uniplanner.databinding.FragmentTareasBinding
import com.example.uniplanner.home.HomeViewModel
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TareasFragment : Fragment() {
    private var _binding: FragmentTareasBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by activityViewModels()
    private var adapterPendientes: TareasAdapter? = null
    private var adapterCompletadas: TareasAdapter? = null
    private var materiaSeleccionadaActual = "Todas"
    private var esPremium = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTareasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvTareasPendientes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTareasCompletadas.layoutManager = LinearLayoutManager(requireContext())

        binding.fabAddTarea.setOnClickListener {
            findNavController().navigate(R.id.action_tareasFragment_to_registroTareaFragment)
        }

        // Observar estado Premium para desbloquear la 3ra plantilla
        viewModel.isPremiumUser.observe(viewLifecycleOwner) { premium ->
            esPremium = premium
            binding.tvBadgeEvalPremium.text = if (premium) "👑 PREMIUM" else "🔒 PREMIUM"
        }

        // Clics en las 3 portadas de plantillas
        binding.cardNuevaCornell.setOnClickListener {
            abrirEditorPlantilla("cornell")
        }
        binding.cardNuevaPunteada.setOnClickListener {
            abrirEditorPlantilla("punteada")
        }
        binding.cardNuevaEvaluacion.setOnClickListener {
            if (esPremium) {
                abrirEditorPlantilla("evaluacion")
            } else {
                Toast.makeText(
                    requireContext(),
                    "Plantilla exclusiva Premium ($49/mes). Actívala en tu Perfil.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        viewModel.homeDataState.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is ResponseService.Loading -> {}
                is ResponseService.Success -> actualizarVistas()
                is ResponseService.Error -> Toast.makeText(requireContext(), estado.error, Toast.LENGTH_LONG).show()
            }
        }

        cargarNotasDePlantilla()
    }

    private fun abrirEditorPlantilla(tipo: String, notaData: Map<String, Any>? = null, docId: String? = null) {
        val bundle = Bundle().apply {
            putString("tipo_plantilla", tipo)
            if (docId != null && notaData != null) {
                putString("nota_id", docId)
                putString("titulo", notaData["titulo"] as? String ?: "")
                putString("materia", notaData["materia"] as? String ?: "")
                putString("campo1", notaData["campo1"] as? String ?: "")
                putString("campo2", notaData["campo2"] as? String ?: "")
                putString("campo3", notaData["campo3"] as? String ?: "")
                putString("campo4", notaData["campo4"] as? String ?: "")
            }
        }
        findNavController().navigate(R.id.action_tareasFragment_to_plantillaEditorFragment, bundle)
    }

    private fun cargarNotasDePlantilla() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("notas_plantilla")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { result ->
                if (_binding == null) return@addOnSuccessListener
                val contenedor = binding.contenedorNotasGuardadas
                contenedor.removeAllViews()

                if (result.isEmpty) {
                    val tvVacio = TextView(requireContext()).apply {
                        text = "Aún no tienes cuadernos creados. Toca una plantilla arriba para empezar."
                        textSize = 12f
                        setTextColor(Color.parseColor("#94A3B8"))
                        setPadding(4, 4, 4, 8)
                    }
                    contenedor.addView(tvVacio)
                    return@addOnSuccessListener
                }

                for (doc in result.documents) {
                    val data = doc.data ?: continue
                    val tipo = data["tipo"] as? String ?: "cornell"
                    val titulo = data["titulo"] as? String ?: "Nota sin título"
                    val materia = data["materia"] as? String ?: "General"

                    val (icono, colorFondo) = when (tipo) {
                        "punteada" -> "✨ Hoja Punteada" to "#FAF3EB"
                        "evaluacion" -> "👑 Control Notas" to "#FDF2F8"
                        else -> "📝 Cornell" to "#EEF2FF"
                    }

                    val card = MaterialCardView(requireContext()).apply {
                        radius = 36f
                        cardElevation = 2f
                        setCardBackgroundColor(Color.parseColor(colorFondo))
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = 16 }

                        setOnClickListener {
                            abrirEditorPlantilla(tipo, data, doc.id)
                        }
                    }

                    val fila = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(36, 28, 36, 28)
                    }

                    val tvSub = TextView(requireContext()).apply {
                        text = "$icono  •  $materia"
                        textSize = 11f
                        setTextColor(Color.parseColor("#4F46E5"))
                    }

                    val tvTit = TextView(requireContext()).apply {
                        text = titulo
                        textSize = 15f
                        setTextColor(Color.parseColor("#0F172A"))
                        setTypeface(null, android.graphics.Typeface.BOLD)
                    }

                    fila.addView(tvSub)
                    fila.addView(tvTit)
                    card.addView(fila)
                    contenedor.addView(card)
                }
            }
    }

    private fun crearChipsDeMateriasDinamicos() {
        val todasLasTareas = viewModel.listaPendientesGlobal + viewModel.listaCompletadasGlobal
        val materiasUnicas = todasLasTareas.map { it.materia }.distinct().sorted()
        binding.chipGroupMaterias.removeAllViews()
        agregarChipMateria("Todas")
        materiasUnicas.filter { it.isNotEmpty() }.forEach { agregarChipMateria(it) }
    }

    private fun agregarChipMateria(nombre: String) {
        val nuevoChip = com.google.android.material.chip.Chip(requireContext()).apply {
            text = nombre
            isCheckable = true
            isChecked = (materiaSeleccionadaActual == nombre)
            setOnClickListener {
                materiaSeleccionadaActual = nombre
                filtrarYActualizarTareas()
            }
        }
        binding.chipGroupMaterias.addView(nuevoChip)
    }

    private fun filtrarYActualizarTareas() {
        val filtrar: (List<TareaModel>) -> List<TareaModel> = { lista ->
            if (materiaSeleccionadaActual == "Todas") lista
            else lista.filter { it.materia.contains(materiaSeleccionadaActual, ignoreCase = true) }
        }
        val pendientesFiltradas = filtrar(viewModel.listaPendientesGlobal)
        val completadasFiltradas = filtrar(viewModel.listaCompletadasGlobal)

        if (binding.rvTareasPendientes.adapter == null || binding.rvTareasCompletadas.adapter == null) {
            setupAdapters(pendientesFiltradas, completadasFiltradas)
        } else {
            adapterPendientes?.updateList(pendientesFiltradas)
            adapterCompletadas?.updateList(completadasFiltradas)
        }
    }

    private fun setupAdapters(pendientes: List<TareaModel>, completadas: List<TareaModel>) {
        adapterPendientes = TareasAdapter(pendientes.toMutableList(), false,
            onItemClick = { irADetalle(it) },
            onCheckedChange = { tarea ->
                viewModel.listaPendientesGlobal.remove(tarea)
                viewModel.listaCompletadasGlobal.add(tarea)
                actualizarVistas()
            }
        )
        binding.rvTareasPendientes.adapter = adapterPendientes

        adapterCompletadas = TareasAdapter(completadas.toMutableList(), true,
            onItemClick = { irADetalle(it) },
            onCheckedChange = { tarea ->
                viewModel.listaCompletadasGlobal.remove(tarea)
                viewModel.listaPendientesGlobal.add(tarea)
                actualizarVistas()
            }
        )
        binding.rvTareasCompletadas.adapter = adapterCompletadas
    }

    private fun actualizarVistas() {
        crearChipsDeMateriasDinamicos()
        filtrarYActualizarTareas()
        viewModel.actualizarContadorTareas(viewModel.listaPendientesGlobal.size)
    }

    private fun irADetalle(tarea: TareaModel) {
        val bundle = Bundle().apply { putSerializable("item_tarea", tarea) }
        findNavController().navigate(R.id.action_tareasFragment_to_detallesFragment, bundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        adapterPendientes = null
        adapterCompletadas = null
    }
}