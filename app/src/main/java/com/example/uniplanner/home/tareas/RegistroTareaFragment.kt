package com.example.uniplanner.home.tareas

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.uniplanner.databinding.FragmentRegistroTareaBinding
import com.example.uniplanner.home.HomeViewModel

class RegistroTareaFragment : Fragment() {
    private var _binding: FragmentRegistroTareaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by activityViewModels()
    private var esPremium = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegistroTareaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.isPremiumUser.observe(viewLifecycleOwner) { premium ->
            esPremium = premium
            if (premium) {
                binding.btnTplEquipo.text = "👑 Proyecto Equipo"
                binding.btnTplExamen.text = "👑 Guía Examen"
            } else {
                binding.btnTplEquipo.text = "🔒 Proyecto Equipo"
                binding.btnTplExamen.text = "🔒 Guía Examen"
            }
        }

        // 1. Apuntes Método Cornell (Gratis)
        binding.btnTplCornell.setOnClickListener {
            binding.etRegTitulo.setText("Apunte Cornell: ")
            binding.etRegPriority.setText("Normal")
            binding.etRegDescripcion.setText(
                "[CORNELL]\n" +
                        "CLAVES: Concepto principal | ¿Cómo funciona? | Fórmula clave\n" +
                        "NOTAS: Desarrollo detallado de la clase, ejemplos vistos en pizarrón y definiciones.\n" +
                        "RESUMEN: Síntesis en 2 líneas de lo más importante del tema."
            )
            Toast.makeText(requireContext(), "Plantilla Método Cornell lista", Toast.LENGTH_SHORT).show()
        }

        // 2. Control de Lectura (Gratis)
        binding.btnTplLectura.setOnClickListener {
            binding.etRegTitulo.setText("Ficha de Lectura: ")
            binding.etRegPriority.setText("Normal")
            binding.etRegDescripcion.setText(
                "[LECTURA]\n" +
                        "AUTOR: Nombre del autor / Capítulo\n" +
                        "TESIS: Idea principal que defiende el texto\n" +
                        "ARGUMENTOS: 1) Primer punto clave  2) Segundo punto clave\n" +
                        "CITA: «Escribe aquí una frase textual destacada»"
            )
            Toast.makeText(requireContext(), "Plantilla Control de Lectura lista", Toast.LENGTH_SHORT).show()
        }

        // 3. Proyecto en Equipo con Checklist Interactivo (Premium)
        binding.btnTplEquipo.setOnClickListener {
            if (esPremium) {
                binding.etRegTitulo.setText("Proyecto Equipo: ")
                binding.etRegPriority.setText("Alta")
                binding.etRegDescripcion.setText(
                    "[CHECKLIST]\n" +
                            "[ ] Definir alcance y repartir temas del equipo\n" +
                            "[ ] Investigar marco teórico y referencias APA\n" +
                            "[ ] Armar prototipo / presentación en diapositivas\n" +
                            "[ ] Revisión final y entrega en plataforma"
                )
                Toast.makeText(requireContext(), "Plantilla Checklist de Equipo lista 👑", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Plantilla exclusiva Premium ($49/mes). Actívala en tu Perfil.", Toast.LENGTH_LONG).show()
            }
        }

        // 4. Guía de Estudio para Examen con Checklist Interactivo (Premium)
        binding.btnTplExamen.setOnClickListener {
            if (esPremium) {
                binding.etRegTitulo.setText("Guía Examen Parcial: ")
                binding.etRegPriority.setText("Alta")
                binding.etRegDescripcion.setText(
                    "[CHECKLIST]\n" +
                            "[ ] Repasar apuntes de las unidades 1 y 2\n" +
                            "[ ] Hacer formulario / mapa mental de conceptos\n" +
                            "[ ] Resolver guía de ejercicios prácticos\n" +
                            "[ ] Simulacro de examen cronometrado"
                )
                Toast.makeText(requireContext(), "Plantilla Guía de Examen lista 👑", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Plantilla exclusiva Premium ($49/mes). Actívala en tu Perfil.", Toast.LENGTH_LONG).show()
            }
        }

        binding.btnGuardarTarea.setOnClickListener {
            val titulo = binding.etRegTitulo.text.toString().trim()
            val materia = binding.etRegMateria.text.toString().trim()
            val fecha = binding.etRegFecha.text.toString().trim()
            val desc = binding.etRegDescripcion.text.toString().trim()
            val priority = binding.etRegPriority.text.toString().trim()

            if (titulo.isNotEmpty() && materia.isNotEmpty() && fecha.isNotEmpty() && priority.isNotEmpty()) {
                viewModel.agregarNuevaTarea(titulo, materia, fecha, desc, priority)
                Toast.makeText(requireContext(), "Guardado exitosamente", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            } else {
                Toast.makeText(requireContext(), "Por favor rellena los campos obligatorios (*)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}