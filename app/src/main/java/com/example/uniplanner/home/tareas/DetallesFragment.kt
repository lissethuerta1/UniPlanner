package com.example.uniplanner.home.tareas

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.uniplanner.core.model.TareaModel
import com.example.uniplanner.databinding.FragmentDetallesBinding
import com.example.uniplanner.home.HomeViewModel
import com.google.firebase.firestore.FirebaseFirestore

class DetallesFragment : Fragment() {
    private val viewModel: HomeViewModel by activityViewModels()

    private var _binding: FragmentDetallesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetallesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tarea = arguments?.getSerializable("item_tarea") as? TareaModel

        tarea?.let {
            binding.tvDetailTitulo.text = it.titulo
            binding.tvDetailMateria.text = it.materia
            binding.tvDetailFecha.text = it.fechaEntrega
            binding.tvDetailPrioridad.text = "Prioridad: ${it.priority}"

            renderizarPlantillaVisual(it)
        }

        binding.btnEliminar.setOnClickListener {
            tarea?.let { tareaSegura ->
                AlertDialog.Builder(requireContext())
                    .setTitle("¿Eliminar Tarea?")
                    .setMessage("Esta acción quitará la actividad de tu UniPlanner de forma permanente.")
                    .setPositiveButton("Eliminar") { dialog, _ ->
                        viewModel.eliminarTareaDeFirebase(tareaSegura.idTarea)
                        Toast.makeText(requireContext(), "Tarea eliminada", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        findNavController().popBackStack()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }

    private fun renderizarPlantillaVisual(tarea: TareaModel) {
        val desc = tarea.descripcion.trim()

        // Ocultamos todas las vistas especiales primero
        binding.tvDetailDescripcion.visibility = View.GONE
        binding.layoutVistaCornell.visibility = View.GONE
        binding.layoutVistaChecklist.visibility = View.GONE
        binding.layoutVistaLectura.visibility = View.GONE

        when {
            desc.startsWith("[CORNELL]") -> {
                binding.tvBadgePlantilla.text = "📝 HOJA MÉTODO CORNELL"
                binding.cardDetailHeader.setCardBackgroundColor(Color.parseColor("#D97706"))
                binding.tvDetailMateria.setTextColor(Color.parseColor("#FEF3C7"))
                binding.tvTituloSeccionDetalle.text = "Cuaderno Estructurado Cornell"
                binding.dividerDetalle.setBackgroundColor(Color.parseColor("#D97706"))

                binding.layoutVistaCornell.visibility = View.VISIBLE
                val lineas = desc.lines()
                val claves = lineas.find { it.startsWith("CLAVES:") }?.removePrefix("CLAVES:")?.trim() ?: ""
                val notas = lineas.find { it.startsWith("NOTAS:") }?.removePrefix("NOTAS:")?.trim() ?: ""
                val resumen = lineas.find { it.startsWith("RESUMEN:") }?.removePrefix("RESUMEN:")?.trim() ?: ""

                binding.tvCornellClaves.text = claves.replace("|", "\n• ").let { "• $it" }
                binding.tvCornellNotas.text = notas
                binding.tvCornellResumen.text = resumen
            }

            desc.startsWith("[CHECKLIST]") -> {
                binding.tvBadgePlantilla.text = "👑 PLANTILLA INTERACTIVA PREMIUM"
                binding.cardDetailHeader.setCardBackgroundColor(Color.parseColor("#6366F1"))
                binding.tvDetailMateria.setTextColor(Color.parseColor("#E0E7FF"))
                binding.tvTituloSeccionDetalle.text = "Lista de Verificación y Avance"
                binding.dividerDetalle.setBackgroundColor(Color.parseColor("#6366F1"))

                binding.layoutVistaChecklist.visibility = View.VISIBLE
                construirChecklistInteractivo(tarea)
            }

            desc.startsWith("[LECTURA]") -> {
                binding.tvBadgePlantilla.text = "📚 FICHA BIBLIOGRÁFICA"
                binding.cardDetailHeader.setCardBackgroundColor(Color.parseColor("#7C3AED"))
                binding.tvDetailMateria.setTextColor(Color.parseColor("#EDE9FE"))
                binding.tvTituloSeccionDetalle.text = "Control de Lectura Universitaria"
                binding.dividerDetalle.setBackgroundColor(Color.parseColor("#7C3AED"))

                binding.layoutVistaLectura.visibility = View.VISIBLE
                val lineas = desc.lines()
                binding.tvLecturaAutor.text = lineas.find { it.startsWith("AUTOR:") } ?: ""
                binding.tvLecturaTesis.text = lineas.find { it.startsWith("TESIS:") } ?: ""
                binding.tvLecturaArgumentos.text = lineas.find { it.startsWith("ARGUMENTOS:") } ?: ""
                binding.tvLecturaCita.text = lineas.find { it.startsWith("CITA:") }?.removePrefix("CITA:")?.trim() ?: ""
            }

            else -> {
                binding.tvBadgePlantilla.text = "ACTIVIDAD ESCOLAR"
                binding.tvDetailDescripcion.visibility = View.VISIBLE
                binding.tvDetailDescripcion.text = desc
            }
        }
    }

    private fun construirChecklistInteractivo(tarea: TareaModel) {
        val contenedor = binding.contenedorCheckboxes
        contenedor.removeAllViews()

        val items = tarea.descripcion.lines()
            .drop(1) // Ignoramos "[CHECKLIST]"
            .filter { it.isNotBlank() }
            .toMutableList()

        fun actualizarProgreso() {
            val total = items.size
            val marcados = items.count { it.startsWith("[x]") }
            val porcentaje = if (total > 0) (marcados * 100) / total else 0
            binding.pbChecklist.progress = porcentaje
            binding.tvChecklistPorcentaje.text = "$porcentaje% ($marcados/$total)"
        }

        items.forEachIndexed { index, linea ->
            val estaMarcado = linea.startsWith("[x]")
            val textoLimpio = linea.removePrefix("[x]").removePrefix("[ ]").trim()

            val checkBox = CheckBox(requireContext()).apply {
                text = textoLimpio
                isChecked = estaMarcado
                textSize = 15f
                setPadding(8, 16, 8, 16)
                if (estaMarcado) {
                    paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    setTextColor(Color.parseColor("#94A3B8"))
                } else {
                    setTextColor(Color.parseColor("#1E293B"))
                }

                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                        setTextColor(Color.parseColor("#94A3B8"))
                        items[index] = "[x] $textoLimpio"
                    } else {
                        paintFlags = paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                        setTextColor(Color.parseColor("#1E293B"))
                        items[index] = "[ ] $textoLimpio"
                    }
                    actualizarProgreso()

                    // Guardar progreso en Firestore en tiempo real
                    val nuevaDescripcion = "[CHECKLIST]\n" + items.joinToString("\n")
                    tarea.descripcion = nuevaDescripcion
                    if (tarea.idTarea.isNotEmpty()) {
                        FirebaseFirestore.getInstance()
                            .collection("tareas")
                            .document(tarea.idTarea)
                            .update("descripcion", nuevaDescripcion)
                    }
                }
            }
            contenedor.addView(checkBox)
        }

        actualizarProgreso()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}