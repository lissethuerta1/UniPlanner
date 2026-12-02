package com.example.uniplanner.home.dashboard

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.uniplanner.core.ResponseService
import com.example.uniplanner.databinding.FragmentDashboardBinding
import com.example.uniplanner.home.HomeViewModel
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment() {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by activityViewModels()

    private val frasesMotivadoras = listOf(
        "«El éxito académico es la suma de pequeños esfuerzos repetidos día tras día.»" to "✨ Hábitos que suman",
        "«No tienes que ser el más rápido, solo tienes que ser constante.»" to "🚀 Paso a paso",
        "«Organizar tu semana hoy te regala paz mental el domingo por la noche.»" to "📅 Gestión del tiempo",
        "«Cada examen aprobado y cada proyecto entregado te acercan a tu meta profesional.»" to "🎓 Rumbo a la meta",
        "«Enfócate en avanzar un 1% hoy; al final del semestre la diferencia será enorme.»" to "💡 Mentalidad de crecimiento",
        "«Tu futuro yo te va a agradecer por no rendirte en semana de parciales.»" to "🔥 Ánimo universitario",
        "«Disciplina es elegir entre lo que quieres ahora y lo que más quieres en la vida.»" to "⭐ Enfoque total",
        "«Aprender a administrar tu tiempo y tu dinero en la universidad es tu mejor inversión.»" to "💼 Inteligencia práctica"
    )

    private var indiceFraseActual = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Frase automática del día
        val diaDelAnio = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        indiceFraseActual = diaDelAnio % frasesMotivadoras.size
        mostrarFrase(indiceFraseActual)

        binding.btnOtraFrase.setOnClickListener {
            indiceFraseActual = (indiceFraseActual + 1) % frasesMotivadoras.size
            mostrarFrase(indiceFraseActual)
        }

        // 2. Cargar datos generales, perfil y finanzas
        viewModel.getHomeData()
        viewModel.cargarFinanzas()

        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
            viewModel.getUserProfile(uid)
        }

        viewModel.userProfileState.observe(viewLifecycleOwner) { estado ->
            if (estado is ResponseService.Success) {
                val nombre = estado.data["firstName"] as? String ?: ""
                if (nombre.isNotEmpty()) {
                    binding.tvWelcomeUser.text = "¡Hola, $nombre!"
                }
            }
        }

        // 3. Fecha actual y siguiente clase dinámica
        val formatoFecha = SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "MX"))
        val fechaHoy = formatoFecha.format(Calendar.getInstance().time)
            .replaceFirstChar { it.uppercase() }
        binding.tvDashboardSubtitle.text = fechaHoy

        viewModel.homeDataState.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is ResponseService.Success -> {
                    val horarios = estado.data.horario
                    if (horarios.isNotEmpty()) {
                        val siguiente = horarios.first()
                        binding.tvNextClassTitle.text = siguiente.materia
                        binding.tvNextClassDetails.text = "${siguiente.salon} • ${siguiente.hora} (${siguiente.dias})"
                    } else {
                        binding.tvNextClassTitle.text = "Sin clases registradas"
                        binding.tvNextClassDetails.text = "Agrega tus materias en la pestaña Horario"
                    }
                }
                is ResponseService.Error -> {
                    Toast.makeText(requireContext(), estado.error, Toast.LENGTH_SHORT).show()
                }
                else -> Unit
            }
        }

        // 4. Contadores de tareas y clases
        viewModel.contadorTareasReales.observe(viewLifecycleOwner) { totalPendientes ->
            binding.tvCountTareas.text = totalPendientes.toString()
        }

        viewModel.contadorClasesHoy.observe(viewLifecycleOwner) { totalClases ->
            binding.tvCountClases.text = totalClases.toString()
        }

        // 5. Mini-widget de presupuesto semanal
        viewModel.presupuestoTotal.observe(viewLifecycleOwner) { actualizarWidgetFinanzas() }
        viewModel.listaGastos.observe(viewLifecycleOwner) { actualizarWidgetFinanzas() }

        // 6. Sincronizar colores con la plantilla de tema elegida
        viewModel.temaSeleccionado.observe(viewLifecycleOwner) { tema ->
            when (tema) {
                "kawaii" -> {
                    binding.dashboardHeader.setBackgroundColor(Color.parseColor("#FBCFE8"))
                    binding.cardNextClass.setCardBackgroundColor(Color.parseColor("#EC4899"))
                }
                "ejecutivo" -> {
                    binding.dashboardHeader.setBackgroundColor(Color.parseColor("#CBD5E1"))
                    binding.cardNextClass.setCardBackgroundColor(Color.parseColor("#1E293B"))
                }
                else -> {
                    binding.dashboardHeader.setBackgroundColor(Color.parseColor("#a7b6f1"))
                    binding.cardNextClass.setCardBackgroundColor(Color.parseColor("#6366F1"))
                }
            }
        }
    }

    private fun mostrarFrase(indice: Int) {
        val (frase, etiqueta) = frasesMotivadoras[indice]
        binding.tvFraseMotivadora.text = frase
        binding.tvFraseAutor.text = etiqueta
    }

    private fun actualizarWidgetFinanzas() {
        val presupuesto = viewModel.presupuestoTotal.value ?: 1000.0
        val gastado = viewModel.listaGastos.value?.sumOf { it.monto } ?: 0.0
        val libre = (presupuesto - gastado).coerceAtLeast(0.0)
        val porcentaje = if (presupuesto > 0) ((gastado / presupuesto) * 100).toInt().coerceIn(0, 100) else 0

        binding.tvDashSaldoLibre.text = String.format(Locale.US, "$%.2f libres", libre)
        binding.tvDashSaldoLibre.setTextColor(
            if (gastado > presupuesto) Color.parseColor("#DC2626") else Color.parseColor("#16A34A")
        )
        binding.pbDashPresupuesto.progress = porcentaje
        binding.tvDashDetalleGasto.text = String.format(
            Locale.US, "Has gastado $%.2f de $%.2f", gastado, presupuesto
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}