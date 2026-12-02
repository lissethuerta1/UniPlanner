package com.example.uniplanner.home.tareas

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.uniplanner.databinding.FragmentPlantillaEditorBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PlantillaEditorFragment : Fragment() {
    private var _binding: FragmentPlantillaEditorBinding? = null
    private val binding get() = _binding!!

    private var tipoPlantilla = "cornell" // "cornell" | "punteada" | "evaluacion"
    private var idNotaExistente: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlantillaEditorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tipoPlantilla = arguments?.getString("tipo_plantilla") ?: "cornell"
        idNotaExistente = arguments?.getString("nota_id")

        configurarVistaPorPlantilla(tipoPlantilla)

        // Si se abrió una nota ya guardada, rellenamos sus campos
        if (!idNotaExistente.isNullOrEmpty()) {
            binding.btnEliminarPlantilla.visibility = View.VISIBLE
            binding.etPlantillaTitulo.setText(arguments?.getString("titulo") ?: "")
            binding.etPlantillaMateria.setText(arguments?.getString("materia") ?: "")

            when (tipoPlantilla) {
                "cornell" -> {
                    binding.etCornellAsunto.setText(arguments?.getString("campo1") ?: "")
                    binding.etCornellClaves.setText(arguments?.getString("campo2") ?: "")
                    binding.etCornellDetalles.setText(arguments?.getString("campo3") ?: "")
                    binding.etCornellResumen.setText(arguments?.getString("campo4") ?: "")
                }
                "punteada" -> {
                    binding.etPunteadaCuerpo.setText(arguments?.getString("campo1") ?: "")
                }
                "evaluacion" -> {
                    binding.etEvalProfesor.setText(arguments?.getString("campo1") ?: "")
                    binding.etEvalRubros.setText(arguments?.getString("campo2") ?: "")
                    binding.etEvalObservaciones.setText(arguments?.getString("campo3") ?: "")
                }
            }
        }

        binding.btnGuardarPlantilla.setOnClickListener { guardarNotaEnFirebase() }
        binding.btnEliminarPlantilla.setOnClickListener { eliminarNota() }
    }

    private fun configurarVistaPorPlantilla(tipo: String) {
        binding.contenedorCornell.visibility = View.GONE
        binding.contenedorPunteada.visibility = View.GONE
        binding.contenedorEvaluacion.visibility = View.GONE

        when (tipo) {
            "cornell" -> {
                binding.tvBadgeTipoPlantilla.text = "📝 APUNTES DE CORNELL"
                binding.cardHeaderPlantilla.setCardBackgroundColor(Color.parseColor("#B4C6FC"))
                binding.contenedorCornell.visibility = View.VISIBLE
            }
            "punteada" -> {
                binding.tvBadgeTipoPlantilla.text = "✨ HOJA PUNTEADA AESTHETIC"
                binding.cardHeaderPlantilla.setCardBackgroundColor(Color.parseColor("#EBD8C3"))
                binding.contenedorPunteada.visibility = View.VISIBLE
            }
            "evaluacion" -> {
                binding.tvBadgeTipoPlantilla.text = "👑 REGISTRO DE CALIFICACIONES / PROYECTO"
                binding.cardHeaderPlantilla.setCardBackgroundColor(Color.parseColor("#FBCFE8"))
                binding.contenedorEvaluacion.visibility = View.VISIBLE
            }
        }
    }

    private fun guardarNotaEnFirebase() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val titulo = binding.etPlantillaTitulo.text.toString().trim()
        val materia = binding.etPlantillaMateria.text.toString().trim().ifEmpty { "General" }

        if (titulo.isEmpty()) {
            Toast.makeText(requireContext(), "Escribe un título para tu nota", Toast.LENGTH_SHORT).show()
            return
        }

        val datos = hashMapOf<String, Any>(
            "userId" to uid,
            "tipo" to tipoPlantilla,
            "titulo" to titulo,
            "materia" to materia,
            "fechaActualizacion" to System.currentTimeMillis()
        )

        when (tipoPlantilla) {
            "cornell" -> {
                datos["campo1"] = binding.etCornellAsunto.text.toString()
                datos["campo2"] = binding.etCornellClaves.text.toString()
                datos["campo3"] = binding.etCornellDetalles.text.toString()
                datos["campo4"] = binding.etCornellResumen.text.toString()
            }
            "punteada" -> {
                datos["campo1"] = binding.etPunteadaCuerpo.text.toString()
            }
            "evaluacion" -> {
                datos["campo1"] = binding.etEvalProfesor.text.toString()
                datos["campo2"] = binding.etEvalRubros.text.toString()
                datos["campo3"] = binding.etEvalObservaciones.text.toString()
            }
        }

        val db = FirebaseFirestore.getInstance().collection("notas_plantilla")
        val tareaGuardado = if (!idNotaExistente.isNullOrEmpty()) {
            db.document(idNotaExistente!!).set(datos)
        } else {
            db.add(datos)
        }

        tareaGuardado.addOnSuccessListener {
            Toast.makeText(requireContext(), "Nota guardada en tu cuaderno", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }.addOnFailureListener {
            Toast.makeText(requireContext(), "Error al guardar: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun eliminarNota() {
        val id = idNotaExistente ?: return
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar nota")
            .setMessage("¿Deseas borrar esta hoja de tu cuaderno?")
            .setPositiveButton("Eliminar") { _, _ ->
                FirebaseFirestore.getInstance().collection("notas_plantilla")
                    .document(id).delete()
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Nota eliminada", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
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